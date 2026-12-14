package com.moto1.rig.engine

import android.content.Context
import android.graphics.Bitmap
import com.moto1.rig.model.Bone
import com.moto1.rig.model.BonePose
import com.moto1.rig.model.Keyframe
import com.moto1.rig.model.LayerGroupFolder
import com.moto1.rig.model.PointMode
import com.moto1.rig.model.ResolvedBone
import com.moto1.rig.model.RigProject
import com.moto1.rig.model.SavedProjectMeta
import com.moto1.rig.model.SwitchKind
import com.moto1.rig.model.SwitchLayerGroup
import com.moto1.rig.model.SwitchVariant
import com.moto1.rig.model.Vec2
import com.moto1.rig.model.VectorPoint
import com.moto1.rig.model.VectorShapeLayer
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.json.JSONArray
import org.json.JSONObject

object ProjectSerializer {

  private fun serializeLayer(layer: VectorShapeLayer): JSONObject {
    val lObj = JSONObject()
    lObj.put("id", layer.id)
    lObj.put("name", layer.name)
    lObj.put("isClosed", layer.isClosed)
    lObj.put("strokeColorArgb", layer.strokeColorArgb)
    lObj.put("strokeWidth", layer.strokeWidth.toDouble())
    lObj.put("fillColorArgb", layer.fillColorArgb ?: JSONObject.NULL)
    lObj.put("opacity", layer.opacity.toDouble())
    lObj.put("isVisible", layer.isVisible)
    lObj.put("isLocked", layer.isLocked)
    lObj.put("zDepth", layer.zDepth.toDouble())
    lObj.put("groupId", layer.groupId ?: JSONObject.NULL)

    val ptsArr = JSONArray()
    layer.points.forEach { pt ->
      val pObj = JSONObject()
      pObj.put("id", pt.id)
      pObj.put("x", pt.pos.x.toDouble())
      pObj.put("y", pt.pos.y.toDouble())
      pObj.put("inX", pt.handleIn.x.toDouble())
      pObj.put("inY", pt.handleIn.y.toDouble())
      pObj.put("outX", pt.handleOut.x.toDouble())
      pObj.put("outY", pt.handleOut.y.toDouble())
      pObj.put("mode", pt.mode.name)
      pObj.put("boundBoneId", pt.boundBoneId ?: JSONObject.NULL)
      ptsArr.put(pObj)
    }
    lObj.put("points", ptsArr)
    return lObj
  }

  private fun deserializeLayer(
    lObj: JSONObject,
    restResolved: Map<String, ResolvedBone>,
  ): VectorShapeLayer {
    val ptsArr = lObj.getJSONArray("points")
    val pts = mutableListOf<VectorPoint>()
    for (j in 0 until ptsArr.length()) {
      val pObj = ptsArr.getJSONObject(j)
      val boundId = if (pObj.isNull("boundBoneId")) null else pObj.getString("boundBoneId")
      val rawPt =
        VectorPoint(
          id = pObj.getString("id"),
          pos = Vec2(pObj.getDouble("x").toFloat(), pObj.getDouble("y").toFloat()),
          handleIn = Vec2(pObj.getDouble("inX").toFloat(), pObj.getDouble("inY").toFloat()),
          handleOut = Vec2(pObj.getDouble("outX").toFloat(), pObj.getDouble("outY").toFloat()),
          mode = PointMode.valueOf(pObj.optString("mode", PointMode.SMOOTH.name)),
          boundBoneId = boundId,
        )
      val rb = boundId?.let { restResolved[it] }
      pts.add(if (rb != null) VectorMath.computePointLocalBinding(rawPt, rb) else rawPt)
    }
    return VectorShapeLayer(
      id = lObj.getString("id"),
      name = lObj.getString("name"),
      points = pts,
      isClosed = lObj.optBoolean("isClosed", true),
      strokeColorArgb = lObj.optLong("strokeColorArgb", 0xFFCBD5E1),
      strokeWidth = lObj.optDouble("strokeWidth", 3.0).toFloat(),
      fillColorArgb = if (lObj.isNull("fillColorArgb")) null else lObj.getLong("fillColorArgb"),
      opacity = lObj.optDouble("opacity", 1.0).toFloat().coerceIn(0f, 1f),
      isVisible = lObj.optBoolean("isVisible", true),
      isLocked = lObj.optBoolean("isLocked", false),
      zDepth = lObj.optDouble("zDepth", 0.0).toFloat(),
      groupId = if (lObj.isNull("groupId")) null else lObj.optString("groupId").takeIf { it.isNotBlank() },
    )
  }

