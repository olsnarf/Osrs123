package com.example.game.movement

import com.example.game.model.Position
import java.util.ArrayDeque

/**
 * Port of com.elvarg.world.entity.impl.player.movement.pathfinding.RS317PathFinder
 * using BFS over the region clipping grid with authentic directional bitmasks and diagonal checks.
 */
object RS317PathFinder {
  private const val GRID_SIZE = 104
  private const val CENTER = 52

  fun findPath(
    clipping: RegionClipping,
    start: Position,
    destX: Int,
    destY: Int,
    moveNear: Boolean = false,
    size: Int = 1,
    maxSteps: Int = 60,
  ): List<Position> {
    if (start.x == destX && start.y == destY) return emptyList()

    val baseX = start.x - CENTER
    val baseY = start.y - CENTER
    val startLocalX = CENTER
    val startLocalY = CENTER
    val targetLocalX = destX - baseX
    val targetLocalY = destY - baseY

    if (targetLocalX !in 0 until GRID_SIZE || targetLocalY !in 0 until GRID_SIZE) {
      return emptyList()
    }

    val via = Array(GRID_SIZE) { IntArray(GRID_SIZE) }
    val cost = Array(GRID_SIZE) { IntArray(GRID_SIZE) { 99_999_999 } }
    val queueX = ArrayDeque<Int>(512)
    val queueY = ArrayDeque<Int>(512)

    via[startLocalX][startLocalY] = 99
    cost[startLocalX][startLocalY] = 0
    queueX.addLast(startLocalX)
    queueY.addLast(startLocalY)

    var curX = startLocalX
    var curY = startLocalY
    var foundPath = false

    val height = start.z
    while (queueX.isNotEmpty()) {
      curX = queueX.removeFirst()
      curY = queueY.removeFirst()

      if (curX == targetLocalX && curY == targetLocalY) {
        foundPath = true
        break
      }

      val nextCost = cost[curX][curY] + 1
      if (nextCost > maxSteps) continue

      val wx = baseX + curX
      val wy = baseY + curY

      // South
      if (curY > 0 && via[curX][curY - 1] == 0 &&
        (clipping.getClipping(wx, wy - 1, height) and RegionClipping.FLAG_SOUTH) == 0 &&
        !clipping.isBlocked(wx, wy - 1, height)
      ) {
        queueX.addLast(curX); queueY.addLast(curY - 1)
        via[curX][curY - 1] = 1
        cost[curX][curY - 1] = nextCost
      }
      // West
      if (curX > 0 && via[curX - 1][curY] == 0 &&
        (clipping.getClipping(wx - 1, wy, height) and RegionClipping.FLAG_WEST) == 0 &&
        !clipping.isBlocked(wx - 1, wy, height)
      ) {
        queueX.addLast(curX - 1); queueY.addLast(curY)
        via[curX - 1][curY] = 2
        cost[curX - 1][curY] = nextCost
      }
      // North
      if (curY < GRID_SIZE - 1 && via[curX][curY + 1] == 0 &&
        (clipping.getClipping(wx, wy + 1, height) and RegionClipping.FLAG_NORTH) == 0 &&
        !clipping.isBlocked(wx, wy + 1, height)
      ) {
        queueX.addLast(curX); queueY.addLast(curY + 1)
        via[curX][curY + 1] = 4
        cost[curX][curY + 1] = nextCost
      }
      // East
      if (curX < GRID_SIZE - 1 && via[curX + 1][curY] == 0 &&
        (clipping.getClipping(wx + 1, wy, height) and RegionClipping.FLAG_EAST) == 0 &&
        !clipping.isBlocked(wx + 1, wy, height)
      ) {
        queueX.addLast(curX + 1); queueY.addLast(curY)
        via[curX + 1][curY] = 8
        cost[curX + 1][curY] = nextCost
      }
      // South-West
      if (curX > 0 && curY > 0 && via[curX - 1][curY - 1] == 0 &&
        (clipping.getClipping(wx - 1, wy - 1, height) and RegionClipping.FLAG_SOUTH_WEST) == 0 &&
        (clipping.getClipping(wx - 1, wy, height) and RegionClipping.FLAG_WEST) == 0 &&
        (clipping.getClipping(wx, wy - 1, height) and RegionClipping.FLAG_SOUTH) == 0 &&
        !clipping.isBlocked(wx - 1, wy - 1, height) &&
        !clipping.isBlocked(wx - 1, wy, height) &&
        !clipping.isBlocked(wx, wy - 1, height)
      ) {
        queueX.addLast(curX - 1); queueY.addLast(curY - 1)
        via[curX - 1][curY - 1] = 3
        cost[curX - 1][curY - 1] = nextCost
      }
      // North-West
      if (curX > 0 && curY < GRID_SIZE - 1 && via[curX - 1][curY + 1] == 0 &&
        (clipping.getClipping(wx - 1, wy + 1, height) and RegionClipping.FLAG_NORTH_WEST) == 0 &&
        (clipping.getClipping(wx - 1, wy, height) and RegionClipping.FLAG_WEST) == 0 &&
        (clipping.getClipping(wx, wy + 1, height) and RegionClipping.FLAG_NORTH) == 0 &&
        !clipping.isBlocked(wx - 1, wy + 1, height) &&
        !clipping.isBlocked(wx - 1, wy, height) &&
        !clipping.isBlocked(wx, wy + 1, height)
      ) {
        queueX.addLast(curX - 1); queueY.addLast(curY + 1)
        via[curX - 1][curY + 1] = 6
        cost[curX - 1][curY + 1] = nextCost
      }
      // South-East
      if (curX < GRID_SIZE - 1 && curY > 0 && via[curX + 1][curY - 1] == 0 &&
        (clipping.getClipping(wx + 1, wy - 1, height) and RegionClipping.FLAG_SOUTH_EAST) == 0 &&
        (clipping.getClipping(wx + 1, wy, height) and RegionClipping.FLAG_EAST) == 0 &&
        (clipping.getClipping(wx, wy - 1, height) and RegionClipping.FLAG_SOUTH) == 0 &&
        !clipping.isBlocked(wx + 1, wy - 1, height) &&
        !clipping.isBlocked(wx + 1, wy, height) &&
        !clipping.isBlocked(wx, wy - 1, height)
      ) {
        queueX.addLast(curX + 1); queueY.addLast(curY - 1)
        via[curX + 1][curY - 1] = 9
        cost[curX + 1][curY - 1] = nextCost
      }
      // North-East
      if (curX < GRID_SIZE - 1 && curY < GRID_SIZE - 1 && via[curX + 1][curY + 1] == 0 &&
        (clipping.getClipping(wx + 1, wy + 1, height) and RegionClipping.FLAG_NORTH_EAST) == 0 &&
        (clipping.getClipping(wx + 1, wy, height) and RegionClipping.FLAG_EAST) == 0 &&
        (clipping.getClipping(wx, wy + 1, height) and RegionClipping.FLAG_NORTH) == 0 &&
        !clipping.isBlocked(wx + 1, wy + 1, height) &&
        !clipping.isBlocked(wx + 1, wy, height) &&
        !clipping.isBlocked(wx, wy + 1, height)
      ) {
        queueX.addLast(curX + 1); queueY.addLast(curY + 1)
        via[curX + 1][curY + 1] = 12
        cost[curX + 1][curY + 1] = nextCost
      }
    }

    if (!foundPath) {
      if (!moveNear) return emptyList()
      var bestDist = Int.MAX_VALUE
      var bestCost = Int.MAX_VALUE
      var bestX = -1
      var bestY = -1
      val radius = (10 + size).coerceAtMost(14)
      for (x in (targetLocalX - radius)..(targetLocalX + radius)) {
        for (y in (targetLocalY - radius)..(targetLocalY + radius)) {
          if (x !in 0 until GRID_SIZE || y !in 0 until GRID_SIZE) continue
          if (cost[x][y] >= 99_999_999) continue
          val dx = targetLocalX - x
          val dy = targetLocalY - y
          val distSq = dx * dx + dy * dy
          if (distSq < bestDist || (distSq == bestDist && cost[x][y] < bestCost)) {
            bestDist = distSq
            bestCost = cost[x][y]
            bestX = x
            bestY = y
          }
        }
      }
      if (bestX == -1) return emptyList()
      curX = bestX
      curY = bestY
    }

    val reversed = mutableListOf<Position>()
    var traceX = curX
    var traceY = curY
    var guard = 0
    while ((traceX != startLocalX || traceY != startLocalY) && guard++ < GRID_SIZE * GRID_SIZE) {
      val dir = via[traceX][traceY]
      if (dir == 0 || dir == 99) break
      reversed.add(Position(baseX + traceX, baseY + traceY, height))
      if ((dir and 2) != 0) traceX += 1
      else if ((dir and 8) != 0) traceX -= 1
      if ((dir and 1) != 0) traceY += 1
      else if ((dir and 4) != 0) traceY -= 1
    }
    reversed.reverse()
    return reversed
  }

  /** Helper matching solveDiagonalBlock from RS317PathFinder.java */
  fun solveDiagonalStep(clipping: RegionClipping, from: Position, to: Position): Position {
    val dx = to.x - from.x
    val dy = to.y - from.y
    if (dx != 0 && dy != 0) {
      if (!clipping.isBlocked(from.x + dx, from.y, from.z)) return Position(from.x + dx, from.y, from.z)
      if (!clipping.isBlocked(from.x, from.y + dy, from.z)) return Position(from.x, from.y + dy, from.z)
    }
    return from
  }
}
