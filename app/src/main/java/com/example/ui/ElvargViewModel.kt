package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DefinitionRepository
import com.example.data.ElvargDatabase
import com.example.data.GameRepository
import com.example.game.engine.ElvargGameEngine
import com.example.game.engine.GameState
import com.example.game.model.CatalogEntry
import com.example.game.model.CatalogKind
import com.example.game.model.EquipmentSlot
import com.example.game.model.Position
import com.example.game.model.WorldObject
import com.example.game.network.FileDescriptor
import com.example.game.network.OnDemandRequest
import com.example.game.security.PlayerRights
import com.example.game.syntax.EnterSyntaxPrompt
import com.example.game.teleport.TabData
import com.example.game.teleport.TeleportType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class AppDestination(val route: String) {
  WORLD("world"),
  CHARACTER("character"),
  DEFINITIONS("definitions"),
  SERVER("server"),
}

data class CatalogUiState(
  val isLoading: Boolean = true,
  val selectedKind: CatalogKind = CatalogKind.ITEMS,
  val query: String = "",
  val results: List<CatalogEntry> = emptyList(),
  val itemCount: Int = 0,
  val npcCount: Int = 0,
  val objectCount: Int = 0,
)

class ElvargViewModel(application: Application) : AndroidViewModel(application) {
  private val database = ElvargDatabase.getInstance(application)
  private val gameRepository = GameRepository(database.dao())
  val definitions = DefinitionRepository(application)
  val engine = ElvargGameEngine(
    itemNameResolver = { definitions.itemName(it) },
    weaponInterfaceResolver = { definitions.weaponInterfaceFor(it) },
  )

  val gameState: StateFlow<GameState> = engine.state

  private val _currentDestination = MutableStateFlow(AppDestination.WORLD)
  val currentDestination: StateFlow<AppDestination> = _currentDestination.asStateFlow()

  private val _catalogState = MutableStateFlow(CatalogUiState())
  val catalogState: StateFlow<CatalogUiState> = _catalogState.asStateFlow()

  private val _characterTab = MutableStateFlow(0)
  val characterTab: StateFlow<Int> = _characterTab.asStateFlow()

  private val _serverTab = MutableStateFlow(0)
  val serverTab: StateFlow<Int> = _serverTab.asStateFlow()

  init {
    viewModelScope.launch {
      definitions.ensureLoaded()
      engine.loadShopDefinitions(definitions.shopDefinitions)
      refreshCatalog()
      val saved = gameRepository.loadState()
      if (saved != null) {
        engine.restoreFromSnapshot(
          pos = Position(saved.profile.posX, saved.profile.posY, saved.profile.posZ),
          hp = saved.profile.currentHp,
          energy = saved.profile.runEnergy,
          running = saved.profile.isRunning,
          savedName = saved.profile.playerName,
          savedClan = saved.profile.clanChannel,
          savedSkills = saved.skills,
          savedInventory = saved.inventory,
          savedEquipment = saved.equipment,
          savedBank = saved.bank,
          customNpcs = saved.customNpcs,
          customObjects = saved.customObjects,
          savedTickInterval = saved.profile.tickIntervalMs,
        )
      }
    }

    // Authentic 600ms Elvarg server tick loop
    viewModelScope.launch(Dispatchers.Default) {
      while (isActive) {
        val snap = engine.state.value
        val interval = snap.tickIntervalMs.coerceIn(200L, 1200L)
        if (snap.isEngineRunning) {
          engine.processTick()
        }
        delay(interval)
      }
    }
  }

  fun navigate(destination: AppDestination) {
    _currentDestination.value = destination
  }

  fun selectCharacterTab(index: Int) {
    _characterTab.value = index
  }

  fun selectServerTab(index: Int) {
    _serverTab.value = index
  }

  // --- World / Engine Forwarding ---

  fun walkTo(worldX: Int, worldY: Int) = engine.walkTo(worldX, worldY)
  fun interactNpc(uid: Long) = engine.interactNpc(uid)
  fun interactObject(obj: WorldObject) = engine.interactObject(obj)
  fun pickupGroundItem(uid: Long) = engine.pickupGroundItem(uid)
  fun toggleRun() = engine.toggleRun()
  fun toggleSpecial() = engine.toggleSpecialAttack()
  fun stepOneTick() = engine.processTick()
  fun toggleEngineRunning() = engine.toggleEngineRunning()
  fun setTickInterval(ms: Long) = engine.setTickInterval(ms)
  fun maxPlayerStats() = engine.maxPlayerStats()
  fun selectShop(shopId: Int) = engine.selectShop(shopId)
  fun setPlayerRights(rights: PlayerRights) = engine.setPlayerRights(rights)
  fun executeCommand(raw: String) = engine.executeCommand(raw)

