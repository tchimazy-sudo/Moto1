package com.moto1.rig.ui.components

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.StudioRed
import com.example.ui.theme.StudioTeal
import com.example.ui.theme.StudioTealMuted
import com.example.ui.theme.StudioYellow
import com.moto1.rig.engine.ToonziStore
import com.moto1.rig.model.AppLanguage
import com.moto1.rig.model.AppSettings
import com.moto1.rig.model.ExportHistoryEntry
import com.moto1.rig.model.StudioAvatar
import com.moto1.rig.viewmodel.RigUiState
import java.util.Locale

@Composable
fun ExportHistoryDialog(
  state: RigUiState,
  onRedownload: (ExportHistoryEntry) -> Unit,
  onDeleteEntry: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val dc = rememberDialogColors(state.appSettings.isDarkMode)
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
          .testTag("export_history_dialog"),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.Movie, contentDescription = null, tint = StudioTeal, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Text("Export History (${state.exportHistory.size})", color = dc.text, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
          Icon(Icons.Filled.Close, contentDescription = "Close", tint = dc.muted)
        }
      }
      HorizontalDivider(color = dc.border)

      if (state.exportHistory.isEmpty()) {
        Text(
          "No MP4 exports yet. Tap Render MP4 to export your first 720p animation!",
          color = dc.muted,
          fontSize = 12.sp,
          modifier = Modifier.padding(vertical = 16.dp),
        )
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(state.exportHistory, key = { it.id }) { item ->
            val sizeKb = (item.fileSizeBytes / 1024L).coerceAtLeast(1L)
            Row(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .background(dc.cardBg)
                  .border(1.dp, dc.border, RoundedCornerShape(10.dp))
                  .padding(10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(item.projectName, color = dc.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(ToonziStore.formatDate(item.exportedAtMs), color = StudioTeal, fontSize = 10.sp)
                Text("${String.format(Locale.US, "%.1fs", item.durationMs / 1000f)} • ${sizeKb} KB • ${item.downloadsPath}", color = dc.muted, fontSize = 10.sp)
              }
              OutlinedButton(
                onClick = { onRedownload(item) },
                modifier = Modifier.testTag("export_redownload_${item.id}"),
              ) {
                Icon(Icons.Filled.Download, contentDescription = "Download Again", tint = StudioTeal, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Download", color = StudioTeal, fontSize = 11.sp)
              }
              IconButton(onClick = { onDeleteEntry(item.id) }, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", tint = StudioRed, modifier = Modifier.size(16.dp))
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun DailyChallengeDialog(
  state: RigUiState,
  onStartChallenge: () -> Unit,
  onToggleCompleted: () -> Unit,
  onDismiss: () -> Unit,
) {
  val dc = rememberDialogColors(state.appSettings.isDarkMode)
  val ch = state.dailyChallenge

  Dialog(onDismissRequest = onDismiss) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(16.dp))
          .background(dc.panelBg)
          .border(1.dp, dc.border, RoundedCornerShape(16.dp))
          .padding(16.dp)
          .testTag("daily_challenge_dialog"),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.Bolt, contentDescription = null, tint = StudioYellow, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Text("Daily Challenge", color = dc.text, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
          Icon(Icons.Filled.Close, contentDescription = "Close", tint = dc.muted)
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text("Date: ${ch.dateKey}", color = dc.muted, fontSize = 11.sp)
        Text("Completed Total: ${ch.streakCount}", color = StudioTeal, fontSize = 11.sp, fontWeight = FontWeight.Bold)
      }

      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(dc.cardBg)
            .border(1.dp, if (ch.completed) StudioTeal else StudioYellow, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(ch.title, color = StudioYellow, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
        Text(ch.prompt, color = dc.text, fontSize = 13.sp)
        HorizontalDivider(color = dc.border, modifier = Modifier.padding(vertical = 2.dp))
        Text("Tip: ${ch.suggestedTip}", color = dc.muted, fontSize = 11.sp)
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
          onClick = onStartChallenge,
          colors = ButtonDefaults.buttonColors(containerColor = StudioTeal, contentColor = Color(0xFF06201C)),
          modifier = Modifier.weight(1f).testTag("challenge_start_button"),
        ) {
          Text("Start Challenge", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        OutlinedButton(
          onClick = onToggleCompleted,
          modifier = Modifier.weight(1f).testTag("challenge_complete_button"),
        ) {
          Icon(
            Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = if (ch.completed) StudioTeal else dc.muted,
            modifier = Modifier.size(15.dp),
          )
          Spacer(Modifier.width(4.dp))
          Text(
            if (ch.completed) "Completed" else "Mark Done",
            color = if (ch.completed) StudioTeal else dc.text,
            fontSize = 12.sp,
          )
        }
      }
    }
  }
}

@Composable
fun AchievementsDialog(
  state: RigUiState,
  onDismiss: () -> Unit,
) {
  val dc = rememberDialogColors(state.appSettings.isDarkMode)
  val unlockedCount = state.achievements.count { it.unlocked }

  Dialog(onDismissRequest = onDismiss) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(16.dp))
          .background(dc.panelBg)
          .border(1.dp, dc.border, RoundedCornerShape(16.dp))
          .padding(16.dp)
          .testTag("achievements_dialog"),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = StudioYellow, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Text("Achievements ($unlockedCount/${state.achievements.size})", color = dc.text, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
          Icon(Icons.Filled.Close, contentDescription = "Close", tint = dc.muted)
        }
      }

      state.achievements.forEach { ach ->
        Column(
          modifier =
            Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .background(dc.cardBg)
              .border(1.dp, if (ach.unlocked) StudioYellow else dc.border, RoundedCornerShape(10.dp))
              .padding(10.dp),
          verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(
              Icons.Filled.CheckCircle,
              contentDescription = null,
              tint = if (ach.unlocked) StudioYellow else dc.muted.copy(alpha = 0.4f),
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(ach.id.title, color = if (ach.unlocked) StudioYellow else dc.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
              Text(ach.id.description, color = dc.muted, fontSize = 11.sp)
            }
            Text("${ach.progress}/${ach.id.targetCount}", color = if (ach.unlocked) StudioTeal else dc.muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
          }
          LinearProgressIndicator(
            progress = { (ach.progress.toFloat() / ach.id.targetCount.toFloat()).coerceIn(0f, 1f) },
            color = if (ach.unlocked) StudioYellow else StudioTeal,
            trackColor = dc.panelBg,
            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
          )
        }
      }
    }
  }
}

@Composable
fun ProfileDialog(
  state: RigUiState,
  onSaveProfile: (String, String, String) -> Unit,
  onDismiss: () -> Unit,
) {
  val dc = rememberDialogColors(state.appSettings.isDarkMode)
  val p = state.userProfile
  var name by remember(p.name) { mutableStateOf(p.name) }
  var avatarId by remember(p.avatarId) { mutableStateOf(p.avatarId) }
  var bio by remember(p.bio) { mutableStateOf(p.bio) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth(0.92f)
          .clip(RoundedCornerShape(16.dp))
          .background(dc.panelBg)
          .border(1.dp, dc.border, RoundedCornerShape(16.dp))
          .verticalScroll(rememberScrollState())
          .padding(16.dp)
          .testTag("profile_dialog"),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.Person, contentDescription = null, tint = StudioTeal, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Text("Animator Profile", color = dc.text, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
          Icon(Icons.Filled.Close, contentDescription = "Close", tint = dc.muted)
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        AvatarBadge(avatarId = avatarId, size = 52.dp)
        Column {
          Text(name.ifBlank { "Tinotenda Arthur Chimhawi" }, color = dc.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
          Text(
            "Total Animations: ${p.totalAnimations} • Rank #${state.leaderboardSnapshot.myRank}",
            color = StudioTeal,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }

      Text("Avatar Picker", color = dc.muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        StudioAvatar.entries.forEach { av ->
          val selected = avatarId == av.id
          Column(
            modifier =
              Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(if (selected) StudioTealMuted else dc.cardBg)
                .border(1.2.dp, if (selected) StudioTeal else dc.border, RoundedCornerShape(10.dp))
                .clickable { avatarId = av.id }
                .padding(8.dp)
                .testTag("profile_avatar_${av.id}"),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            AvatarBadge(avatarId = av.id, size = 34.dp)
            Spacer(Modifier.height(3.dp))
            Text(av.label, color = if (selected) StudioTeal else dc.muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
          }
        }
      }

      OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        singleLine = true,
        label = { Text("Name", fontSize = 11.sp) },
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedTextColor = dc.text,
            unfocusedTextColor = dc.text,
            focusedBorderColor = StudioTeal,
            unfocusedBorderColor = dc.border,
          ),
        modifier = Modifier.fillMaxWidth().testTag("profile_name_input"),
      )

      OutlinedTextField(
        value = bio,
        onValueChange = { bio = it },
        minLines = 2,
        maxLines = 4,
        label = { Text("Bio", fontSize = 11.sp) },
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedTextColor = dc.text,
            unfocusedTextColor = dc.text,
            focusedBorderColor = StudioTeal,
            unfocusedBorderColor = dc.border,
          ),
        modifier = Modifier.fillMaxWidth().testTag("profile_bio_input"),
      )

      Button(
        onClick = {
          onSaveProfile(name, avatarId, bio)
          onDismiss()
        },
        colors = ButtonDefaults.buttonColors(containerColor = StudioTeal, contentColor = Color(0xFF06201C)),
        modifier = Modifier.fillMaxWidth().testTag("profile_save_button"),
      ) {
        Text("Save Profile", fontWeight = FontWeight.Bold)
      }
    }
  }
}

@Composable
fun SettingsDialog(
  state: RigUiState,
  onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
  onContactSupport: () -> Unit,
  onDismiss: () -> Unit,
) {
  val dc = rememberDialogColors(state.appSettings.isDarkMode)
  val s = state.appSettings

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth(0.92f)
          .clip(RoundedCornerShape(16.dp))
          .background(dc.panelBg)
          .border(1.dp, dc.border, RoundedCornerShape(16.dp))
          .verticalScroll(rememberScrollState())
          .padding(16.dp)
          .testTag("settings_dialog"),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.Settings, contentDescription = null, tint = StudioTeal, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Text("Settings", color = dc.text, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
          Icon(Icons.Filled.Close, contentDescription = "Close", tint = dc.muted)
        }
      }

      SettingToggleRow(
        title = "Dark Theme (#141416)",
        subtitle = if (s.isDarkMode) "Dark studio mode active" else "Light studio mode active",
        checked = s.isDarkMode,
        dc = dc,
        tag = "setting_dark_toggle",
        onCheckedChange = { checked -> onUpdateSettings { it.copy(isDarkMode = checked) } },
      )

      SettingToggleRow(
        title = "UI Sound Effects",
        subtitle = "Subtle audio feedback on save & actions",
        checked = s.soundEnabled,
        dc = dc,
        tag = "setting_sound_toggle",
        onCheckedChange = { checked -> onUpdateSettings { it.copy(soundEnabled = checked) } },
      )

      SettingToggleRow(
        title = "Auto-Save Project",
        subtitle = "Periodically save work locally",
        checked = s.autoSaveEnabled,
        dc = dc,
        tag = "setting_autosave_toggle",
        onCheckedChange = { checked -> onUpdateSettings { it.copy(autoSaveEnabled = checked) } },
      )

      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(dc.cardBg)
            .border(1.dp, dc.border, RoundedCornerShape(10.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text("Language", color = dc.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          AppLanguage.entries.forEach { lang ->
            val selected = s.language == lang
            Box(
              modifier =
                Modifier
                  .clip(RoundedCornerShape(7.dp))
                  .background(if (selected) StudioTealMuted else dc.panelBg)
                  .border(1.dp, if (selected) StudioTeal else dc.border, RoundedCornerShape(7.dp))
                  .clickable { onUpdateSettings { it.copy(language = lang) } }
                  .padding(horizontal = 10.dp, vertical = 5.dp)
                  .testTag("setting_lang_${lang.name.lowercase()}"),
            ) {
              Text(lang.displayName, color = if (selected) StudioTeal else dc.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
          }
        }
      }

      HorizontalDivider(color = dc.border)

      Button(
        onClick = onContactSupport,
        colors = ButtonDefaults.buttonColors(containerColor = StudioTeal, contentColor = Color(0xFF06201C)),
        modifier = Modifier.fillMaxWidth().testTag("settings_contact_support_button"),
      ) {
        Icon(Icons.Filled.Email, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("Contact / Support", fontSize = 13.sp, fontWeight = FontWeight.Bold)
      }
      Text(
        text = "Opens your email app to send a support message.",
        color = dc.muted,
        fontSize = 10.sp,
      )
    }
  }
}

@Composable
private fun SettingToggleRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  dc: StudioDialogColors,
  tag: String,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(10.dp))
        .background(dc.cardBg)
        .border(1.dp, dc.border, RoundedCornerShape(10.dp))
        .padding(horizontal = 12.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(title, color = dc.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
      Text(subtitle, color = dc.muted, fontSize = 10.sp)
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = StudioTeal),
      modifier = Modifier.testTag(tag),
    )
  }
}

