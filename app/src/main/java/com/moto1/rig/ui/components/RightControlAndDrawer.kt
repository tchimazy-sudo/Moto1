package com.moto1.rig.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.StudioBar
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.StudioMuted
import com.example.ui.theme.StudioPanel
import com.example.ui.theme.StudioRed
import com.example.ui.theme.StudioTeal
import com.example.ui.theme.StudioTealMuted
import com.example.ui.theme.StudioText
import com.example.ui.theme.StudioYellow
import com.moto1.rig.model.ActiveTool
import com.moto1.rig.model.EditorMode
import com.moto1.rig.viewmodel.RigUiState
import kotlin.math.roundToInt

@Composable
fun RightControlRail(
  state: RigUiState,
  onPrimaryAdd: () -> Unit,
  onDpadNudge: (Float, Float) -> Unit,
  onCenterReset: () -> Unit,
  onZoomIn: () -> Unit,
  onZoomOut: () -> Unit,
  onToggleRecord: () -> Unit,
) {
  Column(
    modifier =
      Modifier
        .width(56.dp)
        .fillMaxHeight()
        .background(StudioBar)
        .border(0.5.dp, StudioBorder)
        .padding(vertical = 8.dp, horizontal = 3.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.SpaceBetween,
  ) {
    // + button
    Box(
      modifier =
        Modifier
          .size(36.dp)
          .clip(CircleShape)
          .background(StudioElevated)
          .border(1.dp, StudioBorder, CircleShape)
          .clickable(onClick = onPrimaryAdd)
          .testTag("right_plus_button"),
      contentAlignment = Alignment.Center,
    ) {
      Icon(Icons.Filled.Add, contentDescription = "Add Keyframe or Layer", tint = StudioTeal, modifier = Modifier.size(20.dp))
    }

    // D-Pad Up/Down/Left/Right + Center Dot
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      DpadArrowButton(
        tag = "dpad_up",
        onClick = { onDpadNudge(0f, -1f) },
      ) {
        Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Nudge Up", tint = StudioText, modifier = Modifier.size(16.dp))
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        DpadArrowButton(
          tag = "dpad_left",
          onClick = { onDpadNudge(-1f, 0f) },
        ) {
          Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "Nudge Left", tint = StudioText, modifier = Modifier.size(16.dp))
        }

        Box(
          modifier =
            Modifier
              .size(14.dp)
              .clip(CircleShape)
              .background(StudioTeal)
              .clickable(onClick = onCenterReset)
              .testTag("dpad_center_dot"),
        )

        DpadArrowButton(
          tag = "dpad_right",
          onClick = { onDpadNudge(1f, 0f) },
        ) {
          Icon(Icons.Filled.KeyboardArrowRight, contentDescription = "Nudge Right", tint = StudioText, modifier = Modifier.size(16.dp))
        }
      }

      DpadArrowButton(
        tag = "dpad_down",
        onClick = { onDpadNudge(0f, 1f) },
      ) {
        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Nudge Down", tint = StudioText, modifier = Modifier.size(16.dp))
      }
    }

    // - / + zoom
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Box(
        modifier =
          Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(StudioElevated)
            .border(1.dp, StudioBorder, RoundedCornerShape(8.dp))
            .clickable(onClick = onZoomIn)
            .testTag("zoom_in_button"),
        contentAlignment = Alignment.Center,
      ) {
        Icon(Icons.Filled.Add, contentDescription = "Zoom In", tint = StudioText, modifier = Modifier.size(18.dp))
      }

      Text(
        text = "${(state.zoom * 100).roundToInt()}%",
        color = StudioMuted,
        fontSize = 9.sp,
      )

      Box(
        modifier =
          Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(StudioElevated)
            .border(1.dp, StudioBorder, RoundedCornerShape(8.dp))
            .clickable(onClick = onZoomOut)
            .testTag("zoom_out_button"),
        contentAlignment = Alignment.Center,
      ) {
        Icon(Icons.Filled.Remove, contentDescription = "Zoom Out", tint = StudioText, modifier = Modifier.size(18.dp))
      }
    }

    // Red record button
    Box(
      modifier =
        Modifier
          .size(38.dp)
          .clip(CircleShape)
          .background(if (state.isRecording) StudioRed.copy(alpha = 0.28f) else StudioElevated)
          .border(2.dp, StudioRed, CircleShape)
          .clickable(onClick = onToggleRecord)
          .testTag("record_button"),
      contentAlignment = Alignment.Center,
    ) {
      Box(
        modifier =
          Modifier
            .size(if (state.isRecording) 14.dp else 18.dp)
            .clip(if (state.isRecording) RoundedCornerShape(3.dp) else CircleShape)
            .background(StudioRed),
      )
    }
  }
}

