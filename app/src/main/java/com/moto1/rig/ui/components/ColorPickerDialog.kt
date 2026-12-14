package com.moto1.rig.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.StudioBg
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.StudioMuted
import com.example.ui.theme.StudioPanel
import com.example.ui.theme.StudioRed
import com.example.ui.theme.StudioTeal
import com.example.ui.theme.StudioTealMuted
import com.example.ui.theme.StudioText
import com.example.ui.theme.StudioYellow
import com.moto1.rig.model.ColorTarget
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

object ColorPickerMath {
  fun extractAlpha(argb: Long): Int = ((argb ushr 24) and 0xFFL).toInt()
  fun extractRed(argb: Long): Int = ((argb ushr 16) and 0xFFL).toInt()
  fun extractGreen(argb: Long): Int = ((argb ushr 8) and 0xFFL).toInt()
  fun extractBlue(argb: Long): Int = (argb and 0xFFL).toInt()

  fun argbFromChannels(a: Int, r: Int, g: Int, b: Int): Long {
    val aa = a.coerceIn(0, 255).toLong()
    val rr = r.coerceIn(0, 255).toLong()
    val gg = g.coerceIn(0, 255).toLong()
    val bb = b.coerceIn(0, 255).toLong()
    return (aa shl 24) or (rr shl 16) or (gg shl 8) or bb
  }

  fun hsvToRgb(hDeg: Float, s: Float, v: Float): Triple<Int, Int, Int> {
    val h = ((hDeg % 360f) + 360f) % 360f
    val sat = s.coerceIn(0f, 1f)
    val valComp = v.coerceIn(0f, 1f)
    val c = valComp * sat
    val x = c * (1f - abs((h / 60f) % 2f - 1f))
    val m = valComp - c
    val (r1, g1, b1) =
      when {
        h < 60f -> Triple(c, x, 0f)
        h < 120f -> Triple(x, c, 0f)
        h < 180f -> Triple(0f, c, x)
        h < 240f -> Triple(0f, x, c)
        h < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
      }
    return Triple(
      ((r1 + m) * 255f).roundToInt().coerceIn(0, 255),
      ((g1 + m) * 255f).roundToInt().coerceIn(0, 255),
      ((b1 + m) * 255f).roundToInt().coerceIn(0, 255),
    )
  }

  fun rgbToHsv(r: Int, g: Int, b: Int): Triple<Float, Float, Float> {
    val rf = r.coerceIn(0, 255) / 255f
    val gf = g.coerceIn(0, 255) / 255f
    val bf = b.coerceIn(0, 255) / 255f
    val maxC = max(rf, max(gf, bf))
    val minC = min(rf, min(gf, bf))
    val delta = maxC - minC

    val h =
      when {
        delta < 1e-5f -> 0f
        maxC == rf -> 60f * (((gf - bf) / delta) % 6f)
        maxC == gf -> 60f * (((bf - rf) / delta) + 2f)
        else -> 60f * (((rf - gf) / delta) + 4f)
      }
    val normH = ((h % 360f) + 360f) % 360f
    val s = if (maxC <= 1e-5f) 0f else delta / maxC
    return Triple(normH, s.coerceIn(0f, 1f), maxC.coerceIn(0f, 1f))
  }

  fun formatHex(argb: Long, includeAlpha: Boolean = false): String {
    return if (includeAlpha) {
      String.format(
        "#%02X%02X%02X%02X",
        extractAlpha(argb),
        extractRed(argb),
        extractGreen(argb),
        extractBlue(argb),
      )
    } else {
      String.format(
        "#%02X%02X%02X",
        extractRed(argb),
        extractGreen(argb),
        extractBlue(argb),
      )
    }
  }

  fun parseHex(input: String, defaultAlpha: Int = 255): Long? {
    val clean = input.trim().removePrefix("#").uppercase()
    if (clean.length != 6 && clean.length != 8) return null
    val parsed = clean.toLongOrNull(16) ?: return null
    return if (clean.length == 6) {
      ((defaultAlpha.coerceIn(0, 255).toLong()) shl 24) or (parsed and 0x00FFFFFFL)
    } else {
      parsed and 0xFFFFFFFFL
    }
  }
}

