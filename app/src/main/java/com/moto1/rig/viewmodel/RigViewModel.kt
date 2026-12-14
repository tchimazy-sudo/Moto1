package com.moto1.rig.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import android.media.AudioManager
import android.media.ToneGenerator
import com.moto1.rig.engine.BodyPresetGenerator
import com.moto1.rig.engine.LayerOrderEngine
import com.moto1.rig.engine.LeaderboardSnapshot
import com.moto1.rig.engine.Mp4VideoExporter
import com.moto1.rig.engine.ProjectSerializer
import com.moto1.rig.engine.ReferencePhotoLoader
import com.moto1.rig.engine.SwitchPresets
import com.moto1.rig.engine.ToonziPureLogic
import com.moto1.rig.engine.ToonziStore
import com.moto1.rig.engine.VectorMath
import com.moto1.rig.model.AchievementStatus
import com.moto1.rig.model.ActiveTool
import com.moto1.rig.model.AppLanguage
import com.moto1.rig.model.AppSettings
import com.moto1.rig.model.BodyPresetType
import com.moto1.rig.model.BodyProportions
import com.moto1.rig.model.Bone
import com.moto1.rig.model.BonePose
import com.moto1.rig.model.ColorTarget
import com.moto1.rig.model.DailyChallengeInfo
import com.moto1.rig.model.EditorMode
import com.moto1.rig.model.EraserTarget
import com.moto1.rig.model.ExportHistoryEntry
import com.moto1.rig.model.Keyframe
import com.moto1.rig.model.LayerGroupFolder
import com.moto1.rig.model.LeaderboardFilter
import com.moto1.rig.model.PointMode
import com.moto1.rig.model.ProjectSnapshot
import com.moto1.rig.model.ResolvedBone
import com.moto1.rig.model.RigProject
import com.moto1.rig.model.SavedBodyTemplate
import com.moto1.rig.model.SavedProjectMeta
import com.moto1.rig.model.SwitchLayerGroup
import com.moto1.rig.model.SwitchVariant
import com.moto1.rig.model.UserProfile
import com.moto1.rig.model.Vec2
import com.moto1.rig.model.VectorPoint
import com.moto1.rig.model.VectorShapeLayer
import java.io.File
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ShapePreview(
  val tool: ActiveTool,
  val start: Vec2,
  val current: Vec2,
  val freehandPoints: List<Vec2> = emptyList(),
)

data class RigUiState(
  val project: RigProject,
  val editorMode: EditorMode = EditorMode.ANIMATE,
  val activeTool: ActiveTool = ActiveTool.SELECT,
  val selectedLayerId: String? = null,
  val multiSelectedLayerIds: Set<String> = emptySet(),
  val selectedSwitchGroupId: String? = null,
  val selectedPointId: String? = null,
  val selectedBoneId: String? = null,
  val activeDrawingLayerId: String? = null,
  val strokeColorArgb: Long = 0xFFD0D5DD,
  val strokeWidth: Float = 3f,
  val fillColorArgb: Long? = 0xFFFFFFFF,
  val activeColorTarget: ColorTarget = ColorTarget.STROKE,
  val isColorPickerOpen: Boolean = false,
  val isEyedropperActive: Boolean = false,
  val recentColors: List<Long> = listOf(0xFFFFFFFF, 0xFF00BFA5, 0xFFFACC15, 0xFF3B82F6, 0xFFEF4444, 0xFF1E293B),
  val eraserTarget: EraserTarget = EraserTarget.BOTH,
  val eraserRadius: Float = 32f,
  val showGrid: Boolean = true,
  val snapToGrid: Boolean = false,
  val showBones: Boolean = true,
  val showMeshLinks: Boolean = false,
  val showBeatMarkers: Boolean = false,
  val is3dDepthPreview: Boolean = false,
  val smoothWaveEasing: Boolean = true,
  val isToolsDrawerOpen: Boolean = false,
  val isSwitchLayerOpen: Boolean = false,
  val isProjectSheetOpen: Boolean = false,
  val isRenameDialogOpen: Boolean = false,
  val showBoneTrackOnly: Boolean = false,
  val currentTimeMs: Int = 0,
  val isPlaying: Boolean = false,
  val isLooping: Boolean = true,
  val playbackSpeed: Float = 1f,
  val isRecording: Boolean = false,
  val zoom: Float = 1f,
  val panOffset: Vec2 = Vec2.Zero,
  val canUndo: Boolean = false,
  val canRedo: Boolean = false,
  val liveBonePoses: Map<String, BonePose> = emptyMap(),
  val liveSwitchStates: Map<String, String> = emptyMap(),
  val shapePreview: ShapePreview? = null,
  val statusMessage: String? = null,
  val savedProjects: List<RigProject> = emptyList(),
  val savedProjectsMeta: List<SavedProjectMeta> = emptyList(),
  val referencePhotoBitmap: ImageBitmap? = null,
  val isReferencePhotoSheetOpen: Boolean = false,
  val isReferencePhotoSelected: Boolean = false,
  val isRenderingMp4: Boolean = false,
  val mp4RenderProgress: Float = 0f,
  val userProfile: UserProfile = UserProfile(),
  val appSettings: AppSettings = AppSettings(),
  val leaderboardFilter: LeaderboardFilter = LeaderboardFilter.TODAY,
  val leaderboardSnapshot: LeaderboardSnapshot =
    ToonziPureLogic.buildLeaderboard(LeaderboardFilter.TODAY, UserProfile(), emptyMap(), emptySet()),
  val selectedBodyPreset: BodyPresetType = BodyPresetType.HUMAN,
  val bodyProportions: BodyProportions = BodyProportions(),
  val savedBodies: List<SavedBodyTemplate> = emptyList(),
  val exportHistory: List<ExportHistoryEntry> = emptyList(),
  val dailyChallenge: DailyChallengeInfo =
    ToonziPureLogic.challengeForDate("2026-12-14", 348, emptySet()),
  val achievements: List<AchievementStatus> = emptyList(),
  val isLeaderboardOpen: Boolean = false,
  val isBodyLibraryOpen: Boolean = false,
  val isExportHistoryOpen: Boolean = false,
  val isDailyChallengeOpen: Boolean = false,
  val isAchievementsOpen: Boolean = false,
  val isSettingsOpen: Boolean = false,
  val isProfileOpen: Boolean = false,
  val isAboutOpen: Boolean = false,
  val isWhatsNewOpen: Boolean = false,
  val isUpdateDialogOpen: Boolean = false,
)

class RigViewModel(application: Application) : AndroidViewModel(application) {

  private val undoStack = ArrayDeque<ProjectSnapshot>()
  private val redoStack = ArrayDeque<ProjectSnapshot>()
  private var playbackJob: Job? = null
  private var mp4RenderJob: Job? = null

  private val _uiState = MutableStateFlow(createInitialState())
  val uiState: StateFlow<RigUiState> = _uiState.asStateFlow()

  init {
    viewModelScope.launch {
      while (true) {
        delay(35_000L)
        val s = _uiState.value
        if (s.appSettings.autoSaveEnabled && (s.project.layers.isNotEmpty() || s.project.bones.isNotEmpty() || s.project.keyframes.size > 1)) {
          ProjectSerializer.saveProjectLocally(getApplication(), s.project)
          refreshProjectsAndAchievements()
        }
      }
    }
  }

  private fun createInitialState(): RigUiState {
    val ctx = getApplication<Application>()
    val project = createStarterProject()
    val profile = ToonziStore.loadProfile(ctx)
    val settings = ToonziStore.loadSettings(ctx)
    val projectsMeta = ProjectSerializer.listSavedProjectsWithMeta(ctx)
    val bodies = ToonziStore.loadSavedBodies(ctx)
    val exports = ToonziStore.loadExportHistory(ctx)
    val challenge = ToonziStore.loadDailyChallenge(ctx)
    val likedIds = ToonziStore.loadLikedIds(ctx)
    val likeDeltas = ToonziStore.loadLikeDeltas(ctx)
    val effectiveProfile = profile.copy(totalAnimations = max(profile.totalAnimations, projectsMeta.size.coerceAtLeast(1)))
    val lb = ToonziPureLogic.buildLeaderboard(LeaderboardFilter.TODAY, effectiveProfile, likeDeltas, likedIds)
    val allTimeLb = ToonziPureLogic.buildLeaderboard(LeaderboardFilter.ALL_TIME, effectiveProfile, likeDeltas, likedIds)
    val bestRank = min(lb.myRank, allTimeLb.myRank)
    val achievements = ToonziStore.loadAchievements(ctx, effectiveProfile.totalAnimations, exports.size, bestRank)

    return RigUiState(
      project = project,
      editorMode = EditorMode.ANIMATE,
      activeTool = ActiveTool.SELECT,
      selectedLayerId = project.layers.firstOrNull()?.id,
      selectedBoneId = project.bones.firstOrNull()?.id,
      liveSwitchStates = project.switchGroups.associate { it.id to it.activeVariantId },
      savedProjects = projectsMeta.map { it.project },
      savedProjectsMeta = projectsMeta,
      userProfile = effectiveProfile,
      appSettings = settings,
      leaderboardSnapshot = lb,
      savedBodies = bodies,
      exportHistory = exports,
      dailyChallenge = challenge,
      achievements = achievements,
    )
  }

  private fun createStarterProject(name: String = "New character"): RigProject {
    val rootBone =
      Bone(
        id = "bone_root",
        name = "Root",
        parentId = null,
        restHead = Vec2(0f, 65f),
        length = 72f,
        restLocalAngleDeg = -90f,
        colorArgb = 0xFF00BFA5,
      )
    val headBone =
      Bone(
        id = "bone_top",
        name = "Upper",
        parentId = "bone_root",
        restHead = Vec2.Zero,
        length = 64f,
        restLocalAngleDeg = 0f,
        colorArgb = 0xFF38BDF8,
      )
    val starterBones = listOf(rootBone, headBone)
    val resolvedRest = VectorMath.resolveBones(starterBones)
    val ovalPoints = VectorMath.createSixPointOval(center = Vec2.Zero, rx = 135f, ry = 90f)
    val starterLayer =
      VectorMath.bindLayerToNearestBones(
        VectorShapeLayer(
          id = "layer_oval",
          name = "Body Oval",
          points = ovalPoints,
          isClosed = true,
          strokeColorArgb = 0xFFE2E8F0,
          strokeWidth = 3f,
          fillColorArgb = 0xFFFFFFFF,
          opacity = 1f,
          isVisible = true,
          isLocked = false,
        ),
        resolvedRest,
      )
    val switchGroups = SwitchPresets.createDefaultEyesAndMouth(resolvedRest)

    return RigProject(
      id = VectorMath.newId(),
      name = name,
      stageWidth = 640f,
      stageHeight = 480f,
      durationMs = 1000,
      layers = listOf(starterLayer),
      switchGroups = switchGroups,
      bones = starterBones,
      keyframes = listOf(Keyframe(timeMs = 0, switchStates = switchGroups.associate { it.id to it.activeVariantId })),
    )
  }

  // --- UNDO / REDO ---

  fun pushUndoSnapshot() {
    val s = _uiState.value
    val snap =
      ProjectSnapshot(
        layers = s.project.layers,
        layerGroups = s.project.layerGroups,
        switchGroups = s.project.switchGroups,
        bones = s.project.bones,
        keyframes = s.project.keyframes,
        selectedLayerId = s.selectedLayerId,
        selectedSwitchGroupId = s.selectedSwitchGroupId,
        selectedBoneId = s.selectedBoneId,
        selectedPointId = s.selectedPointId,
      )
    undoStack.addLast(snap)
    if (undoStack.size > 50) undoStack.removeFirst()
    redoStack.clear()
    _uiState.update { it.copy(canUndo = undoStack.isNotEmpty(), canRedo = false) }
  }

  fun undo() {
    if (undoStack.isEmpty()) return
    val s = _uiState.value
    redoStack.addLast(
      ProjectSnapshot(
        layers = s.project.layers,
        layerGroups = s.project.layerGroups,
        switchGroups = s.project.switchGroups,
        bones = s.project.bones,
        keyframes = s.project.keyframes,
        selectedLayerId = s.selectedLayerId,
        selectedSwitchGroupId = s.selectedSwitchGroupId,
        selectedBoneId = s.selectedBoneId,
        selectedPointId = s.selectedPointId,
      )
    )
    val prev = undoStack.removeLast()
    _uiState.update {
      it.copy(
        project =
          it.project.copy(
            layers = prev.layers,
            layerGroups = prev.layerGroups,
            switchGroups = prev.switchGroups,
            bones = prev.bones,
            keyframes = prev.keyframes,
          ),
        selectedLayerId = prev.selectedLayerId,
        selectedSwitchGroupId = prev.selectedSwitchGroupId,
        selectedBoneId = prev.selectedBoneId,
        selectedPointId = prev.selectedPointId,
        activeDrawingLayerId = null,
        canUndo = undoStack.isNotEmpty(),
        canRedo = redoStack.isNotEmpty(),
        liveBonePoses = VectorMath.interpolateBonePoses(prev.bones, prev.keyframes, it.currentTimeMs),
        liveSwitchStates = VectorMath.resolveSwitchVariantIds(prev.switchGroups, prev.keyframes, it.currentTimeMs),
      )
    }
  }

