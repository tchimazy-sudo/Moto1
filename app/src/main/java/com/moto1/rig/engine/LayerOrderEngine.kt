package com.moto1.rig.engine

import com.moto1.rig.model.LayerGroupFolder
import com.moto1.rig.model.VectorShapeLayer

sealed class LayerDisplayRow {
  abstract val key: String

  data class GroupHeader(
    val group: LayerGroupFolder,
    val childCount: Int,
  ) : LayerDisplayRow() {
    override val key: String = "grp_${group.id}"
  }

  data class LayerItem(
    val layer: VectorShapeLayer,
    val insideGroup: LayerGroupFolder?,
  ) : LayerDisplayRow() {
    override val key: String = "lyr_${layer.id}"
  }
}

private data class TopLevelBlock(
  val groupId: String?,
  val layersBottomToTop: MutableList<VectorShapeLayer>,
)

object LayerOrderEngine {

  fun isLayerEffectivelyVisible(
    layer: VectorShapeLayer,
    groupsById: Map<String, LayerGroupFolder>,
  ): Boolean {
    if (!layer.isVisible) return false
    val gid = layer.groupId ?: return true
    return groupsById[gid]?.isVisible ?: true
  }

  fun isLayerEffectivelyLocked(
    layer: VectorShapeLayer,
    groupsById: Map<String, LayerGroupFolder>,
  ): Boolean {
    if (layer.isLocked) return true
    val gid = layer.groupId ?: return false
    return groupsById[gid]?.isLocked ?: false
  }

  /**
   * Ensures any layers sharing a valid groupId sit contiguously in [layers] at the frontmost member's slot,
   * while preserving exact relative bottom-to-top render order.
   */
  fun normalizeContiguousGroups(
    layers: List<VectorShapeLayer>,
    layerGroups: List<LayerGroupFolder>,
  ): List<VectorShapeLayer> {
    val validGroupIds = layerGroups.map { it.id }.toSet()
    val sanitized =
      layers.map { l ->
        if (l.groupId != null && !validGroupIds.contains(l.groupId)) l.copy(groupId = null) else l
      }

    // Track last (topmost) index of each group so each group is emitted at its topmost member's position
    val lastIndexByGroup = mutableMapOf<String, Int>()
    sanitized.forEachIndexed { idx, layer ->
      layer.groupId?.let { gid -> lastIndexByGroup[gid] = idx }
    }

    val emittedGroups = mutableSetOf<String>()
    val result = mutableListOf<VectorShapeLayer>()
    sanitized.forEachIndexed { idx, layer ->
      val gid = layer.groupId
      if (gid == null) {
        result.add(layer)
      } else if (lastIndexByGroup[gid] == idx && emittedGroups.add(gid)) {
        sanitized.filterTo(result) { it.groupId == gid }
      }
    }
    return result
  }

  private fun buildBottomToTopBlocks(
    layers: List<VectorShapeLayer>,
    layerGroups: List<LayerGroupFolder>,
  ): List<TopLevelBlock> {
    val normalized = normalizeContiguousGroups(layers, layerGroups)
    val blocks = mutableListOf<TopLevelBlock>()
    for (layer in normalized) {
      val gid = layer.groupId
      if (gid == null) {
        blocks.add(TopLevelBlock(groupId = null, layersBottomToTop = mutableListOf(layer)))
      } else {
        val last = blocks.lastOrNull()
        if (last != null && last.groupId == gid) {
          last.layersBottomToTop.add(layer)
        } else {
          blocks.add(TopLevelBlock(groupId = gid, layersBottomToTop = mutableListOf(layer)))
        }
      }
    }
    return blocks
  }

  /**
   * Builds top-to-bottom UI display rows (top of list = frontmost on canvas, bottom of list = backmost on canvas).
   */
  fun buildVisualRows(
    layers: List<VectorShapeLayer>,
    layerGroups: List<LayerGroupFolder>,
  ): List<LayerDisplayRow> {
    val groupsById = layerGroups.associateBy { it.id }
    val normalized = normalizeContiguousGroups(layers, layerGroups)
    val countByGroup = normalized.mapNotNull { it.groupId }.groupingBy { it }.eachCount()

    val rows = mutableListOf<LayerDisplayRow>()
    val emittedGroups = mutableSetOf<String>()
    val topToBottom = normalized.asReversed()
    var i = 0
    while (i < topToBottom.size) {
      val layer = topToBottom[i]
      val gid = layer.groupId
      val group = gid?.let { groupsById[it] }
      if (gid == null || group == null) {
        rows.add(LayerDisplayRow.LayerItem(layer = layer, insideGroup = null))
        i++
      } else {
        if (emittedGroups.add(gid)) {
          val children = topToBottom.filter { it.groupId == gid }
          rows.add(LayerDisplayRow.GroupHeader(group = group, childCount = countByGroup[gid] ?: children.size))
          if (group.isExpanded) {
            children.forEach { child ->
              rows.add(LayerDisplayRow.LayerItem(layer = child, insideGroup = group))
            }
          }
        }
        i++
      }
    }

    // Also show any empty groups so the user can add layers into them, rename, duplicate, or delete them
    layerGroups.forEach { g ->
      if (!emittedGroups.contains(g.id)) {
        rows.add(LayerDisplayRow.GroupHeader(group = g, childCount = 0))
      }
    }
    return rows
  }

