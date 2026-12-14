package com.moto1.rig

import com.moto1.rig.engine.LayerDisplayRow
import com.moto1.rig.engine.LayerOrderEngine
import com.moto1.rig.engine.ProjectSerializer
import com.moto1.rig.model.LayerGroupFolder
import com.moto1.rig.model.PointMode
import com.moto1.rig.model.RigProject
import com.moto1.rig.model.Vec2
import com.moto1.rig.model.VectorPoint
import com.moto1.rig.model.VectorShapeLayer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LayerOrderEngineTest {

  private fun sampleLayer(id: String, name: String, groupId: String? = null): VectorShapeLayer {
    return VectorShapeLayer(
      id = id,
      name = name,
      points =
        listOf(
          VectorPoint(id = "${id}_p1", pos = Vec2(0f, 0f), mode = PointMode.SHARP),
          VectorPoint(id = "${id}_p2", pos = Vec2(20f, 10f), mode = PointMode.SHARP),
        ),
      isClosed = false,
      groupId = groupId,
    )
  }

  @Test
  fun groupSelectedLayers_requiresAtLeastTwoAndBuildsContiguousFolder() {
    val l1 = sampleLayer("l1", "Back")
    val l2 = sampleLayer("l2", "Mid")
    val l3 = sampleLayer("l3", "Front")
    val initial = listOf(l1, l2, l3)

    val (singleLayers, singleGroups) =
      LayerOrderEngine.groupSelectedLayers(initial, emptyList(), setOf("l1"), "OnlyOne")
    assertTrue(singleGroups.isEmpty())
    assertEquals(listOf("l1", "l2", "l3"), singleLayers.map { it.id })

    val (groupedLayers, groups) =
      LayerOrderEngine.groupSelectedLayers(initial, emptyList(), setOf("l1", "l3"), "Character Head")
    assertEquals(1, groups.size)
    assertEquals("Character Head", groups.first().name)
    val gid = groups.first().id
    assertEquals(listOf("l2", "l1", "l3"), groupedLayers.map { it.id })
    assertNull(groupedLayers[0].groupId)
    assertEquals(gid, groupedLayers[1].groupId)
    assertEquals(gid, groupedLayers[2].groupId)

    val rows = LayerOrderEngine.buildVisualRows(groupedLayers, groups)
    assertEquals(4, rows.size)
    assertTrue(rows[0] is LayerDisplayRow.GroupHeader)
    assertEquals("l3", (rows[1] as LayerDisplayRow.LayerItem).layer.id)
    assertEquals("l1", (rows[2] as LayerDisplayRow.LayerItem).layer.id)
    assertEquals("l2", (rows[3] as LayerDisplayRow.LayerItem).layer.id)
  }

  @Test
  fun moveRowStep_movesTopToBottomAndBottomToTopAndAcrossGroups() {
    val group = LayerGroupFolder(id = "g1", name = "Face", isExpanded = true)
    val l1 = sampleLayer("l1", "Bottom")
    val l2 = sampleLayer("l2", "FaceBg", groupId = "g1")
    val l3 = sampleLayer("l3", "FaceFg", groupId = "g1")
    val l4 = sampleLayer("l4", "Top")

    var layers = listOf(l1, l2, l3, l4)
    var groups = listOf(group)

    // Move ungrouped Bottom ("l1") UP past entire group "g1"
    val step1 = LayerOrderEngine.moveRowStep(layers, groups, "lyr_l1", moveUpInList = true)
    layers = step1.first
    groups = step1.second
    assertEquals(listOf("l2", "l3", "l1", "l4"), layers.map { it.id })

    // Move "l1" UP again past Top ("l4")
    val step2 = LayerOrderEngine.moveRowStep(layers, groups, "lyr_l1", moveUpInList = true)
    layers = step2.first
    assertEquals(listOf("l2", "l3", "l4", "l1"), layers.map { it.id })

    // Move whole group "g1" UP past "l4"
    val step3 = LayerOrderEngine.moveRowStep(layers, groups, "grp_g1", moveUpInList = true)
    layers = step3.first
    assertEquals(listOf("l4", "l2", "l3", "l1"), layers.map { it.id })

    // Move child "l2" UP inside "g1" (swaps with "l3")
    val step4 = LayerOrderEngine.moveRowStep(layers, groups, "lyr_l2", moveUpInList = true)
    layers = step4.first
    assertEquals(listOf("l4", "l3", "l2", "l1"), layers.map { it.id })

    // Move child "l2" back DOWN inside "g1"
    val step5 = LayerOrderEngine.moveRowStep(layers, groups, "lyr_l2", moveUpInList = false)
    layers = step5.first
    assertEquals(listOf("l4", "l2", "l3", "l1"), layers.map { it.id })
  }

  @Test
  fun duplicateAddRemoveAndEffectiveVisibilityLockWork() {
    val g1 = LayerGroupFolder(id = "g1", name = "Arm", isExpanded = true, isVisible = false, isLocked = true)
    val l1 = sampleLayer("l1", "Sleeve", groupId = "g1")
    val l2 = sampleLayer("l2", "Hand")

    val groupsMap = listOf(g1).associateBy { it.id }
    assertFalse(LayerOrderEngine.isLayerEffectivelyVisible(l1, groupsMap))
    assertTrue(LayerOrderEngine.isLayerEffectivelyLocked(l1, groupsMap))
    assertTrue(LayerOrderEngine.isLayerEffectivelyVisible(l2, groupsMap))
    assertFalse(LayerOrderEngine.isLayerEffectivelyLocked(l2, groupsMap))

    val added = LayerOrderEngine.addLayerToGroup(listOf(l1, l2), listOf(g1), "l2", "g1")
    assertEquals(listOf("l1", "l2"), added.map { it.id })
    assertEquals("g1", added[1].groupId)

    val (dupLayers, dupGroups, clonedGroup) = LayerOrderEngine.duplicateGroup(added, listOf(g1), "g1")
    assertNotNull(clonedGroup)
    assertEquals(2, dupGroups.size)
    assertEquals(4, dupLayers.size)

    val removed = LayerOrderEngine.removeLayerFromGroup(added, listOf(g1), "l2")
    assertNull(removed.find { it.id == "l2" }?.groupId)
  }

  @Test
  fun svgRenderOrderFollowsReorderedLayersAndGroupVisibility() {
    val g1 = LayerGroupFolder(id = "grp_head", name = "Head Folder", isExpanded = true, isVisible = true, isLocked = false)
    val l1 = sampleLayer("l_back", "Cape")
    val l2 = sampleLayer("l_skull", "Skull", groupId = g1.id)
    val l3 = sampleLayer("l_fg", "Sparkle")

    val reordered = LayerOrderEngine.moveRowStep(listOf(l1, l2, l3), listOf(g1), "lyr_l_back", moveUpInList = true)
    val svg = ProjectSerializer.toSvg(RigProject(id = "p1", name = "Toonzity", layers = reordered.first, layerGroups = reordered.second), 0)
    assertTrue(svg.indexOf("id=\"Skull\"") < svg.indexOf("id=\"Cape\""))
    assertTrue(svg.indexOf("id=\"Cape\"") < svg.indexOf("id=\"Sparkle\""))

    val hiddenGroupSvg = ProjectSerializer.toSvg(
      RigProject(
        id = "p2",
        name = "Toonzity",
        layers = reordered.first,
        layerGroups = listOf(g1.copy(isVisible = false)),
      ),
      0,
    )
    assertFalse(hiddenGroupSvg.contains("id=\"Skull\""))
    assertTrue(hiddenGroupSvg.contains("id=\"Cape\""))
  }
}
