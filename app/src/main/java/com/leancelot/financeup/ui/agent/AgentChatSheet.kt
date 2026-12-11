package com.leancelot.financeup.ui.agent

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.leancelot.financeup.core.agent.AgentAction
import com.leancelot.financeup.core.agent.AgentContext
import com.leancelot.financeup.core.agent.AgentLastQuery
import com.leancelot.financeup.core.agent.AgentPeriod
import com.leancelot.financeup.core.agent.DeterministicParser
import com.leancelot.financeup.core.ai.AgentCloudInterpreter
import com.leancelot.financeup.core.model.Transaction
import com.leancelot.financeup.core.model.TransactionType
import com.leancelot.financeup.core.util.CurrencyFormatter
import com.leancelot.financeup.core.util.DateUtils
import com.leancelot.financeup.ui.FinanceUiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

private enum class ConfirmationStatus { PENDING, CONFIRMED, CANCELLED }

private sealed interface AgentChatMessage {
  data class User(val text: String) : AgentChatMessage
  data class Agent(val text: String, val viaCloud: Boolean = false) : AgentChatMessage
  data class Confirmation(
    val isIncome: Boolean,
    val amountCents: Long,
    val categoryName: String,
    val title: String,
    val dateMillis: Long? = null,
    val viaCloud: Boolean = false,
    val status: ConfirmationStatus = ConfirmationStatus.PENDING,
  ) : AgentChatMessage
}

private val suggestionExamples = listOf(
  "Quanto gastei esse mês?",
  "Gastei 50 no mercado",
  "Recebi 2000 de salário",
  "Como estão minhas metas?",
  "Últimos lançamentos",
  "Estourei algum orçamento?",
  "Torrei 80 no lanche",
  "E no mês passado?",
)

private const val HELP_TEXT =
  "Posso ajudar com comandos simples, tudo no aparelho. Exemplos:\n" +
    "• \"Gastei 50 no mercado\"\n" +
    "• \"Recebi 2000 de salário\"\n" +
    "• \"Quanto gastei esse mês?\"\n" +
    "• \"Quanto gastei com alimentação?\"\n" +
    "• \"Como estão minhas metas?\"\n" +
    "• \"Últimos lançamentos\"\n" +
    "• \"Estourei algum orçamento?\"\n" +
    "• \"Torrei 80 no lanche\" / \"Caiu 500 do freela\"\n" +
    "• \"Gastei 40 ontem\" e depois \"e no mês passado?\""""