  fun toJson(project: RigProject): String {
    val root = JSONObject()
    root.put("id", project.id)
    root.put("name", project.name)
    root.put("stageWidth", project.stageWidth.toDouble())
    root.put("stageHeight", project.stageHeight.toDouble())
    root.put("durationMs", project.durationMs)
    root.put("referencePhotoPath", project.referencePhotoPath ?: JSONObject.NULL)
    root.put("referencePhotoVisible", project.referencePhotoVisible)
    root.put("referencePhotoOpacity", project.referencePhotoOpacity.toDouble())
    root.put("referencePhotoScale", project.referencePhotoScale.toDouble())
    root.put("referencePhotoOffsetX", project.referencePhotoOffset.x.toDouble())
    root.put("referencePhotoOffsetY", project.referencePhotoOffset.y.toDouble())
    root.put("referencePhotoRotationDeg", project.referencePhotoRotationDeg.toDouble())
    root.put("referencePhotoLocked", project.referencePhotoLocked)

    val layersArr = JSONArray()
    project.layers.forEach { layer -> layersArr.put(serializeLayer(layer)) }
    root.put("layers", layersArr)

    val layerGroupsArr = JSONArray()
    project.layerGroups.forEach { grp ->
      layerGroupsArr.put(
        JSONObject().apply {
          put("id", grp.id)
          put("name", grp.name)
          put("isExpanded", grp.isExpanded)
          put("isVisible", grp.isVisible)
          put("isLocked", grp.isLocked)
        }
      )
    }
    root.put("layerGroups", layerGroupsArr)

    val switchArr = JSONArray()
    project.switchGroups.forEach { group ->
      val gObj = JSONObject()
      gObj.put("id", group.id)
      gObj.put("name", group.name)
      gObj.put("kind", group.kind.name)
      gObj.put("activeVariantId", group.activeVariantId)
      gObj.put("isVisible", group.isVisible)
      gObj.put("isLocked", group.isLocked)
      gObj.put("opacity", group.opacity.toDouble())
      val varsArr = JSONArray()
      group.variants.forEach { variant ->
        val vObj = JSONObject()
        vObj.put("id", variant.id)
        vObj.put("name", variant.name)
        val shapesArr = JSONArray()
        variant.shapes.forEach { shape -> shapesArr.put(serializeLayer(shape)) }
        vObj.put("shapes", shapesArr)
        varsArr.put(vObj)
      }
      gObj.put("variants", varsArr)
      switchArr.put(gObj)
    }
    root.put("switchGroups", switchArr)

    val bonesArr = JSONArray()
    project.bones.forEach { bone ->
      val bObj = JSONObject()
      bObj.put("id", bone.id)
      bObj.put("name", bone.name)
      bObj.put("parentId", bone.parentId ?: JSONObject.NULL)
      bObj.put("headX", bone.restHead.x.toDouble())
      bObj.put("headY", bone.restHead.y.toDouble())
      bObj.put("length", bone.length.toDouble())
      bObj.put("restLocalAngleDeg", bone.restLocalAngleDeg.toDouble())
      bObj.put("colorArgb", bone.colorArgb)
      bonesArr.put(bObj)
    }
    root.put("bones", bonesArr)

    val kfsArr = JSONArray()
    project.keyframes.forEach { kf ->
      val kObj = JSONObject()
      kObj.put("timeMs", kf.timeMs)
      val posesObj = JSONObject()
      kf.bonePoses.forEach { (boneId, pose) ->
        val bpObj = JSONObject()
        bpObj.put("dx", pose.offset.x.toDouble())
        bpObj.put("dy", pose.offset.y.toDouble())
        bpObj.put("angleDeltaDeg", pose.angleDeltaDeg.toDouble())
        posesObj.put(boneId, bpObj)
      }
      kObj.put("bonePoses", posesObj)
      val swObj = JSONObject()
      kf.switchStates.forEach { (groupId, variantId) -> swObj.put(groupId, variantId) }
      kObj.put("switchStates", swObj)
      kfsArr.put(kObj)
    }
    root.put("keyframes", kfsArr)
    return root.toString(2)
  }

