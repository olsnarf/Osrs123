package com.example.game.model

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow

data class Position(
  val x: Int,
  val y: Int,
  val z: Int = 0,
) {
  val regionX: Int get() = (x shr 3) - 6
  val regionY: Int get() = (y shr 3) - 6
  val regionId: Int get() = ((x shr 6) shl 8) or (y shr 6)
  val chunkX: Int get() = x shr 3
  val chunkY: Int get() = y shr 3

  fun isWithinDistance(other: Position, distance: Int): Boolean {
    if (z != other.z) return false
    return abs(x - other.x) <= distance && abs(y - other.y) <= distance
  }

  fun distanceTo(other: Position): Int = max(abs(x - other.x), abs(y - other.y))

  fun transform(dx: Int, dy: Int, dz: Int = 0): Position = Position(x + dx, y + dy, z + dz)

  override fun toString(): String = "($x, $y, $z)"
}

enum class Direction(val dx: Int, val dy: Int, val rsValue: Int) {
  NONE(0, 0, -1),
  NORTH_WEST(-1, 1, 0),
  NORTH(0, 1, 1),
  NORTH_EAST(1, 1, 2),
  WEST(-1, 0, 3),
  EAST(1, 0, 4),
  SOUTH_WEST(-1, -1, 5),
  SOUTH(0, -1, 6),
  SOUTH_EAST(1, -1, 7);

  companion object {
    fun between(from: Position, to: Position): Direction {
      val dx = (to.x - from.x).coerceIn(-1, 1)
      val dy = (to.y - from.y).coerceIn(-1, 1)
      return entries.firstOrNull { it.dx == dx && it.dy == dy } ?: NONE
    }
  }
}

enum class MovementStatus {
  NONE,
  MOVING,
  DISABLED,
}

/** Direct port of com.elvarg.world.model.Hitmask */
enum class Hitmask {
  RED,
  CRITICAL,
  RED2,
  LIGHT_YELLOW,
  DARK_PURPLE,
  DARK_RED,
  DARK_CRIT,
  DARK_GREEN,
  NONE,
}

/** Direct port of com.elvarg.world.model.GraphicHeight */
enum class GraphicHeight {
  LOW,
  MIDDLE,
  HIGH,
}

data class Animation(val id: Int, val delay: Int = 0) {
  companion object {
    val DEFAULT_RESET_ANIMATION = Animation(65535)
  }
}

data class Graphic(
  val id: Int,
  val delay: Int = 0,
  val height: GraphicHeight = GraphicHeight.LOW,
)

/** Direct port of com.elvarg.world.model.ItemRarity */
enum class ItemRarity {
  COMMON,
  UNCOMMON,
  RARE,
  VERY_RARE,
}

/** Direct port of com.elvarg.world.model.Item */
data class Item(
  val id: Int,
  val amount: Int = 1,
) {
  val isValid: Boolean get() = id > 0 && amount > 0
}

/** Direct port of com.elvarg.world.model.GroundItem */
data class GroundItem(
  val uid: Long,
  val item: Item,
  val name: String,
  val position: Position,
  val owner: String,
  val fromIp: String = "127.0.0.1",
  var isGlobal: Boolean = false,
  var showDelay: Int = 200,
  var goGlobal: Boolean = true,
  var globalTimer: Int = 100,
  var hasBeenPickedUp: Boolean = false,
)

enum class EquipmentSlot(val label: String, val slotIndex: Int) {
  HEAD("Helm", 0),
  CAPE("Cape", 1),
  AMULET("Amulet", 2),
  WEAPON("Weapon", 3),
  BODY("Body", 4),
  SHIELD("Shield", 5),
  LEGS("Legs", 7),
  HANDS("Gloves", 9),
  FEET("Boots", 10),
  RING("Ring", 12),
  AMMO("Ammo", 13),
}

enum class ItemCategory {
  WEAPON,
  ARMOUR,
  FOOD,
  TELE_TAB,
  CURRENCY,
  BONES,
  RUNE,
  RESOURCE,
  MISC,
}

data class ItemBonusData(
  val slot: EquipmentSlot? = null,
  val category: ItemCategory = ItemCategory.MISC,
  val attackBonuses: IntArray = IntArray(5),
  val defenceBonuses: IntArray = IntArray(5),
  val strengthBonus: Int = 0,
  val prayerBonus: Int = 0,
  val healAmount: Int = 0,
  val value: Int = 10,
  val stackable: Boolean = false,
  val examine: String = "It's an old school item.",
  val attackSpeedTicks: Int = 4,
)

enum class SkillType(val id: Int, val displayName: String, val startLevel: Int = 1) {
  ATTACK(0, "Attack", 1),
  DEFENCE(1, "Defence", 1),
  STRENGTH(2, "Strength", 1),
  HITPOINTS(3, "Hitpoints", 10),
  RANGED(4, "Ranged", 1),
  PRAYER(5, "Prayer", 1),
  MAGIC(6, "Magic", 1),
  COOKING(7, "Cooking", 1),
  WOODCUTTING(8, "Woodcutting", 1),
  FLETCHING(9, "Fletching", 1),
  FISHING(10, "Fishing", 1),
  FIREMAKING(11, "Firemaking", 1),
  CRAFTING(12, "Crafting", 1),
  SMITHING(13, "Smithing", 1),
  MINING(14, "Mining", 1),
  HERBLORE(15, "Herblore", 1),
  AGILITY(16, "Agility", 1),
  THIEVING(17, "Thieving", 1),
  SLAYER(18, "Slayer", 1),
  FARMING(19, "Farming", 1),
  RUNECRAFTING(20, "Runecraft", 1),
  HUNTER(21, "Hunter", 1),
  CONSTRUCTION(22, "Construct.", 1);

