package com.example.game.movement

import com.example.game.model.Position
import com.example.game.model.TileType
import com.example.game.model.WorldObject
import com.example.game.model.WorldObjectKind

/**
 * Authentic RS317 directional clipping bitmask flags matching RS317PathFinder.java
 * paired with Elvarg's Edgeville PvP hub (3070..3114, 3486..3532) centered at DEFAULT_POSITION (3091, 3503),
 * extending north across the Wilderness Ditch (y = 3520) into Level 1-2 Wilderness.
 */
class RegionClipping {
  companion object {
    const val MIN_X = 3070
    const val MIN_Y = 3486
    const val WIDTH = 45
    const val HEIGHT = 47
    const val MAX_X = MIN_X + WIDTH - 1 // 3114
    const val MAX_Y = MIN_Y + HEIGHT - 1 // 3532
    const val WILDERNESS_DITCH_Y = 3520
    val DEFAULT_POSITION = Position(3091, 3503, 0)

    // Exact clipping flags from Elvarg's RS317PathFinder.java
    const val FLAG_BLOCKED = 0x200000
    const val FLAG_WEST = 0x1280108
    const val FLAG_EAST = 0x1280180
    const val FLAG_SOUTH = 0x1280102
    const val FLAG_NORTH = 0x1280120
    const val FLAG_SOUTH_WEST = 0x128010e
    const val FLAG_SOUTH_EAST = 0x1280183
    const val FLAG_NORTH_WEST = 0x1280138
    const val FLAG_NORTH_EAST = 0x12801e0
    const val FLAG_OBJECT_SOLID = 0x100

    fun wildernessLevel(y: Int): Int {
      return if (y > WILDERNESS_DITCH_Y) ((y - WILDERNESS_DITCH_Y) / 8) + 1 else 0
    }
  }

  private val tiles = Array(WIDTH) { Array(HEIGHT) { TileType.GRASS } }
  private val clipping = Array(WIDTH) { IntArray(HEIGHT) }

  init {
    buildEdgevilleMap()
  }

  private fun buildEdgevilleMap() {
    for (x in 0 until WIDTH) {
      for (y in 0 until HEIGHT) {
        val wy = MIN_Y + y
        tiles[x][y] = when {
          wy > WILDERNESS_DITCH_Y -> if ((x + y * 5) % 4 == 0) TileType.WILDERNESS_ALT else TileType.WILDERNESS
          wy == WILDERNESS_DITCH_Y -> TileType.WILDERNESS_DITCH
          else -> if ((x + y * 3) % 7 == 0) TileType.GRASS_ALT else TileType.GRASS
        }
        clipping[x][y] = 0
      }
    }

    // Main Edgeville cobblestone plaza (around 3091, 3503) and road north to Wilderness Ditch
    fillRect(3086, 3496, 3102, 3508, TileType.PATH)
    fillRect(3089, 3508, 3095, 3519, TileType.PATH)
    fillRect(3075, 3502, 3086, 3505, TileType.PATH)
    fillRect(3090, 3488, 3094, 3496, TileType.PATH)

    // Edgeville Bank (west plaza, 3091..3098, 3488..3495 -> repositioned west of plaza for crisp mobile view)
    fillRect(3083, 3490, 3089, 3496, TileType.CASTLE_FLOOR)
    for (x in 3083..3089) {
      setTile(x, 3490, TileType.CASTLE_WALL)
      if (x !in 3086..3087) setTile(x, 3496, TileType.CASTLE_WALL)
    }
    for (y in 3490..3496) {
      setTile(3083, y, TileType.CASTLE_WALL)
      if (y !in 3493..3494) setTile(3089, y, TileType.CASTLE_WALL)
    }

    // Edgeville General Store (west side, matching real npcs.txt Shop keeper at 3080, 3509)
    fillRect(3076, 3507, 3084, 3513, TileType.CASTLE_FLOOR)
    for (x in 3076..3084) {
      setTile(x, 3513, TileType.CASTLE_WALL)
      if (x !in 3079..3081) setTile(x, 3507, TileType.CASTLE_WALL)
    }
    for (y in 3507..3513) {
      setTile(3076, y, TileType.CASTLE_WALL)
      if (y !in 3509..3510) setTile(3084, y, TileType.CASTLE_WALL)
    }

    // Edgeville Smithy (east of plaza, 3104..3110, 3500..3506)
    fillRect(3104, 3500, 3110, 3506, TileType.CASTLE_FLOOR)
    for (x in 3104..3110) {
      setTile(x, 3500, TileType.CASTLE_WALL)
      setTile(x, 3506, TileType.CASTLE_WALL)
    }
    for (y in 3500..3506) {
      setTile(3110, y, TileType.CASTLE_WALL)
      if (y !in 3502..3504) setTile(3104, y, TileType.CASTLE_WALL)
    }

    // Scorched wilderness ruin pillars north of the ditch
    setTile(3080, 3525, TileType.WILDERNESS_WALL)
    setTile(3080, 3526, TileType.WILDERNESS_WALL)
    setTile(3103, 3525, TileType.WILDERNESS_WALL)
    setTile(3104, 3525, TileType.WILDERNESS_WALL)
    setTile(3092, 3529, TileType.WILDERNESS_WALL)

    // Scenic trees & hedges south of the Wilderness Ditch
    val treeCoords = listOf(
      3073 to 3490, 3074 to 3498, 3078 to 3492, 3073 to 3516, 3079 to 3516,
      3084 to 3516, 3099 to 3515, 3105 to 3514, 3111 to 3512, 3108 to 3493,
      3102 to 3490, 3097 to 3489, 3112 to 3497,
    )
    for ((tx, ty) in treeCoords) {
      setTile(tx, ty, TileType.TREE_TILE)
    }
  }

