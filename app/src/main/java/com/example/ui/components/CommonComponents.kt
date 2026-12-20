package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Forest
import androidx.compose.material.icons.filled.Hardware
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.combat.BonusManager
import com.example.game.dialogue.DialogueStep
import com.example.game.dialogue.DialogueType
import com.example.game.model.ItemCategory
import com.example.game.syntax.EnterSyntaxPrompt
import com.example.ui.theme.EnergyAmber
import com.example.ui.theme.HealthCrimson
import com.example.ui.theme.HerbEmerald
import com.example.ui.theme.MagicAzure
import com.example.ui.theme.ParchmentBase
import com.example.ui.theme.ParchmentInk
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.ParchmentMid
import com.example.ui.theme.PrayerCyan

@Composable
fun StatusOrbPill(
  icon: ImageVector,
  value: String,
  accent: Color,
  contentDescription: String,
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
) {
  Surface(
    shape = RoundedCornerShape(24.dp),
    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
    border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
    modifier = modifier
      .height(48.dp)
      .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Box(
        modifier = Modifier
          .size(24.dp)
          .clip(CircleShape)
          .background(accent.copy(alpha = 0.22f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = contentDescription,
          tint = accent,
          modifier = Modifier.size(15.dp),
        )
      }
      Text(
        text = value,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurface,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
      )
    }
  }
}

@Composable
fun ItemGlyphBadge(
  itemId: Int,
  name: String,
  modifier: Modifier = Modifier,
) {
  val meta = BonusManager.getItemMeta(itemId)
  val primaryColor = MaterialTheme.colorScheme.primary
  val (icon, tint) = remember(itemId, name, meta.category, primaryColor) {
    when {
      itemId == 995 -> Icons.Filled.MonetizationOn to EnergyAmber
      itemId == 4151 -> Icons.Filled.Whatshot to HealthCrimson
      itemId == 11802 -> Icons.Filled.Hardware to ParchmentLight
      itemId == 1712 -> Icons.Filled.Diamond to PrayerCyan
      meta.category == ItemCategory.TELE_TAB -> Icons.Filled.AutoFixHigh to MagicAzure
      meta.category == ItemCategory.FOOD -> Icons.Filled.Restaurant to EnergyAmber
      meta.category == ItemCategory.BONES -> Icons.Filled.VolunteerActivism to ParchmentLight
      name.contains("Rune", ignoreCase = true) -> Icons.Filled.Shield to PrayerCyan
      name.contains("Log", ignoreCase = true) -> Icons.Filled.Forest to HerbEmerald
      meta.slot?.name in listOf("HEAD", "BODY", "LEGS", "SHIELD", "CAPE", "FEET") ->
        Icons.Filled.Shield to primaryColor
      meta.category == ItemCategory.WEAPON -> Icons.Filled.Hardware to ParchmentMid
      else -> Icons.Filled.Diamond to ParchmentMid
    }
  }
  Box(
    modifier = modifier
      .clip(RoundedCornerShape(8.dp))
      .background(tint.copy(alpha = 0.16f)),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = name,
      tint = tint,
      modifier = Modifier.size(20.dp),
    )
  }
}

