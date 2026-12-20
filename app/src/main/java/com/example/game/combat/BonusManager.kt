package com.example.game.combat

import com.example.game.model.EquipmentSlot
import com.example.game.model.Item
import com.example.game.model.ItemBonusData
import com.example.game.model.ItemCategory
import com.example.game.model.SkillState
import com.example.game.model.SkillType
import kotlin.math.floor

/**
 * Direct port of com.elvarg.world.model.equipment.BonusManager and
 * com.elvarg.world.entity.combat.formula.DamageFormulas from olsnarf/Osrs-317.
 */
object BonusManager {
  const val ATTACK_STAB = 0
  const val ATTACK_SLASH = 1
  const val ATTACK_CRUSH = 2
  const val ATTACK_MAGIC = 3
  const val ATTACK_RANGE = 4

  const val DEFENCE_STAB = 0
  const val DEFENCE_SLASH = 1
  const val DEFENCE_CRUSH = 2
  const val DEFENCE_MAGIC = 3
  const val DEFENCE_RANGE = 4

  const val BONUS_STRENGTH = 0
  const val BONUS_PRAYER = 1

  const val INTERFACE_ID = 15106
  const val MELEE_MAXHIT_FRAME = 15115
  const val RANGED_MAXHIT_FRAME = 15116
  const val MAGIC_MAXHIT_FRAME = 15117

  val FRAME_LABELS = listOf(
    1675 to "Stab", 1676 to "Slash", 1677 to "Crush", 1678 to "Magic", 1679 to "Range",
    1680 to "Stab", 1681 to "Slash", 1682 to "Crush", 1683 to "Magic", 1684 to "Range",
    1686 to "Strength", 1687 to "Prayer",
  )

