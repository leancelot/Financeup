package com.leancelot.financeup

import com.leancelot.financeup.core.agent.AgentAction
import com.leancelot.financeup.core.agent.AgentPeriod
import com.leancelot.financeup.core.agent.CloudActionValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class CloudActionValidatorTest {

  private val categories = listOf(
    "Alimentação", "Moradia", "Transporte", "Saúde", "Lazer",
    "Assinaturas", "Contas e Boletos", "Outros", "Receitas",
  )

  /** Sexta-feira, 11/12/2026, meio-dia. */
  private val todayMillis: Long = Calendar.getInstance().apply {
    set(2026, Calendar.DECEMBER, 11, 12, 0, 0)
    set(Calendar.MILLISECOND, 0)
  }.timeInMillis

  private fun validate(fields: Map<String, Any?>): AgentAction? =
    CloudActionValidator.validate(fields, categories, todayMillis)

  @Test
  fun `valid expense from cloud`() {
    val action = validate(
      mapOf(
        "action" to "add_expense",
        "amountCents" to 2500L,
        "category" to "Alimentação",
        "title" to "Lanche",
        "dateIso" to "2026-12-10",
      ),
    )
    assertTrue(action is AgentAction.AddExpense)
    action as AgentAction.AddExpense
    assertEquals(2500L, action.amountCents)
    assertEquals("Alimentação", action.categoryName)
    assertEquals("Lanche", action.title)
    val expectedDate = Calendar.getInstance().apply {
      set(2026, Calendar.DECEMBER, 10, 12, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    assertEquals(expectedDate, action.dateMillis)
  }

  @Test
  fun `valid income and queries from cloud`() {
    assertEquals(
      AgentAction.AddIncome(50000L, "Receitas", "Freela"),
      validate(
        mapOf(
          "action" to "add_income",
          "amountCents" to 50000,
          "category" to "Receitas",
          "title" to "Freela",
        ),
      ),
    )
    assertEquals(
      AgentAction.ShowBalance(AgentPeriod(2026, 11)),
      validate(
        mapOf(
          "action" to "show_balance",
          "periodYear" to 2026,
          "periodMonth" to 11,
        ),
      ),
    )
    assertEquals(
      AgentAction.ShowCategorySpending("Lazer"),
      validate(
        mapOf(
          "action" to "show_category_spending",
          "category" to "Lazer",
        ),
      ),
    )
    assertEquals(AgentAction.ShowGoals, validate(mapOf("action" to "show_goals")))
    assertEquals(AgentAction.Help, validate(mapOf("action" to "help")))
  }

  @Test
  fun `category suggested by cloud is mapped to real category`() {
    // Sem acento e por palavra-chave do título.
    val action = validate(
      mapOf(
        "action" to "add_expense",
        "amountCents" to 12000L,
        "category" to "alimentacao",
        "title" to "Mercado",
      ),
    )
    assertTrue(action is AgentAction.AddExpense)
    assertEquals("Alimentação", (action as AgentAction.AddExpense).categoryName)

    val byTitle = validate(
      mapOf(
        "action" to "add_expense",
        "amountCents" to 8990L,
        "category" to "Farmácia",
        "title" to "Farmácia",
      ),
    )
    assertTrue(byTitle is AgentAction.AddExpense)
    assertEquals("Saúde", (byTitle as AgentAction.AddExpense).categoryName)
  }

  @Test
  fun `unknown action is rejected`() {
    assertNull(validate(mapOf("action" to "delete_transaction", "amountCents" to 100L)))
    assertNull(validate(mapOf("action" to "")))
    assertNull(validate(emptyMap()))
  }

  @Test
  fun `missing or absurd amount is rejected`() {
    assertNull(
      validate(
        mapOf(
          "action" to "add_expense",
          "category" to "Alimentação",
          "title" to "Mercado",
        ),
      ),
    )
    assertNull(
      validate(
        mapOf(
          "action" to "add_expense",
          "amountCents" to 0L,
          "category" to "Alimentação",
          "title" to "Mercado",
        ),
      ),
    )
    assertNull(
      validate(
        mapOf(
          "action" to "add_expense",
          "amountCents" to -500L,
          "category" to "Alimentação",
          "title" to "Mercado",
        ),
      ),
    )
    assertNull(
      validate(
        mapOf(
          "action" to "add_income",
          "amountCents" to 999_999_999_999L,
          "category" to "Receitas",
          "title" to "Salário",
        ),
      ),
    )
  }

  @Test
  fun `nonexistent category is rejected`() {
    assertNull(
      validate(
        mapOf(
          "action" to "add_expense",
          "amountCents" to 5000L,
          "category" to "Espaço",
          "title" to "Foguete",
        ),
      ),
    )
    assertNull(
      validate(
        mapOf(
          "action" to "show_category_spending",
          "category" to "Espaço",
        ),
      ),
    )
  }

  @Test
  fun `invalid period is rejected and future date is ignored`() {
    assertNull(
      validate(
        mapOf(
          "action" to "show_balance",
          "periodYear" to 2026,
          "periodMonth" to 13,
        ),
      ),
    )
    val action = validate(
      mapOf(
        "action" to "add_expense",
        "amountCents" to 2500L,
        "category" to "Alimentação",
        "title" to "Lanche",
        "dateIso" to "2027-01-01",
      ),
    )
    assertTrue(action is AgentAction.AddExpense)
    assertNull((action as AgentAction.AddExpense).dateMillis)
  }
}
