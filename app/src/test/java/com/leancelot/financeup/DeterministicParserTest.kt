package com.leancelot.financeup

import com.leancelot.financeup.core.agent.AgentAction
import com.leancelot.financeup.core.agent.DeterministicParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeterministicParserTest {

  private val categories = listOf(
    "Alimentação", "Moradia", "Transporte", "Saúde", "Lazer",
    "Assinaturas", "Contas e Boletos", "Outros", "Receitas",
  )

  private fun parse(text: String): AgentAction =
    DeterministicParser.parse(text, categories)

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
    assertEquals(AgentAction.ShowBalance, parse("quanto gastei esse mês?"))
    assertEquals(AgentAction.ShowBalance, parse("qual meu saldo?"))
  }

  @Test
  fun `category spending question`() {
    assertEquals(
      AgentAction.ShowCategorySpending("Alimentação"),
      parse("quanto gastei com alimentação?"),
    )
    assertEquals(
      AgentAction.ShowCategorySpending("Lazer"),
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
}
