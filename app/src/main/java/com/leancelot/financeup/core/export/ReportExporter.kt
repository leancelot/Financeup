package com.leancelot.financeup.core.export

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.leancelot.financeup.core.model.Category
import com.leancelot.financeup.core.model.CreditCard
import com.leancelot.financeup.core.model.Transaction
import com.leancelot.financeup.core.model.TransactionType
import com.leancelot.financeup.core.model.WalletAccount
import com.leancelot.financeup.core.result.AppResult
import com.leancelot.financeup.core.result.safeSuspendCall
import com.leancelot.financeup.core.security.SafeLogger
import com.leancelot.financeup.core.util.CurrencyFormatter
import com.leancelot.financeup.core.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * Exportador local de relatorios mensais para CSV (UTF-8 com BOM) e PDF nativo via Storage Access Framework.
 * Nao exige permissoes amplas de armazenamento.
 */
object ReportExporter {

  fun buildCsvContent(
    monthLabel: String,
    transactions: List<Transaction>,
    categories: List<Category>,
    accounts: List<WalletAccount>,
    cards: List<CreditCard>,
  ): String {
    val categoryMap = categories.associateBy { it.id }
    val accountMap = accounts.associateBy { it.id }
    val cardMap = cards.associateBy { it.id }

    val sb = StringBuilder()
    sb.append('\uFEFF') // BOM UTF-8 para leitura correta de acentos no Excel
    sb.appendLine("Data;Tipo;Título;Categoria;Conta ou Cartão;Parcela;Status;Valor (R$);Notas")

    transactions.forEach { tx ->
      val dateStr = DateUtils.formatShortDate(tx.dateMillis)
      val typeStr = tx.type.labelPt
      val titleStr = csvEscape(tx.title)
      val catStr = csvEscape(categoryMap[tx.categoryId]?.name ?: "Outros")
      val methodStr = csvEscape(
        when {
          tx.cardId != null -> "Cartão ${cardMap[tx.cardId]?.name ?: ""}".trim()
          tx.accountId != null -> accountMap[tx.accountId]?.name ?: "Conta"
          else -> "Geral"
        },
      )
      val installmentStr = if (tx.installmentTotal > 1) {
        "${tx.installmentIndex}/${tx.installmentTotal}"
      } else {
        "À vista"
      }
      val statusStr = if (tx.isPaid) "Quitado" else "Pendente"
      val signedCents = if (tx.type == TransactionType.INCOME) tx.amountCents else -tx.amountCents
      val amountStr = csvEscape(CurrencyFormatter.formatCents(signedCents))
      val notesStr = csvEscape(tx.notes)

      sb.appendLine("$dateStr;$typeStr;$titleStr;$catStr;$methodStr;$installmentStr;$statusStr;$amountStr;$notesStr")
    }

    val incomeCents = transactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amountCents }
    val expenseCents = transactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountCents }
    val netCents = incomeCents - expenseCents

    sb.appendLine()
    sb.appendLine("Resumo;$monthLabel;;;;;;;")
    sb.appendLine("Receitas;;;;;;;${csvEscape(CurrencyFormatter.formatCents(incomeCents))};")
    sb.appendLine("Despesas;;;;;;;${csvEscape(CurrencyFormatter.formatCents(expenseCents))};")
    sb.appendLine("Saldo líquido;;;;;;;${csvEscape(CurrencyFormatter.formatCents(netCents))};")

    return sb.toString()
  }

  fun csvEscape(raw: String): String {
    val normalized = raw.replace("\r\n", " ").replace('\n', ' ').trim()
    val safeFormula = if (normalized.startsWith("=") || normalized.startsWith("+") ||
      normalized.startsWith("-") || normalized.startsWith("@")
    ) {
      "'$normalized"
    } else {
      normalized
    }
    val escaped = safeFormula.replace("\"", "\"\"")
    return "\"$escaped\""
  }

  suspend fun exportCsvToUri(
    context: Context,
    uri: Uri,
    monthLabel: String,
    transactions: List<Transaction>,
    categories: List<Category>,
    accounts: List<WalletAccount>,
    cards: List<CreditCard>,
  ): AppResult<Unit> = safeSuspendCall(
    onErrorLog = { SafeLogger.e("ReportExporter", "Erro ao exportar CSV.", it) },
  ) {
    withContext(Dispatchers.IO) {
      val content = buildCsvContent(monthLabel, transactions, categories, accounts, cards)
      val out = context.contentResolver.openOutputStream(uri)
        ?: throw IOException("Unable to open CSV output stream")
      out.use { stream ->
        stream.write(content.toByteArray(Charsets.UTF_8))
        stream.flush()
      }
    }
  }

  suspend fun exportPdfToUri(
    context: Context,
    uri: Uri,
    monthLabel: String,
    transactions: List<Transaction>,
    categories: List<Category>,
    accounts: List<WalletAccount>,
    cards: List<CreditCard>,
  ): AppResult<Unit> = safeSuspendCall(
    onErrorLog = { SafeLogger.e("ReportExporter", "Erro ao exportar PDF.", it) },
  ) {
    withContext(Dispatchers.IO) {
      val categoryMap = categories.associateBy { it.id }
      val accountMap = accounts.associateBy { it.id }
      val cardMap = cards.associateBy { it.id }

      val incomeCents = transactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amountCents }
      val expenseCents = transactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountCents }
      val netCents = incomeCents - expenseCents

      val doc = PdfDocument()
      val pageWidth = 595
      val pageHeight = 842
      val margin = 40f

      val titlePaint = Paint().apply {
        color = Color.parseColor("#1D3B34")
        textSize = 18f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        isAntiAlias = true
      }
      val sectionPaint = Paint().apply {
        color = Color.parseColor("#2D7A67")
        textSize = 12f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        isAntiAlias = true
      }
      val bodyPaint = Paint().apply {
        color = Color.parseColor("#222629")
        textSize = 10f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        isAntiAlias = true
      }
      val mutedPaint = Paint().apply {
        color = Color.parseColor("#606770")
        textSize = 9f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        isAntiAlias = true
      }
      val linePaint = Paint().apply {
        color = Color.parseColor("#DCE3E1")
        strokeWidth = 1f
      }
      val boxPaint = Paint().apply {
        color = Color.parseColor("#EFF7F4")
        style = Paint.Style.FILL
      }

      var pageNumber = 1
      var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
      var canvas = page.canvas
      var y = 48f

      canvas.drawText("financeup • Relatório Financeiro", margin, y, titlePaint)
      y += 18f
      canvas.drawText("Período: $monthLabel • Gerado em ${DateUtils.formatDateTime(System.currentTimeMillis())}", margin, y, mutedPaint)
      y += 18f

      // Caixa de resumo financeiro
      canvas.drawRoundRect(margin, y, pageWidth - margin, y + 66f, 10f, 10f, boxPaint)
      canvas.drawText("Receitas", margin + 16f, y + 22f, mutedPaint)
      canvas.drawText(CurrencyFormatter.formatCents(incomeCents), margin + 16f, y + 42f, sectionPaint)

      canvas.drawText("Despesas", margin + 190f, y + 22f, mutedPaint)
      canvas.drawText(CurrencyFormatter.formatCents(expenseCents), margin + 190f, y + 42f, titlePaint)

      canvas.drawText("Saldo líquido", margin + 365f, y + 22f, mutedPaint)
      canvas.drawText(CurrencyFormatter.formatCents(netCents), margin + 365f, y + 42f, sectionPaint)
      y += 88f

      canvas.drawText("Lançamentos (${transactions.size})", margin, y, sectionPaint)
      y += 10f
      canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
      y += 16f

      if (transactions.isEmpty()) {
        canvas.drawText("Nenhuma movimentação registrada neste mês.", margin, y, bodyPaint)
      } else {
        transactions.forEach { tx ->
          if (y > pageHeight - 60f) {
            doc.finishPage(page)
            pageNumber += 1
            page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            canvas = page.canvas
            y = 48f
            canvas.drawText("financeup • $monthLabel (pág. $pageNumber)", margin, y, mutedPaint)
            y += 22f
          }

          val dateStr = DateUtils.formatShortDate(tx.dateMillis)
          val catName = categoryMap[tx.categoryId]?.name ?: "Outros"
          val origin = when {
            tx.cardId != null -> cardMap[tx.cardId]?.name ?: "Cartão"
            tx.accountId != null -> accountMap[tx.accountId]?.name ?: "Conta"
            else -> "Geral"
          }
          val parcelSuffix = if (tx.installmentTotal > 1) " (${tx.installmentIndex}/${tx.installmentTotal})" else ""
          val titleLine = "${tx.title}$parcelSuffix".take(46)
          val signPrefix = if (tx.type == TransactionType.INCOME) "+ " else "- "
          val valueText = "$signPrefix${CurrencyFormatter.formatCents(tx.amountCents)}"

          canvas.drawText(titleLine, margin, y, bodyPaint)
          canvas.drawText(valueText, pageWidth - margin - bodyPaint.measureText(valueText), y, bodyPaint)
          y += 13f
          canvas.drawText("$dateStr • $catName • $origin • ${if (tx.isPaid) "Quitado" else "Pendente"}", margin, y, mutedPaint)
          y += 8f
          canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
          y += 14f
        }
      }

      doc.finishPage(page)
      val out = context.contentResolver.openOutputStream(uri)
        ?: throw IOException("Unable to open PDF output stream")
      out.use { stream ->
        doc.writeTo(stream)
        stream.flush()
      }
      doc.close()
    }
  }
}