  fun fromJson(json: String): RigProject? {
    return try {
      val root = JSONObject(json)
      val bones = mutableListOf<Bone>()
      val bonesArr = root.optJSONArray("bones") ?: JSONArray()
      for (i in 0 until bonesArr.length()) {
        val bObj = bonesArr.getJSONObject(i)
        bones.add(
          Bone(
            id = bObj.getString("id"),
            name = bObj.getString("name"),
            parentId = if (bObj.isNull("parentId")) null else bObj.getString("parentId"),
            restHead = Vec2(bObj.getDouble("headX").toFloat(), bObj.getDouble("headY").toFloat()),
            length = bObj.getDouble("length").toFloat(),
            restLocalAngleDeg = bObj.getDouble("restLocalAngleDeg").toFloat(),
            colorArgb = bObj.optLong("colorArgb", 0xFF00BFA5),
          )
        )
      }
      val restResolved = VectorMath.resolveBones(bones)

      val layers = mutableListOf<VectorShapeLayer>()
      val layersArr = root.optJSONArray("layers") ?: JSONArray()
      for (i in 0 until layersArr.length()) {
        layers.add(deserializeLayer(layersArr.getJSONObject(i), restResolved))
      }

      val layerGroups = mutableListOf<LayerGroupFolder>()
      val lgArr = root.optJSONArray("layerGroups") ?: JSONArray()
      for (i in 0 until lgArr.length()) {
        val gObj = lgArr.getJSONObject(i)
        layerGroups.add(
          LayerGroupFolder(
            id = gObj.getString("id"),
            name = gObj.optString("name", "Group"),
            isExpanded = gObj.optBoolean("isExpanded", true),
            isVisible = gObj.optBoolean("isVisible", true),
            isLocked = gObj.optBoolean("isLocked", false),
          )
        )
      }

      val switchGroups = mutableListOf<SwitchLayerGroup>()
      val switchArr = root.optJSONArray("switchGroups") ?: JSONArray()
      for (i in 0 until switchArr.length()) {
        val gObj = switchArr.getJSONObject(i)
        val kindStr = gObj.optString("kind", SwitchKind.CUSTOM.name)
        val kind = runCatching { SwitchKind.valueOf(kindStr) }.getOrDefault(SwitchKind.CUSTOM)
        val varsArr = gObj.optJSONArray("variants") ?: JSONArray()
        val variants = mutableListOf<SwitchVariant>()
        for (vIdx in 0 until varsArr.length()) {
          val vObj = varsArr.getJSONObject(vIdx)
          val shapesArr = vObj.optJSONArray("shapes") ?: JSONArray()
          val shapes = mutableListOf<VectorShapeLayer>()
          for (sIdx in 0 until shapesArr.length()) {
            shapes.add(deserializeLayer(shapesArr.getJSONObject(sIdx), restResolved))
          }
          variants.add(
            SwitchVariant(
              id = vObj.getString("id"),
              name = vObj.getString("name"),
              shapes = shapes,
            )
          )
        }
        if (variants.isNotEmpty()) {
          val activeVar = gObj.optString("activeVariantId", variants.first().id)
          switchGroups.add(
            SwitchLayerGroup(
              id = gObj.getString("id"),
              name = gObj.getString("name"),
              kind = kind,
              variants = variants,
              activeVariantId = if (variants.any { it.id == activeVar }) activeVar else variants.first().id,
              isVisible = gObj.optBoolean("isVisible", true),
              isLocked = gObj.optBoolean("isLocked", false),
              opacity = gObj.optDouble("opacity", 1.0).toFloat().coerceIn(0f, 1f),
            )
          )
        }
      }

      val kfs = mutableListOf<Keyframe>()
      val kfsArr = root.optJSONArray("keyframes") ?: JSONArray()
      for (i in 0 until kfsArr.length()) {
        val kObj = kfsArr.getJSONObject(i)
        val posesMap = mutableMapOf<String, BonePose>()
        val posesObj = kObj.optJSONObject("bonePoses") ?: JSONObject()
        val keys = posesObj.keys()
        while (keys.hasNext()) {
          val boneId = keys.next()
          val bpObj = posesObj.getJSONObject(boneId)
          posesMap[boneId] =
            BonePose(
              boneId = boneId,
              offset = Vec2(bpObj.getDouble("dx").toFloat(), bpObj.getDouble("dy").toFloat()),
              angleDeltaDeg = bpObj.getDouble("angleDeltaDeg").toFloat(),
            )
        }
        val switchMap = mutableMapOf<String, String>()
        val swObj = kObj.optJSONObject("switchStates")
        if (swObj != null) {
          val swKeys = swObj.keys()
          while (swKeys.hasNext()) {
            val gId = swKeys.next()
            switchMap[gId] = swObj.getString(gId)
          }
        }
        kfs.add(Keyframe(timeMs = kObj.getInt("timeMs"), bonePoses = posesMap, switchStates = switchMap))
      }

      RigProject(
        id = root.getString("id"),
        name = root.getString("name"),
        stageWidth = root.optDouble("stageWidth", 640.0).toFloat(),
        stageHeight = root.optDouble("stageHeight", 480.0).toFloat(),
        durationMs = root.optInt("durationMs", 1000),
        layers = layers,
        layerGroups = layerGroups,
        switchGroups = switchGroups,
        bones = bones,
        keyframes = kfs.ifEmpty { listOf(Keyframe(0)) },
        referencePhotoPath = if (root.isNull("referencePhotoPath")) null else root.optString("referencePhotoPath").takeIf { it.isNotBlank() },
        referencePhotoVisible = root.optBoolean("referencePhotoVisible", true),
        referencePhotoOpacity = root.optDouble("referencePhotoOpacity", 0.45).toFloat(),
        referencePhotoScale = root.optDouble("referencePhotoScale", 1.0).toFloat(),
        referencePhotoOffset =
          Vec2(
            root.optDouble("referencePhotoOffsetX", 0.0).toFloat(),
            root.optDouble("referencePhotoOffsetY", 0.0).toFloat(),
          ),
        referencePhotoRotationDeg = root.optDouble("referencePhotoRotationDeg", 0.0).toFloat(),
        referencePhotoLocked = root.optBoolean("referencePhotoLocked", false),
      )
    } catch (_: Exception) {
      null
    }
  }

