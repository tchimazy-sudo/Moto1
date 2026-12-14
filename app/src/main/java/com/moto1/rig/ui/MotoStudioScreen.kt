package com.moto1.rig.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.theme.StudioBg
import com.example.ui.theme.StudioPanel
import com.example.ui.theme.StudioTeal
import com.moto1.rig.model.ActiveTool
import com.moto1.rig.model.EditorMode
import com.moto1.rig.ui.components.BottomTimeline
import com.moto1.rig.ui.components.ColorPickerDialog
import com.moto1.rig.ui.components.ContextToolBar
import com.moto1.rig.ui.components.LeftToolRail
import com.moto1.rig.ui.components.Mp4RenderProgressDialog
import com.moto1.rig.ui.components.ProjectManagerDialog
import com.moto1.rig.ui.components.ReferencePhotoDialog
import com.moto1.rig.ui.components.RenameProjectDialog
import com.moto1.rig.ui.components.RightControlRail
import com.moto1.rig.ui.components.RigCanvas
import com.moto1.rig.ui.components.SwitchLayerDialog
import com.moto1.rig.ui.components.ToolsDrawerOverlay
import com.moto1.rig.ui.components.TopStudioBar
import com.moto1.rig.viewmodel.RigViewModel
import kotlinx.coroutines.delay