  private val itemMetaMap = mapOf(
    // Currency & Consumables (from Elvarg startKit & Consumables Store)
    995 to ItemBonusData(category = ItemCategory.CURRENCY, stackable = true, value = 1, examine = "Lovely money!"),
    315 to ItemBonusData(category = ItemCategory.FOOD, healAmount = 3, value = 15, examine = "Some nicely cooked shrimps."),
    379 to ItemBonusData(category = ItemCategory.FOOD, healAmount = 12, value = 180, examine = "This looks tricky to eat."),
    385 to ItemBonusData(category = ItemCategory.FOOD, healAmount = 20, value = 820, examine = "I'd better be careful eating this."),
    386 to ItemBonusData(category = ItemCategory.FOOD, healAmount = 20, stackable = true, value = 820, examine = "Noted sharks for PK trips."),
    391 to ItemBonusData(category = ItemCategory.FOOD, healAmount = 22, value = 1100, examine = "A giant manta ray."),
    3144 to ItemBonusData(category = ItemCategory.FOOD, healAmount = 18, value = 950, examine = "A cooked karambwan."),
    526 to ItemBonusData(category = ItemCategory.BONES, value = 5, examine = "Bones are for burying!"),
    12746 to ItemBonusData(category = ItemCategory.MISC, value = 50000, examine = "A mysterious emblem. Sell it to the Emblem Trader."),

    // Ammo & Noted supplies (from startKit)
    9244 to ItemBonusData(slot = EquipmentSlot.AMMO, category = ItemCategory.RESOURCE, stackable = true, strengthBonus = 117, value = 1500, examine = "Dragonstone bolts (e)."),
    11212 to ItemBonusData(slot = EquipmentSlot.AMMO, category = ItemCategory.RESOURCE, stackable = true, strengthBonus = 60, value = 1200, examine = "Deadly dragon arrows."),
    892 to ItemBonusData(slot = EquipmentSlot.AMMO, category = ItemCategory.RESOURCE, stackable = true, strengthBonus = 49, value = 200, examine = "Rune arrows."),
    2431 to ItemBonusData(category = ItemCategory.MISC, stackable = true, value = 1200, examine = "Saradomin brew (noted)."),
    2435 to ItemBonusData(category = ItemCategory.MISC, stackable = true, value = 1200, examine = "Prayer potion (noted)."),
    2437 to ItemBonusData(category = ItemCategory.MISC, stackable = true, value = 1200, examine = "Super attack potion (noted)."),
    2441 to ItemBonusData(category = ItemCategory.MISC, stackable = true, value = 1200, examine = "Super strength potion (noted)."),
    2443 to ItemBonusData(category = ItemCategory.MISC, stackable = true, value = 1200, examine = "Super defence potion (noted)."),
    2445 to ItemBonusData(category = ItemCategory.MISC, stackable = true, value = 1200, examine = "Ranging potion (noted)."),
    3041 to ItemBonusData(category = ItemCategory.MISC, stackable = true, value = 1200, examine = "Magic potion (noted)."),

    // Core Melee & Spec Weapons (real CombatSpecial IDs)
    1277 to ItemBonusData(slot = EquipmentSlot.WEAPON, category = ItemCategory.WEAPON, attackBonuses = intArrayOf(4, 3, -2, 0, 0), strengthBonus = 5, value = 26, examine = "A razor sharp sword.", attackSpeedTicks = 4),
    1321 to ItemBonusData(slot = EquipmentSlot.WEAPON, category = ItemCategory.WEAPON, attackBonuses = intArrayOf(1, 7, -2, 0, 0), strengthBonus = 6, value = 32, examine = "A vicious, curved sword.", attackSpeedTicks = 4),
    1333 to ItemBonusData(slot = EquipmentSlot.WEAPON, category = ItemCategory.WEAPON, attackBonuses = intArrayOf(7, 45, -2, 0, 0), strengthBonus = 44, value = 15360, examine = "A vicious, curved rune sword.", attackSpeedTicks = 4),
    4587 to ItemBonusData(slot = EquipmentSlot.WEAPON, category = ItemCategory.WEAPON, attackBonuses = intArrayOf(8, 67, -2, 0, 0), strengthBonus = 66, value = 100000, examine = "A vicious, curved dragon sword.", attackSpeedTicks = 4),
    1215 to ItemBonusData(slot = EquipmentSlot.WEAPON, category = ItemCategory.WEAPON, attackBonuses = intArrayOf(40, 25, -4, 1, 0), strengthBonus = 40, value = 30000, examine = "A powerful dragon dagger.", attackSpeedTicks = 4),
    5698 to ItemBonusData(slot = EquipmentSlot.WEAPON, category = ItemCategory.WEAPON, attackBonuses = intArrayOf(40, 25, -4, 1, 0), strengthBonus = 40, value = 45000, examine = "A poisoned dragon dagger (p++).", attackSpeedTicks = 4),
    1305 to ItemBonusData(slot = EquipmentSlot.WEAPON, category = ItemCategory.WEAPON, attackBonuses = intArrayOf(58, 69, -2, 0, 0), strengthBonus = 71, value = 100000, examine = "A heavy dragon longsword.", attackSpeedTicks = 5),
    1434 to ItemBonusData(slot = EquipmentSlot.WEAPON, category = ItemCategory.WEAPON, attackBonuses = intArrayOf(20, -2, 60, 0, 0), strengthBonus = 55, prayerBonus = 5, value = 50000, examine = "A spiked dragon mace.", attackSpeedTicks = 5),
    4151 to ItemBonusData(slot = EquipmentSlot.WEAPON, category = ItemCategory.WEAPON, attackBonuses = intArrayOf(0, 82, 0, 0, 0), strengthBonus = 82, value = 1200000, examine = "A weapon from the Abyss.", attackSpeedTicks = 4),
    12006 to ItemBonusData(slot = EquipmentSlot.WEAPON, category = ItemCategory.WEAPON, attackBonuses = intArrayOf(0, 90, 0, 0, 0), strengthBonus = 86, value = 2600000, examine = "A lethal abyssal tentacle.", attackSpeedTicks = 4),
    4153 to ItemBonusData(slot = EquipmentSlot.WEAPON, category = ItemCategory.WEAPON, attackBonuses = intArrayOf(0, 0, 81, 0, 0), strengthBonus = 79, value = 35000, examine = "Simplicity is often the most devastating.", attackSpeedTicks = 7),
    13652 to ItemBonusData(slot = EquipmentSlot.WEAPON, category = ItemCategory.WEAPON, attackBonuses = intArrayOf(41, 57, -4, 0, 0), strengthBonus = 56, value = 14000000, examine = "A set of sharp fighting claws.", attackSpeedTicks = 4),
    11802 to ItemBonusData(slot = EquipmentSlot.WEAPON, category = ItemCategory.WEAPON, attackBonuses = intArrayOf(0, 132, 80, 0, 0), strengthBonus = 132, prayerBonus = 8, value = 18500000, examine = "A very powerful godsword.", attackSpeedTicks = 6),
    11804 to ItemBonusData(slot = EquipmentSlot.WEAPON, category = ItemCategory.WEAPON, attackBonuses = intArrayOf(0, 132, 80, 0, 0), strengthBonus = 132, prayerBonus = 8, value = 11000000, examine = "A very powerful godsword.", attackSpeedTicks = 6),
    11806 to ItemBonusData(slot = EquipmentSlot.WEAPON, category = ItemCategory.WEAPON, attackBonuses = intArrayOf(0, 132, 80, 0, 0), strengthBonus = 132, prayerBonus = 8, value = 15500000, examine = "A very powerful godsword.", attackSpeedTicks = 6),
    11808 to ItemBonusData(slot = EquipmentSlot.WEAPON, category = ItemCategory.WEAPON, attackBonuses = intArrayOf(0, 132, 80, 0, 0), strengthBonus = 132, prayerBonus = 8, value = 7500000, examine = "A very powerful godsword.", attackSpeedTicks = 6),
    3204 to ItemBonusData(slot = EquipmentSlot.WEAPON, category = ItemCategory.WEAPON, attackBonuses = intArrayOf(95, 110, 0, -4, 0), strengthBonus = 118, value = 250000, examine = "A massive dragon halberd.", attackSpeedTicks = 7),

    // Ranged & Magic Weapons
    861 to ItemBonusData(slot = EquipmentSlot.WEAPON, category = ItemCategory.WEAPON, attackBonuses = intArrayOf(0, 0, 0, 0, 69), value = 2500, examine = "Short but effective.", attackSpeedTicks = 3),
    9185 to ItemBonusData(slot = EquipmentSlot.WEAPON, category = ItemCategory.WEAPON, attackBonuses = intArrayOf(0, 0, 0, 0, 90), value = 15000, examine = "A crossbow crafted from rune.", attackSpeedTicks = 5),
    11235 to ItemBonusData(slot = EquipmentSlot.WEAPON, category = ItemCategory.WEAPON, attackBonuses = intArrayOf(0, 0, 0, 0, 95), value = 900000, examine = "A terrifying bow made of obsidian.", attackSpeedTicks = 8),
    11785 to ItemBonusData(slot = EquipmentSlot.WEAPON, category = ItemCategory.WEAPON, attackBonuses = intArrayOf(0, 0, 0, 0, 100), prayerBonus = 1, value = 24000000, examine = "An ancient Armadyl crossbow.", attackSpeedTicks = 5),
    4675 to ItemBonusData(slot = EquipmentSlot.WEAPON, category = ItemCategory.WEAPON, attackBonuses = intArrayOf(10, -1, 40, 15, 0), defenceBonuses = intArrayOf(2, 3, 1, 15, 0), strengthBonus = 50, value = 80000, examine = "An ancient Zarosian staff.", attackSpeedTicks = 5),

    // Shields & Defenders (from startKit)
    1171 to ItemBonusData(slot = EquipmentSlot.SHIELD, category = ItemCategory.ARMOUR, defenceBonuses = intArrayOf(4, 5, 4, 0, 3), value = 20, examine = "A sturdy wooden shield."),
    1201 to ItemBonusData(slot = EquipmentSlot.SHIELD, category = ItemCategory.ARMOUR, defenceBonuses = intArrayOf(44, 48, 46, -1, 46), value = 32640, examine = "A sturdy kite shield forged from rune."),
    12954 to ItemBonusData(slot = EquipmentSlot.SHIELD, category = ItemCategory.ARMOUR, attackBonuses = intArrayOf(25, 24, 23, -3, -2), defenceBonuses = intArrayOf(25, 24, 23, -3, -2), strengthBonus = 6, value = 250000, examine = "A protective dragon defender."),

    // Rune Armour (from startKit)
    1163 to ItemBonusData(slot = EquipmentSlot.HEAD, category = ItemCategory.ARMOUR, defenceBonuses = intArrayOf(30, 32, 27, -1, 30), value = 21120, examine = "A full face helmet made of rune."),
    1127 to ItemBonusData(slot = EquipmentSlot.BODY, category = ItemCategory.ARMOUR, defenceBonuses = intArrayOf(82, 80, 72, -6, 80), value = 39000, examine = "Provides excellent protection."),
    1079 to ItemBonusData(slot = EquipmentSlot.LEGS, category = ItemCategory.ARMOUR, defenceBonuses = intArrayOf(51, 49, 47, -4, 49), value = 38400, examine = "These look pretty heavy."),

    // Mystic Set (from startKit)
    4089 to ItemBonusData(slot = EquipmentSlot.HEAD, category = ItemCategory.ARMOUR, attackBonuses = intArrayOf(0, 0, 0, 4, -2), defenceBonuses = intArrayOf(0, 0, 0, 4, 0), value = 15000, examine = "A blue mystic hat."),
    4091 to ItemBonusData(slot = EquipmentSlot.BODY, category = ItemCategory.ARMOUR, attackBonuses = intArrayOf(0, 0, 0, 20, -10), defenceBonuses = intArrayOf(0, 0, 0, 20, 0), value = 48000, examine = "A blue mystic robe top."),
    4093 to ItemBonusData(slot = EquipmentSlot.LEGS, category = ItemCategory.ARMOUR, attackBonuses = intArrayOf(0, 0, 0, 15, -7), defenceBonuses = intArrayOf(0, 0, 0, 15, 0), value = 32000, examine = "A blue mystic robe bottom."),
    4095 to ItemBonusData(slot = EquipmentSlot.HANDS, category = ItemCategory.ARMOUR, attackBonuses = intArrayOf(0, 0, 0, 4, -2), defenceBonuses = intArrayOf(0, 0, 0, 4, 0), value = 10000, examine = "Blue mystic gloves."),
    4097 to ItemBonusData(slot = EquipmentSlot.FEET, category = ItemCategory.ARMOUR, attackBonuses = intArrayOf(0, 0, 0, 3, -2), defenceBonuses = intArrayOf(0, 0, 0, 3, 0), value = 10000, examine = "Blue mystic boots."),

    // Black D'hide Set (from startKit)
    2503 to ItemBonusData(slot = EquipmentSlot.BODY, category = ItemCategory.ARMOUR, attackBonuses = intArrayOf(0, 0, 0, -15, 30), defenceBonuses = intArrayOf(47, 41, 45, 50, 55), value = 8500, examine = "Black dragonhide body."),
    2497 to ItemBonusData(slot = EquipmentSlot.LEGS, category = ItemCategory.ARMOUR, attackBonuses = intArrayOf(0, 0, 0, -10, 17), defenceBonuses = intArrayOf(28, 22, 24, 28, 31), value = 6500, examine = "Black dragonhide chaps."),
    2491 to ItemBonusData(slot = EquipmentSlot.HANDS, category = ItemCategory.ARMOUR, attackBonuses = intArrayOf(0, 0, 0, -10, 11), defenceBonuses = intArrayOf(5, 4, 6, 8, 2), value = 3500, examine = "Black dragonhide vambraces."),

    // Jewelry / Cape / Boots
    1712 to ItemBonusData(slot = EquipmentSlot.AMULET, category = ItemCategory.ARMOUR, attackBonuses = intArrayOf(10, 10, 10, 10, 10), defenceBonuses = intArrayOf(3, 3, 3, 3, 3), strengthBonus = 6, prayerBonus = 3, value = 17625, examine = "An enchanted dragonstone amulet."),
    1725 to ItemBonusData(slot = EquipmentSlot.AMULET, category = ItemCategory.ARMOUR, strengthBonus = 10, value = 2000, examine = "An amulet of strength."),
    6568 to ItemBonusData(slot = EquipmentSlot.CAPE, category = ItemCategory.ARMOUR, defenceBonuses = intArrayOf(15, 15, 15, 15, 15), value = 60000, examine = "A thick obsidian cape."),
    4131 to ItemBonusData(slot = EquipmentSlot.FEET, category = ItemCategory.ARMOUR, strengthBonus = 2, value = 12500, examine = "Boots forged from rune."),
    3105 to ItemBonusData(slot = EquipmentSlot.FEET, category = ItemCategory.ARMOUR, strengthBonus = 2, value = 45000, examine = "Boots designed for climbing."),
    2550 to ItemBonusData(slot = EquipmentSlot.RING, category = ItemCategory.ARMOUR, value = 1200, examine = "A ring of recoil."),

    // Tele-tabs
    8007 to ItemBonusData(category = ItemCategory.TELE_TAB, stackable = true, value = 500, examine = "Teleports you to Varrock."),
    8008 to ItemBonusData(category = ItemCategory.TELE_TAB, stackable = true, value = 500, examine = "Teleports you to Lumbridge."),
    8009 to ItemBonusData(category = ItemCategory.TELE_TAB, stackable = true, value = 500, examine = "Teleports you to Falador."),
    8010 to ItemBonusData(category = ItemCategory.TELE_TAB, stackable = true, value = 500, examine = "Teleports you to Camelot."),
    8011 to ItemBonusData(category = ItemCategory.TELE_TAB, stackable = true, value = 500, examine = "Teleports you to Ardougne."),
    8012 to ItemBonusData(category = ItemCategory.TELE_TAB, stackable = true, value = 500, examine = "Teleports you to the Watchtower."),
  )

