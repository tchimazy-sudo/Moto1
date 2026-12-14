package com.moto1.rig.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RemoveRedEye
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.moto1.rig.engine.ToonziStore
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.StudioMuted
import com.example.ui.theme.StudioPanel
import com.example.ui.theme.StudioRed
import com.example.ui.theme.StudioTeal
import com.example.ui.theme.StudioTealMuted
import com.example.ui.theme.StudioText
import com.example.ui.theme.StudioYellow
import com.moto1.rig.model.RigProject
import com.moto1.rig.model.SwitchKind
import com.moto1.rig.model.SwitchLayerGroup
import com.moto1.rig.viewmodel.RigUiState
import kotlin.math.roundToInt

private sealed class SwitchPromptMode {
  data object NewGroup : SwitchPromptMode()
  data class NewVariant(val groupId: String, val groupName: String) : SwitchPromptMode()
  data class RenameVariant(val groupId: String, val variantId: String, val currentName: String) : SwitchPromptMode()
}

@Composable
fun SwitchLayerDialog(
  state: RigUiState,
  onDismiss: () -> Unit,
  onSelectLayer: (String) -> Unit,
  onToggleVisible: (String) -> Unit,
  onToggleLock: (String) -> Unit,
  onSetLayerOpacity: (String, Float) -> Unit,
  onDeleteLayer: (String) -> Unit,
  onAddLayer: () -> Unit,
  onSelectSwitchVariant: (String, String) -> Unit,
  onSetSwitchOpacity: (String, Float) -> Unit,
  onToggleSwitchVisible: (String) -> Unit,
  onToggleSwitchLock: (String) -> Unit,
  onDeleteSwitchGroup: (String) -> Unit,
  onAddSwitchGroup: (String) -> Unit,
  onAddEyesPreset: () -> Unit,
  onAddMouthPreset: () -> Unit,
  onAddSwitchVariant: (String, String) -> Unit,
  onRenameSwitchVariant: (String, String, String) -> Unit,
  onDeleteSwitchVariant: (String, String) -> Unit,
  onAddShapeToSwitchVariant: (String) -> Unit,
  onEditSwitchVectors: (String) -> Unit,
  onToggleRefVisible: () -> Unit,
  onToggleRefLocked: () -> Unit,
  onClearRefPhoto: () -> Unit,
  onOpenRefPhoto: () -> Unit,
  onExportZip: () -> Unit,
) {
  var promptMode by remember { mutableStateOf<SwitchPromptMode?>(null) }

  Dialog(onDismissRequest = onDismiss) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(14.dp))
          .background(StudioPanel)
          .border(1.dp, StudioBorder, RoundedCornerShape(14.dp))
          .padding(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Switch Layer", color = StudioText, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        Box(
          modifier =
            Modifier
              .clip(RoundedCornerShape(7.dp))
              .background(StudioElevated)
              .border(1.dp, StudioBorder, RoundedCornerShape(7.dp))
              .clickable { promptMode = SwitchPromptMode.NewGroup }
              .padding(horizontal = 8.dp, vertical = 4.dp)
              .testTag("switch_add_group_button"),
        ) {
          Text("+ Switch", color = StudioYellow, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.width(4.dp))
        IconButton(onClick = onAddLayer, modifier = Modifier.size(32.dp).testTag("layer_add_button")) {
          Icon(Icons.Filled.Add, contentDescription = "Add Layer", tint = StudioTeal)
        }
        IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp).testTag("layer_close_button")) {
          Icon(Icons.Filled.Close, contentDescription = "Close", tint = StudioMuted)
        }
      }

      HorizontalDivider(color = StudioBorder, modifier = Modifier.padding(vertical = 6.dp))

      LazyColumn(
        modifier = Modifier.fillMaxWidth().heightIn(max = 390.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        item {
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            SmallSwitchActionChip(
              label = "+ Eyes Switch",
              tint = StudioTeal,
              tag = "switch_add_eyes_preset",
              onClick = onAddEyesPreset,
            )
            SmallSwitchActionChip(
              label = "+ Mouth Switch",
              tint = StudioYellow,
              tag = "switch_add_mouth_preset",
              onClick = onAddMouthPreset,
            )
          }
        }

        if (state.project.switchGroups.isNotEmpty()) {
          item {
            Text(
              "Expression Switch Layers (keyframed @ ${state.currentTimeMs}ms)",
              color = StudioTeal,
              fontSize = 11.sp,
              fontWeight = FontWeight.SemiBold,
            )
          }

          items(state.project.switchGroups, key = { it.id }) { group ->
            SwitchGroupCard(
              group = group,
              activeVariantId = state.liveSwitchStates[group.id] ?: group.activeVariantId,
              isSelected = state.selectedSwitchGroupId == group.id,
              onSelectVariant = { vId -> onSelectSwitchVariant(group.id, vId) },
              onOpacityChange = { op -> onSetSwitchOpacity(group.id, op) },
              onToggleVisible = { onToggleSwitchVisible(group.id) },
              onToggleLock = { onToggleSwitchLock(group.id) },
              onDeleteGroup = { onDeleteSwitchGroup(group.id) },
              onEditVectors = { onEditSwitchVectors(group.id) },
              onNewVariant = { promptMode = SwitchPromptMode.NewVariant(group.id, group.name) },
              onAddShape = { onAddShapeToSwitchVariant(group.id) },
              onRenameActiveVariant = { vId, vName ->
                promptMode = SwitchPromptMode.RenameVariant(group.id, vId, vName)
              },
              onDeleteActiveVariant = { vId -> onDeleteSwitchVariant(group.id, vId) },
            )
          }
        }

        item {
          HorizontalDivider(color = StudioBorder, modifier = Modifier.padding(vertical = 2.dp))
          Text(
            "Vector Layers (${state.project.layers.size})",
            color = StudioMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
          )
        }

        if (state.project.layers.isEmpty()) {
          item {
            Text(
              "No vector layers yet. Draw with Pen or tap +.",
              color = StudioMuted,
              fontSize = 12.sp,
              modifier = Modifier.padding(vertical = 10.dp),
            )
          }
        } else {
          items(state.project.layers.reversed(), key = { it.id }) { layer ->
            val selected = layer.id == state.selectedLayerId
            val boundCount = layer.points.count { it.boundBoneId != null }
            Column(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(9.dp))
                  .background(if (selected) StudioTealMuted else StudioElevated)
                  .border(1.dp, if (selected) StudioTeal else StudioBorder, RoundedCornerShape(9.dp))
                  .clickable { onSelectLayer(layer.id) }
                  .padding(horizontal = 10.dp, vertical = 7.dp)
                  .testTag("layer_item_${layer.id}"),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                  modifier =
                    Modifier
                      .size(18.dp)
                      .clip(CircleShape)
                      .background(layer.fillColorArgb?.let { Color(it).copy(alpha = layer.opacity) } ?: Color.Transparent)
                      .border(2.dp, Color(layer.strokeColorArgb), CircleShape),
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = layer.name,
                    color = if (layer.isVisible) StudioText else StudioMuted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                  )
                  Text(
                    text = "${layer.points.size} pts • $boundCount bound • ${(layer.opacity * 100).roundToInt()}%",
                    color = StudioMuted,
                    fontSize = 10.sp,
                  )
                }

                IconButton(
                  onClick = { onToggleVisible(layer.id) },
                  modifier = Modifier.size(30.dp).testTag("layer_vis_${layer.id}"),
                ) {
                  Icon(
                    if (layer.isVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                    contentDescription = "Hide/Show Layer",
                    tint = if (layer.isVisible) StudioText else StudioMuted,
                    modifier = Modifier.size(16.dp),
                  )
                }

                IconButton(
                  onClick = { onToggleLock(layer.id) },
                  modifier = Modifier.size(30.dp).testTag("layer_lock_${layer.id}"),
                ) {
                  Icon(
                    if (layer.isLocked) Icons.Filled.Lock else Icons.Filled.LockOpen,
                    contentDescription = "Lock/Unlock Layer",
                    tint = if (layer.isLocked) StudioYellow else StudioMuted,
                    modifier = Modifier.size(16.dp),
                  )
                }

                IconButton(
                  onClick = { onDeleteLayer(layer.id) },
                  modifier = Modifier.size(30.dp).testTag("layer_delete_${layer.id}"),
                ) {
                  Icon(
                    Icons.Filled.DeleteOutline,
                    contentDescription = "Delete Layer",
                    tint = StudioRed,
                    modifier = Modifier.size(16.dp),
                  )
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("Opacity", color = StudioMuted, fontSize = 10.sp, modifier = Modifier.width(42.dp))
                Slider(
                  value = layer.opacity,
                  onValueChange = { onSetLayerOpacity(layer.id, it) },
                  valueRange = 0f..1f,
                  colors =
                    SliderDefaults.colors(
                      thumbColor = StudioTeal,
                      activeTrackColor = StudioTeal,
                      inactiveTrackColor = StudioPanel,
                    ),
                  modifier = Modifier.weight(1f).height(22.dp).testTag("layer_opacity_${layer.id}"),
                )
                Text(
                  "${(layer.opacity * 100).roundToInt()}%",
                  color = StudioText,
                  fontSize = 10.sp,
                  fontWeight = FontWeight.SemiBold,
                  modifier = Modifier.width(34.dp).padding(start = 4.dp),
                )
              }
            }
          }
        }

        if (state.referencePhotoBitmap != null) {
          item {
            HorizontalDivider(color = StudioBorder, modifier = Modifier.padding(vertical = 2.dp))
            Row(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(9.dp))
                  .background(StudioElevated)
                  .border(1.dp, StudioBorder, RoundedCornerShape(9.dp))
                  .clickable(onClick = onOpenRefPhoto)
                  .padding(horizontal = 10.dp, vertical = 7.dp)
                  .testTag("layer_ref_photo_row"),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = StudioTeal, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text("Reference Photo", color = StudioText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text(
                  "Opacity ${(state.project.referencePhotoOpacity * 100).roundToInt()}% • Scale ${String.format("%.2fx", state.project.referencePhotoScale)}",
                  color = StudioMuted,
                  fontSize = 10.sp,
                )
              }
              IconButton(onClick = onToggleRefVisible, modifier = Modifier.size(30.dp).testTag("layer_ref_vis_button")) {
                Icon(
                  if (state.project.referencePhotoVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                  contentDescription = "Toggle Reference Photo",
                  tint = if (state.project.referencePhotoVisible) StudioText else StudioMuted,
                  modifier = Modifier.size(16.dp),
                )
              }
              IconButton(onClick = onToggleRefLocked, modifier = Modifier.size(30.dp).testTag("layer_ref_lock_button")) {
                Icon(
                  if (state.project.referencePhotoLocked) Icons.Filled.Lock else Icons.Filled.LockOpen,
                  contentDescription = "Lock/Unlock Reference Photo",
                  tint = if (state.project.referencePhotoLocked) StudioYellow else StudioMuted,
                  modifier = Modifier.size(16.dp),
                )
              }
              IconButton(onClick = onClearRefPhoto, modifier = Modifier.size(30.dp).testTag("layer_ref_delete_button")) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove Reference Photo", tint = StudioRed, modifier = Modifier.size(16.dp))
              }
            }
          }
        }
      }

      HorizontalDivider(color = StudioBorder, modifier = Modifier.padding(top = 8.dp, bottom = 6.dp))
      OutlinedButton(
        onClick = onExportZip,
        modifier = Modifier.fillMaxWidth().testTag("switch_export_zip_button"),
      ) {
        Icon(Icons.Filled.Share, contentDescription = null, tint = StudioYellow, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(6.dp))
        Text("Export Updated Rig ZIP (Layers, Opacity, Eyes & Mouth)", color = StudioYellow, fontSize = 11.sp)
      }
    }
  }

  val activePrompt = promptMode
  if (activePrompt != null) {
    val initialText =
      when (activePrompt) {
        is SwitchPromptMode.NewGroup -> "Brows"
        is SwitchPromptMode.NewVariant -> "Custom"
        is SwitchPromptMode.RenameVariant -> activePrompt.currentName
      }
    val title =
      when (activePrompt) {
        is SwitchPromptMode.NewGroup -> "New Switch Group"
        is SwitchPromptMode.NewVariant -> "New ${activePrompt.groupName} State"
        is SwitchPromptMode.RenameVariant -> "Rename Switch State"
      }
    SwitchTextPromptDialog(
      title = title,
      initialText = initialText,
      onDismiss = { promptMode = null },
      onConfirm = { value ->
        when (activePrompt) {
          is SwitchPromptMode.NewGroup -> onAddSwitchGroup(value)
          is SwitchPromptMode.NewVariant -> onAddSwitchVariant(activePrompt.groupId, value)
          is SwitchPromptMode.RenameVariant -> onRenameSwitchVariant(activePrompt.groupId, activePrompt.variantId, value)
        }
        promptMode = null
      },
    )
  }
}

