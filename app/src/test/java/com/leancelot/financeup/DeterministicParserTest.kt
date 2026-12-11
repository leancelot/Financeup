package com.leancelot.financeup

import com.leancelot.financeup.core.agent.AgentAction
import com.leancelot.financeup.core.agent.AgentContext
import com.leancelot.financeup.core.agent.AgentLastQuery
import com.leancelot.financeup.core.agent.AgentPeriod
import com.leancelot.financeup.core.agent.DeterministicParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class DeterministicParserTest {

  private val categories = listOf(
    "Alimentação", "Moradia", "Transporte", "Saúde", "Lazer",
    "Assinaturas", "Contas e Boletos", "Outros", "Receitas",
  )

  /** Sexta-feira, 11/12/2026, meio-dia — data fixa para testes de data/período. */
  private val todayMillis: Long = Calendar.getInstance().apply {
    set(2026, Calendar.DECEMBER, 11, 12, 0, 0)
    set(Calendar.MILLISECOND, 0)
  }.timeInMillis

  private fun noonMillis(year: Int, month: Int, day: Int): Long =
    Calendar.getInstance().apply {
      set(year, month - 1, day, 12, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis

  private fun parse(
    text: String,
    context: AgentContext = AgentContext(),
  ): AgentAction =
    DeterministicParser.parse(text, categories, context, todayMillis)

  @Test
  fun `expense with plain number is whole reais and suggests category`() {
    val action = parse("gastei 50 no mercado")
    assertEquals(
      AgentAction.AddExpense(5000L, "Alimentação", "Mercado"),
      action,
    )
  }

  @Test
  fun `expense with decimal comma`() {
    val action = parse("paguei 89,90 na farmácia")
    assertEquals(
      AgentAction.AddExpense(8990L, "Saúde", "Farmácia"),
      action,
    )
  }

  @Test
  fun `income with thousands dot`() {
    val action = parse("recebi 1.200 de pix")
    assertEquals(
      AgentAction.AddIncome(120000L, "Receitas", "Pix"),
      action,
    )
  }

  @Test
  fun `income with mil multiplier`() {
    val action = parse("entrou meu salário de 5 mil")
    assertEquals(
      AgentAction.AddIncome(500000L, "Receitas", "Salário"),
      action,
    )
  }

  @Test
  fun `income plain salary`() {
    val action = parse("recebi 2000 de salário")
    assertEquals(
      AgentAction.AddIncome(200000L, "Receitas", "Salário"),
      action,
    )
  }

  @Test
  fun `expense object before amount`() {
    val action = parse("comprei um lanche de 25")
    assertEquals(
      AgentAction.AddExpense(2500L, "Alimentação", "Lanche"),
      action,
    )
  }

  @Test
  fun `amount extraction covers formats`() {
    assertEquals(5000L, DeterministicParser.extractAmountCents("gastei 50"))
    assertEquals(8990L, DeterministicParser.extractAmountCents("paguei 89,90"))
    assertEquals(120000L, DeterministicParser.extractAmountCents("recebi 1.200"))
    assertEquals(123456L, DeterministicParser.extractAmountCents("paguei 1.234,56"))
    assertEquals(500000L, DeterministicParser.extractAmountCents("salario de 5 mil"))
    assertEquals(150000L, DeterministicParser.extractAmountCents("recebi 1,5 mil"))
    assertEquals(null, DeterministicParser.extractAmountCents("gastei no mercado"))
  }

  @Test
  fun `write command without amount asks instead of inventing`() {
    assertEquals(
      AgentAction.MissingAmount(isIncome = false),
      parse("gastei no mercado"),
    )
    assertEquals(
      AgentAction.MissingAmount(isIncome = true),
      parse("recebi meu salário"),
    )
  }

  @Test
  fun `month spending question is balance query`() {
    assertEquals(
      AgentAction.ShowBalance(AgentPeriod(2026, 12)),
      parse("quanto gastei esse mês?"),
    )
    assertEquals(AgentAction.ShowBalance(), parse("qual meu saldo?"))
  }

  @Test
  fun `category spending question`() {
    assertEquals(
      AgentAction.ShowCategorySpending("Alimentação"),
      parse("quanto gastei com alimentação?"),
    )
    assertEquals(
      AgentAction.ShowCategorySpending("Lazer", AgentPeriod(2026, 12)),
      parse("quanto gastei em lazer esse mês?"),
    )
  }

  @Test
  fun `goals history and budget queries`() {
    assertEquals(AgentAction.ShowGoals, parse("como estão minhas metas?"))
    assertEquals(AgentAction.ShowGoals, parse("mostra minhas metas"))
    assertEquals(AgentAction.ShowHistory, parse("últimos lançamentos"))
    assertEquals(AgentAction.ShowBudgetAlerts, parse("estourei algum orçamento?"))
  }

  @Test
  fun `unknown and help commands`() {
    assertEquals(AgentAction.Unknown, parse("faz um café pra mim"))
    assertEquals(AgentAction.Help, parse("ajuda"))
    assertTrue(parse("") is AgentAction.Unknown)
  }

  @Test
  fun `explicit user category wins over keyword`() {
    val custom = categories + "Pets"
    val action = DeterministicParser.parse("gastei 80 com pets", custom)
    assertEquals(
      AgentAction.AddExpense(8000L, "Pets", "Pets"),
      action,
    )
  }

  @Test
  fun `slang verbs for expense and income`() {
    assertEquals(
      AgentAction.AddExpense(8000L, "Alimentação", "Lanche"),
      parse("torrei 80 no lanche"),
    )
    assertEquals(
      AgentAction.AddIncome(50000L, "Receitas", "Freela"),
      parse("caiu 500 do freela"),
    )
    assertEquals(
      AgentAction.AddIncome(30000L, "Receitas", "Pix"),
      parse("pingou 300 de pix"),
    )
    val saiu = parse("saiu uma grana do mercado, 120")
    assertEquals(
      AgentAction.AddExpense(12000L, "Alimentação", "Mercado"),
      saiu,
    )
  }

  @Test
  fun `typos in keywords and categories still parse`() {
    assertEquals(
      AgentAction.ShowBalance(AgentPeriod(2026, 12)),
      parse("qanto gastei esse mes?"),
    )
    val expense = parse("gastei 50 no mercaod") as AgentAction.AddExpense
    assertEquals("Alimentação", expense.categoryName)
    assertEquals(5000L, expense.amountCents)
    assertEquals(
      AgentAction.ShowCategorySpending("Alimentação"),
      parse("quanto gastei com alimentasao?"),
    )
  }

  @Test
  fun `relative dates on write commands`() {
    assertEquals(
      AgentAction.AddExpense(4000L, "Outros", "Outros", noonMillis(2026, 12, 10)),
      parse("gastei 40 ontem"),
    )
    val anteontem = parse("paguei 60 de uber anteontem")
    assertTrue(anteontem is AgentAction.AddExpense)
    assertEquals(noonMillis(2026, 12, 9), (anteontem as AgentAction.AddExpense).dateMillis)
    // 11/12/2026 é sexta; "sexta passada" = 04/12/2026.
    val sexta = parse("gastei 25 no lanche sexta passada")
    assertTrue(sexta is AgentAction.AddExpense)
    assertEquals(noonMillis(2026, 12, 4), (sexta as AgentAction.AddExpense).dateMillis)
    // "dia 5" não pode ser lido como valor.
    val dia5 = parse("dia 5 paguei 200 de boleto") as AgentAction.AddExpense
    assertEquals(20000L, dia5.amountCents)
    assertEquals(noonMillis(2026, 12, 5), dia5.dateMillis)
    // "dia 20" ainda não chegou em dezembro: vale novembro.
    val dia20 = parse("recebi 1000 de salário dia 20") as AgentAction.AddIncome
    assertEquals(noonMillis(2026, 11, 20), dia20.dateMillis)
  }

  @Test
  fun `period queries with last month and month name`() {
    assertEquals(
      AgentAction.ShowBalance(AgentPeriod(2026, 11)),
      parse("quanto gastei mês passado?"),
    )
    assertEquals(
      AgentAction.ShowCategorySpending("Lazer", AgentPeriod(2026, 11)),
      parse("quanto gastei em lazer em novembro?"),
    )
  }

  @Test
  fun `follow ups reuse conversation context`() {
    val categoryContext = AgentContext(
      AgentLastQuery.Category("Alimentação", AgentPeriod(2026, 12)),
    )
    assertEquals(
      AgentAction.ShowCategorySpending("Alimentação", AgentPeriod(2026, 11)),
      parse("e no mês passado?", categoryContext),
    )
    assertEquals(
      AgentAction.ShowCategorySpending("Lazer", AgentPeriod(2026, 12)),
      parse("e em lazer?", categoryContext),
    )

    val balanceContext = AgentContext(
      AgentLastQuery.Balance(AgentPeriod(2026, 11)),
    )
    assertEquals(
      AgentAction.ShowBalance(AgentPeriod(2026, 12)),
      parse("e esse mês?", balanceContext),
    )
    assertEquals(
      AgentAction.ShowCategorySpending("Saúde", AgentPeriod(2026, 11)),
      parse("e em saúde?", balanceContext),
    )
  }

  @Test
  fun `quantity before amount is not the amount`() {
    assertEquals(
      AgentAction.AddExpense(8000L, "Alimentação", "Pizza"),
      parse("comprei 2 pizzas por 80 reais"),
    )
    val parcelas = parse("paguei 3 parcelas de 100") as AgentAction.AddExpense
    assertEquals(10000L, parcelas.amountCents)
  }

  @Test
  fun `income question is balance query`() {
    assertEquals(
      AgentAction.ShowBalance(AgentPeriod(2026, 12)),
      parse("quanto recebi esse mês?"),
    )
    assertEquals(
      AgentAction.ShowBalance(AgentPeriod(2026, 12)),
      parse("quanto ganhei esse mês?"),
    )
  }

  @Test
  fun `vendi is income verb`() {
    assertEquals(
      AgentAction.AddIncome(15000L, "Receitas", "Produto"),
      parse("vendi um produto por 150"),
    )
  }
}
