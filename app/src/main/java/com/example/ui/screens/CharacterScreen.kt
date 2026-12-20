package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.combat.BonusManager
import com.example.game.engine.GameState
import com.example.game.model.EquipmentSlot
import com.example.game.model.Item
import com.example.game.model.Position
import com.example.game.model.SkillType
import com.example.game.syntax.EnterSyntaxPrompt
import com.example.game.teleport.TabData
import com.example.game.teleport.TeleportType
import com.example.ui.components.EmptyPlaceholderCard
import com.example.ui.components.ItemGlyphBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.formatRsAmount
import com.example.ui.theme.EnergyAmber
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.HealthCrimson
import com.example.ui.theme.HerbEmerald
import com.example.ui.theme.MagicAzure
import com.example.ui.theme.PrayerCyan

private data class CharSubTab(val labelRes: Int, val icon: ImageVector)

private val characterTabs = listOf(
  CharSubTab(R.string.tab_inventory, Icons.Filled.Backpack),
  CharSubTab(R.string.tab_equipment, Icons.Filled.Shield),
  CharSubTab(R.string.tab_skills, Icons.Filled.BarChart),
  CharSubTab(R.string.tab_spells, Icons.Filled.AutoFixHigh),
  CharSubTab(R.string.tab_bank, Icons.Filled.AccountBalance),
  CharSubTab(R.string.tab_shop, Icons.Filled.Storefront),
)

@Composable
fun CharacterScreen(
  state: GameState,
  selectedTab: Int,
  onSelectTab: (Int) -> Unit,
  resolveItemName: (Int) -> String,
  onUseInventoryItem: (Int) -> Unit,
  onDropItem: (Int) -> Unit,
  onUnequipSlot: (EquipmentSlot) -> Unit,
  onOperateEquipped: (EquipmentSlot) -> Unit,
  onDepositItem: (Int, Int) -> Unit,
  onWithdrawItem: (Int, Int) -> Unit,
  onBuyItem: (Int, Int) -> Unit,
  onSellItem: (Int, Int) -> Unit,
  onSelectShop: (Int) -> Unit,
  onOpenSyntax: (EnterSyntaxPrompt) -> Unit,
  onClearBankSearch: () -> Unit,
  onCastTeleport: (Position, String, TeleportType) -> Unit,
  onMaxStats: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .padding(horizontal = 12.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // Character Summary Header
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = MaterialTheme.colorScheme.surfaceContainer,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = state.playerName,
            style = MaterialTheme.typography.headlineSmall,
            color = GoldBright,
          )
          Text(
            text = "Combat ${state.combatLevel} • Total ${state.totalLevel} • Clan: ${state.clanChannel}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = MaterialTheme.colorScheme.primaryContainer,
          border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.6f)),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(Icons.Filled.MonetizationOn, contentDescription = null, tint = EnergyAmber, modifier = Modifier.size(16.dp))
            Text(
              text = "${formatRsAmount(state.coinsInBag)} gp",
              style = MaterialTheme.typography.labelMedium,
              color = GoldBright,
            )
          }
        }
      }
    }

    // Horizontal OSRS Tab Strip
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      characterTabs.forEachIndexed { idx, tab ->
        val selected = idx == selectedTab
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
          border = BorderStroke(
            1.dp,
            if (selected) GoldPrimary else MaterialTheme.colorScheme.outline,
          ),
          modifier = Modifier
            .height(48.dp)
            .clickable { onSelectTab(idx) }
            .testTag("character_tab_$idx"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = tab.icon,
              contentDescription = stringResource(tab.labelRes),
              tint = if (selected) GoldBright else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = stringResource(tab.labelRes),
              style = MaterialTheme.typography.labelLarge,
              color = if (selected) GoldBright else MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }
    }

    // Active Tab Content
    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
      when (selectedTab) {
        0 -> InventoryTab(
          inventory = state.inventory,
          resolveItemName = resolveItemName,
          onUse = onUseInventoryItem,
          onDrop = onDropItem,
          onBankX = { slot, item ->
            onOpenSyntax(EnterSyntaxPrompt.BankX(slot, item.id, resolveItemName(item.id)))
          },
          onPriceCheck = { item ->
            onOpenSyntax(EnterSyntaxPrompt.PriceCheckX(item.id, resolveItemName(item.id)))
          },
        )
        1 -> EquipmentTab(
          state = state,
          resolveItemName = resolveItemName,
          onUnequip = onUnequipSlot,
          onOperate = onOperateEquipped,
        )
        2 -> SkillsTab(
          state = state,
          onMaxStats = onMaxStats,
        )
        3 -> MagicTab(
          onCastTeleport = onCastTeleport,
        )
        4 -> BankTab(
          state = state,
          resolveItemName = resolveItemName,
          onWithdrawOne = { id -> onWithdrawItem(id, 1) },
          onWithdrawX = { id, max ->
            onOpenSyntax(EnterSyntaxPrompt.WithdrawBankX(id, resolveItemName(id), max))
          },
          onDepositOne = { id -> onDepositItem(id, 1) },
          onDepositX = { slot, item ->
            onOpenSyntax(EnterSyntaxPrompt.BankX(slot, item.id, resolveItemName(item.id)))
          },
          onSearch = { onOpenSyntax(EnterSyntaxPrompt.SearchBank) },
          onClearSearch = onClearBankSearch,
        )
        5 -> ShopTab(
          state = state,
          resolveItemName = resolveItemName,
          onSelectShop = onSelectShop,
          onBuyOne = { id -> onBuyItem(id, 1) },
          onBuyX = { id, name, price ->
            onOpenSyntax(EnterSyntaxPrompt.BuyX(id, name, price))
          },
          onSellX = { slot, item ->
            val price = (BonusManager.getItemMeta(item.id).value * 0.6).toInt().coerceAtLeast(1)
            onOpenSyntax(EnterSyntaxPrompt.SellX(slot, item.id, resolveItemName(item.id), price))
          },
        )
      }
    }
  }
}

