package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.engine.GameState
import com.example.game.model.LogChannel
import com.example.game.network.FileDescriptor
import com.example.game.network.OnDemandRequest
import com.example.game.network.ServiceConstants
import com.example.game.security.PlayerRights
import com.example.game.security.ServerSecurity
import com.example.game.syntax.EnterSyntaxPrompt
import com.example.ui.components.SectionHeader
import com.example.ui.theme.EnergyAmber
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.HealthCrimson
import com.example.ui.theme.HerbEmerald
import com.example.ui.theme.MagicAzure
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.PrayerCyan
import com.example.ui.theme.StoneVoid

@Composable
fun ServerScreen(
  state: GameState,
  selectedTab: Int,
  onSelectTab: (Int) -> Unit,
  onToggleEngine: () -> Unit,
  onStepTick: () -> Unit,
  onSetInterval: (Long) -> Unit,
  onSaveWorld: () -> Unit,
  onResetWorld: () -> Unit,
  onQueueOnDemand: (FileDescriptor, OnDemandRequest.Priority) -> Unit,
  onQueueJagGrab: (String) -> Unit,
  onOpenClanPrompt: (EnterSyntaxPrompt) -> Unit,
  onSetRights: (PlayerRights) -> Unit,
  onExecuteCommand: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .padding(horizontal = 12.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // Arcane Server Chamber Hero Header
    Surface(
      shape = RoundedCornerShape(16.dp),
      border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.55f)),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Box(modifier = Modifier.height(98.dp).fillMaxWidth()) {
        Image(
          painter = painterResource(R.drawable.img_server_forge_bg),
          contentDescription = stringResource(R.string.desc_server_chamber),
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                listOf(StoneVoid.copy(alpha = 0.55f), StoneVoid.copy(alpha = 0.92f)),
              ),
            ),
        )
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Image(
            painter = painterResource(R.drawable.ic_elvarg_shield_fg),
            contentDescription = stringResource(R.string.desc_app_emblem),
            modifier = Modifier
              .size(54.dp)
              .clip(RoundedCornerShape(10.dp)),
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.server_title), style = MaterialTheme.typography.headlineSmall, color = GoldBright)
            Text(
              "Revision #317 • Tick ${state.serverTick} (${state.tickIntervalMs}ms) • ${if (state.isEngineRunning) "LIVE" else "PAUSED"}",
              style = MaterialTheme.typography.labelSmall,
              color = if (state.isEngineRunning) HerbEmerald else EnergyAmber,
            )
            Text(
              "Ports ${ServiceConstants.DEFAULT_PORT_GAME} / ${ServiceConstants.DEFAULT_PORT_JAGGRAB} / ${ServiceConstants.DEFAULT_PORT_HTTP}",
              style = MaterialTheme.typography.labelSmall,
              color = ParchmentLight.copy(alpha = 0.8f),
            )
          }
        }
      }
    }

    // Tabs: Engine / JAGGRAB / Console
    val tabs = listOf(
      stringResource(R.string.server_tab_engine) to Icons.Filled.Memory,
      stringResource(R.string.server_tab_cache) to Icons.Filled.CloudDownload,
      stringResource(R.string.server_tab_console) to Icons.Filled.Terminal,
    )
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      tabs.forEachIndexed { idx, (label, icon) ->
        val selected = selectedTab == idx
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
          border = BorderStroke(1.dp, if (selected) GoldPrimary else MaterialTheme.colorScheme.outline),
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .clickable { onSelectTab(idx) }
            .testTag("server_tab_$idx"),
        ) {
          Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp),
          ) {
            Icon(icon, contentDescription = label, tint = if (selected) GoldBright else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = if (selected) GoldBright else MaterialTheme.colorScheme.onSurface, maxLines = 1)
          }
        }
      }
    }

    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
      when (selectedTab) {
        0 -> EngineControlTab(state, onToggleEngine, onStepTick, onSetInterval, onSaveWorld, onResetWorld, onOpenClanPrompt, onSetRights, onExecuteCommand)
        1 -> JagGrabTab(state, onQueueOnDemand, onQueueJagGrab)
        2 -> ConsoleLogTab(state)
      }
    }
  }
}

