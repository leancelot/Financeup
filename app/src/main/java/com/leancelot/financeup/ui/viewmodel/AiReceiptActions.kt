package com.leancelot.financeup.ui.viewmodel

import android.content.Context
import android.net.Uri
import com.leancelot.financeup.core.ai.ExtractedTransactionData
import com.leancelot.financeup.core.ai.TransactionAiExtractor
import com.leancelot.financeup.core.model.Category
import com.leancelot.financeup.core.model.PendingNotification
import com.leancelot.financeup.core.repository.FinanceRepository
import com.leancelot.financeup.core.result.AppError
import com.leancelot.financeup.core.result.AppResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/**
 * Leitura inteligente de comprovantes (OCR/IA), extraída do
 * FinanceViewModel. Os fluxos de estado (ocupado/status/erro) continuam
 * sendo os mesmos objetos observados pela UI; esta classe só os atualiza.
 */
class AiReceiptActions(
  private val appContext: Context,
  private val aiExtractor: TransactionAiExtractor,
  private val financeRepo: FinanceRepository,
  private val scope: CoroutineScope,
  private val isAiBusy: MutableStateFlow<Boolean>,
  private val aiStatusMessage: MutableStateFlow<String?>,
  private val aiErrorMessage: MutableStateFlow<String?>,
  private val refiningPendingId: MutableStateFlow<Long?>,
  private val emitMessage: (String) -> Unit,
  private val errorMessage: (AppError) -> String,
) {

  fun clearAiError() {
    aiErrorMessage.value = null
  }

  fun extractTransactionFromReceiptUri(
    uri: Uri,
    categories: List<Category>,
    onExtracted: (ExtractedTransactionData) -> Unit,
  ) {
    if (isAiBusy.value) return
        scope.launch {
      isAiBusy.value = true
      aiErrorMessage.value = null
      aiStatusMessage.value = "Lendo comprovante com OCR e IA..."
      try {
        val bitmap = TransactionAiExtractor.decodeReceiptBitmap(appContext, uri)
        val extracted = aiExtractor.extractFromReceiptBitmap(bitmap, categories)
        onExtracted(extracted)
        emitMessage("Dados extraídos: ${extracted.merchantName}"))
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        aiErrorMessage.value = formatAiErrorMessage(e)
      } finally {
        isAiBusy.value = false
        aiStatusMessage.value = null
      }
    }
  }

  fun extractTransactionFromText(
    rawText: String,
    categories: List<Category>,
    onExtracted: (ExtractedTransactionData) -> Unit,
  ) {
    if (isAiBusy.value) return
        scope.launch {
      isAiBusy.value = true
      aiErrorMessage.value = null
      aiStatusMessage.value = "Interpretando texto financeiro com IA..."
      try {
        val extracted = aiExtractor.extractFromText(rawText, sourceHint = null, categories = categories)
        onExtracted(extracted)
        emitMessage("Dados extraídos: ${extracted.merchantName}"))
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        aiErrorMessage.value = formatAiErrorMessage(e)
      } finally {
        isAiBusy.value = false
        aiStatusMessage.value = null
      }
    }
  }

  fun scanReceiptIntoPendingQueue(uri: Uri, categories: List<Category>) {
    if (isAiBusy.value) return
        scope.launch {
      isAiBusy.value = true
      aiErrorMessage.value = null
      aiStatusMessage.value = "Escaneando cupom para a fila..."
      try {
        val bitmap = TransactionAiExtractor.decodeReceiptBitmap(appContext, uri)
        val extracted = aiExtractor.extractFromReceiptBitmap(bitmap, categories)
        val now = System.currentTimeMillis()
        val pending = PendingNotification(
          packageName = "ai.ocr.receipt",
          appDisplayName = "OCR • IA",
          title = extracted.merchantName,
          snippet = extracted.notes.ifBlank { "Extraído automaticamente de imagem (${extracted.categoryName})" },
          detectedAmountCents = extracted.amountCents,
          detectedType = extracted.transactionType,
          suggestedCategoryId = extracted.categoryId,
          receivedAtMillis = extracted.dateMillis ?: now,
          dedupKey = "ai-ocr-$now-${extracted.amountCents}",
        )
        when (val res = financeRepo.enqueueNotification(pending)) {
          is AppResult.Success -> _events.tryEmit(
            UiEvent.ShowMessage("Comprovante \"${extracted.merchantName}\" adicionado para aprovação!"),
          )
          is AppResult.Error -> emitMessage(errorMessage(res.error)))
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        val msg = formatAiErrorMessage(e)
        aiErrorMessage.value = msg
        emitMessage(msg))
      } finally {
        isAiBusy.value = false
        aiStatusMessage.value = null
      }
    }
  }

  fun refinePendingWithAi(pending: PendingNotification, categories: List<Category>) {
    if (refiningPendingId.value != null || isAiBusy.value) return
        scope.launch {
      refiningPendingId.value = pending.id
      aiErrorMessage.value = null
      try {
        val raw = buildString {
          appendLine("Banco/App: ${pending.appDisplayName}")
          appendLine("Título atual: ${pending.title}")
          appendLine("Conteúdo completo: ${pending.snippet}")
        }
        val extracted = aiExtractor.extractFromText(
          rawText = raw,
          sourceHint = pending.appDisplayName,
          categories = categories,
        )
        val updated = pending.copy(
          title = extracted.merchantName,
          detectedAmountCents = extracted.amountCents,
          detectedType = extracted.transactionType,
          suggestedCategoryId = extracted.categoryId,
          snippet = if (extracted.notes.isNotBlank() && !pending.snippet.contains(extracted.notes, ignoreCase = true)) {
            "${pending.snippet} • ${extracted.notes}"
          } else {
            pending.snippet
          },
        )
        when (val res = financeRepo.updatePendingNotification(updated)) {
          is AppResult.Success -> _events.tryEmit(
            UiEvent.ShowMessage("Refinado com IA: ${extracted.merchantName} (${extracted.categoryName})"),
          )
          is AppResult.Error -> emitMessage(errorMessage(res.error)))
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        val msg = formatAiErrorMessage(e)
        aiErrorMessage.value = msg
        emitMessage(msg))
      } finally {
        refiningPendingId.value = null
      }
    }
  }

  private fun formatAiErrorMessage(error: Throwable): String {
    val raw = error.message.orEmpty()
    return when {
      raw.contains("network", ignoreCase = true) ||
        raw.contains("unable to resolve", ignoreCase = true) ||
        raw.contains("timeout", ignoreCase = true) ->
        "Não foi possível conectar ao serviço de IA. Verifique sua internet e tente novamente."
      raw.contains("429") || raw.contains("quota", ignoreCase = true) ->
        "Limite temporário de leituras por IA atingido. Tente novamente em instantes."
      raw.isNotBlank() -> "Falha na leitura inteligente: ${raw.take(120)}"
      else -> "Não foi possível extrair os dados do comprovante."
    }
  }

}