  fun redo() {
    if (redoStack.isEmpty()) return
    val s = _uiState.value
    undoStack.addLast(
      ProjectSnapshot(
        layers = s.project.layers,
        layerGroups = s.project.layerGroups,
        switchGroups = s.project.switchGroups,
        bones = s.project.bones,
        keyframes = s.project.keyframes,
        selectedLayerId = s.selectedLayerId,
        selectedSwitchGroupId = s.selectedSwitchGroupId,
        selectedBoneId = s.selectedBoneId,
        selectedPointId = s.selectedPointId,
      )
    )
    val next = redoStack.removeLast()
    _uiState.update {
      it.copy(
        project =
          it.project.copy(
            layers = next.layers,
            layerGroups = next.layerGroups,
            switchGroups = next.switchGroups,
            bones = next.bones,
            keyframes = next.keyframes,
          ),
        selectedLayerId = next.selectedLayerId,
        selectedSwitchGroupId = next.selectedSwitchGroupId,
        selectedBoneId = next.selectedBoneId,
        selectedPointId = next.selectedPointId,
        activeDrawingLayerId = null,
        canUndo = undoStack.isNotEmpty(),
        canRedo = redoStack.isNotEmpty(),
        liveBonePoses = VectorMath.interpolateBonePoses(next.bones, next.keyframes, it.currentTimeMs),
        liveSwitchStates = VectorMath.resolveSwitchVariantIds(next.switchGroups, next.keyframes, it.currentTimeMs),
      )
    }
  }

  // --- TOOLBAR & MODE ACTIONS ---

  fun selectTool(tool: ActiveTool) {
    _uiState.update { s ->
      val nextMode =
        when (tool) {
          ActiveTool.PEN,
          ActiveTool.LINE,
          ActiveTool.RECTANGLE,
          ActiveTool.ELLIPSE,
          ActiveTool.FREEHAND -> EditorMode.DRAW
          ActiveTool.BONE -> EditorMode.ANIMATE
          else -> s.editorMode
        }
      s.copy(
        activeTool = tool,
        editorMode = nextMode,
        isEyedropperActive = false,
        showBones = if (tool == ActiveTool.ERASER && s.eraserTarget == EraserTarget.BONES) true else s.showBones,
        activeDrawingLayerId = if (tool != ActiveTool.PEN) null else s.activeDrawingLayerId,
        isReferencePhotoSelected = if (tool == ActiveTool.SELECT) s.isReferencePhotoSelected else false,
      )
    }
  }

  fun toggleRigAnimateMode() {
    _uiState.update { s ->
      val nextMode = if (s.editorMode == EditorMode.ANIMATE) EditorMode.DRAW else EditorMode.ANIMATE
      val nextTool =
        if (nextMode == EditorMode.ANIMATE && s.activeTool !in listOf(ActiveTool.SELECT, ActiveTool.BONE, ActiveTool.MOVE, ActiveTool.ERASER)) {
          ActiveTool.SELECT
        } else {
          s.activeTool
        }
      s.copy(
        editorMode = nextMode,
        activeTool = nextTool,
        statusMessage = if (nextMode == EditorMode.ANIMATE) "Animate / Rig Mode" else "Draw / Vector Mode",
      )
    }
  }

  fun setEditorMode(mode: EditorMode) {
    _uiState.update { it.copy(editorMode = mode) }
  }

  fun toggleGrid() = _uiState.update { it.copy(showGrid = !it.showGrid) }

  fun toggleSnapToGrid() =
    _uiState.update {
      val next = !it.snapToGrid
      it.copy(snapToGrid = next, statusMessage = if (next) "Grid Snap ON" else "Grid Snap OFF")
    }

  fun toggleShowBones() = _uiState.update { it.copy(showBones = !it.showBones) }

  fun toggleMeshLinks() = _uiState.update { it.copy(showMeshLinks = !it.showMeshLinks) }

  fun toggleBeatMarkers() = _uiState.update { it.copy(showBeatMarkers = !it.showBeatMarkers) }

  fun toggle3dDepthPreview() = _uiState.update { it.copy(is3dDepthPreview = !it.is3dDepthPreview) }

  fun toggleWaveEasing() =
    _uiState.update {
      val next = !it.smoothWaveEasing
      it.copy(smoothWaveEasing = next, statusMessage = if (next) "Smooth Bezier Easing" else "Linear Easing")
    }

  fun toggleToolsDrawer() = _uiState.update { it.copy(isToolsDrawerOpen = !it.isToolsDrawerOpen) }

  fun toggleSwitchLayerSheet(open: Boolean? = null) =
    _uiState.update { it.copy(isSwitchLayerOpen = open ?: !it.isSwitchLayerOpen) }

  fun toggleProjectSheet(open: Boolean? = null) =
    _uiState.update {
      it.copy(
        isProjectSheetOpen = open ?: !it.isProjectSheetOpen,
        savedProjects = ProjectSerializer.listSavedProjects(getApplication()),
      )
    }

  fun toggleRenameDialog(open: Boolean) = _uiState.update { it.copy(isRenameDialogOpen = open) }

  fun renameProject(newName: String) {
    val clean = newName.trim().ifBlank { "New character" }
    _uiState.update { it.copy(project = it.project.copy(name = clean), isRenameDialogOpen = false) }
  }

  fun toggleBoneTrackFilter() = _uiState.update { it.copy(showBoneTrackOnly = !it.showBoneTrackOnly) }

  fun clearStatusMessage() = _uiState.update { it.copy(statusMessage = null) }

  fun confirmCurrentAction() {
    val s = _uiState.value
    if (s.activeDrawingLayerId != null) {
      finalizeActivePenPath(close = false)
    } else {
      _uiState.update {
        it.copy(
          selectedPointId = null,
          isToolsDrawerOpen = false,
          isSwitchLayerOpen = false,
          statusMessage = "Confirmed",
        )
      }
    }
  }

  // --- UNIFIED LAYER HELPERS (VECTOR + SWITCH SHAPES) ---

  private fun findLayerInProjectOrSwitches(s: RigUiState, layerId: String): VectorShapeLayer? {
    s.project.layers.find { it.id == layerId }?.let { return it }
    for (group in s.project.switchGroups) {
      for (variant in group.variants) {
        variant.shapes.find { it.id == layerId }?.let { return it }
      }
    }
    return null
  }

  private fun updateLayerInProjectOrSwitches(
    project: RigProject,
    layerId: String,
    transform: (VectorShapeLayer) -> VectorShapeLayer,
  ): RigProject {
    val updatedLayers =
      project.layers.map { if (it.id == layerId) transform(it) else it }
    val updatedGroups =
      project.switchGroups.map { group ->
        group.copy(
          variants =
            group.variants.map { variant ->
              variant.copy(
                shapes =
                  variant.shapes.map { shape ->
                    if (shape.id == layerId) transform(shape) else shape
                  }
              )
            }
        )
      }
    return project.copy(layers = updatedLayers, switchGroups = updatedGroups)
  }

  fun getSelectedLayer(): VectorShapeLayer? {
    val s = _uiState.value
    val id = s.selectedLayerId ?: return null
    return findLayerInProjectOrSwitches(s, id)
  }

  // --- STROKE / FILL / OPACITY / COLOR PICKER / EYEDROPPER ---

  fun toggleColorTarget() {
    _uiState.update {
      val next = if (it.activeColorTarget == ColorTarget.STROKE) ColorTarget.FILL else ColorTarget.STROKE
      it.copy(
        activeColorTarget = next,
        statusMessage = if (next == ColorTarget.STROKE) "Color target: Stroke" else "Color target: Fill",
      )
    }
  }

  fun setColorTarget(target: ColorTarget) {
    _uiState.update { it.copy(activeColorTarget = target) }
  }

  fun openColorPicker(open: Boolean = true) {
    _uiState.update {
      it.copy(
        isColorPickerOpen = open,
        isEyedropperActive = if (open) false else it.isEyedropperActive,
      )
    }
  }

  fun activateEyedropper() {
    _uiState.update {
      it.copy(
        isColorPickerOpen = false,
        isEyedropperActive = true,
        statusMessage = "Eyedropper: Tap canvas or photo to sample",
      )
    }
  }

  fun cancelEyedropper() {
    _uiState.update { it.copy(isEyedropperActive = false) }
  }

  private fun prependRecentColor(existing: List<Long>, argb: Long): List<Long> {
    return (listOf(argb) + existing.filterNot { it == argb }).take(10)
  }

  fun applyActiveColor(argb: Long?, recordRecent: Boolean = true) {
    val s = _uiState.value
    when (s.activeColorTarget) {
      ColorTarget.STROKE -> {
        val next = argb ?: 0xFFFFFFFF
        setStrokeColor(next)
        if (recordRecent) {
          _uiState.update { it.copy(recentColors = prependRecentColor(it.recentColors, next)) }
        }
      }
      ColorTarget.FILL -> {
        setFillColor(argb)
        if (argb != null && recordRecent) {
          _uiState.update { it.copy(recentColors = prependRecentColor(it.recentColors, argb)) }
        }
      }
    }
  }

  fun pickColorFromStage(stagePos: Vec2) {
    val s = _uiState.value
    val posedBones = getCurrentResolvedBones()
    var sampledColor: Long? = null

    val allVisibleShapes = mutableListOf<VectorShapeLayer>()
    s.project.layers.filter { it.isVisible }.forEach { allVisibleShapes.add(it) }
    s.project.switchGroups.filter { it.isVisible }.forEach { group ->
      val activeVarId = s.liveSwitchStates[group.id] ?: group.activeVariantId
      val variant = group.variants.find { it.id == activeVarId } ?: group.variants.firstOrNull()
      variant?.shapes?.filter { it.isVisible }?.forEach { allVisibleShapes.add(it) }
    }

    for (layer in allVisibleShapes.reversed()) {
      val posedPts = VectorMath.evaluatePosedPoints(layer, posedBones)
      if (posedPts.size >= 2) {
        val segHit = VectorMath.findClosestSegment(posedPts, layer.isClosed, stagePos)
        if (segHit != null && segHit.third <= (layer.strokeWidth * 0.6f + 10f / s.zoom)) {
          sampledColor = layer.strokeColorArgb
          break
        }
        val minX = posedPts.minOf { it.pos.x }
        val maxX = posedPts.maxOf { it.pos.x }
        val minY = posedPts.minOf { it.pos.y }
        val maxY = posedPts.maxOf { it.pos.y }
        if (layer.isClosed && layer.fillColorArgb != null && stagePos.x in minX..maxX && stagePos.y in minY..maxY) {
          sampledColor = layer.fillColorArgb
          break
        }
      }
    }

    if (sampledColor == null && s.referencePhotoBitmap != null && s.project.referencePhotoVisible) {
      val refImg = s.referencePhotoBitmap
      val fitScale = min(s.project.stageWidth / refImg.width.toFloat(), s.project.stageHeight / refImg.height.toFloat())
      val totalScale = fitScale * s.project.referencePhotoScale
      if (totalScale > 0.001f) {
        val local = (stagePos - s.project.referencePhotoOffset).rotateDeg(-s.project.referencePhotoRotationDeg)
        val px = (local.x / totalScale + refImg.width * 0.5f).roundToInt()
        val py = (local.y / totalScale + refImg.height * 0.5f).roundToInt()
        if (px in 0 until refImg.width && py in 0 until refImg.height) {
          val pixelInt = refImg.asAndroidBitmap().getPixel(px, py)
          if (android.graphics.Color.alpha(pixelInt) > 10) {
            sampledColor = (0xFF000000L or (pixelInt.toLong() and 0x00FFFFFFL))
          }
        }
      }
    }

    val finalColor = sampledColor ?: 0xFF131316L
    applyActiveColor(finalColor, recordRecent = true)
    _uiState.update {
      it.copy(
        isEyedropperActive = false,
        isColorPickerOpen = true,
        statusMessage = "Picked #${String.format("%06X", 0xFFFFFF and finalColor.toInt())}",
      )
    }
  }

  fun setStrokeColor(argb: Long) {
    val s = _uiState.value
    val selId = s.selectedLayerId
    if (selId != null) {
      pushUndoSnapshot()
      val updated =
        updateLayerInProjectOrSwitches(s.project, selId) { layer ->
          if (!layer.isLocked) layer.copy(strokeColorArgb = argb) else layer
        }
      _uiState.update { it.copy(strokeColorArgb = argb, project = updated) }
    } else {
      _uiState.update { it.copy(strokeColorArgb = argb) }
    }
  }

