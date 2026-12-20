package com.example.game.engine

import com.example.game.combat.BonusManager
import com.example.game.combat.CombatSpecial
import com.example.game.dialogue.DialogueStep
import com.example.game.model.ActiveGraphicBanner
import com.example.game.model.BankEntry
import com.example.game.model.Direction
import com.example.game.model.EquipmentSlot
import com.example.game.model.GraphicEffect
import com.example.game.model.GroundItem
import com.example.game.model.HitSplat
import com.example.game.model.Item
import com.example.game.model.MovementStatus
import com.example.game.model.NpcEntity
import com.example.game.model.Position
import com.example.game.model.ServerLogEntry
import com.example.game.model.ShopItem
import com.example.game.model.SkillState
import com.example.game.model.SkillType
import com.example.game.model.WorldObject
import com.example.game.movement.RegionClipping
import com.example.game.network.NetTelemetrySnapshot
import com.example.game.security.PlayerRights
import com.example.game.syntax.EnterSyntaxPrompt

data class GameState(
  val playerName: String = "Adventurer",
  val playerRights: PlayerRights = PlayerRights.DEVELOPER,
  val clanChannel: String = "Elvarg",
  val playerPosition: Position = RegionClipping.DEFAULT_POSITION,
  val facing: Direction = Direction.SOUTH,
  val movementStatus: MovementStatus = MovementStatus.NONE,
  val queuedPath: List<Position> = emptyList(),
  val isRunning: Boolean = true,
  val runEnergy: Int = 100,
  val currentHp: Int = 99,
  val maxHp: Int = 99,
  val currentPrayer: Int = 99,
  val maxPrayer: Int = 99,
  val specialEnergy: Int = 100,
  val isSpecialActivated: Boolean = false,
  val equippedSpecial: CombatSpecial? = null,
  val weaponInterfaceName: String = "UNARMED",
  val isSkulled: Boolean = false,
  val wildernessLevel: Int = 0,
  val pkPoints: Int = 0,
  val combatLevel: Int = 126,
  val totalLevel: Int = 1000,
  val inCombatTargetUid: Long? = null,
  val skills: Map<SkillType, SkillState> = emptyMap(),
  val inventory: List<Item?> = List(28) { null },
  val equipment: Map<EquipmentSlot, Item> = emptyMap(),
  val bank: List<BankEntry> = emptyList(),
  val bankSearchQuery: String = "",
  val selectedShopId: Int = 9,
  val selectedShopName: String = "PvP Pure Store",
  val availableShops: List<Pair<Int, String>> = emptyList(),
  val shopItems: List<ShopItem> = emptyList(),
  val bonusSnapshot: BonusManager.BonusSnapshot = BonusManager.BonusSnapshot(),
  val npcs: List<NpcEntity> = emptyList(),
  val objects: List<WorldObject> = emptyList(),
  val groundItems: List<GroundItem> = emptyList(),
  val hitSplats: List<HitSplat> = emptyList(),
  val graphicEffects: List<GraphicEffect> = emptyList(),
  val activeDialogue: DialogueStep? = null,
  val activeSyntaxPrompt: EnterSyntaxPrompt? = null,
  val activeBanner: ActiveGraphicBanner? = null,
  val serverTick: Long = 0L,
  val tickIntervalMs: Long = 600L,
  val isEngineRunning: Boolean = true,
  val lastTeleportMs: Long = 0L,
  val isTeleblocked: Boolean = false,
  val chatMessages: List<String> = emptyList(),
  val serverLogs: List<ServerLogEntry> = emptyList(),
  val netTelemetry: NetTelemetrySnapshot = NetTelemetrySnapshot(),
  val saveCount: Int = 0,
  val lastCommandResult: String = "",
) {
  val coinsInBag: Int
    get() = inventory.filterNotNull().filter { it.id == 995 }.sumOf { it.amount }
}
