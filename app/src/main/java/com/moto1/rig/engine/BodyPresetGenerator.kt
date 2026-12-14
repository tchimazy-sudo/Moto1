package com.moto1.rig.engine

import com.moto1.rig.model.BodyPresetType
import com.moto1.rig.model.BodyProportions
import com.moto1.rig.model.Bone
import com.moto1.rig.model.PointMode
import com.moto1.rig.model.ResolvedBone
import com.moto1.rig.model.Vec2
import com.moto1.rig.model.VectorPoint
import com.moto1.rig.model.VectorShapeLayer
import kotlin.math.cos
import kotlin.math.sin

data class GeneratedBodyRig(
  val layers: List<VectorShapeLayer>,
  val bones: List<Bone>,
)

object BodyPresetGenerator {

  fun generate(
    preset: BodyPresetType,
    proportions: BodyProportions,
  ): GeneratedBodyRig {
    val h = proportions.headScale.coerceIn(0.5f, 2.0f)
    val t = proportions.torsoScale.coerceIn(0.5f, 2.0f)
    val a = proportions.armScale.coerceIn(0.5f, 2.0f)
    val l = proportions.legScale.coerceIn(0.5f, 2.0f)

    val baseTorsoLen =
      when (preset) {
        BodyPresetType.STICKMAN -> 82f
        BodyPresetType.CHIBI -> 58f
        BodyPresetType.HUMAN -> 94f
        BodyPresetType.ROBOT -> 92f
        BodyPresetType.ANIMAL -> 80f
      } * t

    val baseHeadRadius =
      when (preset) {
        BodyPresetType.STICKMAN -> 28f
        BodyPresetType.CHIBI -> 44f
        BodyPresetType.HUMAN -> 30f
        BodyPresetType.ROBOT -> 32f
        BodyPresetType.ANIMAL -> 33f
      } * h

    val baseUpperArmLen =
      when (preset) {
        BodyPresetType.STICKMAN -> 42f
        BodyPresetType.CHIBI -> 28f
        BodyPresetType.HUMAN -> 48f
        BodyPresetType.ROBOT -> 46f
        BodyPresetType.ANIMAL -> 38f
      } * a

    val baseForearmLen =
      when (preset) {
        BodyPresetType.STICKMAN -> 38f
        BodyPresetType.CHIBI -> 26f
        BodyPresetType.HUMAN -> 44f
        BodyPresetType.ROBOT -> 44f
        BodyPresetType.ANIMAL -> 36f
      } * a

    val baseThighLen =
      when (preset) {
        BodyPresetType.STICKMAN -> 48f
        BodyPresetType.CHIBI -> 28f
        BodyPresetType.HUMAN -> 54f
        BodyPresetType.ROBOT -> 50f
        BodyPresetType.ANIMAL -> 44f
      } * l

    val baseShinLen =
      when (preset) {
        BodyPresetType.STICKMAN -> 46f
        BodyPresetType.CHIBI -> 26f
        BodyPresetType.HUMAN -> 50f
        BodyPresetType.ROBOT -> 48f
        BodyPresetType.ANIMAL -> 42f
      } * l

    val torsoHalfW =
      when (preset) {
        BodyPresetType.STICKMAN -> 6f
        BodyPresetType.CHIBI -> 24f * t.coerceAtMost(1.35f)
        BodyPresetType.HUMAN -> 27f * t.coerceAtMost(1.35f)
        BodyPresetType.ROBOT -> 34f * t.coerceAtMost(1.35f)
        BodyPresetType.ANIMAL -> 25f * t.coerceAtMost(1.35f)
      }

    val hipOffsetW =
      when (preset) {
        BodyPresetType.STICKMAN -> 12f
        BodyPresetType.CHIBI -> 15f
        BodyPresetType.HUMAN -> 16f
        BodyPresetType.ROBOT -> 19f
        BodyPresetType.ANIMAL -> 15f
      }

    val shoulderOffsetW =
      when (preset) {
        BodyPresetType.STICKMAN -> 14f
        BodyPresetType.CHIBI -> 22f
        BodyPresetType.HUMAN -> 28f
        BodyPresetType.ROBOT -> 36f
        BodyPresetType.ANIMAL -> 24f
      }

    // Center rig vertically around origin on 640x480 stage
    val hipY = 18f + (baseThighLen + baseShinLen) * 0.1f
    val hipId = VectorMath.newId()
    val torsoId = VectorMath.newId()
    val headId = VectorMath.newId()
    val uArmLId = VectorMath.newId()
    val fArmLId = VectorMath.newId()
    val uArmRId = VectorMath.newId()
    val fArmRId = VectorMath.newId()
    val thighLId = VectorMath.newId()
    val shinLId = VectorMath.newId()
    val thighRId = VectorMath.newId()
    val shinRId = VectorMath.newId()
    val tailId = VectorMath.newId()

    val bones = mutableListOf<Bone>()
    bones += Bone(hipId, "Hip", null, Vec2(0f, hipY + 12f), 12f, -90f, 0xFFFACC15)
    bones += Bone(torsoId, "Torso", hipId, Vec2.Zero, baseTorsoLen, 0f, 0xFF00BFA5)
    bones += Bone(headId, "Head", torsoId, Vec2(0f, 0f), baseHeadRadius * 1.9f, 0f, 0xFF38BDF8)

    // Arms attached to Torso tail (shoulders). Torso world angle is -90, so local (0, -W) maps to world (-W, 0).
    bones += Bone(uArmLId, "Upper Arm L", torsoId, Vec2(0f, -shoulderOffsetW), baseUpperArmLen, -142f, 0xFFA78BFA)
    bones += Bone(fArmLId, "Forearm L", uArmLId, Vec2.Zero, baseForearmLen, 16f, 0xFF38BDF8)
    bones += Bone(uArmRId, "Upper Arm R", torsoId, Vec2(0f, shoulderOffsetW), baseUpperArmLen, 142f, 0xFFA78BFA)
    bones += Bone(fArmRId, "Forearm R", uArmRId, Vec2.Zero, baseForearmLen, -16f, 0xFF38BDF8)

    // Legs attached to Hip tail.
    bones += Bone(thighLId, "Thigh L", hipId, Vec2(0f, -hipOffsetW), baseThighLen, -172f, 0xFF00BFA5)
    bones += Bone(shinLId, "Shin L", thighLId, Vec2.Zero, baseShinLen, -4f, 0xFF38BDF8)
    bones += Bone(thighRId, "Thigh R", hipId, Vec2(0f, hipOffsetW), baseThighLen, 172f, 0xFF00BFA5)
    bones += Bone(shinRId, "Shin R", thighRId, Vec2.Zero, baseShinLen, 4f, 0xFF38BDF8)

    if (preset == BodyPresetType.ANIMAL) {
      bones += Bone(tailId, "Tail", hipId, Vec2(0f, hipOffsetW * 0.8f), 64f * t, 120f, 0xFFF97316)
    }

    val resolved = VectorMath.resolveBones(bones)
    val layers = mutableListOf<VectorShapeLayer>()

    fun bindToSpecific(layer: VectorShapeLayer, boneId: String): VectorShapeLayer {
      val rb = resolved[boneId] ?: return layer
      return layer.copy(points = layer.points.map { VectorMath.computePointLocalBinding(it, rb) })
    }

    val (strokeCol, fillCol, accentCol) =
      when (preset) {
        BodyPresetType.STICKMAN -> Triple(0xFFFFFFFFL, null, 0xFF38BDF8L)
        BodyPresetType.CHIBI -> Triple(0xFF1E293BL, 0xFFFFE4C4L, 0xFFFB7185L)
        BodyPresetType.HUMAN -> Triple(0xFFCBD5E1L, 0xFFF1F5F9L, 0xFF00BFA5L)
        BodyPresetType.ROBOT -> Triple(0xFF38BDF8L, 0xFF334155L, 0xFF00BFA5L)
        BodyPresetType.ANIMAL -> Triple(0xFFFB923CL, 0xFFFDBA74L, 0xFFFFEDD5L)
      }

    // 1. Legs
    layers += buildLimbLayer("Leg L", resolved[thighLId]!!, resolved[shinLId]!!, preset, l, strokeCol, fillCol)
    layers += buildLimbLayer("Leg R", resolved[thighRId]!!, resolved[shinRId]!!, preset, l, strokeCol, fillCol)

    // 2. Animal tail (if Animal)
    if (preset == BodyPresetType.ANIMAL) {
      val tailRb = resolved[tailId]!!
      val mid = tailRb.worldHead.lerp(tailRb.worldTail, 0.55f) + Vec2(12f, -20f)
      val tailPts =
        listOf(
          VectorPoint(VectorMath.newId(), tailRb.worldHead, mode = PointMode.SMOOTH),
          VectorPoint(VectorMath.newId(), mid, handleIn = Vec2(-12f, 4f), handleOut = Vec2(12f, -8f), mode = PointMode.SMOOTH),
          VectorPoint(VectorMath.newId(), tailRb.worldTail + Vec2(8f, -14f), mode = PointMode.SMOOTH),
        )
      layers +=
        bindToSpecific(
          VectorShapeLayer(
            id = VectorMath.newId(),
            name = "Animal Tail",
            points = tailPts,
            isClosed = false,
            strokeColorArgb = 0xFFFB923CL,
            strokeWidth = 10f * l.coerceIn(0.6f, 1.5f),
            fillColorArgb = null,
          ),
          tailId,
        )
    }

    // 3. Back Arm
    layers += buildLimbLayer("Arm R", resolved[uArmRId]!!, resolved[fArmRId]!!, preset, a, strokeCol, fillCol)

    // 4. Torso
    val torsoRb = resolved[torsoId]!!
    val torsoPts =
      when (preset) {
        BodyPresetType.STICKMAN -> VectorMath.createLinePoints(torsoRb.worldHead, torsoRb.worldTail)
        BodyPresetType.ROBOT -> {
          val hPos = torsoRb.worldHead
          val tPos = torsoRb.worldTail
          listOf(
            VectorPoint(VectorMath.newId(), Vec2(-torsoHalfW, tPos.y), mode = PointMode.SHARP),
            VectorPoint(VectorMath.newId(), Vec2(torsoHalfW, tPos.y), mode = PointMode.SHARP),
            VectorPoint(VectorMath.newId(), Vec2(torsoHalfW * 0.78f, hPos.y), mode = PointMode.SHARP),
            VectorPoint(VectorMath.newId(), Vec2(-torsoHalfW * 0.78f, hPos.y), mode = PointMode.SHARP),
          )
        }
        else -> {
          val center = torsoRb.worldHead.lerp(torsoRb.worldTail, 0.5f)
          VectorMath.createSixPointOval(center, rx = torsoHalfW, ry = baseTorsoLen * 0.52f)
        }
      }
    val torsoLayer =
      VectorShapeLayer(
        id = VectorMath.newId(),
        name = "${preset.displayName} Torso",
        points = torsoPts,
        isClosed = preset != BodyPresetType.STICKMAN,
        strokeColorArgb = strokeCol,
        strokeWidth = if (preset == BodyPresetType.STICKMAN) 6f else 3f,
        fillColorArgb = if (preset == BodyPresetType.STICKMAN) null else if (preset == BodyPresetType.CHIBI || preset == BodyPresetType.HUMAN) accentCol else fillCol,
      )
    layers += bindToSpecific(torsoLayer, torsoId)

    // Robot chest core accent
    if (preset == BodyPresetType.ROBOT) {
      val coreCenter = torsoRb.worldHead.lerp(torsoRb.worldTail, 0.58f)
      layers +=
        bindToSpecific(
          VectorShapeLayer(
            id = VectorMath.newId(),
            name = "Robot Core",
            points = VectorMath.createSixPointOval(coreCenter, rx = 10f * t, ry = 10f * t),
            isClosed = true,
            strokeColorArgb = 0xFF38BDF8L,
            strokeWidth = 2.5f,
            fillColorArgb = 0xFF00BFA5L,
          ),
          torsoId,
        )
    }

    // 5. Head (+ Ears/Visor/Eyes)
    val headRb = resolved[headId]!!
    val headCenter = headRb.worldHead + Vec2(0f, -baseHeadRadius * 0.95f)
    if (preset == BodyPresetType.ANIMAL) {
      val earW = baseHeadRadius * 0.48f
      val earH = baseHeadRadius * 0.85f
      val earL =
        listOf(
          VectorPoint(VectorMath.newId(), headCenter + Vec2(-baseHeadRadius * 0.72f, -baseHeadRadius * 0.45f), mode = PointMode.SHARP),
          VectorPoint(VectorMath.newId(), headCenter + Vec2(-baseHeadRadius * 0.62f, -baseHeadRadius * 0.45f - earH), mode = PointMode.SHARP),
          VectorPoint(VectorMath.newId(), headCenter + Vec2(-baseHeadRadius * 0.12f, -baseHeadRadius * 0.75f), mode = PointMode.SHARP),
        )
      val earR =
        listOf(
          VectorPoint(VectorMath.newId(), headCenter + Vec2(baseHeadRadius * 0.12f, -baseHeadRadius * 0.75f), mode = PointMode.SHARP),
          VectorPoint(VectorMath.newId(), headCenter + Vec2(baseHeadRadius * 0.62f, -baseHeadRadius * 0.45f - earH), mode = PointMode.SHARP),
          VectorPoint(VectorMath.newId(), headCenter + Vec2(baseHeadRadius * 0.72f, -baseHeadRadius * 0.45f), mode = PointMode.SHARP),
        )
      layers +=
        bindToSpecific(
          VectorShapeLayer(VectorMath.newId(), "Animal Ear L", earL, true, strokeCol, 3f, fillCol),
          headId,
        )
      layers +=
        bindToSpecific(
          VectorShapeLayer(VectorMath.newId(), "Animal Ear R", earR, true, strokeCol, 3f, fillCol),
          headId,
        )
      if (earW > 0f) Unit
    }

    val headPts =
      when (preset) {
        BodyPresetType.ROBOT -> {
          VectorMath.createRectanglePoints(
            Vec2(headCenter.x - baseHeadRadius * 1.05f, headCenter.y - baseHeadRadius * 0.88f),
            Vec2(headCenter.x + baseHeadRadius * 1.05f, headCenter.y + baseHeadRadius * 0.88f),
          )
        }
        BodyPresetType.CHIBI -> {
          VectorMath.createSixPointOval(headCenter, rx = baseHeadRadius * 1.12f, ry = baseHeadRadius * 0.96f)
        }
        else -> {
          VectorMath.createSixPointOval(headCenter, rx = baseHeadRadius * 0.95f, ry = baseHeadRadius)
        }
      }
    layers +=
      bindToSpecific(
        VectorShapeLayer(
          id = VectorMath.newId(),
          name = "${preset.displayName} Head",
          points = headPts,
          isClosed = true,
          strokeColorArgb = strokeCol,
          strokeWidth = if (preset == BodyPresetType.STICKMAN) 5f else 3f,
          fillColorArgb = if (preset == BodyPresetType.STICKMAN) 0xFF18181CL else fillCol,
        ),
        headId,
      )

    if (preset == BodyPresetType.ROBOT) {
      val visorPts =
        VectorMath.createRectanglePoints(
          Vec2(headCenter.x - baseHeadRadius * 0.75f, headCenter.y - baseHeadRadius * 0.25f),
          Vec2(headCenter.x + baseHeadRadius * 0.75f, headCenter.y + baseHeadRadius * 0.18f),
        )
      layers +=
        bindToSpecific(
          VectorShapeLayer(VectorMath.newId(), "Robot Visor", visorPts, true, 0xFF38BDF8L, 2.5f, 0xFF0EA5E9L),
          headId,
        )
    }

    // 6. Front Arm
    layers += buildLimbLayer("Arm L", resolved[uArmLId]!!, resolved[fArmLId]!!, preset, a, strokeCol, fillCol)

    return GeneratedBodyRig(layers = layers, bones = bones)
  }