  fun setStrokeWidth(width: Float) {
    val clamped = width.coerceIn(1f, 20f)
    val s = _uiState.value
    val selId = s.selectedLayerId
    if (selId != null) {
      val updated =
        updateLayerInProjectOrSwitches(s.project, selId) { layer ->
          if (!layer.isLocked) layer.copy(strokeWidth = clamped) else layer
        }
      _uiState.update { it.copy(strokeWidth = clamped, project = updated) }
    } else {
      _uiState.update { it.copy(strokeWidth = clamped) }
    }
  }

  fun setFillColor(argb: Long?) {
    val s = _uiState.value
    val selId = s.selectedLayerId
    if (selId != null) {
      pushUndoSnapshot()
      val updated =
        updateLayerInProjectOrSwitches(s.project, selId) { layer ->
          if (!layer.isLocked) layer.copy(fillColorArgb = argb) else layer
        }
      _uiState.update { it.copy(fillColorArgb = argb, project = updated) }
    } else {
      _uiState.update { it.copy(fillColorArgb = argb) }
    }
  }

  fun setLayerOpacity(layerId: String, opacity: Float) {
    val clamped = opacity.coerceIn(0f, 1f)
    val s = _uiState.value
    val updated =
      updateLayerInProjectOrSwitches(s.project, layerId) { layer ->
        layer.copy(opacity = clamped)
      }
    _uiState.update { it.copy(project = updated) }
  }

  // --- ZOOM & PAN ---

  fun zoomBy(factor: Float) {
    _uiState.update { it.copy(zoom = (it.zoom * factor).coerceIn(0.35f, 4f)) }
  }

  fun panBy(delta: Vec2) {
    _uiState.update { it.copy(panOffset = it.panOffset + delta) }
  }

  fun resetCamera() {
    _uiState.update { it.copy(zoom = 1f, panOffset = Vec2.Zero, statusMessage = "View Centered") }
  }

  // --- SNAP HELPER ---

  private fun maybeSnap(pos: Vec2): Vec2 {
    if (!_uiState.value.snapToGrid) return pos
    val step = 20f
    return Vec2((pos.x / step).roundToInt() * step, (pos.y / step).roundToInt() * step)
  }

  // --- POSED BONES HELPER ---

  fun getCurrentResolvedBones(): Map<String, ResolvedBone> {
    val s = _uiState.value
    val poses =
      if (s.liveBonePoses.isNotEmpty()) s.liveBonePoses
      else VectorMath.interpolateBonePoses(s.project.bones, s.project.keyframes, s.currentTimeMs)
    return VectorMath.resolveBones(s.project.bones, poses)
  }

  // --- VECTOR PEN & POINT OPERATIONS ---

  fun addPenPointAt(stagePos: Vec2) {
    val s = _uiState.value
    val pos = maybeSnap(stagePos)
    val restBones = VectorMath.resolveBones(s.project.bones)
    val activeId = s.activeDrawingLayerId
    val existingLayer = activeId?.let { id -> s.project.layers.find { it.id == id } }

    if (existingLayer != null && !existingLayer.isLocked) {
      val firstPt = existingLayer.points.firstOrNull()
      if (firstPt != null && existingLayer.points.size >= 3 && firstPt.pos.distanceTo(pos) < 24f / s.zoom) {
        finalizeActivePenPath(close = true)
        return
      }
      pushUndoSnapshot()
      val newPtRaw = VectorPoint(id = VectorMath.newId(), pos = pos, mode = PointMode.SMOOTH)
      val newPt = VectorMath.bindPointToNearestBone(newPtRaw, restBones)
      val updatedPts = recomputeOpenEndHandles(existingLayer.points + newPt)
      val updatedLayers =
        s.project.layers.map { if (it.id == existingLayer.id) it.copy(points = updatedPts) else it }
      _uiState.update {
        it.copy(
          project = it.project.copy(layers = updatedLayers),
          selectedLayerId = existingLayer.id,
          selectedPointId = newPt.id,
        )
      }
    } else {
      pushUndoSnapshot()
      val newLayerId = VectorMath.newId()
      val firstPtRaw = VectorPoint(id = VectorMath.newId(), pos = pos, mode = PointMode.SHARP)
      val firstPt = VectorMath.bindPointToNearestBone(firstPtRaw, restBones)
      val layer =
        VectorShapeLayer(
          id = newLayerId,
          name = "Vector ${s.project.layers.size + 1}",
          points = listOf(firstPt),
          isClosed = false,
          strokeColorArgb = s.strokeColorArgb,
          strokeWidth = s.strokeWidth,
          fillColorArgb = s.fillColorArgb,
        )
      _uiState.update {
        it.copy(
          project = it.project.copy(layers = it.project.layers + layer),
          activeDrawingLayerId = newLayerId,
          selectedLayerId = newLayerId,
          selectedPointId = firstPt.id,
        )
      }
    }
  }

  private fun recomputeOpenEndHandles(points: List<VectorPoint>): List<VectorPoint> {
    if (points.size < 2) return points
    return points.mapIndexed { idx, pt ->
      if (pt.mode == PointMode.SMOOTH) {
        val prev = points.getOrNull(idx - 1)?.pos
        val next = points.getOrNull(idx + 1)?.pos
        val (hIn, hOut) = VectorMath.computeSmoothHandles(prev, pt.pos, next)
        pt.copy(handleIn = hIn, handleOut = hOut)
      } else pt
    }
  }

  fun finalizeActivePenPath(close: Boolean) {
    val s = _uiState.value
    val activeId = s.activeDrawingLayerId ?: return
    val layer = s.project.layers.find { it.id == activeId } ?: return
    pushUndoSnapshot()
    val restBones = VectorMath.resolveBones(s.project.bones)
    val bound =
      VectorMath.bindLayerToNearestBones(
        layer.copy(isClosed = close && layer.points.size >= 3),
        restBones,
      )
    val updatedLayers = s.project.layers.map { if (it.id == activeId) bound else it }
    _uiState.update {
      it.copy(
        project = it.project.copy(layers = updatedLayers),
        activeDrawingLayerId = null,
        statusMessage = if (close) "Shape closed" else "Path completed",
      )
    }
  }

  fun selectPoint(layerId: String, pointId: String?) {
    _uiState.update { it.copy(selectedLayerId = layerId, selectedPointId = pointId, isReferencePhotoSelected = false) }
  }

  fun movePointTo(layerId: String, pointId: String, newPosStage: Vec2) {
    val s = _uiState.value
    val snapped = maybeSnap(newPosStage)
    val restBones = VectorMath.resolveBones(s.project.bones)
    val posedBones = getCurrentResolvedBones()

    val updatedProject =
      updateLayerInProjectOrSwitches(s.project, layerId) { layer ->
        if (layer.isLocked) layer
        else {
          val updatedPts =
            layer.points.map { pt ->
              if (pt.id != pointId) pt
              else {
                val boundId = pt.boundBoneId
                val posedBone = boundId?.let { posedBones[it] }
                val restBone = boundId?.let { restBones[it] }
                val newRestPos =
                  if (posedBone != null && restBone != null) {
                    val localInPosed = (snapped - posedBone.worldHead).rotateDeg(-posedBone.worldAngleDeg)
                    restBone.worldHead + localInPosed.rotateDeg(restBone.worldAngleDeg)
                  } else snapped
                val moved = pt.copy(pos = newRestPos)
                if (restBone != null) VectorMath.computePointLocalBinding(moved, restBone) else moved
              }
            }
          layer.copy(points = updatedPts)
        }
      }
    _uiState.update { it.copy(project = updatedProject) }
  }

  fun moveBezierHandle(layerId: String, pointId: String, isHandleIn: Boolean, newHandleWorldPos: Vec2) {
    val s = _uiState.value
    val restBones = VectorMath.resolveBones(s.project.bones)
    val posedBones = getCurrentResolvedBones()

    val updatedProject =
      updateLayerInProjectOrSwitches(s.project, layerId) { layer ->
        if (layer.isLocked) layer
        else {
          val pts =
            layer.points.map { pt ->
              if (pt.id != pointId) pt
              else {
                val boundId = pt.boundBoneId
                val posedBone = boundId?.let { posedBones[it] }
                val restBone = boundId?.let { restBones[it] }
                val posedPointPos =
                  if (posedBone != null && pt.localPosInBone != null) {
                    posedBone.worldHead + pt.localPosInBone.rotateDeg(posedBone.worldAngleDeg)
                  } else pt.pos
                val posedDelta = newHandleWorldPos - posedPointPos
                val restDelta =
                  if (posedBone != null && restBone != null) {
                    posedDelta.rotateDeg(-posedBone.worldAngleDeg + restBone.worldAngleDeg)
                  } else posedDelta

                val updatedPt =
                  if (pt.mode == PointMode.SMOOTH) {
                    if (isHandleIn) {
                      pt.copy(handleIn = restDelta, handleOut = restDelta * -1f)
                    } else {
                      pt.copy(handleOut = restDelta, handleIn = restDelta * -1f)
                    }
                  } else {
                    if (isHandleIn) pt.copy(handleIn = restDelta) else pt.copy(handleOut = restDelta)
                  }
                if (restBone != null) VectorMath.computePointLocalBinding(updatedPt, restBone) else updatedPt
              }
            }
          layer.copy(points = pts)
        }
      }
    _uiState.update { it.copy(project = updatedProject) }
  }

  fun togglePointSharpSmooth(layerId: String, pointId: String) {
    val s = _uiState.value
    val layer = findLayerInProjectOrSwitches(s, layerId) ?: return
    if (layer.isLocked) return
    pushUndoSnapshot()
    val restBones = VectorMath.resolveBones(s.project.bones)
    val idx = layer.points.indexOfFirst { it.id == pointId }
    if (idx < 0) return

    val pt = layer.points[idx]
    val nextMode = if (pt.mode == PointMode.SMOOTH) PointMode.SHARP else PointMode.SMOOTH
    val updatedPt =
      if (nextMode == PointMode.SHARP) {
        pt.copy(mode = PointMode.SHARP, handleIn = Vec2.Zero, handleOut = Vec2.Zero)
      } else {
        val prev =
          if (idx > 0) layer.points[idx - 1].pos
          else if (layer.isClosed && layer.points.size > 1) layer.points.last().pos
          else null
        val next =
          if (idx < layer.points.lastIndex) layer.points[idx + 1].pos
          else if (layer.isClosed && layer.points.size > 1) layer.points.first().pos
          else null
        val (hIn, hOut) = VectorMath.computeSmoothHandles(prev, pt.pos, next)
        pt.copy(mode = PointMode.SMOOTH, handleIn = hIn, handleOut = hOut)
      }
    val rebound = updatedPt.boundBoneId?.let { bId -> restBones[bId]?.let { VectorMath.computePointLocalBinding(updatedPt, it) } } ?: updatedPt
    val newPoints = layer.points.toMutableList().apply { set(idx, rebound) }
    val updatedProject = updateLayerInProjectOrSwitches(s.project, layerId) { it.copy(points = newPoints) }
    _uiState.update {
      it.copy(
        project = updatedProject,
        selectedLayerId = layerId,
        selectedPointId = pointId,
        statusMessage = if (nextMode == PointMode.SMOOTH) "Point: Smooth Bezier" else "Point: Sharp Corner",
      )
    }
  }

  fun insertPointOnLineAt(layerId: String, stagePos: Vec2): Boolean {
    val s = _uiState.value
    val layer = findLayerInProjectOrSwitches(s, layerId) ?: return false
    if (layer.isLocked || layer.points.size < 2) return false
    val posedBones = getCurrentResolvedBones()
    val posedPts = VectorMath.evaluatePosedPoints(layer, posedBones)
    val hit = VectorMath.findClosestSegment(posedPts, layer.isClosed, stagePos) ?: return false
    if (hit.third > 26f / s.zoom) return false

    pushUndoSnapshot()
    val (newRestPts, newPointId) = VectorMath.splitSegmentAt(layer.points, layer.isClosed, hit.first, hit.second)
    val restBones = VectorMath.resolveBones(s.project.bones)
    val reboundPts =
      newRestPts.map { pt ->
        if (pt.id == newPointId) VectorMath.bindPointToNearestBone(pt, restBones) else pt
      }
    val updatedProject = updateLayerInProjectOrSwitches(s.project, layerId) { it.copy(points = reboundPts) }
    _uiState.update {
      it.copy(
        project = updatedProject,
        selectedLayerId = layerId,
        selectedPointId = newPointId,
        statusMessage = "Point added on segment",
      )
    }
    return true
  }

  // --- SHAPE CREATION (LINE / RECTANGLE / ELLIPSE / FREEHAND) ---

  fun updateShapePreview(preview: ShapePreview?) {
    _uiState.update { it.copy(shapePreview = preview) }
  }