@Composable
private fun EngineControlTab(
  state: GameState,
  onToggleEngine: () -> Unit,
  onStepTick: () -> Unit,
  onSetInterval: (Long) -> Unit,
  onSaveWorld: () -> Unit,
  onResetWorld: () -> Unit,
  onOpenClanPrompt: (EnterSyntaxPrompt) -> Unit,
  onSetRights: (PlayerRights) -> Unit,
  onExecuteCommand: (String) -> Unit,
) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    verticalArrangement = Arrangement.spacedBy(10.dp),
    contentPadding = PaddingValues(bottom = 16.dp),
  ) {
    item {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
          onClick = onToggleEngine,
          modifier = Modifier.weight(1f).height(48.dp).testTag("engine_play_pause_button"),
        ) {
          Icon(if (state.isEngineRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = stringResource(R.string.desc_play_pause_engine), modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(if (state.isEngineRunning) "Pause" else "Resume")
        }
        OutlinedButton(
          onClick = onStepTick,
          modifier = Modifier.weight(1f).height(48.dp).testTag("engine_step_tick_button"),
        ) {
          Icon(Icons.Filled.SkipNext, contentDescription = stringResource(R.string.desc_step_tick), modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("+1 Tick")
        }
      }
    }

    item {
      SectionHeader("Tick Rate (Standard OSRS = 600ms)", "Tune simulation cycle speed")
      Spacer(Modifier.height(6.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(200L, 400L, 600L, 1200L).forEach { ms ->
          val active = state.tickIntervalMs == ms
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, if (active) GoldPrimary else MaterialTheme.colorScheme.outline),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .clickable { onSetInterval(ms) }
              .testTag("tick_rate_$ms"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Text("${ms}ms", style = MaterialTheme.typography.labelMedium, color = if (active) GoldBright else MaterialTheme.colorScheme.onSurface)
            }
          }
        }
      }
    }

    item {
      SectionHeader("World Telemetry")
      Spacer(Modifier.height(6.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TelemetryTile("Active NPCs", "${state.npcs.count { it.alive }}/${state.npcs.size}", HerbEmerald, Modifier.weight(1f))
        TelemetryTile("Objects", state.objects.size.toString(), GoldBright, Modifier.weight(1f))
        TelemetryTile("Ground Items", state.groundItems.size.toString(), EnergyAmber, Modifier.weight(1f))
      }
      Spacer(Modifier.height(8.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TelemetryTile("Region ID", state.playerPosition.regionId.toString(), PrayerCyan, Modifier.weight(1f))
        TelemetryTile("Queued Steps", state.queuedPath.size.toString(), MagicAzure, Modifier.weight(1f))
        TelemetryTile("Saved", "${state.saveCount}x", ParchmentLight, Modifier.weight(1f))
      }
    }

    item {
      SectionHeader("Persistence & Social", "Room SQLite save & JoinClanChat syntax")
      Spacer(Modifier.height(6.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
          onClick = onSaveWorld,
          modifier = Modifier.weight(1f).height(48.dp).testTag("save_world_button"),
        ) {
          Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(stringResource(R.string.action_save))
        }
        OutlinedButton(
          onClick = onResetWorld,
          modifier = Modifier.weight(1f).height(48.dp).testTag("reset_world_button"),
        ) {
          Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(stringResource(R.string.action_reset))
        }
      }
      Spacer(Modifier.height(8.dp))
      OutlinedButton(
        onClick = { onOpenClanPrompt(EnterSyntaxPrompt.JoinClanChat) },
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("join_clan_button"),
      ) {
        Icon(Icons.Filled.Forum, contentDescription = stringResource(R.string.desc_open_clan), modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("Clan Channel: ${state.clanChannel}")
      }
    }

    item {
      SectionHeader("Security Audit (olsnarf/Osrs-317)", "Live role-gated CommandPacketListener guard")
      Spacer(Modifier.height(6.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        PlayerRights.entries.forEach { role ->
          val active = state.playerRights == role
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, if (active) GoldPrimary else MaterialTheme.colorScheme.outline),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .clickable { onSetRights(role) }
              .testTag("rights_${role.name.lowercase()}"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Text(role.label.take(6), style = MaterialTheme.typography.labelMedium, color = if (active) GoldBright else MaterialTheme.colorScheme.onSurface, maxLines = 1)
            }
          }
        }
      }
      Spacer(Modifier.height(6.dp))
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        listOf("::pos", "::spec", "::master", "::item 11802 1").forEach { cmd ->
          OutlinedButton(
            onClick = { onExecuteCommand(cmd) },
            modifier = Modifier.height(48.dp),
          ) { Text(cmd) }
        }
      }
      if (state.lastCommandResult.isNotEmpty()) {
        Spacer(Modifier.height(6.dp))
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surfaceContainerHigh,
          border = BorderStroke(1.dp, if (state.lastCommandResult.startsWith("BLOCKED")) HealthCrimson else HerbEmerald),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = state.lastCommandResult,
            style = MaterialTheme.typography.bodySmall,
            color = if (state.lastCommandResult.startsWith("BLOCKED")) HealthCrimson else HerbEmerald,
            modifier = Modifier.padding(10.dp),
          )
        }
      }
    }

    items(ServerSecurity.auditChecklist, key = { it.id }) { fix ->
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
          Box(
            modifier = Modifier.size(8.dp).clip(CircleShape).background(HerbEmerald),
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(fix.title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
            Text(fix.sourceFile, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          Text(fix.status, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = HerbEmerald)
        }
      }
    }
  }
}

