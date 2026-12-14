package com.moto1.rig.model

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

data class Vec2(val x: Float = 0f, val y: Float = 0f) {
  operator fun plus(other: Vec2) = Vec2(x + other.x, y + other.y)

  operator fun minus(other: Vec2) = Vec2(x - other.x, y - other.y)

  operator fun times(scalar: Float) = Vec2(x * scalar, y * scalar)

  operator fun div(scalar: Float) = if (scalar != 0f) Vec2(x / scalar, y / scalar) else Vec2.Zero

  fun length(): Float = hypot(x, y)

  fun distanceTo(other: Vec2): Float = hypot(x - other.x, y - other.y)

  fun rotateDeg(degrees: Float): Vec2 {
    val rad = Math.toRadians(degrees.toDouble())
    val c = cos(rad).toFloat()
    val s = sin(rad).toFloat()
    return Vec2(x * c - y * s, x * s + y * c)
  }

  fun angleDeg(): Float = Math.toDegrees(atan2(y.toDouble(), x.toDouble())).toFloat()

  fun lerp(other: Vec2, t: Float): Vec2 = Vec2(x + (other.x - x) * t, y + (other.y - y) * t)

  companion object {
    val Zero = Vec2(0f, 0f)
  }
}

enum class PointMode {
  SHARP,
  SMOOTH,
}

data class VectorPoint(
  val id: String,
  val pos: Vec2,
  val handleIn: Vec2 = Vec2.Zero,
  val handleOut: Vec2 = Vec2.Zero,
  val mode: PointMode = PointMode.SMOOTH,
  val boundBoneId: String? = null,
  val localPosInBone: Vec2? = null,
  val localHandleInBone: Vec2? = null,
  val localHandleOutBone: Vec2? = null,
)

data class VectorShapeLayer(
  val id: String,
  val name: String,
  val points: List<VectorPoint>,
  val isClosed: Boolean = true,
  val strokeColorArgb: Long = 0xFFCBD5E1,
  val strokeWidth: Float = 3f,
  val fillColorArgb: Long? = 0xFFFFFFFF,
  val opacity: Float = 1f,
  val isVisible: Boolean = true,
  val isLocked: Boolean = false,
  val zDepth: Float = 0f,
  val groupId: String? = null,
)

data class LayerGroupFolder(
  val id: String,
  val name: String,
  val isExpanded: Boolean = true,
  val isVisible: Boolean = true,
  val isLocked: Boolean = false,
)

enum class SwitchKind {
  EYES,
  MOUTH,
  CUSTOM,
}

data class SwitchVariant(
  val id: String,
  val name: String,
  val shapes: List<VectorShapeLayer>,
)

data class SwitchLayerGroup(
  val id: String,
  val name: String,
  val kind: SwitchKind = SwitchKind.CUSTOM,
  val variants: List<SwitchVariant>,
  val activeVariantId: String,
  val isVisible: Boolean = true,
  val isLocked: Boolean = false,
  val opacity: Float = 1f,
)

data class Bone(
  val id: String,
  val name: String,
  val parentId: String? = null,
  val restHead: Vec2,
  val length: Float,
  val restLocalAngleDeg: Float,
  val colorArgb: Long = 0xFF00BFA5,
)

data class ResolvedBone(
  val bone: Bone,
  val worldHead: Vec2,
  val worldTail: Vec2,
  val worldAngleDeg: Float,
)

data class BonePose(
  val boneId: String,
  val offset: Vec2 = Vec2.Zero,
  val angleDeltaDeg: Float = 0f,
)

data class Keyframe(
  val timeMs: Int,
  val bonePoses: Map<String, BonePose> = emptyMap(),
  val switchStates: Map<String, String> = emptyMap(),
)

enum class EditorMode {
  DRAW,
  ANIMATE,
}

enum class ColorTarget {
  STROKE,
  FILL,
}

enum class EraserTarget {
  BOTH,
  DRAWING,
  BONES,
}

enum class ActiveTool {
  SELECT,
  PEN,
  LINE,
  RECTANGLE,
  ELLIPSE,
  FREEHAND,
  ERASER,
  MOVE,
  BONE,
}

data class RigProject(
  val id: String,
  val name: String,
  val stageWidth: Float = 640f,
  val stageHeight: Float = 480f,
  val durationMs: Int = 1000,
  val layers: List<VectorShapeLayer> = emptyList(),
  val layerGroups: List<LayerGroupFolder> = emptyList(),
  val switchGroups: List<SwitchLayerGroup> = emptyList(),
  val bones: List<Bone> = emptyList(),
  val keyframes: List<Keyframe> = listOf(Keyframe(timeMs = 0)),
  val referencePhotoPath: String? = null,
  val referencePhotoVisible: Boolean = true,
  val referencePhotoOpacity: Float = 0.45f,
  val referencePhotoScale: Float = 1f,
  val referencePhotoOffset: Vec2 = Vec2.Zero,
  val referencePhotoRotationDeg: Float = 0f,
  val referencePhotoLocked: Boolean = false,
)

data class ProjectSnapshot(
  val layers: List<VectorShapeLayer>,
  val layerGroups: List<LayerGroupFolder> = emptyList(),
  val switchGroups: List<SwitchLayerGroup>,
  val bones: List<Bone>,
  val keyframes: List<Keyframe>,
  val selectedLayerId: String?,
  val selectedSwitchGroupId: String?,
  val selectedBoneId: String?,
  val selectedPointId: String?,
)
