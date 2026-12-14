package com.moto1.rig.engine

import com.moto1.rig.model.PointMode
import com.moto1.rig.model.ResolvedBone
import com.moto1.rig.model.SwitchKind
import com.moto1.rig.model.SwitchLayerGroup
import com.moto1.rig.model.SwitchVariant
import com.moto1.rig.model.Vec2
import com.moto1.rig.model.VectorPoint
import com.moto1.rig.model.VectorShapeLayer

object SwitchPresets {

  fun createDefaultEyesAndMouth(restBones: Map<String, ResolvedBone>): List<SwitchLayerGroup> {
    return listOf(
      createEyesGroup(restBones),
      createMouthGroup(restBones),
    )
  }

  fun createEyesGroup(restBones: Map<String, ResolvedBone>): SwitchLayerGroup {
    val leftCx = -42f
    val rightCx = 42f
    val eyeY = -18f

    fun bindShapes(shapes: List<VectorShapeLayer>): List<VectorShapeLayer> =
      shapes.map { VectorMath.bindLayerToNearestBones(it, restBones) }

    fun eyeCircle(name: String, cx: Float, cy: Float, rx: Float, ry: Float, fill: Long?, stroke: Long, width: Float): VectorShapeLayer {
      return VectorShapeLayer(
        id = VectorMath.newId(),
        name = name,
        points = VectorMath.createSixPointOval(Vec2(cx, cy), rx, ry),
        isClosed = true,
        strokeColorArgb = stroke,
        strokeWidth = width,
        fillColorArgb = fill,
      )
    }

    fun arcLine(name: String, cx: Float, cy: Float, halfW: Float, bendY: Float): VectorShapeLayer {
      val pts =
        listOf(
          VectorPoint(
            id = VectorMath.newId(),
            pos = Vec2(cx - halfW, cy),
            handleIn = Vec2.Zero,
            handleOut = Vec2(halfW * 0.45f, bendY),
            mode = PointMode.SMOOTH,
          ),
          VectorPoint(
            id = VectorMath.newId(),
            pos = Vec2(cx, cy + bendY * 0.7f),
            handleIn = Vec2(-halfW * 0.35f, 0f),
            handleOut = Vec2(halfW * 0.35f, 0f),
            mode = PointMode.SMOOTH,
          ),
          VectorPoint(
            id = VectorMath.newId(),
            pos = Vec2(cx + halfW, cy),
            handleIn = Vec2(-halfW * 0.45f, bendY),
            handleOut = Vec2.Zero,
            mode = PointMode.SMOOTH,
          ),
        )
      return VectorShapeLayer(
        id = VectorMath.newId(),
        name = name,
        points = pts,
        isClosed = false,
        strokeColorArgb = 0xFF111827,
        strokeWidth = 3.5f,
        fillColorArgb = null,
      )
    }

    val openVariant =
      SwitchVariant(
        id = "v_eyes_open",
        name = "Open",
        shapes =
          bindShapes(
            listOf(
              eyeCircle("Left Eye", leftCx, eyeY, 17f, 20f, 0xFFF8FAFC, 0xFF111827, 2.8f),
              eyeCircle("Left Pupil", leftCx + 2f, eyeY, 7f, 8.5f, 0xFF111827, 0xFF111827, 1.5f),
              eyeCircle("Right Eye", rightCx, eyeY, 17f, 20f, 0xFFF8FAFC, 0xFF111827, 2.8f),
              eyeCircle("Right Pupil", rightCx + 2f, eyeY, 7f, 8.5f, 0xFF111827, 0xFF111827, 1.5f),
            )
          ),
      )

    val halfVariant =
      SwitchVariant(
        id = "v_eyes_half",
        name = "Half",
        shapes =
          bindShapes(
            listOf(
              eyeCircle("Left Eye Half", leftCx, eyeY + 3f, 17f, 10f, 0xFFF8FAFC, 0xFF111827, 2.8f),
              eyeCircle("Left Pupil Half", leftCx + 2f, eyeY + 3f, 6.5f, 5.5f, 0xFF111827, 0xFF111827, 1.5f),
              eyeCircle("Right Eye Half", rightCx, eyeY + 3f, 17f, 10f, 0xFFF8FAFC, 0xFF111827, 2.8f),
              eyeCircle("Right Pupil Half", rightCx + 2f, eyeY + 3f, 6.5f, 5.5f, 0xFF111827, 0xFF111827, 1.5f),
            )
          ),
      )

    val blinkVariant =
      SwitchVariant(
        id = "v_eyes_blink",
        name = "Blink",
        shapes =
          bindShapes(
            listOf(
              arcLine("Left Blink", leftCx, eyeY + 2f, 17f, 11f),
              arcLine("Right Blink", rightCx, eyeY + 2f, 17f, 11f),
            )
          ),
      )

    val winkVariant =
      SwitchVariant(
        id = "v_eyes_wink",
        name = "Wink",
        shapes =
          bindShapes(
            listOf(
              eyeCircle("Left Eye", leftCx, eyeY, 17f, 20f, 0xFFF8FAFC, 0xFF111827, 2.8f),
              eyeCircle("Left Pupil", leftCx + 2f, eyeY, 7f, 8.5f, 0xFF111827, 0xFF111827, 1.5f),
              arcLine("Right Wink", rightCx, eyeY + 2f, 17f, 10f),
            )
          ),
      )

    val happyVariant =
      SwitchVariant(
        id = "v_eyes_happy",
        name = "Happy",
        shapes =
          bindShapes(
            listOf(
              arcLine("Left Happy", leftCx, eyeY + 4f, 16f, -14f),
              arcLine("Right Happy", rightCx, eyeY + 4f, 16f, -14f),
            )
          ),
      )

    val wideVariant =
      SwitchVariant(
        id = "v_eyes_wide",
        name = "Wide",
        shapes =
          bindShapes(
            listOf(
              eyeCircle("Left Eye Wide", leftCx, eyeY - 2f, 21f, 24f, 0xFFF8FAFC, 0xFF111827, 2.8f),
              eyeCircle("Left Pupil Wide", leftCx, eyeY - 2f, 5f, 5.5f, 0xFF111827, 0xFF111827, 1.5f),
              eyeCircle("Right Eye Wide", rightCx, eyeY - 2f, 21f, 24f, 0xFFF8FAFC, 0xFF111827, 2.8f),
              eyeCircle("Right Pupil Wide", rightCx, eyeY - 2f, 5f, 5.5f, 0xFF111827, 0xFF111827, 1.5f),
            )
          ),
      )

    return SwitchLayerGroup(
      id = "sw_eyes",
      name = "Eyes",
      kind = SwitchKind.EYES,
      variants = listOf(openVariant, halfVariant, blinkVariant, winkVariant, happyVariant, wideVariant),
      activeVariantId = openVariant.id,
      isVisible = true,
      isLocked = false,
      opacity = 1f,
    )
  }