@Composable
private fun SwitchGroupCard(
  group: SwitchLayerGroup,
  activeVariantId: String,
  isSelected: Boolean,
  onSelectVariant: (String) -> Unit,
  onOpacityChange: (Float) -> Unit,
  onToggleVisible: () -> Unit,
  onToggleLock: () -> Unit,
  onDeleteGroup: () -> Unit,
  onEditVectors: () -> Unit,
  onNewVariant: () -> Unit,
  onAddShape: () -> Unit,
  onRenameActiveVariant: (String, String) -> Unit,
  onDeleteActiveVariant: (String) -> Unit,
) {
  val activeVariant = group.variants.find { it.id == activeVariantId } ?: group.variants.firstOrNull()
  val icon =
    when (group.kind) {
      SwitchKind.EYES -> Icons.Filled.RemoveRedEye
      SwitchKind.MOUTH -> Icons.Filled.RecordVoiceOver
      SwitchKind.CUSTOM -> Icons.Filled.Face
    }

  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(10.dp))
        .background(if (isSelected) StudioTealMuted.copy(alpha = 0.7f) else StudioElevated)
        .border(1.dp, if (isSelected) StudioTeal else StudioBorder, RoundedCornerShape(10.dp))
        .padding(10.dp)
        .testTag("switch_group_${group.id}"),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Icon(icon, contentDescription = null, tint = StudioTeal, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(7.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "${group.name} (${activeVariant?.name ?: "-"})",
          color = if (group.isVisible) StudioText else StudioMuted,
          fontSize = 13.sp,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "${group.variants.size} states • ${activeVariant?.shapes?.size ?: 0} shapes • ${(group.opacity * 100).roundToInt()}%",
          color = StudioMuted,
          fontSize = 10.sp,
        )
      }

      IconButton(onClick = onToggleVisible, modifier = Modifier.size(28.dp).testTag("switch_vis_${group.id}")) {
        Icon(
          if (group.isVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
          contentDescription = "Hide/Show Switch Layer",
          tint = if (group.isVisible) StudioText else StudioMuted,
          modifier = Modifier.size(16.dp),
        )
      }
      IconButton(onClick = onToggleLock, modifier = Modifier.size(28.dp).testTag("switch_lock_${group.id}")) {
        Icon(
          if (group.isLocked) Icons.Filled.Lock else Icons.Filled.LockOpen,
          contentDescription = "Lock/Unlock Switch Layer",
          tint = if (group.isLocked) StudioYellow else StudioMuted,
          modifier = Modifier.size(16.dp),
        )
      }
      IconButton(onClick = onDeleteGroup, modifier = Modifier.size(28.dp).testTag("switch_delete_${group.id}")) {
        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete Switch Layer", tint = StudioRed, modifier = Modifier.size(16.dp))
      }
    }

    // Group Opacity slider
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
      Text("Opacity", color = StudioMuted, fontSize = 10.sp, modifier = Modifier.width(42.dp))
      Slider(
        value = group.opacity,
        onValueChange = onOpacityChange,
        valueRange = 0f..1f,
        colors =
          SliderDefaults.colors(
            thumbColor = StudioYellow,
            activeTrackColor = StudioYellow,
            inactiveTrackColor = StudioPanel,
          ),
        modifier = Modifier.weight(1f).height(22.dp).testTag("switch_opacity_${group.id}"),
      )
      Text(
        "${(group.opacity * 100).roundToInt()}%",
        color = StudioText,
        fontSize = 10.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.width(34.dp).padding(start = 4.dp),
      )
    }

    // Variant Switch Chips
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      group.variants.forEach { variant ->
        val active = variant.id == activeVariant?.id
        Box(
          modifier =
            Modifier
              .clip(RoundedCornerShape(7.dp))
              .background(if (active) StudioTealMuted else StudioPanel)
              .border(1.dp, if (active) StudioTeal else StudioBorder, RoundedCornerShape(7.dp))
              .clickable { onSelectVariant(variant.id) }
              .padding(horizontal = 9.dp, vertical = 5.dp)
              .testTag("switch_variant_${variant.id}"),
        ) {
          Text(
            text = variant.name,
            color = if (active) StudioTeal else StudioText,
            fontSize = 11.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
          )
        }
      }
    }

    // Customization Actions
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      SmallSwitchActionChip(
        label = "Edit Vectors",
        tint = StudioYellow,
        tag = "switch_edit_vectors_${group.id}",
        onClick = onEditVectors,
      )
      SmallSwitchActionChip(
        label = "+ Variant",
        tint = StudioTeal,
        tag = "switch_add_variant_${group.id}",
        onClick = onNewVariant,
      )
      SmallSwitchActionChip(
        label = "+ Shape",
        tint = StudioText,
        tag = "switch_add_shape_${group.id}",
        onClick = onAddShape,
      )
      if (activeVariant != null) {
        SmallSwitchActionChip(
          label = "Rename",
          tint = StudioMuted,
          tag = "switch_rename_variant_${group.id}",
          onClick = { onRenameActiveVariant(activeVariant.id, activeVariant.name) },
        )
        if (group.variants.size > 1) {
          SmallSwitchActionChip(
            label = "Delete State",
            tint = StudioRed,
            tag = "switch_delete_variant_${group.id}",
            onClick = { onDeleteActiveVariant(activeVariant.id) },
          )
        }
      }
    }
  }
}

