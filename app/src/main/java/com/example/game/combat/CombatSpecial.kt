package com.example.game.combat

/**
 * Direct port of com.elvarg.world.entity.combat.CombatSpecial from olsnarf/Osrs-317.
 * Preserves exact weapon IDs, drain amounts, strength multipliers, accuracy multipliers,
 * and hit counts for all 17 special attacks.
 */
enum class CombatSpecial(
  val displayName: String,
  val identifiers: IntArray,
  val drainAmount: Int,
  val strengthBonus: Double,
  val accuracyBonus: Double,
  val hitCount: Int,
  val weaponInterfaceName: String,
  val isRanged: Boolean = false,
  val isInstant: Boolean = false,
) {
  ABYSSAL_WHIP("Energy Drain", intArrayOf(4151, 21371, 15441, 15442, 15443, 15444), 50, 1.04, 1.0, 1, "WHIP"),
  ABYSSAL_TENTACLE("Binding Tentacle", intArrayOf(12006), 50, 1.04, 1.0, 1, "WHIP"),
  BARRELCHEST_ANCHOR("Sunder", intArrayOf(10887), 50, 1.22, 1.35, 1, "WARHAMMER"),
  DRAGON_SCIMITAR("Sever", intArrayOf(4587), 55, 1.08, 1.1, 1, "SCIMITAR"),
  DRAGON_LONGSWORD("Cleave", intArrayOf(1305), 25, 1.31, 1.33, 1, "LONGSWORD"),
  DRAGON_MACE("Shatter", intArrayOf(1434), 25, 1.61, 1.25, 1, "MACE"),
  ARMADYL_GODSWORD("The Judgment", intArrayOf(11802), 50, 1.57, 1.63, 1, "TWO_HANDED_SWORD"),
  SARADOMIN_GODSWORD("Healing Blade", intArrayOf(11806), 50, 1.27, 1.5, 1, "TWO_HANDED_SWORD"),
  BANDOS_GODSWORD("Warstrike", intArrayOf(11804), 100, 1.22, 1.4, 1, "TWO_HANDED_SWORD"),
  ZAMORAK_GODSWORD("Ice Cleave", intArrayOf(11808), 50, 1.15, 1.4, 1, "TWO_HANDED_SWORD"),
  DRAGON_HALBERD("Sweep", intArrayOf(3204), 30, 1.0, 1.19, 2, "HALBERD"),
  DRAGON_DAGGER("Puncture", intArrayOf(1215, 1231, 5680, 5698), 25, 1.35, 1.25, 2, "DAGGER"),
  GRANITE_MAUL("Quick Smash", intArrayOf(4153), 50, 1.12, 1.18, 1, "GRANITE_MAUL", isInstant = true),
  DRAGON_CLAWS("Slice and Dice", intArrayOf(13652), 50, 1.18, 1.5, 4, "CLAWS"),
  MAGIC_SHORTBOW("Snapshot", intArrayOf(861), 55, 1.03, 1.2, 2, "SHORTBOW", isRanged = true),
  DARK_BOW("Descent of Darkness", intArrayOf(11235), 55, 1.29, 1.22, 2, "LONGBOW", isRanged = true),
  ARMADYL_CROSSBOW("Armadyl Eye", intArrayOf(11785), 40, 1.30, 2.0, 1, "CROSSBOW", isRanged = true);

  companion object {
    fun forWeaponId(itemId: Int): CombatSpecial? =
      entries.firstOrNull { special -> itemId in special.identifiers }
  }
}