  fun createMouthGroup(restBones: Map<String, ResolvedBone>): SwitchLayerGroup {
    val cx = 0f
    val cy = 34f

    fun bindShapes(shapes: List<VectorShapeLayer>): List<VectorShapeLayer> =
      shapes.map { VectorMath.bindLayerToNearestBones(it, restBones) }

    fun openCurve(name: String, halfW: Float, bendY: Float): VectorShapeLayer {
      val pts =
        listOf(
          VectorPoint(VectorMath.newId(), Vec2(cx - halfW, cy), Vec2.Zero, Vec2(halfW * 0.45f, bendY * 0.8f), PointMode.SMOOTH),
          VectorPoint(VectorMath.newId(), Vec2(cx, cy + bendY * 0.7f), Vec2(-halfW * 0.35f, 0f), Vec2(halfW * 0.35f, 0f), PointMode.SMOOTH),
          VectorPoint(VectorMath.newId(), Vec2(cx + halfW, cy), Vec2(-halfW * 0.45f, bendY * 0.8f), Vec2.Zero, PointMode.SMOOTH),
        )
      return VectorShapeLayer(
        id = VectorMath.newId(),
        name = name,
        points = pts,
        isClosed = false,
        strokeColorArgb = 0xFF111827,
        strokeWidth = 3.5f,
        fillColorArgb = null,
      )
    }

    val neutralVariant =
      SwitchVariant(
        id = "v_mouth_neutral",
        name = "Neutral",
        shapes = bindShapes(listOf(openCurve("Mouth Neutral", 24f, 4f))),
      )

    val smileVariant =
      SwitchVariant(
        id = "v_mouth_smile",
        name = "Smile",
        shapes =
          bindShapes(
            listOf(
              VectorShapeLayer(
                id = VectorMath.newId(),
                name = "Mouth Smile",
                points =
                  listOf(
                    VectorPoint(VectorMath.newId(), Vec2(cx - 28f, cy - 4f), Vec2(0f, -2f), Vec2(10f, 16f), PointMode.SHARP),
                    VectorPoint(VectorMath.newId(), Vec2(cx, cy + 16f), Vec2(-14f, 0f), Vec2(14f, 0f), PointMode.SMOOTH),
                    VectorPoint(VectorMath.newId(), Vec2(cx + 28f, cy - 4f), Vec2(-10f, 16f), Vec2(0f, -2f), PointMode.SHARP),
                  ),
                isClosed = true,
                strokeColorArgb = 0xFF111827,
                strokeWidth = 2.8f,
                fillColorArgb = 0xFF991B1B,
              )
            )
          ),
      )

    val openAVariant =
      SwitchVariant(
        id = "v_mouth_a",
        name = "Open A",
        shapes =
          bindShapes(
            listOf(
              VectorShapeLayer(
                id = VectorMath.newId(),
                name = "Mouth Open A",
                points = VectorMath.createSixPointOval(Vec2(cx, cy + 4f), 22f, 18f),
                isClosed = true,
                strokeColorArgb = 0xFF111827,
                strokeWidth = 2.8f,
                fillColorArgb = 0xFF7F1D1D,
              ),
              VectorShapeLayer(
                id = VectorMath.newId(),
                name = "Tongue",
                points = VectorMath.createSixPointOval(Vec2(cx, cy + 13f), 12f, 6.5f),
                isClosed = true,
                strokeColorArgb = 0xFFDC2626,
                strokeWidth = 1.5f,
                fillColorArgb = 0xFFF87171,
              ),
            )
          ),
      )

    val ohVariant =
      SwitchVariant(
        id = "v_mouth_o",
        name = "Oh O",
        shapes =
          bindShapes(
            listOf(
              VectorShapeLayer(
                id = VectorMath.newId(),
                name = "Mouth Oh",
                points = VectorMath.createSixPointOval(Vec2(cx, cy + 3f), 11f, 13f),
                isClosed = true,
                strokeColorArgb = 0xFF111827,
                strokeWidth = 2.8f,
                fillColorArgb = 0xFF7F1D1D,
              )
            )
          ),
      )

    val grinVariant =
      SwitchVariant(
        id = "v_mouth_e",
        name = "Grin E",
        shapes =
          bindShapes(
            listOf(
              VectorShapeLayer(
                id = VectorMath.newId(),
                name = "Mouth Grin",
                points = VectorMath.createSixPointOval(Vec2(cx, cy + 2f), 28f, 10f),
                isClosed = true,
                strokeColorArgb = 0xFF111827,
                strokeWidth = 2.8f,
                fillColorArgb = 0xFFFFFFFF,
              )
            )
          ),
      )

    val sadVariant =
      SwitchVariant(
        id = "v_mouth_sad",
        name = "Sad",
        shapes = bindShapes(listOf(openCurve("Mouth Sad", 22f, -14f))),
      )

    return SwitchLayerGroup(
      id = "sw_mouth",
      name = "Mouth",
      kind = SwitchKind.MOUTH,
      variants = listOf(neutralVariant, smileVariant, openAVariant, ohVariant, grinVariant, sadVariant),
      activeVariantId = smileVariant.id,
      isVisible = true,
      isLocked = false,
      opacity = 1f,
    )
  }