@Composable
fun DialogueParchmentBox(
  step: DialogueStep,
  onContinue: () -> Unit,
  onSelectOption: (String) -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(enabled = true) { onDismiss() }

  AnimatedVisibility(
    visible = true,
    enter = slideInVertically { it / 2 } + fadeIn(),
    exit = slideOutVertically { it / 2 } + fadeOut(),
    modifier = modifier,
  ) {
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = ParchmentBase,
      shadowElevation = 8.dp,
      border = androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("dialogue_box"),
    ) {
      Column(
        modifier = Modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = step.speakerName,
              style = MaterialTheme.typography.titleLarge,
              color = ParchmentInk,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (step.npcId > 0) {
              Text(
                text = "NPC #${step.npcId} • expr=${step.expression.name} (${step.expression.animationId})",
                style = MaterialTheme.typography.labelSmall,
                color = ParchmentInk.copy(alpha = 0.65f),
              )
            }
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("dialogue_close_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = stringResource(R.string.action_close),
              tint = ParchmentInk,
            )
          }
        }

        step.lines.forEach { line ->
          Text(
            text = line,
            style = MaterialTheme.typography.bodyLarge,
            color = ParchmentInk,
          )
        }

        if (step.type == DialogueType.OPTION && step.options.isNotEmpty()) {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            step.options.forEachIndexed { idx, opt ->
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = ParchmentMid.copy(alpha = 0.45f),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(48.dp)
                  .border(1.dp, ParchmentInk.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                  .clickable { onSelectOption(opt.actionKey) }
                  .testTag("dialogue_option_$idx"),
              ) {
                Box(
                  contentAlignment = Alignment.CenterStart,
                  modifier = Modifier.padding(horizontal = 12.dp),
                ) {
                  Text(
                    text = "${idx + 1}. ${opt.label}",
                    style = MaterialTheme.typography.labelLarge,
                    color = ParchmentInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }
        } else {
          Button(
            onClick = if (step.nextStep != null) onContinue else onDismiss,
            colors = ButtonDefaults.buttonColors(
              containerColor = ParchmentInk,
              contentColor = ParchmentLight,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("dialogue_continue_button"),
          ) {
            Text(
              text = if (step.nextStep != null) stringResource(R.string.action_continue) else stringResource(R.string.action_close),
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }
      }
    }
  }
}

@Composable
fun EnterSyntaxDialog(
  prompt: EnterSyntaxPrompt,
  onSubmit: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  BackHandler(enabled = true) { onDismiss() }
  var text by remember(prompt) { mutableStateOf(if (prompt.isNumeric) "10" else "") }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surfaceContainer,
    title = {
      Column {
        Text(
          text = prompt.title,
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = "Handler: ${prompt.handlerName} (EnterSyntax)",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = prompt.hint,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = text,
          onValueChange = { raw ->
            text = if (prompt.isNumeric) raw.filter { it.isDigit() }.take(9) else raw.take(32)
          },
          singleLine = true,
          keyboardOptions = KeyboardOptions(
            keyboardType = if (prompt.isNumeric) KeyboardType.Number else KeyboardType.Text,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("syntax_input_field"),
        )
        if (prompt.isNumeric) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            listOf("1", "5", "10", "50").forEach { quick ->
              OutlinedButton(
                onClick = { text = quick },
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp)
                  .testTag("syntax_quick_$quick"),
              ) {
                Text(quick, style = MaterialTheme.typography.labelMedium)
              }
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onSubmit(text) },
        modifier = Modifier
          .height(48.dp)
          .testTag("syntax_confirm_button"),
      ) {
        Text(stringResource(R.string.action_confirm))
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier
          .height(48.dp)
          .testTag("syntax_cancel_button"),
      ) {
        Text(stringResource(R.string.action_cancel))
      }
    },
  )
}

@Composable
fun QuickFormatAmount(amount: Int): String = remember(amount) {
  formatRsAmount(amount)
}

fun formatRsAmount(amount: Int): String = when {
  amount >= 10_000_000 -> "${amount / 1_000_000}M"
  amount >= 100_000 -> "${amount / 1_000}K"
  else -> amount.toString()
}

@Composable
fun StatOrbRow(
  hp: Int,
  maxHp: Int,
  prayer: Int,
  maxPrayer: Int,
  runEnergy: Int,
  isRunning: Boolean,
  onToggleRun: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    StatusOrbPill(
      icon = Icons.Filled.Favorite,
      value = "$hp/$maxHp",
      accent = HealthCrimson,
      contentDescription = stringResource(R.string.label_hitpoints),
    )
    StatusOrbPill(
      icon = Icons.Filled.VolunteerActivism,
      value = "$prayer/$maxPrayer",
      accent = PrayerCyan,
      contentDescription = stringResource(R.string.label_prayer),
    )
    StatusOrbPill(
      icon = Icons.Filled.DirectionsRun,
      value = "$runEnergy%",
      accent = if (isRunning) EnergyAmber else MaterialTheme.colorScheme.onSurfaceVariant,
      contentDescription = stringResource(R.string.desc_toggle_run),
      onClick = onToggleRun,
      modifier = Modifier.testTag("toggle_run_orb"),
    )
  }
}

@Composable
fun CompactBannerChip(
  title: String,
  subtitle: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.95f),
    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = Icons.Filled.AutoFixHigh,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(16.dp),
      )
      Column {
        Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
      }
    }
  }
}

@Composable
fun SectionHeader(title: String, subtitle: String? = null) {
  Column(modifier = Modifier.fillMaxWidth()) {
    Text(
      text = title,
      style = MaterialTheme.typography.headlineSmall,
      color = MaterialTheme.colorScheme.primary,
    )
    if (!subtitle.isNullOrBlank()) {
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
fun EmptyPlaceholderCard(text: String) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
      Spacer(Modifier.height(4.dp))
    }
  }
}
