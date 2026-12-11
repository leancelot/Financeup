package com.leancelot.financeup.core.ai

import com.leancelot.financeup.core.agent.AgentAction
import com.leancelot.financeup.core.agent.CloudActionValidator
import com.leancelot.financeup.core.security.InputSanitizer
import com.leancelot.financeup.core.security.SafeLogger
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Reserva na nuvem do agente: quando o parser local não entende um comando
 * e o usuário deixou o interruptor ligado, o texto do comando (só ele) vai
 * para o Gemini via Firebase AI Logic — mesma infraestrutura e mesmos
 * modelos da leitura de recibo ([TransactionAiExtractor]).
 *
 * O modelo devolve UMA ação da lista fechada em JSON; a resposta passa por
 * [CloudActionValidator] antes de qualquer execução e escrita continua
 * exigindo o cartão de confirmação no chat. Qualquer falha (sem rede,
 * timeout, JSON inválido) devolve `null` e o chat cai para "não entendi".
 */
class AgentCloudInterpreter {

  private val actionSchema: Schema by lazy {
    Schema.obj(
      properties = mapOf(
        "action" to Schema.string(
          description = "Uma única ação: add_expense, add_income, show_balance, " +
            "show_category_spending, show_goals, show_history, show_budget_alerts ou help. " +
            "Se não entender o comando, use help.",
        ),
        "amountCents" to Schema.integer(
          description = "Valor em centavos inteiros positivos (ex.: R$ 25,00 -> 2500). " +
            "Obrigatório em add_expense/add_income; nunca invente um valor que não esteja no comando.",
        ),
        "category" to Schema.string(
          description = "Nome exato de uma das categorias fornecidas.",
        ),
        "title" to Schema.string(
          description = "Descrição curta do lançamento (ex.: Mercado, Lanche, Salário).",
        ),
        "dateIso" to Schema.string(
          description = "Data do lançamento em YYYY-MM-DD se o comando citar uma data " +
            "(ontem, sexta passada etc.); caso contrário string vazia.",
        ),
        "periodYear" to Schema.integer(
          description = "Ano da consulta (show_balance/show_category_spending), se citado.",
        ),
        "periodMonth" to Schema.integer(
          description = "Mês da consulta de 1 a 12, se citado.",
        ),
      ),
      optionalProperties = listOf(
        "amountCents", "category", "title", "dateIso", "periodYear", "periodMonth",
      ),
    )
  }