  companion object {
    const val MAX_EXPERIENCE = 200_000_000

    fun experienceForLevel(level: Int): Int {
      var points = 0.0
      var output = 0
      for (lvl in 1..level.coerceIn(1, 99)) {
        points += kotlin.math.floor(lvl + 300.0 * 2.0.pow(lvl / 7.0))
        if (lvl >= level) return output
        output = kotlin.math.floor(points / 4.0).toInt()
      }
      return 0
    }

    fun levelForExperience(xp: Int): Int {
      val clamped = xp.coerceIn(0, MAX_EXPERIENCE)
      for (lvl in 99 downTo 1) {
        if (clamped >= experienceForLevel(lvl)) return lvl
      }
      return 1
    }
  }
}

data class SkillState(
  val type: SkillType,
  val currentLevel: Int,
  val maxLevel: Int,
  val experience: Int,
) {
  val nextLevelXp: Int
    get() = if (maxLevel >= 99) SkillType.MAX_EXPERIENCE else SkillType.experienceForLevel(maxLevel + 1)
  val currentLevelXp: Int get() = SkillType.experienceForLevel(maxLevel)
  val progressFraction: Float
    get() {
      if (maxLevel >= 99) return 1f
      val span = (nextLevelXp - currentLevelXp).coerceAtLeast(1)
      return ((experience - currentLevelXp).toFloat() / span).coerceIn(0f, 1f)
    }
}

enum class NpcRole {
  MONSTER,
  EMBLEM_TRADER,
  GUIDE,
  BANKER,
  SHOPKEEPER,
  ARMOUR_SHOP,
  RANGE_SHOP,
  MAGE_SHOP,
  JEWELRY_SHOP,
  HEALER,
  PKER,
  DUKE,
  CITIZEN,
  AMBIENT,
}

data class NpcEntity(
  val uid: Long,
  val id: Int,
  val name: String,
  val role: NpcRole,
  val position: Position,
  val spawnPosition: Position,
  val combatLevel: Int = 0,
  val maxHp: Int = 10,
  val currentHp: Int = 10,
  val maxHit: Int = 1,
  val wanderRadius: Int = 3,
  val alive: Boolean = true,
  val respawnTicksRemaining: Int = 0,
  val attackCooldown: Int = 0,
  val isCustomSpawn: Boolean = false,
  val lastHitTick: Long = -10L,
)

enum class WorldObjectKind {
  TREE,
  OAK_TREE,
  BANK_BOOTH,
  ALTAR,
  ANCIENT_ALTAR,
  PORTAL_14911,
  FURNACE,
  ANVIL,
  DOOR,
  TEST_OBJECT_381,
  CUSTOM,
}

data class WorldObject(
  val id: Int,
  val name: String,
  val kind: WorldObjectKind,
  val position: Position,
  val solid: Boolean = true,
  val isCustom: Boolean = false,
)

enum class TileType(val blocked: Boolean) {
  GRASS(false),
  GRASS_ALT(false),
  PATH(false),
  CASTLE_FLOOR(false),
  CASTLE_WALL(true),
  WATER(true),
  BRIDGE(false),
  FARM(false),
  TREE_TILE(true),
  FENCE(true),
  WILDERNESS(false),
  WILDERNESS_ALT(false),
  WILDERNESS_DITCH(false),
  WILDERNESS_WALL(true),
}

enum class CatalogKind(val label: String) {
  ITEMS("Items"),
  NPCS("NPCs"),
  OBJECTS("Objects"),
}

data class CatalogEntry(
  val id: Int,
  val name: String,
  val kind: CatalogKind,
)

data class HitSplat(
  val id: Long,
  val position: Position,
  val damage: Int,
  val mask: Hitmask,
  val spawnedAtTick: Long,
)

data class GraphicEffect(
  val id: Long,
  val position: Position,
  val graphic: Graphic,
  val label: String = "",
  val spawnedAtTick: Long,
)

enum class LogChannel(val tag: String) {
  ENGINE("TICK"),
  NET("JAGGRAB"),
  COMBAT("CMBT"),
  WORLD("WORLD"),
  PLAYER("PLYR"),
  REGION("REGN"),
}

data class ServerLogEntry(
  val id: Long,
  val tick: Long,
  val timestampMs: Long,
  val channel: LogChannel,
  val message: String,
)

data class ShopItem(
  val itemId: Int,
  val name: String,
  val stock: Int,
  val price: Int,
)

data class BankEntry(
  val itemId: Int,
  val amount: Int,
)

data class ActiveGraphicBanner(
  val title: String,
  val subtitle: String,
  val tick: Long,
)
