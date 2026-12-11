package com.leancelot.financeup.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.ui.graphics.vector.ImageVector

fun categoryIconFor(iconKey: String): ImageVector = when (iconKey) {
  "restaurant" -> Icons.Rounded.Restaurant
  "home" -> Icons.Rounded.Home
  "directions_car" -> Icons.Rounded.DirectionsCar
  "medical_services" -> Icons.Rounded.MedicalServices
  "celebration" -> Icons.Rounded.Celebration
  "subscriptions" -> Icons.Rounded.Subscriptions
  "receipt_long" -> Icons.AutoMirrored.Rounded.ReceiptLong
  "payments" -> Icons.Rounded.Payments
  "account_balance" -> Icons.Rounded.AccountBalance
  "account_balance_wallet" -> Icons.Rounded.AccountBalanceWallet
  "savings" -> Icons.Rounded.Savings
  "credit_card" -> Icons.Rounded.CreditCard
  else -> Icons.Rounded.Category
}
