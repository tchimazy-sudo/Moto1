package com.moto1.rig.engine

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.moto1.rig.model.AchievementId
import com.moto1.rig.model.AchievementStatus
import com.moto1.rig.model.AppLanguage
import com.moto1.rig.model.AppSettings
import com.moto1.rig.model.BodyPresetType
import com.moto1.rig.model.BodyProportions
import com.moto1.rig.model.DailyChallengeInfo
import com.moto1.rig.model.ExportHistoryEntry
import com.moto1.rig.model.LeaderboardAnimator
import com.moto1.rig.model.LeaderboardFilter
import com.moto1.rig.model.SavedBodyTemplate
import com.moto1.rig.model.StudioAvatar
import com.moto1.rig.model.UserProfile
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

data class LeaderboardSnapshot(
  val top10: List<LeaderboardAnimator>,
  val myEntry: LeaderboardAnimator,
  val myRank: Int,
  val likedAnimatorIds: Set<String>,
)

object ToonziPureLogic {

  private data class ChallengeSeed(val title: String, val prompt: String, val tip: String)

  private val challengePool =
    listOf(
      ChallengeSeed("Bounce Loop", "Animate a 1-second loop where a Chibi character jumps and lands smoothly.", "Use 3 keyframes (0ms, 500ms, 1000ms) and Wave Smooth easing."),
      ChallengeSeed("Robot Wave", "Rig a Robot preset and make it wave its mechanical arm while blinking its visor.", "Select Robot in the Body panel and pose Forearm L across 2 keyframes."),
      ChallengeSeed("Tail Wag Joy", "Make the Animal rig wag its tail while tilting its head happily.", "Pose the Tail bone back and forth at 250ms, 500ms, and 750ms."),
      ChallengeSeed("Stickman Ninja", "Create a fast Stickman punch or kick combo with sharp snappy keyframes.", "Apply Stickman preset, toggle Draw/Animate, and export 720p MP4."),
      ChallengeSeed("Talking Portrait", "Use Mouth & Eyes Switch Layers to animate a character saying hello!", "Open Switch Layer, tap Mouth states at different keyframes."),
      ChallengeSeed("Hero Pose", "Pose a Human rig from idle stance into an epic superhero landing.", "Rotate Hip, Spine, and both Thigh bones across your timeline."),
      ChallengeSeed("Color Remix", "Pick 3 custom colors with the Colour Wheel & Eyedropper to style a character.", "Tap the Colour Circle on the main toolbar for HSV + Opacity."),
      ChallengeSeed("Walk Cycle", "Animate two alternating strides with Arms and Legs swinging in opposition.", "Apply Human or Stickman preset and mirror arm/leg keyframes."),
      ChallengeSeed("Surprise Blink", "Animate a character noticing something surprising with Eyes Switch + Jump.", "Combine Eyes Switch (Wide -> Blink -> Normal) with Spine lean."),
      ChallengeSeed("Zero-G Float", "Make a Robot or Chibi float weightlessly across the yellow stage.", "Slow playback to 0.5x or extend duration to 2.00s for floaty motion."),
    )

  fun dateKeyFor(timeMs: Long): String {
    val cal = Calendar.getInstance().apply { timeInMillis = timeMs }
    val y = cal.get(Calendar.YEAR)
    val m = cal.get(Calendar.MONTH) + 1
    val d = cal.get(Calendar.DAY_OF_MONTH)
    return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
  }

  fun challengeForDate(
    dateKey: String,
    dayOfYear: Int,
    completedDates: Set<String>,
  ): DailyChallengeInfo {
    val idx = ((dayOfYear % challengePool.size) + challengePool.size) % challengePool.size
    val seed = challengePool[idx]
    return DailyChallengeInfo(
      dateKey = dateKey,
      title = seed.title,
      prompt = seed.prompt,
      suggestedTip = seed.tip,
      completed = completedDates.contains(dateKey),
      streakCount = completedDates.size,
    )
  }