@Composable
private fun SmallSwitchActionChip(
  label: String,
  tint: Color,
  tag: String,
  onClick: () -> Unit,
) {
  Box(
    modifier =
      Modifier
        .clip(RoundedCornerShape(6.dp))
        .background(StudioPanel)
        .border(1.dp, StudioBorder, RoundedCornerShape(6.dp))
        .clickable(onClick = onClick)
        .padding(horizontal = 8.dp, vertical = 4.dp)
        .testTag(tag),
  ) {
    Text(label, color = tint, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
  }
}

@Composable
private fun SwitchTextPromptDialog(
  title: String,
  initialText: String,
  onDismiss: () -> Unit,
  onConfirm: (String) -> Unit,
) {
  var text by remember(initialText) { mutableStateOf(initialText) }
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = StudioPanel,
    title = { Text(title, color = StudioText, fontSize = 15.sp, fontWeight = FontWeight.Bold) },
    text = {
      OutlinedTextField(
        value = text,
        onValueChange = { text = it },
        singleLine = true,
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedTextColor = StudioText,
            unfocusedTextColor = StudioText,
            focusedBorderColor = StudioTeal,
            unfocusedBorderColor = StudioBorder,
          ),
        modifier = Modifier.fillMaxWidth().testTag("switch_prompt_input"),
      )
    },
    confirmButton = {
      TextButton(onClick = { onConfirm(text) }, modifier = Modifier.testTag("switch_prompt_confirm")) {
        Text("Apply", color = StudioTeal, fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel", color = StudioMuted)
      }
    },
  )
}