  fun commitShapePreview(preview: ShapePreview) {
    val s = _uiState.value
    val pts =
      when (preview.tool) {
        ActiveTool.LINE -> {
          if (preview.start.distanceTo(preview.current) < 8f) return
          VectorMath.createLinePoints(maybeSnap(preview.start), maybeSnap(preview.current))
        }
        ActiveTool.RECTANGLE -> {
          if (preview.start.distanceTo(preview.current) < 8f) return
          VectorMath.createRectanglePoints(maybeSnap(preview.start), maybeSnap(preview.current))
        }
        ActiveTool.ELLIPSE -> {
          if (preview.start.distanceTo(preview.current) < 8f) return
          VectorMath.createEllipsePoints(maybeSnap(preview.start), maybeSnap(preview.current))
        }
        ActiveTool.FREEHAND -> {
          if (preview.freehandPoints.size < 2) return
          VectorMath.simplifyFreehandToVector(preview.freehandPoints, epsilon = 10f / s.zoom)
        }
        else -> return
      }

    pushUndoSnapshot()
    val restBones = VectorMath.resolveBones(s.project.bones)
    val label =
      when (preview.tool) {
        ActiveTool.LINE -> "Line"
        ActiveTool.RECTANGLE -> "Rectangle"
        ActiveTool.ELLIPSE -> "Ellipse"
        ActiveTool.FREEHAND -> "Freehand"
        else -> "Shape"
      }
    val isClosed = preview.tool == ActiveTool.RECTANGLE || preview.tool == ActiveTool.ELLIPSE
    val newLayer =
      VectorMath.bindLayerToNearestBones(
        VectorShapeLayer(
          id = VectorMath.newId(),
          name = "$label ${s.project.layers.size + 1}",
          points = pts,
          isClosed = isClosed,
          strokeColorArgb = s.strokeColorArgb,
          strokeWidth = s.strokeWidth,
          fillColorArgb = if (preview.tool == ActiveTool.LINE || preview.tool == ActiveTool.FREEHAND) null else s.fillColorArgb,
        ),
        restBones,
      )
    _uiState.update {
      it.copy(
        project = it.project.copy(layers = it.project.layers + newLayer),
        selectedLayerId = newLayer.id,
        selectedPointId = newLayer.points.firstOrNull()?.id,
        shapePreview = null,
      )
    }
  }

  fun moveLayerBy(layerId: String, deltaStage: Vec2) {
    val s = _uiState.value
    val restBones = VectorMath.resolveBones(s.project.bones)
    val updatedProject =
      updateLayerInProjectOrSwitches(s.project, layerId) { layer ->
        if (layer.isLocked) layer
        else {
          val movedPts =
            layer.points.map { pt ->
              val moved = pt.copy(pos = pt.pos + deltaStage)
              val rb = pt.boundBoneId?.let { restBones[it] }
              if (rb != null) VectorMath.computePointLocalBinding(moved, rb) else moved
            }
          layer.copy(points = movedPts)
        }
      }
    _uiState.update { it.copy(project = updatedProject) }
  }

  // --- ERASER (DRAWING + BONES) ---

  fun setEraserTarget(target: EraserTarget) {
    _uiState.update {
      it.copy(
        eraserTarget = target,
        showBones = if (target == EraserTarget.BONES) true else it.showBones,
        statusMessage =
          when (target) {
            EraserTarget.BOTH -> "Eraser: Drawing + Bones"
            EraserTarget.DRAWING -> "Eraser: Drawing Only"
            EraserTarget.BONES -> "Eraser: Bones Only"
          },
      )
    }
  }

  fun setEraserRadius(radius: Float) {
    _uiState.update { it.copy(eraserRadius = radius.coerceIn(14f, 72f)) }
  }

  fun eraseAt(stagePos: Vec2, pushUndo: Boolean = true) {
    val s = _uiState.value
    val posedBones = getCurrentResolvedBones()
    val hitRadius = s.eraserRadius / s.zoom

    val allowBones = s.eraserTarget != EraserTarget.DRAWING && (s.showBones || s.eraserTarget == EraserTarget.BONES)
    val allowDrawing = s.eraserTarget != EraserTarget.BONES

    // 1. Find closest Bone hit
    var bestBone: ResolvedBone? = null
    var bestBoneDist = Float.MAX_VALUE
    if (allowBones) {
      for (rb in posedBones.values) {
        val d = VectorMath.perpendicularDistance(stagePos, rb.worldHead, rb.worldTail)
        if (d <= hitRadius && d < bestBoneDist) {
          bestBoneDist = d
          bestBone = rb
        }
      }
    }

    // 2. Find closest Vector Drawing hit (Switch layers + regular layers)
    data class SwitchVectorHit(
      val groupId: String,
      val variantId: String,
      val shapeId: String,
      val hit: VectorMath.VectorEraseHit,
    )
    data class LayerVectorHit(
      val layerId: String,
      val hit: VectorMath.VectorEraseHit,
    )

    var bestSwitchHit: SwitchVectorHit? = null
    var bestLayerHit: LayerVectorHit? = null
    var bestDrawingDist = Float.MAX_VALUE

    if (allowDrawing) {
      for (group in s.project.switchGroups.reversed()) {
        if (!group.isVisible || group.isLocked) continue
        val activeVarId = s.liveSwitchStates[group.id] ?: group.activeVariantId
        val variant = group.variants.find { it.id == activeVarId } ?: continue
        for (shape in variant.shapes.reversed()) {
          if (!shape.isVisible || shape.isLocked) continue
          val posedPts = VectorMath.evaluatePosedPoints(shape, posedBones)
          val hit = VectorMath.eraseVectorShapeAt(shape, posedPts, stagePos, hitRadius) ?: continue
          if (hit.distance < bestDrawingDist) {
            bestDrawingDist = hit.distance
            bestSwitchHit = SwitchVectorHit(group.id, variant.id, shape.id, hit)
            bestLayerHit = null
          }
        }
      }

      val groupsById = s.project.layerGroups.associateBy { it.id }
      for (layer in s.project.layers.reversed()) {
        if (!LayerOrderEngine.isLayerEffectivelyVisible(layer, groupsById) ||
          LayerOrderEngine.isLayerEffectivelyLocked(layer, groupsById)
        ) {
          continue
        }
        val posedPts = VectorMath.evaluatePosedPoints(layer, posedBones)
        val hit = VectorMath.eraseVectorShapeAt(layer, posedPts, stagePos, hitRadius) ?: continue
        if (hit.distance < bestDrawingDist) {
          bestDrawingDist = hit.distance
          bestLayerHit = LayerVectorHit(layer.id, hit)
          bestSwitchHit = null
        }
      }
    }

    // 3. Pick winner based on EraserTarget and geometric proximity
    val shouldEraseBone =
      when (s.eraserTarget) {
        EraserTarget.BONES -> bestBone != null
        EraserTarget.DRAWING -> false
        EraserTarget.BOTH -> bestBone != null && bestBoneDist <= bestDrawingDist
      }

    if (shouldEraseBone && bestBone != null) {
      deleteBone(bestBone.bone.id, pushUndo = pushUndo)
      return
    }

    bestSwitchHit?.let { sw ->
      if (pushUndo) pushUndoSnapshot()
      val updatedGroups =
        s.project.switchGroups.map { g ->
          if (g.id != sw.groupId) g
          else g.copy(
            variants =
              g.variants.map { v ->
                if (v.id != sw.variantId) v
                else v.copy(
                  shapes =
                    v.shapes.flatMap { sh ->
                      if (sh.id == sw.shapeId) sw.hit.replacementLayers else listOf(sh)
                    }
                )
              }
          )
        }
      _uiState.update {
        it.copy(
          project = it.project.copy(switchGroups = updatedGroups),
          selectedPointId = null,
        )
      }
      return
    }

    bestLayerHit?.let { lh ->
      if (pushUndo) pushUndoSnapshot()
      val updatedLayers =
        s.project.layers.flatMap { layer ->
          if (layer.id == lh.layerId) lh.hit.replacementLayers else listOf(layer)
        }
      _uiState.update {
        it.copy(
          project = it.project.copy(layers = updatedLayers),
          selectedPointId = null,
          selectedLayerId =
            if (updatedLayers.any { l -> l.id == it.selectedLayerId }) it.selectedLayerId
            else updatedLayers.lastOrNull()?.id,
        )
      }
    }
  }

  // --- BONES & BINDING ---

  fun addBone(headStage: Vec2, tailStage: Vec2) {
    val len = headStage.distanceTo(tailStage)
    if (len < 16f) return
    val s = _uiState.value
    pushUndoSnapshot()

    val resolved = VectorMath.resolveBones(s.project.bones)
    // Auto-parent if starting near an existing bone's tail
    val parentBone =
      resolved.values.minByOrNull { it.worldTail.distanceTo(headStage) }?.takeIf {
        it.worldTail.distanceTo(headStage) < 30f / s.zoom
      }
    val worldAngle = (tailStage - headStage).angleDeg()
    val restHead =
      if (parentBone != null) Vec2.Zero else headStage
    val localAngle =
      if (parentBone != null) worldAngle - parentBone.worldAngleDeg else worldAngle

    val boneColors = listOf(0xFF00BFA5, 0xFF38BDF8, 0xFFFACC15, 0xFFA78BFA)
    val newBone =
      Bone(
        id = VectorMath.newId(),
        name = "Bone ${s.project.bones.size + 1}",
        parentId = parentBone?.bone?.id,
        restHead = restHead,
        length = len,
        restLocalAngleDeg = localAngle,
        colorArgb = boneColors[s.project.bones.size % boneColors.size],
      )
    val newBones = s.project.bones + newBone
    val newRest = VectorMath.resolveBones(newBones)
    // Auto-bind unbound or all layers? Keep existing bindings and bind any unbound points
    val updatedLayers =
      s.project.layers.map { layer ->
        val pts =
          layer.points.map { pt ->
            if (pt.boundBoneId == null) VectorMath.bindPointToNearestBone(pt, newRest) else pt
          }
        layer.copy(points = pts)
      }

    _uiState.update {
      it.copy(
        project = it.project.copy(bones = newBones, layers = updatedLayers),
        selectedBoneId = newBone.id,
        showBones = true,
        statusMessage = "Added ${newBone.name}",
      )
    }
  }

  fun selectBone(boneId: String?) {
    _uiState.update { it.copy(selectedBoneId = boneId, isReferencePhotoSelected = false) }
  }

  fun poseBoneToTarget(boneId: String, dragWorldPos: Vec2, translateRoot: Boolean = false) {
    val s = _uiState.value
    val bone = s.project.bones.find { it.id == boneId } ?: return
    val currentPoses =
      if (s.liveBonePoses.isNotEmpty()) s.liveBonePoses.toMutableMap()
      else VectorMath.interpolateBonePoses(s.project.bones, s.project.keyframes, s.currentTimeMs).toMutableMap()

    val resolved = VectorMath.resolveBones(s.project.bones, currentPoses)
    val rb = resolved[boneId] ?: return

    val updatedPose =
      if (translateRoot && bone.parentId == null) {
        val prevPose = currentPoses[boneId] ?: BonePose(boneId)
        val delta = dragWorldPos - rb.worldHead
        prevPose.copy(offset = prevPose.offset + delta)
      } else {
        val parentAngle = bone.parentId?.let { resolved[it]?.worldAngleDeg } ?: 0f
        val targetWorldAngle = (dragWorldPos - rb.worldHead).angleDeg()
        val deltaAngle = targetWorldAngle - parentAngle - bone.restLocalAngleDeg
        val prevPose = currentPoses[boneId] ?: BonePose(boneId)
        prevPose.copy(angleDeltaDeg = deltaAngle)
      }

    currentPoses[boneId] = updatedPose
    applyPoseMap(currentPoses)
  }

  fun nudgeBone(boneId: String, angleStepDeg: Float, offsetDelta: Vec2 = Vec2.Zero) {
    val s = _uiState.value
    val currentPoses =
      if (s.liveBonePoses.isNotEmpty()) s.liveBonePoses.toMutableMap()
      else VectorMath.interpolateBonePoses(s.project.bones, s.project.keyframes, s.currentTimeMs).toMutableMap()
    val prev = currentPoses[boneId] ?: BonePose(boneId)
    currentPoses[boneId] =
      prev.copy(
        offset = prev.offset + offsetDelta,
        angleDeltaDeg = prev.angleDeltaDeg + angleStepDeg,
      )
    applyPoseMap(currentPoses)
  }

  private fun applyPoseMap(poses: Map<String, BonePose>) {
    val s = _uiState.value
    if (s.isRecording || s.project.keyframes.any { it.timeMs == s.currentTimeMs }) {
      val updatedKfs = upsertKeyframe(s.project.keyframes, s.currentTimeMs, poses)
      _uiState.update {
        it.copy(
          project = it.project.copy(keyframes = updatedKfs),
          liveBonePoses = poses,
        )
      }
    } else {
      _uiState.update { it.copy(liveBonePoses = poses) }
    }
  }

