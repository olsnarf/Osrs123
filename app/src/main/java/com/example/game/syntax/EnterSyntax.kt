package com.example.game.syntax

/**
 * Port of com.elvarg.world.model.syntax.EnterSyntax and its concrete handlers:
 * BankX, WithdrawBankX, BuyX, SellX, PriceCheckX, TradeX, SearchBank, JoinClanChat.
 */
sealed class EnterSyntaxPrompt(
  val title: String,
  val hint: String,
  val isNumeric: Boolean,
  val handlerName: String,
) {
  data class BankX(val slot: Int, val itemId: Int, val itemName: String) :
    EnterSyntaxPrompt("Deposit X: $itemName", "Enter amount to bank", true, "BankX")

  data class WithdrawBankX(val itemId: Int, val itemName: String, val maxAmount: Int) :
    EnterSyntaxPrompt("Withdraw X: $itemName", "Max: $maxAmount", true, "WithdrawBankX")

  data class BuyX(val itemId: Int, val itemName: String, val price: Int) :
    EnterSyntaxPrompt("Buy X: $itemName", "$price gp each", true, "BuyX")

  data class SellX(val slot: Int, val itemId: Int, val itemName: String, val price: Int) :
    EnterSyntaxPrompt("Sell X: $itemName", "$price gp each", true, "SellX")

  data class PriceCheckX(val itemId: Int, val itemName: String) :
    EnterSyntaxPrompt("PriceCheck X: $itemName", "Enter quantity to appraise", true, "PriceCheckX")

  data class TradeX(val itemId: Int, val itemName: String) :
    EnterSyntaxPrompt("Trade X: $itemName", "Enter quantity to offer", true, "TradeX")

  data object SearchBank :
    EnterSyntaxPrompt("Search Bank", "Enter item name or ID", false, "SearchBank")

  data object JoinClanChat :
    EnterSyntaxPrompt("Join Clan Chat", "Enter clan channel name", false, "JoinClanChat")
}
