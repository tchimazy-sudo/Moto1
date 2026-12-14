package com.moto1.rig.ui.components

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.AutoFixNormal
import androidx.compose.material.icons.filled.BorderAll
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.StudioBar
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.StudioMuted
import com.example.ui.theme.StudioPanel
import com.example.ui.theme.StudioTeal
import com.example.ui.theme.StudioTealMuted
import com.example.ui.theme.StudioText
import com.example.ui.theme.StudioYellow
import com.moto1.rig.model.ActiveTool
import com.moto1.rig.model.EditorMode
import com.moto1.rig.viewmodel.RigUiState

@Composable
fun TopStudioBar(
  state: RigUiState,
  onBackClick: () -> Unit,
  onTitleClick: () -> Unit,
  onToggleGrid: () -> Unit,
  onUndo: () -> Unit,
  onRedo: () -> Unit,
  onSaveProject: () -> Unit,
  onExportZip: () -> Unit,
  onRenderMp4: () -> Unit,
  onNewProject: () -> Unit,
  onToggleMode: () -> Unit,
  onOpenReferencePhoto: () -> Unit,
) {
  var menuExpanded by remember { mutableStateOf(false) }

  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .height(44.dp)
        .background(StudioBar)
        .padding(horizontal = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    IconButton(
      onClick = onBackClick,
      modifier = Modifier.size(40.dp).testTag("top_back_button"),
    ) {
      Icon(
        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
        contentDescription = "Projects",
        tint = StudioText,
        modifier = Modifier.size(20.dp),
      )
    }

    Text(
      text = state.project.name,
      color = StudioText,
      fontSize = 14.sp,
      fontWeight = FontWeight.SemiBold,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier =
        Modifier
          .weight(1f)
          .clip(RoundedCornerShape(6.dp))
          .clickable(onClick = onTitleClick)
          .padding(horizontal = 6.dp, vertical = 6.dp)
          .testTag("project_title_button"),
    )

    // Big "Render MP4" button
    Box(
      modifier =
        Modifier
          .padding(end = 4.dp)
          .clip(RoundedCornerShape(7.dp))
          .background(StudioTeal)
          .clickable(onClick = onRenderMp4)
          .padding(horizontal = 8.dp, vertical = 5.dp)
          .testTag("top_render_mp4_button"),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(
          imageVector = Icons.Filled.Movie,
          contentDescription = "Render MP4",
          tint = Color(0xFF06201C),
          modifier = Modifier.size(14.dp),
        )
        Text(
          text = "Render MP4",
          color = Color(0xFF06201C),
          fontSize = 10.sp,
          fontWeight = FontWeight.ExtraBold,
          maxLines = 1,
        )
      }
    }

    // Mode badge (DRAW / ANIMATE)
    Box(
      modifier =
        Modifier
          .clip(RoundedCornerShape(6.dp))
          .background(if (state.editorMode == EditorMode.ANIMATE) StudioTealMuted else StudioElevated)
          .border(
            1.dp,
            if (state.editorMode == EditorMode.ANIMATE) StudioTeal else StudioBorder,
            RoundedCornerShape(6.dp),
          )
          .clickable(onClick = onToggleMode)
          .padding(horizontal = 7.dp, vertical = 4.dp)
          .testTag("mode_badge_button"),
    ) {
      Text(
        text = if (state.editorMode == EditorMode.ANIMATE) "ANIMATE" else "DRAW",
        color = if (state.editorMode == EditorMode.ANIMATE) StudioTeal else StudioYellow,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
      )
    }

    IconButton(
      onClick = onToggleGrid,
      modifier = Modifier.size(38.dp).testTag("top_grid_button"),
    ) {
      Icon(
        imageVector = Icons.Filled.GridOn,
        contentDescription = "Toggle Grid",
        tint = if (state.showGrid) StudioTeal else StudioMuted,
        modifier = Modifier.size(19.dp),
      )
    }

    IconButton(
      onClick = onUndo,
      enabled = state.canUndo,
      modifier = Modifier.size(38.dp).testTag("top_undo_button"),
    ) {
      Icon(
        imageVector = Icons.AutoMirrored.Filled.Undo,
        contentDescription = "Undo",
        tint = if (state.canUndo) StudioText else StudioMuted.copy(alpha = 0.35f),
        modifier = Modifier.size(19.dp),
      )
    }

    IconButton(
      onClick = onRedo,
      enabled = state.canRedo,
      modifier = Modifier.size(38.dp).testTag("top_redo_button"),
    ) {
      Icon(
        imageVector = Icons.AutoMirrored.Filled.Redo,
        contentDescription = "Redo",
        tint = if (state.canRedo) StudioText else StudioMuted.copy(alpha = 0.35f),
        modifier = Modifier.size(19.dp),
      )
    }

    Box {
      IconButton(
        onClick = { menuExpanded = true },
        modifier = Modifier.size(38.dp).testTag("top_menu_button"),
      ) {
        Icon(
          imageVector = Icons.Filled.MoreVert,
          contentDescription = "Menu",
          tint = StudioText,
          modifier = Modifier.size(19.dp),
        )
      }

      DropdownMenu(
        expanded = menuExpanded,
        onDismissRequest = { menuExpanded = false },
        modifier = Modifier.background(StudioPanel),
      ) {
        DropdownMenuItem(
          text = { Text("Save Project", color = StudioText, fontSize = 13.sp) },
          onClick = {
            menuExpanded = false
            onSaveProject()
          },
        )
        DropdownMenuItem(
          text = { Text("Render / Export MP4 (720p)", color = StudioTeal, fontSize = 13.sp, fontWeight = FontWeight.Bold) },
          onClick = {
            menuExpanded = false
            onRenderMp4()
          },
        )
        DropdownMenuItem(
          text = { Text("Export ZIP (Project + SVG)", color = StudioYellow, fontSize = 13.sp) },
          onClick = {
            menuExpanded = false
            onExportZip()
          },
        )
        DropdownMenuItem(
          text = { Text("New Blank Character", color = StudioText, fontSize = 13.sp) },
          onClick = {
            menuExpanded = false
            onNewProject()
          },
        )
        DropdownMenuItem(
          text = { Text("Reference Photo", color = StudioText, fontSize = 13.sp) },
          onClick = {
            menuExpanded = false
            onOpenReferencePhoto()
          },
        )
        DropdownMenuItem(
          text = {
            Text(
              if (state.editorMode == EditorMode.DRAW) "Switch to ANIMATE Mode" else "Switch to DRAW Mode",
              color = StudioYellow,
              fontSize = 13.sp,
            )
          },
          onClick = {
            menuExpanded = false
            onToggleMode()
          },
        )
      }
    }
  }
}