@Composable
private fun InventoryTab(
  inventory: List<Item?>,
  resolveItemName: (Int) -> String,
  onUse: (Int) -> Unit,
  onDrop: (Int) -> Unit,
  onBankX: (Int, Item) -> Unit,
  onPriceCheck: (Item) -> Unit,
) {
  var selectedSlot by remember { mutableStateOf<Int?>(null) }
  val activeItem = selectedSlot?.let { inventory.getOrNull(it) }

  Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
    LazyVerticalGrid(
      columns = GridCells.Fixed(4),
      modifier = Modifier.weight(1f),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      items(28) { idx ->
        val item = inventory.getOrNull(idx)
        val isSelected = selectedSlot == idx && item != null
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
          border = BorderStroke(
            if (isSelected) 2.dp else 1.dp,
            if (isSelected) GoldPrimary else MaterialTheme.colorScheme.outline,
          ),
          modifier = Modifier
            .aspectRatio(1.05f)
            .clickable(enabled = item != null) { selectedSlot = idx }
            .testTag("inventory_slot_$idx"),
        ) {
          if (item != null) {
            val name = resolveItemName(item.id)
            Box(modifier = Modifier.fillMaxSize().padding(6.dp)) {
              ItemGlyphBadge(
                itemId = item.id,
                name = name,
                modifier = Modifier.size(34.dp).align(Alignment.Center),
              )
              if (item.amount > 1) {
                Text(
                  text = formatRsAmount(item.amount),
                  style = MaterialTheme.typography.labelSmall,
                  color = EnergyAmber,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.align(Alignment.TopStart),
                )
              }
              Text(
                text = name,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.BottomCenter),
              )
            }
          }
        }
      }
    }

    if (activeItem != null && selectedSlot != null) {
      val slot = selectedSlot!!
      val name = resolveItemName(activeItem.id)
      val meta = BonusManager.getItemMeta(activeItem.id)
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("$name (#${activeItem.id}) x${activeItem.amount}", style = MaterialTheme.typography.titleSmall, color = GoldBright)
          Text(meta.examine, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
              onClick = { onUse(slot) },
              modifier = Modifier.weight(1f).height(48.dp).testTag("inv_use_button"),
            ) {
              Text(
                when {
                  meta.slot != null -> stringResource(R.string.action_equip)
                  meta.category.name == "FOOD" -> stringResource(R.string.action_eat)
                  meta.category.name == "TELE_TAB" -> stringResource(R.string.action_break)
                  else -> "Use"
                },
                maxLines = 1,
              )
            }
            OutlinedButton(
              onClick = { onBankX(slot, activeItem) },
              modifier = Modifier.weight(1f).height(48.dp).testTag("inv_bankx_button"),
            ) {
              Text("Bank X", maxLines = 1)
            }
            OutlinedButton(
              onClick = { onPriceCheck(activeItem) },
              modifier = Modifier.height(48.dp).testTag("inv_price_button"),
            ) {
              Text("Val", maxLines = 1)
            }
            OutlinedButton(
              onClick = { onDrop(slot); selectedSlot = null },
              modifier = Modifier.height(48.dp).testTag("inv_drop_button"),
            ) {
              Text("Drop", maxLines = 1)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun EquipmentTab(
  state: GameState,
  resolveItemName: (Int) -> String,
  onUnequip: (EquipmentSlot) -> Unit,
  onOperate: (EquipmentSlot) -> Unit,
) {
  val b = state.bonusSnapshot
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    verticalArrangement = Arrangement.spacedBy(10.dp),
    contentPadding = PaddingValues(bottom = 16.dp),
  ) {
    item {
      SectionHeader("Equipped Gear", "Tap a slot to unequip • Amulet of glory (1712) supports Operate")
    }
    items(EquipmentSlot.entries.filter { state.equipment.containsKey(it) || it in listOf(EquipmentSlot.HEAD, EquipmentSlot.AMULET, EquipmentSlot.WEAPON, EquipmentSlot.BODY, EquipmentSlot.SHIELD, EquipmentSlot.LEGS, EquipmentSlot.FEET) }) { slot ->
      val item = state.equipment[slot]
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          if (item != null) {
            ItemGlyphBadge(item.id, resolveItemName(item.id), modifier = Modifier.size(40.dp))
          } else {
            Box(
              modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
              contentAlignment = Alignment.Center,
            ) {
              Icon(Icons.Filled.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
            }
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(slot.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
              text = item?.let { "${resolveItemName(it.id)} (#${it.id})" } ?: "Empty",
              style = MaterialTheme.typography.titleSmall,
              color = if (item != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          if (item != null) {
            if (item.id == 1712) {
              OutlinedButton(
                onClick = { onOperate(slot) },
                modifier = Modifier.height(48.dp).testTag("operate_glory_button"),
              ) {
                Text(stringResource(R.string.action_operate))
              }
            }
            OutlinedButton(
              onClick = { onUnequip(slot) },
              modifier = Modifier.height(48.dp).testTag("unequip_${slot.name.lowercase()}"),
            ) {
              Text(stringResource(R.string.action_unequip))
            }
          }
        }
      }
    }

    item {
      Spacer(Modifier.height(4.dp))
      SectionHeader(
        "BonusManager (#${BonusManager.INTERFACE_ID})",
        "Frames ${BonusManager.MELEE_MAXHIT_FRAME} / ${BonusManager.RANGED_MAXHIT_FRAME} / ${BonusManager.MAGIC_MAXHIT_FRAME}",
      )
      Spacer(Modifier.height(6.dp))
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
              Text("Attack Bonus", style = MaterialTheme.typography.titleSmall, color = GoldBright)
              BonusLine("Stab (1675)", b.attackBonus[0])
              BonusLine("Slash (1676)", b.attackBonus[1])
              BonusLine("Crush (1677)", b.attackBonus[2])
              BonusLine("Magic (1678)", b.attackBonus[3])
              BonusLine("Range (1679)", b.attackBonus[4])
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
              Text("Defence Bonus", style = MaterialTheme.typography.titleSmall, color = PrayerCyan)
              BonusLine("Stab (1680)", b.defenceBonus[0])
              BonusLine("Slash (1681)", b.defenceBonus[1])
              BonusLine("Crush (1682)", b.defenceBonus[2])
              BonusLine("Magic (1683)", b.defenceBonus[3])
              BonusLine("Range (1684)", b.defenceBonus[4])
            }
          }
          HorizontalDivider(color = MaterialTheme.colorScheme.outline)
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Strength (1686): +${b.strengthBonus}", style = MaterialTheme.typography.labelMedium, color = HealthCrimson)
            Text("Prayer (1687): +${b.prayerBonus}", style = MaterialTheme.typography.labelMedium, color = PrayerCyan)
          }
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Melee Max: ${b.formatDamageString(b.meleeMaxHit)}", style = MaterialTheme.typography.labelMedium, color = GoldBright)
            Text("Ranged: ${b.formatDamageString(b.rangedMaxHit)}", style = MaterialTheme.typography.labelMedium, color = HerbEmerald)
            Text("Magic: ${b.formatDamageString(b.magicMaxHit)}", style = MaterialTheme.typography.labelMedium, color = MagicAzure)
          }
        }
      }
    }
  }
}

