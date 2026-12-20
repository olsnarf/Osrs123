package com.example.game.engine

import com.example.data.ElvargShopDefinition
import com.example.game.combat.BonusManager
import com.example.game.combat.CombatSpecial
import com.example.game.dialogue.DialogueScripts
import com.example.game.dialogue.DialogueStep
import com.example.game.model.ActiveGraphicBanner
import com.example.game.model.BankEntry
import com.example.game.model.EquipmentSlot
import com.example.game.model.Graphic
import com.example.game.model.GraphicEffect
import com.example.game.model.GroundItem
import com.example.game.model.HitSplat
import com.example.game.model.Hitmask
import com.example.game.model.Item
import com.example.game.model.ItemCategory
import com.example.game.model.LogChannel
import com.example.game.model.NpcEntity
import com.example.game.model.NpcRole
import com.example.game.model.Position
import com.example.game.model.ServerLogEntry
import com.example.game.model.ShopItem
import com.example.game.model.SkillState
import com.example.game.model.SkillType
import com.example.game.model.WorldObject
import com.example.game.model.WorldObjectKind
import com.example.game.movement.MovementQueue
import com.example.game.movement.RS317PathFinder
import com.example.game.movement.RegionClipping
import com.example.game.network.FileDescriptor
import com.example.game.network.JagGrabService
import com.example.game.network.OnDemandRequest
import com.example.game.security.PlayerRights
import com.example.game.security.ServerSecurity
import com.example.game.syntax.EnterSyntaxPrompt
import com.example.game.teleport.OperationsHandler
import com.example.game.teleport.TabData
import com.example.game.teleport.TeleportHandler
import com.example.game.teleport.TeleportType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.max
import kotlin.random.Random

/**
 * Hardened Elvarg #317 Edgeville PvP simulation engine (600ms tick cycle)
 * aligned directly to olsnarf/Osrs-317:
 *  - Spawn: Edgeville (3091, 3503) with authentic startKit
 *  - All 17 CombatSpecial special attacks (AGS, DDS, Gmaul, Dragon Claws, Dark Bow, ACB, etc.)
 *  - Real DamageFormulas melee max hit & Wilderness Ditch level calculation
 *  - Real npcs.txt Edgeville NPCs, world_objects.json altars/portal, dialogues.json, world_shops.json
 *  - Security-hardened command dispatcher & validated username/clan inputs
 */