  private fun baseCommunityAnimators(filter: LeaderboardFilter): List<LeaderboardAnimator> {
    val mult =
      when (filter) {
        LeaderboardFilter.TODAY -> 1
        LeaderboardFilter.THIS_WEEK -> 4
        LeaderboardFilter.ALL_TIME -> 15
      }
    return listOf(
      LeaderboardAnimator("anim_kairo", "KairoMotion", StudioAvatar.ROBOT.id, 6 * mult + 2, 18 * mult + 4),
      LeaderboardAnimator("anim_zara", "ZaraFrame", StudioAvatar.CROWN.id, 5 * mult + 3, 15 * mult + 6),
      LeaderboardAnimator("anim_milo", "MiloVectors", StudioAvatar.BRUSH.id, 5 * mult + 1, 14 * mult + 2),
      LeaderboardAnimator("anim_hana", "HanaChibi", StudioAvatar.CHIBI.id, 4 * mult + 2, 12 * mult + 5),
      LeaderboardAnimator("anim_leo", "LeoRigLab", StudioAvatar.ROCKET.id, 4 * mult, 11 * mult + 1),
      LeaderboardAnimator("anim_nia", "NiaSketch", StudioAvatar.STAR.id, 3 * mult + 2, 9 * mult + 3),
      LeaderboardAnimator("anim_sol", "SolBendy", StudioAvatar.FOX.id, 3 * mult + 1, 8 * mult + 2),
      LeaderboardAnimator("anim_tara", "TaraTween", StudioAvatar.NINJA.id, 2 * mult + 2, 6 * mult + 4),
      LeaderboardAnimator("anim_jin", "JinBones", StudioAvatar.ROBOT.id, 2 * mult + 1, 5 * mult + 2),
      LeaderboardAnimator("anim_ava", "AvaLoop", StudioAvatar.STAR.id, 1 * mult + 2, 4 * mult + 1),
      LeaderboardAnimator("anim_rex", "RexPencil", StudioAvatar.FOX.id, 1 * mult + 1, 3 * mult),
    )
  }

  fun buildLeaderboard(
    filter: LeaderboardFilter,
    profile: UserProfile,
    localLikesById: Map<String, Int>,
    likedIds: Set<String>,
  ): LeaderboardSnapshot {
    val myId = "me_tinotenda"
    val myBaseLikes =
      when (filter) {
        LeaderboardFilter.TODAY -> 5
        LeaderboardFilter.THIS_WEEK -> 22
        LeaderboardFilter.ALL_TIME -> 88
      } + (localLikesById[myId] ?: 0) + (profile.totalAnimations * 2)

    val myEntry =
      LeaderboardAnimator(
        id = myId,
        name = profile.name,
        avatarId = profile.avatarId,
        animationsCount = profile.totalAnimations,
        likes = myBaseLikes,
        isMe = true,
      )

    val others =
      baseCommunityAnimators(filter).map { entry ->
        entry.copy(likes = entry.likes + (localLikesById[entry.id] ?: 0))
      }

    val sorted =
      (others + myEntry).sortedWith(
        compareByDescending<LeaderboardAnimator> { it.likes }
          .thenByDescending { it.animationsCount }
          .thenBy { it.name },
      )
    val myRank = sorted.indexOfFirst { it.isMe }.let { if (it >= 0) it + 1 else sorted.size }
    return LeaderboardSnapshot(
      top10 = sorted.take(10),
      myEntry = myEntry,
      myRank = myRank,
      likedAnimatorIds = likedIds,
    )
  }

  fun computeAchievements(
    totalAnimations: Int,
    exportCount: Int,
    bestRank: Int,
    unlockTimestamps: Map<String, Long>,
  ): List<AchievementStatus> {
    return listOf(
      AchievementStatus(
        id = AchievementId.FIRST_ANIMATION,
        unlocked = totalAnimations >= 1,
        progress = totalAnimations.coerceAtMost(1),
        unlockedAtMs = unlockTimestamps[AchievementId.FIRST_ANIMATION.name],
      ),
      AchievementStatus(
        id = AchievementId.TEN_ANIMATIONS,
        unlocked = totalAnimations >= 10,
        progress = totalAnimations.coerceAtMost(10),
        unlockedAtMs = unlockTimestamps[AchievementId.TEN_ANIMATIONS.name],
      ),
      AchievementStatus(
        id = AchievementId.FIRST_EXPORT,
        unlocked = exportCount >= 1,
        progress = exportCount.coerceAtMost(1),
        unlockedAtMs = unlockTimestamps[AchievementId.FIRST_EXPORT.name],
      ),
      AchievementStatus(
        id = AchievementId.TOP_10,
        unlocked = bestRank in 1..10,
        progress = if (bestRank in 1..10) 1 else 0,
        unlockedAtMs = unlockTimestamps[AchievementId.TOP_10.name],
      ),
    )
  }
}

