package com.example.game.movement

import com.example.game.model.Direction
import com.example.game.model.MovementStatus
import com.example.game.model.Position
import java.util.ArrayDeque

/**
 * Port of com.elvarg.world.model.movement.MovementQueue handling 600ms tick stepping,
 * walking (1 tile/tick) vs running (2 tiles/tick), max queue size 100, and run energy.
 */
class MovementQueue(
  private val clipping: RegionClipping,
) {
  companion object {
    const val MAXIMUM_SIZE = 100
  }

  private val points = ArrayDeque<Position>(MAXIMUM_SIZE)
  var status: MovementStatus = MovementStatus.NONE
    private set
  var isRunning: Boolean = true
  var runEnergy: Double = 100.0
    private set
  var lastDirection: Direction = Direction.SOUTH
    private set

  fun getQueuedSteps(): List<Position> = points.toList()
  fun isMoving(): Boolean = points.isNotEmpty()
  fun destination(): Position? = points.peekLast()

  fun reset() {
    points.clear()
    if (status == MovementStatus.MOVING) status = MovementStatus.NONE
  }

  fun setDisabled(disabled: Boolean) {
    status = if (disabled) MovementStatus.DISABLED else MovementStatus.NONE
  }

  fun setPath(steps: List<Position>) {
    if (status == MovementStatus.DISABLED) return
    points.clear()
    for (step in steps.take(MAXIMUM_SIZE)) {
      points.addLast(step)
    }
    if (points.isNotEmpty()) status = MovementStatus.MOVING
  }

  fun restoreEnergy(amount: Double) {
    runEnergy = (runEnergy + amount).coerceIn(0.0, 100.0)
  }

  /**
   * Process one Elvarg 600ms server tick. Returns the new player position after stepping.
   */
  fun process(current: Position): Position {
    if (status == MovementStatus.DISABLED || points.isEmpty()) {
      if (status != MovementStatus.DISABLED) status = MovementStatus.NONE
      // Passive run energy restoration
      runEnergy = (runEnergy + 0.45).coerceIn(0.0, 100.0)
      return current
    }

    var pos = current
    val walkStep = pollStep()
    if (walkStep != null && !clipping.isBlocked(walkStep.x, walkStep.y, walkStep.z)) {
      lastDirection = Direction.between(pos, walkStep)
      pos = walkStep
    }

    val shouldRun = isRunning && runEnergy >= 1.0 && points.isNotEmpty()
    if (shouldRun) {
      val runStep = pollStep()
      if (runStep != null && !clipping.isBlocked(runStep.x, runStep.y, runStep.z)) {
        lastDirection = Direction.between(pos, runStep)
        pos = runStep
        runEnergy = (runEnergy - 0.68).coerceIn(0.0, 100.0)
      }
      if (runEnergy < 1.0) isRunning = false
    } else {
      runEnergy = (runEnergy + 0.25).coerceIn(0.0, 100.0)
    }

    status = if (points.isNotEmpty()) MovementStatus.MOVING else MovementStatus.NONE
    return pos
  }

  fun stepAway(current: Position): Position {
    val candidates = listOf(
      current.transform(-1, 0),
      current.transform(1, 0),
      current.transform(0, -1),
      current.transform(0, 1),
    )
    return candidates.firstOrNull { !clipping.isBlocked(it.x, it.y, it.z) } ?: current
  }

  private fun pollStep(): Position? = if (points.isEmpty()) null else points.removeFirst()
}