@Composable
fun ContextToolBar(
  state: RigUiState,
  onSelectTool: (ActiveTool) -> Unit,
  onToggleSnap: () -> Unit,
  onBindToBones: () -> Unit,
  onOpenReferencePhoto: () -> Unit,
  onOpenSwitchLayer: () -> Unit,
  onConfirmYellowCheck: () -> Unit,
) {
  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .height(40.dp)
        .background(StudioPanel)
        .border(0.5.dp, StudioBorder)
        .horizontalScroll(rememberScrollState())
        .padding(horizontal = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    MiniToolIconButton(
      selected = state.activeTool == ActiveTool.SELECT,
      tag = "ctx_select_button",
      onClick = { onSelectTool(ActiveTool.SELECT) },
    ) {
      Icon(Icons.Filled.NearMe, contentDescription = "Select", tint = it, modifier = Modifier.size(17.dp))
    }

    MiniToolIconButton(
      selected = state.activeTool == ActiveTool.PEN,
      tag = "ctx_pen_button",
      onClick = { onSelectTool(ActiveTool.PEN) },
    ) {
      Icon(Icons.Filled.Edit, contentDescription = "Pen Tool", tint = it, modifier = Modifier.size(17.dp))
    }

    MiniToolIconButton(
      selected = state.activeTool == ActiveTool.ERASER,
      tag = "ctx_eraser_button",
      onClick = { onSelectTool(ActiveTool.ERASER) },
    ) {
      Icon(Icons.Filled.AutoFixNormal, contentDescription = "Eraser", tint = it, modifier = Modifier.size(17.dp))
    }

    // "#" Snap button
    Box(
      modifier =
        Modifier
          .height(28.dp)
          .clip(RoundedCornerShape(6.dp))
          .background(if (state.snapToGrid) StudioTealMuted else StudioElevated)
          .border(1.dp, if (state.snapToGrid) StudioTeal else StudioBorder, RoundedCornerShape(6.dp))
          .clickable(onClick = onToggleSnap)
          .padding(horizontal = 9.dp)
          .testTag("ctx_hash_snap_button"),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = "#",
        color = if (state.snapToGrid) StudioTeal else StudioText,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
      )
    }

    // "Bind to bones"
    Box(
      modifier =
        Modifier
          .height(28.dp)
          .clip(RoundedCornerShape(6.dp))
          .background(if (state.showMeshLinks) StudioTealMuted else StudioElevated)
          .border(1.dp, if (state.showMeshLinks) StudioTeal else StudioBorder, RoundedCornerShape(6.dp))
          .clickable(onClick = onBindToBones)
          .padding(horizontal = 9.dp)
          .testTag("ctx_bind_bones_button"),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = "Bind to bones",
        color = if (state.showMeshLinks) StudioTeal else StudioText,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
      )
    }

    MiniToolIconButton(
      selected = state.referencePhotoBitmap != null && state.project.referencePhotoVisible,
      tag = "ctx_camera_button",
      onClick = onOpenReferencePhoto,
    ) {
      Icon(Icons.Filled.PhotoCamera, contentDescription = "Reference Photo & Camera", tint = it, modifier = Modifier.size(17.dp))
    }

    // "Switch layer"
    Box(
      modifier =
        Modifier
          .height(28.dp)
          .clip(RoundedCornerShape(6.dp))
          .background(if (state.isSwitchLayerOpen) StudioTealMuted else StudioElevated)
          .border(1.dp, if (state.isSwitchLayerOpen) StudioTeal else StudioBorder, RoundedCornerShape(6.dp))
          .clickable(onClick = onOpenSwitchLayer)
          .padding(horizontal = 9.dp)
          .testTag("ctx_switch_layer_button"),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = "Switch layer",
        color = if (state.isSwitchLayerOpen) StudioTeal else StudioText,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
      )
    }

    // Yellow Check
    Box(
      modifier =
        Modifier
          .size(30.dp)
          .clip(RoundedCornerShape(6.dp))
          .background(StudioYellow.copy(alpha = 0.16f))
          .border(1.dp, StudioYellow, RoundedCornerShape(6.dp))
          .clickable(onClick = onConfirmYellowCheck)
          .testTag("ctx_yellow_check_button"),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Filled.Check,
        contentDescription = "Confirm",
        tint = StudioYellow,
        modifier = Modifier.size(18.dp),
      )
    }
  }
}

