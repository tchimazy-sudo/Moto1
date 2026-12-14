package com.moto1.rig.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.min
import kotlin.math.roundToInt
import com.example.ui.theme.StudioBg
import com.example.ui.theme.StudioBlue
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.StudioMuted
import com.example.ui.theme.StudioPanel
import com.example.ui.theme.StudioRed
import com.example.ui.theme.StudioTeal
import com.example.ui.theme.StudioTealMuted
import com.example.ui.theme.StudioText
import com.example.ui.theme.StudioYellow
import com.moto1.rig.engine.LayerOrderEngine
import com.moto1.rig.engine.VectorMath
import com.moto1.rig.model.ActiveTool
import com.moto1.rig.model.EditorMode
import com.moto1.rig.model.EraserTarget
import com.moto1.rig.model.PointMode
import com.moto1.rig.model.ResolvedBone
import com.moto1.rig.model.Vec2
import com.moto1.rig.model.VectorPoint
import com.moto1.rig.viewmodel.RigUiState
import com.moto1.rig.viewmodel.ShapePreview
import kotlin.math.abs
import kotlin.math.hypot

private enum class DragTarget {
  NONE,
  HANDLE_IN,
  HANDLE_OUT,
  VECTOR_POINT,
  BONE_HEAD,
  BONE_TAIL,
  NEW_BONE,
  NEW_SHAPE,
  MOVE_LAYER,
  MOVE_REF_PHOTO,
  SCALE_REF_PHOTO,
  ROTATE_REF_PHOTO,
  ERASE_STROKE,
  PAN_CANVAS,
}

private data class RenderableShape(
  val layer: com.moto1.rig.model.VectorShapeLayer,
  val effectiveOpacity: Float,
  val isEffectivelyLocked: Boolean,
)

private fun collectRenderableShapes(s: RigUiState): List<RenderableShape> {
  val list = mutableListOf<RenderableShape>()
  val groupsById = s.project.layerGroups.associateBy { it.id }
  s.project.layers.forEach { layer ->
    if (LayerOrderEngine.isLayerEffectivelyVisible(layer, groupsById)) {
      list.add(
        RenderableShape(
          layer = layer,
          effectiveOpacity = layer.opacity.coerceIn(0f, 1f),
          isEffectivelyLocked = LayerOrderEngine.isLayerEffectivelyLocked(layer, groupsById),
        )
      )
    }
  }
  s.project.switchGroups.forEach { group ->
    if (group.isVisible) {
      val activeVarId = s.liveSwitchStates[group.id] ?: group.activeVariantId
      val variant = group.variants.find { it.id == activeVarId } ?: group.variants.firstOrNull()
      variant?.shapes?.forEach { shape ->
        if (shape.isVisible) {
          list.add(
            RenderableShape(
              layer = shape,
              effectiveOpacity = (shape.opacity * group.opacity).coerceIn(0f, 1f),
              isEffectivelyLocked = group.isLocked || shape.isLocked,
            )
          )
        }
      }
    }
  }
  return list
}