  private fun appendShapeSvg(
    sb: StringBuilder,
    layer: VectorShapeLayer,
    resolved: Map<String, ResolvedBone>,
    effectiveOpacity: Float,
  ) {
    if (layer.points.size < 2 || effectiveOpacity <= 0.001f) return
    val pts = VectorMath.evaluatePosedPoints(layer, resolved)
    val d = StringBuilder()
    d.append("M ${pts[0].pos.x} ${pts[0].pos.y}")
    val segCount = if (layer.isClosed) pts.size else pts.size - 1
    for (i in 0 until segCount) {
      val a = pts[i]
      val b = pts[(i + 1) % pts.size]
      val c1 = a.pos + a.handleOut
      val c2 = b.pos + b.handleIn
      d.append(" C ${c1.x} ${c1.y}, ${c2.x} ${c2.y}, ${b.pos.x} ${b.pos.y}")
    }
    if (layer.isClosed) d.append(" Z")
    val fillHex = layer.fillColorArgb?.let { String.format(Locale.US, "#%06X", (0xFFFFFF and it.toInt())) } ?: "none"
    val strokeHex = String.format(Locale.US, "#%06X", (0xFFFFFF and layer.strokeColorArgb.toInt()))
    val safeId = layer.name.replace("\"", "'")
    val opStr = String.format(Locale.US, "%.3f", effectiveOpacity.coerceIn(0f, 1f))
    sb.append(
      """  <path id="$safeId" d="$d" fill="$fillHex" stroke="$strokeHex" stroke-width="${layer.strokeWidth}" opacity="$opStr" stroke-linecap="round" stroke-linejoin="round"/>"""
    )
    sb.append("\n")
  }

  fun toSvg(project: RigProject, timeMs: Int = 0): String {
    val poses = VectorMath.interpolateBonePoses(project.bones, project.keyframes, timeMs)
    val resolved = VectorMath.resolveBones(project.bones, poses)
    val switchStates = VectorMath.resolveSwitchVariantIds(project.switchGroups, project.keyframes, timeMs)
    val halfW = project.stageWidth / 2f
    val halfH = project.stageHeight / 2f
    val sb = StringBuilder()
    sb.append(
      """<svg xmlns="http://www.w3.org/2000/svg" viewBox="${-halfW} ${-halfH} ${project.stageWidth} ${project.stageHeight}" width="${project.stageWidth}" height="${project.stageHeight}">"""
    )
    sb.append("\n  <rect x=\"${-halfW}\" y=\"${-halfH}\" width=\"${project.stageWidth}\" height=\"${project.stageHeight}\" fill=\"#111111\"/>\n")

    val groupsById = project.layerGroups.associateBy { it.id }
    project.layers.filter { LayerOrderEngine.isLayerEffectivelyVisible(it, groupsById) }.forEach { layer ->
      appendShapeSvg(sb, layer, resolved, layer.opacity)
    }

    project.switchGroups.filter { it.isVisible }.forEach { group ->
      val activeVarId = switchStates[group.id] ?: group.activeVariantId
      val variant = group.variants.find { it.id == activeVarId } ?: group.variants.firstOrNull()
      variant?.shapes?.filter { it.isVisible }?.forEach { shape ->
        appendShapeSvg(sb, shape, resolved, (group.opacity * shape.opacity).coerceIn(0f, 1f))
      }
    }

    sb.append("</svg>")
    return sb.toString()
  }