  fun groupSelectedLayers(
    layers: List<VectorShapeLayer>,
    layerGroups: List<LayerGroupFolder>,
    selectedLayerIds: Set<String>,
    groupName: String,
  ): Pair<List<VectorShapeLayer>, List<LayerGroupFolder>> {
    val selected = layers.filter { selectedLayerIds.contains(it.id) }
    if (selected.size < 2) return layers to layerGroups

    val newGroup =
      LayerGroupFolder(
        id = VectorMath.newId(),
        name = groupName.trim().ifBlank { "Group ${layerGroups.size + 1}" },
        isExpanded = true,
        isVisible = true,
        isLocked = false,
      )
    val topmostSelectedIdx = layers.indexOfLast { selectedLayerIds.contains(it.id) }
    val updated = mutableListOf<VectorShapeLayer>()
    layers.forEachIndexed { idx, layer ->
      if (selectedLayerIds.contains(layer.id)) {
        if (idx == topmostSelectedIdx) {
          selected.forEach { sel -> updated.add(sel.copy(groupId = newGroup.id)) }
        }
      } else {
        updated.add(layer)
      }
    }
    val nextGroups = listOf(newGroup) + layerGroups
    return normalizeContiguousGroups(updated, nextGroups) to nextGroups
  }

  fun addLayerToGroup(
    layers: List<VectorShapeLayer>,
    layerGroups: List<LayerGroupFolder>,
    layerId: String,
    groupId: String,
  ): List<VectorShapeLayer> {
    val target = layers.find { it.id == layerId } ?: return layers
    val others = layers.filterNot { it.id == layerId }
    val updatedLayer = target.copy(groupId = groupId)
    val lastGroupIdx = others.indexOfLast { it.groupId == groupId }
    val combined =
      if (lastGroupIdx >= 0) {
        others.toMutableList().apply { add(lastGroupIdx + 1, updatedLayer) }
      } else {
        others + updatedLayer
      }
    return normalizeContiguousGroups(combined, layerGroups)
  }

  fun removeLayerFromGroup(
    layers: List<VectorShapeLayer>,
    layerGroups: List<LayerGroupFolder>,
    layerId: String,
  ): List<VectorShapeLayer> {
    val target = layers.find { it.id == layerId } ?: return layers
    val oldGroupId = target.groupId ?: return layers
    val others = layers.filterNot { it.id == layerId }
    val ungrouped = target.copy(groupId = null)
    val lastSiblingIdx = others.indexOfLast { it.groupId == oldGroupId }
    val combined =
      if (lastSiblingIdx >= 0) {
        others.toMutableList().apply { add(lastSiblingIdx + 1, ungrouped) }
      } else {
        val oldIdx = layers.indexOfFirst { it.id == layerId }.coerceIn(0, others.size)
        others.toMutableList().apply { add(oldIdx, ungrouped) }
      }
    return normalizeContiguousGroups(combined, layerGroups)
  }