@Composable
fun MotoStudioScreen(
  viewModel: RigViewModel = viewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current

  val photoPickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickVisualMedia(),
      onResult = { uri ->
        if (uri != null) {
          viewModel.setReferencePhotoFromUri(uri)
        }
      },
    )

  LaunchedEffect(state.statusMessage) {
    if (state.statusMessage != null) {
      delay(1800)
      viewModel.clearStatusMessage()
    }
  }

  BackHandler(
    enabled =
      state.isColorPickerOpen ||
        state.isEyedropperActive ||
        state.isToolsDrawerOpen ||
        state.isSwitchLayerOpen ||
        state.isProjectSheetOpen ||
        state.isRenameDialogOpen ||
        state.isReferencePhotoSheetOpen,
  ) {
    when {
      state.isColorPickerOpen -> viewModel.openColorPicker(false)
      state.isEyedropperActive -> viewModel.cancelEyedropper()
      state.isRenameDialogOpen -> viewModel.toggleRenameDialog(false)
      state.isReferencePhotoSheetOpen -> viewModel.toggleReferencePhotoSheet(false)
      state.isSwitchLayerOpen -> viewModel.toggleSwitchLayerSheet(false)
      state.isProjectSheetOpen -> viewModel.toggleProjectSheet(false)
      state.isToolsDrawerOpen -> viewModel.toggleToolsDrawer()
    }
  }

  Column(
    modifier =
      Modifier
        .fillMaxSize()
        .background(StudioBg)
        .windowInsetsPadding(WindowInsets.safeDrawing),
  ) {
    // 1. TOP BAR
    TopStudioBar(
      state = state,
      onBackClick = { viewModel.toggleProjectSheet(true) },
      onTitleClick = { viewModel.toggleRenameDialog(true) },
      onToggleGrid = { viewModel.toggleGrid() },
      onUndo = { viewModel.undo() },
      onRedo = { viewModel.redo() },
      onSaveProject = { viewModel.saveCurrentProject() },
      onExportZip = {
        val shareIntent = viewModel.exportProjectZipIntent()
        context.startActivity(android.content.Intent.createChooser(shareIntent, "Export MOTO 1 Project ZIP"))
      },
      onRenderMp4 = {
        viewModel.renderAndExportMp4 { shareIntent ->
          context.startActivity(android.content.Intent.createChooser(shareIntent, "Save / Share MOTO 1 MP4"))
        }
      },
      onNewProject = { viewModel.createNewProject() },
      onToggleMode = { viewModel.toggleRigAnimateMode() },
      onOpenReferencePhoto = { viewModel.toggleReferencePhotoSheet(true) },
    )

    // 2. SECOND CONTEXT BAR
    ContextToolBar(
      state = state,
      onSelectTool = { viewModel.selectTool(it) },
      onOpenColorPicker = { viewModel.openColorPicker(true) },
      onToggleColorTarget = { viewModel.toggleColorTarget() },
      onToggleSnap = { viewModel.toggleSnapToGrid() },
      onBindToBones = { viewModel.bindSelectedToNearestBones() },
      onOpenReferencePhoto = { viewModel.toggleReferencePhotoSheet(true) },
      onOpenSwitchLayer = { viewModel.toggleSwitchLayerSheet(true) },
      onConfirmYellowCheck = { viewModel.confirmCurrentAction() },
    )

    // 3. MIDDLE WORKSPACE: Left Rail + Center Canvas (with Tools Drawer overlay) + Right Rail
    Row(
      modifier = Modifier.weight(1f).fillMaxWidth(),
    ) {
      LeftToolRail(
        state = state,
        onSelectTool = { viewModel.selectTool(it) },
        onToggleMesh = { viewModel.toggleMeshLinks() },
        onToggleEye = { viewModel.toggleShowBones() },
        onToggleGrid = { viewModel.toggleGrid() },
        onOpenShapesDrawer = { viewModel.toggleToolsDrawer() },
        onToggleMusic = { viewModel.toggleBeatMarkers() },
        onToggle3d = { viewModel.toggle3dDepthPreview() },
        onOpenLayers = { viewModel.toggleSwitchLayerSheet(true) },
        onTogglePersonRig = { viewModel.toggleRigAnimateMode() },
        onToggleWave = { viewModel.toggleWaveEasing() },
      )

      Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
        RigCanvas(
          state = state,
          onBeginTransaction = { viewModel.pushUndoSnapshot() },
          onAddPenPoint = { viewModel.addPenPointAt(it) },
          onSelectPoint = { lId, pId -> viewModel.selectPoint(lId, pId) },
          onMovePointTo = { lId, pId, pos -> viewModel.movePointTo(lId, pId, pos) },
          onMoveBezierHandle = { lId, pId, isIn, pos -> viewModel.moveBezierHandle(lId, pId, isIn, pos) },
          onTogglePointSharpSmooth = { lId, pId -> viewModel.togglePointSharpSmooth(lId, pId) },
          onInsertPointOnSegment = { lId, pos -> viewModel.insertPointOnLineAt(lId, pos) },
          onUpdateShapePreview = { viewModel.updateShapePreview(it) },
          onCommitShapePreview = { viewModel.commitShapePreview(it) },
          onMoveLayerBy = { lId, d -> viewModel.moveLayerBy(lId, d) },
          onEraseAt = { pos, pushUndo -> viewModel.eraseAt(pos, pushUndo) },
          onSetEraserTarget = { viewModel.setEraserTarget(it) },
          onSetEraserRadius = { viewModel.setEraserRadius(it) },
          onAddBone = { h, t -> viewModel.addBone(h, t) },
          onSelectBone = { viewModel.selectBone(it) },
          onPoseBoneToTarget = { bId, pos, transRoot -> viewModel.poseBoneToTarget(bId, pos, transRoot) },
          onSelectLayer = { viewModel.selectLayer(it) },
          onSelectReferencePhoto = { viewModel.selectReferencePhoto(it) },
          onMoveReferencePhotoBy = { viewModel.moveReferencePhotoBy(it) },
          onSetReferencePhotoScale = { viewModel.setReferencePhotoScale(it) },
          onSetReferencePhotoRotation = { viewModel.setReferencePhotoRotation(it) },
          onPickEyedropperAt = { viewModel.pickColorFromStage(it) },
          onPanBy = { viewModel.panBy(it) },
          onZoomBy = { viewModel.zoomBy(it) },
          modifier = Modifier.fillMaxSize(),
        )

        // Status toast banner
        androidx.compose.animation.AnimatedVisibility(
          visible = state.statusMessage != null,
          enter = fadeIn(),
          exit = fadeOut(),
          modifier = Modifier.align(Alignment.TopCenter).padding(top = 34.dp),
        ) {
          Text(
            text = state.statusMessage.orEmpty(),
            color = StudioTeal,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier =
              Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(StudioPanel.copy(alpha = 0.92f))
                .padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }

        // Collapsible "▲ Tools" Drawer (CLOSED by default)
        val selectedOpacity =
          state.selectedLayerId?.let { selId ->
            state.project.layers.find { it.id == selId }?.opacity
              ?: state.project.switchGroups
                .asSequence()
                .flatMap { it.variants.asSequence() }
                .flatMap { it.shapes.asSequence() }
                .find { it.id == selId }
                ?.opacity
          } ?: 1f

        ToolsDrawerOverlay(
          state = state,
          selectedLayerOpacity = selectedOpacity,
          onToggleDrawer = { viewModel.toggleToolsDrawer() },
          onSelectTool = { viewModel.selectTool(it) },
          onSetMode = { viewModel.setEditorMode(it) },
          onStrokeWidthChange = { viewModel.setStrokeWidth(it) },
          onLayerOpacityChange = { op ->
            state.selectedLayerId?.let { viewModel.setLayerOpacity(it, op) }
          },
          onOpenReferencePhoto = { viewModel.toggleReferencePhotoSheet(true) },
          modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
        )
      }

      RightControlRail(
        state = state,
        onPrimaryAdd = {
          if (state.editorMode == EditorMode.ANIMATE) {
            viewModel.addKeyframeAtCurrentTime()
          } else {
            viewModel.addEmptyVectorLayer()
          }
        },
        onDpadNudge = { dx, dy -> viewModel.nudgeSelection(dx, dy) },
        onCenterReset = { viewModel.resetCamera() },
        onZoomIn = { viewModel.zoomBy(1.2f) },
        onZoomOut = { viewModel.zoomBy(0.82f) },
        onToggleRecord = { viewModel.toggleRecording() },
      )
    }

    // 4. BOTTOM TIMELINE
    BottomTimeline(
      state = state,
      onTogglePlay = { viewModel.togglePlayback() },
      onPrevKeyframe = { viewModel.jumpPrevKeyframe() },
      onNextKeyframe = { viewModel.jumpNextKeyframe() },
      onAddKeyframe = { viewModel.addKeyframeAtCurrentTime() },
      onDeleteKeyframe = { viewModel.deleteKeyframeAtCurrentTime() },
      onExtendDuration = { viewModel.extendTimelineDuration() },
      onCycleSpeed = { viewModel.cyclePlaybackSpeed() },
      onToggleLoop = { viewModel.toggleLooping() },
      onToggleBoneTrack = { viewModel.toggleBoneTrackFilter() },
      onResetPlayback = { viewModel.resetPlayback() },
      onSeekTo = { viewModel.seekTo(it) },
    )
  }

  if (state.isSwitchLayerOpen) {
    SwitchLayerDialog(
      state = state,
      onDismiss = { viewModel.toggleSwitchLayerSheet(false) },
      onSelectLayer = { viewModel.selectLayer(it) },
      onToggleVisible = { viewModel.toggleLayerVisibility(it) },
      onToggleLock = { viewModel.toggleLayerLock(it) },
      onSetLayerOpacity = { id, op -> viewModel.setLayerOpacity(id, op) },
      onDeleteLayer = { viewModel.deleteLayer(it) },
      onAddLayer = { viewModel.addEmptyVectorLayer() },
      onSelectSwitchVariant = { gId, vId -> viewModel.selectSwitchVariant(gId, vId) },
      onSetSwitchOpacity = { gId, op -> viewModel.setSwitchGroupOpacity(gId, op) },
      onToggleSwitchVisible = { gId -> viewModel.toggleSwitchGroupVisibility(gId) },
      onToggleSwitchLock = { gId -> viewModel.toggleSwitchGroupLock(gId) },
      onDeleteSwitchGroup = { gId -> viewModel.deleteSwitchGroup(gId) },
      onAddSwitchGroup = { name -> viewModel.addCustomSwitchGroup(name) },
      onAddEyesPreset = { viewModel.addEyesSwitchPreset() },
      onAddMouthPreset = { viewModel.addMouthSwitchPreset() },
      onAddSwitchVariant = { gId, name -> viewModel.addCustomSwitchVariant(gId, name) },
      onRenameSwitchVariant = { gId, vId, name -> viewModel.renameSwitchVariant(gId, vId, name) },
      onDeleteSwitchVariant = { gId, vId -> viewModel.deleteSwitchVariant(gId, vId) },
      onAddShapeToSwitchVariant = { gId -> viewModel.addShapeToActiveVariant(gId) },
      onEditSwitchVectors = { gId -> viewModel.selectSwitchShapeForEditing(gId) },
      onToggleRefVisible = { viewModel.toggleReferencePhotoVisible() },
      onToggleRefLocked = { viewModel.toggleReferencePhotoLocked() },
      onClearRefPhoto = { viewModel.clearReferencePhoto() },
      onOpenRefPhoto = {
        viewModel.toggleSwitchLayerSheet(false)
        viewModel.toggleReferencePhotoSheet(true)
      },
      onExportZip = {
        val shareIntent = viewModel.exportProjectZipIntent()
        context.startActivity(android.content.Intent.createChooser(shareIntent, "Export MOTO 1 Project ZIP"))
      },
    )
  }

  if (state.isReferencePhotoSheetOpen) {
    ReferencePhotoDialog(
      state = state,
      onDismiss = { viewModel.toggleReferencePhotoSheet(false) },
      onPickPhoto = {
        photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
      },
      onToggleVisible = { viewModel.toggleReferencePhotoVisible() },
      onToggleLocked = { viewModel.toggleReferencePhotoLocked() },
      onOpacityChange = { viewModel.setReferencePhotoOpacity(it) },
      onScaleChange = { viewModel.setReferencePhotoScale(it) },
      onRotationChange = { viewModel.setReferencePhotoRotation(it) },
      onResetRefTransform = { viewModel.resetReferencePhotoTransform() },
      onClearPhoto = { viewModel.clearReferencePhoto() },
      onResetCamera = { viewModel.resetCamera() },
    )
  }

  if (state.isProjectSheetOpen) {
    ProjectManagerDialog(
      state = state,
      onDismiss = { viewModel.toggleProjectSheet(false) },
      onSaveCurrent = { viewModel.saveCurrentProject() },
      onExportMp4 = {
        viewModel.renderAndExportMp4 { shareIntent ->
          context.startActivity(android.content.Intent.createChooser(shareIntent, "Save / Share MOTO 1 MP4"))
        }
      },
      onExportZip = {
        val shareIntent = viewModel.exportProjectZipIntent()
        context.startActivity(android.content.Intent.createChooser(shareIntent, "Export MOTO 1 Project ZIP"))
      },
      onCreateNew = { viewModel.createNewProject() },
      onLoadProject = { viewModel.loadProject(it) },
      onDeleteProject = { viewModel.deleteSavedProject(it) },
    )
  }

  if (state.isRenameDialogOpen) {
    RenameProjectDialog(
      currentName = state.project.name,
      onDismiss = { viewModel.toggleRenameDialog(false) },
      onConfirm = { viewModel.renameProject(it) },
    )
  }

  if (state.isColorPickerOpen) {
    ColorPickerDialog(
      activeTarget = state.activeColorTarget,
      strokeColorArgb = state.strokeColorArgb,
      fillColorArgb = state.fillColorArgb,
      recentColors = state.recentColors,
      onSelectTarget = { viewModel.setColorTarget(it) },
      onActivateEyedropper = { viewModel.activateEyedropper() },
      onApplyColor = { argb ->
        viewModel.applyActiveColor(argb, recordRecent = true)
        viewModel.openColorPicker(false)
      },
      onDismiss = { viewModel.openColorPicker(false) },
    )
  }

  if (state.isRenderingMp4) {
    Mp4RenderProgressDialog(
      progress = state.mp4RenderProgress,
      onCancel = { viewModel.cancelMp4Render() },
    )
  }
}
