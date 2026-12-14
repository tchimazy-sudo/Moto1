package com.moto1.rig.engine

import android.content.Context
import com.moto1.rig.model.Bone
import com.moto1.rig.model.BonePose
import com.moto1.rig.model.Keyframe
import com.moto1.rig.model.PointMode
import com.moto1.rig.model.RigProject
import com.moto1.rig.model.Vec2
import com.moto1.rig.model.VectorPoint
import com.moto1.rig.model.VectorShapeLayer
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.json.JSONArray
import org.json.JSONObject

object ProjectSerializer {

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

    val layersArr = JSONArray()
    project.layers.forEach { layer ->
      val lObj = JSONObject()
      lObj.put("id", layer.id)
      lObj.put("name", layer.name)
      lObj.put("isClosed", layer.isClosed)
      lObj.put("strokeColorArgb", layer.strokeColorArgb)
      lObj.put("strokeWidth", layer.strokeWidth.toDouble())
      lObj.put("fillColorArgb", layer.fillColorArgb ?: JSONObject.NULL)
      lObj.put("isVisible", layer.isVisible)
      lObj.put("isLocked", layer.isLocked)
      lObj.put("zDepth", layer.zDepth.toDouble())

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
      layersArr.put(lObj)
    }
    root.put("layers", layersArr)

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
        val lObj = layersArr.getJSONObject(i)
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
        layers.add(
          VectorShapeLayer(
            id = lObj.getString("id"),
            name = lObj.getString("name"),
            points = pts,
            isClosed = lObj.optBoolean("isClosed", true),
            strokeColorArgb = lObj.optLong("strokeColorArgb", 0xFFCBD5E1),
            strokeWidth = lObj.optDouble("strokeWidth", 3.0).toFloat(),
            fillColorArgb = if (lObj.isNull("fillColorArgb")) null else lObj.getLong("fillColorArgb"),
            isVisible = lObj.optBoolean("isVisible", true),
            isLocked = lObj.optBoolean("isLocked", false),
            zDepth = lObj.optDouble("zDepth", 0.0).toFloat(),
          )
        )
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
        kfs.add(Keyframe(timeMs = kObj.getInt("timeMs"), bonePoses = posesMap))
      }

      RigProject(
        id = root.getString("id"),
        name = root.getString("name"),
        stageWidth = root.optDouble("stageWidth", 640.0).toFloat(),
        stageHeight = root.optDouble("stageHeight", 480.0).toFloat(),
        durationMs = root.optInt("durationMs", 1000),
        layers = layers,
        bones = bones,
        keyframes = kfs.ifEmpty { listOf(Keyframe(0)) },
        referencePhotoPath = if (root.isNull("referencePhotoPath")) null else root.optString("referencePhotoPath").takeIf { it.isNotBlank() },
        referencePhotoVisible = root.optBoolean("referencePhotoVisible", true),
        referencePhotoOpacity = root.optDouble("referencePhotoOpacity", 0.45).toFloat(),
        referencePhotoScale = root.optDouble("referencePhotoScale", 1.0).toFloat(),
      )
    } catch (_: Exception) {
      null
    }
  }

  fun toSvg(project: RigProject, timeMs: Int = 0): String {
    val poses = VectorMath.interpolateBonePoses(project.bones, project.keyframes, timeMs)
    val resolved = VectorMath.resolveBones(project.bones, poses)
    val halfW = project.stageWidth / 2f
    val halfH = project.stageHeight / 2f
    val sb = StringBuilder()
    sb.append(
      """<svg xmlns="http://www.w3.org/2000/svg" viewBox="${-halfW} ${-halfH} ${project.stageWidth} ${project.stageHeight}" width="${project.stageWidth}" height="${project.stageHeight}">"""
    )
    sb.append("\n  <rect x=\"${-halfW}\" y=\"${-halfH}\" width=\"${project.stageWidth}\" height=\"${project.stageHeight}\" fill=\"#111111\"/>\n")
    project.layers.filter { it.isVisible && it.points.size >= 2 }.forEach { layer ->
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
      val fillHex = layer.fillColorArgb?.let { String.format("#%06X", (0xFFFFFF and it.toInt())) } ?: "none"
      val strokeHex = String.format("#%06X", (0xFFFFFF and layer.strokeColorArgb.toInt()))
      sb.append(
        """  <path id="${layer.name}" d="$d" fill="$fillHex" stroke="$strokeHex" stroke-width="${layer.strokeWidth}" stroke-linecap="round" stroke-linejoin="round"/>"""
      )
      sb.append("\n")
    }
    sb.append("</svg>")
    return sb.toString()
  }

  fun exportProjectZip(context: Context, project: RigProject): File {
    val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
    val safeName = project.name.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "moto1_project" }
    val zipFile = File(exportDir, "${safeName}_rig.zip")
    ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
      zos.putNextEntry(ZipEntry("project.json"))
      zos.write(toJson(project).toByteArray(Charsets.UTF_8))
      zos.closeEntry()

      zos.putNextEntry(ZipEntry("frame_0ms.svg"))
      zos.write(toSvg(project, 0).toByteArray(Charsets.UTF_8))
      zos.closeEntry()

      if (project.keyframes.size > 1) {
        project.keyframes.forEach { kf ->
          zos.putNextEntry(ZipEntry("frame_${kf.timeMs}ms.svg"))
          zos.write(toSvg(project, kf.timeMs).toByteArray(Charsets.UTF_8))
          zos.closeEntry()
        }
      }
    }
    return zipFile
  }

  fun saveProjectLocally(context: Context, project: RigProject) {
    val dir = File(context.filesDir, "projects").apply { mkdirs() }
    val file = File(dir, "${project.id}.json")
    file.writeText(toJson(project), Charsets.UTF_8)
  }

  fun listSavedProjects(context: Context): List<RigProject> {
    val dir = File(context.filesDir, "projects")
    if (!dir.exists()) return emptyList()
    return dir.listFiles { f -> f.extension == "json" }
      ?.mapNotNull { fromJson(it.readText(Charsets.UTF_8)) }
      ?.sortedBy { it.name }
      ?: emptyList()
  }

  fun deleteSavedProject(context: Context, projectId: String) {
    val file = File(File(context.filesDir, "projects"), "$projectId.json")
    if (file.exists()) file.delete()
  }
}