  fun bindSelectedToNearestBones() {
    val s = _uiState.value
    if (s.project.bones.isEmpty()) {
      _uiState.update { it.copy(statusMessage = "Add a bone first to bind vectors") }
      return
    }
    pushUndoSnapshot()
    val restBones = VectorMath.resolveBones(s.project.bones)
    val targetId = s.selectedLayerId
    val updatedLayers =
      s.project.layers.map { layer ->
        if (targetId == null || layer.id == targetId) {
          VectorMath.bindLayerToNearestBones(layer, restBones)
        } else layer
      }
    val updatedGroups =
      s.project.switchGroups.map { group ->
        group.copy(
          variants =
            group.variants.map { variant ->
              variant.copy(
                shapes =
                  variant.shapes.map { shape ->
                    if (targetId == null || shape.id == targetId) {
                      VectorMath.bindLayerToNearestBones(shape, restBones)
                    } else shape
                  }
              )
            }
        )
      }
    _uiState.update {
      it.copy(
        project = it.project.copy(layers = updatedLayers, switchGroups = updatedGroups),
        showMeshLinks = true,
        statusMessage = "Bound vector points to nearest bones",
      )
    }
  }

  fun deleteBone(boneId: String, pushUndo: Boolean = true) {
    val s = _uiState.value
    if (pushUndo) pushUndoSnapshot()
    val restResolved = VectorMath.resolveBones(s.project.bones)
    val remainingBones =
      s.project.bones
        .filterNot { it.id == boneId }
        .map { bone ->
          if (bone.parentId == boneId) {
            val resolved = restResolved[bone.id]
            if (resolved != null) {
              bone.copy(
                parentId = null,
                restHead = resolved.worldHead,
                restLocalAngleDeg = resolved.worldAngleDeg,
              )
            } else {
              bone.copy(parentId = null)
            }
          } else bone
        }
    fun unbind(layer: VectorShapeLayer): VectorShapeLayer =
      layer.copy(
        points =
          layer.points.map { pt ->
            if (pt.boundBoneId == boneId) {
              pt.copy(boundBoneId = null, localPosInBone = null, localHandleInBone = null, localHandleOutBone = null)
            } else pt
          }
      )
    val updatedLayers = s.project.layers.map { unbind(it) }
    val updatedGroups =
      s.project.switchGroups.map { g ->
        g.copy(variants = g.variants.map { v -> v.copy(shapes = v.shapes.map { unbind(it) }) })
      }
    val updatedKeyframes =
      s.project.keyframes.map { kf ->
        if (kf.bonePoses.containsKey(boneId)) kf.copy(bonePoses = kf.bonePoses - boneId) else kf
      }
    val updatedLivePoses = s.liveBonePoses - boneId
    _uiState.update {
      it.copy(
        project =
          it.project.copy(
            bones = remainingBones,
            layers = updatedLayers,
            switchGroups = updatedGroups,
            keyframes = updatedKeyframes,
          ),
        liveBonePoses = updatedLivePoses,
        selectedBoneId =
          if (it.selectedBoneId == boneId) remainingBones.firstOrNull()?.id else it.selectedBoneId,
      )
    }
  }

  // --- VECTOR LAYERS & SWITCH LAYERS (EYES / MOUTH / CUSTOM) ---

  fun selectLayer(layerId: String) {
    val s = _uiState.value
    val layer = findLayerInProjectOrSwitches(s, layerId) ?: return
    val owningGroup =
      s.project.switchGroups.firstOrNull { g ->
        g.variants.any { v -> v.shapes.any { it.id == layerId } }
      }
    _uiState.update {
      it.copy(
        selectedLayerId = layerId,
        selectedSwitchGroupId = owningGroup?.id,
        selectedPointId = null,
        isReferencePhotoSelected = false,
        strokeColorArgb = layer.strokeColorArgb,
        strokeWidth = layer.strokeWidth,
        fillColorArgb = layer.fillColorArgb,
      )
    }
  }

  fun toggleLayerVisibility(layerId: String) {
    pushUndoSnapshot()
    _uiState.update { s ->
      val updated = s.project.layers.map { if (it.id == layerId) it.copy(isVisible = !it.isVisible) else it }
      s.copy(project = s.project.copy(layers = updated))
    }
  }

  fun toggleLayerLock(layerId: String) {
    pushUndoSnapshot()
    _uiState.update { s ->
      val updated = s.project.layers.map { if (it.id == layerId) it.copy(isLocked = !it.isLocked) else it }
      s.copy(project = s.project.copy(layers = updated))
    }
  }

  fun deleteLayer(layerId: String) {
    pushUndoSnapshot()
    _uiState.update { s ->
      val updated = s.project.layers.filterNot { it.id == layerId }
      val nextSel = if (s.selectedLayerId == layerId) updated.lastOrNull()?.id else s.selectedLayerId
      s.copy(
        project = s.project.copy(layers = updated),
        selectedLayerId = nextSel,
        selectedPointId = null,
      )
    }
  }

  fun addEmptyVectorLayer() {
    val s = _uiState.value
    pushUndoSnapshot()
    val oval = VectorMath.createSixPointOval(center = Vec2(0f, 0f), rx = 75f, ry = 55f)
    val restBones = VectorMath.resolveBones(s.project.bones)
    val newLayer =
      VectorMath.bindLayerToNearestBones(
        VectorShapeLayer(
          id = VectorMath.newId(),
          name = "Layer ${s.project.layers.size + 1}",
          points = oval,
          isClosed = true,
          strokeColorArgb = s.strokeColorArgb,
          strokeWidth = s.strokeWidth,
          fillColorArgb = s.fillColorArgb,
        ),
        restBones,
      )
    _uiState.update {
      it.copy(
        project = it.project.copy(layers = it.project.layers + newLayer),
        selectedLayerId = newLayer.id,
        selectedSwitchGroupId = null,
        selectedPointId = null,
      )
    }
  }

  // --- LAYER GROUPING & REORDERING ---

  fun toggleMultiSelectLayer(layerId: String) {
    _uiState.update { s ->
      val next =
        if (s.multiSelectedLayerIds.contains(layerId)) s.multiSelectedLayerIds - layerId
        else s.multiSelectedLayerIds + layerId
      s.copy(multiSelectedLayerIds = next)
    }
  }

  fun clearMultiSelectLayers() {
    _uiState.update { it.copy(multiSelectedLayerIds = emptySet()) }
  }

  fun groupSelectedLayers(groupName: String) {
    val s = _uiState.value
    if (s.multiSelectedLayerIds.size < 2) {
      _uiState.update { it.copy(statusMessage = "Select 2+ layers using check circles to group") }
      return
    }
    pushUndoSnapshot()
    val (nextLayers, nextGroups) =
      LayerOrderEngine.groupSelectedLayers(
        layers = s.project.layers,
        layerGroups = s.project.layerGroups,
        selectedLayerIds = s.multiSelectedLayerIds,
        groupName = groupName,
      )
    _uiState.update {
      it.copy(
        project = it.project.copy(layers = nextLayers, layerGroups = nextGroups),
        multiSelectedLayerIds = emptySet(),
        statusMessage = "Created group '${nextGroups.firstOrNull()?.name ?: groupName}'",
      )
    }
  }

  fun toggleLayerGroupExpanded(groupId: String) {
    _uiState.update { s ->
      val updated =
        s.project.layerGroups.map { g ->
          if (g.id == groupId) g.copy(isExpanded = !g.isExpanded) else g
        }
      s.copy(project = s.project.copy(layerGroups = updated))
    }
  }

  fun renameLayerGroup(groupId: String, newName: String) {
    val clean = newName.trim().ifBlank { return }
    pushUndoSnapshot()
    _uiState.update { s ->
      val updated = s.project.layerGroups.map { g -> if (g.id == groupId) g.copy(name = clean) else g }
      s.copy(project = s.project.copy(layerGroups = updated), statusMessage = "Renamed group '$clean'")
    }
  }

  fun toggleLayerGroupVisibility(groupId: String) {
    pushUndoSnapshot()
    _uiState.update { s ->
      val updated = s.project.layerGroups.map { g -> if (g.id == groupId) g.copy(isVisible = !g.isVisible) else g }
      s.copy(project = s.project.copy(layerGroups = updated))
    }
  }

  fun toggleLayerGroupLock(groupId: String) {
    pushUndoSnapshot()
    _uiState.update { s ->
      val updated = s.project.layerGroups.map { g -> if (g.id == groupId) g.copy(isLocked = !g.isLocked) else g }
      s.copy(project = s.project.copy(layerGroups = updated))
    }
  }

  fun duplicateLayer(layerId: String) {
    val s = _uiState.value
    pushUndoSnapshot()
    val (nextLayers, cloned) = LayerOrderEngine.duplicateLayer(s.project.layers, s.project.layerGroups, layerId)
    if (cloned != null) {
      _uiState.update {
        it.copy(
          project = it.project.copy(layers = nextLayers),
          selectedLayerId = cloned.id,
          statusMessage = "Duplicated '${cloned.name}'",
        )
      }
    }
  }

  fun duplicateLayerGroup(groupId: String) {
    val s = _uiState.value
    pushUndoSnapshot()
    val (nextLayers, nextGroups, clonedGroup) =
      LayerOrderEngine.duplicateGroup(s.project.layers, s.project.layerGroups, groupId)
    if (clonedGroup != null) {
      _uiState.update {
        it.copy(
          project = it.project.copy(layers = nextLayers, layerGroups = nextGroups),
          statusMessage = "Duplicated group '${clonedGroup.name}'",
        )
      }
    }
  }

  fun ungroupLayerFolder(groupId: String) {
    val s = _uiState.value
    pushUndoSnapshot()
    val nextLayers = s.project.layers.map { if (it.groupId == groupId) it.copy(groupId = null) else it }
    val nextGroups = s.project.layerGroups.filterNot { it.id == groupId }
    _uiState.update {
      it.copy(
        project = it.project.copy(layers = nextLayers, layerGroups = nextGroups),
        statusMessage = "Ungrouped layers",
      )
    }
  }

  fun deleteLayerGroup(groupId: String) {
    val s = _uiState.value
    pushUndoSnapshot()
    val nextLayers = s.project.layers.filterNot { it.groupId == groupId }
    val nextGroups = s.project.layerGroups.filterNot { it.id == groupId }
    val nextSel = if (nextLayers.any { it.id == s.selectedLayerId }) s.selectedLayerId else nextLayers.lastOrNull()?.id
    _uiState.update {
      it.copy(
        project = it.project.copy(layers = nextLayers, layerGroups = nextGroups),
        selectedLayerId = nextSel,
        multiSelectedLayerIds = it.multiSelectedLayerIds.filter { id -> nextLayers.any { l -> l.id == id } }.toSet(),
        statusMessage = "Deleted group",
      )
    }
  }

  fun addExistingLayerToGroup(layerId: String, groupId: String) {
    val s = _uiState.value
    pushUndoSnapshot()
    val nextLayers = LayerOrderEngine.addLayerToGroup(s.project.layers, s.project.layerGroups, layerId, groupId)
    val nextGroups = s.project.layerGroups.map { if (it.id == groupId) it.copy(isExpanded = true) else it }
    _uiState.update {
      it.copy(
        project = it.project.copy(layers = nextLayers, layerGroups = nextGroups),
        statusMessage = "Added layer to group",
      )
    }
  }

  fun addNewLayerInGroup(groupId: String) {
    val s = _uiState.value
    pushUndoSnapshot()
    val oval = VectorMath.createSixPointOval(center = Vec2(0f, 0f), rx = 64f, ry = 48f)
    val restBones = VectorMath.resolveBones(s.project.bones)
    val newLayer =
      VectorMath.bindLayerToNearestBones(
        VectorShapeLayer(
          id = VectorMath.newId(),
          name = "Layer ${s.project.layers.size + 1}",
          points = oval,
          isClosed = true,
          strokeColorArgb = s.strokeColorArgb,
          strokeWidth = s.strokeWidth,
          fillColorArgb = s.fillColorArgb,
          groupId = groupId,
        ),
        restBones,
      )
    val combined = LayerOrderEngine.addLayerToGroup(s.project.layers + newLayer, s.project.layerGroups, newLayer.id, groupId)
    val nextGroups = s.project.layerGroups.map { if (it.id == groupId) it.copy(isExpanded = true) else it }
    _uiState.update {
      it.copy(
        project = it.project.copy(layers = combined, layerGroups = nextGroups),
        selectedLayerId = newLayer.id,
        statusMessage = "Added new layer in group",
      )
    }
  }

  fun removeLayerFromGroup(layerId: String) {
    val s = _uiState.value
    pushUndoSnapshot()
    val nextLayers = LayerOrderEngine.removeLayerFromGroup(s.project.layers, s.project.layerGroups, layerId)
    _uiState.update {
      it.copy(
        project = it.project.copy(layers = nextLayers),
        statusMessage = "Removed layer from group",
      )
    }
  }

  fun moveLayerRowStep(rowKey: String, moveUpInList: Boolean, pushUndo: Boolean = true) {
    val s = _uiState.value
    val (nextLayers, nextGroups) =
      LayerOrderEngine.moveRowStep(
        layers = s.project.layers,
        layerGroups = s.project.layerGroups,
        rowKey = rowKey,
        moveUpInList = moveUpInList,
      )
    if (nextLayers == s.project.layers && nextGroups == s.project.layerGroups) return
    if (pushUndo) pushUndoSnapshot()
    _uiState.update {
      it.copy(
        project = it.project.copy(layers = nextLayers, layerGroups = nextGroups),
      )
    }
  }