  private fun buildLimbLayer(
    name: String,
    upper: ResolvedBone,
    lower: ResolvedBone,
    preset: BodyPresetType,
    scaleFactor: Float,
    strokeCol: Long,
    fillCol: Long?,
  ): VectorShapeLayer {
    val width =
      when (preset) {
        BodyPresetType.STICKMAN -> 5f
        BodyPresetType.CHIBI -> 14f * scaleFactor.coerceIn(0.6f, 1.5f)
        BodyPresetType.HUMAN -> 12f * scaleFactor.coerceIn(0.6f, 1.5f)
        BodyPresetType.ROBOT -> 16f * scaleFactor.coerceIn(0.6f, 1.5f)
        BodyPresetType.ANIMAL -> 13f * scaleFactor.coerceIn(0.6f, 1.5f)
      }
    val p0 = VectorMath.computePointLocalBinding(VectorPoint(VectorMath.newId(), upper.worldHead, mode = PointMode.SMOOTH), upper)
    val p1 = VectorMath.computePointLocalBinding(VectorPoint(VectorMath.newId(), upper.worldTail, mode = PointMode.SMOOTH), upper)
    val p2 = VectorMath.computePointLocalBinding(VectorPoint(VectorMath.newId(), lower.worldTail, mode = PointMode.SMOOTH), lower)
    return VectorShapeLayer(
      id = VectorMath.newId(),
      name = "${preset.displayName} $name",
      points = listOf(p0, p1, p2),
      isClosed = false,
      strokeColorArgb = if (preset == BodyPresetType.STICKMAN) strokeCol else (fillCol ?: strokeCol),
      strokeWidth = width.coerceIn(3f, 20f),
      fillColorArgb = null,
    )
  }

  /**
   * Generates a simple normalized preview skeleton/silhouette coordinate set for the mini Body preview canvas.
   */
  fun previewCirclePoints(center: Vec2, rx: Float, ry: Float, steps: Int = 12): List<Vec2> {
    return (0 until steps).map { idx ->
      val ang = (idx.toFloat() / steps) * Math.PI.toFloat() * 2f
      Vec2(center.x + rx * cos(ang), center.y + ry * sin(ang))
    }
  }
}