class ElvargGameEngine(
  val clipping: RegionClipping = RegionClipping(),
  private val itemNameResolver: (Int) -> String = { "Item #$it" },
  private val weaponInterfaceResolver: (Int) -> String = { "UNARMED" },
) {
  private val movementQueue = MovementQueue(clipping)
  private val jagGrab = JagGrabService()

  private var nextUid = 100L
  private var nextLogId = 1L
  private var nextSplatId = 1L
  private var nextGfxId = 1L

  private var serverTick = 0L
  private var tickIntervalMs = 600L
  private var isEngineRunning = true
  private var playerName = "Adventurer"
  private var playerRights = PlayerRights.DEVELOPER
  private var clanChannel = "Elvarg"
  private var playerPos = RegionClipping.DEFAULT_POSITION
  private var currentHp = 99
  private var currentPrayer = 99
  private var specialEnergy = 100
  private var isSpecialActivated = false
  private var isSkulled = false
  private var pkPoints = 150
  private var playerAttackCooldown = 0
  private var targetNpcUid: Long? = null
  private var pendingInteractionNpcUid: Long? = null
  private var pendingInteractionObjPos: Position? = null
  private var lastTeleportMs = 0L
  private var pendingTeleportTick: Long? = null
  private var pendingTeleportDest: Position? = null
  private var pendingTeleportLabel: String = ""
  private var isTeleblocked = false
  private var saveCount = 0
  private var lastCommandResult = ""

  private val skills = mutableMapOf<SkillType, SkillState>()
  private val inventory = MutableList<Item?>(28) { null }
  private val equipment = mutableMapOf<EquipmentSlot, Item>()
  private val bank = mutableListOf<BankEntry>()
  private var bankSearchQuery = ""
  private var shopDefinitions: List<ElvargShopDefinition> = emptyList()
  private var selectedShopId = 9
  private val shopItems = mutableListOf<ShopItem>()
  private val npcs = mutableListOf<NpcEntity>()
  private val objects = mutableListOf<WorldObject>()
  private val groundItems = mutableListOf<GroundItem>()
  private val hitSplats = mutableListOf<HitSplat>()
  private val graphicEffects = mutableListOf<GraphicEffect>()
  private val chatMessages = ArrayDeque<String>(24)
  private val serverLogs = ArrayDeque<ServerLogEntry>(120)

  private var activeDialogue: DialogueStep? = null
  private var activeSyntaxPrompt: EnterSyntaxPrompt? = null
  private var activeBanner: ActiveGraphicBanner? = null

  private val _state = MutableStateFlow(GameState())
  val state: StateFlow<GameState> = _state.asStateFlow()

  init {
    resetToFreshWorld()
  }

  @Synchronized
  fun loadShopDefinitions(definitions: List<ElvargShopDefinition>) {
    if (definitions.isEmpty()) return
    shopDefinitions = definitions
    if (shopDefinitions.none { it.id == selectedShopId }) {
      selectedShopId = shopDefinitions.first().id
    }
    rebuildActiveShop()
    addLog(LogChannel.WORLD, "Loaded ${definitions.size} real shops from world_shops.json.")
    publish()
  }

  @Synchronized
  fun selectShop(shopId: Int) {
    if (shopDefinitions.none { it.id == shopId }) return
    selectedShopId = shopId
    rebuildActiveShop()
    addLog(LogChannel.PLAYER, "Opened shop #$shopId (${currentShopName()}).")
    publish()
  }

  private fun currentShopName(): String =
    shopDefinitions.firstOrNull { it.id == selectedShopId }?.name ?: "PvP Pure Store"

  private fun rebuildActiveShop() {
    shopItems.clear()
    val def = shopDefinitions.firstOrNull { it.id == selectedShopId }
    if (def != null && def.stock.isNotEmpty()) {
      def.stock.forEach { (id, amount) ->
        val price = BonusManager.getItemMeta(id).value.coerceAtLeast(10)
        shopItems.add(ShopItem(id, itemNameResolver(id), amount.coerceAtMost(999_999), price))
      }
    } else if (def == null) {
      // Fallback before async asset load completes
      shopItems.addAll(
        listOf(
          ShopItem(4151, "Abyssal whip", 10, 1_200_000),
          ShopItem(11802, "Armadyl godsword", 5, 18_500_000),
          ShopItem(13652, "Dragon claws", 5, 14_000_000),
          ShopItem(4587, "Dragon scimitar", 15, 100_000),
          ShopItem(1215, "Dragon dagger", 25, 30_000),
          ShopItem(4153, "Granite maul", 20, 35_000),
          ShopItem(385, "Shark", 500, 820),
          ShopItem(1712, "Amulet of glory(4)", 10, 17_625),
        ),
      )
    }
  }

  @Synchronized
  fun resetToFreshWorld() {
    serverTick = 0L
    playerPos = RegionClipping.DEFAULT_POSITION
    movementQueue.reset()
    movementQueue.restoreEnergy(100.0)
    movementQueue.isRunning = true
    targetNpcUid = null
    pendingInteractionNpcUid = null
    pendingInteractionObjPos = null
    pendingTeleportTick = null
    pendingTeleportDest = null
    activeDialogue = null
    activeSyntaxPrompt = null
    activeBanner = null
    specialEnergy = 100
    isSpecialActivated = false
    isSkulled = false
    pkPoints = 150
    lastCommandResult = ""
    hitSplats.clear()
    graphicEffects.clear()
    groundItems.clear()
    chatMessages.clear()
    serverLogs.clear()

    // Edgeville PvP combat build (99 Attack/Str/Def/HP/Range/Pray/Mage, 1 in skilling unless raised)
    skills.clear()
    SkillType.entries.forEach { type ->
      val lvl = when (type) {
        SkillType.ATTACK, SkillType.STRENGTH, SkillType.DEFENCE,
        SkillType.HITPOINTS, SkillType.RANGED, SkillType.PRAYER, SkillType.MAGIC,
        -> 99
        else -> 1
      }
      skills[type] = SkillState(type, lvl, lvl, SkillType.experienceForLevel(lvl))
    }
    currentHp = 99
    currentPrayer = 99

    inventory.fill(null)
    equipment.clear()
    // Authentic Edgeville PvP loadout
    equipment[EquipmentSlot.HEAD] = Item(1163, 1) // Rune full helm
    equipment[EquipmentSlot.CAPE] = Item(6568, 1) // Obsidian cape
    equipment[EquipmentSlot.AMULET] = Item(1712, 1) // Amulet of glory(4)
    equipment[EquipmentSlot.WEAPON] = Item(4151, 1) // Abyssal whip
    equipment[EquipmentSlot.BODY] = Item(1127, 1) // Rune platebody
    equipment[EquipmentSlot.SHIELD] = Item(12954, 1) // Dragon defender
    equipment[EquipmentSlot.LEGS] = Item(1079, 1) // Rune platelegs
    equipment[EquipmentSlot.FEET] = Item(4131, 1) // Rune boots
    equipment[EquipmentSlot.RING] = Item(2550, 1) // Ring of recoil
    equipment[EquipmentSlot.AMMO] = Item(9244, 5000) // Dragonstone bolts(e)

    // Authentic GameConstants.startKit items from olsnarf/Osrs-317
    giveItem(Item(995, 500_000_000)) // 500M coins
    giveItem(Item(4153, 1)) // Granite maul
    giveItem(Item(1215, 1)) // Dragon dagger
    giveItem(Item(11802, 1)) // Armadyl godsword
    giveItem(Item(13652, 1)) // Dragon claws
    giveItem(Item(4587, 1)) // Dragon scimitar
    giveItem(Item(9185, 1)) // Rune crossbow
    giveItem(Item(11235, 1)) // Dark bow
    giveItem(Item(11212, 1000)) // Dragon arrows
    giveItem(Item(386, 500)) // Noted sharks
    giveItem(Item(385, 4)) // Sharks ready to eat
    giveItem(Item(12746, 2)) // Mysterious emblems (sell to Emblem Trader!)
    giveItem(Item(2441, 100)) // Super strength
    giveItem(Item(2437, 100)) // Super attack
    giveItem(Item(2435, 100)) // Prayer potion
    giveItem(Item(2431, 100)) // Saradomin brew
    giveItem(Item(4091, 1)) // Mystic robe top
    giveItem(Item(4093, 1)) // Mystic robe bottom
    giveItem(Item(2503, 1)) // Black d'hide body
    giveItem(Item(2497, 1)) // Black d'hide chaps
    giveItem(Item(8007, 5)) // Varrock tab
    giveItem(Item(8008, 5)) // Lumbridge tab

    bank.clear()
    bank.addAll(
      listOf(
        BankEntry(995, 250_000_000),
        BankEntry(11804, 1), // Bandos godsword
        BankEntry(11806, 1), // Saradomin godsword
        BankEntry(11808, 1), // Zamorak godsword
        BankEntry(11785, 1), // Armadyl crossbow
        BankEntry(12006, 1), // Abyssal tentacle
        BankEntry(1305, 1),  // Dragon longsword
        BankEntry(1434, 1),  // Dragon mace
        BankEntry(3204, 1),  // Dragon halberd
        BankEntry(861, 1),   // Magic shortbow
        BankEntry(4675, 1),  // Ancient staff
        BankEntry(4089, 1),  // Mystic hat
        BankEntry(4095, 1),  // Mystic gloves
        BankEntry(4097, 1),  // Mystic boots
        BankEntry(2491, 1),  // Black d'hide vamb
        BankEntry(385, 100), // Shark
        BankEntry(3144, 50), // Karambwan
        BankEntry(12746, 5), // Mysterious emblems
      ),
    )

    rebuildActiveShop()

    objects.clear()
    objects.addAll(clipping.buildDefaultObjects())

    // Authentic Edgeville NPCs matching npcs.txt from olsnarf/Osrs-317
    npcs.clear()
    npcs.addAll(
      listOf(
        NpcEntity(nextUid++, 315, "Emblem trader", NpcRole.EMBLEM_TRADER, Position(3097, 3503), Position(3097, 3503), wanderRadius = 2),
        NpcEntity(nextUid++, 1158, "Warrior", NpcRole.ARMOUR_SHOP, Position(3095, 3506), Position(3095, 3506), wanderRadius = 0),
        NpcEntity(nextUid++, 1576, "Ranger", NpcRole.RANGE_SHOP, Position(3094, 3506), Position(3094, 3506), wanderRadius = 0),
        NpcEntity(nextUid++, 3309, "Mage", NpcRole.MAGE_SHOP, Position(3093, 3506), Position(3093, 3506), wanderRadius = 0),
        NpcEntity(nextUid++, 526, "Jewelry trader", NpcRole.JEWELRY_SHOP, Position(3096, 3506), Position(3096, 3506), wanderRadius = 0),
        NpcEntity(nextUid++, 3343, "Surgeon Tafani", NpcRole.HEALER, Position(3097, 3506), Position(3097, 3506), wanderRadius = 0),
        NpcEntity(nextUid++, 506, "Shop keeper", NpcRole.SHOPKEEPER, Position(3080, 3509), Position(3080, 3509), wanderRadius = 1),
        NpcEntity(nextUid++, 398, "Banker", NpcRole.BANKER, Position(3086, 3491), Position(3086, 3491), wanderRadius = 0),
        NpcEntity(nextUid++, 2660, "Pker", NpcRole.MONSTER, Position(3087, 3504), Position(3087, 3504), combatLevel = 126, maxHp = 99, currentHp = 99, maxHit = 24, wanderRadius = 2),
        // Wilderness PvP targets north of ditch (y > 3520)
        NpcEntity(nextUid++, 2660, "Edge Pker", NpcRole.MONSTER, Position(3090, 3524), Position(3090, 3524), combatLevel = 118, maxHp = 99, currentHp = 99, maxHit = 28, wanderRadius = 3),
        NpcEntity(nextUid++, 2660, "Pure Pker", NpcRole.MONSTER, Position(3096, 3526), Position(3096, 3526), combatLevel = 88, maxHp = 85, currentHp = 85, maxHit = 22, wanderRadius = 3),
        NpcEntity(nextUid++, 3078, "Rogue", NpcRole.MONSTER, Position(3085, 3528), Position(3085, 3528), combatLevel = 42, maxHp = 45, currentHp = 45, maxHit = 9, wanderRadius = 2),
      ),
    )

    // Starting ground items for immediate Edgeville testing
    groundItems.add(
      GroundItem(nextUid++, Item(12746, 1), "Mysterious emblem", Position(3092, 3501), playerName, isGlobal = true, showDelay = 0, globalTimer = 240),
    )
    groundItems.add(
      GroundItem(nextUid++, Item(385, 1), "Shark", Position(3090, 3505), playerName, isGlobal = true, showDelay = 0, globalTimer = 240),
    )

    addChat("Welcome to Elvarg Edgeville PvP (#317)!")
    addChat("Real startKit equipped. Cross y=3520 north for the Wilderness.")
    addLog(LogChannel.ENGINE, "Edgeville #317 engine online (spawn=3091,3503, tick=600ms, region=${playerPos.regionId}).")
    addLog(LogChannel.NET, "Hardened Security active: PBKDF2, strict username regex, rights-gated commands.")
    publish()
  }

  @Synchronized
  fun restoreFromSnapshot(
    pos: Position,
    hp: Int,
    energy: Int,
    running: Boolean,
    savedName: String,
    savedClan: String,
    savedSkills: Map<SkillType, SkillState>,
    savedInventory: List<Item?>,
    savedEquipment: Map<EquipmentSlot, Item>,
    savedBank: List<BankEntry>,
    customNpcs: List<NpcEntity>,
    customObjects: List<WorldObject>,
    savedTickInterval: Long,
  ) {
    // Gracefully migrate legacy Lumbridge saves into Edgeville hub
    playerPos = if (clipping.inBounds(pos.x, pos.y) && !clipping.isBlocked(pos.x, pos.y, pos.z)) {
      pos
    } else {
      addLog(LogChannel.REGION, "Migrated saved position $pos -> Edgeville ${RegionClipping.DEFAULT_POSITION}.")
      RegionClipping.DEFAULT_POSITION
    }
    playerName = ServerSecurity.validatePlayerName(savedName) ?: "Adventurer"
    clanChannel = ServerSecurity.validateClanName(savedClan) ?: "Elvarg"
    movementQueue.restoreEnergy(energy.toDouble() - movementQueue.runEnergy)
    movementQueue.isRunning = running
    tickIntervalMs = savedTickInterval.coerceIn(200L, 1200L)
    if (savedSkills.isNotEmpty()) {
      skills.clear()
      skills.putAll(savedSkills)
    }
    val maxHp = skills[SkillType.HITPOINTS]?.maxLevel ?: 99
    currentHp = hp.coerceIn(1, maxHp)
    if (savedInventory.size == 28) {
      for (i in 0 until 28) inventory[i] = savedInventory[i]
    }
    if (savedEquipment.isNotEmpty()) {
      equipment.clear()
      equipment.putAll(savedEquipment)
    }
    if (savedBank.isNotEmpty()) {
      bank.clear()
      bank.addAll(savedBank)
    }
    customNpcs.filter { clipping.inBounds(it.spawnPosition.x, it.spawnPosition.y) }.forEach { n ->
      npcs.add(n.copy(uid = nextUid++))
    }
    customObjects.filter { clipping.inBounds(it.position.x, it.position.y) }.forEach { o ->
      objects.add(o)
      clipping.setObjectSolid(o.position.x, o.position.y, o.solid)
    }
    addLog(LogChannel.ENGINE, "Restored validated world state from Room SQLite.")
    publish()
  }

  /** Advance exactly ONE 600ms OSRS server tick */
  @Synchronized
  fun processTick() {
    serverTick++

    // Regenerate 10% special attack energy every 50 ticks (30s)
    if (serverTick % 50L == 0L && specialEnergy < 100) {
      specialEnergy = (specialEnergy + 10).coerceAtMost(100)
    }

    // 1. Complete pending teleport task
    val tpTick = pendingTeleportTick
    val tpDest = pendingTeleportDest
    if (tpTick != null && tpDest != null && serverTick >= tpTick) {
      val clamped = if (clipping.inBounds(tpDest.x, tpDest.y) && !clipping.isBlocked(tpDest.x, tpDest.y)) {
        tpDest
      } else {
        RegionClipping.DEFAULT_POSITION
      }
      val outside = !clipping.inBounds(tpDest.x, tpDest.y)
      playerPos = clamped
      movementQueue.reset()
      graphicEffects.add(GraphicEffect(nextGfxId++, playerPos, Graphic(308), "TP", serverTick))
      if (outside) {
        addChat("Destination $pendingTeleportLabel (${tpDest.x}, ${tpDest.y}) registered — sandbox returns you to Edgeville.")
      } else {
        addChat("You teleport to $pendingTeleportLabel!")
        addLog(LogChannel.REGION, "Teleported to $pendingTeleportLabel $clamped.")
      }
      activeBanner = ActiveGraphicBanner("Teleported", pendingTeleportLabel, serverTick)
      pendingTeleportTick = null
      pendingTeleportDest = null
    }

    // 2. MovementQueue tick
    val previousPos = playerPos
    playerPos = movementQueue.process(playerPos)
    val prevWild = RegionClipping.wildernessLevel(previousPos.y)
    val nowWild = RegionClipping.wildernessLevel(playerPos.y)
    if (prevWild == 0 && nowWild > 0) {
      addChat("You cross the ditch into Level $nowWild Wilderness!")
      activeBanner = ActiveGraphicBanner("Wilderness Lvl $nowWild", "PvP zone active", serverTick)
    } else if (prevWild > 0 && nowWild == 0) {
      addChat("You return safely south to Edgeville.")
    }

    // 3. Pending NPC / Object interaction once adjacent
    pendingInteractionNpcUid?.let { uid ->
      val npc = npcs.firstOrNull { it.uid == uid && it.alive }
      if (npc == null) {
        pendingInteractionNpcUid = null
      } else if (playerPos.distanceTo(npc.position) <= 1) {
        pendingInteractionNpcUid = null
        movementQueue.reset()
        executeNpcInteract(npc)
      }
    }
    pendingInteractionObjPos?.let { objPos ->
      val obj = objects.firstOrNull { it.position == objPos }
      if (obj == null) {
        pendingInteractionObjPos = null
      } else if (playerPos.distanceTo(obj.position) <= 1) {
        pendingInteractionObjPos = null
        movementQueue.reset()
        executeObjectInteract(obj)
      }
    }

    // 4. Combat tick (with all 17 CombatSpecial handlers)
    processCombatTick()

    // 5. NPC wandering & respawns
    processNpcsTick()

    // 6. Ground items timers
    processGroundItemsTick()

    // 7. Process JAGGRAB / OnDemand chunks
    val chunks = jagGrab.processTick()
    if (chunks.isNotEmpty()) {
      val first = chunks.first()
      addLog(
        LogChannel.NET,
        "OnDemand sent ${chunks.size} chunk(s) for ${first.descriptor} [${first.priority}] (${first.totalLength}B).",
      )
    }

    // 8. Expire transient effects
    hitSplats.removeAll { serverTick - it.spawnedAtTick >= 3 }
    graphicEffects.removeAll { serverTick - it.spawnedAtTick >= 3 }
    activeBanner?.let { if (serverTick - it.tick >= 4) activeBanner = null }

    publish()
  }

  // --- Special Attack Toggle (Granite Maul fires immediately if in combat!) ---

  @Synchronized
  fun toggleSpecialAttack() {
    val weaponId = equipment[EquipmentSlot.WEAPON]?.id ?: 0
    val special = CombatSpecial.forWeaponId(weaponId)
    if (special == null) {
      addChat("This weapon does not have a special attack.")
      isSpecialActivated = false
      publish()
      return
    }
    if (specialEnergy < special.drainAmount) {
      addChat("You need ${special.drainAmount}% special energy for ${special.displayName}.")
      isSpecialActivated = false
      publish()
      return
    }
    isSpecialActivated = !isSpecialActivated
    if (isSpecialActivated && special.isInstant && targetNpcUid != null) {
      val npc = npcs.firstOrNull { it.uid == targetNpcUid && it.alive }
      if (npc != null && playerPos.distanceTo(npc.position) <= 1) {
        performAttack(npc, special, forceInstant = true)
        publish()
        return
      }
    }
    addChat(
      if (isSpecialActivated) "Special armed: ${special.displayName} (${special.drainAmount}% energy)."
      else "Special attack disarmed.",
    )
    publish()
  }

  private fun processCombatTick() {
    if (playerAttackCooldown > 0) playerAttackCooldown--
    val targetUid = targetNpcUid ?: return
    val npc = npcs.firstOrNull { it.uid == targetUid && it.alive }
    if (npc == null) {
      targetNpcUid = null
      return
    }
    val weaponId = equipment[EquipmentSlot.WEAPON]?.id ?: 0
    val special = CombatSpecial.forWeaponId(weaponId)
    val attackRange = if (special?.isRanged == true || weaponId in listOf(9185, 11235, 11785, 861)) 6 else 1
    if (playerPos.distanceTo(npc.position) > attackRange) {
      if (!movementQueue.isMoving()) {
        movementQueue.setPath(RS317PathFinder.findPath(clipping, playerPos, npc.position.x, npc.position.y, moveNear = true))
      }
      return
    }
    movementQueue.reset()

    if (playerAttackCooldown <= 0) {
      performAttack(npc, special, forceInstant = false)
    }
  }

  private fun performAttack(npc: NpcEntity, special: CombatSpecial?, forceInstant: Boolean) {
    val idx = npcs.indexOfFirst { it.uid == npc.uid && it.alive }
    if (idx == -1) return

    val useSpec = isSpecialActivated && special != null && specialEnergy >= special.drainAmount
    val weaponId = equipment[EquipmentSlot.WEAPON]?.id ?: 0
    val weaponSpeed = BonusManager.getItemMeta(weaponId).attackSpeedTicks
    val bonus = BonusManager.compute(equipment, skills, specialActive = useSpec)

    val maxHit = if (special?.isRanged == true || weaponId in listOf(9185, 11235, 11785, 861)) {
      bonus.rangedMaxHit.coerceAtLeast(1)
    } else {
      bonus.meleeMaxHit
    }

    val hits = if (useSpec) special.hitCount else 1
    val accuracyBase = 0.66 + (bonus.attackBonus.max() * 0.002)
    val accuracy = if (useSpec && special != null) (accuracyBase * special.accuracyBonus).coerceIn(0.45, 0.97) else accuracyBase.coerceIn(0.40, 0.94)

    var totalDamage = 0
    for (h in 0 until hits) {
      val hit = if (Random.nextDouble() < accuracy) Random.nextInt(0, maxHit + 1) else 0
      totalDamage += hit
      val mask = when {
        hit == 0 -> Hitmask.NONE
        useSpec && hit >= max(2, (maxHit * 0.72).toInt()) -> Hitmask.CRITICAL
        else -> Hitmask.RED
      }
      hitSplats.add(HitSplat(nextSplatId++, npc.position, hit, mask, serverTick))
    }

    if (useSpec && special != null) {
      specialEnergy = (specialEnergy - special.drainAmount).coerceAtLeast(0)
      isSpecialActivated = false
      graphicEffects.add(GraphicEffect(nextGfxId++, npc.position, Graphic(1222), special.displayName.uppercase(), serverTick))
      addLog(LogChannel.COMBAT, "SPEC ${special.name} (${hits}x hit, total=$totalDamage, drain=${special.drainAmount}%).")
      if (special == CombatSpecial.SARADOMIN_GODSWORD && totalDamage > 0) {
        val heal = max(1, totalDamage / 2)
        currentHp = (currentHp + heal).coerceAtMost(skills[SkillType.HITPOINTS]?.maxLevel ?: 99)
        currentPrayer = (currentPrayer + max(1, totalDamage / 4)).coerceAtMost(skills[SkillType.PRAYER]?.maxLevel ?: 99)
        addChat("SGS heals you for $heal HP!")
      }
    }

    if (!forceInstant) {
      playerAttackCooldown = weaponSpeed
    }

    if (totalDamage > 0) {
      addXp(SkillType.STRENGTH, totalDamage * 4)
      addXp(SkillType.ATTACK, totalDamage * 2)
      addXp(SkillType.HITPOINTS, max(1, (totalDamage * 1.3).toInt()))
    }

    val newHp = (npc.currentHp - totalDamage).coerceAtLeast(0)
    if (newHp <= 0) {
      npcs[idx] = npc.copy(currentHp = 0, alive = false, respawnTicksRemaining = 10, lastHitTick = serverTick)
      targetNpcUid = null
      pkPoints += 25
      dropLoot(npc)
      activeBanner = ActiveGraphicBanner("KO!", "${npc.name} (+25 PKP)", serverTick)
      addChat("You defeated ${npc.name} and earned 25 PKP!")
      addLog(LogChannel.COMBAT, "Defeated ${npc.name} (#${npc.id}); awarded 25 PKP (total=$pkPoints).")
    } else {
      npcs[idx] = npc.copy(currentHp = newHp, lastHitTick = serverTick, attackCooldown = max(npc.attackCooldown, 2))
      if (!forceInstant && Random.nextDouble() < 0.48) {
        val npcHit = Random.nextInt(0, npc.maxHit + 1)
        hitSplats.add(HitSplat(nextSplatId++, playerPos, npcHit, if (npcHit == 0) Hitmask.NONE else Hitmask.RED, serverTick))
        currentHp = (currentHp - npcHit).coerceAtLeast(1)
      }
    }
  }

  private fun dropLoot(npc: NpcEntity) {
    groundItems.add(GroundItem(nextUid++, Item(526, 1), "Bones", npc.position, playerName, isGlobal = false, showDelay = 6, globalTimer = 150))
    groundItems.add(GroundItem(nextUid++, Item(12746, 1), "Mysterious emblem", npc.position, playerName, isGlobal = false, showDelay = 6, globalTimer = 150))
    val coinDrop = Random.nextInt(25_000, 180_000)
    groundItems.add(GroundItem(nextUid++, Item(995, coinDrop), "Coins", npc.position, playerName, isGlobal = false, showDelay = 6, globalTimer = 150))
  }

  private fun processNpcsTick() {
    for (i in npcs.indices) {
      val npc = npcs[i]
      if (!npc.alive) {
        val left = npc.respawnTicksRemaining - 1
        if (left <= 0) {
          npcs[i] = npc.copy(alive = true, currentHp = npc.maxHp, position = npc.spawnPosition, respawnTicksRemaining = 0)
        } else {
          npcs[i] = npc.copy(respawnTicksRemaining = left)
        }
        continue
      }
      if (npc.wanderRadius > 0 && targetNpcUid != npc.uid && pendingInteractionNpcUid != npc.uid && Random.nextInt(8) == 0) {
        val candidate = npc.position.transform(Random.nextInt(-1, 2), Random.nextInt(-1, 2))
        if (candidate.distanceTo(npc.spawnPosition) <= npc.wanderRadius &&
          !clipping.isBlocked(candidate.x, candidate.y, candidate.z) &&
          candidate != playerPos
        ) {
          npcs[i] = npc.copy(position = candidate)
        }
      }
    }
  }

  private fun processGroundItemsTick() {
    val iter = groundItems.iterator()
    while (iter.hasNext()) {
      val g = iter.next()
      if (g.hasBeenPickedUp) {
        iter.remove()
        continue
      }
      if (!g.isGlobal && g.showDelay > 0) {
        g.showDelay--
        if (g.showDelay <= 0 && g.goGlobal) g.isGlobal = true
      } else {
        g.globalTimer--
        if (g.globalTimer <= 0) iter.remove()
      }
    }
  }

  // --- Player & World Actions ---

  @Synchronized
  fun walkTo(worldX: Int, worldY: Int) {
    activeDialogue = null
    targetNpcUid = null
    pendingInteractionNpcUid = null
    pendingInteractionObjPos = null
    val path = RS317PathFinder.findPath(clipping, playerPos, worldX, worldY, moveNear = true)
    if (path.isNotEmpty()) {
      movementQueue.setPath(path)
      addLog(LogChannel.PLAYER, "RS317PathFinder queued ${path.size} step(s) to ($worldX, $worldY).")
    }
    publish()
  }

  @Synchronized
  fun interactNpc(uid: Long) {
    val npc = npcs.firstOrNull { it.uid == uid && it.alive } ?: return
    if (npc.role == NpcRole.MONSTER || npc.role == NpcRole.PKER) {
      targetNpcUid = npc.uid
      pendingInteractionNpcUid = null
      addChat("Attacking ${npc.name} (lvl-${npc.combatLevel})...")
      val weaponId = equipment[EquipmentSlot.WEAPON]?.id ?: 0
      val range = if (weaponId in listOf(9185, 11235, 11785, 861)) 6 else 1
      if (playerPos.distanceTo(npc.position) > range) {
        movementQueue.setPath(RS317PathFinder.findPath(clipping, playerPos, npc.position.x, npc.position.y, moveNear = true))
      }
      publish()
      return
    }
    if (playerPos.distanceTo(npc.position) <= 1) {
      executeNpcInteract(npc)
    } else {
      pendingInteractionNpcUid = npc.uid
      movementQueue.setPath(RS317PathFinder.findPath(clipping, playerPos, npc.position.x, npc.position.y, moveNear = true))
    }
    publish()
  }

  private fun executeNpcInteract(npc: NpcEntity) {
    activeDialogue = when (npc.role) {
      NpcRole.EMBLEM_TRADER -> DialogueScripts.emblemTrader(isSkulled)
      NpcRole.MAGE_SHOP -> DialogueScripts.mageShop()
      NpcRole.RANGE_SHOP -> DialogueScripts.rangeShop()
      NpcRole.ARMOUR_SHOP -> DialogueScripts.meleeShop()
      NpcRole.JEWELRY_SHOP -> {
        selectShop(7)
        DialogueScripts.statement("Jewelry trader", "Opened Jewelries Store (world_shops.json #7).")
      }
      NpcRole.HEALER -> DialogueScripts.healer()
      NpcRole.BANKER -> DialogueScripts.banker()
      NpcRole.SHOPKEEPER -> DialogueScripts.shopkeeper()
      else -> DialogueScripts.statement(npc.name, "Edgeville is bustling with PKers today!")
    }
    addLog(LogChannel.PLAYER, "Opened dialogue with ${npc.name} (#${npc.id}).")
  }

  @Synchronized
  fun interactObject(obj: WorldObject) {
    if (playerPos.distanceTo(obj.position) <= 1) {
      executeObjectInteract(obj)
    } else {
      pendingInteractionObjPos = obj.position
      movementQueue.setPath(RS317PathFinder.findPath(clipping, playerPos, obj.position.x, obj.position.y, moveNear = true))
    }
    publish()
  }

  private fun executeObjectInteract(obj: WorldObject) {
    when (obj.kind) {
      WorldObjectKind.ANCIENT_ALTAR -> {
        currentPrayer = skills[SkillType.PRAYER]?.maxLevel ?: 99
        specialEnergy = 100
        addChat("The Ancient Altar restores your Prayer and Special Energy!")
        graphicEffects.add(GraphicEffect(nextGfxId++, playerPos, Graphic(392), "ANCIENT", serverTick))
      }
      WorldObjectKind.ALTAR -> {
        currentPrayer = skills[SkillType.PRAYER]?.maxLevel ?: 99
        currentHp = skills[SkillType.HITPOINTS]?.maxLevel ?: 99
        movementQueue.restoreEnergy(100.0)
        addChat("You pray at the altar and restore HP, Prayer, and Run energy.")
        graphicEffects.add(GraphicEffect(nextGfxId++, playerPos, Graphic(436), "ALTAR", serverTick))
      }
      WorldObjectKind.PORTAL_14911 -> {
        startTeleport(Position(3092, 3524, 0), "Wilderness Border", TeleportType.ANCIENT)
      }
      WorldObjectKind.BANK_BOOTH -> {
        activeDialogue = DialogueScripts.banker()
      }
      WorldObjectKind.TREE, WorldObjectKind.OAK_TREE -> {
        addXp(SkillType.WOODCUTTING, 25)
        giveItem(Item(1511, 1))
        addChat("You chop some logs from the tree.")
      }
      WorldObjectKind.FURNACE -> {
        addXp(SkillType.SMITHING, 20)
        addChat("The Edgeville furnace glows warmly (+20 Smithing XP).")
      }
      WorldObjectKind.ANVIL -> {
        addXp(SkillType.SMITHING, 25)
        addChat("You strike the anvil (+25 Smithing XP).")
      }
      else -> addChat("You examine ${obj.name} (#${obj.id}).")
    }
  }

  @Synchronized
  fun pickupGroundItem(uid: Long) {
    val g = groundItems.firstOrNull { it.uid == uid && !it.hasBeenPickedUp } ?: return
    if (giveItem(g.item)) {
      g.hasBeenPickedUp = true
      groundItems.remove(g)
      addChat("You pick up ${g.item.amount}x ${g.name}.")
    } else {
      addChat("Your inventory is full.")
    }
    publish()
  }

  @Synchronized
  fun advanceDialogue() {
    activeDialogue = activeDialogue?.nextStep
    publish()
  }

  @Synchronized
  fun selectDialogueOption(actionKey: String) {
    activeDialogue = null
    when {
      actionKey.startsWith("open_shop_") -> {
        val id = actionKey.removePrefix("open_shop_").toIntOrNull() ?: 9
        selectShop(id)
      }
      actionKey == "sell_emblems" -> {
        val emblems = countInInventory(12746)
        if (emblems > 0) {
          removeItemById(12746, emblems)
          val gained = emblems * 100
          pkPoints += gained
          addChat("Sold ${emblems}x Mysterious emblem for $gained PKP!")
          activeDialogue = DialogueScripts.statement("Emblem trader", "Thanks, adventurer..", "You've received $gained PKP. Use it wisely.")
        } else {
          activeDialogue = DialogueScripts.statement("Emblem trader", "You don't have any emblems", "in your inventory...")
        }
      }
      actionKey == "toggle_skull" -> {
        isSkulled = !isSkulled
        addChat(if (isSkulled) "You are now skulled! Watch out in the Wilderness." else "Your PK skull has been cleared.")
      }
      actionKey == "heal_full" -> {
        currentHp = skills[SkillType.HITPOINTS]?.maxLevel ?: 99
        currentPrayer = skills[SkillType.PRAYER]?.maxLevel ?: 99
        specialEnergy = 100
        movementQueue.restoreEnergy(100.0)
        addChat("Surgeon General Tafani restores your vitals and 100% Spec!")
      }
      actionKey == "tp_edgeville" -> startTeleport(RegionClipping.DEFAULT_POSITION, "Edgeville Plaza", TeleportType.NORMAL)
      actionKey == "tp_ditch" -> startTeleport(Position(3092, 3519, 0), "Wilderness Ditch", TeleportType.NORMAL)
      actionKey == "tp_wildy" -> startTeleport(Position(3092, 3525, 0), "Wilderness North", TeleportType.ANCIENT)
      actionKey == "tp_bank" -> startTeleport(Position(3086, 3494, 0), "Edgeville Bank", TeleportType.NORMAL)
    }
    publish()
  }

  @Synchronized
  fun dismissDialogue() {
    activeDialogue = null
    publish()
  }

  @Synchronized
  fun toggleRun() {
    if (movementQueue.runEnergy < 1.0) {
      addChat("You do not have enough run energy.")
      return
    }
    movementQueue.isRunning = !movementQueue.isRunning
    publish()
  }

  @Synchronized
  fun startTeleport(dest: Position, label: String, type: TeleportType = TeleportType.NORMAL) {
    val now = System.currentTimeMillis()
    val error = TeleportHandler.checkCanTeleport(lastTeleportMs, now, isTeleblocked)
    if (error != null) {
      addChat(error)
      publish()
      return
    }
    lastTeleportMs = now
    pendingTeleportTick = serverTick + type.startTick
    pendingTeleportDest = dest
    pendingTeleportLabel = label
    movementQueue.reset()
    targetNpcUid = null
    graphicEffects.add(GraphicEffect(nextGfxId++, playerPos, type.startGraphic, type.name, serverTick))
    addChat("Casting $label (${type.name}, ${type.startTick} ticks)...")
    publish()
  }

  @Synchronized
  fun breakTab(slotIndex: Int) {
    val item = inventory.getOrNull(slotIndex) ?: return
    val tab = TabData.findByItemId(item.id) ?: return
    removeItemAt(slotIndex, 1)
    startTeleport(tab.location, "${tab.label} tab", TeleportType.TELE_TAB)
  }

  @Synchronized
  fun useInventoryItem(slotIndex: Int) {
    val item = inventory.getOrNull(slotIndex) ?: return
    val meta = BonusManager.getItemMeta(item.id)
    val tab = TabData.findByItemId(item.id)
    if (tab != null) {
      breakTab(slotIndex)
      return
    }
    val op = OperationsHandler.find(item.id)
    if (op != null && meta.slot == null) {
      activeDialogue = DialogueScripts.gloryRub()
      publish()
      return
    }
    when {
      meta.slot != null -> equipItem(slotIndex)
      meta.category == ItemCategory.FOOD -> {
        removeItemAt(slotIndex, 1)
        val maxHp = skills[SkillType.HITPOINTS]?.maxLevel ?: 99
        currentHp = (currentHp + meta.healAmount).coerceAtMost(maxHp)
        addChat("You eat the ${itemNameResolver(item.id)} and heal ${meta.healAmount} HP.")
      }
      meta.category == ItemCategory.BONES -> {
        removeItemAt(slotIndex, 1)
        addXp(SkillType.PRAYER, 15)
        addChat("You bury the bones (+15 Prayer XP).")
      }
      else -> addChat(meta.examine)
    }
    publish()
  }

  @Synchronized
  fun operateEquipped(slot: EquipmentSlot) {
    val item = equipment[slot] ?: return
    val op = OperationsHandler.find(item.id)
    if (op != null) {
      activeDialogue = DialogueScripts.gloryRub()
    } else {
      addChat("You cannot operate that item.")
    }
    publish()
  }

  @Synchronized
  fun equipItem(slotIndex: Int) {
    val item = inventory.getOrNull(slotIndex) ?: return
    val slot = BonusManager.getItemMeta(item.id).slot ?: return
    val current = equipment[slot]
    equipment[slot] = if (BonusManager.getItemMeta(item.id).stackable) item else item.copy(amount = 1)
    inventory[slotIndex] = current
    if (slot == EquipmentSlot.WEAPON) {
      isSpecialActivated = false
    }
    addLog(LogChannel.PLAYER, "Equipped ${itemNameResolver(item.id)} (#${item.id}) to ${slot.label}.")
    publish()
  }

  @Synchronized
  fun unequipSlot(slot: EquipmentSlot) {
    val item = equipment[slot] ?: return
    if (giveItem(item)) {
      equipment.remove(slot)
      if (slot == EquipmentSlot.WEAPON) isSpecialActivated = false
    } else {
      addChat("Your inventory is full.")
    }
    publish()
  }

  @Synchronized
  fun dropItem(slotIndex: Int) {
    val item = inventory.getOrNull(slotIndex) ?: return
    inventory[slotIndex] = null
    groundItems.add(
      GroundItem(nextUid++, item, itemNameResolver(item.id), playerPos, playerName, isGlobal = false, showDelay = 12, globalTimer = 180),
    )
    addChat("Dropped ${item.amount}x ${itemNameResolver(item.id)}.")
    publish()
  }

  // --- Hardened Command Dispatcher (fixes CommandPacketListener.java vulnerability!) ---

  @Synchronized
  fun setPlayerRights(rights: PlayerRights) {
    playerRights = rights
    addLog(LogChannel.PLAYER, "Switched active role to ${rights.label} (rank=${rights.rank}) for command-guard testing.")
    publish()
  }

  @Synchronized
  fun executeCommand(rawInput: String) {
    val cleaned = rawInput.trim().removePrefix("::")
    if (cleaned.isEmpty()) return
    val parts = cleaned.split(Regex("\\s+"))
    val cmd = parts[0].lowercase()

    if (!ServerSecurity.canExecuteCommand(playerRights, cmd)) {
      val req = ServerSecurity.requiredRightsForCommand(cmd)
      lastCommandResult = "BLOCKED: ::$cmd requires ${req.label} (current: ${playerRights.label})."
      addLog(LogChannel.PLAYER, lastCommandResult)
      addChat(lastCommandResult)
      publish()
      return
    }

    lastCommandResult = when (cmd) {
      "pos" -> "Position: $playerPos (Wildy Lvl ${RegionClipping.wildernessLevel(playerPos.y)})"
      "skull" -> {
        isSkulled = !isSkulled
        "Skull toggled: $isSkulled"
      }
      "heal" -> {
        currentHp = skills[SkillType.HITPOINTS]?.maxLevel ?: 99
        currentPrayer = skills[SkillType.PRAYER]?.maxLevel ?: 99
        "Restored HP and Prayer to max."
      }
      "spec" -> {
        specialEnergy = 100
        "Special attack energy restored to 100%."
      }
      "master" -> {
        maxPlayerStats()
        "All skills boosted to 99."
      }
      "item" -> {
        val id = parts.getOrNull(1)?.toIntOrNull()
        val qty = parts.getOrNull(2)?.toIntOrNull()?.coerceIn(1, 100_000_000) ?: 1
        if (id == null) "Usage: ::item <id> [amount]"
        else {
          spawnItemToBag(id, itemNameResolver(id), qty)
          "Spawned ${qty}x ${itemNameResolver(id)} (#$id)."
        }
      }
      "tele" -> {
        val x = parts.getOrNull(1)?.toIntOrNull()
        val y = parts.getOrNull(2)?.toIntOrNull()
        if (x == null || y == null) "Usage: ::tele <x> <y>"
        else {
          startTeleport(Position(x, y, 0), "($x, $y)", TeleportType.NORMAL)
          "Teleport queued to ($x, $y)."
        }
      }
      else -> "Executed ::$cmd as ${playerRights.label}."
    }
    addLog(LogChannel.PLAYER, "CMD OK ($playerRights): ::$cleaned -> $lastCommandResult")
    publish()
  }

  // --- Bank & Shop with EnterSyntax ---

  @Synchronized
  fun openSyntaxPrompt(prompt: EnterSyntaxPrompt) {
    activeSyntaxPrompt = prompt
    publish()
  }

  @Synchronized
  fun dismissSyntaxPrompt() {
    activeSyntaxPrompt = null
    publish()
  }

  @Synchronized
  fun submitSyntax(input: String) {
    val prompt = activeSyntaxPrompt ?: return
    activeSyntaxPrompt = null
    when (prompt) {
      is EnterSyntaxPrompt.BankX -> depositItem(prompt.itemId, input.toIntOrNull()?.coerceAtLeast(1) ?: 1)
      is EnterSyntaxPrompt.WithdrawBankX -> withdrawItem(prompt.itemId, input.toIntOrNull()?.coerceAtLeast(1) ?: 1)
      is EnterSyntaxPrompt.BuyX -> buyFromShop(prompt.itemId, input.toIntOrNull()?.coerceAtLeast(1) ?: 1)
      is EnterSyntaxPrompt.SellX -> sellToShop(prompt.itemId, input.toIntOrNull()?.coerceAtLeast(1) ?: 1)
      is EnterSyntaxPrompt.PriceCheckX -> {
        val qty = input.toIntOrNull()?.coerceAtLeast(1) ?: 1
        val value = BonusManager.getItemMeta(prompt.itemId).value.toLong() * qty
        addChat("PriceCheckX: ${qty}x ${prompt.itemName} = $value gp.")
      }
      is EnterSyntaxPrompt.TradeX -> {
        val qty = input.toIntOrNull()?.coerceAtLeast(1) ?: 1
        addChat("TradeX: Queued offer of ${qty}x ${prompt.itemName} (local sandbox).")
      }
      is EnterSyntaxPrompt.SearchBank -> bankSearchQuery = input.trim()
      is EnterSyntaxPrompt.JoinClanChat -> {
        val validated = ServerSecurity.validateClanName(input)
        if (validated == null) {
          addChat("Rejected invalid clan name (blocked unsafe characters).")
          addLog(LogChannel.PLAYER, "SECURITY blocked unsafe clan name input.")
        } else {
          clanChannel = validated
          addChat("Now talking in clan channel: $clanChannel.")
        }
      }
    }
    publish()
  }

  @Synchronized
  fun depositItem(itemId: Int, amount: Int) {
    val total = countInInventory(itemId)
    val toMove = amount.coerceAtMost(total)
    if (toMove <= 0) return
    removeItemById(itemId, toMove)
    val existingIdx = bank.indexOfFirst { it.itemId == itemId }
    if (existingIdx >= 0) bank[existingIdx] = bank[existingIdx].copy(amount = bank[existingIdx].amount + toMove)
    else bank.add(BankEntry(itemId, toMove))
    publish()
  }

  @Synchronized
  fun withdrawItem(itemId: Int, amount: Int) {
    val idx = bank.indexOfFirst { it.itemId == itemId }
    if (idx < 0) return
    val entry = bank[idx]
    val toMove = amount.coerceAtMost(entry.amount)
    if (giveItem(Item(itemId, toMove))) {
      val rem = entry.amount - toMove
      if (rem <= 0) bank.removeAt(idx) else bank[idx] = entry.copy(amount = rem)
    } else {
      addChat("Not enough inventory space.")
    }
    publish()
  }

  @Synchronized
  fun buyFromShop(itemId: Int, qty: Int) {
    val idx = shopItems.indexOfFirst { it.itemId == itemId }
    if (idx < 0) return
    val shop = shopItems[idx]
    val count = qty.coerceAtMost(shop.stock)
    if (count <= 0) return
    val cost = shop.price.toLong() * count
    if (countInInventory(995).toLong() < cost) {
      addChat("You need $cost coins to buy ${count}x ${shop.name}.")
      return
    }
    if (giveItem(Item(itemId, count))) {
      removeItemById(995, cost.toInt())
      shopItems[idx] = shop.copy(stock = shop.stock - count)
      addChat("Bought ${count}x ${shop.name} for $cost gp.")
    } else {
      addChat("Not enough inventory space.")
    }
    publish()
  }

  @Synchronized
  fun sellToShop(itemId: Int, qty: Int) {
    val owned = countInInventory(itemId)
    val count = qty.coerceAtMost(owned)
    if (count <= 0 || itemId == 995) return
    val unitPrice = max(1, (BonusManager.getItemMeta(itemId).value * 0.6).toInt())
    removeItemById(itemId, count)
    giveItem(Item(995, unitPrice * count))
    addChat("Sold ${count}x ${itemNameResolver(itemId)} for ${unitPrice * count} gp.")
    publish()
  }

  // --- Definitions Browser Spawn Actions ---

  @Synchronized
  fun spawnItemToBag(itemId: Int, name: String, amount: Int = 1) {
    if (giveItem(Item(itemId, amount))) {
      addChat("Spawned ${amount}x $name (#$itemId).")
      addLog(LogChannel.WORLD, "GM ::item $itemId $amount ($name)")
    } else {
      addChat("Your inventory is full.")
    }
    publish()
  }

  @Synchronized
  fun spawnGroundItemNearPlayer(itemId: Int, name: String) {
    groundItems.add(GroundItem(nextUid++, Item(itemId, 1), name, playerPos, playerName, isGlobal = true, showDelay = 0, globalTimer = 200))
    publish()
  }

  @Synchronized
  fun spawnNpcNearPlayer(npcId: Int, name: String) {
    val spawnPos = movementQueue.stepAway(playerPos)
    npcs.add(
      NpcEntity(
        uid = nextUid++,
        id = npcId,
        name = name,
        role = NpcRole.MONSTER,
        position = spawnPos,
        spawnPosition = spawnPos,
        combatLevel = (npcId % 80).coerceAtLeast(10),
        maxHp = 65,
        currentHp = 65,
        maxHit = 12,
        wanderRadius = 2,
        isCustomSpawn = true,
      ),
    )
    addChat("Spawned NPC $name (#$npcId) at $spawnPos.")
    publish()
  }

  @Synchronized
  fun spawnObjectNearPlayer(objId: Int, name: String) {
    val pos = movementQueue.stepAway(playerPos)
    objects.add(WorldObject(objId, name, WorldObjectKind.CUSTOM, pos, solid = false, isCustom = true))
    addChat("Placed object $name (#$objId) at $pos.")
    publish()
  }

  // --- Engine & JAGGRAB ---

  @Synchronized
  fun toggleEngineRunning() {
    isEngineRunning = !isEngineRunning
    publish()
  }

  @Synchronized
  fun setTickInterval(ms: Long) {
    tickIntervalMs = ms.coerceIn(200L, 1200L)
    publish()
  }

  @Synchronized
  fun sendOnDemandTest(descriptor: FileDescriptor, priority: OnDemandRequest.Priority) {
    val req = jagGrab.enqueueOnDemand(descriptor, priority, serverTick)
    addLog(LogChannel.NET, "Queued OnDemandRequest #${req.id} ($descriptor, $priority, ${req.simulatedSizeBytes}B).")
    publish()
  }

  @Synchronized
  fun sendJagGrabTest(path: String) {
    val res = jagGrab.enqueueJagGrab(path, serverTick)
    addLog(LogChannel.NET, "JAGGRAB GET $path -> ${res.status} (${res.bytesServed}B).")
    publish()
  }

  @Synchronized
  fun maxPlayerStats() {
    SkillType.entries.forEach { type ->
      skills[type] = SkillState(type, 99, 99, SkillType.experienceForLevel(99))
    }
    currentHp = 99
    currentPrayer = 99
    specialEnergy = 100
    addChat("All skills boosted to 99 (::master).")
    publish()
  }

  @Synchronized
  fun markSaved() {
    saveCount++
    publish()
  }

  @Synchronized
  fun clearSearch() {
    bankSearchQuery = ""
    publish()
  }

  // --- Internal Helpers ---

  private fun giveItem(item: Item): Boolean {
    val stackable = BonusManager.getItemMeta(item.id).stackable
    if (stackable) {
      val idx = inventory.indexOfFirst { it?.id == item.id }
      if (idx >= 0) {
        val existing = inventory[idx]!!
        val safeAmt = (existing.amount.toLong() + item.amount.toLong()).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        inventory[idx] = existing.copy(amount = safeAmt)
        return true
      }
      val empty = inventory.indexOfFirst { it == null }
      if (empty < 0) return false
      inventory[empty] = item
      return true
    }
    var remaining = item.amount
    while (remaining > 0) {
      val empty = inventory.indexOfFirst { it == null }
      if (empty < 0) return remaining < item.amount
      inventory[empty] = Item(item.id, 1)
      remaining--
    }
    return true
  }

  private fun removeItemAt(slotIndex: Int, amount: Int) {
    val item = inventory.getOrNull(slotIndex) ?: return
    val left = item.amount - amount
    inventory[slotIndex] = if (left <= 0) null else item.copy(amount = left)
  }

  private fun removeItemById(itemId: Int, amount: Int) {
    var left = amount
    for (i in inventory.indices) {
      val slot = inventory[i] ?: continue
      if (slot.id != itemId) continue
      val take = left.coerceAtMost(slot.amount)
      removeItemAt(i, take)
      left -= take
      if (left <= 0) break
    }
  }

  private fun countInInventory(itemId: Int): Int =
    inventory.filterNotNull().filter { it.id == itemId }.sumOf { it.amount }

  private fun addXp(type: SkillType, xp: Int) {
    val cur = skills[type] ?: return
    val newXp = (cur.experience + xp).coerceAtMost(SkillType.MAX_EXPERIENCE)
    val newMax = SkillType.levelForExperience(newXp)
    val leveledUp = newMax > cur.maxLevel
    skills[type] = cur.copy(
      experience = newXp,
      maxLevel = newMax,
      currentLevel = if (leveledUp) newMax else cur.currentLevel,
    )
    if (leveledUp) {
      activeBanner = ActiveGraphicBanner("Level Up!", "${type.displayName} reached $newMax", serverTick)
      graphicEffects.add(GraphicEffect(nextGfxId++, playerPos, Graphic(199), "LVL $newMax", serverTick))
    }
  }

  private fun addChat(text: String) {
    chatMessages.addFirst(text)
    while (chatMessages.size > 20) chatMessages.removeLast()
  }

  private fun addLog(channel: LogChannel, message: String) {
    serverLogs.addFirst(ServerLogEntry(nextLogId++, serverTick, System.currentTimeMillis(), channel, message))
    while (serverLogs.size > 100) serverLogs.removeLast()
  }

  private fun publish() {
    val maxHp = skills[SkillType.HITPOINTS]?.maxLevel ?: 99
    val maxPrayer = skills[SkillType.PRAYER]?.maxLevel ?: 99
    val weaponId = equipment[EquipmentSlot.WEAPON]?.id ?: 0
    val special = CombatSpecial.forWeaponId(weaponId)
    val bonus = BonusManager.compute(equipment, skills, specialActive = isSpecialActivated)
    _state.value = GameState(
      playerName = playerName,
      playerRights = playerRights,
      clanChannel = clanChannel,
      playerPosition = playerPos,
      facing = movementQueue.lastDirection,
      movementStatus = movementQueue.status,
      queuedPath = movementQueue.getQueuedSteps(),
      isRunning = movementQueue.isRunning,
      runEnergy = movementQueue.runEnergy.toInt(),
      currentHp = currentHp.coerceIn(0, maxHp),
      maxHp = maxHp,
      currentPrayer = currentPrayer.coerceIn(0, maxPrayer),
      maxPrayer = maxPrayer,
      specialEnergy = specialEnergy,
      isSpecialActivated = isSpecialActivated,
      equippedSpecial = special,
      weaponInterfaceName = weaponInterfaceResolver(weaponId),
      isSkulled = isSkulled,
      wildernessLevel = RegionClipping.wildernessLevel(playerPos.y),
      pkPoints = pkPoints,
      combatLevel = BonusManager.combatLevel(skills),
      totalLevel = skills.values.sumOf { it.maxLevel },
      inCombatTargetUid = targetNpcUid,
      skills = skills.toMap(),
      inventory = inventory.toList(),
      equipment = equipment.toMap(),
      bank = bank.toList(),
      bankSearchQuery = bankSearchQuery,
      selectedShopId = selectedShopId,
      selectedShopName = currentShopName(),
      availableShops = shopDefinitions.map { it.id to it.name },
      shopItems = shopItems.toList(),
      bonusSnapshot = bonus,
      npcs = npcs.toList(),
      objects = objects.toList(),
      groundItems = groundItems.toList(),
      hitSplats = hitSplats.toList(),
      graphicEffects = graphicEffects.toList(),
      activeDialogue = activeDialogue,
      activeSyntaxPrompt = activeSyntaxPrompt,
      activeBanner = activeBanner,
      serverTick = serverTick,
      tickIntervalMs = tickIntervalMs,
      isEngineRunning = isEngineRunning,
      lastTeleportMs = lastTeleportMs,
      isTeleblocked = isTeleblocked,
      chatMessages = chatMessages.toList(),
      serverLogs = serverLogs.toList(),
      netTelemetry = jagGrab.snapshot(),
      saveCount = saveCount,
      lastCommandResult = lastCommandResult,
    )
  }
}