  fun getItemMeta(itemId: Int): ItemBonusData = itemMetaMap[itemId] ?: ItemBonusData()

  data class BonusSnapshot(
    val attackBonus: IntArray = IntArray(5),
    val defenceBonus: IntArray = IntArray(5),
    val strengthBonus: Int = 0,
    val prayerBonus: Int = 0,
    val meleeMaxHit: Int = 1,
    val rangedMaxHit: Int = 0,
    val magicMaxHit: Int = 0,
  ) {
    fun formatDamageString(damage: Int): String = when {
      damage == 0 -> "---"
      damage <= 10 -> "$damage (low)"
      damage <= 25 -> "$damage (mid)"
      else -> "$damage (high)"
    }
  }

  /**
   * Uses Elvarg's exact DamageFormulas.calculateMaxMeleeHit formula:
   * base = (13 + effective + (strengthBonus / 8) + ((effective * strengthBonus) / 65)) / 11
   * multiplied by active CombatSpecial.strengthBonus when special is activated.
   */
  fun compute(
    equipment: Map<EquipmentSlot, Item>,
    skills: Map<SkillType, SkillState>,
    specialActive: Boolean = false,
  ): BonusSnapshot {
    val atk = IntArray(5)
    val def = IntArray(5)
    var str = 0
    var pray = 0

    equipment.values.forEach { item ->
      val meta = getItemMeta(item.id)
      for (i in 0 until 5) {
        atk[i] += meta.attackBonuses[i]
        def[i] += meta.defenceBonuses[i]
      }
      str += meta.strengthBonus
      pray += meta.prayerBonus
    }

    val weaponId = equipment[EquipmentSlot.WEAPON]?.id ?: 0
    val special = CombatSpecial.forWeaponId(weaponId)
    val strLvl = skills[SkillType.STRENGTH]?.currentLevel ?: 1
    val rangeLvl = skills[SkillType.RANGED]?.currentLevel ?: 1
    val magicLvl = skills[SkillType.MAGIC]?.currentLevel ?: 1

    val effectiveStr = (strLvl + 3).toDouble() // Aggressive/Accurate styleBonus = 3
    var meleeBase = (13.0 + effectiveStr + (str / 8.0) + ((effectiveStr * str) / 65.0)) / 11.0
    if (specialActive && special != null && !special.isRanged && special.strengthBonus > 1.0) {
      meleeBase *= special.strengthBonus
    }
    val meleeMax = floor(meleeBase).toInt().coerceAtLeast(1)

    val rangedMax = if (weaponId in listOf(841, 861, 9185, 11235, 11785)) {
      var rBase = 0.5 + (rangeLvl + 8) * (str.coerceAtLeast(atk[ATTACK_RANGE]) + 64) / 640.0
      if (specialActive && special != null && special.isRanged) {
        rBase *= special.strengthBonus
      }
      floor(rBase).toInt().coerceAtLeast(1)
    } else 0

    val magicMax = when {
      magicLvl >= 94 -> 30 // Ice Barrage
      magicLvl >= 75 -> 24
      magicLvl >= 59 -> 16
      magicLvl >= 41 -> 12
      magicLvl >= 17 -> 8
      magicLvl >= 1 -> 2
      else -> 0
    }

    return BonusSnapshot(
      attackBonus = atk,
      defenceBonus = def,
      strengthBonus = str,
      prayerBonus = pray,
      meleeMaxHit = meleeMax,
      rangedMaxHit = rangedMax,
      magicMaxHit = magicMax,
    )
  }

  fun combatLevel(skills: Map<SkillType, SkillState>): Int {
    val atk = skills[SkillType.ATTACK]?.maxLevel ?: 1
    val str = skills[SkillType.STRENGTH]?.maxLevel ?: 1
    val def = skills[SkillType.DEFENCE]?.maxLevel ?: 1
    val hp = skills[SkillType.HITPOINTS]?.maxLevel ?: 10
    val pray = skills[SkillType.PRAYER]?.maxLevel ?: 1
    val range = skills[SkillType.RANGED]?.maxLevel ?: 1
    val magic = skills[SkillType.MAGIC]?.maxLevel ?: 1

    val base = 0.25 * (def + hp + floor(pray / 2.0))
    val melee = 0.325 * (atk + str)
    val ranger = 0.325 * (floor(range * 1.5))
    val mage = 0.325 * (floor(magic * 1.5))
    return (base + maxOf(melee, ranger, mage)).toInt().coerceIn(3, 126)
  }
}