@Composable
fun ColorPickerDialog(
  activeTarget: ColorTarget,
  strokeColorArgb: Long,
  fillColorArgb: Long?,
  recentColors: List<Long>,
  onSelectTarget: (ColorTarget) -> Unit,
  onActivateEyedropper: () -> Unit,
  onApplyColor: (Long?) -> Unit,
  onDismiss: () -> Unit,
) {
  val seedArgb =
    when (activeTarget) {
      ColorTarget.STROKE -> strokeColorArgb
      ColorTarget.FILL -> fillColorArgb ?: 0xFFFFFFFFL
    }

  var isNoFillSelected by remember(activeTarget, fillColorArgb) {
    mutableStateOf(activeTarget == ColorTarget.FILL && fillColorArgb == null)
  }

  val initR = ColorPickerMath.extractRed(seedArgb)
  val initG = ColorPickerMath.extractGreen(seedArgb)
  val initB = ColorPickerMath.extractBlue(seedArgb)
  val initA = ColorPickerMath.extractAlpha(seedArgb)
  val (initH, initS, initV) = ColorPickerMath.rgbToHsv(initR, initG, initB)

  var hue by remember { mutableFloatStateOf(initH) }
  var sat by remember { mutableFloatStateOf(initS) }
  var value by remember { mutableFloatStateOf(initV) }
  var red by remember { mutableIntStateOf(initR) }
  var green by remember { mutableIntStateOf(initG) }
  var blue by remember { mutableIntStateOf(initB) }
  var alpha by remember { mutableIntStateOf(initA) }
  var hexText by remember { mutableStateOf(ColorPickerMath.formatHex(seedArgb, includeAlpha = initA < 255)) }

  fun syncFromArgb(argb: Long) {
    val r = ColorPickerMath.extractRed(argb)
    val g = ColorPickerMath.extractGreen(argb)
    val b = ColorPickerMath.extractBlue(argb)
    val a = ColorPickerMath.extractAlpha(argb)
    val (h, s, v) = ColorPickerMath.rgbToHsv(r, g, b)
    red = r
    green = g
    blue = b
    alpha = a
    hue = h
    sat = s
    value = v
    hexText = ColorPickerMath.formatHex(argb, includeAlpha = a < 255)
    isNoFillSelected = false
  }

  LaunchedEffect(activeTarget, strokeColorArgb, fillColorArgb) {
    val targetArgb =
      when (activeTarget) {
        ColorTarget.STROKE -> strokeColorArgb
        ColorTarget.FILL -> fillColorArgb ?: 0xFFFFFFFFL
      }
    syncFromArgb(targetArgb)
    isNoFillSelected = activeTarget == ColorTarget.FILL && fillColorArgb == null
  }

  fun syncFromHsv(nextH: Float, nextS: Float, nextV: Float, nextAlpha: Int = alpha) {
    hue = nextH
    sat = nextS
    value = nextV
    alpha = nextAlpha
    val (r, g, b) = ColorPickerMath.hsvToRgb(nextH, nextS, nextV)
    red = r
    green = g
    blue = b
    val argb = ColorPickerMath.argbFromChannels(nextAlpha, r, g, b)
    hexText = ColorPickerMath.formatHex(argb, includeAlpha = nextAlpha < 255)
    isNoFillSelected = false
  }

  fun syncFromRgb(nextR: Int, nextG: Int, nextB: Int, nextAlpha: Int = alpha) {
    red = nextR.coerceIn(0, 255)
    green = nextG.coerceIn(0, 255)
    blue = nextB.coerceIn(0, 255)
    alpha = nextAlpha.coerceIn(0, 255)
    val (h, s, v) = ColorPickerMath.rgbToHsv(red, green, blue)
    hue = h
    sat = s
    value = v
    val argb = ColorPickerMath.argbFromChannels(alpha, red, green, blue)
    hexText = ColorPickerMath.formatHex(argb, includeAlpha = alpha < 255)
    isNoFillSelected = false
  }

  val currentArgb = ColorPickerMath.argbFromChannels(alpha, red, green, blue)

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth(0.92f)
          .clip(RoundedCornerShape(16.dp))
          .background(StudioPanel)
          .border(1.dp, StudioBorder, RoundedCornerShape(16.dp))
          .verticalScroll(rememberScrollState())
          .padding(14.dp)
          .testTag("full_color_picker_dialog"),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Header + Target Tabs + Eyedropper
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          TargetTabChip(
            label = "Stroke",
            selected = activeTarget == ColorTarget.STROKE,
            tag = "picker_tab_stroke",
            onClick = { onSelectTarget(ColorTarget.STROKE) },
          )
          TargetTabChip(
            label = "Fill",
            selected = activeTarget == ColorTarget.FILL,
            tag = "picker_tab_fill",
            onClick = { onSelectTarget(ColorTarget.FILL) },
          )
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          Box(
            modifier =
              Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(StudioElevated)
                .border(1.dp, StudioTeal.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                .clickable(onClick = onActivateEyedropper)
                .padding(horizontal = 9.dp, vertical = 6.dp)
                .testTag("picker_eyedropper_button"),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              Icon(Icons.Filled.Colorize, contentDescription = "Eyedropper", tint = StudioTeal, modifier = Modifier.size(16.dp))
              Text("Eyedropper", color = StudioTeal, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
          }

          IconButton(
            onClick = onDismiss,
            modifier = Modifier.size(32.dp).testTag("picker_close_button"),
          ) {
            Icon(Icons.Filled.Close, contentDescription = "Close", tint = StudioMuted, modifier = Modifier.size(18.dp))
          }
        }
      }

      // Live Preview Bar + No Fill (when Fill tab)
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        CheckerSwatch(
          colorArgb = if (isNoFillSelected) null else currentArgb,
          modifier =
            Modifier
              .size(42.dp)
              .clip(RoundedCornerShape(10.dp))
              .border(1.5.dp, StudioBorder, RoundedCornerShape(10.dp))
              .testTag("picker_preview_swatch"),
        )

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (isNoFillSelected) "No Fill (Transparent)" else ColorPickerMath.formatHex(currentArgb, includeAlpha = alpha < 255),
            color = StudioText,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
          )
          Text(
            text = "Opacity ${(alpha / 255f * 100f).roundToInt()}% • R:$red G:$green B:$blue",
            color = StudioMuted,
            fontSize = 11.sp,
          )
        }

        if (activeTarget == ColorTarget.FILL) {
          Box(
            modifier =
              Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(if (isNoFillSelected) StudioTealMuted else StudioElevated)
                .border(1.dp, if (isNoFillSelected) StudioTeal else StudioBorder, RoundedCornerShape(8.dp))
                .clickable { isNoFillSelected = !isNoFillSelected }
                .padding(horizontal = 9.dp, vertical = 7.dp)
                .testTag("picker_no_fill_button"),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              Icon(Icons.Filled.Block, contentDescription = "No Fill", tint = if (isNoFillSelected) StudioTeal else StudioRed, modifier = Modifier.size(14.dp))
              Text("No Fill", color = if (isNoFillSelected) StudioTeal else StudioText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
          }
        }
      }

      // HSV Wheel
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        HsvColorWheel(
          hue = hue,
          saturation = sat,
          value = value,
          onChangeHueSat = { h, s -> syncFromHsv(h, s, value) },
          modifier = Modifier.size(164.dp).testTag("picker_hsv_wheel"),
        )
      }

      // Value / Brightness Slider
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Value", color = StudioMuted, fontSize = 11.sp, modifier = Modifier.width(48.dp))
        Slider(
          value = value,
          onValueChange = { syncFromHsv(hue, sat, it) },
          valueRange = 0f..1f,
          colors =
            SliderDefaults.colors(
              thumbColor = StudioText,
              activeTrackColor = StudioTeal,
              inactiveTrackColor = StudioElevated,
            ),
          modifier = Modifier.weight(1f).height(28.dp).testTag("picker_value_slider"),
        )
        Text("${(value * 100).roundToInt()}%", color = StudioText, fontSize = 11.sp, modifier = Modifier.width(38.dp))
      }

      // RGB Sliders
      ChannelSliderRow(
        label = "Red",
        value = red,
        trackColor = Color(0xFFEF4444),
        tag = "picker_red_slider",
        onValueChange = { syncFromRgb(it, green, blue) },
      )
      ChannelSliderRow(
        label = "Green",
        value = green,
        trackColor = Color(0xFF22C55E),
        tag = "picker_green_slider",
        onValueChange = { syncFromRgb(red, it, blue) },
      )
      ChannelSliderRow(
        label = "Blue",
        value = blue,
        trackColor = Color(0xFF3B82F6),
        tag = "picker_blue_slider",
        onValueChange = { syncFromRgb(red, green, it) },
      )

      // Opacity Slider
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Opacity", color = StudioMuted, fontSize = 11.sp, modifier = Modifier.width(48.dp))
        Slider(
          value = alpha / 255f,
          onValueChange = {
            val nextA = (it * 255f).roundToInt().coerceIn(0, 255)
            syncFromRgb(red, green, blue, nextA)
          },
          valueRange = 0f..1f,
          colors =
            SliderDefaults.colors(
              thumbColor = StudioYellow,
              activeTrackColor = StudioYellow,
              inactiveTrackColor = StudioElevated,
            ),
          modifier = Modifier.weight(1f).height(28.dp).testTag("picker_opacity_slider"),
        )
        Text("${(alpha / 255f * 100f).roundToInt()}%", color = StudioText, fontSize = 11.sp, modifier = Modifier.width(38.dp))
      }

      // Hex Input Field
      OutlinedTextField(
        value = hexText,
        onValueChange = { raw ->
          hexText = raw.take(9)
          val parsed = ColorPickerMath.parseHex(raw, defaultAlpha = alpha)
          if (parsed != null) {
            val r = ColorPickerMath.extractRed(parsed)
            val g = ColorPickerMath.extractGreen(parsed)
            val b = ColorPickerMath.extractBlue(parsed)
            val a = ColorPickerMath.extractAlpha(parsed)
            red = r
            green = g
            blue = b
            alpha = a
            val (h, s, v) = ColorPickerMath.rgbToHsv(r, g, b)
            hue = h
            sat = s
            value = v
            isNoFillSelected = false
          }
        },
        singleLine = true,
        label = { Text("Hex (#RRGGBB or #AARRGGBB)", fontSize = 11.sp) },
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedTextColor = StudioText,
            unfocusedTextColor = StudioText,
            focusedBorderColor = StudioTeal,
            unfocusedBorderColor = StudioBorder,
            focusedLabelColor = StudioTeal,
            unfocusedLabelColor = StudioMuted,
          ),
        modifier = Modifier.fillMaxWidth().testTag("picker_hex_input"),
      )

      // Recent Colours
      Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text("Recent Colours", color = StudioMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          recentColors.forEachIndexed { idx, recentArgb ->
            val selected = !isNoFillSelected && currentArgb == recentArgb
            CheckerSwatch(
              colorArgb = recentArgb,
              modifier =
                Modifier
                  .size(28.dp)
                  .clip(CircleShape)
                  .border(if (selected) 2.5.dp else 1.dp, if (selected) StudioTeal else StudioBorder, CircleShape)
                  .clickable { syncFromArgb(recentArgb) }
                  .testTag("picker_recent_$idx"),
            )
          }
        }
      }

      // Cancel / Apply
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        TextButton(
          onClick = onDismiss,
          modifier = Modifier.testTag("picker_cancel_button"),
        ) {
          Text("Cancel", color = StudioMuted)
        }
        Spacer(Modifier.width(8.dp))
        Button(
          onClick = { onApplyColor(if (isNoFillSelected) null else currentArgb) },
          colors = ButtonDefaults.buttonColors(containerColor = StudioTeal, contentColor = Color(0xFF06201C)),
          modifier = Modifier.testTag("picker_apply_button"),
        ) {
          Text("Apply", fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@Composable
private fun TargetTabChip(
  label: String,
  selected: Boolean,
  tag: String,
  onClick: () -> Unit,
) {
  Box(
    modifier =
      Modifier
        .clip(RoundedCornerShape(8.dp))
        .background(if (selected) StudioTealMuted else StudioElevated)
        .border(1.dp, if (selected) StudioTeal else StudioBorder, RoundedCornerShape(8.dp))
        .clickable(onClick = onClick)
        .padding(horizontal = 12.dp, vertical = 6.dp)
        .testTag(tag),
  ) {
    Text(
      text = label,
      color = if (selected) StudioTeal else StudioText,
      fontSize = 12.sp,
      fontWeight = FontWeight.Bold,
    )
  }
}

@Composable
private fun ChannelSliderRow(
  label: String,
  value: Int,
  trackColor: Color,
  tag: String,
  onValueChange: (Int) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(label, color = StudioMuted, fontSize = 11.sp, modifier = Modifier.width(48.dp))
    Slider(
      value = value.toFloat(),
      onValueChange = { onValueChange(it.roundToInt().coerceIn(0, 255)) },
      valueRange = 0f..255f,
      colors =
        SliderDefaults.colors(
          thumbColor = trackColor,
          activeTrackColor = trackColor,
          inactiveTrackColor = StudioElevated,
        ),
      modifier = Modifier.weight(1f).height(26.dp).testTag(tag),
    )
    Text(value.toString(), color = StudioText, fontSize = 11.sp, modifier = Modifier.width(38.dp))
  }
}

@Composable
private fun HsvColorWheel(
  hue: Float,
  saturation: Float,
  value: Float,
  onChangeHueSat: (Float, Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  val hueColors =
    remember {
      listOf(
        Color.Red,
        Color.Yellow,
        Color.Green,
        Color.Cyan,
        Color.Blue,
        Color.Magenta,
        Color.Red,
      )
    }

  Canvas(
    modifier =
      modifier.pointerInput(Unit) {
        awaitEachGesture {
          val down = awaitFirstDown(requireUnconsumed = false)
          fun handleOffset(pos: Offset) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val radius = (min(size.width, size.height) * 0.5f - 6f).coerceAtLeast(10f)
            val dx = pos.x - cx
            val dy = pos.y - cy
            val dist = hypot(dx, dy)
            val angleDeg = ((Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()) + 360f) % 360f
            val satVal = (dist / radius).coerceIn(0f, 1f)
            onChangeHueSat(angleDeg, satVal)
          }
          handleOffset(down.position)
          while (true) {
            val event = awaitPointerEvent()
            val pressed = event.changes.filter { it.pressed }
            if (pressed.isEmpty()) break
            val ch = pressed.first()
            ch.consume()
            handleOffset(ch.position)
          }
        }
      },
  ) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val center = Offset(cx, cy)
    val radius = (min(size.width, size.height) * 0.5f - 4.dp.toPx()).coerceAtLeast(10f)

    // Hue sweep
    drawCircle(
      brush = Brush.sweepGradient(colors = hueColors, center = center),
      radius = radius,
      center = center,
    )
    // Radial white saturation blend
    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(Color.White, Color.Transparent),
          center = center,
          radius = radius,
        ),
      radius = radius,
      center = center,
    )
    // Value dimming overlay
    val dimAlpha = (1f - value).coerceIn(0f, 1f)
    if (dimAlpha > 0.01f) {
      drawCircle(
        color = Color.Black.copy(alpha = dimAlpha),
        radius = radius,
        center = center,
      )
    }
    // Outer ring
    drawCircle(
      color = StudioBorder,
      radius = radius,
      center = center,
      style = Stroke(width = 1.5.dp.toPx()),
    )

    // Reticle
    val rad = hue * (PI.toFloat() / 180f)
    val rDist = saturation * radius
    val rx = cx + cos(rad) * rDist
    val ry = cy + sin(rad) * rDist
    drawCircle(color = Color.Black.copy(alpha = 0.7f), radius = 7.dp.toPx(), center = Offset(rx, ry), style = Stroke(2.dp.toPx()))
    drawCircle(color = Color.White, radius = 5.5.dp.toPx(), center = Offset(rx, ry), style = Stroke(2.dp.toPx()))
  }
}

@Composable
private fun CheckerSwatch(
  colorArgb: Long?,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    val cell = 6.dp.toPx()
    val cols = (size.width / cell).toInt() + 1
    val rows = (size.height / cell).toInt() + 1
    for (r in 0..rows) {
      for (c in 0..cols) {
        val light = (r + c) % 2 == 0
        drawRect(
          color = if (light) Color(0xFF4B5563) else Color(0xFF1F2937),
          topLeft = Offset(c * cell, r * cell),
          size = Size(cell, cell),
        )
      }
    }
    if (colorArgb != null) {
      drawRect(color = Color(colorArgb))
    } else {
      drawLine(
        color = StudioRed,
        start = Offset(3f, size.height - 3f),
        end = Offset(size.width - 3f, 3f),
        strokeWidth = 2.5.dp.toPx(),
      )
    }
  }
}