  fun selectSwitchVariant(groupId: String, variantId: String) {
    val s = _uiState.value
    val group = s.project.switchGroups.find { it.id == groupId } ?: return
    val variant = group.variants.find { it.id == variantId } ?: return
    pushUndoSnapshot()

    val updatedGroups =
      s.project.switchGroups.map { g ->
        if (g.id == groupId) g.copy(activeVariantId = variantId) else g
      }
    val nextLiveSwitch =
      (s.liveSwitchStates.ifEmpty {
        VectorMath.resolveSwitchVariantIds(s.project.switchGroups, s.project.keyframes, s.currentTimeMs)
      }).toMutableMap().apply { put(groupId, variantId) }

    val curPoses =
      if (s.liveBonePoses.isNotEmpty()) s.liveBonePoses
      else VectorMath.interpolateBonePoses(s.project.bones, s.project.keyframes, s.currentTimeMs)
    val updatedKfs = upsertKeyframe(s.project.keyframes, s.currentTimeMs, curPoses, nextLiveSwitch)

    _uiState.update {
      it.copy(
        project = it.project.copy(switchGroups = updatedGroups, keyframes = updatedKfs),
        liveSwitchStates = nextLiveSwitch,
        selectedSwitchGroupId = groupId,
        statusMessage = "${group.name}: ${variant.name} (${s.currentTimeMs}ms)",
      )
    }
  }

  fun setSwitchGroupOpacity(groupId: String, opacity: Float) {
    val clamped = opacity.coerceIn(0f, 1f)
    _uiState.update { s ->
      val updated =
        s.project.switchGroups.map { g ->
          if (g.id == groupId) g.copy(opacity = clamped) else g
        }
      s.copy(project = s.project.copy(switchGroups = updated))
    }
  }

  fun toggleSwitchGroupVisibility(groupId: String) {
    pushUndoSnapshot()
    _uiState.update { s ->
      val updated =
        s.project.switchGroups.map { g ->
          if (g.id == groupId) g.copy(isVisible = !g.isVisible) else g
        }
      s.copy(project = s.project.copy(switchGroups = updated))
    }
  }

  fun toggleSwitchGroupLock(groupId: String) {
    pushUndoSnapshot()
    _uiState.update { s ->
      val updated =
        s.project.switchGroups.map { g ->
          if (g.id == groupId) g.copy(isLocked = !g.isLocked) else g
        }
      s.copy(project = s.project.copy(switchGroups = updated))
    }
  }

  fun deleteSwitchGroup(groupId: String) {
    pushUndoSnapshot()
    _uiState.update { s ->
      val updated = s.project.switchGroups.filterNot { it.id == groupId }
      s.copy(
        project = s.project.copy(switchGroups = updated),
        selectedSwitchGroupId = if (s.selectedSwitchGroupId == groupId) null else s.selectedSwitchGroupId,
      )
    }
  }

  fun addCustomSwitchGroup(name: String) {
    val clean = name.trim().ifBlank { "Custom Switch" }
    val s = _uiState.value
    pushUndoSnapshot()
    val restBones = VectorMath.resolveBones(s.project.bones)
    val newGroup = SwitchPresets.createCustomSwitchGroup(clean, restBones)
    _uiState.update {
      it.copy(
        project = it.project.copy(switchGroups = it.project.switchGroups + newGroup),
        selectedSwitchGroupId = newGroup.id,
        liveSwitchStates = it.liveSwitchStates + (newGroup.id to newGroup.activeVariantId),
        statusMessage = "Added switch layer '$clean'",
      )
    }
  }

  fun addEyesSwitchPreset() {
    val s = _uiState.value
    pushUndoSnapshot()
    val restBones = VectorMath.resolveBones(s.project.bones)
    val base = SwitchPresets.createEyesGroup(restBones)
    val uniqueGroup =
      if (s.project.switchGroups.any { it.id == base.id }) {
        base.copy(id = "sw_eyes_${VectorMath.newId()}", name = "Eyes ${s.project.switchGroups.size + 1}")
      } else base
    _uiState.update {
      it.copy(
        project = it.project.copy(switchGroups = it.project.switchGroups + uniqueGroup),
        selectedSwitchGroupId = uniqueGroup.id,
        liveSwitchStates = it.liveSwitchStates + (uniqueGroup.id to uniqueGroup.activeVariantId),
        statusMessage = "Added ${uniqueGroup.name} switch layer",
      )
    }
  }

  fun addMouthSwitchPreset() {
    val s = _uiState.value
    pushUndoSnapshot()
    val restBones = VectorMath.resolveBones(s.project.bones)
    val base = SwitchPresets.createMouthGroup(restBones)
    val uniqueGroup =
      if (s.project.switchGroups.any { it.id == base.id }) {
        base.copy(id = "sw_mouth_${VectorMath.newId()}", name = "Mouth ${s.project.switchGroups.size + 1}")
      } else base
    _uiState.update {
      it.copy(
        project = it.project.copy(switchGroups = it.project.switchGroups + uniqueGroup),
        selectedSwitchGroupId = uniqueGroup.id,
        liveSwitchStates = it.liveSwitchStates + (uniqueGroup.id to uniqueGroup.activeVariantId),
        statusMessage = "Added ${uniqueGroup.name} switch layer",
      )
    }
  }

  fun addCustomSwitchVariant(groupId: String, name: String) {
    val s = _uiState.value
    val group = s.project.switchGroups.find { it.id == groupId } ?: return
    val activeVarId = s.liveSwitchStates[groupId] ?: group.activeVariantId
    val sourceVariant = group.variants.find { it.id == activeVarId } ?: group.variants.firstOrNull() ?: return
    pushUndoSnapshot()

    val cleanName = name.trim().ifBlank { "Custom ${group.variants.size + 1}" }
    val clonedShapes =
      sourceVariant.shapes.map { shape ->
        shape.copy(
          id = VectorMath.newId(),
          points = shape.points.map { it.copy(id = VectorMath.newId()) },
        )
      }
    val newVariant =
      SwitchVariant(
        id = VectorMath.newId(),
        name = cleanName,
        shapes = clonedShapes,
      )
    val updatedGroups =
      s.project.switchGroups.map { g ->
        if (g.id == groupId) g.copy(variants = g.variants + newVariant, activeVariantId = newVariant.id) else g
      }
    val nextSwitch = s.liveSwitchStates.toMutableMap().apply { put(groupId, newVariant.id) }
    val curPoses =
      if (s.liveBonePoses.isNotEmpty()) s.liveBonePoses
      else VectorMath.interpolateBonePoses(s.project.bones, s.project.keyframes, s.currentTimeMs)
    val updatedKfs = upsertKeyframe(s.project.keyframes, s.currentTimeMs, curPoses, nextSwitch)

    _uiState.update {
      it.copy(
        project = it.project.copy(switchGroups = updatedGroups, keyframes = updatedKfs),
        liveSwitchStates = nextSwitch,
        selectedLayerId = clonedShapes.firstOrNull()?.id ?: it.selectedLayerId,
        selectedSwitchGroupId = groupId,
        statusMessage = "Created '${newVariant.name}' in ${group.name}",
      )
    }
  }

  fun renameSwitchVariant(groupId: String, variantId: String, newName: String) {
    val clean = newName.trim().ifBlank { return }
    pushUndoSnapshot()
    _uiState.update { s ->
      val updated =
        s.project.switchGroups.map { g ->
          if (g.id == groupId) {
            g.copy(variants = g.variants.map { v -> if (v.id == variantId) v.copy(name = clean) else v })
          } else g
        }
      s.copy(project = s.project.copy(switchGroups = updated))
    }
  }

  fun deleteSwitchVariant(groupId: String, variantId: String) {
    val s = _uiState.value
    val group = s.project.switchGroups.find { it.id == groupId } ?: return
    if (group.variants.size <= 1) {
      _uiState.update { it.copy(statusMessage = "Keep at least 1 state") }
      return
    }
    pushUndoSnapshot()
    val remaining = group.variants.filterNot { it.id == variantId }
    val fallbackId = remaining.first().id
    val updatedGroups =
      s.project.switchGroups.map { g ->
        if (g.id == groupId) {
          g.copy(
            variants = remaining,
            activeVariantId = if (g.activeVariantId == variantId) fallbackId else g.activeVariantId,
          )
        } else g
      }
    val nextLiveSwitch =
      s.liveSwitchStates.toMutableMap().apply {
        if (get(groupId) == variantId) put(groupId, fallbackId)
      }
    _uiState.update {
      it.copy(
        project = it.project.copy(switchGroups = updatedGroups),
        liveSwitchStates = nextLiveSwitch,
      )
    }
  }

  fun addShapeToActiveVariant(groupId: String) {
    val s = _uiState.value
    val group = s.project.switchGroups.find { it.id == groupId } ?: return
    val activeVarId = s.liveSwitchStates[groupId] ?: group.activeVariantId
    pushUndoSnapshot()
    val restBones = VectorMath.resolveBones(s.project.bones)
    val defaultCenter =
      when (group.kind) {
        com.moto1.rig.model.SwitchKind.EYES -> Vec2(0f, -18f)
        com.moto1.rig.model.SwitchKind.MOUTH -> Vec2(0f, 34f)
        else -> Vec2.Zero
      }
    val newShape =
      VectorMath.bindLayerToNearestBones(
        VectorShapeLayer(
          id = VectorMath.newId(),
          name = "${group.name} Shape",
          points = VectorMath.createSixPointOval(defaultCenter, 16f, 12f),
          isClosed = true,
          strokeColorArgb = s.strokeColorArgb,
          strokeWidth = s.strokeWidth,
          fillColorArgb = s.fillColorArgb,
        ),
        restBones,
      )
    val updatedGroups =
      s.project.switchGroups.map { g ->
        if (g.id == groupId) {
          g.copy(variants = g.variants.map { v -> if (v.id == activeVarId) v.copy(shapes = v.shapes + newShape) else v })
        } else g
      }
    _uiState.update {
      it.copy(
        project = it.project.copy(switchGroups = updatedGroups),
        selectedLayerId = newShape.id,
        selectedSwitchGroupId = groupId,
        editorMode = EditorMode.DRAW,
        activeTool = ActiveTool.SELECT,
        isSwitchLayerOpen = false,
        statusMessage = "Edit ${group.name} points on canvas",
      )
    }
  }

  fun selectSwitchShapeForEditing(groupId: String, shapeId: String? = null) {
    val s = _uiState.value
    val group = s.project.switchGroups.find { it.id == groupId } ?: return
    val activeVarId = s.liveSwitchStates[groupId] ?: group.activeVariantId
    val variant = group.variants.find { it.id == activeVarId } ?: return
    val targetShape = (shapeId?.let { id -> variant.shapes.find { it.id == id } } ?: variant.shapes.firstOrNull()) ?: return
    _uiState.update {
      it.copy(
        selectedLayerId = targetShape.id,
        selectedSwitchGroupId = groupId,
        selectedPointId = null,
        strokeColorArgb = targetShape.strokeColorArgb,
        strokeWidth = targetShape.strokeWidth,
        fillColorArgb = targetShape.fillColorArgb,
        editorMode = EditorMode.DRAW,
        activeTool = ActiveTool.SELECT,
        isSwitchLayerOpen = false,
        statusMessage = "Editing ${group.name}: ${variant.name}",
      )
    }
  }

  // --- D-PAD NUDGE ---

  fun nudgeSelection(dx: Float, dy: Float) {
    val s = _uiState.value
    val step = 6f
    if (s.isReferencePhotoSelected && !s.project.referencePhotoLocked) {
      moveReferencePhotoBy(Vec2(dx * step, dy * step))
      return
    }
    if (s.editorMode == EditorMode.ANIMATE && s.selectedBoneId != null) {
      pushUndoSnapshot()
      val angleDelta = if (abs(dx) > 0f) dx * 4f else -dy * 4f
      nudgeBone(s.selectedBoneId, angleDelta)
      return
    }
    if (s.selectedLayerId != null && s.selectedPointId != null) {
      val layer = findLayerInProjectOrSwitches(s, s.selectedLayerId) ?: return
      val posed = VectorMath.evaluatePosedPoints(layer, getCurrentResolvedBones())
      val pt = posed.find { it.id == s.selectedPointId } ?: return
      pushUndoSnapshot()
      movePointTo(layer.id, pt.id, pt.pos + Vec2(dx * step, dy * step))
      return
    }
    if (s.selectedLayerId != null) {
      pushUndoSnapshot()
      moveLayerBy(s.selectedLayerId, Vec2(dx * step, dy * step))
      return
    }
    panBy(Vec2(-dx * 16f, -dy * 16f))
  }

  // --- TIMELINE & KEYFRAMES ---