  private fun buildManifest(project: RigProject): String {
    val sb = StringBuilder()
    sb.appendLine("Toonzity Rig Export")
    sb.appendLine("Project: ${project.name}")
    sb.appendLine("Duration: ${project.durationMs}ms (${project.keyframes.size} keyframes)")
    sb.appendLine("Bones: ${project.bones.size}")
    sb.appendLine()
    sb.appendLine("Vector Layers (${project.layers.size}):")
    project.layers.forEach { layer ->
      sb.appendLine("  - ${layer.name} | opacity=${(layer.opacity * 100).toInt()}% | visible=${layer.isVisible} | points=${layer.points.size}")
    }
    sb.appendLine()
    sb.appendLine("Switch Layers (${project.switchGroups.size}):")
    project.switchGroups.forEach { group ->
      val variantsList = group.variants.joinToString(", ") { it.name }
      val activeName = group.variants.find { it.id == group.activeVariantId }?.name ?: group.activeVariantId
      sb.appendLine("  - ${group.name} (${group.kind.name}) | opacity=${(group.opacity * 100).toInt()}% | active=$activeName | states=[$variantsList]")
    }
    return sb.toString()
  }

  fun exportProjectZip(context: Context, project: RigProject): File {
    val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
    val safeName = project.name.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "toonzity_project" }
    val zipFile = File(exportDir, "${safeName}_rig.zip")
    ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
      zos.putNextEntry(ZipEntry("project.json"))
      zos.write(toJson(project).toByteArray(Charsets.UTF_8))
      zos.closeEntry()

      zos.putNextEntry(ZipEntry("README_export.txt"))
      zos.write(buildManifest(project).toByteArray(Charsets.UTF_8))
      zos.closeEntry()

      val frameTimes = (listOf(0) + project.keyframes.map { it.timeMs }).distinct().sorted()
      frameTimes.forEach { timeMs ->
        zos.putNextEntry(ZipEntry("frame_${timeMs}ms.svg"))
        zos.write(toSvg(project, timeMs).toByteArray(Charsets.UTF_8))
        zos.closeEntry()
      }
    }
    return zipFile
  }

  fun saveProjectLocally(context: Context, project: RigProject) {
    val dir = File(context.filesDir, "projects").apply { mkdirs() }
    val file = File(dir, "${project.id}.json")
    file.writeText(toJson(project), Charsets.UTF_8)
    val thumbFile = File(dir, "${project.id}.png")
    runCatching {
      val bmp = Mp4VideoExporter.renderThumbnailBitmap(project, 160, 120)
      FileOutputStream(thumbFile).use { out ->
        bmp.compress(Bitmap.CompressFormat.PNG, 90, out)
      }
      bmp.recycle()
    }
  }

  fun listSavedProjects(context: Context): List<RigProject> {
    return listSavedProjectsWithMeta(context).map { it.project }
  }

  fun listSavedProjectsWithMeta(context: Context): List<SavedProjectMeta> {
    val dir = File(context.filesDir, "projects")
    if (!dir.exists()) return emptyList()
    return dir.listFiles { f -> f.extension == "json" }
      ?.mapNotNull { file ->
        val project = fromJson(file.readText(Charsets.UTF_8)) ?: return@mapNotNull null
        val thumbFile = File(dir, "${project.id}.png")
        SavedProjectMeta(
          project = project,
          updatedAtMs = file.lastModified(),
          thumbnailPath = if (thumbFile.exists()) thumbFile.absolutePath else null,
        )
      }
      ?.sortedByDescending { it.updatedAtMs }
      ?: emptyList()
  }

  fun deleteSavedProject(context: Context, projectId: String) {
    val dir = File(context.filesDir, "projects")
    val file = File(dir, "$projectId.json")
    if (file.exists()) file.delete()
    val thumb = File(dir, "$projectId.png")
    if (thumb.exists()) thumb.delete()
  }
}
