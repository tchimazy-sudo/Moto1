package com.moto1.rig.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioLightBorder
import com.example.ui.theme.StudioLightElevated
import com.example.ui.theme.StudioLightMuted
import com.example.ui.theme.StudioLightPanel
import com.example.ui.theme.StudioLightText
import com.example.ui.theme.StudioMuted
import com.example.ui.theme.StudioPanelDark
import com.example.ui.theme.StudioRed
import com.example.ui.theme.StudioTeal
import com.example.ui.theme.StudioTealMuted
import com.example.ui.theme.StudioText
import com.example.ui.theme.StudioYellow
import com.moto1.rig.engine.BodyPresetGenerator
import com.moto1.rig.engine.VectorMath
import com.moto1.rig.model.BodyPresetType
import com.moto1.rig.model.BodyProportions
import com.moto1.rig.model.LeaderboardFilter
import com.moto1.rig.model.SavedBodyTemplate
import com.moto1.rig.model.StudioAvatar
import com.moto1.rig.viewmodel.RigUiState
import java.util.Locale
import kotlin.math.min

data class StudioDialogColors(
  val panelBg: Color,
  val cardBg: Color,
  val border: Color,
  val text: Color,
  val muted: Color,
)

@Composable
fun rememberDialogColors(isDarkMode: Boolean): StudioDialogColors {
  return if (isDarkMode) {
    StudioDialogColors(
      panelBg = StudioPanelDark,
      cardBg = Color(0xFF1D1D22),
      border = Color(0xFF2E2E37),
      text = StudioText,
      muted = StudioMuted,
    )
  } else {
    StudioDialogColors(
      panelBg = StudioLightPanel,
      cardBg = StudioLightElevated,
      border = StudioLightBorder,
      text = StudioLightText,
      muted = StudioLightMuted,
    )
  }
}

@Composable
fun AvatarBadge(
  avatarId: String,
  size: Dp = 34.dp,
) {
  val avatar = StudioAvatar.entries.find { it.id == avatarId } ?: StudioAvatar.CHIBI
  Box(
    modifier =
      Modifier
        .size(size)
        .clip(CircleShape)
        .background(Color(avatar.colorArgb).copy(alpha = 0.22f))
        .border(1.5.dp, Color(avatar.colorArgb), CircleShape),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = avatar.badgeText,
      color = Color(avatar.colorArgb),
      fontSize = (size.value * 0.34f).sp,
      fontWeight = FontWeight.ExtraBold,
    )
  }
}

