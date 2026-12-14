package com.moto1.rig

import com.moto1.rig.engine.BodyPresetGenerator
import com.moto1.rig.engine.ToonziPureLogic
import com.moto1.rig.engine.VectorMath
import com.moto1.rig.model.AchievementId
import com.moto1.rig.model.BodyPresetType
import com.moto1.rig.model.BodyProportions
import com.moto1.rig.model.LeaderboardFilter
import com.moto1.rig.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ToonziFeaturesTest {

  @Test
  fun bodyPresetsGenerateValidBoundRigsAndScaleWithProportions() {
    val defaultProps = BodyProportions()
    val tallProps = BodyProportions(headScale = 1.8f, torsoScale = 1.6f, armScale = 1.5f, legScale = 1.7f)

    BodyPresetType.entries.forEach { preset ->
      val rigA = BodyPresetGenerator.generate(preset, defaultProps)
      val rigB = BodyPresetGenerator.generate(preset, tallProps)

      assertTrue("Preset $preset must create layers", rigA.layers.isNotEmpty())
      assertTrue("Preset $preset must create bones", rigA.bones.size >= 11)

      val resolvedA = VectorMath.resolveBones(rigA.bones)
      assertEquals(rigA.bones.size, resolvedA.size)

      // Check points are bound to valid bone IDs
      val boneIds = rigA.bones.map { it.id }.toSet()
      val boundPoints = rigA.layers.flatMap { it.points }.filter { it.boundBoneId != null }
      assertTrue("Preset $preset should bind points to bones", boundPoints.isNotEmpty())
      assertTrue(boundPoints.all { boneIds.contains(it.boundBoneId) })

      // Check proportion sliders actually change bone lengths
      val torsoA = rigA.bones.first { it.name == "Torso" }
      val torsoB = rigB.bones.first { it.name == "Torso" }
      assertTrue(torsoB.length > torsoA.length)
      val headA = rigA.bones.first { it.name == "Head" }
      val headB = rigB.bones.first { it.name == "Head" }
      assertTrue(headB.length > headA.length)
    }
  }

  @Test
  fun leaderboardShowsTop10WithTinotendaAndAppliesLocalLikes() {
    val profile = UserProfile(name = "Tinotenda Arthur Chimhawi", totalAnimations = 3)
    val snapToday = ToonziPureLogic.buildLeaderboard(LeaderboardFilter.TODAY, profile, emptyMap(), emptySet())

    assertEquals(10, snapToday.top10.size)
    assertEquals("Tinotenda Arthur Chimhawi", snapToday.myEntry.name)
    assertTrue(snapToday.myRank >= 1)

    // Boosting local likes pushes Tinotenda to #1
    val boostLikes = mapOf(snapToday.myEntry.id to 500)
    val snapBoosted =
      ToonziPureLogic.buildLeaderboard(
        LeaderboardFilter.ALL_TIME,
        profile,
        boostLikes,
        setOf(snapToday.myEntry.id),
      )
    assertEquals(1, snapBoosted.myRank)
    assertEquals(snapToday.myEntry.id, snapBoosted.top10.first().id)
    assertTrue(snapBoosted.likedAnimatorIds.contains(snapToday.myEntry.id))
  }

  @Test
  fun dailyChallengeIsDeterministicPerDateAndTracksCompletion() {
    val c1 = ToonziPureLogic.challengeForDate("2026-12-14", 348, emptySet())
    val c2 = ToonziPureLogic.challengeForDate("2026-12-14", 348, setOf("2026-12-14"))
    assertEquals(c1.title, c2.title)
    assertEquals(c1.prompt, c2.prompt)
    assertFalse(c1.completed)
    assertTrue(c2.completed)
    assertEquals(1, c2.streakCount)
  }

  @Test
  fun achievementsUnlockOnExactMilestones() {
    val lockedAll = ToonziPureLogic.computeAchievements(0, 0, 15, emptyMap())
    assertTrue(lockedAll.none { it.unlocked })

    val unlockedAll = ToonziPureLogic.computeAchievements(10, 2, 4, emptyMap())
    assertTrue(unlockedAll.all { it.unlocked })

    val partial = ToonziPureLogic.computeAchievements(1, 0, 12, emptyMap())
    assertTrue(partial.first { it.id == AchievementId.FIRST_ANIMATION }.unlocked)
    assertFalse(partial.first { it.id == AchievementId.TEN_ANIMATIONS }.unlocked)
    assertFalse(partial.first { it.id == AchievementId.FIRST_EXPORT }.unlocked)
    assertFalse(partial.first { it.id == AchievementId.TOP_10 }.unlocked)
  }
}