  fun seekTo(timeMs: Int) {
    val s = _uiState.value
    val clamped = timeMs.coerceIn(0, s.project.durationMs)
    val poses = VectorMath.interpolateBonePoses(s.project.bones, s.project.keyframes, clamped)
    val switchStates = VectorMath.resolveSwitchVariantIds(s.project.switchGroups, s.project.keyframes, clamped)
    _uiState.update { it.copy(currentTimeMs = clamped, liveBonePoses = poses, liveSwitchStates = switchStates) }
  }

  fun addKeyframeAtCurrentTime() {
    val s = _uiState.value
    pushUndoSnapshot()
    val poses =
      if (s.liveBonePoses.isNotEmpty()) s.liveBonePoses
      else VectorMath.interpolateBonePoses(s.project.bones, s.project.keyframes, s.currentTimeMs)
    val switchStates =
      if (s.liveSwitchStates.isNotEmpty()) s.liveSwitchStates
      else VectorMath.resolveSwitchVariantIds(s.project.switchGroups, s.project.keyframes, s.currentTimeMs)
    val updatedKfs = upsertKeyframe(s.project.keyframes, s.currentTimeMs, poses, switchStates)
    _uiState.update {
      it.copy(
        project = it.project.copy(keyframes = updatedKfs),
        statusMessage = "Keyframe at ${s.currentTimeMs}ms",
      )
    }
  }

  fun deleteKeyframeAtCurrentTime() {
    val s = _uiState.value
    if (s.currentTimeMs == 0) {
      _uiState.update { it.copy(statusMessage = "Cannot delete 0ms base keyframe") }
      return
    }
    val existing = s.project.keyframes.any { abs(it.timeMs - s.currentTimeMs) <= 20 }
    if (!existing) return
    pushUndoSnapshot()
    val remaining = s.project.keyframes.filterNot { abs(it.timeMs - s.currentTimeMs) <= 20 }
    val poses = VectorMath.interpolateBonePoses(s.project.bones, remaining, s.currentTimeMs)
    val switchStates = VectorMath.resolveSwitchVariantIds(s.project.switchGroups, remaining, s.currentTimeMs)
    _uiState.update {
      it.copy(
        project = it.project.copy(keyframes = remaining.ifEmpty { listOf(Keyframe(0)) }),
        liveBonePoses = poses,
        liveSwitchStates = switchStates,
      )
    }
  }

  private fun upsertKeyframe(
    kfs: List<Keyframe>,
    timeMs: Int,
    poses: Map<String, BonePose>,
    switchStates: Map<String, String>? = null,
  ): List<Keyframe> {
    val mutable = kfs.toMutableList()
    val idx = mutable.indexOfFirst { it.timeMs == timeMs }
    val resolvedSwitches =
      switchStates ?: (if (idx >= 0) mutable[idx].switchStates else _uiState.value.liveSwitchStates)
    val kf = Keyframe(timeMs = timeMs, bonePoses = poses, switchStates = resolvedSwitches)
    if (idx >= 0) mutable[idx] = kf else mutable.add(kf)
    return mutable.sortedBy { it.timeMs }
  }

  fun jumpPrevKeyframe() {
    val s = _uiState.value
    val prev = s.project.keyframes.sortedBy { it.timeMs }.lastOrNull { it.timeMs < s.currentTimeMs }
    seekTo(prev?.timeMs ?: 0)
  }

  fun jumpNextKeyframe() {
    val s = _uiState.value
    val next = s.project.keyframes.sortedBy { it.timeMs }.firstOrNull { it.timeMs > s.currentTimeMs }
    seekTo(next?.timeMs ?: s.project.durationMs)
  }

  fun togglePlayback() {
    if (_uiState.value.isPlaying) pausePlayback() else startPlayback()
  }

  private fun startPlayback() {
    playbackJob?.cancel()
    _uiState.update { it.copy(isPlaying = true) }
    playbackJob =
      viewModelScope.launch {
        var lastTick = System.currentTimeMillis()
        while (_uiState.value.isPlaying) {
          delay(16L)
          val now = System.currentTimeMillis()
          val dt = ((now - lastTick) * _uiState.value.playbackSpeed).toInt().coerceAtLeast(1)
          lastTick = now
          val s = _uiState.value
          var nextMs = s.currentTimeMs + dt
          if (nextMs >= s.project.durationMs) {
            if (s.isLooping) {
              nextMs = 0
            } else {
              seekTo(s.project.durationMs)
              pausePlayback()
              break
            }
          }
          seekTo(nextMs)
        }
      }
  }

  fun pausePlayback() {
    playbackJob?.cancel()
    playbackJob = null
    _uiState.update { it.copy(isPlaying = false) }
  }

  fun resetPlayback() {
    pausePlayback()
    seekTo(0)
  }

  fun cyclePlaybackSpeed() {
    _uiState.update { s ->
      val next =
        when (s.playbackSpeed) {
          0.5f -> 1f
          1f -> 2f
          else -> 0.5f
        }
      s.copy(playbackSpeed = next)
    }
  }

  fun toggleLooping() = _uiState.update { it.copy(isLooping = !it.isLooping) }

  fun toggleRecording() =
    _uiState.update {
      val next = !it.isRecording
      it.copy(isRecording = next, statusMessage = if (next) "Auto-Keyframe Recording ON" else "Recording OFF")
    }

  fun extendTimelineDuration() {
    _uiState.update { s ->
      val nextDur = if (s.project.durationMs >= 3000) 1000 else s.project.durationMs + 500
      s.copy(
        project = s.project.copy(durationMs = nextDur),
        currentTimeMs = s.currentTimeMs.coerceAtMost(nextDur),
        statusMessage = "Clip duration: ${nextDur}ms",
      )
    }
  }

  // --- SAVE / LOAD / EXPORT ---

  fun saveCurrentProject() {
    val ctx = getApplication<Application>()
    val s = _uiState.value
    val isBrandNewSave = s.savedProjectsMeta.none { it.project.id == s.project.id }
    ProjectSerializer.saveProjectLocally(ctx, s.project)
    val meta = ProjectSerializer.listSavedProjectsWithMeta(ctx)
    val nextTotal =
      if (isBrandNewSave) max(s.userProfile.totalAnimations + 1, meta.size)
      else max(s.userProfile.totalAnimations, meta.size)
    val updatedProfile = s.userProfile.copy(totalAnimations = nextTotal)
    ToonziStore.saveProfile(ctx, updatedProfile)
    playUiSound()
    _uiState.update {
      it.copy(
        savedProjects = meta.map { m -> m.project },
        savedProjectsMeta = meta,
        userProfile = updatedProfile,
        statusMessage = "Saved '${s.project.name}'",
      )
    }
    refreshSocialAndAchievements()
  }

  fun createNewProject(name: String = "New character") {
    pausePlayback()
    undoStack.clear()
    redoStack.clear()
    val blankProject =
      RigProject(
        id = VectorMath.newId(),
        name = name,
        stageWidth = 640f,
        stageHeight = 480f,
        durationMs = 1000,
        layers = emptyList(),
        switchGroups = emptyList(),
        bones = emptyList(),
        keyframes = listOf(Keyframe(timeMs = 0)),
      )
    _uiState.update {
      it.copy(
        project = blankProject,
        editorMode = EditorMode.DRAW,
        activeTool = ActiveTool.PEN,
        selectedLayerId = null,
        multiSelectedLayerIds = emptySet(),
        selectedSwitchGroupId = null,
        selectedBoneId = null,
        selectedPointId = null,
        activeDrawingLayerId = null,
        isReferencePhotoSelected = false,
        currentTimeMs = 0,
        liveBonePoses = emptyMap(),
        liveSwitchStates = emptyMap(),
        zoom = 1f,
        panOffset = Vec2.Zero,
        canUndo = false,
        canRedo = false,
        isPlaying = false,
        isRecording = false,
        isProjectSheetOpen = false,
        referencePhotoBitmap = null,
        statusMessage = "Blank canvas ready",
      )
    }
  }

  fun loadProject(project: RigProject) {
    pausePlayback()
    undoStack.clear()
    redoStack.clear()
    val refBitmap = project.referencePhotoPath?.let { ReferencePhotoLoader.loadCachedImageBitmap(it) }
    _uiState.update {
      it.copy(
        project = project,
        selectedLayerId = project.layers.firstOrNull()?.id,
        multiSelectedLayerIds = emptySet(),
        selectedSwitchGroupId = null,
        selectedBoneId = project.bones.firstOrNull()?.id,
        selectedPointId = null,
        activeDrawingLayerId = null,
        isReferencePhotoSelected = false,
        currentTimeMs = 0,
        liveBonePoses = VectorMath.interpolateBonePoses(project.bones, project.keyframes, 0),
        liveSwitchStates = VectorMath.resolveSwitchVariantIds(project.switchGroups, project.keyframes, 0),
        canUndo = false,
        canRedo = false,
        isProjectSheetOpen = false,
        referencePhotoBitmap = refBitmap,
        statusMessage = "Loaded '${project.name}'",
      )
    }
  }

  // --- REFERENCE PHOTO ---

  fun toggleReferencePhotoSheet(open: Boolean? = null) =
    _uiState.update { it.copy(isReferencePhotoSheetOpen = open ?: !it.isReferencePhotoSheetOpen) }

  fun setReferencePhotoFromUri(uri: Uri) {
    viewModelScope.launch {
      val result = withContext(Dispatchers.IO) { ReferencePhotoLoader.loadAndCacheReferencePhoto(getApplication(), uri) }
      if (result != null) {
        val (path, bitmap) = result
        _uiState.update {
          it.copy(
            project =
              it.project.copy(
                referencePhotoPath = path,
                referencePhotoVisible = true,
                referencePhotoScale = 1f,
                referencePhotoOffset = Vec2.Zero,
                referencePhotoRotationDeg = 0f,
                referencePhotoLocked = false,
              ),
            referencePhotoBitmap = bitmap,
            isReferencePhotoSelected = true,
            activeTool = ActiveTool.SELECT,
            statusMessage = "Reference photo added (use Select to move/scale/rotate)",
          )
        }
      } else {
        _uiState.update { it.copy(statusMessage = "Could not load photo") }
      }
    }
  }

  fun selectReferencePhoto(selected: Boolean) {
    _uiState.update { s ->
      if (selected && (s.referencePhotoBitmap == null || !s.project.referencePhotoVisible || s.project.referencePhotoLocked)) {
        s.copy(isReferencePhotoSelected = false)
      } else {
        s.copy(
          isReferencePhotoSelected = selected,
          selectedPointId = if (selected) null else s.selectedPointId,
        )
      }
    }
  }

  fun moveReferencePhotoBy(deltaStage: Vec2) {
    _uiState.update { s ->
      if (s.project.referencePhotoLocked) s
      else s.copy(project = s.project.copy(referencePhotoOffset = s.project.referencePhotoOffset + deltaStage))
    }
  }

  fun toggleReferencePhotoVisible() {
    _uiState.update {
      val next = !it.project.referencePhotoVisible
      it.copy(
        project = it.project.copy(referencePhotoVisible = next),
        isReferencePhotoSelected = if (!next) false else it.isReferencePhotoSelected,
      )
    }
  }

  fun toggleReferencePhotoLocked() {
    _uiState.update {
      val next = !it.project.referencePhotoLocked
      it.copy(
        project = it.project.copy(referencePhotoLocked = next),
        isReferencePhotoSelected = if (next) false else it.isReferencePhotoSelected,
        statusMessage = if (next) "Reference photo locked" else "Reference photo unlocked",
      )
    }
  }

  fun setReferencePhotoOpacity(opacity: Float) {
    _uiState.update {
      it.copy(project = it.project.copy(referencePhotoOpacity = opacity.coerceIn(0.05f, 1f)))
    }
  }

  fun setReferencePhotoScale(scale: Float) {
    _uiState.update {
      if (it.project.referencePhotoLocked) it
      else it.copy(project = it.project.copy(referencePhotoScale = scale.coerceIn(0.15f, 4.0f)))
    }
  }

  fun setReferencePhotoRotation(rotationDeg: Float) {
    _uiState.update {
      if (it.project.referencePhotoLocked) it
      else it.copy(project = it.project.copy(referencePhotoRotationDeg = rotationDeg))
    }
  }

  fun resetReferencePhotoTransform() {
    _uiState.update {
      if (it.project.referencePhotoLocked) it
      else {
        it.copy(
          project =
            it.project.copy(
              referencePhotoOffset = Vec2.Zero,
              referencePhotoScale = 1f,
              referencePhotoRotationDeg = 0f,
            ),
          statusMessage = "Reference transform reset",
        )
      }
    }
  }

  fun clearReferencePhoto() {
    _uiState.update {
      it.copy(
        project =
          it.project.copy(
            referencePhotoPath = null,
            referencePhotoVisible = true,
            referencePhotoOffset = Vec2.Zero,
            referencePhotoScale = 1f,
            referencePhotoRotationDeg = 0f,
            referencePhotoLocked = false,
          ),
        referencePhotoBitmap = null,
        isReferencePhotoSelected = false,
        statusMessage = "Reference photo cleared",
      )
    }
  }