@Composable
fun RigCanvas(
  state: RigUiState,
  onBeginTransaction: () -> Unit,
  onAddPenPoint: (Vec2) -> Unit,
  onSelectPoint: (String, String?) -> Unit,
  onMovePointTo: (String, String, Vec2) -> Unit,
  onMoveBezierHandle: (String, String, Boolean, Vec2) -> Unit,
  onTogglePointSharpSmooth: (String, String) -> Unit,
  onInsertPointOnSegment: (String, Vec2) -> Boolean,
  onUpdateShapePreview: (ShapePreview?) -> Unit,
  onCommitShapePreview: (ShapePreview) -> Unit,
  onMoveLayerBy: (String, Vec2) -> Unit,
  onEraseAt: (Vec2, Boolean) -> Unit,
  onSetEraserTarget: (EraserTarget) -> Unit,
  onSetEraserRadius: (Float) -> Unit,
  onAddBone: (Vec2, Vec2) -> Unit,
  onSelectBone: (String?) -> Unit,
  onPoseBoneToTarget: (String, Vec2, Boolean) -> Unit,
  onSelectLayer: (String) -> Unit,
  onSelectReferencePhoto: (Boolean) -> Unit,
  onMoveReferencePhotoBy: (Vec2) -> Unit,
  onSetReferencePhotoScale: (Float) -> Unit,
  onSetReferencePhotoRotation: (Float) -> Unit,
  onPickEyedropperAt: (Vec2) -> Unit,
  onPanBy: (Vec2) -> Unit,
  onZoomBy: (Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  val latestState by rememberUpdatedState(state)
  val density = LocalDensity.current
  val hitRadiusScreenPx = with(density) { 22.dp.toPx() }
  val doubleTapSlopPx = with(density) { 28.dp.toPx() }

  var boneDraft by remember { mutableStateOf<Pair<Vec2, Vec2>?>(null) }
  var eraserCursorScreen by remember { mutableStateOf<Offset?>(null) }

  // Double-tap tracker across gestures
  var lastTapTimeMs by remember { mutableStateOf(0L) }
  var lastTapScreenPos by remember { mutableStateOf(Offset.Zero) }

  val posedBones =
    remember(state.project.bones, state.project.keyframes, state.currentTimeMs, state.liveBonePoses) {
      val poses =
        if (state.liveBonePoses.isNotEmpty()) state.liveBonePoses
        else VectorMath.interpolateBonePoses(state.project.bones, state.project.keyframes, state.currentTimeMs)
      VectorMath.resolveBones(state.project.bones, poses)
    }

  Box(
    modifier =
      modifier
        .background(Color(0xFF131316))
        .testTag("rig_canvas"),
  ) {
    Canvas(
      modifier =
        Modifier
          .fillMaxSize()
          .pointerInput(Unit) {
            awaitEachGesture {
              val firstDown = awaitFirstDown(requireUnconsumed = false)
              val downTime = System.currentTimeMillis()
              val downScreen = firstDown.position
              val s = latestState
              val center = Offset(size.width / 2f + s.panOffset.x, size.height / 2f + s.panOffset.y)

              fun toStage(scr: Offset): Vec2 = Vec2((scr.x - center.x) / s.zoom, (scr.y - center.y) / s.zoom)
              fun toScreen(stg: Vec2): Offset = Offset(center.x + stg.x * s.zoom, center.y + stg.y * s.zoom)

              val downStage = toStage(downScreen)
              if (s.isEyedropperActive) {
                firstDown.consume()
                onPickEyedropperAt(downStage)
                return@awaitEachGesture
              }

              val isDoubleTap =
                (downTime - lastTapTimeMs) < 340L &&
                  hypot(downScreen.x - lastTapScreenPos.x, downScreen.y - lastTapScreenPos.y) < doubleTapSlopPx

              val currentPoses =
                if (s.liveBonePoses.isNotEmpty()) s.liveBonePoses
                else VectorMath.interpolateBonePoses(s.project.bones, s.project.keyframes, s.currentTimeMs)
              val currentResolvedBones = VectorMath.resolveBones(s.project.bones, currentPoses)

              // Hit testing
              var dragTarget = DragTarget.NONE
              var targetLayerId = ""
              var targetPointId = ""
              var targetBoneId = ""
              var moved = false
              var transactionStarted = false
              var freehandList = mutableListOf(downStage)
              var shapeStart = downStage
              var lastEraseStage: Vec2? = null

              fun ensureTransaction() {
                if (!transactionStarted) {
                  transactionStarted = true
                  onBeginTransaction()
                }
              }

              if (s.activeTool == ActiveTool.ERASER) {
                dragTarget = DragTarget.ERASE_STROKE
                eraserCursorScreen = downScreen
                lastEraseStage = downStage
                ensureTransaction()
                onEraseAt(downStage, false)
              }

              val renderables = collectRenderableShapes(s)
              val refImg = s.referencePhotoBitmap
              val canInteractRef =
                s.activeTool == ActiveTool.SELECT &&
                  refImg != null &&
                  s.project.referencePhotoVisible &&
                  !s.project.referencePhotoLocked

              val refCenterStage = s.project.referencePhotoOffset
              val refRotDeg = s.project.referencePhotoRotationDeg
              val refFitScale =
                if (refImg != null) {
                  min(s.project.stageWidth / refImg.width.toFloat(), s.project.stageHeight / refImg.height.toFloat())
                } else 1f
              val refHalfW = if (refImg != null) refImg.width * refFitScale * s.project.referencePhotoScale * 0.5f else 0f
              val refHalfH = if (refImg != null) refImg.height * refFitScale * s.project.referencePhotoScale * 0.5f else 0f
              var initialRefScale = s.project.referencePhotoScale
              var initialRefScaleDist = 1f
              var initialRefRotDeg = s.project.referencePhotoRotationDeg
              var initialRefRotAngle = 0f

              // 0. Check selected Reference Photo corner scale & rotate handles first (Select tool only)
              if (canInteractRef && s.isReferencePhotoSelected) {
                val rotHandleStage = refCenterStage + Vec2(0f, -refHalfH - 26f / s.zoom).rotateDeg(refRotDeg)
                val rotHandleScreen = toScreen(rotHandleStage)
                if (hypot(downScreen.x - rotHandleScreen.x, downScreen.y - rotHandleScreen.y) <= hitRadiusScreenPx) {
                  dragTarget = DragTarget.ROTATE_REF_PHOTO
                  initialRefRotDeg = refRotDeg
                  initialRefRotAngle = (downStage - refCenterStage).angleDeg()
                } else {
                  val corners =
                    listOf(
                      Vec2(-refHalfW, -refHalfH),
                      Vec2(refHalfW, -refHalfH),
                      Vec2(refHalfW, refHalfH),
                      Vec2(-refHalfW, refHalfH),
                    )
                  for (cLocal in corners) {
                    val cScreen = toScreen(refCenterStage + cLocal.rotateDeg(refRotDeg))
                    if (hypot(downScreen.x - cScreen.x, downScreen.y - cScreen.y) <= hitRadiusScreenPx) {
                      dragTarget = DragTarget.SCALE_REF_PHOTO
                      initialRefScale = s.project.referencePhotoScale
                      initialRefScaleDist = refCenterStage.distanceTo(downStage).coerceAtLeast(8f)
                      break
                    }
                  }
                }
              }

              // 1. Check Bezier handles on selected point / selected layer (if in DRAW or SELECT)
              val allowVectorHit = s.activeTool != ActiveTool.BONE && s.activeTool != ActiveTool.ERASER
              if (dragTarget == DragTarget.NONE && allowVectorHit && (s.editorMode == EditorMode.DRAW || s.activeTool == ActiveTool.SELECT || s.activeTool == ActiveTool.PEN)) {
                val activeRenderable = renderables.find { it.layer.id == s.selectedLayerId && !it.isEffectivelyLocked }
                if (activeRenderable != null) {
                  val activeLayer = activeRenderable.layer
                  val posedPts = VectorMath.evaluatePosedPoints(activeLayer, currentResolvedBones)
                  val handleCandidates =
                    if (s.selectedPointId != null) {
                      posedPts.filter { it.id == s.selectedPointId } + posedPts.filter { it.id != s.selectedPointId }
                    } else posedPts

                  for (pt in handleCandidates) {
                    val hInScreen = toScreen(pt.pos + pt.handleIn)
                    val hOutScreen = toScreen(pt.pos + pt.handleOut)
                    if (pt.handleIn.length() > 1f && hypot(downScreen.x - hInScreen.x, downScreen.y - hInScreen.y) <= hitRadiusScreenPx) {
                      dragTarget = DragTarget.HANDLE_IN
                      targetLayerId = activeLayer.id
                      targetPointId = pt.id
                      onSelectPoint(activeLayer.id, pt.id)
                      break
                    }
                    if (pt.handleOut.length() > 1f && hypot(downScreen.x - hOutScreen.x, downScreen.y - hOutScreen.y) <= hitRadiusScreenPx) {
                      dragTarget = DragTarget.HANDLE_OUT
                      targetLayerId = activeLayer.id
                      targetPointId = pt.id
                      onSelectPoint(activeLayer.id, pt.id)
                      break
                    }
                  }
                }
              }

              // 2. Check Vector Points (blue circles)
              if (dragTarget == DragTarget.NONE && allowVectorHit &&
                (s.editorMode == EditorMode.DRAW || s.activeTool == ActiveTool.SELECT || s.activeTool == ActiveTool.PEN)
              ) {
                outer@ for (item in renderables.reversed()) {
                  if (item.isEffectivelyLocked) continue
                  val layer = item.layer
                  val posedPts = VectorMath.evaluatePosedPoints(layer, currentResolvedBones)
                  for (pt in posedPts) {
                    val ptScr = toScreen(pt.pos)
                    if (hypot(downScreen.x - ptScr.x, downScreen.y - ptScr.y) <= hitRadiusScreenPx) {
                      dragTarget = DragTarget.VECTOR_POINT
                      targetLayerId = layer.id
                      targetPointId = pt.id
                      onSelectPoint(layer.id, pt.id)
                      break@outer
                    }
                  }
                }
              }

              // 3. Check Bones when in ANIMATE mode or BONE tool
              if (dragTarget == DragTarget.NONE && s.showBones && (s.activeTool == ActiveTool.BONE || s.editorMode == EditorMode.ANIMATE)) {
                if (s.activeTool == ActiveTool.BONE) {
                  dragTarget = DragTarget.NEW_BONE
                  boneDraft = downStage to downStage
                } else {
                  val hitBone =
                    currentResolvedBones.values.minByOrNull { rb ->
                      VectorMath.perpendicularDistance(downStage, rb.worldHead, rb.worldTail)
                    }
                  if (hitBone != null &&
                    VectorMath.perpendicularDistance(downStage, hitBone.worldHead, hitBone.worldTail) * s.zoom <= hitRadiusScreenPx * 1.15f
                  ) {
                    targetBoneId = hitBone.bone.id
                    onSelectBone(targetBoneId)
                    val headDist = hitBone.worldHead.distanceTo(downStage) * s.zoom
                    dragTarget =
                      if (hitBone.bone.parentId == null && headDist <= hitRadiusScreenPx) DragTarget.BONE_HEAD
                      else DragTarget.BONE_TAIL
                  }
                }
              }

              // 4. Check Reference Photo body hit (Select tool only, behind drawings) or Shape/Move/Pen/Pan fallback
              val hitVectorLayerInSelect =
                if (dragTarget == DragTarget.NONE && s.activeTool == ActiveTool.SELECT) {
                  renderables.reversed().firstOrNull { item ->
                    val layer = item.layer
                    val posedPts = VectorMath.evaluatePosedPoints(layer, currentResolvedBones)
                    val segHit = VectorMath.findClosestSegment(posedPts, layer.isClosed, downStage)
                    if (segHit != null && segHit.third * s.zoom <= hitRadiusScreenPx) true
                    else isPointInBoundingBox(downStage, posedPts)
                  }
                } else null

              val hitRefBody =
                if (dragTarget == DragTarget.NONE && canInteractRef && hitVectorLayerInSelect == null) {
                  val localRef = (downStage - refCenterStage).rotateDeg(-refRotDeg)
                  abs(localRef.x) <= refHalfW && abs(localRef.y) <= refHalfH
                } else false

              if (dragTarget == DragTarget.NONE) {
                dragTarget =
                  when (s.activeTool) {
                    ActiveTool.LINE,
                    ActiveTool.RECTANGLE,
                    ActiveTool.ELLIPSE,
                    ActiveTool.FREEHAND -> {
                      shapeStart = downStage
                      DragTarget.NEW_SHAPE
                    }
                    ActiveTool.MOVE -> {
                      if (s.selectedLayerId != null) DragTarget.MOVE_LAYER else DragTarget.PAN_CANVAS
                    }
                    ActiveTool.BONE -> {
                      boneDraft = downStage to downStage
                      DragTarget.NEW_BONE
                    }
                    ActiveTool.ERASER -> DragTarget.ERASE_STROKE
                    ActiveTool.PEN -> DragTarget.NONE
                    ActiveTool.SELECT -> {
                      if (hitRefBody && (s.isReferencePhotoSelected || hitVectorLayerInSelect == null)) {
                        onSelectReferencePhoto(true)
                        DragTarget.MOVE_REF_PHOTO
                      } else {
                        DragTarget.PAN_CANVAS
                      }
                    }
                  }
              }

              // Drag / Multi-touch tracking loop
              var prevCentroid: Offset? = null
              var prevSpread = 0f

              while (true) {
                val event = awaitPointerEvent()
                val pressed = event.changes.filter { it.pressed }
                if (pressed.isEmpty()) break

                if (pressed.size >= 2) {
                  // Pinch-to-scale reference photo if selected with Select tool, otherwise pinch-zoom canvas
                  val p0 = pressed[0].position
                  val p1 = pressed[1].position
                  val centroid = Offset((p0.x + p1.x) * 0.5f, (p0.y + p1.y) * 0.5f)
                  val spread = hypot(p1.x - p0.x, p1.y - p0.y).coerceAtLeast(10f)
                  val liveS = latestState
                  val pinchRef =
                    liveS.isReferencePhotoSelected &&
                      liveS.activeTool == ActiveTool.SELECT &&
                      liveS.referencePhotoBitmap != null &&
                      liveS.project.referencePhotoVisible &&
                      !liveS.project.referencePhotoLocked
                  if (prevCentroid != null && prevSpread > 0f) {
                    val panDelta = centroid - prevCentroid!!
                    val zoomFactor = spread / prevSpread
                    if (pinchRef) {
                      onMoveReferencePhotoBy(Vec2(panDelta.x / liveS.zoom, panDelta.y / liveS.zoom))
                      if (abs(zoomFactor - 1f) > 0.004f) {
                        onSetReferencePhotoScale(liveS.project.referencePhotoScale * zoomFactor)
                      }
                    } else {
                      onPanBy(Vec2(panDelta.x, panDelta.y))
                      if (abs(zoomFactor - 1f) > 0.004f) {
                        onZoomBy(zoomFactor)
                      }
                    }
                  }
                  prevCentroid = centroid
                  prevSpread = spread
                  moved = true
                  boneDraft = null
                  onUpdateShapePreview(null)
                  pressed.forEach { it.consume() }
                  continue
                }

                prevCentroid = null
                prevSpread = 0f
                val change = pressed.first()
                val curScreen = change.position
                val deltaScreen = change.positionChange()
                if (hypot(curScreen.x - downScreen.x, curScreen.y - downScreen.y) > 7f) {
                  moved = true
                }

                val liveS = latestState
                val liveCenter = Offset(size.width / 2f + liveS.panOffset.x, size.height / 2f + liveS.panOffset.y)
                val curStage = Vec2((curScreen.x - liveCenter.x) / liveS.zoom, (curScreen.y - liveCenter.y) / liveS.zoom)

                if (moved) {
                  change.consume()
                  when (dragTarget) {
                    DragTarget.HANDLE_IN -> {
                      ensureTransaction()
                      onMoveBezierHandle(targetLayerId, targetPointId, true, curStage)
                    }
                    DragTarget.HANDLE_OUT -> {
                      ensureTransaction()
                      onMoveBezierHandle(targetLayerId, targetPointId, false, curStage)
                    }
                    DragTarget.VECTOR_POINT -> {
                      ensureTransaction()
                      onMovePointTo(targetLayerId, targetPointId, curStage)
                    }
                    DragTarget.BONE_HEAD -> {
                      ensureTransaction()
                      onPoseBoneToTarget(targetBoneId, curStage, true)
                    }
                    DragTarget.BONE_TAIL -> {
                      ensureTransaction()
                      onPoseBoneToTarget(targetBoneId, curStage, false)
                    }
                    DragTarget.NEW_BONE -> {
                      boneDraft = downStage to curStage
                    }
                    DragTarget.NEW_SHAPE -> {
                      if (liveS.activeTool == ActiveTool.FREEHAND) {
                        freehandList.add(curStage)
                        onUpdateShapePreview(ShapePreview(liveS.activeTool, shapeStart, curStage, freehandList.toList()))
                      } else {
                        onUpdateShapePreview(ShapePreview(liveS.activeTool, shapeStart, curStage))
                      }
                    }
                    DragTarget.MOVE_LAYER -> {
                      val lid = liveS.selectedLayerId
                      if (lid != null) {
                        ensureTransaction()
                        onMoveLayerBy(lid, Vec2(deltaScreen.x / liveS.zoom, deltaScreen.y / liveS.zoom))
                      }
                    }
                    DragTarget.MOVE_REF_PHOTO -> {
                      onMoveReferencePhotoBy(Vec2(deltaScreen.x / liveS.zoom, deltaScreen.y / liveS.zoom))
                    }
                    DragTarget.SCALE_REF_PHOTO -> {
                      val curDist = liveS.project.referencePhotoOffset.distanceTo(curStage).coerceAtLeast(8f)
                      onSetReferencePhotoScale(initialRefScale * (curDist / initialRefScaleDist))
                    }
                    DragTarget.ROTATE_REF_PHOTO -> {
                      val curAngle = (curStage - liveS.project.referencePhotoOffset).angleDeg()
                      val deltaAngle = VectorMath.shortestAngleDelta(initialRefRotAngle, curAngle)
                      onSetReferencePhotoRotation(initialRefRotDeg + deltaAngle)
                    }
                    DragTarget.ERASE_STROKE -> {
                      eraserCursorScreen = curScreen
                      val prev = lastEraseStage ?: downStage
                      val step = (liveS.eraserRadius * 0.4f / liveS.zoom).coerceAtLeast(3f)
                      val dist = prev.distanceTo(curStage)
                      if (dist >= step) {
                        val count = (dist / step).toInt().coerceIn(1, 20)
                        for (k in 1..count) {
                          val pt = prev.lerp(curStage, k / count.toFloat())
                          onEraseAt(pt, false)
                        }
                        lastEraseStage = curStage
                      }
                    }
                    DragTarget.PAN_CANVAS -> {
                      onPanBy(Vec2(deltaScreen.x, deltaScreen.y))
                    }
                    DragTarget.NONE -> Unit
                  }
                } else if (dragTarget == DragTarget.ERASE_STROKE) {
                  eraserCursorScreen = curScreen
                }
              }

              eraserCursorScreen = null
              lastEraseStage = null

              // Pointer UP handling
              if (!moved) {
                when {
                  s.activeTool == ActiveTool.ERASER -> Unit
                  dragTarget == DragTarget.VECTOR_POINT -> {
                    val activeLayer = s.activeDrawingLayerId?.let { id -> s.project.layers.find { it.id == id } }
                    val isClosingPenTap =
                      s.activeTool == ActiveTool.PEN &&
                        activeLayer != null &&
                        activeLayer.id == targetLayerId &&
                        activeLayer.points.size >= 3 &&
                        activeLayer.points.firstOrNull()?.id == targetPointId
                    if (isClosingPenTap) {
                      onAddPenPoint(downStage)
                    } else if (isDoubleTap) {
                      onTogglePointSharpSmooth(targetLayerId, targetPointId)
                      lastTapTimeMs = 0L
                    } else {
                      lastTapTimeMs = downTime
                      lastTapScreenPos = downScreen
                    }
                  }
                  s.activeTool == ActiveTool.PEN -> {
                    if (isDoubleTap && s.selectedLayerId != null && onInsertPointOnSegment(s.selectedLayerId, downStage)) {
                      lastTapTimeMs = 0L
                    } else {
                      onAddPenPoint(downStage)
                      lastTapTimeMs = downTime
                      lastTapScreenPos = downScreen
                    }
                  }
                  s.activeTool == ActiveTool.SELECT -> {
                    if (isDoubleTap && s.selectedLayerId != null && onInsertPointOnSegment(s.selectedLayerId, downStage)) {
                      lastTapTimeMs = 0L
                    } else {
                      if (hitVectorLayerInSelect != null) {
                        onSelectLayer(hitVectorLayerInSelect.layer.id)
                      } else if (hitRefBody) {
                        onSelectReferencePhoto(true)
                      } else {
                        onSelectReferencePhoto(false)
                      }
                      lastTapTimeMs = downTime
                      lastTapScreenPos = downScreen
                    }
                  }
                }
              } else {
                // Commit drag previews
                if (dragTarget == DragTarget.NEW_BONE) {
                  boneDraft?.let { (h, t) -> onAddBone(h, t) }
                  boneDraft = null
                } else if (dragTarget == DragTarget.NEW_SHAPE) {
                  latestState.shapePreview?.let { onCommitShapePreview(it) }
                  onUpdateShapePreview(null)
                }
              }
            }
          },
    ) {
      val center = Offset(size.width / 2f + state.panOffset.x, size.height / 2f + state.panOffset.y)
      val zoom = state.zoom

      fun stgToScr(p: Vec2): Offset = Offset(center.x + p.x * zoom, center.y + p.y * zoom)

      // 1. Background Grid
      if (state.showGrid) {
        drawStageGrid(center = center, zoom = zoom)
      }

      // 2. Reference Photo (ALWAYS behind drawings & bones; supports offset, scale, rotation, opacity)
      val halfW = state.project.stageWidth * 0.5f * zoom
      val halfH = state.project.stageHeight * 0.5f * zoom
      val refImg = state.referencePhotoBitmap
      if (refImg != null && state.project.referencePhotoVisible) {
        val fitScale = min((halfW * 2f) / refImg.width.toFloat(), (halfH * 2f) / refImg.height.toFloat())
        val drawW = (refImg.width * fitScale * state.project.referencePhotoScale).roundToInt().coerceAtLeast(1)
        val drawH = (refImg.height * fitScale * state.project.referencePhotoScale).roundToInt().coerceAtLeast(1)
        val refCenterScr = stgToScr(state.project.referencePhotoOffset)
        withTransform({
          translate(left = refCenterScr.x, top = refCenterScr.y)
          rotate(degrees = state.project.referencePhotoRotationDeg, pivot = Offset.Zero)
        }) {
          drawImage(
            image = refImg,
            dstOffset = IntOffset(-(drawW * 0.5f).roundToInt(), -(drawH * 0.5f).roundToInt()),
            dstSize = IntSize(drawW, drawH),
            alpha = state.project.referencePhotoOpacity,
          )
        }
      }

      // 3. Yellow Stage Border (matches Rigster screenshot!)
      drawRect(
        color = StudioYellow,
        topLeft = Offset(center.x - halfW, center.y - halfH),
        size = Size(halfW * 2f, halfH * 2f),
        style = Stroke(width = 2.dp.toPx()),
      )

      // 3. Center Crosshair
      val crossLen = 14.dp.toPx()
      drawLine(
        color = Color(0x66FFFFFF),
        start = Offset(center.x - crossLen, center.y),
        end = Offset(center.x + crossLen, center.y),
        strokeWidth = 1.2.dp.toPx(),
      )
      drawLine(
        color = Color(0x66FFFFFF),
        start = Offset(center.x, center.y - crossLen),
        end = Offset(center.x, center.y + crossLen),
        strokeWidth = 1.2.dp.toPx(),
      )

      // 4. Render Vector Layers & Active Switch Layer Shapes (with Opacity)
      val renderables = collectRenderableShapes(state)
      renderables.forEachIndexed { idx, item ->
        val layer = item.layer
        val alpha = item.effectiveOpacity
        if (layer.points.isEmpty() || alpha <= 0.005f) return@forEachIndexed
        val depthShift = if (state.is3dDepthPreview) Vec2(idx * 10f, -idx * 8f) else Vec2.Zero
        val posedPts = VectorMath.evaluatePosedPoints(layer, posedBones).map { it.copy(pos = it.pos + depthShift) }

        if (posedPts.size >= 2) {
          val path = buildCubicVectorPath(posedPts, layer.isClosed) { stgToScr(it) }
          layer.fillColorArgb?.let { fillArgb ->
            if (layer.isClosed) {
              val c = Color(fillArgb)
              drawPath(path = path, color = c.copy(alpha = c.alpha * alpha))
            }
          }
          val sc = Color(layer.strokeColorArgb)
          drawPath(
            path = path,
            color = sc.copy(alpha = sc.alpha * alpha),
            style =
              Stroke(
                width = (layer.strokeWidth * zoom).coerceAtLeast(1.5f),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
              ),
          )
        }

        // Mesh binding links (point -> bound bone head)
        if (state.showMeshLinks) {
          posedPts.forEach { pt ->
            val rb = pt.boundBoneId?.let { posedBones[it] } ?: return@forEach
            val boneMid = rb.worldHead.lerp(rb.worldTail, 0.5f)
            drawLine(
              color = StudioTeal.copy(alpha = 0.55f),
              start = stgToScr(pt.pos),
              end = stgToScr(boneMid),
              strokeWidth = 1.dp.toPx(),
              pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)),
            )
          }
        }

        // Draw Vector Point Handles (blue circles) & Bezier Control Handles for active/selected layer
        val showLayerHandles = layer.id == state.selectedLayerId || layer.id == state.activeDrawingLayerId
        if (showLayerHandles) {
          drawLayerHandles(
            points = posedPts,
            selectedPointId = state.selectedPointId,
            toScreen = ::stgToScr,
          )
        }
      }

      // 5. Render Shape Preview while dragging
      state.shapePreview?.let { preview ->
        drawShapePreview(preview, state, ::stgToScr)
      }

      // 6. Render Bones Overlay
      if (state.showBones) {
        val emphasizeBones = state.editorMode == EditorMode.ANIMATE || state.activeTool == ActiveTool.BONE
        posedBones.values.forEach { rb ->
          drawRigBone(
            rb = rb,
            isSelected = rb.bone.id == state.selectedBoneId,
            emphasize = emphasizeBones,
            toScreen = ::stgToScr,
          )
        }
      }

      // 7. Render Bone Creation Draft
      boneDraft?.let { (head, tail) ->
        val p1 = stgToScr(head)
        val p2 = stgToScr(tail)
        drawLine(color = StudioYellow, start = p1, end = p2, strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(color = StudioYellow, radius = 6.dp.toPx(), center = p1)
        drawCircle(color = StudioTeal, radius = 5.dp.toPx(), center = p2)
      }

      // 8. Reference Photo Selection Box + Scale Corners + Rotate Handle (Select mode, unlocked)
      if (refImg != null &&
        state.project.referencePhotoVisible &&
        !state.project.referencePhotoLocked &&
        state.isReferencePhotoSelected &&
        state.activeTool == ActiveTool.SELECT
      ) {
        val fitStageScale = min(state.project.stageWidth / refImg.width.toFloat(), state.project.stageHeight / refImg.height.toFloat())
        val refHalfW = refImg.width * fitStageScale * state.project.referencePhotoScale * 0.5f
        val refHalfH = refImg.height * fitStageScale * state.project.referencePhotoScale * 0.5f
        val rot = state.project.referencePhotoRotationDeg
        val refCenterStage = state.project.referencePhotoOffset
        val corners =
          listOf(
            stgToScr(refCenterStage + Vec2(-refHalfW, -refHalfH).rotateDeg(rot)),
            stgToScr(refCenterStage + Vec2(refHalfW, -refHalfH).rotateDeg(rot)),
            stgToScr(refCenterStage + Vec2(refHalfW, refHalfH).rotateDeg(rot)),
            stgToScr(refCenterStage + Vec2(-refHalfW, refHalfH).rotateDeg(rot)),
          )
        val boxPath =
          Path().apply {
            moveTo(corners[0].x, corners[0].y)
            lineTo(corners[1].x, corners[1].y)
            lineTo(corners[2].x, corners[2].y)
            lineTo(corners[3].x, corners[3].y)
            close()
          }
        drawPath(
          path = boxPath,
          color = StudioTeal,
          style = Stroke(width = 1.6.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f))),
        )
        val topMid = stgToScr(refCenterStage + Vec2(0f, -refHalfH).rotateDeg(rot))
        val rotHandle = stgToScr(refCenterStage + Vec2(0f, -refHalfH - 26f / zoom).rotateDeg(rot))
        drawLine(color = StudioYellow, start = topMid, end = rotHandle, strokeWidth = 1.8.dp.toPx())
        drawCircle(color = StudioYellow, radius = 7.dp.toPx(), center = rotHandle)
        drawCircle(color = StudioBg, radius = 3.dp.toPx(), center = rotHandle)
        corners.forEach { corner ->
          drawCircle(color = Color.White, radius = 6.5.dp.toPx(), center = corner)
          drawCircle(color = StudioTeal, radius = 5.dp.toPx(), center = corner)
        }
      }

      // 9. Live Eraser Brush Ring while dragging/tapping
      if (state.activeTool == ActiveTool.ERASER) {
        eraserCursorScreen?.let { cursor ->
          drawCircle(
            color = StudioRed.copy(alpha = 0.16f),
            radius = state.eraserRadius,
            center = cursor,
          )
          drawCircle(
            color = StudioRed.copy(alpha = 0.85f),
            radius = state.eraserRadius,
            center = cursor,
            style = Stroke(width = 1.8.dp.toPx()),
          )
        }
      }
    }

    // Subtle floating mode/tool hint pill + Eraser mode controls in top-left of canvas
    Column(
      modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
      verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      val toolLabel =
        when {
          state.isEyedropperActive -> "Eyedropper: Tap anywhere on canvas or photo to pick color"
          state.activeTool == ActiveTool.ERASER -> {
            val modeText =
              when (state.eraserTarget) {
                EraserTarget.BOTH -> "Draw + Bones"
                EraserTarget.DRAWING -> "Draw Only"
                EraserTarget.BONES -> "Bones Only"
              }
            "Eraser ($modeText): Tap or drag across strokes & bones"
          }
          state.activeDrawingLayerId != null -> "Tap points • Tap 1st dot to close • ✓ finish"
          state.isReferencePhotoSelected && state.activeTool == ActiveTool.SELECT -> "Ref Photo: Drag move • Pinch/corners scale • Top dot rotate"
          state.activeTool == ActiveTool.PEN -> "Pen: Tap points • 2xTap line/point"
          state.activeTool == ActiveTool.BONE -> "Bone: Drag on canvas to add bone"
          state.editorMode == EditorMode.ANIMATE -> "Animate: Drag bones to pose • Tap dots to edit"
          else -> "Draw: Drag blue dots & Bezier handles"
        }
      Text(
        text = toolLabel,
        color = StudioText.copy(alpha = 0.78f),
        fontSize = 10.sp,
        fontWeight = FontWeight.Medium,
        modifier =
          Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(StudioPanel.copy(alpha = 0.72f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
      )

      if (state.activeTool == ActiveTool.ERASER) {
        Row(
          modifier =
            Modifier
              .clip(RoundedCornerShape(8.dp))
              .background(StudioPanel.copy(alpha = 0.92f))
              .border(1.dp, StudioBorder, RoundedCornerShape(8.dp))
              .padding(horizontal = 6.dp, vertical = 4.dp)
              .testTag("eraser_controls_bar"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          val targets =
            listOf(
              EraserTarget.BOTH to "Both",
              EraserTarget.DRAWING to "Draw",
              EraserTarget.BONES to "Bones",
            )
          targets.forEach { (target, label) ->
            val selected = state.eraserTarget == target
            Box(
              modifier =
                Modifier
                  .clip(RoundedCornerShape(6.dp))
                  .background(if (selected) StudioRed.copy(alpha = 0.22f) else StudioElevated)
                  .border(1.dp, if (selected) StudioRed else StudioBorder, RoundedCornerShape(6.dp))
                  .clickable { onSetEraserTarget(target) }
                  .padding(horizontal = 7.dp, vertical = 3.dp)
                  .testTag("eraser_target_${label.lowercase()}"),
            ) {
              Text(
                text = label,
                color = if (selected) StudioRed else StudioText,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
              )
            }
          }

          val sizes = listOf(20f to "S", 32f to "M", 52f to "L")
          sizes.forEach { (rad, szLabel) ->
            val selected = abs(state.eraserRadius - rad) < 5f
            Box(
              modifier =
                Modifier
                  .clip(CircleShape)
                  .background(if (selected) StudioTealMuted else StudioElevated)
                  .border(1.dp, if (selected) StudioTeal else StudioBorder, CircleShape)
                  .clickable { onSetEraserRadius(rad) }
                  .padding(horizontal = 6.dp, vertical = 3.dp)
                  .testTag("eraser_size_${szLabel.lowercase()}"),
            ) {
              Text(
                text = szLabel,
                color = if (selected) StudioTeal else StudioMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }
    }
  }
}

private fun isPointInBoundingBox(p: Vec2, pts: List<VectorPoint>): Boolean {
  if (pts.isEmpty()) return false
  val minX = pts.minOf { it.pos.x }
  val maxX = pts.maxOf { it.pos.x }
  val minY = pts.minOf { it.pos.y }
  val maxY = pts.maxOf { it.pos.y }
  return p.x in minX..maxX && p.y in minY..maxY
}

private fun buildCubicVectorPath(
  points: List<VectorPoint>,
  isClosed: Boolean,
  toScreen: (Vec2) -> Offset,
): Path {
  val path = Path()
  val first = toScreen(points[0].pos)
  path.moveTo(first.x, first.y)
  val segCount = if (isClosed) points.size else points.size - 1
  for (i in 0 until segCount) {
    val a = points[i]
    val b = points[(i + 1) % points.size]
    val c1 = toScreen(a.pos + a.handleOut)
    val c2 = toScreen(b.pos + b.handleIn)
    val end = toScreen(b.pos)
    path.cubicTo(c1.x, c1.y, c2.x, c2.y, end.x, end.y)
  }
  if (isClosed) path.close()
  return path
}

private fun DrawScope.drawStageGrid(center: Offset, zoom: Float) {
  val minorStep = 20f * zoom
  val majorStep = 100f * zoom
  if (minorStep >= 6f) {
    val startX = center.x % minorStep
    var x = startX
    while (x < size.width) {
      drawLine(Color(0xFF1C1C22), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
      x += minorStep
    }
    val startY = center.y % minorStep
    var y = startY
    while (y < size.height) {
      drawLine(Color(0xFF1C1C22), Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
      y += minorStep
    }
  }
  if (majorStep >= 12f) {
    val startX = center.x % majorStep
    var x = startX
    while (x < size.width) {
      drawLine(Color(0xFF26262F), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.2f)
      x += majorStep
    }
    val startY = center.y % majorStep
    var y = startY
    while (y < size.height) {
      drawLine(Color(0xFF26262F), Offset(0f, y), Offset(size.width, y), strokeWidth = 1.2f)
      y += majorStep
    }
  }
}

private fun DrawScope.drawLayerHandles(
  points: List<VectorPoint>,
  selectedPointId: String?,
  toScreen: (Vec2) -> Offset,
) {
  val nodeRadius = 6.5.dp.toPx()
  val handleRadius = 4.2.dp.toPx()

  points.forEach { pt ->
    val scrPos = toScreen(pt.pos)
    val isSelected = pt.id == selectedPointId

    // Bezier handles (shown prominently on selected point, and subtly if handles exist)
    if (isSelected || pt.handleIn.length() > 1f || pt.handleOut.length() > 1f) {
      val showGuides = isSelected || selectedPointId == null
      if (showGuides) {
        if (pt.handleIn.length() > 1f || isSelected) {
          val hIn = toScreen(pt.pos + pt.handleIn)
          drawLine(
            color = if (isSelected) StudioCyan else StudioBlue.copy(alpha = 0.45f),
            start = scrPos,
            end = hIn,
            strokeWidth = 1.2.dp.toPx(),
          )
          drawCircle(
            color = if (isSelected) StudioCyan else Color(0xFF93C5FD),
            radius = handleRadius,
            center = hIn,
          )
          drawCircle(
            color = StudioBg,
            radius = handleRadius * 0.45f,
            center = hIn,
          )
        }
        if (pt.handleOut.length() > 1f || isSelected) {
          val hOut = toScreen(pt.pos + pt.handleOut)
          drawLine(
            color = if (isSelected) StudioCyan else StudioBlue.copy(alpha = 0.45f),
            start = scrPos,
            end = hOut,
            strokeWidth = 1.2.dp.toPx(),
          )
          drawCircle(
            color = if (isSelected) StudioCyan else Color(0xFF93C5FD),
            radius = handleRadius,
            center = hOut,
          )
          drawCircle(
            color = StudioBg,
            radius = handleRadius * 0.45f,
            center = hOut,
          )
        }
      }
    }

    // Blue Circle Node Handle (square ring indicator if SHARP mode)
    if (isSelected) {
      drawCircle(color = StudioYellow, radius = nodeRadius + 2.5.dp.toPx(), center = scrPos)
    }
    drawCircle(color = Color.White, radius = nodeRadius + 1.2.dp.toPx(), center = scrPos)
    drawCircle(color = StudioBlue, radius = nodeRadius, center = scrPos)
    if (pt.mode == PointMode.SHARP) {
      drawCircle(color = Color.White, radius = 2.dp.toPx(), center = scrPos)
    }
  }
}

private fun DrawScope.drawShapePreview(
  preview: ShapePreview,
  state: RigUiState,
  toScreen: (Vec2) -> Offset,
) {
  val strokeColor = Color(state.strokeColorArgb)
  val p1 = toScreen(preview.start)
  val p2 = toScreen(preview.current)
  when (preview.tool) {
    ActiveTool.LINE -> {
      drawLine(color = strokeColor, start = p1, end = p2, strokeWidth = 2.5.dp.toPx(), cap = StrokeCap.Round)
    }
    ActiveTool.RECTANGLE -> {
      val left = minOf(p1.x, p2.x)
      val top = minOf(p1.y, p2.y)
      val w = abs(p2.x - p1.x)
      val h = abs(p2.y - p1.y)
      drawRect(color = strokeColor, topLeft = Offset(left, top), size = Size(w, h), style = Stroke(2.dp.toPx()))
    }
    ActiveTool.ELLIPSE -> {
      val left = minOf(p1.x, p2.x)
      val top = minOf(p1.y, p2.y)
      val w = abs(p2.x - p1.x)
      val h = abs(p2.y - p1.y)
      drawOval(color = strokeColor, topLeft = Offset(left, top), size = Size(w, h), style = Stroke(2.dp.toPx()))
    }
    ActiveTool.FREEHAND -> {
      if (preview.freehandPoints.size >= 2) {
        val path = Path()
        val start = toScreen(preview.freehandPoints.first())
        path.moveTo(start.x, start.y)
        preview.freehandPoints.drop(1).forEach {
          val scr = toScreen(it)
          path.lineTo(scr.x, scr.y)
        }
        drawPath(path = path, color = strokeColor, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
      }
    }
    else -> Unit
  }
}

private fun DrawScope.drawRigBone(
  rb: ResolvedBone,
  isSelected: Boolean,
  emphasize: Boolean,
  toScreen: (Vec2) -> Offset,
) {
  val head = toScreen(rb.worldHead)
  val tail = toScreen(rb.worldTail)
  val dx = tail.x - head.x
  val dy = tail.y - head.y
  val len = hypot(dx, dy).coerceAtLeast(1f)
  val nx = -dy / len
  val ny = dx / len
  val wide = (len * 0.14f).coerceIn(5.dp.toPx(), 12.dp.toPx())
  val shoulder = Offset(head.x + dx * 0.2f, head.y + dy * 0.2f)

  val bonePath =
    Path().apply {
      moveTo(head.x, head.y)
      lineTo(shoulder.x + nx * wide, shoulder.y + ny * wide)
      lineTo(tail.x, tail.y)
      lineTo(shoulder.x - nx * wide, shoulder.y - ny * wide)
      close()
    }

  val baseColor = if (isSelected) StudioYellow else Color(rb.bone.colorArgb)
  val alpha = if (emphasize) 0.55f else 0.25f
  drawPath(path = bonePath, color = baseColor.copy(alpha = alpha * 0.45f))
  drawPath(
    path = bonePath,
    color = baseColor.copy(alpha = alpha + 0.3f),
    style = Stroke(width = if (isSelected) 2.2.dp.toPx() else 1.4.dp.toPx(), join = StrokeJoin.Round),
  )
  drawCircle(color = baseColor.copy(alpha = 0.9f), radius = 5.dp.toPx(), center = head)
  drawCircle(color = StudioBg, radius = 2.dp.toPx(), center = head)
  drawCircle(color = baseColor.copy(alpha = 0.9f), radius = 3.5.dp.toPx(), center = tail)
}
