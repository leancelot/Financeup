package com.leancelot.financeup.core.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import com.leancelot.financeup.core.model.Category
import com.leancelot.financeup.core.model.TransactionType
import com.leancelot.financeup.core.notifications.BankNotificationParser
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

enum class PaymentMethodHint {
  PIX,
  CREDIT_CARD,
  DEBIT,
  BOLETO,
  CASH,
  UNKNOWN,
}

data class ExtractedTransactionData(
  val merchantName: String,
  val amountCents: Long,
  val transactionType: TransactionType,
  val categoryId: Long,
  val categoryName: String,
  val installmentCount: Int = 1,
  val dateMillis: Long? = null,
  val paymentMethodHint: PaymentMethodHint = PaymentMethodHint.UNKNOWN,
  val notes: String = "",
)

/**
 * Extrator multimodal via Firebase AI Logic para leitura precisa (OCR + IA) de cupons fiscais,
 * comprovantes Pix/cartão e textos de notificações bancárias brasileiras.
 */
class TransactionAiExtractor {

  private val extractionSchema: Schema by lazy {
    Schema.obj(
      properties = mapOf(
        "merchantName" to Schema.string(
          description = "Nome limpo e legível do estabelecimento comercial, recebedor ou pagador. Sem prefixos de maquininha (IFD*, PAG*, MP*) nem sufixos como LTDA ou S.A.",
        ),
        "amountCents" to Schema.integer(
          description = "Valor monetário total em centavos inteiros positivos (ex.: R$ 148,75 -> 14875).",
        ),
        "transactionType" to Schema.string(
          description = "Tipo da transação: EXPENSE para compras, pagamentos, boletos ou Pix enviado; INCOME para recebimentos, vendas, reembolsos ou Pix recebido.",
        ),
        "categoryName" to Schema.string(
          description = "Nome exato da categoria mais adequada dentre as categorias fornecidas.",
        ),
        "installmentCount" to Schema.integer(
          description = "Quantidade de parcelas caso a compra seja parcelada (ex.: 3x -> 3). Se for à vista ou não especificado, retornar 1.",
        ),
        "dateIso" to Schema.string(
          description = "Data do comprovante no formato YYYY-MM-DD, se visível no texto ou imagem; caso contrário string vazia.",
        ),
        "paymentMethodHint" to Schema.string(
          description = "Um de: PIX, CREDIT_CARD, DEBIT, BOLETO, CASH ou UNKNOWN.",
        ),
        "notes" to Schema.string(
          description = "Resumo curto com até 120 caracteres sobre itens principais ou detalhe útil do lançamento.",
        ),
      ),
      optionalProperties = listOf("installmentCount", "dateIso", "paymentMethodHint", "notes"),
    )
  }