@Composable
fun AboutDialog(
  isDarkMode: Boolean,
  onOpenWhatsNew: () -> Unit,
  onContactSupport: () -> Unit,
  onDismiss: () -> Unit,
) {
  val dc = rememberDialogColors(isDarkMode)
  Dialog(onDismissRequest = onDismiss) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(16.dp))
          .background(dc.panelBg)
          .border(1.dp, dc.border, RoundedCornerShape(16.dp))
          .padding(16.dp)
          .testTag("about_dialog"),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.Info, contentDescription = null, tint = StudioTeal, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Text("About Toonzity", color = dc.text, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
          Icon(Icons.Filled.Close, contentDescription = "Close", tint = dc.muted)
        }
      }
      Text("Toonzity - Created by Tinotenda Arthur Chimhawi", color = StudioYellow, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
      Text("Version v${ToonziStore.APP_VERSION}", color = StudioTeal, fontSize = 12.sp, fontWeight = FontWeight.Bold)
      Text(
        "2D vector drawing, Bezier sculpting, hierarchical bone rigging, layer grouping & drag reordering, expression switch layers, body presets, and offline 720p MP4 export studio.",
        color = dc.muted,
        fontSize = 12.sp,
      )
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onOpenWhatsNew, modifier = Modifier.weight(1f)) {
          Text("What's New", color = dc.text, fontSize = 11.sp)
        }
        Button(
          onClick = onContactSupport,
          colors = ButtonDefaults.buttonColors(containerColor = StudioTeal, contentColor = Color(0xFF06201C)),
          modifier = Modifier.weight(1f),
        ) {
          Text("Support", fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@Composable
fun WhatsNewDialog(
  isDarkMode: Boolean,
  onDismiss: () -> Unit,
) {
  val dc = rememberDialogColors(isDarkMode)
  val changelog =
    listOf(
      "Group Layer folders (rename, expand/collapse, add/remove, lock, hide, duplicate)",
      "Drag-handle & Up/Down arrow layer reordering with real-time canvas Z-order",
      "Leaderboard with Today / This Week / All Time rankings & local likes",
      "Body Library with Stickman, Chibi, Human, Robot & Animal presets + sliders",
      "Drawing + Bone Eraser with drag-scrubbing and target filter",
      "Full HSV Wheel, RGB, Hex, Opacity & Canvas Eyedropper color picker",
      "Offline 720p MP4 Video Exporter + Export History re-download",
      "Daily Animation Challenge, Achievements, Profile & Project Thumbnails",
    )
  Dialog(onDismissRequest = onDismiss) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(16.dp))
          .background(dc.panelBg)
          .border(1.dp, dc.border, RoundedCornerShape(16.dp))
          .padding(16.dp)
          .testTag("whats_new_dialog"),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.NewReleases, contentDescription = null, tint = StudioYellow, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Text("What's New • Toonzity v${ToonziStore.APP_VERSION}", color = dc.text, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
          Icon(Icons.Filled.Close, contentDescription = "Close", tint = dc.muted)
        }
      }
      changelog.forEach { item ->
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("•", color = StudioTeal, fontWeight = FontWeight.Bold)
          Text(item, color = dc.text, fontSize = 12.sp)
        }
      }
    }
  }
}