  private fun fillRect(x1: Int, y1: Int, x2: Int, y2: Int, type: TileType) {
    for (x in x1..x2) {
      for (y in y1..y2) {
        setTile(x, y, type)
      }
    }
  }

  private fun setTile(worldX: Int, worldY: Int, type: TileType) {
    if (!inBounds(worldX, worldY)) return
    val lx = worldX - MIN_X
    val ly = worldY - MIN_Y
    tiles[lx][ly] = type
    clipping[lx][ly] = if (type.blocked) FLAG_OBJECT_SOLID or FLAG_BLOCKED else 0
  }

  fun inBounds(worldX: Int, worldY: Int): Boolean =
    worldX in MIN_X..MAX_X && worldY in MIN_Y..MAX_Y

  fun getTile(worldX: Int, worldY: Int): TileType {
    if (!inBounds(worldX, worldY)) return TileType.WILDERNESS_WALL
    return tiles[worldX - MIN_X][worldY - MIN_Y]
  }

  fun getClipping(worldX: Int, worldY: Int, height: Int = 0): Int {
    if (!inBounds(worldX, worldY)) return FLAG_OBJECT_SOLID or FLAG_BLOCKED
    return clipping[worldX - MIN_X][worldY - MIN_Y]
  }

  fun isBlocked(worldX: Int, worldY: Int, height: Int = 0): Boolean {
    return (getClipping(worldX, worldY, height) and (FLAG_OBJECT_SOLID or FLAG_BLOCKED)) != 0
  }

  fun setObjectSolid(worldX: Int, worldY: Int, solid: Boolean) {
    if (!inBounds(worldX, worldY)) return
    val lx = worldX - MIN_X
    val ly = worldY - MIN_Y
    if (solid) {
      clipping[lx][ly] = clipping[lx][ly] or FLAG_OBJECT_SOLID
    } else {
      clipping[lx][ly] = clipping[lx][ly] and FLAG_OBJECT_SOLID.inv()
    }
  }

  /**
   * Includes real world_objects.json entries from olsnarf/Osrs-317:
   *  - 6552 Ancient Altar @ (3098, 3506)
   *  - 409  Prayer Altar  @ (3091, 3506)
   *  - 14911 Mysterious Altar/Portal @ (3099, 3502)
   * plus Edgeville Bank booths, Furnace, Anvil, and border trees.
   */
  fun buildDefaultObjects(): List<WorldObject> {
    val objects = listOf(
      WorldObject(6552, "Ancient altar", WorldObjectKind.ANCIENT_ALTAR, Position(3098, 3506, 0), true),
      WorldObject(409, "Altar", WorldObjectKind.ALTAR, Position(3091, 3506, 0), true),
      WorldObject(14911, "Emblem portal", WorldObjectKind.PORTAL_14911, Position(3099, 3502, 0), true),
      WorldObject(11744, "Bank booth", WorldObjectKind.BANK_BOOTH, Position(3085, 3492, 0), true),
      WorldObject(11744, "Bank booth", WorldObjectKind.BANK_BOOTH, Position(3087, 3492, 0), true),
      WorldObject(24009, "Furnace", WorldObjectKind.FURNACE, Position(3108, 3504, 0), true),
      WorldObject(2097, "Anvil", WorldObjectKind.ANVIL, Position(3108, 3502, 0), true),
      WorldObject(1276, "Tree", WorldObjectKind.TREE, Position(3099, 3510, 0), true),
    )
    objects.forEach { setObjectSolid(it.position.x, it.position.y, it.solid) }
    return objects
  }
}