object ToonziStore {

  private const val PREFS_NAME = "toonzi_studio_prefs"
  private const val KEY_PROFILE_NAME = "profile_name"
  private const val KEY_PROFILE_AVATAR = "profile_avatar"
  private const val KEY_PROFILE_BIO = "profile_bio"
  private const val KEY_TOTAL_ANIMATIONS = "profile_total_animations"
  private const val KEY_DARK_MODE = "settings_dark_mode"
  private const val KEY_SOUND = "settings_sound"
  private const val KEY_AUTOSAVE = "settings_autosave"
  private const val KEY_LANGUAGE = "settings_language"
  private const val KEY_LIKED_IDS = "lb_liked_ids"
  private const val KEY_LIKE_DELTAS_JSON = "lb_like_deltas"
  private const val KEY_COMPLETED_CHALLENGES = "daily_completed_dates"
  private const val KEY_ACHIEVEMENT_TIMES = "achievement_unlock_times"

  const val APP_VERSION = "1.0.0"

  private fun prefs(context: Context) = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  fun loadProfile(context: Context): UserProfile {
    val p = prefs(context)
    return UserProfile(
      name = p.getString(KEY_PROFILE_NAME, null)?.takeIf { it.isNotBlank() } ?: "Tinotenda Arthur Chimhawi",
      avatarId = p.getString(KEY_PROFILE_AVATAR, null) ?: StudioAvatar.CHIBI.id,
      bio = p.getString(KEY_PROFILE_BIO, null) ?: "2D vector & bone rig animator building characters in Toonzity.",
      totalAnimations = p.getInt(KEY_TOTAL_ANIMATIONS, 1).coerceAtLeast(1),
    )
  }

  fun saveProfile(context: Context, profile: UserProfile) {
    prefs(context).edit()
      .putString(KEY_PROFILE_NAME, profile.name)
      .putString(KEY_PROFILE_AVATAR, profile.avatarId)
      .putString(KEY_PROFILE_BIO, profile.bio)
      .putInt(KEY_TOTAL_ANIMATIONS, profile.totalAnimations)
      .apply()
  }

  fun loadSettings(context: Context): AppSettings {
    val p = prefs(context)
    val langName = p.getString(KEY_LANGUAGE, AppLanguage.ENGLISH.name) ?: AppLanguage.ENGLISH.name
    val lang = runCatching { AppLanguage.valueOf(langName) }.getOrDefault(AppLanguage.ENGLISH)
    return AppSettings(
      isDarkMode = p.getBoolean(KEY_DARK_MODE, true),
      soundEnabled = p.getBoolean(KEY_SOUND, true),
      autoSaveEnabled = p.getBoolean(KEY_AUTOSAVE, true),
      language = lang,
    )
  }

  fun saveSettings(context: Context, settings: AppSettings) {
    prefs(context).edit()
      .putBoolean(KEY_DARK_MODE, settings.isDarkMode)
      .putBoolean(KEY_SOUND, settings.soundEnabled)
      .putBoolean(KEY_AUTOSAVE, settings.autoSaveEnabled)
      .putString(KEY_LANGUAGE, settings.language.name)
      .apply()
  }

  fun loadLikedIds(context: Context): Set<String> {
    return prefs(context).getStringSet(KEY_LIKED_IDS, emptySet())?.toSet() ?: emptySet()
  }

  fun loadLikeDeltas(context: Context): Map<String, Int> {
    val raw = prefs(context).getString(KEY_LIKE_DELTAS_JSON, null) ?: return emptyMap()
    return runCatching {
      val obj = JSONObject(raw)
      val out = mutableMapOf<String, Int>()
      obj.keys().forEach { k -> out[k] = obj.optInt(k, 0) }
      out
    }.getOrDefault(emptyMap())
  }