@Composable
fun UpdateCheckDialog(
  isDarkMode: Boolean,
  onDismiss: () -> Unit,
) {
  val dc = rememberDialogColors(isDarkMode)
  Dialog(onDismissRequest = onDismiss) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(16.dp))
          .background(dc.panelBg)
          .border(1.dp, StudioTeal, RoundedCornerShape(16.dp))
          .padding(16.dp)
          .testTag("update_check_dialog"),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.SystemUpdate, contentDescription = null, tint = StudioTeal, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Text("Check for Update", color = dc.text, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
          Icon(Icons.Filled.Close, contentDescription = "Close", tint = dc.muted)
        }
      }
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(StudioTealMuted)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = StudioTeal, modifier = Modifier.size(22.dp))
        Column {
          Text("You're up to date!", color = StudioTeal, fontSize = 14.sp, fontWeight = FontWeight.Bold)
          Text("Toonzity v${ToonziStore.APP_VERSION} by Tinotenda Arthur Chimhawi is the latest version.", color = dc.text, fontSize = 11.sp)
        }
      }
      Button(
        onClick = onDismiss,
        colors = ButtonDefaults.buttonColors(containerColor = StudioTeal, contentColor = Color(0xFF06201C)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text("Done", fontWeight = FontWeight.Bold)
      }
    }
  }
}