@Composable
fun ReferencePhotoDialog(
  state: RigUiState,
  onDismiss: () -> Unit,
  onPickPhoto: () -> Unit,
  onToggleVisible: () -> Unit,
  onToggleLocked: () -> Unit,
  onOpacityChange: (Float) -> Unit,
  onScaleChange: (Float) -> Unit,
  onRotationChange: (Float) -> Unit,
  onResetRefTransform: () -> Unit,
  onClearPhoto: () -> Unit,
  onResetCamera: () -> Unit,
) {
  Dialog(onDismissRequest = onDismiss) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(14.dp))
          .background(StudioPanel)
          .border(1.dp, StudioBorder, RoundedCornerShape(14.dp))
          .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("Reference Photo & Camera", color = StudioText, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp).testTag("ref_photo_close_button")) {
          Icon(Icons.Filled.Close, contentDescription = "Close", tint = StudioMuted)
        }
      }

      val bitmap = state.referencePhotoBitmap
      if (bitmap != null) {
        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .height(104.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(StudioElevated)
              .border(1.dp, StudioBorder, RoundedCornerShape(10.dp)),
          contentAlignment = Alignment.Center,
        ) {
          Image(
            bitmap = bitmap,
            contentDescription = "Selected Reference Photo",
            contentScale = ContentScale.Fit,
            alpha = if (state.project.referencePhotoVisible) state.project.referencePhotoOpacity else 0.25f,
            modifier = Modifier.fillMaxWidth().height(98.dp),
          )
        }
      } else {
        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .height(80.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(StudioElevated)
              .border(1.dp, StudioBorder, RoundedCornerShape(10.dp)),
          contentAlignment = Alignment.Center,
        ) {
          Text("Pick a photo from your device to trace & rig over", color = StudioMuted, fontSize = 12.sp)
        }
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
          onClick = onPickPhoto,
          colors = ButtonDefaults.buttonColors(containerColor = StudioTeal),
          modifier = Modifier.weight(1f).testTag("ref_pick_photo_button"),
        ) {
          Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text(if (bitmap == null) "Choose Photo" else "Change Photo", fontSize = 12.sp)
        }

        OutlinedButton(
          onClick = {
            onResetCamera()
            onDismiss()
          },
          modifier = Modifier.testTag("ref_reset_view_button"),
        ) {
          Text("Reset View", color = StudioText, fontSize = 12.sp)
        }
      }

      if (bitmap != null) {
        Text(
          text = if (state.project.referencePhotoLocked) "Locked (unlock to move, scale, or rotate with Select)" else "Use Select (arrow) tool on canvas: drag move, pinch/corners scale, top dot rotate",
          color = if (state.project.referencePhotoLocked) StudioYellow else StudioMuted,
          fontSize = 10.sp,
        )

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Opacity", color = StudioMuted, fontSize = 11.sp, modifier = Modifier.weight(1f))
            Text("${(state.project.referencePhotoOpacity * 100).roundToInt()}%", color = StudioText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
          }
          Slider(
            value = state.project.referencePhotoOpacity,
            onValueChange = onOpacityChange,
            valueRange = 0.05f..1f,
            colors = SliderDefaults.colors(thumbColor = StudioTeal, activeTrackColor = StudioTeal, inactiveTrackColor = StudioElevated),
            modifier = Modifier.fillMaxWidth().height(24.dp).testTag("ref_opacity_slider"),
          )

          Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Scale", color = StudioMuted, fontSize = 11.sp, modifier = Modifier.weight(1f))
            Text(String.format("%.2fx", state.project.referencePhotoScale), color = StudioText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
          }
          Slider(
            value = state.project.referencePhotoScale,
            onValueChange = onScaleChange,
            enabled = !state.project.referencePhotoLocked,
            valueRange = 0.15f..4.0f,
            colors = SliderDefaults.colors(thumbColor = StudioYellow, activeTrackColor = StudioYellow, inactiveTrackColor = StudioElevated),
            modifier = Modifier.fillMaxWidth().height(24.dp).testTag("ref_scale_slider"),
          )

          Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Rotate", color = StudioMuted, fontSize = 11.sp, modifier = Modifier.weight(1f))
            Text("${state.project.referencePhotoRotationDeg.roundToInt()}°", color = StudioText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
          }
          Slider(
            value = ((state.project.referencePhotoRotationDeg + 180f).mod(360f)) - 180f,
            onValueChange = onRotationChange,
            enabled = !state.project.referencePhotoLocked,
            valueRange = -180f..180f,
            colors = SliderDefaults.colors(thumbColor = StudioTeal, activeTrackColor = StudioTeal, inactiveTrackColor = StudioElevated),
            modifier = Modifier.fillMaxWidth().height(24.dp).testTag("ref_rotation_slider"),
          )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          OutlinedButton(
            onClick = onToggleLocked,
            modifier = Modifier.weight(1f).testTag("ref_lock_button"),
          ) {
            Icon(
              if (state.project.referencePhotoLocked) Icons.Filled.Lock else Icons.Filled.LockOpen,
              contentDescription = null,
              tint = if (state.project.referencePhotoLocked) StudioYellow else StudioText,
              modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(if (state.project.referencePhotoLocked) "Unlock" else "Lock", color = if (state.project.referencePhotoLocked) StudioYellow else StudioText, fontSize = 11.sp)
          }

          OutlinedButton(
            onClick = onToggleVisible,
            modifier = Modifier.weight(1f).testTag("ref_toggle_visibility_button"),
          ) {
            Icon(
              if (state.project.referencePhotoVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
              contentDescription = null,
              tint = StudioText,
              modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(if (state.project.referencePhotoVisible) "Hide" else "Show", color = StudioText, fontSize = 11.sp)
          }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          OutlinedButton(
            onClick = onResetRefTransform,
            enabled = !state.project.referencePhotoLocked,
            modifier = Modifier.weight(1f).testTag("ref_reset_transform_button"),
          ) {
            Icon(Icons.Filled.Refresh, contentDescription = null, tint = StudioText, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text("Reset Fit", color = StudioText, fontSize = 11.sp)
          }

          OutlinedButton(
            onClick = onClearPhoto,
            modifier = Modifier.weight(1f).testTag("ref_clear_photo_button"),
          ) {
            Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = StudioRed, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text("Remove", color = StudioRed, fontSize = 11.sp)
          }
        }
      }
    }
  }
}