  fun toggleLike(context: Context, animatorId: String): Pair<Set<String>, Map<String, Int>> {
    val liked = loadLikedIds(context).toMutableSet()
    val deltas = loadLikeDeltas(context).toMutableMap()
    if (liked.contains(animatorId)) {
      liked.remove(animatorId)
      deltas[animatorId] = ((deltas[animatorId] ?: 0) - 1).coerceAtLeast(0)
    } else {
      liked.add(animatorId)
      deltas[animatorId] = (deltas[animatorId] ?: 0) + 1
    }
    val obj = JSONObject()
    deltas.forEach { (k, v) -> obj.put(k, v) }
    prefs(context).edit()
      .putStringSet(KEY_LIKED_IDS, liked)
      .putString(KEY_LIKE_DELTAS_JSON, obj.toString())
      .apply()
    return liked to deltas
  }

  fun loadDailyChallenge(context: Context, nowMs: Long = System.currentTimeMillis()): DailyChallengeInfo {
    val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
    val dateKey = ToonziPureLogic.dateKeyFor(nowMs)
    val dayOfYear = cal.get(Calendar.DAY_OF_YEAR)
    val completed = prefs(context).getStringSet(KEY_COMPLETED_CHALLENGES, emptySet()) ?: emptySet()
    return ToonziPureLogic.challengeForDate(dateKey, dayOfYear, completed)
  }

  fun toggleTodayChallengeCompleted(context: Context, nowMs: Long = System.currentTimeMillis()): DailyChallengeInfo {
    val dateKey = ToonziPureLogic.dateKeyFor(nowMs)
    val completed = (prefs(context).getStringSet(KEY_COMPLETED_CHALLENGES, emptySet()) ?: emptySet()).toMutableSet()
    if (completed.contains(dateKey)) completed.remove(dateKey) else completed.add(dateKey)
    prefs(context).edit().putStringSet(KEY_COMPLETED_CHALLENGES, completed).apply()
    return loadDailyChallenge(context, nowMs)
  }

  fun loadAchievements(
    context: Context,
    totalAnimations: Int,
    exportCount: Int,
    bestRank: Int,
  ): List<AchievementStatus> {
    val p = prefs(context)
    val raw = p.getString(KEY_ACHIEVEMENT_TIMES, null)
    val stored =
      runCatching {
        val obj = JSONObject(raw ?: "{}")
        val m = mutableMapOf<String, Long>()
        obj.keys().forEach { k -> m[k] = obj.optLong(k, 0L) }
        m
      }.getOrDefault(mutableMapOf()).toMutableMap()

    val now = System.currentTimeMillis()
    val computed = ToonziPureLogic.computeAchievements(totalAnimations, exportCount, bestRank, stored)
    var changed = false
    computed.forEach { st ->
      if (st.unlocked && !stored.containsKey(st.id.name)) {
        stored[st.id.name] = now
        changed = true
      }
    }
    if (changed) {
      val obj = JSONObject()
      stored.forEach { (k, v) -> obj.put(k, v) }
      p.edit().putString(KEY_ACHIEVEMENT_TIMES, obj.toString()).apply()
    }
    return ToonziPureLogic.computeAchievements(totalAnimations, exportCount, bestRank, stored)
  }