@Composable
private fun TelemetryTile(
  label: String,
  value: String,
  accent: androidx.compose.ui.graphics.Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
      Text(value, style = MaterialTheme.typography.titleLarge, color = accent)
      Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
  }
}

@Composable
private fun JagGrabTab(
  state: GameState,
  onQueueOnDemand: (FileDescriptor, OnDemandRequest.Priority) -> Unit,
  onQueueJagGrab: (String) -> Unit,
) {
  val net = state.netTelemetry
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    verticalArrangement = Arrangement.spacedBy(8.dp),
    contentPadding = PaddingValues(bottom = 16.dp),
  ) {
    item {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TelemetryTile("Served", "${net.totalBytesServed / 1024} KB", GoldBright, Modifier.weight(1f))
        TelemetryTile("Requests", net.totalRequestsCompleted.toString(), HerbEmerald, Modifier.weight(1f))
        TelemetryTile("500B Chunks", net.totalChunksSent.toString(), PrayerCyan, Modifier.weight(1f))
      }
    }
    item {
      SectionHeader("Dispatch Test Requests", "OnDemand priority queue (HIGH=1, MED=2, LOW=3)")
      Spacer(Modifier.height(6.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Button(
          onClick = { onQueueOnDemand(FileDescriptor(4, 1288), OnDemandRequest.Priority.HIGH) },
          modifier = Modifier.weight(1f).height(48.dp).testTag("dispatch_ondemand_high"),
        ) { Text("Map HIGH", maxLines = 1) }
        OutlinedButton(
          onClick = { onQueueOnDemand(FileDescriptor(1, 4151), OnDemandRequest.Priority.MEDIUM) },
          modifier = Modifier.weight(1f).height(48.dp).testTag("dispatch_ondemand_med"),
        ) { Text("Model MED", maxLines = 1) }
        OutlinedButton(
          onClick = { onQueueJagGrab("/versionlist") },
          modifier = Modifier.weight(1f).height(48.dp).testTag("dispatch_jaggrab_crc"),
        ) { Text("JAGGRAB", maxLines = 1) }
      }
    }

    item {
      SectionHeader("Netty Pipeline Stages", "Mirrors attached jaggrab/net/* factories")
    }
    items(net.stages) { stage ->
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
          Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(if (stage.active) HerbEmerald else HealthCrimson))
          Column(modifier = Modifier.weight(1f)) {
            Text(stage.name, style = MaterialTheme.typography.titleSmall)
            Text(stage.classRef, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          Text("${stage.packetsHandled}", style = MaterialTheme.typography.labelMedium, color = GoldBright)
        }
      }
    }

    if (net.recentChunks.isNotEmpty()) {
      item {
        SectionHeader("Recent 500-Byte OnDemand Chunks")
      }
      items(net.recentChunks.take(8)) { chunk ->
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text("#${chunk.requestId} ${chunk.descriptor} [${chunk.priority}]", style = MaterialTheme.typography.labelSmall, color = MagicAzure)
            Text("chunk ${chunk.chunkIndex + 1}/${chunk.chunkCount} (${chunk.payloadLength}B)", style = MaterialTheme.typography.labelSmall, color = ParchmentLight)
          }
        }
      }
    }
  }
}

@Composable
private fun ConsoleLogTab(state: GameState) {
  var selectedChannel by remember { mutableStateOf<LogChannel?>(null) }
  val logs = remember(state.serverLogs, selectedChannel) {
    if (selectedChannel == null) state.serverLogs
    else state.serverLogs.filter { it.channel == selectedChannel }
  }

  Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      FilterChipPill("ALL", selectedChannel == null) { selectedChannel = null }
      LogChannel.entries.forEach { ch ->
        FilterChipPill(ch.tag, selectedChannel == ch) { selectedChannel = ch }
      }
    }
    LazyColumn(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      items(logs, key = { it.id }) { log ->
        val color = when (log.channel) {
          LogChannel.ENGINE -> HerbEmerald
          LogChannel.NET -> PrayerCyan
          LogChannel.COMBAT -> HealthCrimson
          LogChannel.WORLD -> GoldBright
          LogChannel.PLAYER -> ParchmentLight
          LogChannel.REGION -> MagicAzure
        }
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = MaterialTheme.colorScheme.surfaceContainer,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Text(
              text = "[T${log.tick} ${log.channel.tag}]",
              style = MaterialTheme.typography.labelSmall,
              color = color,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = log.message,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurface,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun FilterChipPill(label: String, selected: Boolean, onClick: () -> Unit) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
    border = BorderStroke(1.dp, if (selected) GoldPrimary else MaterialTheme.colorScheme.outline),
    modifier = Modifier
      .height(48.dp)
      .clickable(onClick = onClick),
  ) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = if (selected) GoldBright else MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