@Composable
private fun MiniToolIconButton(
  selected: Boolean,
  tag: String,
  onClick: () -> Unit,
  content: @Composable (Color) -> Unit,
) {
  val tint = if (selected) StudioTeal else StudioText
  Box(
    modifier =
      Modifier
        .size(30.dp)
        .clip(RoundedCornerShape(6.dp))
        .background(if (selected) StudioTealMuted else Color.Transparent)
        .border(if (selected) 1.dp else 0.dp, if (selected) StudioTeal else Color.Transparent, RoundedCornerShape(6.dp))
        .clickable(onClick = onClick)
        .testTag(tag),
    contentAlignment = Alignment.Center,
  ) {
    content(tint)
  }
}

@Composable
fun LeftToolRail(
  state: RigUiState,
  onSelectTool: (ActiveTool) -> Unit,
  onToggleMesh: () -> Unit,
  onToggleEye: () -> Unit,
  onToggleGrid: () -> Unit,
  onOpenShapesDrawer: () -> Unit,
  onToggleMusic: () -> Unit,
  onToggle3d: () -> Unit,
  onOpenLayers: () -> Unit,
  onTogglePersonRig: () -> Unit,
  onToggleWave: () -> Unit,
) {
  Column(
    modifier =
      Modifier
        .width(44.dp)
        .fillMaxHeight()
        .background(StudioBar)
        .border(0.5.dp, StudioBorder)
        .verticalScroll(rememberScrollState())
        .padding(vertical = 4.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(3.dp),
  ) {
    RailIconButton(
      selected = state.activeTool == ActiveTool.SELECT,
      tag = "left_select_button",
      onClick = { onSelectTool(ActiveTool.SELECT) },
    ) {
      Icon(Icons.Filled.NearMe, contentDescription = "Select", tint = it, modifier = Modifier.size(18.dp))
    }

    RailIconButton(
      selected = state.activeTool == ActiveTool.MOVE,
      tag = "left_move_button",
      onClick = { onSelectTool(ActiveTool.MOVE) },
    ) {
      Icon(Icons.Filled.OpenWith, contentDescription = "Move", tint = it, modifier = Modifier.size(18.dp))
    }

    RailIconButton(
      selected = state.activeTool == ActiveTool.BONE,
      tag = "left_bone_button",
      onClick = { onSelectTool(ActiveTool.BONE) },
    ) {
      BoneGlyph(tint = it, modifier = Modifier.size(18.dp))
    }

    RailIconButton(
      selected = state.showMeshLinks,
      tag = "left_mesh_button",
      onClick = onToggleMesh,
    ) {
      Icon(Icons.Filled.GridOn, contentDescription = "Mesh Links", tint = it, modifier = Modifier.size(18.dp))
    }

    RailIconButton(
      selected = state.showBones,
      tag = "left_eye_button",
      onClick = onToggleEye,
    ) {
      Icon(
        if (state.showBones) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
        contentDescription = "Toggle Rig Visibility",
        tint = it,
        modifier = Modifier.size(18.dp),
      )
    }

    RailIconButton(
      selected = state.showGrid,
      tag = "left_grid_button",
      onClick = onToggleGrid,
    ) {
      Icon(Icons.Filled.BorderAll, contentDescription = "Grid", tint = it, modifier = Modifier.size(18.dp))
    }

    RailIconButton(
      selected = state.activeTool in listOf(ActiveTool.LINE, ActiveTool.RECTANGLE, ActiveTool.ELLIPSE, ActiveTool.FREEHAND),
      tag = "left_t_shapes_button",
      onClick = onOpenShapesDrawer,
    ) {
      Text("T", color = it, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }

    RailIconButton(
      selected = state.showBeatMarkers,
      tag = "left_music_button",
      onClick = onToggleMusic,
    ) {
      Icon(Icons.Filled.MusicNote, contentDescription = "Beat Markers", tint = it, modifier = Modifier.size(18.dp))
    }

    RailIconButton(
      selected = state.is3dDepthPreview,
      tag = "left_3d_button",
      onClick = onToggle3d,
    ) {
      Text("3D", color = it, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
    }

    RailIconButton(
      selected = state.isSwitchLayerOpen,
      tag = "left_layers_button",
      onClick = onOpenLayers,
    ) {
      Icon(Icons.Filled.Layers, contentDescription = "Layers", tint = it, modifier = Modifier.size(18.dp))
    }

    HorizontalDivider(color = StudioBorder, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))

    // Person/Rig (teal selected in Animate/Rig mode)
    RailIconButton(
      selected = state.editorMode == EditorMode.ANIMATE,
      tag = "left_person_rig_button",
      onClick = onTogglePersonRig,
    ) {
      Icon(Icons.Filled.AccessibilityNew, contentDescription = "Rig / Animate Mode", tint = it, modifier = Modifier.size(20.dp))
    }

    RailIconButton(
      selected = state.smoothWaveEasing,
      tag = "left_wave_button",
      onClick = onToggleWave,
    ) {
      Icon(Icons.Filled.Waves, contentDescription = "Wave Smoothing", tint = it, modifier = Modifier.size(18.dp))
    }
  }
}

@Composable
private fun RailIconButton(
  selected: Boolean,
  tag: String,
  onClick: () -> Unit,
  content: @Composable (Color) -> Unit,
) {
  val tint = if (selected) StudioTeal else StudioText
  Box(
    modifier =
      Modifier
        .size(36.dp)
        .clip(RoundedCornerShape(8.dp))
        .background(if (selected) StudioTealMuted else Color.Transparent)
        .border(if (selected) 1.dp else 0.dp, if (selected) StudioTeal else Color.Transparent, RoundedCornerShape(8.dp))
        .clickable(onClick = onClick)
        .testTag(tag),
    contentAlignment = Alignment.Center,
  ) {
    content(tint)
  }
}

@Composable
fun BoneGlyph(tint: Color, modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val p1 = Offset(w * 0.24f, h * 0.76f)
    val p2 = Offset(w * 0.76f, h * 0.24f)
    drawLine(color = tint, start = p1, end = p2, strokeWidth = 3f, cap = StrokeCap.Round)
    drawCircle(color = tint, radius = w * 0.14f, center = Offset(w * 0.20f, h * 0.72f))
    drawCircle(color = tint, radius = w * 0.14f, center = Offset(w * 0.28f, h * 0.80f))
    drawCircle(color = tint, radius = w * 0.14f, center = Offset(w * 0.72f, h * 0.20f))
    drawCircle(color = tint, radius = w * 0.14f, center = Offset(w * 0.80f, h * 0.28f))
  }
}
