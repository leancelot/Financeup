package com.leancelot.financeup.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Subscriptions
import androidx.compose.ui.graphics.vector.ImageVector

fun categoryIconFor(iconKey: String): ImageVector = when (iconKey) {
  "restaurant" -> Icons.Outlined.Restaurant
  "home" -> Icons.Outlined.Home
  "directions_car" -> Icons.Outlined.DirectionsCar
  "medical_services" -> Icons.Outlined.MedicalServices
  "celebration" -> Icons.Outlined.Celebration
  "subscriptions" -> Icons.Outlined.Subscriptions
  "receipt_long" -> Icons.AutoMirrored.Outlined.ReceiptLong
  "payments" -> Icons.Outlined.Payments
  "account_balance" -> Icons.Outlined.AccountBalance
  "account_balance_wallet" -> Icons.Outlined.AccountBalanceWallet
  "savings" -> Icons.Outlined.Savings
  "credit_card" -> Icons.Outlined.CreditCard
  else -> Icons.Outlined.Category
}