  fun advanceDialogue() = engine.advanceDialogue()
  fun dismissDialogue() = engine.dismissDialogue()
  fun selectDialogueOption(actionKey: String) {
    when {
      actionKey == "open_bank" -> {
        engine.dismissDialogue()
        _characterTab.value = 4
        _currentDestination.value = AppDestination.CHARACTER
      }
      actionKey.startsWith("open_shop_") -> {
        val shopId = actionKey.removePrefix("open_shop_").toIntOrNull() ?: 9
        engine.selectShop(shopId)
        engine.dismissDialogue()
        _characterTab.value = 5
        _currentDestination.value = AppDestination.CHARACTER
      }
      else -> engine.selectDialogueOption(actionKey)
    }
  }

  fun useInventoryItem(slotIndex: Int) = engine.useInventoryItem(slotIndex)
  fun equipItem(slotIndex: Int) = engine.equipItem(slotIndex)
  fun unequipSlot(slot: EquipmentSlot) = engine.unequipSlot(slot)
  fun operateEquipped(slot: EquipmentSlot) = engine.operateEquipped(slot)
  fun dropItem(slotIndex: Int) = engine.dropItem(slotIndex)
  fun depositItem(itemId: Int, amount: Int) = engine.depositItem(itemId, amount)
  fun withdrawItem(itemId: Int, amount: Int) = engine.withdrawItem(itemId, amount)
  fun buyFromShop(itemId: Int, amount: Int) = engine.buyFromShop(itemId, amount)
  fun sellToShop(itemId: Int, amount: Int) = engine.sellToShop(itemId, amount)
  fun clearBankSearch() = engine.clearSearch()

  fun openSyntax(prompt: EnterSyntaxPrompt) = engine.openSyntaxPrompt(prompt)
  fun dismissSyntax() = engine.dismissSyntaxPrompt()
  fun submitSyntax(text: String) = engine.submitSyntax(text)

  fun castTeleport(dest: Position, label: String, type: TeleportType) =
    engine.startTeleport(dest, label, type)

  fun castTabQuick(tab: TabData) {
    val slot = gameState.value.inventory.indexOfFirst { it?.id == tab.tablet.id }
    if (slot >= 0) {
      engine.breakTab(slot)
    } else {
      engine.startTeleport(tab.location, tab.label, TeleportType.NORMAL)
    }
  }

  fun resolveItemName(itemId: Int): String = definitions.itemName(itemId)

  // --- Network / Cache Console ---

  fun queueOnDemand(descriptor: FileDescriptor, priority: OnDemandRequest.Priority) =
    engine.sendOnDemandTest(descriptor, priority)

  fun queueJagGrab(path: String) = engine.sendJagGrabTest(path)

  // --- Definitions Browser ---

  fun selectCatalogKind(kind: CatalogKind) {
    _catalogState.value = _catalogState.value.copy(selectedKind = kind)
    refreshCatalog()
  }

  fun updateCatalogQuery(query: String) {
    _catalogState.value = _catalogState.value.copy(query = query)
    refreshCatalog()
  }

  private fun refreshCatalog() {
    val cur = _catalogState.value
    viewModelScope.launch(Dispatchers.IO) {
      val list = definitions.search(cur.selectedKind, cur.query, limit = 100)
      _catalogState.value = cur.copy(
        isLoading = !definitions.isLoaded,
        results = list,
        itemCount = definitions.itemCount,
        npcCount = definitions.npcCount,
        objectCount = definitions.objectCount,
      )
    }
  }

  fun spawnCatalogItem(entry: CatalogEntry, amount: Int = 1) {
    engine.spawnItemToBag(entry.id, entry.name, amount)
  }

  fun dropCatalogItem(entry: CatalogEntry) {
    engine.spawnGroundItemNearPlayer(entry.id, entry.name)
    _currentDestination.value = AppDestination.WORLD
  }

  fun spawnCatalogNpc(entry: CatalogEntry) {
    engine.spawnNpcNearPlayer(entry.id, entry.name)
    _currentDestination.value = AppDestination.WORLD
  }

  fun spawnCatalogObject(entry: CatalogEntry) {
    engine.spawnObjectNearPlayer(entry.id, entry.name)
    _currentDestination.value = AppDestination.WORLD
  }

  // --- Persistence ---

  fun saveWorld() {
    viewModelScope.launch {
      gameRepository.saveState(engine.state.value)
      engine.markSaved()
    }
  }

  fun resetWorld() {
    viewModelScope.launch {
      gameRepository.clearAll()
      engine.resetToFreshWorld()
    }
  }
}
