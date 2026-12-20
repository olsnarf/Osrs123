package com.example.game.dialogue

/** Direct port of com.elvarg.world.model.dialogue.DialogueType */
enum class DialogueType {
  OPTION,
  STATEMENT,
  NPC_STATEMENT,
  ITEM_STATEMENT,
  PLAYER_STATEMENT,
}

/** Direct port of com.elvarg.world.model.dialogue.DialogueExpression with exact animation IDs */
enum class DialogueExpression(val animationId: Int) {
  HAPPY(588),
  CALM(589),
  CALM_2(590),
  DEFAULT(591),
  EVIL(592),
  EVIL_2(593),
  EVIL_DELIGHTED(594),
  ANNOYED(595),
  DISTRESSED(596),
  DISTRESSED_2(597),
  CRYING_ALMOST(598),
  SAD_HEAD_BOW(599),
  SLEEPY(600),
  LAUGHING(605),
  SAD(610),
  ANGRY(614),
}

data class DialogueStep(
  val id: String,
  val type: DialogueType,
  val speakerName: String = "",
  val npcId: Int = -1,
  val itemId: Int = -1,
  val expression: DialogueExpression = DialogueExpression.CALM,
  val lines: List<String>,
  val nextStep: DialogueStep? = null,
  val options: List<DialogueOption> = emptyList(),
)

data class DialogueOption(
  val label: String,
  val actionKey: String,
)

/**
 * Matches real dialogues.json entries from olsnarf/Osrs-317 (Edgeville Emblem Trader #315,
 * Mage #3309, Ranger #1576, Warrior #1158, plus Bank, General Store, Healer, and Glory).
 */
object DialogueScripts {
  fun emblemTrader(alreadySkulled: Boolean): DialogueStep =
    DialogueStep(
      id = "dlg_0",
      type = DialogueType.NPC_STATEMENT,
      speakerName = "Emblem trader",
      npcId = 315,
      expression = DialogueExpression.DEFAULT,
      lines = listOf(
        "Hello there, do you need anything?",
        "If you find any emblems, make sure",
        "to come to me. I'll buy them for PKP.",
      ),
      nextStep = DialogueStep(
        id = "dlg_1",
        type = DialogueType.OPTION,
        speakerName = "Emblem trader",
        npcId = 315,
        lines = listOf("Select an Option"),
        options = listOf(
          DialogueOption("Open PKP Shop", "open_shop_9"),
          DialogueOption("Sell Emblems", "sell_emblems"),
          DialogueOption(if (alreadySkulled) "Remove Skull" else "Skull me", "toggle_skull"),
          DialogueOption("Cancel", "close"),
        ),
      ),
    )

  fun mageShop(): DialogueStep =
    DialogueStep(
      id = "dlg_6",
      type = DialogueType.OPTION,
      speakerName = "Mage",
      npcId = 3309,
      lines = listOf("Select an Option"),
      options = listOf(
        DialogueOption("Open Equipment Shop", "open_shop_2"),
        DialogueOption("Open Runes Shop", "open_shop_1"),
        DialogueOption("Cancel", "close"),
      ),
    )

  fun rangeShop(): DialogueStep =
    DialogueStep(
      id = "dlg_7",
      type = DialogueType.OPTION,
      speakerName = "Ranger",
      npcId = 1576,
      lines = listOf("Select an Option"),
      options = listOf(
        DialogueOption("Open Equipment Shop", "open_shop_4"),
        DialogueOption("Open Ammunition Shop", "open_shop_3"),
        DialogueOption("Cancel", "close"),
      ),
    )

  fun meleeShop(): DialogueStep =
    DialogueStep(
      id = "dlg_8",
      type = DialogueType.OPTION,
      speakerName = "Warrior",
      npcId = 1158,
      lines = listOf("Select an Option"),
      options = listOf(
        DialogueOption("Open Equipment Shop", "open_shop_5"),
        DialogueOption("Open Weapons Shop", "open_shop_6"),
        DialogueOption("Cancel", "close"),
      ),
    )

  fun banker(): DialogueStep =
    DialogueStep(
      id = "banker_intro",
      type = DialogueType.NPC_STATEMENT,
      speakerName = "Edgeville Banker",
      npcId = 398,
      expression = DialogueExpression.CALM,
      lines = listOf("Good day, how may I help you?"),
      nextStep = DialogueStep(
        id = "banker_options",
        type = DialogueType.OPTION,
        speakerName = "Edgeville Bank",
        lines = listOf("Choose an action"),
        options = listOf(
          DialogueOption("I'd like to access my bank account, please.", "open_bank"),
          DialogueOption("Open PvP Pure Store.", "open_shop_9"),
          DialogueOption("Nothing, thanks.", "close"),
        ),
      ),
    )

  fun shopkeeper(): DialogueStep =
    DialogueStep(
      id = "shop_intro",
      type = DialogueType.NPC_STATEMENT,
      speakerName = "Shop keeper",
      npcId = 506,
      expression = DialogueExpression.HAPPY,
      lines = listOf("Welcome to the Edgeville General Store!", "Looking for consumables or PK supplies?"),
      nextStep = DialogueStep(
        id = "shop_options",
        type = DialogueType.OPTION,
        speakerName = "Edgeville Stores",
        lines = listOf("Choose a store"),
        options = listOf(
          DialogueOption("Open Consumables Store", "open_shop_8"),
          DialogueOption("Open Jewelries Store", "open_shop_7"),
          DialogueOption("No thanks.", "close"),
        ),
      ),
    )

  fun healer(): DialogueStep =
    DialogueStep(
      id = "healer_intro",
      type = DialogueType.NPC_STATEMENT,
      speakerName = "Surgeon General Tafani",
      npcId = 3343,
      expression = DialogueExpression.HAPPY,
      lines = listOf("Let me restore your Hitpoints, Prayer,", "Special Attack energy, and Run energy!"),
      nextStep = DialogueStep(
        id = "healer_opt",
        type = DialogueType.OPTION,
        speakerName = "Restore Vitals",
        lines = listOf("Full Edgeville heal?"),
        options = listOf(
          DialogueOption("Heal me completely", "heal_full"),
          DialogueOption("No thanks.", "close"),
        ),
      ),
    )

  fun gloryRub(): DialogueStep =
    DialogueStep(
      id = "glory_rub",
      type = DialogueType.OPTION,
      speakerName = "Amulet of glory (4)",
      lines = listOf("Where would you like to teleport?"),
      options = listOf(
        DialogueOption("Edgeville Plaza (3091, 3503)", "tp_edgeville"),
        DialogueOption("Wilderness Ditch (3092, 3519)", "tp_ditch"),
        DialogueOption("Wilderness North (3092, 3525)", "tp_wildy"),
        DialogueOption("Edgeville Bank (3086, 3494)", "tp_bank"),
      ),
    )

  fun statement(title: String, vararg text: String): DialogueStep =
    DialogueStep(
      id = "stmt_${title.hashCode()}",
      type = DialogueType.STATEMENT,
      speakerName = title,
      lines = text.toList(),
    )
}
