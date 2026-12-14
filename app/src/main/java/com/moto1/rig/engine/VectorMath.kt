package com.moto1.rig.engine

import com.moto1.rig.model.Bone
import com.moto1.rig.model.BonePose
import com.moto1.rig.model.Keyframe
import com.moto1.rig.model.PointMode
import com.moto1.rig.model.ResolvedBone
import com.moto1.rig.model.SwitchLayerGroup
import com.moto1.rig.model.Vec2
import com.moto1.rig.model.VectorPoint
import com.moto1.rig.model.VectorShapeLayer
import java.util.UUID
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

object VectorMath {

  fun newId(): String = UUID.randomUUID().toString().take(8)

  fun evalCubicBezier(p0: Vec2, c1: Vec2, c2: Vec2, p3: Vec2, t: Float): Vec2 {
    val u = 1f - t
    val tt = t * t
    val uu = u * u
    val uuu = uu * u
    val ttt = tt * t
    return p0 * uuu + c1 * (3f * uu * t) + c2 * (3f * u * tt) + p3 * ttt
  }

  /**
   * Finds the closest segment index and parameter t along the shape's segments.
   * Returns Triple(segmentIndex, t, distance) or null if fewer than 2 points.
   */
  fun findClosestSegment(
    points: List<VectorPoint>,
    isClosed: Boolean,
    target: Vec2,
  ): Triple<Int, Float, Float>? {
    if (points.size < 2) return null
    val segCount = if (isClosed) points.size else points.size - 1
    var bestSeg = -1
    var bestT = 0.5f
    var bestDist = Float.MAX_VALUE

    for (i in 0 until segCount) {
      val a = points[i]
      val b = points[(i + 1) % points.size]
      val c1 = a.pos + a.handleOut
      val c2 = b.pos + b.handleIn
      val samples = 24
      for (s in 0..samples) {
        val t = s / samples.toFloat()
        val pt = evalCubicBezier(a.pos, c1, c2, b.pos, t)
        val d = pt.distanceTo(target)
        if (d < bestDist) {
          bestDist = d
          bestSeg = i
          bestT = t
        }
      }
    }
    return if (bestSeg >= 0) Triple(bestSeg, bestT, bestDist) else null
  }

  /**
   * Inserts a point on segment [segIndex] at parameter [t] using De Casteljau subdivision,
   * preserving the exact cubic Bezier curve geometry.
   */
  fun splitSegmentAt(
    points: List<VectorPoint>,
    isClosed: Boolean,
    segIndex: Int,
    t: Float,
  ): Pair<List<VectorPoint>, String> {
    val nextIdx = (segIndex + 1) % points.size
    val a = points[segIndex]
    val b = points[nextIdx]

    val p0 = a.pos
    val p1 = a.pos + a.handleOut
    val p2 = b.pos + b.handleIn
    val p3 = b.pos

    val q0 = p0.lerp(p1, t)
    val q1 = p1.lerp(p2, t)
    val q2 = p2.lerp(p3, t)

    val r0 = q0.lerp(q1, t)
    val r1 = q1.lerp(q2, t)
    val mid = r0.lerp(r1, t)

    val newId = newId()
    val updatedA = a.copy(handleOut = q0 - a.pos)
    val updatedB = b.copy(handleIn = q2 - b.pos)
    val inserted =
      VectorPoint(
        id = newId,
        pos = mid,
        handleIn = r0 - mid,
        handleOut = r1 - mid,
        mode = PointMode.SMOOTH,
        boundBoneId = a.boundBoneId,
      )

    val mutable = points.toMutableList()
    mutable[segIndex] = updatedA
    mutable[nextIdx] = updatedB
    val insertPos = if (nextIdx == 0 && isClosed) mutable.size else nextIdx
    mutable.add(insertPos, inserted)
    return mutable to newId
  }