@Composable
private fun DpadArrowButton(
  tag: String,
  onClick: () -> Unit,
  content: @Composable () -> Unit,
) {
  Box(
    modifier =
      Modifier
        .size(17.dp)
        .clip(RoundedCornerShape(4.dp))
        .background(StudioElevated)
        .clickable(onClick = onClick)
        .testTag(tag),
    contentAlignment = Alignment.Center,
  ) {
    content()
  }
}

private val StudioSwatches =
  listOf(
    0xFFFFFFFF,
    0xFFD0D5DD,
    0xFF1E293B,
    0xFFEF4444,
    0xFFF97316,
    0xFFFACC15,
    0xFF22C55E,
    0xFF00BFA5,
    0xFF3B82F6,
    0xFFA855F7,
    0xFFEC4899,
  )

@Composable
fun ToolsDrawerOverlay(
  state: RigUiState,
  selectedLayerOpacity: Float,
  onToggleDrawer: () -> Unit,
  onSelectTool: (ActiveTool) -> Unit,
  onSetMode: (EditorMode) -> Unit,
  onStrokeColorChange: (Long) -> Unit,
  onStrokeWidthChange: (Float) -> Unit,
  onFillColorChange: (Long?) -> Unit,
  onLayerOpacityChange: (Float) -> Unit,
  onOpenReferencePhoto: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    AnimatedVisibility(
      visible = state.isToolsDrawerOpen,
      enter = expandVertically(expandFrom = Alignment.Bottom),
      exit = shrinkVertically(shrinkTowards = Alignment.Bottom),
    ) {
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(StudioPanel.copy(alpha = 0.97f))
            .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        // Shape Tools & Mode
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          val shapeTools =
            listOf(
              ActiveTool.PEN to "Pen",
              ActiveTool.LINE to "Line",
              ActiveTool.RECTANGLE to "Rect",
              ActiveTool.ELLIPSE to "Ellipse",
              ActiveTool.FREEHAND to "Freehand",
            )
          shapeTools.forEach { (tool, label) ->
            val active = state.activeTool == tool
            Box(
              modifier =
                Modifier
                  .clip(RoundedCornerShape(7.dp))
                  .background(if (active) StudioTealMuted else StudioElevated)
                  .border(1.dp, if (active) StudioTeal else StudioBorder, RoundedCornerShape(7.dp))
                  .clickable { onSelectTool(tool) }
                  .padding(horizontal = 10.dp, vertical = 5.dp)
                  .testTag("drawer_tool_${label.lowercase()}"),
            ) {
              Text(label, color = if (active) StudioTeal else StudioText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
          }

          Spacer(Modifier.width(6.dp))
          Box(
            modifier =
              Modifier
                .clip(RoundedCornerShape(7.dp))
                .background(if (state.editorMode == EditorMode.DRAW) StudioYellow.copy(alpha = 0.2f) else StudioElevated)
                .border(1.dp, if (state.editorMode == EditorMode.DRAW) StudioYellow else StudioBorder, RoundedCornerShape(7.dp))
                .clickable { onSetMode(EditorMode.DRAW) }
                .padding(horizontal = 8.dp, vertical = 5.dp)
                .testTag("drawer_mode_draw"),
          ) {
            Text("DRAW", color = if (state.editorMode == EditorMode.DRAW) StudioYellow else StudioMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
          }

          Box(
            modifier =
              Modifier
                .clip(RoundedCornerShape(7.dp))
                .background(if (state.editorMode == EditorMode.ANIMATE) StudioTealMuted else StudioElevated)
                .border(1.dp, if (state.editorMode == EditorMode.ANIMATE) StudioTeal else StudioBorder, RoundedCornerShape(7.dp))
                .clickable { onSetMode(EditorMode.ANIMATE) }
                .padding(horizontal = 8.dp, vertical = 5.dp)
                .testTag("drawer_mode_animate"),
          ) {
            Text("ANIMATE", color = if (state.editorMode == EditorMode.ANIMATE) StudioTeal else StudioMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
          }

          Box(
            modifier =
              Modifier
                .clip(RoundedCornerShape(7.dp))
                .background(if (state.referencePhotoBitmap != null) StudioTealMuted else StudioElevated)
                .border(1.dp, if (state.referencePhotoBitmap != null) StudioTeal else StudioBorder, RoundedCornerShape(7.dp))
                .clickable(onClick = onOpenReferencePhoto)
                .padding(horizontal = 8.dp, vertical = 5.dp)
                .testTag("drawer_ref_photo_button"),
          ) {
            Text("Ref Photo", color = if (state.referencePhotoBitmap != null) StudioTeal else StudioText, fontSize = 10.sp, fontWeight = FontWeight.Bold)
          }
        }

        // Stroke Color
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text("Stroke", color = StudioMuted, fontSize = 11.sp, modifier = Modifier.width(44.dp))
          StudioSwatches.forEach { argb ->
            val selected = state.strokeColorArgb == argb
            Box(
              modifier =
                Modifier
                  .size(22.dp)
                  .clip(CircleShape)
                  .background(Color(argb))
                  .border(if (selected) 2.5.dp else 1.dp, if (selected) StudioTeal else StudioBorder, CircleShape)
                  .clickable { onStrokeColorChange(argb) }
                  .testTag("stroke_swatch_$argb"),
            )
          }
        }

        // Stroke Width Slider (1 - 20)
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Width", color = StudioMuted, fontSize = 11.sp, modifier = Modifier.width(44.dp))
          Slider(
            value = state.strokeWidth,
            onValueChange = onStrokeWidthChange,
            valueRange = 1f..20f,
            steps = 18,
            colors =
              SliderDefaults.colors(
                thumbColor = StudioTeal,
                activeTrackColor = StudioTeal,
                inactiveTrackColor = StudioElevated,
              ),
            modifier = Modifier.weight(1f).height(26.dp).testTag("stroke_width_slider"),
          )
          Text(
            text = "${state.strokeWidth.roundToInt()}px",
            color = StudioText,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.width(36.dp).padding(start = 6.dp),
          )
        }

        // Fill Color + No Fill
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text("Fill", color = StudioMuted, fontSize = 11.sp, modifier = Modifier.width(44.dp))
          val noFillSelected = state.fillColorArgb == null
          Box(
            modifier =
              Modifier
                .height(22.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(if (noFillSelected) StudioTealMuted else StudioElevated)
                .border(1.dp, if (noFillSelected) StudioTeal else StudioBorder, RoundedCornerShape(6.dp))
                .clickable { onFillColorChange(null) }
                .padding(horizontal = 7.dp)
                .testTag("fill_no_fill_button"),
            contentAlignment = Alignment.Center,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
              Icon(Icons.Filled.Block, contentDescription = "No Fill", tint = if (noFillSelected) StudioTeal else StudioMuted, modifier = Modifier.size(12.dp))
              Text("No Fill", color = if (noFillSelected) StudioTeal else StudioText, fontSize = 10.sp)
            }
          }

          StudioSwatches.forEach { argb ->
            val selected = state.fillColorArgb == argb
            Box(
              modifier =
                Modifier
                  .size(22.dp)
                  .clip(CircleShape)
                  .background(Color(argb))
                  .border(if (selected) 2.5.dp else 1.dp, if (selected) StudioYellow else StudioBorder, CircleShape)
                  .clickable { onFillColorChange(argb) }
                  .testTag("fill_swatch_$argb"),
            )
          }
        }

        // Layer Opacity Slider (0% - 100%)
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Alpha", color = StudioMuted, fontSize = 11.sp, modifier = Modifier.width(44.dp))
          Slider(
            value = selectedLayerOpacity,
            onValueChange = onLayerOpacityChange,
            valueRange = 0f..1f,
            colors =
              SliderDefaults.colors(
                thumbColor = StudioYellow,
                activeTrackColor = StudioYellow,
                inactiveTrackColor = StudioElevated,
              ),
            modifier = Modifier.weight(1f).height(26.dp).testTag("drawer_opacity_slider"),
          )
          Text(
            text = "${(selectedLayerOpacity * 100).roundToInt()}%",
            color = StudioText,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.width(38.dp).padding(start = 6.dp),
          )
        }
      }
    }

    // Compact "▲ Tools" pill button (closed by default)
    Box(
      modifier =
        Modifier
          .padding(bottom = 4.dp)
          .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
          .background(if (state.isToolsDrawerOpen) StudioTealMuted else StudioPanel)
          .border(1.dp, if (state.isToolsDrawerOpen) StudioTeal else StudioBorder, RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
          .clickable(onClick = onToggleDrawer)
          .padding(horizontal = 14.dp, vertical = 4.dp)
          .testTag("tools_drawer_toggle"),
    ) {
      Text(
        text = if (state.isToolsDrawerOpen) "▼ Tools" else "▲ Tools",
        color = if (state.isToolsDrawerOpen) StudioTeal else StudioText,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
      )
    }
  }
}
