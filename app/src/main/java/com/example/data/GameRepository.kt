package com.example.data

import com.example.game.engine.GameState
import com.example.game.model.BankEntry
import com.example.game.model.EquipmentSlot
import com.example.game.model.Item
import com.example.game.model.NpcEntity
import com.example.game.model.NpcRole
import com.example.game.model.Position
import com.example.game.model.SkillState
import com.example.game.model.SkillType
import com.example.game.model.WorldObject
import com.example.game.model.WorldObjectKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

data class LoadedSave(
  val profile: PlayerProfileEntity,
  val skills: Map<SkillType, SkillState>,
  val inventory: List<Item?>,
  val equipment: Map<EquipmentSlot, Item>,
  val bank: List<BankEntry>,
  val customNpcs: List<NpcEntity>,
  val customObjects: List<WorldObject>,
)

class GameRepository(private val dao: ElvargDao) {
  fun observeProfile(): Flow<PlayerProfileEntity?> = dao.observeProfile()

  suspend fun saveState(state: GameState) = withContext(Dispatchers.IO) {
    val profile = PlayerProfileEntity(
      id = 1,
      playerName = state.playerName,
      clanChannel = state.clanChannel,
      posX = state.playerPosition.x,
      posY = state.playerPosition.y,
      posZ = state.playerPosition.z,
      currentHp = state.currentHp,
      runEnergy = state.runEnergy,
      isRunning = state.isRunning,
      tickIntervalMs = state.tickIntervalMs,
      updatedAtMs = System.currentTimeMillis(),
    )
    dao.upsertProfile(profile)

    val slots = mutableListOf<ContainerSlotEntity>()
    state.inventory.forEachIndexed { idx, item ->
      if (item != null) slots.add(ContainerSlotEntity("INV", idx, item.id, item.amount))
    }
    state.equipment.forEach { (slot, item) ->
      slots.add(ContainerSlotEntity("EQ", slot.slotIndex, item.id, item.amount))
    }
    state.bank.forEachIndexed { idx, entry ->
      slots.add(ContainerSlotEntity("BANK", idx, entry.itemId, entry.amount))
    }
    dao.clearSlots()
    if (slots.isNotEmpty()) dao.insertSlots(slots)

    val skills = state.skills.values.map { s ->
      SkillProgressEntity(s.type.id, s.currentLevel, s.maxLevel, s.experience)
    }
    if (skills.isNotEmpty()) dao.upsertSkills(skills)

    val spawns = mutableListOf<WorldSpawnEntity>()
    state.npcs.filter { it.isCustomSpawn }.forEach { n ->
      spawns.add(WorldSpawnEntity(spawnKind = "NPC", defId = n.id, name = n.name, posX = n.spawnPosition.x, posY = n.spawnPosition.y, posZ = n.spawnPosition.z))
    }
    state.objects.filter { it.isCustom }.forEach { o ->
      spawns.add(WorldSpawnEntity(spawnKind = "OBJ", defId = o.id, name = o.name, posX = o.position.x, posY = o.position.y, posZ = o.position.z))
    }
    dao.clearSpawns()
    if (spawns.isNotEmpty()) dao.insertSpawns(spawns)
  }

  suspend fun loadState(): LoadedSave? = withContext(Dispatchers.IO) {
    val profile = dao.getProfile() ?: return@withContext null
    val rawSkills = dao.getAllSkills()
    val skillMap = rawSkills.mapNotNull { row ->
      val type = SkillType.entries.firstOrNull { it.id == row.skillId } ?: return@mapNotNull null
      type to SkillState(type, row.currentLevel, row.maxLevel, row.experience)
    }.toMap()

    val rawSlots = dao.getAllSlots()
    val inv = MutableList<Item?>(28) { null }
    val eq = mutableMapOf<EquipmentSlot, Item>()
    val bankList = mutableListOf<BankEntry>()

    rawSlots.forEach { slot ->
      when (slot.containerType) {
        "INV" -> if (slot.slotIndex in 0..27) inv[slot.slotIndex] = Item(slot.itemId, slot.amount)
        "EQ" -> EquipmentSlot.entries.firstOrNull { it.slotIndex == slot.slotIndex }?.let {
          eq[it] = Item(slot.itemId, slot.amount)
        }
        "BANK" -> bankList.add(BankEntry(slot.itemId, slot.amount))
      }
    }

    val spawns = dao.getAllSpawns()
    val customNpcs = spawns.filter { it.spawnKind == "NPC" }.mapIndexed { i, sp ->
      val pos = Position(sp.posX, sp.posY, sp.posZ)
      NpcEntity(
        uid = 9000L + i,
        id = sp.defId,
        name = sp.name,
        role = NpcRole.MONSTER,
        position = pos,
        spawnPosition = pos,
        combatLevel = (sp.defId % 25).coerceAtLeast(2),
        maxHp = 12,
        currentHp = 12,
        maxHit = 2,
        isCustomSpawn = true,
      )
    }
    val customObjs = spawns.filter { it.spawnKind == "OBJ" }.map { sp ->
      WorldObject(sp.defId, sp.name, WorldObjectKind.CUSTOM, Position(sp.posX, sp.posY, sp.posZ), solid = false, isCustom = true)
    }

    LoadedSave(
      profile = profile,
      skills = skillMap,
      inventory = inv,
      equipment = eq,
      bank = bankList,
      customNpcs = customNpcs,
      customObjects = customObjs,
    )
  }

  suspend fun clearAll() = withContext(Dispatchers.IO) {
    dao.clearProfile()
    dao.clearSlots()
    dao.clearSkills()
    dao.clearSpawns()
  }
}
