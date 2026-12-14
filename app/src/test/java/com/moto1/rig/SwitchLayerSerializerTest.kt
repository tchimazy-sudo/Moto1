package com.moto1.rig

import com.moto1.rig.engine.ProjectSerializer
import com.moto1.rig.engine.SwitchPresets
import com.moto1.rig.engine.VectorMath
import com.moto1.rig.model.Bone
import com.moto1.rig.model.Keyframe
import com.moto1.rig.model.RigProject
import com.moto1.rig.model.SwitchKind
import com.moto1.rig.model.Vec2
import com.moto1.rig.model.VectorShapeLayer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SwitchLayerSerializerTest {

  @Test
  fun defaultEyesAndMouthPresets_areCreatedAndBoneBound() {
    val root = Bone("bone_root", "Root", null, Vec2(0f, 65f), 72f, -90f)
    val restResolved = VectorMath.resolveBones(listOf(root))
    val groups = SwitchPresets.createDefaultEyesAndMouth(restResolved)

    assertEquals(2, groups.size)
    val eyes = groups.first { it.kind == SwitchKind.EYES }
    val mouth = groups.first { it.kind == SwitchKind.MOUTH }
    assertEquals(6, eyes.variants.size)
    assertEquals(6, mouth.variants.size)
    assertTrue(eyes.variants.all { v -> v.shapes.all { s -> s.points.all { it.boundBoneId == "bone_root" } } })
    assertTrue(mouth.variants.all { v -> v.shapes.all { s -> s.points.all { it.boundBoneId == "bone_root" } } })
  }

  @Test
  fun resolveSwitchVariantIds_switchesAcrossTimelineKeyframes() {
    val root = Bone("bone_root", "Root", null, Vec2.Zero, 70f, -90f)
    val groups = SwitchPresets.createDefaultEyesAndMouth(VectorMath.resolveBones(listOf(root)))
    val keyframes =
      listOf(
        Keyframe(0, switchStates = mapOf("sw_eyes" to "v_eyes_open", "sw_mouth" to "v_mouth_smile")),
        Keyframe(400, switchStates = mapOf("sw_eyes" to "v_eyes_blink", "sw_mouth" to "v_mouth_a")),
      )

    val at200 = VectorMath.resolveSwitchVariantIds(groups, keyframes, 200)
    assertEquals("v_eyes_open", at200["sw_eyes"])
    assertEquals("v_mouth_smile", at200["sw_mouth"])

    val at500 = VectorMath.resolveSwitchVariantIds(groups, keyframes, 500)
    assertEquals("v_eyes_blink", at500["sw_eyes"])
    assertEquals("v_mouth_a", at500["sw_mouth"])
  }

  @Test
  fun svgExport_rendersLayerOpacityAndActiveEyeMouthSwitchVariants() {
    val root = Bone("bone_root", "Root", null, Vec2.Zero, 70f, -90f)
    val restResolved = VectorMath.resolveBones(listOf(root))
    val groups = SwitchPresets.createDefaultEyesAndMouth(restResolved)
    val body =
      VectorMath.bindLayerToNearestBones(
        VectorShapeLayer(
          id = "layer_body",
          name = "Body",
          points = VectorMath.createSixPointOval(),
          opacity = 0.4f,
        ),
        restResolved,
      )
    val project =
      RigProject(
        id = "proj_test",
        name = "Switch Test",
        layers = listOf(body),
        switchGroups = groups.map { if (it.id == "sw_eyes") it.copy(opacity = 0.75f) else it },
        bones = listOf(root),
        keyframes =
          listOf(
            Keyframe(0, switchStates = mapOf("sw_eyes" to "v_eyes_open", "sw_mouth" to "v_mouth_smile")),
            Keyframe(500, switchStates = mapOf("sw_eyes" to "v_eyes_wink", "sw_mouth" to "v_mouth_a")),
          ),
      )

    val svg0 = ProjectSerializer.toSvg(project, 0)
    assertTrue(svg0.contains("opacity=\"0.400\""))
    assertTrue(svg0.contains("id=\"Mouth Smile\""))
    assertFalse(svg0.contains("id=\"Right Wink\""))

    val svg500 = ProjectSerializer.toSvg(project, 500)
    assertTrue(svg500.contains("opacity=\"0.400\""))
    assertTrue(svg500.contains("opacity=\"0.750\""))
    assertTrue(svg500.contains("id=\"Right Wink\""))
    assertTrue(svg500.contains("id=\"Mouth Open A\""))
  }

  @Test
  fun blankRigProject_hasNoDemoLayersOrBonesAndResetsTimeline() {
    val blank =
      RigProject(
        id = VectorMath.newId(),
        name = "New character",
        durationMs = 1000,
        layers = emptyList(),
        switchGroups = emptyList(),
        bones = emptyList(),
        keyframes = listOf(Keyframe(0)),
      )
    assertEquals("New character", blank.name)
    assertEquals(1000, blank.durationMs)
    assertTrue(blank.layers.isEmpty())
    assertTrue(blank.switchGroups.isEmpty())
    assertTrue(blank.bones.isEmpty())
    assertEquals(1, blank.keyframes.size)
    assertEquals(0, blank.keyframes.first().timeMs)
    assertEquals(Vec2.Zero, blank.referencePhotoOffset)
    assertEquals(0f, blank.referencePhotoRotationDeg, 0.001f)
    assertFalse(blank.referencePhotoLocked)
  }
}
