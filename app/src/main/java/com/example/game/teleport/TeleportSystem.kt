package com.example.game.teleport

import com.example.game.model.Animation
import com.example.game.model.Graphic
import com.example.game.model.GraphicHeight
import com.example.game.model.Item
import com.example.game.model.Position

/** Direct port of com.elvarg.world.model.teleportation.TeleportType */
enum class TeleportType(
  val startTick: Int,
  val startAnim: Animation,
  val endAnim: Animation,
  val startGraphic: Graphic,
  val endGraphic: Graphic? = null,
) {
  NORMAL(3, Animation(714), Animation(715), Graphic(308, 50, GraphicHeight.HIGH)),
  ANCIENT(5, Animation(6303), Animation.DEFAULT_RESET_ANIMATION, Graphic(392)),
  LUNAR(4, Animation(9606), Animation(9013), Graphic(1685)),
  TELE_TAB(2, Animation(4071), Animation.DEFAULT_RESET_ANIMATION, Graphic(678)),
  PURO_PURO(9, Animation(6601), Animation.DEFAULT_RESET_ANIMATION, Graphic(1118)),
}

/** Direct port of com.elvarg.world.model.teleportation.tabs.TabData */
enum class TabData(
  val label: String,
  val tablet: Item,
  val location: Position,
) {
  HOME("Edgeville", Item(1), Position(3091, 3503, 0)),
  LUMBRIDGE("Lumbridge", Item(8008), Position(3222, 3218, 0)),
  VARROCK("Varrock", Item(8007), Position(3213, 3424, 0)),
  FALADOR("Falador", Item(8009), Position(2965, 3379, 0)),
  CAMELOT("Camelot", Item(8010), Position(2757, 3477, 0)),
  ARDY("Ardougne", Item(8011), Position(2661, 3305, 0)),
  WATCH("Watchtower", Item(8012), Position(2549, 3112, 0));

  companion object {
    fun findByItemId(itemId: Int): TabData? = entries.firstOrNull { it.tablet.id == itemId }
  }
}

/** Direct port of com.elvarg.world.model.teleportation.operational.Operationable */
interface Operationable {
  val itemId: Int
  fun execute(): String
}

/** Direct port of com.elvarg.world.model.teleportation.operational.impl.AmuletOfGlory */
object AmuletOfGlory : Operationable {
  override val itemId: Int = 1712
  override fun execute(): String = "Amulet of glory functional! Choose a destination."
}

object OperationsHandler {
  private val handlers = mapOf(
    AmuletOfGlory.itemId to AmuletOfGlory,
  )

  fun find(itemId: Int): Operationable? = handlers[itemId]
}

object TeleportHandler {
  const val TELEPORT_COOLDOWN_MS = 4500L

  fun checkCanTeleport(lastTeleportMs: Long, nowMs: Long, isTeleblocked: Boolean): String? {
    if (isTeleblocked) return "A magical force stops you from teleporting."
    val remaining = TELEPORT_COOLDOWN_MS - (nowMs - lastTeleportMs)
    if (remaining > 0) return "You must wait ${(remaining / 1000.0).formatOne()}s before teleporting again."
    return null
  }

  private fun Double.formatOne(): String = ((this * 10).toInt() / 10.0).toString()
}
