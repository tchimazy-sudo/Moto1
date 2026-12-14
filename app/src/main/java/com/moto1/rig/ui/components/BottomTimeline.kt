package com.moto1.rig.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.BookmarkRemove
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.StudioBar
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.StudioMuted
import com.example.ui.theme.StudioPanel
import com.example.ui.theme.StudioRed
import com.example.ui.theme.StudioTeal
import com.example.ui.theme.StudioTealMuted
import com.example.ui.theme.StudioText
import com.example.ui.theme.StudioYellow
import com.moto1.rig.viewmodel.RigUiState
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun BottomTimeline(
  state: RigUiState,
  onTogglePlay: () -> Unit,
  onPrevKeyframe: () -> Unit,
  onNextKeyframe: () -> Unit,
  onAddKeyframe: () -> Unit,
  onDeleteKeyframe: () -> Unit,
  onExtendDuration: () -> Unit,
  onCycleSpeed: () -> Unit,
  onToggleLoop: () -> Unit,
  onToggleBoneTrack: () -> Unit,
  onResetPlayback: () -> Unit,
  onSeekTo: (Int) -> Unit,
  onOpenWhatsNew: () -> Unit,
  onCheckForUpdate: () -> Unit,
) {
  val durationMs = state.project.durationMs.coerceAtLeast(200)
  val currentSec = String.format(Locale.US, "%.2fs", state.currentTimeMs / 1000f)
  val totalSec = String.format(Locale.US, "%.2fs", durationMs / 1000f)

  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .background(StudioBar)
        .border(0.5.dp, StudioBorder),
  ) {
    // Transport & Timeline Toolbar
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .height(38.dp)
          .background(StudioPanel)
          .horizontalScroll(rememberScrollState())
          .padding(horizontal = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      TimelineIconBtn(
        tag = "tl_play_button",
        selected = state.isPlaying,
        onClick = onTogglePlay,
      ) {
        Icon(
          if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
          contentDescription = if (state.isPlaying) "Pause" else "Play",
          tint = if (state.isPlaying) StudioTeal else StudioText,
          modifier = Modifier.size(18.dp),
        )
      }

      TimelineIconBtn(tag = "tl_prev_button", selected = false, onClick = onPrevKeyframe) {
        Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous Keyframe", tint = StudioText, modifier = Modifier.size(17.dp))
      }

      TimelineIconBtn(tag = "tl_next_button", selected = false, onClick = onNextKeyframe) {
        Icon(Icons.Filled.SkipNext, contentDescription = "Next Keyframe", tint = StudioText, modifier = Modifier.size(17.dp))
      }

      TimelineIconBtn(tag = "tl_add_keyframe_button", selected = false, onClick = onAddKeyframe) {
        Icon(Icons.Filled.BookmarkAdd, contentDescription = "Add Keyframe", tint = StudioYellow, modifier = Modifier.size(16.dp))
      }

      TimelineIconBtn(tag = "tl_del_keyframe_button", selected = false, onClick = onDeleteKeyframe) {
        Icon(Icons.Filled.BookmarkRemove, contentDescription = "Delete Keyframe", tint = StudioMuted, modifier = Modifier.size(16.dp))
      }

      Text(
        text = "$currentSec / $totalSec",
        color = StudioText,
        fontSize = 11.sp,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(horizontal = 6.dp).testTag("tl_time_readout"),
      )

      TimelineIconBtn(tag = "tl_plus_duration_button", selected = false, onClick = onExtendDuration) {
        Icon(Icons.Filled.Add, contentDescription = "Extend Duration", tint = StudioText, modifier = Modifier.size(16.dp))
      }

      // Speed chip (1x)
      Box(
        modifier =
          Modifier
            .height(26.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(StudioElevated)
            .border(1.dp, StudioBorder, RoundedCornerShape(6.dp))
            .clickable(onClick = onCycleSpeed)
            .padding(horizontal = 7.dp)
            .testTag("tl_speed_button"),
        contentAlignment = Alignment.Center,
      ) {
        val speedStr = if (state.playbackSpeed == 1f) "1x" else if (state.playbackSpeed == 2f) "2x" else "0.5x"
        Text(speedStr, color = StudioText, fontSize = 10.sp, fontWeight = FontWeight.Bold)
      }

      TimelineIconBtn(tag = "tl_loop_button", selected = state.isLooping, onClick = onToggleLoop) {
        Icon(Icons.Filled.Repeat, contentDescription = "Loop", tint = it, modifier = Modifier.size(16.dp))
      }

      TimelineIconBtn(tag = "tl_bone_button", selected = state.showBoneTrackOnly, onClick = onToggleBoneTrack) {
        BoneGlyph(tint = it, modifier = Modifier.size(16.dp))
      }

      TimelineIconBtn(tag = "tl_refresh_button", selected = false, onClick = onResetPlayback) {
        Icon(Icons.Filled.Refresh, contentDescription = "Reset Playhead", tint = StudioText, modifier = Modifier.size(16.dp))
      }
    }

    // Ruler + Teal Clip Bar + Yellow Diamond Keyframes + Red Playhead
    val textMeasurer = rememberTextMeasurer()
    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .height(54.dp)
          .background(Color(0xFF141418))
          .padding(horizontal = 10.dp, vertical = 4.dp)
          .pointerInput(durationMs) {
            detectTapGestures { offset ->
              val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
              onSeekTo((frac * durationMs).roundToInt())
            }
          }
          .pointerInput(durationMs) {
            detectDragGestures { change, _ ->
              change.consume()
              val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
              onSeekTo((frac * durationMs).roundToInt())
            }
          }
          .testTag("tl_scrubber_track"),
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val rulerHeight = 18.dp.toPx()

        // Ruler ticks every 100ms, labels every 200ms (or scaled when duration > 1000ms)
        val labelStep = if (durationMs <= 1200) 200 else 500
        val tickStep = labelStep / 2
        var ms = 0
        while (ms <= durationMs) {
          val x = (ms.toFloat() / durationMs.toFloat()) * w
          val isMajor = ms % labelStep == 0
          drawLine(
            color = if (isMajor) StudioMuted else StudioBorder,
            start = Offset(x, rulerHeight - if (isMajor) 8.dp.toPx() else 4.dp.toPx()),
            end = Offset(x, rulerHeight),
            strokeWidth = 1.dp.toPx(),
          )
          if (isMajor && x < w - 26.dp.toPx()) {
            drawText(
              textMeasurer = textMeasurer,
              text = "${ms}ms",
              topLeft = Offset(x + 2.dp.toPx(), 0f),
              style = TextStyle(color = StudioMuted, fontSize = 9.sp, fontFamily = FontFamily.Monospace),
            )
          }
          ms += tickStep
        }

        // Beat markers if Music icon is active
        if (state.showBeatMarkers) {
          var bMs = 250
          while (bMs < durationMs) {
            val bx = (bMs.toFloat() / durationMs.toFloat()) * w
            drawLine(
              color = StudioYellow.copy(alpha = 0.35f),
              start = Offset(bx, rulerHeight),
              end = Offset(bx, h),
              strokeWidth = 1.dp.toPx(),
            )
            bMs += 250
          }
        }

        // Teal Clip Bar (0 - durationMs)
        val clipTop = rulerHeight + 4.dp.toPx()
        val clipHeight = h - clipTop - 2.dp.toPx()
        drawRoundRect(
          color = StudioTeal.copy(alpha = 0.28f),
          topLeft = Offset(0f, clipTop),
          size = Size(w, clipHeight),
          cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
        )
        drawLine(
          color = StudioTeal,
          start = Offset(0f, clipTop),
          end = Offset(w, clipTop),
          strokeWidth = 2.dp.toPx(),
        )

        // Yellow Diamond Keyframes
        val diamondCy = clipTop + clipHeight * 0.5f
        val dRadius = 6.dp.toPx()
        state.project.keyframes.forEach { kf ->
          val kx = (kf.timeMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) * w
          val path =
            Path().apply {
              moveTo(kx, diamondCy - dRadius)
              lineTo(kx + dRadius, diamondCy)
              lineTo(kx, diamondCy + dRadius)
              lineTo(kx - dRadius, diamondCy)
              close()
            }
          drawPath(path = path, color = StudioYellow)
        }

        // Red Playhead
        val px = (state.currentTimeMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) * w
        drawLine(
          color = StudioRed,
          start = Offset(px, 0f),
          end = Offset(px, h),
          strokeWidth = 2.dp.toPx(),
        )
        val headPath =
          Path().apply {
            moveTo(px - 5.dp.toPx(), 0f)
            lineTo(px + 5.dp.toPx(), 0f)
            lineTo(px, 7.dp.toPx())
            close()
          }
        drawPath(path = headPath, color = StudioRed)
      }
    }

    // Version Status Strip
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .background(Color(0xFF141416))
          .border(0.5.dp, StudioBorder)
          .padding(horizontal = 8.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Text(
        text = "Toonzity v1.0.0 by Tinotenda Arthur Chimhawi",
        color = StudioMuted,
        fontSize = 9.5.sp,
        lineHeight = 11.sp,
        maxLines = 2,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.weight(1f).testTag("bottom_version_text"),
      )
      Box(
        modifier =
          Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(StudioElevated)
            .border(1.dp, StudioBorder, RoundedCornerShape(6.dp))
            .clickable(onClick = onOpenWhatsNew)
            .padding(horizontal = 7.dp, vertical = 3.dp)
            .testTag("bottom_whats_new_button"),
      ) {
        Text("What's New", color = StudioYellow, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
      }
      Box(
        modifier =
          Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(StudioTealMuted)
            .border(1.dp, StudioTeal, RoundedCornerShape(6.dp))
            .clickable(onClick = onCheckForUpdate)
            .padding(horizontal = 7.dp, vertical = 3.dp)
            .testTag("bottom_check_update_button"),
      ) {
        Text("Check for Update", color = StudioTeal, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
      }
    }
  }
}

@Composable
private fun TimelineIconBtn(
  tag: String,
  selected: Boolean,
  onClick: () -> Unit,
  content: @Composable (Color) -> Unit,
) {
  val tint = if (selected) StudioTeal else StudioText
  Box(
    modifier =
      Modifier
        .size(28.dp)
        .clip(RoundedCornerShape(6.dp))
        .background(if (selected) StudioTealMuted else Color.Transparent)
        .clickable(onClick = onClick)
        .testTag(tag),
    contentAlignment = Alignment.Center,
  ) {
    content(tint)
  }
}
