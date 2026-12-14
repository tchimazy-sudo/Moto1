package com.moto1.rig

import com.moto1.rig.engine.VectorMath
import com.moto1.rig.model.Bone
import com.moto1.rig.model.BonePose
import com.moto1.rig.model.Keyframe
import com.moto1.rig.model.Vec2
import com.moto1.rig.model.VectorShapeLayer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VectorMathTest {

  @Test
  fun sixPointOval_hasSixPointsAndValidHandles() {
    val pts = VectorMath.createSixPointOval()
    assertEquals(6, pts.size)
    pts.forEach { pt ->
      assertTrue(pt.handleIn.length() > 1f)
      assertTrue(pt.handleOut.length() > 1f)
    }
  }

  @Test
  fun splitSegmentAt_insertsPointAndPreservesEndpoints() {
    val pts = VectorMath.createSixPointOval()
    val (updated, newId) = VectorMath.splitSegmentAt(pts, isClosed = true, segIndex = 0, t = 0.5f)
    assertEquals(7, updated.size)
    assertEquals(newId, updated[1].id)
  }

  @Test
  fun boneBindingAndSkinning_movesVectorPointWhenBoneRotates() {
    val root =
      Bone(
        id = "b1",
        name = "Root",
        parentId = null,
        restHead = Vec2(0f, 0f),
        length = 100f,
        restLocalAngleDeg = 0f,
      )
    val restResolved = VectorMath.resolveBones(listOf(root))
    val oval = VectorShapeLayer(id = "l1", name = "Oval", points = VectorMath.createSixPointOval())
    val bound = VectorMath.bindLayerToNearestBones(oval, restResolved)
    assertTrue(bound.points.all { it.boundBoneId == "b1" })

    val posedResolved = VectorMath.resolveBones(listOf(root), mapOf("b1" to BonePose("b1", angleDeltaDeg = 90f)))
    val posedPoints = VectorMath.evaluatePosedPoints(bound, posedResolved)
    // Original point 0 was at (0, -90); rotating +90 deg around (0,0) places it near (90, 0)
    assertEquals(90f, posedPoints[0].pos.x, 1.5f)
    assertEquals(0f, posedPoints[0].pos.y, 1.5f)
  }

  @Test
  fun keyframeInterpolation_interpolatesMidway() {
    val bone = Bone("b1", "Root", null, Vec2.Zero, 80f, 0f)
    val kfs =
      listOf(
        Keyframe(0, mapOf("b1" to BonePose("b1", angleDeltaDeg = 0f))),
        Keyframe(1000, mapOf("b1" to BonePose("b1", angleDeltaDeg = 90f))),
      )
    val mid = VectorMath.interpolateBonePoses(listOf(bone), kfs, 500)
    assertNotNull(mid["b1"])
    assertEquals(45f, mid["b1"]!!.angleDeltaDeg, 0.5f)
  }
}