/**
 * Chat do agente (fase intermediária): bottom sheet com parser por regras
 * no aparelho (gírias, typos, datas relativas, contexto de conversa),
 * respostas com dados reais do estado e confirmação obrigatória antes de
 * gravar despesa/receita. Só quando o parser não entende, o interruptor
 * está ligado e há rede, o comando vai para a reserva na nuvem
 * ([AgentCloudInterpreter]) — indicada pelo selo "via nuvem".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgentChatSheet(
  state: FinanceUiState,
  onDismiss: () -> Unit,
  onSaveTransaction: (Transaction) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val messages = remember {
    mutableStateListOf<AgentChatMessage>(
      AgentChatMessage.Agent(
        "Oi! Sou o assistente do FinanceUp. Me peça algo como " +
          "\"gastei 50 no mercado\" ou \"quanto gastei esse mês?\".",
      ),
    )
  }
  var input by remember { mutableStateOf("") }
  var agentContext by remember { mutableStateOf(AgentContext()) }
  var isThinking by remember { mutableStateOf(false) }
  val listState = rememberLazyListState()
  val scope = rememberCoroutineScope()
  val appContext = LocalContext.current
  val cloudInterpreter = remember { AgentCloudInterpreter() }
  val cloudEnabled = state.preferences.agentCloudFallbackEnabled

  LaunchedEffect(messages.size, isThinking) {
    if (messages.isNotEmpty()) {
      listState.animateScrollToItem(messages.lastIndex + if (isThinking) 1 else 0)
    }
  }

  fun hasNetwork(): Boolean {
    val manager = appContext.getSystemService(Context.CONNECTIVITY_SERVICE)
      as? ConnectivityManager ?: return false
    val capabilities = manager.getNetworkCapabilities(manager.activeNetwork)
      ?: return false
    return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
  }

  fun handleAction(action: AgentAction, viaCloud: Boolean) {
    when (action) {
      is AgentAction.AddExpense -> messages.add(
        AgentChatMessage.Confirmation(
          isIncome = false,
          amountCents = action.amountCents,
          categoryName = action.categoryName,
          title = action.title,
          dateMillis = action.dateMillis,
          viaCloud = viaCloud,
        ),
      )
      is AgentAction.AddIncome -> messages.add(
        AgentChatMessage.Confirmation(
          isIncome = true,
          amountCents = action.amountCents,
          categoryName = action.categoryName,
          title = action.title,
          dateMillis = action.dateMillis,
          viaCloud = viaCloud,
        ),
      )
      is AgentAction.MissingAmount -> messages.add(
        AgentChatMessage.Agent(
          if (action.isIncome) {
            "Qual foi o valor recebido? Ex.: \"recebi 2000 de salário\"."
          } else {
            "Qual foi o valor gasto? Ex.: \"gastei 50 no mercado\"."
          },
        ),
      )
      AgentAction.Help -> messages.add(
        AgentChatMessage.Agent(
          if (viaCloud) "Não entendi esse comando ainda.\n\n$HELP_TEXT" else HELP_TEXT,
          viaCloud = viaCloud,
        ),
      )
      AgentAction.Unknown -> messages.add(
        AgentChatMessage.Agent(
          "Não entendi esse comando ainda.\n\n$HELP_TEXT",
          viaCloud = viaCloud,
        ),
      )
      is AgentAction.ShowBalance -> {
        val period = action.period
          ?: AgentPeriod(state.selectedYear, state.selectedMonth)
        agentContext = AgentContext(AgentLastQuery.Balance(period))
        messages.add(AgentChatMessage.Agent(answerFor(action, state), viaCloud = viaCloud))
      }
      is AgentAction.ShowCategorySpending -> {
        val period = action.period
          ?: AgentPeriod(state.selectedYear, state.selectedMonth)
        agentContext = AgentContext(
          AgentLastQuery.Category(action.categoryName, period),
        )
        messages.add(AgentChatMessage.Agent(answerFor(action, state), viaCloud = viaCloud))
      }
      else -> messages.add(
        AgentChatMessage.Agent(answerFor(action, state), viaCloud = viaCloud),
      )
    }
  }

  fun send(rawText: String) {
    val text = rawText.trim()
    if (text.isBlank() || isThinking) return
    messages.add(AgentChatMessage.User(text))
    val action = DeterministicParser.parse(
      text,
      state.categories.map { it.name },
      context = agentContext,
    )
    // Reserva na nuvem: só para comando não entendido, com o interruptor
    // ligado e rede disponível. MissingAmount nunca vai para a nuvem.
    if (action == AgentAction.Unknown && cloudEnabled && hasNetwork()) {
      isThinking = true
      scope.launch {
        val cloudAction = cloudInterpreter.interpret(
          text,
          state.categories.map { it.name },
        )
        isThinking = false
        if (cloudAction == null) {
          handleAction(AgentAction.Unknown, viaCloud = false)
        } else {
          handleAction(cloudAction, viaCloud = true)
        }
      }
    } else {
      handleAction(action, viaCloud = false)
    }
  }

  fun resolveConfirmation(index: Int, confirmed: Boolean) {
    val message = messages.getOrNull(index) as? AgentChatMessage.Confirmation
      ?: return
    if (message.status != ConfirmationStatus.PENDING) return
    messages[index] = message.copy(
      status = if (confirmed) ConfirmationStatus.CONFIRMED else ConfirmationStatus.CANCELLED,
    )
    if (!confirmed) {
      messages.add(AgentChatMessage.Agent("Cancelado — nada foi lançado."))
      return
    }
    val categoryId = state.categories.firstOrNull { it.name == message.categoryName }?.id
      ?: state.categories.firstOrNull { it.name == "Outros" }?.id
      ?: state.categories.firstOrNull()?.id
    if (categoryId == null) {
      messages.add(
        AgentChatMessage.Agent("Não encontrei uma categoria para lançar. Tente pelo formulário."),
      )
      return
    }
    onSaveTransaction(
      Transaction(
        title = message.title,
        amountCents = message.amountCents,
        type = if (message.isIncome) TransactionType.INCOME else TransactionType.EXPENSE,
        categoryId = categoryId,
        accountId = state.accounts.firstOrNull()?.id,
        dateMillis = message.dateMillis ?: System.currentTimeMillis(),
        isPaid = true,
        notes = "Lançado pelo assistente",
      ),
    )
    val label = if (message.isIncome) "Receita" else "Despesa"
    messages.add(
      AgentChatMessage.Agent(
        "$label de ${CurrencyFormatter.formatCents(message.amountCents)} " +
          "lançada em ${message.categoryName}.",
      ),
    )
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
    shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
    modifier = Modifier.testTag("agent_chat_sheet"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .fillMaxHeight(0.88f)
        .padding(horizontal = 20.dp)
        .navigationBarsPadding(),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(20.dp),
          )
        }
        Column {
          Text(
            text = "Assistente",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = if (cloudEnabled) {
              "Comandos no aparelho · IA na nuvem como reserva"
            } else {
              "Comandos simples ativos · 100% no aparelho"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Spacer(Modifier.height(14.dp))

      LazyColumn(
        state = listState,
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        itemsIndexed(messages) { index, message ->
          when (message) {
            is AgentChatMessage.User -> ChatBubble(text = message.text, fromUser = true)
            is AgentChatMessage.Agent -> ChatBubble(
              text = message.text,
              fromUser = false,
              viaCloud = message.viaCloud,
            )
            is AgentChatMessage.Confirmation -> ConfirmationCard(
              message = message,
              onConfirm = { resolveConfirmation(index, confirmed = true) },
              onCancel = { resolveConfirmation(index, confirmed = false) },
            )
          }
        }
        if (isThinking) {
          item {
            ChatBubble(text = "Pensando…", fromUser = false)
          }
        }
      }

      Spacer(Modifier.height(10.dp))

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        suggestionExamples.forEach { example ->
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(999.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant)
              .clickable { send(example) }
              .padding(horizontal = 14.dp, vertical = 8.dp),
          ) {
            Text(
              text = example,
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      Spacer(Modifier.height(10.dp))

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = input,
          onValueChange = { input = it },
          modifier = Modifier
            .weight(1f)
            .testTag("agent_input"),
          placeholder = { Text("Ex.: gastei 50 no mercado") },
          shape = RoundedCornerShape(24.dp),
          singleLine = true,
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
          keyboardActions = KeyboardActions(
            onSend = {
              send(input)
              input = ""
            },
          ),
        )
        Box(
          modifier = Modifier
            .size(50.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary)
            .clickable {
              send(input)
              input = ""
            }
            .testTag("agent_send_button"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.Send,
            contentDescription = "Enviar",
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(21.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun ChatBubble(text: String, fromUser: Boolean, viaCloud: Boolean = false) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = if (fromUser) Arrangement.End else Arrangement.Start,
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 300.dp)
        .clip(
          RoundedCornerShape(
            topStart = 20.dp,
            topEnd = 20.dp,
            bottomStart = if (fromUser) 20.dp else 6.dp,
            bottomEnd = if (fromUser) 6.dp else 20.dp,
          ),
        )
        .background(
          if (fromUser) {
            MaterialTheme.colorScheme.primary
          } else {
            MaterialTheme.colorScheme.surfaceVariant
          },
        )
        .padding(horizontal = 16.dp, vertical = 11.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = if (fromUser) {
          MaterialTheme.colorScheme.onPrimary
        } else {
          MaterialTheme.colorScheme.onSurface
        },
      )
      if (viaCloud) {
        Text(
          text = "via nuvem",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.testTag("agent_via_cloud_badge"),
        )
      }
    }
  }
}

@Composable
private fun ConfirmationCard(
  message: AgentChatMessage.Confirmation,
  onConfirm: () -> Unit,
  onCancel: () -> Unit,
) {
  val dateLabel = remember(message.dateMillis) {
    val millis = message.dateMillis ?: System.currentTimeMillis()
    val formatted = SimpleDateFormat(
      "dd/MM/yyyy",
      Locale.Builder().setLanguage("pt").setRegion("BR").build(),
    ).format(Date(millis))
    val day = Calendar.getInstance().apply { timeInMillis = millis }
    val today = Calendar.getInstance()
    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    fun sameDay(a: Calendar, b: Calendar): Boolean =
      a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
        a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
    when {
      sameDay(day, today) -> "Hoje ($formatted)"
      sameDay(day, yesterday) -> "Ontem ($formatted)"
      else -> formatted
    }
  }
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(24.dp))
      .border(
        width = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant,
        shape = RoundedCornerShape(24.dp),
      )
      .background(MaterialTheme.colorScheme.surface)
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Text(
      text = if (message.isIncome) "Confirmar receita?" else "Confirmar despesa?",
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
    )
    ConfirmationRow("Valor", CurrencyFormatter.formatCents(message.amountCents))
    ConfirmationRow("Categoria", message.categoryName)
    ConfirmationRow("Descrição", message.title)
    ConfirmationRow("Data", dateLabel)
    if (message.viaCloud) {
      Text(
        text = "via nuvem",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.testTag("agent_via_cloud_badge"),
      )
    }

    Spacer(Modifier.height(4.dp))

    when (message.status) {
      ConfirmationStatus.PENDING -> Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = onCancel,
          modifier = Modifier
            .weight(1f)
            .testTag("agent_cancel_button"),
          shape = RoundedCornerShape(999.dp),
        ) {
          Text("Cancelar")
        }
        Button(
          onClick = onConfirm,
          modifier = Modifier
            .weight(1f)
            .testTag("agent_confirm_button"),
          shape = RoundedCornerShape(999.dp),
        ) {
          Text("Confirmar")
        }
      }
      ConfirmationStatus.CONFIRMED -> Text(
        text = "Lançado ✓",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
      )
      ConfirmationStatus.CANCELLED -> Text(
        text = "Cancelado",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun ConfirmationRow(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = FontWeight.SemiBold,
    )
  }
}

/** Respostas de leitura com dados reais do estado atual do app. */
private fun answerFor(action: AgentAction, state: FinanceUiState): String {
  val monthLabel = DateUtils.formatMonthYear(state.selectedYear, state.selectedMonth)

  fun transactionsFor(period: AgentPeriod?): List<Transaction> =
    if (period == null) {
      state.monthTransactions
    } else {
      state.allTransactions.filter { tx ->
        val cal = Calendar.getInstance().apply { timeInMillis = tx.dateMillis }
        cal.get(Calendar.YEAR) == period.year &&
          cal.get(Calendar.MONTH) + 1 == period.month
      }
    }

  fun labelFor(period: AgentPeriod?): String =
    if (period == null) {
      monthLabel
    } else {
      DateUtils.formatMonthYear(period.year, period.month)
    }

  return when (action) {
    is AgentAction.ShowBalance -> {
      val txs = transactionsFor(action.period)
      val expense = txs
        .filter { it.type == TransactionType.EXPENSE }
        .sumOf { it.amountCents }
      val income = txs
        .filter { it.type == TransactionType.INCOME }
        .sumOf { it.amountCents }
      buildString {
        appendLine("Em ${labelFor(action.period)}:")
        appendLine("• Gasto mensal: ${CurrencyFormatter.formatCents(expense)}")
        appendLine("• Receitas: ${CurrencyFormatter.formatCents(income)}")
        append("• Saldo do mês: ${CurrencyFormatter.formatCents(income - expense)}")
      }
    }
    is AgentAction.ShowCategorySpending -> {
      val category = state.categories.firstOrNull { it.name == action.categoryName }
      if (category == null) {
        "Não encontrei a categoria ${action.categoryName}."
      } else {
        val spent = transactionsFor(action.period)
          .filter { it.type == TransactionType.EXPENSE && it.categoryId == category.id }
          .sumOf { it.amountCents }
        val budgetNote = if (category.monthlyBudgetCents > 0L) {
          " de um orçamento de ${CurrencyFormatter.formatCents(category.monthlyBudgetCents)}"
        } else {
          ""
        }
        "Você gastou ${CurrencyFormatter.formatCents(spent)} com " +
          "${category.name} em ${labelFor(action.period)}$budgetNote."
      }
    }
    AgentAction.ShowGoals -> {
      if (state.goals.isEmpty()) {
        "Você ainda não tem metas cadastradas. Crie uma na tela de Metas."
      } else {
        buildString {
          appendLine("Suas metas:")
          state.goals.forEach { goal ->
            val percent = if (goal.targetCents > 0L) {
              (goal.savedCents * 100 / goal.targetCents).toInt()
            } else {
              0
            }
            val remaining = (goal.targetCents - goal.savedCents).coerceAtLeast(0L)
            appendLine(
              "• ${goal.title}: ${CurrencyFormatter.formatCents(goal.savedCents)} " +
                "de ${CurrencyFormatter.formatCents(goal.targetCents)} ($percent%) — " +
                "faltam ${CurrencyFormatter.formatCents(remaining)}",
            )
          }
        }.trimEnd()
      }
    }
    AgentAction.ShowHistory -> {
      val recent = state.allTransactions
        .sortedByDescending { it.dateMillis }
        .take(5)
      if (recent.isEmpty()) {
        "Nenhum lançamento ainda."
      } else {
        val dateFormat = SimpleDateFormat(
          "dd/MM",
          Locale.Builder().setLanguage("pt").setRegion("BR").build(),
        )
        buildString {
          appendLine("Últimos lançamentos:")
          recent.forEach { tx ->
            val sign = if (tx.type == TransactionType.INCOME) "+" else "-"
            appendLine(
              "• ${dateFormat.format(Date(tx.dateMillis))} · ${tx.title} · " +
                "$sign${CurrencyFormatter.formatCents(tx.amountCents)}",
            )
          }
        }.trimEnd()
      }
    }
    AgentAction.ShowBudgetAlerts -> {
      val alerts = state.budgetAlerts
      if (alerts.isEmpty()) {
        "Nenhum orçamento estourado ou perto do limite em $monthLabel. 🎉"
      } else {
        buildString {
          appendLine("Atenção aos orçamentos em $monthLabel:")
          alerts.forEach { alert ->
            val percent = (alert.ratio * 100).toInt()
            appendLine(
              "• ${alert.category.name}: ${CurrencyFormatter.formatCents(alert.spentCents)} " +
                "de ${CurrencyFormatter.formatCents(alert.budgetCents)} ($percent%)",
            )
          }
        }.trimEnd()
      }
    }
    else -> HELP_TEXT
  }
}