@Composable
fun ProjectManagerDialog(
  state: RigUiState,
  onDismiss: () -> Unit,
  onOpenBodyLibrary: () -> Unit,
  onSaveCurrent: () -> Unit,
  onExportMp4: () -> Unit,
  onExportZip: () -> Unit,
  onCreateNew: () -> Unit,
  onLoadProject: (RigProject) -> Unit,
  onDeleteProject: (String) -> Unit,
) {
  val dc = rememberDialogColors(state.appSettings.isDarkMode)
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth(0.94f)
          .clip(RoundedCornerShape(16.dp))
          .background(dc.panelBg)
          .border(1.dp, dc.border, RoundedCornerShape(16.dp))
          .padding(14.dp)
          .testTag("project_manager_dialog"),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("Character & My Projects", color = dc.text, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
          Icon(Icons.Filled.Close, contentDescription = "Close", tint = dc.muted)
        }
      }

      // Character / Projects | Body Library tab switcher
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
          modifier =
            Modifier
              .weight(1f)
              .clip(RoundedCornerShape(8.dp))
              .background(StudioTealMuted)
              .border(1.dp, StudioTeal, RoundedCornerShape(8.dp))
              .padding(vertical = 7.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text("Character / Projects", color = StudioTeal, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Box(
          modifier =
            Modifier
              .weight(1f)
              .clip(RoundedCornerShape(8.dp))
              .background(dc.cardBg)
              .border(1.dp, dc.border, RoundedCornerShape(8.dp))
              .clickable(onClick = onOpenBodyLibrary)
              .padding(vertical = 7.dp)
              .testTag("tab_switch_to_body"),
          contentAlignment = Alignment.Center,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(Icons.Filled.AccessibilityNew, contentDescription = null, tint = StudioYellow, modifier = Modifier.size(14.dp))
            Text("Body Library", color = dc.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
          }
        }
      }

      Button(
        onClick = onExportMp4,
        colors = ButtonDefaults.buttonColors(containerColor = StudioTeal),
        modifier = Modifier.fillMaxWidth().testTag("proj_export_mp4_button"),
      ) {
        Icon(Icons.Filled.Movie, contentDescription = null, tint = Color(0xFF06201C), modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("Export MP4 (720p • 24fps)", color = Color(0xFF06201C), fontSize = 13.sp, fontWeight = FontWeight.Bold)
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedButton(
          onClick = onSaveCurrent,
          modifier = Modifier.weight(1f).testTag("proj_save_button"),
        ) {
          Icon(Icons.Filled.Save, contentDescription = null, tint = StudioTeal, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Save", color = StudioTeal, fontSize = 12.sp)
        }

        OutlinedButton(
          onClick = onExportZip,
          modifier = Modifier.weight(1f).testTag("proj_export_zip_button"),
        ) {
          Icon(Icons.Filled.Share, contentDescription = null, tint = StudioYellow, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Export ZIP", color = StudioYellow, fontSize = 12.sp)
        }
      }

      OutlinedButton(
        onClick = onCreateNew,
        modifier = Modifier.fillMaxWidth().testTag("proj_new_button"),
      ) {
        Icon(Icons.Filled.Add, contentDescription = null, tint = dc.text, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text("+ New Blank Character", color = dc.text, fontSize = 12.sp)
      }

      HorizontalDivider(color = dc.border)
      Text("My Projects (${state.savedProjectsMeta.size})", color = dc.muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)

      if (state.savedProjectsMeta.isEmpty()) {
        Text("No saved projects yet. Tap Save to store this character with thumbnail.", color = dc.muted, fontSize = 12.sp)
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxWidth().heightIn(max = 230.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          items(state.savedProjectsMeta, key = { it.project.id }) { meta ->
            val proj = meta.project
            val thumbBitmap =
              remember(meta.thumbnailPath, meta.updatedAtMs) {
                meta.thumbnailPath?.let { path ->
                  runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()
                }
              }
            Row(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .background(dc.cardBg)
                  .border(1.dp, dc.border, RoundedCornerShape(10.dp))
                  .clickable { onLoadProject(proj) }
                  .padding(8.dp)
                  .testTag("saved_project_${proj.id}"),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier =
                  Modifier
                    .size(width = 56.dp, height = 42.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF0E0E11))
                    .border(1.dp, dc.border, RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center,
              ) {
                if (thumbBitmap != null) {
                  Image(
                    bitmap = thumbBitmap,
                    contentDescription = "${proj.name} thumbnail",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth(),
                  )
                } else {
                  Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = StudioTeal, modifier = Modifier.size(18.dp))
                }
              }
              Spacer(Modifier.width(9.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(proj.name, color = dc.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text(
                  ToonziStore.formatDate(meta.updatedAtMs),
                  color = StudioTeal,
                  fontSize = 10.sp,
                )
                Text(
                  "${proj.layers.size} layers • ${proj.bones.size} bones",
                  color = dc.muted,
                  fontSize = 10.sp,
                )
              }
              IconButton(
                onClick = { onDeleteProject(proj.id) },
                modifier = Modifier.size(30.dp).testTag("delete_project_${proj.id}"),
              ) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete Project", tint = StudioRed, modifier = Modifier.size(16.dp))
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun RenameProjectDialog(
  currentName: String,
  onDismiss: () -> Unit,
  onConfirm: (String) -> Unit,
) {
  var text by remember(currentName) { mutableStateOf(currentName) }
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = StudioPanel,
    title = { Text("Rename Character", color = StudioText, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
    text = {
      OutlinedTextField(
        value = text,
        onValueChange = { text = it },
        singleLine = true,
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedTextColor = StudioText,
            unfocusedTextColor = StudioText,
            focusedBorderColor = StudioTeal,
            unfocusedBorderColor = StudioBorder,
          ),
        modifier = Modifier.fillMaxWidth().testTag("rename_input"),
      )
    },
    confirmButton = {
      TextButton(onClick = { onConfirm(text) }, modifier = Modifier.testTag("rename_confirm")) {
        Text("Save", color = StudioTeal, fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel", color = StudioMuted)
      }
    },
  )
}

@Composable
fun Mp4RenderProgressDialog(
  progress: Float,
  onCancel: () -> Unit,
) {
  val pct = (progress * 100f).roundToInt().coerceIn(0, 100)
  Dialog(onDismissRequest = {}) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(14.dp))
          .background(StudioPanel)
          .border(1.dp, StudioTeal, RoundedCornerShape(14.dp))
          .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Filled.Movie, contentDescription = null, tint = StudioTeal, modifier = Modifier.size(22.dp))
        Text("Rendering... $pct%", color = StudioText, fontSize = 16.sp, fontWeight = FontWeight.Bold)
      }

      LinearProgressIndicator(
        progress = { progress.coerceIn(0f, 1f) },
        color = StudioTeal,
        trackColor = StudioElevated,
        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).testTag("mp4_progress_bar"),
      )

      Text(
        "720p • 24fps • Offline • Saving to Downloads/MOTO1/",
        color = StudioMuted,
        fontSize = 11.sp,
      )

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        TextButton(onClick = onCancel, modifier = Modifier.testTag("mp4_cancel_button")) {
          Text("Cancel", color = StudioRed, fontWeight = FontWeight.SemiBold)
        }
      }
    }
  }
}
