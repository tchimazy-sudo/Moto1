package com.moto1.rig

import com.moto1.rig.engine.VectorMath
import com.moto1.rig.model.EraserTarget
import com.moto1.rig.model.Vec2
import com.moto1.rig.model.VectorPoint
import com.moto1.rig.model.VectorShapeLayer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EraserEngineTest {

  @Test
  fun eraseVectorShapeAt_twoPointLine_removesEntireLine() {
    val line =
      VectorShapeLayer(
        id = "line1",
        name = "Line",
        points =
          listOf(
            VectorPoint("p1", Vec2(-50f, 0f)),
            VectorPoint("p2", Vec2(50f, 0f)),
          ),
        isClosed = false,
      )
    val hit = VectorMath.eraseVectorShapeAt(line, line.points, Vec2(0f, 2f), hitRadius = 20f)
    assertNotNull(hit)
    assertTrue(hit!!.replacementLayers.isEmpty())
  }

  @Test
  fun eraseVectorShapeAt_openPolylineMiddleSegment_splitsIntoTwoPaths() {
    val stroke =
      VectorShapeLayer(
        id = "freehand1",
        name = "Stroke",
        points =
          listOf(
            VectorPoint("p0", Vec2(-60f, 0f)),
            VectorPoint("p1", Vec2(-20f, 0f)),
            VectorPoint("p2", Vec2(20f, 0f)),
            VectorPoint("p3", Vec2(60f, 0f)),
          ),
        isClosed = false,
      )
    // Hit segment between p1 and p2
    val hit = VectorMath.eraseVectorShapeAt(stroke, stroke.points, Vec2(0f, 0f), hitRadius = 15f)
    assertNotNull(hit)
    assertEquals(2, hit!!.replacementLayers.size)
    assertEquals(listOf("p0", "p1"), hit.replacementLayers[0].points.map { it.id })
    assertEquals(listOf("p2", "p3"), hit.replacementLayers[1].points.map { it.id })
  }

  @Test
  fun eraseVectorShapeAt_closedRectangleEdge_opensShapeAtGap() {
    val rect =
      VectorShapeLayer(
        id = "rect1",
        name = "Rect",
        points = VectorMath.createRectanglePoints(Vec2(-50f, -50f), Vec2(50f, 50f)),
        isClosed = true,
      )
    // Hit top edge midpoint (0, -50)
    val hit = VectorMath.eraseVectorShapeAt(rect, rect.points, Vec2(0f, -50f), hitRadius = 18f)
    assertNotNull(hit)
    assertEquals(1, hit!!.replacementLayers.size)
    assertFalse(hit.replacementLayers[0].isClosed)
    assertEquals(4, hit.replacementLayers[0].points.size)
  }

  @Test
  fun eraseVectorShapeAt_farPoint_returnsNull() {
    val line =
      VectorShapeLayer(
        id = "line1",
        name = "Line",
        points = listOf(VectorPoint("p1", Vec2(0f, 0f)), VectorPoint("p2", Vec2(40f, 0f))),
        isClosed = false,
      )
    val hit = VectorMath.eraseVectorShapeAt(line, line.points, Vec2(200f, 200f), hitRadius = 24f)
    assertNull(hit)
  }

  @Test
  fun eraserTarget_supportsBothDrawingAndBones() {
    assertEquals(listOf(EraserTarget.BOTH, EraserTarget.DRAWING, EraserTarget.BONES), EraserTarget.entries)
  }
}