@Composable
private fun BonusLine(label: String, value: Int) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    val sign = if (value >= 0) "+" else ""
    Text("$sign$value", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
  }
}

@Composable
private fun SkillsTab(state: GameState, onMaxStats: () -> Unit) {
  Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      SectionHeader("Skills (Total ${state.totalLevel})", "Exact OSRS XP curve")
      Button(
        onClick = onMaxStats,
        modifier = Modifier.height(48.dp).testTag("master_stats_button"),
      ) {
        Text("::master")
      }
    }
    LazyVerticalGrid(
      columns = GridCells.Fixed(3),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
      modifier = Modifier.weight(1f),
    ) {
      items(SkillType.entries) { type ->
        val s = state.skills[type]
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surfaceContainer,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(type.displayName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            Text(
              text = "${s?.currentLevel ?: type.startLevel} / ${s?.maxLevel ?: type.startLevel}",
              style = MaterialTheme.typography.titleMedium,
              color = GoldBright,
            )
            LinearProgressIndicator(
              progress = { s?.progressFraction ?: 0f },
              color = GoldPrimary,
              trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
              modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
            )
            Text(
              text = "${s?.experience ?: 0} xp",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun MagicTab(onCastTeleport: (Position, String, TeleportType) -> Unit) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    verticalArrangement = Arrangement.spacedBy(8.dp),
    contentPadding = PaddingValues(bottom = 16.dp),
  ) {
    item {
      SectionHeader("Teleportation & Spellbooks", "Matches TeleportType & TabData coordinates")
    }
    items(TabData.entries) { tab ->
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          ItemGlyphBadge(tab.tablet.id, tab.label, modifier = Modifier.size(40.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text("${tab.label} Teleport", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text("Tab #${tab.tablet.id} • ${tab.location}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          Button(
            onClick = { onCastTeleport(tab.location, tab.label, TeleportType.NORMAL) },
            modifier = Modifier.height(48.dp).testTag("cast_tp_${tab.name.lowercase()}"),
          ) {
            Text("Cast")
          }
        }
      }
    }
    item {
      Spacer(Modifier.height(4.dp))
      SectionHeader("TeleportType Specs", "Animation & graphic IDs from Elvarg source")
    }
    items(TeleportType.entries) { type ->
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(type.name, style = MaterialTheme.typography.titleSmall, color = MagicAzure)
            Text(
              "delay=${type.startTick}t • anim=${type.startAnim.id} • gfx=${type.startGraphic.id}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          OutlinedButton(
            onClick = { onCastTeleport(Position(3222, 3222, 0), "${type.name} Test", type) },
            modifier = Modifier.height(48.dp),
          ) {
            Text("Test")
          }
        }
      }
    }
  }
}

@Composable
private fun BankTab(
  state: GameState,
  resolveItemName: (Int) -> String,
  onWithdrawOne: (Int) -> Unit,
  onWithdrawX: (Int, Int) -> Unit,
  onDepositOne: (Int) -> Unit,
  onDepositX: (Int, Item) -> Unit,
  onSearch: () -> Unit,
  onClearSearch: () -> Unit,
) {
  val filtered = remember(state.bank, state.bankSearchQuery) {
    val q = state.bankSearchQuery.trim().lowercase()
    if (q.isEmpty()) state.bank
    else state.bank.filter {
      resolveItemName(it.itemId).lowercase().contains(q) || it.itemId.toString().contains(q)
    }
  }

  Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      OutlinedButton(
        onClick = onSearch,
        modifier = Modifier.weight(1f).height(48.dp).testTag("bank_search_button"),
      ) {
        Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(
          text = if (state.bankSearchQuery.isBlank()) "SearchBank handler" else "Filter: ${state.bankSearchQuery}",
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      if (state.bankSearchQuery.isNotBlank()) {
        IconButton(onClick = onClearSearch, modifier = Modifier.testTag("bank_clear_search_button")) {
          Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.action_close))
        }
      }
    }

    LazyColumn(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      if (filtered.isEmpty()) {
        item { EmptyPlaceholderCard(stringResource(R.string.no_results)) }
      }
      items(filtered, key = { it.itemId }) { entry ->
        val name = resolveItemName(entry.itemId)
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surfaceContainer,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            ItemGlyphBadge(entry.itemId, name, modifier = Modifier.size(38.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
              Text("#${entry.itemId} • Qty: ${formatRsAmount(entry.amount)}", style = MaterialTheme.typography.labelSmall, color = EnergyAmber)
            }
            OutlinedButton(
              onClick = { onWithdrawOne(entry.itemId) },
              modifier = Modifier.height(48.dp),
            ) { Text("-1") }
            Button(
              onClick = { onWithdrawX(entry.itemId, entry.amount) },
              modifier = Modifier.height(48.dp).testTag("bank_withdrawx_${entry.itemId}"),
            ) { Text("X") }
          }
        }
      }
      item {
        Spacer(Modifier.height(6.dp))
        SectionHeader("Quick Deposit from Bag", "Uses BankX EnterSyntax handler")
      }
      items(state.inventory.withIndex().filter { it.value != null }.take(6), key = { "dep_${it.index}" }) { (slot, item) ->
        if (item != null) {
          val name = resolveItemName(item.id)
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text("$name x${item.amount}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
              OutlinedButton(onClick = { onDepositOne(item.id) }, modifier = Modifier.height(48.dp)) { Text("+1") }
              OutlinedButton(onClick = { onDepositX(slot, item) }, modifier = Modifier.height(48.dp)) { Text("X") }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ShopTab(
  state: GameState,
  resolveItemName: (Int) -> String,
  onSelectShop: (Int) -> Unit,
  onBuyOne: (Int) -> Unit,
  onBuyX: (Int, String, Int) -> Unit,
  onSellX: (Int, Item) -> Unit,
) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    verticalArrangement = Arrangement.spacedBy(8.dp),
    contentPadding = PaddingValues(bottom = 16.dp),
  ) {
    item {
      SectionHeader(state.selectedShopName, "Loaded from real world_shops.json (${state.availableShops.size} stores)")
    }
    if (state.availableShops.isNotEmpty()) {
      item {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          state.availableShops.forEach { (shopId, shopName) ->
            val selected = shopId == state.selectedShopId
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
              border = BorderStroke(1.dp, if (selected) GoldPrimary else MaterialTheme.colorScheme.outline),
              modifier = Modifier
                .height(48.dp)
                .clickable { onSelectShop(shopId) }
                .testTag("shop_select_$shopId"),
            ) {
              Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                Text(
                  text = shopName.replace(" Store", "").replace(" store", ""),
                  style = MaterialTheme.typography.labelMedium,
                  color = if (selected) GoldBright else MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                )
              }
            }
          }
        }
      }
    }
    items(state.shopItems, key = { "${state.selectedShopId}_${it.itemId}" }) { item ->
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          ItemGlyphBadge(item.itemId, item.name, modifier = Modifier.size(38.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(item.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("Stock ${item.stock} • ${item.price} gp", style = MaterialTheme.typography.labelSmall, color = EnergyAmber)
          }
          OutlinedButton(onClick = { onBuyOne(item.itemId) }, modifier = Modifier.height(48.dp)) { Text("Buy 1") }
          Button(
            onClick = { onBuyX(item.itemId, item.name, item.price) },
            modifier = Modifier.height(48.dp).testTag("shop_buyx_${item.itemId}"),
          ) { Text("X") }
        }
      }
    }
    item {
      Spacer(Modifier.height(4.dp))
      SectionHeader("Sell from Inventory", "60% of item value")
    }
    items(state.inventory.withIndex().filter { it.value != null && it.value!!.id != 995 }.take(6), key = { "sell_${it.index}" }) { (slot, item) ->
      if (item != null) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("${resolveItemName(item.id)} x${item.amount}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            OutlinedButton(
              onClick = { onSellX(slot, item) },
              modifier = Modifier.height(48.dp),
            ) { Text("Sell X") }
          }
        }
      }
    }
  }
}