@Composable
fun LeaderboardDialog(
  state: RigUiState,
  onSelectFilter: (LeaderboardFilter) -> Unit,
  onToggleLike: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val dc = rememberDialogColors(state.appSettings.isDarkMode)
  val lb = state.leaderboardSnapshot

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth(0.94f)
          .clip(RoundedCornerShape(16.dp))
          .background(dc.panelBg)
          .border(1.dp, dc.border, RoundedCornerShape(16.dp))
          .padding(14.dp)
          .testTag("leaderboard_dialog"),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = StudioYellow, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Text("Top Animators", color = dc.text, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp).testTag("leaderboard_close")) {
          Icon(Icons.Filled.Close, contentDescription = "Close", tint = dc.muted)
        }
      }

      // Filter: Today / This Week / All Time
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        LeaderboardFilter.entries.forEach { filter ->
          val selected = state.leaderboardFilter == filter
          Box(
            modifier =
              Modifier
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .background(if (selected) StudioTealMuted else dc.cardBg)
                .border(1.dp, if (selected) StudioTeal else dc.border, RoundedCornerShape(8.dp))
                .clickable { onSelectFilter(filter) }
                .padding(vertical = 7.dp)
                .testTag("lb_filter_${filter.name.lowercase()}"),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = filter.label,
              color = if (selected) StudioTeal else dc.muted,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
            )
          }
        }
      }

      // "My Rank" card at top
      val iLikedMe = lb.likedAnimatorIds.contains(lb.myEntry.id)
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(StudioTeal.copy(alpha = 0.14f))
            .border(1.2.dp, StudioTeal, RoundedCornerShape(12.dp))
            .padding(10.dp)
            .testTag("lb_my_rank_card"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(
          modifier =
            Modifier
              .size(34.dp)
              .clip(RoundedCornerShape(8.dp))
              .background(StudioTeal),
          contentAlignment = Alignment.Center,
        ) {
          Text("#${lb.myRank}", color = Color(0xFF06201C), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
        }
        AvatarBadge(avatarId = lb.myEntry.avatarId, size = 36.dp)
        Column(modifier = Modifier.weight(1f)) {
          Text("My Rank", color = StudioTeal, fontSize = 10.sp, fontWeight = FontWeight.Bold)
          Text(lb.myEntry.name, color = dc.text, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
          Text("${lb.myEntry.animationsCount} animations • ${lb.myEntry.likes} likes", color = dc.muted, fontSize = 11.sp)
        }
        IconButton(
          onClick = { onToggleLike(lb.myEntry.id) },
          modifier = Modifier.size(36.dp).testTag("lb_like_me"),
        ) {
          Icon(
            imageVector = if (iLikedMe) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
            contentDescription = "Like My Rank",
            tint = if (iLikedMe) StudioRed else StudioTeal,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      HorizontalDivider(color = dc.border)

      // Top 10 List
      LazyColumn(
        modifier = Modifier.fillMaxWidth().heightIn(max = 310.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        itemsIndexed(lb.top10, key = { _, item -> item.id }) { idx, entry ->
          val rank = idx + 1
          val rankColor =
            when (rank) {
              1 -> StudioYellow
              2 -> Color(0xFFD1D5DB)
              3 -> Color(0xFFF97316)
              else -> dc.muted
            }
          val liked = lb.likedAnimatorIds.contains(entry.id)
          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(if (entry.isMe) StudioTeal.copy(alpha = 0.12f) else dc.cardBg)
                .border(1.dp, if (entry.isMe) StudioTeal else dc.border, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .testTag("lb_row_$rank"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "#$rank",
              color = rankColor,
              fontSize = 13.sp,
              fontWeight = FontWeight.ExtraBold,
              modifier = Modifier.width(28.dp),
            )
            AvatarBadge(avatarId = entry.avatarId, size = 32.dp)
            Column(modifier = Modifier.weight(1f)) {
              Text(entry.name, color = dc.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
              Text("${entry.animationsCount} animations", color = dc.muted, fontSize = 10.sp)
            }
            Row(
              modifier =
                Modifier
                  .clip(RoundedCornerShape(8.dp))
                  .background(dc.panelBg)
                  .border(1.dp, if (liked) StudioRed.copy(alpha = 0.7f) else dc.border, RoundedCornerShape(8.dp))
                  .clickable { onToggleLike(entry.id) }
                  .padding(horizontal = 8.dp, vertical = 5.dp)
                  .testTag("lb_like_btn_${entry.id}"),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = if (liked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                contentDescription = "Like",
                tint = if (liked) StudioRed else dc.muted,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = "${entry.likes}",
                color = if (liked) StudioRed else dc.text,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun BodyLibraryDialog(
  state: RigUiState,
  onSwitchToProjects: () -> Unit,
  onSelectPreset: (BodyPresetType) -> Unit,
  onUpdateProportions: (BodyProportions) -> Unit,
  onApplyBody: () -> Unit,
  onSaveMyBody: (String) -> Unit,
  onLoadSavedBody: (SavedBodyTemplate) -> Unit,
  onDeleteSavedBody: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val dc = rememberDialogColors(state.appSettings.isDarkMode)
  var showSavePrompt by remember { mutableStateOf(false) }
  var customBodyName by remember(state.selectedBodyPreset) {
    mutableStateOf("My ${state.selectedBodyPreset.displayName}")
  }

  val previewRig =
    remember(state.selectedBodyPreset, state.bodyProportions) {
      BodyPresetGenerator.generate(state.selectedBodyPreset, state.bodyProportions)
    }
  val previewBones =
    remember(previewRig) {
      VectorMath.resolveBones(previewRig.bones)
    }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth(0.94f)
          .clip(RoundedCornerShape(16.dp))
          .background(dc.panelBg)
          .border(1.dp, dc.border, RoundedCornerShape(16.dp))
          .verticalScroll(rememberScrollState())
          .padding(14.dp)
          .testTag("body_library_dialog"),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Header + Tab Switcher (Character | Body)
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(Icons.Filled.AccessibilityNew, contentDescription = null, tint = StudioTeal, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Text("Character & Body", color = dc.text, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp).testTag("body_close")) {
          Icon(Icons.Filled.Close, contentDescription = "Close", tint = dc.muted)
        }
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
          modifier =
            Modifier
              .weight(1f)
              .clip(RoundedCornerShape(8.dp))
              .background(dc.cardBg)
              .border(1.dp, dc.border, RoundedCornerShape(8.dp))
              .clickable(onClick = onSwitchToProjects)
              .padding(vertical = 7.dp)
              .testTag("tab_switch_to_character"),
          contentAlignment = Alignment.Center,
        ) {
          Text("Character / Projects", color = dc.muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
        Box(
          modifier =
            Modifier
              .weight(1f)
              .clip(RoundedCornerShape(8.dp))
              .background(StudioTealMuted)
              .border(1.dp, StudioTeal, RoundedCornerShape(8.dp))
              .padding(vertical = 7.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text("Body Library", color = StudioTeal, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
      }

      // Presets: Stickman, Chibi, Human, Robot, Animal
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        BodyPresetType.entries.forEach { preset ->
          val selected = state.selectedBodyPreset == preset
          Box(
            modifier =
              Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(if (selected) StudioTealMuted else dc.cardBg)
                .border(1.dp, if (selected) StudioTeal else dc.border, RoundedCornerShape(8.dp))
                .clickable { onSelectPreset(preset) }
                .padding(horizontal = 11.dp, vertical = 6.dp)
                .testTag("body_preset_${preset.name.lowercase()}"),
          ) {
            Text(
              text = preset.displayName,
              color = if (selected) StudioTeal else dc.text,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }

      // Live Vector + Bone Preview Box
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .height(148.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF111114))
            .border(1.dp, StudioBorder, RoundedCornerShape(10.dp)),
      ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(148.dp)) {
          val scale = min(size.width / 340f, size.height / 280f)
          val cx = size.width * 0.5f
          val cy = size.height * 0.52f
          fun toScr(x: Float, y: Float) = Offset(cx + x * scale, cy + y * scale)

          previewRig.layers.forEach { layer ->
            val pts = VectorMath.evaluatePosedPoints(layer, previewBones)
            if (pts.size >= 2) {
              val path =
                Path().apply {
                  val p0 = toScr(pts[0].pos.x, pts[0].pos.y)
                  moveTo(p0.x, p0.y)
                  val segCount = if (layer.isClosed) pts.size else pts.size - 1
                  for (i in 0 until segCount) {
                    val a = pts[i]
                    val b = pts[(i + 1) % pts.size]
                    val c1 = toScr(a.pos.x + a.handleOut.x, a.pos.y + a.handleOut.y)
                    val c2 = toScr(b.pos.x + b.handleIn.x, b.pos.y + b.handleIn.y)
                    val end = toScr(b.pos.x, b.pos.y)
                    cubicTo(c1.x, c1.y, c2.x, c2.y, end.x, end.y)
                  }
                  if (layer.isClosed) close()
                }
              layer.fillColorArgb?.let { fc ->
                if (layer.isClosed) drawPath(path, Color(fc))
              }
              drawPath(
                path = path,
                color = Color(layer.strokeColorArgb),
                style =
                  Stroke(
                    width = (layer.strokeWidth * scale).coerceAtLeast(1.5f),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                  ),
              )
            }
          }
          previewBones.values.forEach { rb ->
            val h = toScr(rb.worldHead.x, rb.worldHead.y)
            val t = toScr(rb.worldTail.x, rb.worldTail.y)
            drawLine(color = StudioTeal.copy(alpha = 0.65f), start = h, end = t, strokeWidth = 2f)
            drawCircle(color = StudioYellow, radius = 3f, center = h)
          }
        }
      }

      // Head, Torso, Arms, Legs Sliders
      val p = state.bodyProportions
      BodySliderRow("Head", p.headScale, dc, "body_slider_head") {
        onUpdateProportions(p.copy(headScale = it))
      }
      BodySliderRow("Torso", p.torsoScale, dc, "body_slider_torso") {
        onUpdateProportions(p.copy(torsoScale = it))
      }
      BodySliderRow("Arms", p.armScale, dc, "body_slider_arms") {
        onUpdateProportions(p.copy(armScale = it))
      }
      BodySliderRow("Legs", p.legScale, dc, "body_slider_legs") {
        onUpdateProportions(p.copy(legScale = it))
      }

      if (showSavePrompt) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          OutlinedTextField(
            value = customBodyName,
            onValueChange = { customBodyName = it },
            singleLine = true,
            label = { Text("Body Name", fontSize = 11.sp) },
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedTextColor = dc.text,
                unfocusedTextColor = dc.text,
                focusedBorderColor = StudioTeal,
                unfocusedBorderColor = dc.border,
              ),
            modifier = Modifier.weight(1f).testTag("body_save_name_input"),
          )
          Button(
            onClick = {
              onSaveMyBody(customBodyName)
              showSavePrompt = false
            },
            colors = ButtonDefaults.buttonColors(containerColor = StudioYellow, contentColor = Color(0xFF1F1A00)),
            modifier = Modifier.testTag("body_confirm_save_button"),
          ) {
            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
          }
        }
      }

      // "Apply Body" & "Save My Body"
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
          onClick = onApplyBody,
          colors = ButtonDefaults.buttonColors(containerColor = StudioTeal, contentColor = Color(0xFF06201C)),
          modifier = Modifier.weight(1f).testTag("apply_body_button"),
        ) {
          Text("Apply Body", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        OutlinedButton(
          onClick = { showSavePrompt = !showSavePrompt },
          modifier = Modifier.weight(1f).testTag("save_my_body_button"),
        ) {
          Icon(Icons.Filled.BookmarkAdd, contentDescription = null, tint = StudioYellow, modifier = Modifier.size(15.dp))
          Spacer(Modifier.width(4.dp))
          Text("Save My Body", color = StudioYellow, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
      }

      if (state.savedBodies.isNotEmpty()) {
        HorizontalDivider(color = dc.border)
        Text("Saved Bodies (${state.savedBodies.size})", color = dc.muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        state.savedBodies.forEach { saved ->
          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(dc.cardBg)
                .border(1.dp, dc.border, RoundedCornerShape(8.dp))
                .clickable { onLoadSavedBody(saved) }
                .padding(horizontal = 10.dp, vertical = 7.dp)
                .testTag("saved_body_${saved.id}"),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = StudioTeal, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(saved.name, color = dc.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
              Text(
                "${saved.preset.displayName} • H:${String.format(Locale.US, "%.1f", saved.proportions.headScale)} T:${String.format(Locale.US, "%.1f", saved.proportions.torsoScale)}",
                color = dc.muted,
                fontSize = 10.sp,
              )
            }
            IconButton(onClick = { onDeleteSavedBody(saved.id) }, modifier = Modifier.size(28.dp)) {
              Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", tint = StudioRed, modifier = Modifier.size(15.dp))
            }
          }
        }
      }
    }
  }
}

@Composable
private fun BodySliderRow(
  label: String,
  value: Float,
  dc: StudioDialogColors,
  tag: String,
  onChange: (Float) -> Unit,
) {
  Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
    Text(label, color = dc.muted, fontSize = 11.sp, modifier = Modifier.width(46.dp))
    Slider(
      value = value,
      onValueChange = onChange,
      valueRange = 0.5f..2.0f,
      colors = SliderDefaults.colors(thumbColor = StudioTeal, activeTrackColor = StudioTeal, inactiveTrackColor = dc.cardBg),
      modifier = Modifier.weight(1f).height(26.dp).testTag(tag),
    )
    Text(
      text = String.format(Locale.US, "%.2fx", value),
      color = dc.text,
      fontSize = 11.sp,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier.width(42.dp).padding(start = 4.dp),
    )
  }
}
