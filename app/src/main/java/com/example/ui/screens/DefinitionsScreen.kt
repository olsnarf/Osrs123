package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.model.CatalogEntry
import com.example.game.model.CatalogKind
import com.example.ui.CatalogUiState
import com.example.ui.components.EmptyPlaceholderCard
import com.example.ui.components.ItemGlyphBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.HealthCrimson
import com.example.ui.theme.HerbEmerald

@Composable
fun DefinitionsScreen(
  catalog: CatalogUiState,
  onSelectKind: (CatalogKind) -> Unit,
  onQueryChange: (String) -> Unit,
  onSpawnItem: (CatalogEntry) -> Unit,
  onDropItem: (CatalogEntry) -> Unit,
  onSpawnNpc: (CatalogEntry) -> Unit,
  onSpawnObject: (CatalogEntry) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .padding(horizontal = 12.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    SectionHeader(
      title = "Elvarg #317 Index",
      subtitle = "${catalog.itemCount} items • ${catalog.npcCount} NPCs • ${catalog.objectCount} objects loaded",
    )

    // Kind Selector Segmented Chips
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      CatalogKind.entries.forEach { kind ->
        val selected = kind == catalog.selectedKind
        val count = when (kind) {
          CatalogKind.ITEMS -> catalog.itemCount
          CatalogKind.NPCS -> catalog.npcCount
          CatalogKind.OBJECTS -> catalog.objectCount
        }
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
          border = BorderStroke(1.dp, if (selected) GoldPrimary else MaterialTheme.colorScheme.outline),
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .clickable { onSelectKind(kind) }
            .testTag("catalog_kind_${kind.name.lowercase()}"),
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 6.dp),
          ) {
            Text(
              text = kind.label,
              style = MaterialTheme.typography.labelLarge,
              color = if (selected) GoldBright else MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
            )
            Text(
              text = count.toString(),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    OutlinedTextField(
      value = catalog.query,
      onValueChange = onQueryChange,
      placeholder = { Text(stringResource(R.string.label_search_items)) },
      leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
      trailingIcon = {
        if (catalog.query.isNotEmpty()) {
          IconButton(
            onClick = { onQueryChange("") },
            modifier = Modifier.testTag("catalog_clear_search"),
          ) {
            Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.action_close))
          }
        }
      },
      singleLine = true,
      modifier = Modifier
        .fillMaxWidth()
        .testTag("catalog_search_input"),
    )

    if (catalog.isLoading) {
      Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        CircularProgressIndicator(color = GoldPrimary)
        Text("Loading #317 definitions from assets…", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 12.dp))
      }
    } else {
      LazyColumn(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(bottom = 16.dp),
      ) {
        if (catalog.results.isEmpty()) {
          item { EmptyPlaceholderCard(stringResource(R.string.no_results)) }
        }
        items(catalog.results, key = { "${it.kind.name}_${it.id}" }) { entry ->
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
              when (entry.kind) {
                CatalogKind.ITEMS -> ItemGlyphBadge(entry.id, entry.name, modifier = Modifier.size(38.dp))
                CatalogKind.NPCS -> Surface(
                  shape = RoundedCornerShape(8.dp),
                  color = HealthCrimson.copy(alpha = 0.16f),
                  modifier = Modifier.size(38.dp),
                ) {
                  Icon(Icons.Filled.Pets, contentDescription = null, tint = HealthCrimson, modifier = Modifier.padding(9.dp))
                }
                CatalogKind.OBJECTS -> Surface(
                  shape = RoundedCornerShape(8.dp),
                  color = HerbEmerald.copy(alpha = 0.16f),
                  modifier = Modifier.size(38.dp),
                ) {
                  Icon(Icons.Filled.Public, contentDescription = null, tint = HerbEmerald, modifier = Modifier.padding(9.dp))
                }
              }

              Column(modifier = Modifier.weight(1f)) {
                Text(entry.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("ID: #${entry.id}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }

              when (entry.kind) {
                CatalogKind.ITEMS -> {
                  OutlinedButton(
                    onClick = { onDropItem(entry) },
                    modifier = Modifier.height(48.dp),
                  ) { Text("Drop") }
                  Button(
                    onClick = { onSpawnItem(entry) },
                    modifier = Modifier.height(48.dp).testTag("spawn_item_${entry.id}"),
                  ) { Text("Give") }
                }
                CatalogKind.NPCS -> {
                  Button(
                    onClick = { onSpawnNpc(entry) },
                    modifier = Modifier.height(48.dp).testTag("spawn_npc_${entry.id}"),
                  ) { Text(stringResource(R.string.action_spawn)) }
                }
                CatalogKind.OBJECTS -> {
                  Button(
                    onClick = { onSpawnObject(entry) },
                    modifier = Modifier.height(48.dp).testTag("spawn_obj_${entry.id}"),
                  ) { Text("Place") }
                }
              }
            }
          }
        }
      }
    }
  }
}