  /**
   * Computes smooth handles for a point given its neighbors.
   */
  fun computeSmoothHandles(prev: Vec2?, curr: Vec2, next: Vec2?): Pair<Vec2, Vec2> {
    if (prev == null && next == null) return Vec2.Zero to Vec2.Zero
    if (prev != null && next != null) {
      val dir = next - prev
      val len = dir.length()
      if (len < 0.001f) return Vec2.Zero to Vec2.Zero
      val unit = dir / len
      val dIn = curr.distanceTo(prev) * 0.25f
      val dOut = curr.distanceTo(next) * 0.25f
      return (unit * -dIn) to (unit * dOut)
    }
    if (prev != null) {
      val v = (prev - curr) * 0.25f
      return v to (v * -1f)
    }
    val v = (next!! - curr) * 0.25f
    return (v * -1f) to v
  }

  /**
   * Generates a 6-point white oval matching the Rigster starter shape with 6 blue circle handles.
   */
  fun createSixPointOval(
    center: Vec2 = Vec2.Zero,
    rx: Float = 135f,
    ry: Float = 90f,
  ): List<VectorPoint> {
    val anglesDeg = listOf(-90f, -30f, 30f, 90f, 150f, 210f)
    val handleFactor = 0.34f
    return anglesDeg.map { deg ->
      val rad = Math.toRadians(deg.toDouble())
      val c = cos(rad).toFloat()
      val s = sin(rad).toFloat()
      val pos = Vec2(center.x + rx * c, center.y + ry * s)
      // Tangent vector of ellipse (x = rx*cos(a), y = ry*sin(a)) is (-rx*sin(a), ry*cos(a))
      val tangent = Vec2(-rx * s * handleFactor, ry * c * handleFactor)
      VectorPoint(
        id = newId(),
        pos = pos,
        handleIn = tangent * -1f,
        handleOut = tangent,
        mode = PointMode.SMOOTH,
      )
    }
  }

  fun createRectanglePoints(p1: Vec2, p2: Vec2): List<VectorPoint> {
    val minX = min(p1.x, p2.x)
    val maxX = max(p1.x, p2.x)
    val minY = min(p1.y, p2.y)
    val maxY = max(p1.y, p2.y)
    return listOf(
      VectorPoint(newId(), Vec2(minX, minY), mode = PointMode.SHARP),
      VectorPoint(newId(), Vec2(maxX, minY), mode = PointMode.SHARP),
      VectorPoint(newId(), Vec2(maxX, maxY), mode = PointMode.SHARP),
      VectorPoint(newId(), Vec2(minX, maxY), mode = PointMode.SHARP),
    )
  }

  fun createEllipsePoints(p1: Vec2, p2: Vec2): List<VectorPoint> {
    val cx = (p1.x + p2.x) * 0.5f
    val cy = (p1.y + p2.y) * 0.5f
    val rx = max(12f, kotlin.math.abs(p2.x - p1.x) * 0.5f)
    val ry = max(12f, kotlin.math.abs(p2.y - p1.y) * 0.5f)
    return createSixPointOval(Vec2(cx, cy), rx, ry)
  }

  fun createLinePoints(p1: Vec2, p2: Vec2): List<VectorPoint> {
    return listOf(
      VectorPoint(newId(), p1, mode = PointMode.SHARP),
      VectorPoint(newId(), p2, mode = PointMode.SHARP),
    )
  }

  /**
   * Simplifies a freehand polyline via Ramer-Douglas-Peucker and fits smooth cubic Bezier handles.
   */
  fun simplifyFreehandToVector(raw: List<Vec2>, epsilon: Float = 8f): List<VectorPoint> {
    if (raw.size <= 2) {
      return raw.map { VectorPoint(newId(), it, mode = PointMode.SMOOTH) }
    }
    val simplified = rdpSimplify(raw, epsilon)
    return simplified.mapIndexed { idx, pt ->
      val prev = simplified.getOrNull(idx - 1)
      val next = simplified.getOrNull(idx + 1)
      val (hIn, hOut) = computeSmoothHandles(prev, pt, next)
      VectorPoint(
        id = newId(),
        pos = pt,
        handleIn = hIn,
        handleOut = hOut,
        mode = PointMode.SMOOTH,
      )
    }
  }