  /**
   * Moves a layer or group one step UP (front/top on canvas, [moveUpInList] = true)
   * or DOWN (back/bottom on canvas, [moveUpInList] = false).
   */
  fun moveRowStep(
    layers: List<VectorShapeLayer>,
    layerGroups: List<LayerGroupFolder>,
    rowKey: String,
    moveUpInList: Boolean,
  ): Pair<List<VectorShapeLayer>, List<LayerGroupFolder>> {
    val normalized = normalizeContiguousGroups(layers, layerGroups)
    if (rowKey.startsWith("lyr_")) {
      val layerId = rowKey.removePrefix("lyr_")
      val target = normalized.find { it.id == layerId } ?: return normalized to layerGroups
      val gid = target.groupId
      if (gid != null) {
        // Reorder inside group (still updates real-time render order on canvas!)
        val groupIndices = normalized.indices.filter { normalized[it].groupId == gid }
        val posInGroup = groupIndices.indexOfFirst { normalized[it].id == layerId }
        if (posInGroup < 0) return normalized to layerGroups
        val swapPosInGroup = if (moveUpInList) posInGroup + 1 else posInGroup - 1
        if (swapPosInGroup !in groupIndices.indices) return normalized to layerGroups
        val aIdx = groupIndices[posInGroup]
        val bIdx = groupIndices[swapPosInGroup]
        val mutable = normalized.toMutableList()
        val tmp = mutable[aIdx]
        mutable[aIdx] = mutable[bIdx]
        mutable[bIdx] = tmp
        return mutable to layerGroups
      } else {
        // Top-level ungrouped layer: swap block with adjacent top-level block
        val blocks = buildBottomToTopBlocks(normalized, layerGroups).toMutableList()
        val bIdx = blocks.indexOfFirst { it.groupId == null && it.layersBottomToTop.firstOrNull()?.id == layerId }
        if (bIdx < 0) return normalized to layerGroups
        val swapIdx = if (moveUpInList) bIdx + 1 else bIdx - 1
        if (swapIdx !in blocks.indices) return normalized to layerGroups
        val tmp = blocks[bIdx]
        blocks[bIdx] = blocks[swapIdx]
        blocks[swapIdx] = tmp
        return blocks.flatMap { it.layersBottomToTop } to layerGroups
      }
    } else if (rowKey.startsWith("grp_")) {
      val gid = rowKey.removePrefix("grp_")
      val blocks = buildBottomToTopBlocks(normalized, layerGroups).toMutableList()
      val bIdx = blocks.indexOfFirst { it.groupId == gid }
      if (bIdx >= 0) {
        val swapIdx = if (moveUpInList) bIdx + 1 else bIdx - 1
        if (swapIdx !in blocks.indices) return normalized to layerGroups
        val tmp = blocks[bIdx]
        blocks[bIdx] = blocks[swapIdx]
        blocks[swapIdx] = tmp
        return blocks.flatMap { it.layersBottomToTop } to layerGroups
      } else {
        // Empty group: reorder within layerGroups list
        val gIdx = layerGroups.indexOfFirst { it.id == gid }
        if (gIdx < 0) return normalized to layerGroups
        val swapGIdx = if (moveUpInList) gIdx - 1 else gIdx + 1
        if (swapGIdx !in layerGroups.indices) return normalized to layerGroups
        val mutableG = layerGroups.toMutableList()
        val tmp = mutableG[gIdx]
        mutableG[gIdx] = mutableG[swapGIdx]
        mutableG[swapGIdx] = tmp
        return normalized to mutableG
      }
    }
    return normalized to layerGroups
  }

  fun duplicateLayer(
    layers: List<VectorShapeLayer>,
    layerGroups: List<LayerGroupFolder>,
    layerId: String,
  ): Pair<List<VectorShapeLayer>, VectorShapeLayer?> {
    val idx = layers.indexOfFirst { it.id == layerId }
    if (idx < 0) return layers to null
    val src = layers[idx]
    val cloned =
      src.copy(
        id = VectorMath.newId(),
        name = "${src.name} Copy",
        points = src.points.map { it.copy(id = VectorMath.newId()) },
      )
    val mutable = layers.toMutableList().apply { add(idx + 1, cloned) }
    return normalizeContiguousGroups(mutable, layerGroups) to cloned
  }

  fun duplicateGroup(
    layers: List<VectorShapeLayer>,
    layerGroups: List<LayerGroupFolder>,
    groupId: String,
  ): Triple<List<VectorShapeLayer>, List<LayerGroupFolder>, LayerGroupFolder?> {
    val group = layerGroups.find { it.id == groupId } ?: return Triple(layers, layerGroups, null)
    val newGroup =
      group.copy(
        id = VectorMath.newId(),
        name = "${group.name} Copy",
      )
    val children = layers.filter { it.groupId == groupId }
    val clonedChildren =
      children.map { src ->
        src.copy(
          id = VectorMath.newId(),
          name = "${src.name} Copy",
          groupId = newGroup.id,
          points = src.points.map { it.copy(id = VectorMath.newId()) },
        )
      }
    val insertAfterIdx = layers.indexOfLast { it.groupId == groupId }
    val updatedLayers =
      if (clonedChildren.isEmpty()) {
        layers
      } else if (insertAfterIdx >= 0) {
        layers.toMutableList().apply { addAll(insertAfterIdx + 1, clonedChildren) }
      } else {
        layers + clonedChildren
      }
    val gIdx = layerGroups.indexOfFirst { it.id == groupId }.coerceAtLeast(0)
    val updatedGroups = layerGroups.toMutableList().apply { add(gIdx, newGroup) }
    return Triple(normalizeContiguousGroups(updatedLayers, updatedGroups), updatedGroups, newGroup)
  }
}