  // Mesmos modelos verificados da leitura de recibo (ver TransactionAiExtractor).
  private val primaryModel by lazy {
    Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
      modelName = "gemini-4-hydrogen",
      generationConfig = generationConfig {
        responseMimeType = "application/json"
        responseSchema = actionSchema
        maxOutputTokens = 1024
        thinkingConfig = thinkingConfig {
          thinkingLevel = ThinkingLevel.LOW
        }
      },
    )
  }

  private val fallbackModel by lazy {
    Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
      modelName = "gemini-3.5-flash-lite",
      generationConfig = generationConfig {
        responseMimeType = "application/json"
        responseSchema = actionSchema
        maxOutputTokens = 1024
        thinkingConfig = thinkingConfig {
          thinkingLevel = ThinkingLevel.MINIMAL
        }
      },
    )
  }

  /**
   * Interpreta [commandText] na nuvem. Devolve a ação validada ou `null`
   * se a nuvem não entender/falhar — o chamador trata como "não entendi".
   */
  suspend fun interpret(commandText: String, categoryNames: List<String>): AgentAction? {
    val cleanCommand = InputSanitizer.sanitizeNotificationSnippet(commandText)
    if (cleanCommand.isBlank()) return null

    val todayIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    val categories = categoryNames.joinToString(", ").ifBlank {
      "Alimentação, Moradia, Transporte, Saúde, Lazer, Assinaturas, Contas e Boletos, Outros, Receitas"
    }
    val promptText = buildString {
      appendLine("Você é o assistente do FinanceUp, um app brasileiro de finanças pessoais.")
      appendLine("Interprete o comando do usuário e responda SOMENTE com o JSON de UMA ação.")
      appendLine("Hoje é $todayIso.")
      appendLine("Categorias disponíveis (use o nome exato): [$categories].")
      appendLine("Regras:")
      appendLine("- add_expense/add_income só se o comando tiver um valor claro; nunca invente valor, data ou categoria fora da lista.")
      appendLine("- Gírias: 'torrei/saiu' = despesa; 'pingou/caiu/entrou' = receita; 'conto' = reais.")
      appendLine("- amountCents é o valor em centavos inteiros (R$ 25,00 -> 2500).")
      appendLine("- dateIso em YYYY-MM-DD apenas se o comando citar data relativa ou explícita; senão vazio.")
      appendLine("- Consultas de gasto/saldo usam show_balance ou show_category_spending, com periodYear/periodMonth se um mês for citado.")
      appendLine("- Se não entender ou faltar o valor, responda action=help.")
      appendLine()
      appendLine("Comando: \"$cleanCommand\"")
    }

    val requestContent = content { text(promptText) }
    val json = try {
      executeWithFallback(requestContent)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      SafeLogger.w("AgentCloudInterpreter", "Reserva na nuvem falhou; usando resposta local.", e)
      return null
    }

    val fields = mapOf<String, Any?>(
      "action" to json.optString("action").ifBlank { null },
      "amountCents" to if (json.has("amountCents") && !json.isNull("amountCents")) {
        json.optLong("amountCents")
      } else {
        null
      },
      "category" to json.optString("category").ifBlank { null },
      "title" to json.optString("title").ifBlank { null },
      "dateIso" to json.optString("dateIso").ifBlank { null },
      "periodYear" to if (json.has("periodYear") && !json.isNull("periodYear")) {
        json.optInt("periodYear")
      } else {
        null
      },
      "periodMonth" to if (json.has("periodMonth") && !json.isNull("periodMonth")) {
        json.optInt("periodMonth")
      } else {
        null
      },
    )
    return CloudActionValidator.validate(fields, categoryNames)
  }

  private suspend fun executeWithFallback(requestContent: Content): JSONObject {
    val rawJsonText = try {
      withTimeout(20_000L) {
        collectStreamText(primaryModel.generateContentStream(requestContent))
      }
    } catch (primaryErr: Exception) {
      if (primaryErr is CancellationException && primaryErr !is TimeoutCancellationException) {
        throw primaryErr
      }
      currentCoroutineContext().ensureActive()
      if (!isTransientFailure(primaryErr)) throw primaryErr
      SafeLogger.w(
        "AgentCloudInterpreter",
        "Falha transitória no modelo principal; alternando para fallback.",
        primaryErr,
      )
      withTimeout(20_000L) {
        collectStreamText(fallbackModel.generateContentStream(requestContent))
      }
    }

    val cleanedJson = rawJsonText
      .trim()
      .removePrefix("```json")
      .removePrefix("```")
      .removeSuffix("```")
      .trim()
    if (cleanedJson.isBlank()) {
      throw IllegalStateException("O modelo de IA retornou resposta vazia.")
    }
    return JSONObject(cleanedJson)
  }

  private suspend fun collectStreamText(
    flow: kotlinx.coroutines.flow.Flow<com.google.firebase.ai.type.GenerateContentResponse>,
  ): String {
    val builder = StringBuilder()
    flow.collect { chunk ->
      chunk.text?.let { builder.append(it) }
    }
    return builder.toString()
  }

  private fun isTransientFailure(e: Throwable): Boolean {
    if (e is TimeoutCancellationException ||
      e is RequestTimeoutException ||
      e is QuotaExceededException
    ) {
      return true
    }
    if (e is ServerException) {
      val msg = e.message.orEmpty()
      return msg.contains("429") || msg.contains("503") || msg.contains("504")
    }
    val message = e.message.orEmpty()
    return message.contains("429") ||
      message.contains("503") ||
      message.contains("504") ||
      message.contains("timeout", ignoreCase = true)
  }
}