  private fun rdpSimplify(points: List<Vec2>, epsilon: Float): List<Vec2> {
    if (points.size < 3) return points
    var maxDist = 0f
    var index = 0
    val start = points.first()
    val end = points.last()
    for (i in 1 until points.size - 1) {
      val d = perpendicularDistance(points[i], start, end)
      if (d > maxDist) {
        maxDist = d
        index = i
      }
    }
    return if (maxDist > epsilon) {
      val left = rdpSimplify(points.subList(0, index + 1), epsilon)
      val right = rdpSimplify(points.subList(index, points.size), epsilon)
      left.dropLast(1) + right
    } else {
      listOf(start, end)
    }
  }

  fun perpendicularDistance(p: Vec2, a: Vec2, b: Vec2): Float {
    val ab = b - a
    val lenSq = ab.x * ab.x + ab.y * ab.y
    if (lenSq < 1e-6f) return p.distanceTo(a)
    val t = (((p.x - a.x) * ab.x + (p.y - a.y) * ab.y) / lenSq).coerceIn(0f, 1f)
    val proj = Vec2(a.x + ab.x * t, a.y + ab.y * t)
    return p.distanceTo(proj)
  }

  // --- BONE KINEMATICS & SKINNING ---

  fun resolveBones(
    bones: List<Bone>,
    poses: Map<String, BonePose> = emptyMap(),
  ): Map<String, ResolvedBone> {
    val resolved = LinkedHashMap<String, ResolvedBone>()
    val byId = bones.associateBy { it.id }

    fun resolve(bone: Bone): ResolvedBone {
      resolved[bone.id]?.let { return it }
      val pose = poses[bone.id]
      val parentResolved = bone.parentId?.let { byId[it]?.let { p -> resolve(p) } }
      val worldAngle = (parentResolved?.worldAngleDeg ?: 0f) + bone.restLocalAngleDeg + (pose?.angleDeltaDeg ?: 0f)
      val worldHead =
        if (parentResolved == null) {
          bone.restHead + (pose?.offset ?: Vec2.Zero)
        } else {
          parentResolved.worldTail + bone.restHead.rotateDeg(parentResolved.worldAngleDeg) + (pose?.offset ?: Vec2.Zero)
        }
      val rad = Math.toRadians(worldAngle.toDouble())
      val worldTail =
        Vec2(
          worldHead.x + bone.length * cos(rad).toFloat(),
          worldHead.y + bone.length * sin(rad).toFloat(),
        )
      val rb = ResolvedBone(bone, worldHead, worldTail, worldAngle)
      resolved[bone.id] = rb
      return rb
    }

    bones.forEach { resolve(it) }
    return resolved
  }

