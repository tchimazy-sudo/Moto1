package com.moto1.rig.model

enum class LeaderboardFilter(val label: String) {
  TODAY("Today"),
  THIS_WEEK("This Week"),
  ALL_TIME("All Time"),
}

data class LeaderboardAnimator(
  val id: String,
  val name: String,
  val avatarId: String,
  val animationsCount: Int,
  val likes: Int,
  val isMe: Boolean = false,
)

enum class BodyPresetType(val displayName: String) {
  STICKMAN("Stickman"),
  CHIBI("Chibi"),
  HUMAN("Human"),
  ROBOT("Robot"),
  ANIMAL("Animal"),
}

data class BodyProportions(
  val headScale: Float = 1f,
  val torsoScale: Float = 1f,
  val armScale: Float = 1f,
  val legScale: Float = 1f,
)

data class SavedBodyTemplate(
  val id: String,
  val name: String,
  val preset: BodyPresetType,
  val proportions: BodyProportions,
  val savedAtMs: Long,
)

data class ExportHistoryEntry(
  val id: String,
  val projectName: String,
  val fileName: String,
  val filePath: String,
  val downloadsPath: String,
  val exportedAtMs: Long,
  val durationMs: Int,
  val fileSizeBytes: Long,
)

data class DailyChallengeInfo(
  val dateKey: String,
  val title: String,
  val prompt: String,
  val suggestedTip: String,
  val completed: Boolean,
  val streakCount: Int,
)

enum class AchievementId(val title: String, val description: String, val targetCount: Int) {
  FIRST_ANIMATION("First Animation", "Create or save your first animation", 1),
  TEN_ANIMATIONS("10 Animations", "Reach 10 created or saved animations", 10),
  FIRST_EXPORT("First Export", "Export your first MP4 or ZIP", 1),
  TOP_10("Top 10", "Reach Top 10 on the Toonzity Leaderboard", 1),
}

data class AchievementStatus(
  val id: AchievementId,
  val unlocked: Boolean,
  val progress: Int,
  val unlockedAtMs: Long? = null,
)

enum class StudioAvatar(
  val id: String,
  val label: String,
  val colorArgb: Long,
  val badgeText: String,
) {
  CHIBI("chibi", "Creator", 0xFF00BFA5, "TC"),
  ROBOT("robot", "Mecha", 0xFF38BDF8, "RB"),
  FOX("fox", "Beast", 0xFFF97316, "FX"),
  CROWN("crown", "Champion", 0xFFFACC15, "CR"),
  BRUSH("brush", "Vector", 0xFFA855F7, "VC"),
  ROCKET("rocket", "Motion", 0xFFEF4444, "RK"),
  STAR("star", "Pro", 0xFF3B82F6, "ST"),
  NINJA("ninja", "Shadow", 0xFF22C55E, "NJ"),
}

data class UserProfile(
  val name: String = "Tinotenda Arthur Chimhawi",
  val avatarId: String = StudioAvatar.CHIBI.id,
  val bio: String = "2D vector & bone rig animator building characters in Toonzity.",
  val totalAnimations: Int = 1,
)

enum class AppLanguage(val displayName: String) {
  ENGLISH("English"),
  SHONA("ChiShona"),
  FRENCH("Français"),
  SPANISH("Español"),
  PORTUGUESE("Português"),
}

data class AppSettings(
  val isDarkMode: Boolean = true,
  val soundEnabled: Boolean = true,
  val autoSaveEnabled: Boolean = true,
  val language: AppLanguage = AppLanguage.ENGLISH,
)

data class SavedProjectMeta(
  val project: RigProject,
  val updatedAtMs: Long,
  val thumbnailPath: String?,
)
