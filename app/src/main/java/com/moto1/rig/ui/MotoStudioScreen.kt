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
import com.moto1.rig.ui.components.AboutDialog
import com.moto1.rig.ui.components.AchievementsDialog
import com.moto1.rig.ui.components.BodyLibraryDialog
import com.moto1.rig.ui.components.BottomTimeline
import com.moto1.rig.ui.components.ColorPickerDialog
import com.moto1.rig.ui.components.ContextToolBar
import com.moto1.rig.ui.components.DailyChallengeDialog
import com.moto1.rig.ui.components.ExportHistoryDialog
import com.moto1.rig.ui.components.LeaderboardDialog
import com.moto1.rig.ui.components.LeftToolRail
import com.moto1.rig.ui.components.Mp4RenderProgressDialog
import com.moto1.rig.ui.components.ProfileDialog
import com.moto1.rig.ui.components.ProjectManagerDialog
import com.moto1.rig.ui.components.ReferencePhotoDialog
import com.moto1.rig.ui.components.RenameProjectDialog
import com.moto1.rig.ui.components.RightControlRail
import com.moto1.rig.ui.components.RigCanvas
import com.moto1.rig.ui.components.SettingsDialog
import com.moto1.rig.ui.components.SwitchLayerDialog
import com.moto1.rig.ui.components.ToolsDrawerOverlay
import com.moto1.rig.ui.components.TopStudioBar
import com.moto1.rig.ui.components.UpdateCheckDialog
import com.moto1.rig.ui.components.WhatsNewDialog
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

  val openSupportEmail: () -> Unit = {
    try {
      context.startActivity(viewModel.createSupportEmailIntent())
    } catch (_: Exception) {
      viewModel.showStatusMessage("No email app found on device")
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
        state.isReferencePhotoSheetOpen ||
        state.isLeaderboardOpen ||
        state.isBodyLibraryOpen ||
        state.isExportHistoryOpen ||
        state.isDailyChallengeOpen ||
        state.isAchievementsOpen ||
        state.isProfileOpen ||
        state.isSettingsOpen ||
        state.isAboutOpen ||
        state.isWhatsNewOpen ||
        state.isUpdateDialogOpen,
  ) {
    when {
      state.isColorPickerOpen -> viewModel.openColorPicker(false)
      state.isEyedropperActive -> viewModel.cancelEyedropper()
      state.isUpdateDialogOpen -> viewModel.toggleUpdateDialog(false)
      state.isWhatsNewOpen -> viewModel.toggleWhatsNew(false)
      state.isAboutOpen -> viewModel.toggleAbout(false)
      state.isSettingsOpen -> viewModel.toggleSettings(false)
      state.isProfileOpen -> viewModel.toggleProfile(false)
      state.isAchievementsOpen -> viewModel.toggleAchievements(false)
      state.isDailyChallengeOpen -> viewModel.toggleDailyChallenge(false)
      state.isExportHistoryOpen -> viewModel.toggleExportHistory(false)
      state.isBodyLibraryOpen -> viewModel.toggleBodyLibrary(false)
      state.isLeaderboardOpen -> viewModel.toggleLeaderboard(false)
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
        context.startActivity(android.content.Intent.createChooser(shareIntent, "Export Toonzity Project ZIP"))
      },
      onRenderMp4 = {
        viewModel.renderAndExportMp4 { shareIntent ->
          context.startActivity(android.content.Intent.createChooser(shareIntent, "Save / Share Toonzity MP4"))
        }
      },
      onNewProject = { viewModel.createNewProject() },
      onToggleMode = { viewModel.toggleRigAnimateMode() },
      onOpenReferencePhoto = { viewModel.toggleReferencePhotoSheet(true) },
      onOpenLeaderboard = { viewModel.toggleLeaderboard(true) },
      onOpenBodyLibrary = { viewModel.toggleBodyLibrary(true) },
      onOpenExportHistory = { viewModel.toggleExportHistory(true) },
      onOpenDailyChallenge = { viewModel.toggleDailyChallenge(true) },
      onOpenAchievements = { viewModel.toggleAchievements(true) },
      onOpenProfile = { viewModel.toggleProfile(true) },
      onOpenSettings = { viewModel.toggleSettings(true) },
      onOpenAbout = { viewModel.toggleAbout(true) },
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

    // 4. BOTTOM TIMELINE + VERSION STATUS BAR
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
      onOpenWhatsNew = { viewModel.toggleWhatsNew(true) },
      onCheckForUpdate = { viewModel.toggleUpdateDialog(true) },
    )
  }

  if (state.isSwitchLayerOpen) {
    SwitchLayerDialog(
      state = state,
      onDismiss = { viewModel.toggleSwitchLayerSheet(false) },
      onSelectLayer = { viewModel.selectLayer(it) },
      onToggleMultiSelectLayer = { viewModel.toggleMultiSelectLayer(it) },
      onGroupSelectedLayers = { name -> viewModel.groupSelectedLayers(name) },
      onToggleGroupExpanded = { viewModel.toggleLayerGroupExpanded(it) },
      onRenameGroup = { gId, name -> viewModel.renameLayerGroup(gId, name) },
      onToggleGroupVisible = { viewModel.toggleLayerGroupVisibility(it) },
      onToggleGroupLock = { viewModel.toggleLayerGroupLock(it) },
      onDuplicateGroup = { viewModel.duplicateLayerGroup(it) },
      onUngroupFolder = { viewModel.ungroupLayerFolder(it) },
      onDeleteGroup = { viewModel.deleteLayerGroup(it) },
      onAddNewLayerInGroup = { viewModel.addNewLayerInGroup(it) },
      onAddExistingLayerToGroup = { lId, gId -> viewModel.addExistingLayerToGroup(lId, gId) },
      onRemoveLayerFromGroup = { viewModel.removeLayerFromGroup(it) },
      onDuplicateLayer = { viewModel.duplicateLayer(it) },
      onBeginLayerDrag = { viewModel.pushUndoSnapshot() },
      onMoveLayerRow = { rowKey, up, pushUndo -> viewModel.moveLayerRowStep(rowKey, up, pushUndo) },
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
        context.startActivity(android.content.Intent.createChooser(shareIntent, "Export Toonzity Project ZIP"))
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
      onOpenBodyLibrary = { viewModel.toggleBodyLibrary(true) },
      onSaveCurrent = { viewModel.saveCurrentProject() },
      onExportMp4 = {
        viewModel.renderAndExportMp4 { shareIntent ->
          context.startActivity(android.content.Intent.createChooser(shareIntent, "Save / Share Toonzity MP4"))
        }
      },
      onExportZip = {
        val shareIntent = viewModel.exportProjectZipIntent()
        context.startActivity(android.content.Intent.createChooser(shareIntent, "Export Toonzity Project ZIP"))
      },
      onCreateNew = { viewModel.createNewProject() },
      onLoadProject = { viewModel.loadProject(it) },
      onDeleteProject = { viewModel.deleteSavedProject(it) },
    )
  }

  if (state.isBodyLibraryOpen) {
    BodyLibraryDialog(
      state = state,
      onSwitchToProjects = {
        viewModel.toggleBodyLibrary(false)
        viewModel.toggleProjectSheet(true)
      },
      onSelectPreset = { viewModel.selectBodyPreset(it) },
      onUpdateProportions = { viewModel.updateBodyProportions(it) },
      onApplyBody = { viewModel.applySelectedBody() },
      onSaveMyBody = { viewModel.saveMyBody(it) },
      onLoadSavedBody = { viewModel.loadSavedBody(it) },
      onDeleteSavedBody = { viewModel.deleteSavedBody(it) },
      onDismiss = { viewModel.toggleBodyLibrary(false) },
    )
  }

  if (state.isLeaderboardOpen) {
    LeaderboardDialog(
      state = state,
      onSelectFilter = { viewModel.setLeaderboardFilter(it) },
      onToggleLike = { viewModel.toggleLeaderboardLike(it) },
      onDismiss = { viewModel.toggleLeaderboard(false) },
    )
  }

  if (state.isExportHistoryOpen) {
    ExportHistoryDialog(
      state = state,
      onRedownload = { entry ->
        viewModel.redownloadExportItem(entry) { shareIntent ->
          context.startActivity(android.content.Intent.createChooser(shareIntent, "Save / Share Toonzity MP4"))
        }
      },
      onDeleteEntry = { viewModel.deleteExportItem(it) },
      onDismiss = { viewModel.toggleExportHistory(false) },
    )
  }

  if (state.isDailyChallengeOpen) {
    DailyChallengeDialog(
      state = state,
      onStartChallenge = { viewModel.startDailyChallenge() },
      onToggleCompleted = { viewModel.toggleDailyChallengeCompleted() },
      onDismiss = { viewModel.toggleDailyChallenge(false) },
    )
  }

  if (state.isAchievementsOpen) {
    AchievementsDialog(
      state = state,
      onDismiss = { viewModel.toggleAchievements(false) },
    )
  }

  if (state.isProfileOpen) {
    ProfileDialog(
      state = state,
      onSaveProfile = { name, avatarId, bio -> viewModel.updateProfile(name, avatarId, bio) },
      onDismiss = { viewModel.toggleProfile(false) },
    )
  }

  if (state.isSettingsOpen) {
    SettingsDialog(
      state = state,
      onUpdateSettings = { viewModel.updateSettings(it) },
      onContactSupport = openSupportEmail,
      onDismiss = { viewModel.toggleSettings(false) },
    )
  }

  if (state.isAboutOpen) {
    AboutDialog(
      isDarkMode = state.appSettings.isDarkMode,
      onOpenWhatsNew = {
        viewModel.toggleAbout(false)
        viewModel.toggleWhatsNew(true)
      },
      onContactSupport = openSupportEmail,
      onDismiss = { viewModel.toggleAbout(false) },
    )
  }

  if (state.isWhatsNewOpen) {
    WhatsNewDialog(
      isDarkMode = state.appSettings.isDarkMode,
      onDismiss = { viewModel.toggleWhatsNew(false) },
    )
  }

  if (state.isUpdateDialogOpen) {
    UpdateCheckDialog(
      isDarkMode = state.appSettings.isDarkMode,
      onDismiss = { viewModel.toggleUpdateDialog(false) },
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