  fun interpolateBonePoses(
    bones: List<Bone>,
    keyframes: List<Keyframe>,
    timeMs: Int,
  ): Map<String, BonePose> {
    if (keyframes.isEmpty()) return emptyMap()
    val sorted = keyframes.sortedBy { it.timeMs }
    if (timeMs <= sorted.first().timeMs) return sorted.first().bonePoses
    if (timeMs >= sorted.last().timeMs) return sorted.last().bonePoses

    var prevKf = sorted.first()
    var nextKf = sorted.last()
    for (i in 0 until sorted.size - 1) {
      if (timeMs >= sorted[i].timeMs && timeMs <= sorted[i + 1].timeMs) {
        prevKf = sorted[i]
        nextKf = sorted[i + 1]
        break
      }
    }
    val span = (nextKf.timeMs - prevKf.timeMs).coerceAtLeast(1)
    val rawT = ((timeMs - prevKf.timeMs).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    // Smoothstep easing for natural animation
    val t = rawT * rawT * (3f - 2f * rawT)

    val result = mutableMapOf<String, BonePose>()
    for (bone in bones) {
      val p1 = prevKf.bonePoses[bone.id] ?: BonePose(bone.id)
      val p2 = nextKf.bonePoses[bone.id] ?: BonePose(bone.id)
      val angleDiff = shortestAngleDelta(p1.angleDeltaDeg, p2.angleDeltaDeg)
      result[bone.id] =
        BonePose(
          boneId = bone.id,
          offset = p1.offset.lerp(p2.offset, t),
          angleDeltaDeg = p1.angleDeltaDeg + angleDiff * t,
        )
    }
    return result
  }

  /**
   * Resolves active switch variant IDs at [timeMs] using step interpolation
   * (holds the most recent keyframed variant at or before [timeMs]).
   */
  fun resolveSwitchVariantIds(
    switchGroups: List<SwitchLayerGroup>,
    keyframes: List<Keyframe>,
    timeMs: Int,
  ): Map<String, String> {
    val sorted = keyframes.sortedBy { it.timeMs }
    val result = mutableMapOf<String, String>()
    for (group in switchGroups) {
      var activeId = group.activeVariantId
      for (kf in sorted) {
        if (kf.timeMs <= timeMs) {
          val vId = kf.switchStates[group.id]
          if (vId != null && group.variants.any { it.id == vId }) {
            activeId = vId
          }
        }
      }
      result[group.id] = activeId
    }
    return result
  }

  fun shortestAngleDelta(fromDeg: Float, toDeg: Float): Float {
    var diff = (toDeg - fromDeg) % 360f
    if (diff > 180f) diff -= 360f
    if (diff < -180f) diff += 360f
    return diff
  }

  fun bindLayerToNearestBones(
    layer: VectorShapeLayer,
    restBones: Map<String, ResolvedBone>,
  ): VectorShapeLayer {
    if (restBones.isEmpty()) return layer
    val updatedPoints =
      layer.points.map { pt ->
        bindPointToNearestBone(pt, restBones)
      }
    return layer.copy(points = updatedPoints)
  }

  fun bindPointToNearestBone(
    pt: VectorPoint,
    restBones: Map<String, ResolvedBone>,
  ): VectorPoint {
    if (restBones.isEmpty()) return pt
    var bestBone: ResolvedBone? = null
    var bestDist = Float.MAX_VALUE
    for (rb in restBones.values) {
      val d = perpendicularDistance(pt.pos, rb.worldHead, rb.worldTail)
      if (d < bestDist) {
        bestDist = d
        bestBone = rb
      }
    }
    val chosen = bestBone ?: return pt
    return computePointLocalBinding(pt, chosen)
  }

  fun computePointLocalBinding(pt: VectorPoint, restBone: ResolvedBone): VectorPoint {
    val localPos = (pt.pos - restBone.worldHead).rotateDeg(-restBone.worldAngleDeg)
    val localIn = pt.handleIn.rotateDeg(-restBone.worldAngleDeg)
    val localOut = pt.handleOut.rotateDeg(-restBone.worldAngleDeg)
    return pt.copy(
      boundBoneId = restBone.bone.id,
      localPosInBone = localPos,
      localHandleInBone = localIn,
      localHandleOutBone = localOut,
    )
  }

  data class VectorEraseHit(
    val distance: Float,
    val replacementLayers: List<VectorShapeLayer>,
  )

  fun eraseVectorShapeAt(
    layer: VectorShapeLayer,
    posedPoints: List<VectorPoint>,
    stagePos: Vec2,
    hitRadius: Float,
  ): VectorEraseHit? {
    if (layer.points.isEmpty() || posedPoints.size != layer.points.size) return null

    var bestPtIdx = -1
    var bestPtDist = Float.MAX_VALUE
    posedPoints.forEachIndexed { idx, pt ->
      val d = pt.pos.distanceTo(stagePos)
      if (d <= hitRadius && d < bestPtDist) {
        bestPtDist = d
        bestPtIdx = idx
      }
    }

    if (bestPtIdx >= 0) {
      if (layer.points.size <= 2) {
        return VectorEraseHit(bestPtDist, emptyList())
      }
      if (!layer.isClosed) {
        val left = layer.points.subList(0, bestPtIdx)
        val right = layer.points.subList(bestPtIdx + 1, layer.points.size)
        val out = mutableListOf<VectorShapeLayer>()
        if (left.size >= 2) {
          out.add(layer.copy(points = left.toList()))
        }
        if (right.size >= 2) {
          val id = if (out.isEmpty()) layer.id else newId()
          val name = if (out.isEmpty()) layer.name else "${layer.name} (part)"
          out.add(layer.copy(id = id, name = name, points = right.toList()))
        }
        return VectorEraseHit(bestPtDist, out)
      } else {
        if (layer.points.size <= 3) {
          val remaining = layer.points.toMutableList().apply { removeAt(bestPtIdx) }
          return if (remaining.size < 2) {
            VectorEraseHit(bestPtDist, emptyList())
          } else {
            VectorEraseHit(bestPtDist, listOf(layer.copy(points = remaining, isClosed = false)))
          }
        }
        val rotated =
          (layer.points.subList(bestPtIdx + 1, layer.points.size) +
            layer.points.subList(0, bestPtIdx)).toList()
        return VectorEraseHit(bestPtDist, listOf(layer.copy(points = rotated, isClosed = false)))
      }
    }

    val segHit = findClosestSegment(posedPoints, layer.isClosed, stagePos) ?: return null
    val segThreshold = hitRadius + layer.strokeWidth * 0.45f
    if (segHit.third > segThreshold) return null

    val segIdx = segHit.first
    val segDist = segHit.third
    if (layer.points.size <= 2) {
      return VectorEraseHit(segDist, emptyList())
    }
    return if (layer.isClosed) {
      val rotated =
        (layer.points.subList(segIdx + 1, layer.points.size) +
          layer.points.subList(0, segIdx + 1)).toList()
      VectorEraseHit(segDist, listOf(layer.copy(points = rotated, isClosed = false)))
    } else {
      val left = layer.points.subList(0, segIdx + 1)
      val right = layer.points.subList(segIdx + 1, layer.points.size)
      val out = mutableListOf<VectorShapeLayer>()
      if (left.size >= 2) {
        out.add(layer.copy(points = left.toList()))
      }
      if (right.size >= 2) {
        val id = if (out.isEmpty()) layer.id else newId()
        val name = if (out.isEmpty()) layer.name else "${layer.name} (part)"
        out.add(layer.copy(id = id, name = name, points = right.toList()))
      }
      VectorEraseHit(segDist, out)
    }
  }

  fun evaluatePosedPoints(
    layer: VectorShapeLayer,
    posedBones: Map<String, ResolvedBone>,
  ): List<VectorPoint> {
    if (posedBones.isEmpty()) return layer.points
    return layer.points.map { pt ->
      val boneId = pt.boundBoneId
      val rb = if (boneId != null) posedBones[boneId] else null
      val localPos = pt.localPosInBone
      if (rb != null && localPos != null) {
        val worldPos = rb.worldHead + localPos.rotateDeg(rb.worldAngleDeg)
        val worldIn = (pt.localHandleInBone ?: pt.handleIn).rotateDeg(rb.worldAngleDeg)
        val worldOut = (pt.localHandleOutBone ?: pt.handleOut).rotateDeg(rb.worldAngleDeg)
        pt.copy(pos = worldPos, handleIn = worldIn, handleOut = worldOut)
      } else {
        pt
      }
    }
  }
}