  fun createCustomSwitchGroup(
    name: String,
    restBones: Map<String, ResolvedBone>,
  ): SwitchLayerGroup {
    val v1 =
      SwitchVariant(
        id = VectorMath.newId(),
        name = "State 1",
        shapes =
          listOf(
            VectorMath.bindLayerToNearestBones(
              VectorShapeLayer(
                id = VectorMath.newId(),
                name = "$name 1",
                points = VectorMath.createSixPointOval(Vec2(0f, -10f), 26f, 18f),
                isClosed = true,
                strokeColorArgb = 0xFF111827,
                strokeWidth = 2.8f,
                fillColorArgb = 0xFFFACC15,
              ),
              restBones,
            )
          ),
      )
    val v2 =
      SwitchVariant(
        id = VectorMath.newId(),
        name = "State 2",
        shapes =
          listOf(
            VectorMath.bindLayerToNearestBones(
              VectorShapeLayer(
                id = VectorMath.newId(),
                name = "$name 2",
                points = VectorMath.createSixPointOval(Vec2(0f, -10f), 18f, 26f),
                isClosed = true,
                strokeColorArgb = 0xFF111827,
                strokeWidth = 2.8f,
                fillColorArgb = 0xFF38BDF8,
              ),
              restBones,
            )
          ),
      )
    return SwitchLayerGroup(
      id = VectorMath.newId(),
      name = name,
      kind = SwitchKind.CUSTOM,
      variants = listOf(v1, v2),
      activeVariantId = v1.id,
      isVisible = true,
      isLocked = false,
      opacity = 1f,
    )
  }
}