  fun loadSavedBodies(context: Context): List<SavedBodyTemplate> {
    val file = File(context.filesDir, "saved_bodies.json")
    if (!file.exists()) return emptyList()
    return runCatching {
      val arr = JSONArray(file.readText(Charsets.UTF_8))
      val list = mutableListOf<SavedBodyTemplate>()
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        list.add(
          SavedBodyTemplate(
            id = o.getString("id"),
            name = o.getString("name"),
            preset = runCatching { BodyPresetType.valueOf(o.getString("preset")) }.getOrDefault(BodyPresetType.HUMAN),
            proportions =
              BodyProportions(
                headScale = o.optDouble("head", 1.0).toFloat(),
                torsoScale = o.optDouble("torso", 1.0).toFloat(),
                armScale = o.optDouble("arms", 1.0).toFloat(),
                legScale = o.optDouble("legs", 1.0).toFloat(),
              ),
            savedAtMs = o.optLong("savedAtMs", 0L),
          )
        )
      }
      list.sortedByDescending { it.savedAtMs }
    }.getOrDefault(emptyList())
  }

  fun saveCustomBody(context: Context, body: SavedBodyTemplate): List<SavedBodyTemplate> {
    val current = loadSavedBodies(context).filterNot { it.id == body.id }
    val next = listOf(body) + current
    writeSavedBodies(context, next)
    return next
  }

  fun deleteCustomBody(context: Context, bodyId: String): List<SavedBodyTemplate> {
    val next = loadSavedBodies(context).filterNot { it.id == bodyId }
    writeSavedBodies(context, next)
    return next
  }

  private fun writeSavedBodies(context: Context, bodies: List<SavedBodyTemplate>) {
    val arr = JSONArray()
    bodies.forEach { b ->
      arr.put(
        JSONObject().apply {
          put("id", b.id)
          put("name", b.name)
          put("preset", b.preset.name)
          put("head", b.proportions.headScale.toDouble())
          put("torso", b.proportions.torsoScale.toDouble())
          put("arms", b.proportions.armScale.toDouble())
          put("legs", b.proportions.legScale.toDouble())
          put("savedAtMs", b.savedAtMs)
        }
      )
    }
    File(context.filesDir, "saved_bodies.json").writeText(arr.toString(), Charsets.UTF_8)
  }

  fun loadExportHistory(context: Context): List<ExportHistoryEntry> {
    val file = File(context.filesDir, "export_history.json")
    if (!file.exists()) return emptyList()
    return runCatching {
      val arr = JSONArray(file.readText(Charsets.UTF_8))
      val list = mutableListOf<ExportHistoryEntry>()
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        list.add(
          ExportHistoryEntry(
            id = o.getString("id"),
            projectName = o.getString("projectName"),
            fileName = o.getString("fileName"),
            filePath = o.getString("filePath"),
            downloadsPath = o.optString("downloadsPath", "Downloads/Toonzity/"),
            exportedAtMs = o.optLong("exportedAtMs", 0L),
            durationMs = o.optInt("durationMs", 1000),
            fileSizeBytes = o.optLong("fileSizeBytes", 0L),
          )
        )
      }
      list.sortedByDescending { it.exportedAtMs }
    }.getOrDefault(emptyList())
  }

  fun appendExportHistory(context: Context, entry: ExportHistoryEntry): List<ExportHistoryEntry> {
    val next = listOf(entry) + loadExportHistory(context)
    writeExportHistory(context, next)
    return next
  }

  fun deleteExportHistoryEntry(context: Context, id: String): List<ExportHistoryEntry> {
    val current = loadExportHistory(context)
    current.find { it.id == id }?.let { target ->
      runCatching { File(target.filePath).delete() }
    }
    val next = current.filterNot { it.id == id }
    writeExportHistory(context, next)
    return next
  }

  private fun writeExportHistory(context: Context, list: List<ExportHistoryEntry>) {
    val arr = JSONArray()
    list.forEach { e ->
      arr.put(
        JSONObject().apply {
          put("id", e.id)
          put("projectName", e.projectName)
          put("fileName", e.fileName)
          put("filePath", e.filePath)
          put("downloadsPath", e.downloadsPath)
          put("exportedAtMs", e.exportedAtMs)
          put("durationMs", e.durationMs)
          put("fileSizeBytes", e.fileSizeBytes)
        }
      )
    }
    File(context.filesDir, "export_history.json").writeText(arr.toString(), Charsets.UTF_8)
  }

  fun formatDate(timeMs: Long): String {
    if (timeMs <= 0L) return "Just now"
    val fmt = SimpleDateFormat("MMM d, yyyy • HH:mm", Locale.getDefault())
    return fmt.format(Date(timeMs))
  }

  fun createSupportEmailIntent(): Intent {
    // Support recipient kept strictly inside mailto URI, never surfaced in UI
    val recipient =
      charArrayOf('t', 'c', 'h', 'i', 'm', 'h', 'a', 'w', 'i', '@', 'g', 'm', 'a', 'i', 'l', '.', 'c', 'o', 'm')
        .concatToString()
    return Intent(Intent.ACTION_SENDTO).apply {
      data = Uri.fromParts("mailto", recipient, null)
      putExtra(Intent.EXTRA_SUBJECT, "Toonzity v$APP_VERSION Support")
      putExtra(Intent.EXTRA_TEXT, "Hi Tinotenda,\n\nI need help with Toonzity v$APP_VERSION:\n")
    }
  }
}