  fun deleteSavedProject(projectId: String) {
    val ctx = getApplication<Application>()
    ProjectSerializer.deleteSavedProject(ctx, projectId)
    val meta = ProjectSerializer.listSavedProjectsWithMeta(ctx)
    _uiState.update {
      it.copy(
        savedProjects = meta.map { m -> m.project },
        savedProjectsMeta = meta,
      )
    }
  }

  fun exportProjectZipIntent(): Intent {
    val ctx = getApplication<Application>()
    val zipFile = ProjectSerializer.exportProjectZip(ctx, _uiState.value.project)
    val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", zipFile)
    return Intent(Intent.ACTION_SEND).apply {
      type = "application/zip"
      putExtra(Intent.EXTRA_STREAM, uri)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
  }

  fun renderAndExportMp4(onShareReady: (Intent) -> Unit) {
    if (_uiState.value.isRenderingMp4) return
    pausePlayback()
    val projectSnapshot = _uiState.value.project
    _uiState.update {
      it.copy(
        isRenderingMp4 = true,
        mp4RenderProgress = 0.01f,
        isProjectSheetOpen = false,
      )
    }
    mp4RenderJob =
      viewModelScope.launch {
        try {
          val ctx = getApplication<Application>()
          val result =
            withContext(Dispatchers.Default) {
              Mp4VideoExporter.exportToMp4(
                context = ctx,
                project = projectSnapshot,
                onProgress = { progress ->
                  _uiState.update { it.copy(mp4RenderProgress = progress.coerceIn(0f, 1f)) }
                },
                isCancelled = { mp4RenderJob?.isCancelled == true },
              )
            }
          val entry =
            ExportHistoryEntry(
              id = VectorMath.newId(),
              projectName = projectSnapshot.name,
              fileName = result.cacheFile.name,
              filePath = result.cacheFile.absolutePath,
              downloadsPath = result.downloadsDisplayPath,
              exportedAtMs = System.currentTimeMillis(),
              durationMs = projectSnapshot.durationMs,
              fileSizeBytes = result.cacheFile.length(),
            )
          val updatedHistory = ToonziStore.appendExportHistory(ctx, entry)
          val shareUri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", result.cacheFile)
          val shareIntent =
            Intent(Intent.ACTION_SEND).apply {
              type = "video/mp4"
              putExtra(Intent.EXTRA_STREAM, shareUri)
              putExtra(Intent.EXTRA_SUBJECT, "${projectSnapshot.name} MP4")
              addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
          playUiSound()
          _uiState.update {
            it.copy(
              isRenderingMp4 = false,
              mp4RenderProgress = 1f,
              exportHistory = updatedHistory,
              statusMessage = "MP4 saved to ${result.downloadsDisplayPath}",
            )
          }
          refreshSocialAndAchievements()
          onShareReady(shareIntent)
        } catch (e: kotlinx.coroutines.CancellationException) {
          _uiState.update {
            it.copy(isRenderingMp4 = false, mp4RenderProgress = 0f, statusMessage = "MP4 render cancelled")
          }
        } catch (e: Exception) {
          _uiState.update {
            it.copy(
              isRenderingMp4 = false,
              mp4RenderProgress = 0f,
              statusMessage = "MP4 export failed: ${e.message ?: "encoder error"}",
            )
          }
        }
      }
  }

  fun cancelMp4Render() {
    mp4RenderJob?.cancel()
    mp4RenderJob = null
    _uiState.update { it.copy(isRenderingMp4 = false, mp4RenderProgress = 0f, statusMessage = "MP4 render cancelled") }
  }

  // --- LEADERBOARD, BODY LIBRARY, CHALLENGE, ACHIEVEMENTS, PROFILE, SETTINGS, VERSION ---

  private fun refreshProjectsAndAchievements() {
    val ctx = getApplication<Application>()
    val meta = ProjectSerializer.listSavedProjectsWithMeta(ctx)
    _uiState.update { it.copy(savedProjects = meta.map { m -> m.project }, savedProjectsMeta = meta) }
    refreshSocialAndAchievements()
  }

  private fun refreshSocialAndAchievements() {
    val ctx = getApplication<Application>()
    val s = _uiState.value
    val likedIds = ToonziStore.loadLikedIds(ctx)
    val likeDeltas = ToonziStore.loadLikeDeltas(ctx)
    val currentLb = ToonziPureLogic.buildLeaderboard(s.leaderboardFilter, s.userProfile, likeDeltas, likedIds)
    val allTimeLb = ToonziPureLogic.buildLeaderboard(LeaderboardFilter.ALL_TIME, s.userProfile, likeDeltas, likedIds)
    val bestRank = min(currentLb.myRank, allTimeLb.myRank)
    val achievements =
      ToonziStore.loadAchievements(
        ctx,
        totalAnimations = s.userProfile.totalAnimations,
        exportCount = s.exportHistory.size,
        bestRank = bestRank,
      )
    _uiState.update {
      it.copy(
        leaderboardSnapshot = currentLb,
        achievements = achievements,
      )
    }
  }

  private fun playUiSound() {
    if (!_uiState.value.appSettings.soundEnabled) return
    runCatching {
      val tg = ToneGenerator(AudioManager.STREAM_SYSTEM, 40)
      tg.startTone(ToneGenerator.TONE_PROP_BEEP, 45)
      viewModelScope.launch {
        delay(80L)
        runCatching { tg.release() }
      }
    }
  }

  fun toggleLeaderboard(open: Boolean? = null) {
    val next = open ?: !_uiState.value.isLeaderboardOpen
    _uiState.update { it.copy(isLeaderboardOpen = next) }
    if (next) refreshSocialAndAchievements()
  }

  fun setLeaderboardFilter(filter: LeaderboardFilter) {
    _uiState.update { it.copy(leaderboardFilter = filter) }
    refreshSocialAndAchievements()
  }

  fun toggleLeaderboardLike(animatorId: String) {
    val ctx = getApplication<Application>()
    ToonziStore.toggleLike(ctx, animatorId)
    playUiSound()
    refreshSocialAndAchievements()
  }

  fun toggleBodyLibrary(open: Boolean? = null) =
    _uiState.update { it.copy(isBodyLibraryOpen = open ?: !it.isBodyLibraryOpen, isProjectSheetOpen = false) }

  fun selectBodyPreset(preset: BodyPresetType) {
    val defaultProps =
      when (preset) {
        BodyPresetType.CHIBI -> BodyProportions(headScale = 1.25f, torsoScale = 0.85f, armScale = 0.85f, legScale = 0.85f)
        else -> BodyProportions()
      }
    _uiState.update { it.copy(selectedBodyPreset = preset, bodyProportions = defaultProps) }
  }

  fun updateBodyProportions(proportions: BodyProportions) {
    _uiState.update { it.copy(bodyProportions = proportions) }
  }

  fun applySelectedBody() {
    val s = _uiState.value
    pushUndoSnapshot()
    val rig = BodyPresetGenerator.generate(s.selectedBodyPreset, s.bodyProportions)
    val updatedKfs =
      if (s.project.keyframes.isEmpty()) listOf(Keyframe(0))
      else s.project.keyframes
    _uiState.update {
      it.copy(
        project =
          it.project.copy(
            layers = rig.layers,
            bones = rig.bones,
            keyframes = updatedKfs,
          ),
        selectedLayerId = rig.layers.lastOrNull()?.id,
        selectedBoneId = rig.bones.firstOrNull()?.id,
        selectedPointId = null,
        liveBonePoses = VectorMath.interpolateBonePoses(rig.bones, updatedKfs, it.currentTimeMs),
        showBones = true,
        isBodyLibraryOpen = false,
        statusMessage = "Applied ${s.selectedBodyPreset.displayName} body rig",
      )
    }
    playUiSound()
  }

  fun saveMyBody(customName: String) {
    val ctx = getApplication<Application>()
    val s = _uiState.value
    val entry =
      SavedBodyTemplate(
        id = VectorMath.newId(),
        name = customName.trim().ifBlank { "My ${s.selectedBodyPreset.displayName}" },
        preset = s.selectedBodyPreset,
        proportions = s.bodyProportions,
        savedAtMs = System.currentTimeMillis(),
      )
    val next = ToonziStore.saveCustomBody(ctx, entry)
    playUiSound()
    _uiState.update { it.copy(savedBodies = next, statusMessage = "Saved '${entry.name}'") }
  }

  fun loadSavedBody(template: SavedBodyTemplate) {
    _uiState.update {
      it.copy(
        selectedBodyPreset = template.preset,
        bodyProportions = template.proportions,
        statusMessage = "Loaded '${template.name}'",
      )
    }
  }

  fun deleteSavedBody(id: String) {
    val next = ToonziStore.deleteCustomBody(getApplication(), id)
    _uiState.update { it.copy(savedBodies = next) }
  }

  fun toggleExportHistory(open: Boolean? = null) =
    _uiState.update { it.copy(isExportHistoryOpen = open ?: !it.isExportHistoryOpen) }

  fun redownloadExportItem(entry: ExportHistoryEntry, onShareReady: (Intent) -> Unit) {
    val ctx = getApplication<Application>()
    val file = File(entry.filePath)
    if (!file.exists()) {
      _uiState.update { it.copy(statusMessage = "MP4 file no longer exists on device") }
      return
    }
    val (downloadsPath, _) = Mp4VideoExporter.saveToDownloadsMoto1(ctx, file, entry.fileName)
    val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
    val shareIntent =
      Intent(Intent.ACTION_SEND).apply {
        type = "video/mp4"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "${entry.projectName} MP4")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
    _uiState.update { it.copy(statusMessage = "Saved again to $downloadsPath") }
    onShareReady(shareIntent)
  }

  fun deleteExportItem(id: String) {
    val next = ToonziStore.deleteExportHistoryEntry(getApplication(), id)
    _uiState.update { it.copy(exportHistory = next) }
  }

  fun toggleDailyChallenge(open: Boolean? = null) =
    _uiState.update { it.copy(isDailyChallengeOpen = open ?: !it.isDailyChallengeOpen) }

  fun startDailyChallenge() {
    val title = _uiState.value.dailyChallenge.title
    val prompt = _uiState.value.dailyChallenge.prompt
    createNewProject(name = title)
    _uiState.update {
      it.copy(
        isDailyChallengeOpen = false,
        statusMessage = "Challenge: $prompt",
      )
    }
  }

  fun toggleDailyChallengeCompleted() {
    val ctx = getApplication<Application>()
    val updated = ToonziStore.toggleTodayChallengeCompleted(ctx)
    val s = _uiState.value
    val nextProfile =
      if (updated.completed) s.userProfile.copy(totalAnimations = s.userProfile.totalAnimations + 1)
      else s.userProfile
    ToonziStore.saveProfile(ctx, nextProfile)
    playUiSound()
    _uiState.update {
      it.copy(
        dailyChallenge = updated,
        userProfile = nextProfile,
        statusMessage = if (updated.completed) "Daily Challenge completed!" else "Challenge marked incomplete",
      )
    }
    refreshSocialAndAchievements()
  }

  fun toggleAchievements(open: Boolean? = null) {
    val next = open ?: !_uiState.value.isAchievementsOpen
    _uiState.update { it.copy(isAchievementsOpen = next) }
    if (next) refreshSocialAndAchievements()
  }

  fun toggleProfile(open: Boolean? = null) =
    _uiState.update { it.copy(isProfileOpen = open ?: !it.isProfileOpen) }

  fun updateProfile(name: String, avatarId: String, bio: String) {
    val ctx = getApplication<Application>()
    val cleanName = name.trim().ifBlank { "Tinotenda Arthur Chimhawi" }
    val updated =
      _uiState.value.userProfile.copy(
        name = cleanName,
        avatarId = avatarId,
        bio = bio.trim(),
      )
    ToonziStore.saveProfile(ctx, updated)
    playUiSound()
    _uiState.update { it.copy(userProfile = updated, statusMessage = "Profile updated") }
    refreshSocialAndAchievements()
  }

  fun toggleSettings(open: Boolean? = null) =
    _uiState.update { it.copy(isSettingsOpen = open ?: !it.isSettingsOpen) }

  fun updateSettings(transform: (AppSettings) -> AppSettings) {
    val next = transform(_uiState.value.appSettings)
    ToonziStore.saveSettings(getApplication(), next)
    _uiState.update { it.copy(appSettings = next) }
    playUiSound()
  }

  fun toggleAbout(open: Boolean? = null) =
    _uiState.update { it.copy(isAboutOpen = open ?: !it.isAboutOpen) }

  fun toggleWhatsNew(open: Boolean? = null) =
    _uiState.update { it.copy(isWhatsNewOpen = open ?: !it.isWhatsNewOpen) }

  fun toggleUpdateDialog(open: Boolean? = null) =
    _uiState.update { it.copy(isUpdateDialogOpen = open ?: !it.isUpdateDialogOpen) }

  fun createSupportEmailIntent(): Intent = ToonziStore.createSupportEmailIntent()

  fun showStatusMessage(msg: String) {
    _uiState.update { it.copy(statusMessage = msg) }
  }
}