  // Modelos verificados em 2026-12-10 na pagina oficial de modelos suportados do
  // Firebase AI Logic (https://firebase.google.com/docs/ai-logic/models) e na
  // pagina de modelos do Gemini (https://ai.google.dev/gemini-api/docs/models):
  // - "gemini-4-hydrogen": Stable, lancado em 12/11/2026, sem data de desligamento.
  // - "gemini-3.5-flash-lite": Stable, lancado em 21/07/2026, sem data de
  //   desligamento; e o substituto oficial dos modelos Gemini 2.x aposentados.
  // Ambos sao usados com o backend Gemini Developer API (GenerativeBackend.googleAI()).
  // Se o Google aposentar um deles, troque o nome aqui e no fallback e teste antes
  // de publicar uma nova versao.
  private val primaryModel by lazy {
    Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
      modelName = "gemini-4-hydrogen",
      generationConfig = generationConfig {
        responseMimeType = "application/json"
        responseSchema = extractionSchema
        maxOutputTokens = 4096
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
        responseSchema = extractionSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
          thinkingLevel = ThinkingLevel.MINIMAL
        }
      },
    )
  }

  suspend fun extractFromReceiptBitmap(
    bitmap: Bitmap,
    categories: List<Category>,
  ): ExtractedTransactionData {
    val preparedBitmap = scaleBitmapForAi(bitmap)
    val categoryNames = categories.joinToString(", ") { it.name }.ifBlank {
      "Alimentação, Moradia, Transporte, Saúde, Lazer, Assinaturas, Contas e Boletos, Outros, Receitas"
    }
    val promptText = buildString {
      appendLine("Analise esta imagem (cupom fiscal, nota, comprovante Pix, fatura ou print bancário brasileiro).")
      appendLine("Faça OCR completo e extraia com precisão:")
      appendLine("1. merchantName: nome limpo da loja, estabelecimento ou pessoa envolvida (ex.: 'Padaria Central' em vez de 'PADARIA CENTRAL LTDA' ou 'PAG*Padaria').")
      appendLine("2. amountCents: valor TOTAL final pago/recebido em centavos inteiros (ex.: R$ 89,90 -> 8990).")
      appendLine("3. transactionType: 'INCOME' apenas se for recebimento/depósito/venda/estorno; caso contrário 'EXPENSE'.")
      appendLine("4. categoryName: escolha exatamente uma destas categorias: [$categoryNames].")
      appendLine("5. installmentCount: número de parcelas se parcelado, senão 1.")
      appendLine("6. dateIso: data da compra/transação em YYYY-MM-DD se visível.")
      appendLine("7. paymentMethodHint: PIX, CREDIT_CARD, DEBIT, BOLETO, CASH ou UNKNOWN.")
      appendLine("8. notes: resumo curto de itens ou observação útil em português.")
    }

    val requestContent = content {
      image(preparedBitmap)
      text(promptText)
    }

    val json = executeWithFallback(requestContent)
    return mapJsonToExtracted(json, rawFallbackText = "", categories = categories)
  }

  suspend fun extractFromText(
    rawText: String,
    sourceHint: String?,
    categories: List<Category>,
  ): ExtractedTransactionData {
    val cleanInput = InputSanitizer.sanitizeNotificationSnippet(rawText)
    if (cleanInput.isBlank()) {
      throw IllegalArgumentException("Informe um texto ou notificação bancária para analisar.")
    }

    val categoryNames = categories.joinToString(", ") { it.name }.ifBlank {
      "Alimentação, Moradia, Transporte, Saúde, Lazer, Assinaturas, Contas e Boletos, Outros, Receitas"
    }
    val promptText = buildString {
      appendLine("Extraia os dados estruturados desta mensagem/notificação financeira brasileira.")
      if (!sourceHint.isNullOrBlank()) {
        appendLine("Origem/App: $sourceHint")
      }
      appendLine("Texto bruto:")
      appendLine("\"\"\"$cleanInput\"\"\"")
      appendLine()
      appendLine("Regras:")
      appendLine("- merchantName: extraia o estabelecimento real ou pagador/recebedor, nunca termos genéricos como 'no cartão', 'no valor', 'via Pix'.")
      appendLine("- Limpe códigos de maquininha/adquirentes (IFD*, PAG*, MP*) e sufixos empresariais (LTDA, S.A.).")
      appendLine("- amountCents: valor total em centavos inteiros positivos.")
      appendLine("- transactionType: 'INCOME' ou 'EXPENSE'.")
      appendLine("- categoryName: escolha exatamente uma destas categorias: [$categoryNames].")
      appendLine("- installmentCount: parcelas se houver (senão 1).")
      appendLine("- dateIso: YYYY-MM-DD se explícito no texto, senão vazio.")
      appendLine("- paymentMethodHint: PIX, CREDIT_CARD, DEBIT, BOLETO, CASH ou UNKNOWN.")
    }

    val requestContent = content {
      text(promptText)
    }

    val json = executeWithFallback(requestContent)
    return mapJsonToExtracted(json, rawFallbackText = cleanInput, categories = categories)
  }

  private suspend fun executeWithFallback(requestContent: Content): JSONObject {
    val rawJsonText = try {
      withTimeout(25_000L) {
        collectStreamText(primaryModel.generateContentStream(requestContent))
      }
    } catch (primaryErr: Exception) {
      if (primaryErr is CancellationException && primaryErr !is TimeoutCancellationException) {
        throw primaryErr
      }
      currentCoroutineContext().ensureActive()
      if (!isTransientFailure(primaryErr)) {
        SafeLogger.w("TransactionAiExtractor", "Erro não transitório no modelo principal.", primaryErr)
        throw primaryErr
      }
      SafeLogger.w("TransactionAiExtractor", "Falha transitória no modelo principal; alternando para fallback.", primaryErr)
      withTimeout(35_000L) {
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

  private fun mapJsonToExtracted(
    json: JSONObject,
    rawFallbackText: String,
    categories: List<Category>,
  ): ExtractedTransactionData {
    val rawMerchant = json.optString("merchantName", "").trim()
    val cleanedMerchant = InputSanitizer.sanitizeTitle(
      BankNotificationParser.cleanMerchantName(rawMerchant).ifBlank { rawMerchant },
    ).ifBlank { "Lançamento" }

    val amountCents = json.optLong("amountCents", 0L).coerceAtLeast(0L)
    if (amountCents <= 0L) {
      throw IllegalStateException("Não foi possível identificar um valor monetário válido.")
    }

    val rawType = json.optString("transactionType", "EXPENSE").trim().uppercase(Locale.US)
    val txType = if (rawType == "INCOME") TransactionType.INCOME else TransactionType.EXPENSE

    val rawCategoryName = json.optString("categoryName", "").trim()
    val resolvedCategory = resolveCategory(
      aiCategoryName = rawCategoryName,
      merchantAndNotes = "$cleanedMerchant ${json.optString("notes", "")} $rawFallbackText",
      txType = txType,
      categories = categories,
    )

    val installments = json.optInt("installmentCount", 1).coerceIn(1, 24)
    val dateMillis = parseIsoDateToNoonMillis(json.optString("dateIso", ""))
    val paymentHint = runCatching {
      PaymentMethodHint.valueOf(json.optString("paymentMethodHint", "UNKNOWN").trim().uppercase(Locale.US))
    }.getOrDefault(PaymentMethodHint.UNKNOWN)
    val notes = InputSanitizer.sanitizeNotes(json.optString("notes", ""))

    return ExtractedTransactionData(
      merchantName = cleanedMerchant,
      amountCents = amountCents,
      transactionType = txType,
      categoryId = resolvedCategory?.id ?: BankNotificationParser.suggestCategoryId(
        lowerText = "$cleanedMerchant $rawFallbackText".lowercase(Locale("pt", "BR")),
        detectedType = txType,
        categories = categories,
      ),
      categoryName = resolvedCategory?.name ?: rawCategoryName.ifBlank { "Outros" },
      installmentCount = installments,
      dateMillis = dateMillis,
      paymentMethodHint = paymentHint,
      notes = notes,
    )
  }

  private fun resolveCategory(
    aiCategoryName: String,
    merchantAndNotes: String,
    txType: TransactionType,
    categories: List<Category>,
  ): Category? {
    if (categories.isEmpty()) return null
    val normalizedAi = aiCategoryName.lowercase(Locale("pt", "BR")).trim()
    if (normalizedAi.isNotEmpty()) {
      categories.firstOrNull { it.name.lowercase(Locale("pt", "BR")) == normalizedAi }?.let { return it }
      categories.firstOrNull {
        val catLower = it.name.lowercase(Locale("pt", "BR"))
        catLower.contains(normalizedAi) || normalizedAi.contains(catLower)
      }?.let { return it }
    }
    val suggestedId = BankNotificationParser.suggestCategoryId(
      lowerText = merchantAndNotes.lowercase(Locale("pt", "BR")),
      detectedType = txType,
      categories = categories,
    )
    return categories.firstOrNull { it.id == suggestedId } ?: categories.firstOrNull()
  }

  private fun parseIsoDateToNoonMillis(iso: String): Long? {
    val clean = iso.trim()
    if (!Regex("""\d{4}-\d{2}-\d{2}""").matches(clean)) return null
    return runCatching {
      val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
      val parsed = fmt.parse(clean) ?: return null
      val cal = Calendar.getInstance().apply {
        time = parsed
        set(Calendar.HOUR_OF_DAY, 12)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
      }
      cal.timeInMillis
    }.getOrNull()
  }

  private fun scaleBitmapForAi(source: Bitmap, maxDimension: Int = 1600): Bitmap {
    val width = source.width
    val height = source.height
    if (width <= maxDimension && height <= maxDimension) return source
    val scale = maxDimension.toFloat() / maxOf(width, height).toFloat()
    val targetW = (width * scale).roundToInt().coerceAtLeast(1)
    val targetH = (height * scale).roundToInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(source, targetW, targetH, true)
  }

  companion object {
    suspend fun decodeReceiptBitmap(context: Context, uri: Uri): Bitmap = withContext(Dispatchers.IO) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
          val maxSide = maxOf(info.size.width, info.size.height)
          if (maxSide > 1600) {
            val sample = (maxSide / 1600f).roundToInt().coerceAtLeast(1)
            decoder.setTargetSampleSize(sample)
          }
          decoder.isMutableRequired = false
        }
      } else {
        @Suppress("DEPRECATION")
        context.contentResolver.openInputStream(uri)?.use { stream ->
          BitmapFactory.decodeStream(stream)
        } ?: throw IllegalStateException("Não foi possível abrir a imagem selecionada.")
      }
    }
  }
}
