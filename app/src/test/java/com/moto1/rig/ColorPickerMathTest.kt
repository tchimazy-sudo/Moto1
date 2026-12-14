package com.moto1.rig

import com.moto1.rig.model.ColorTarget
import com.moto1.rig.ui.components.ColorPickerMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ColorPickerMathTest {
  @Test
  fun hsvToRgb_and_rgbToHsv_roundTripsPrimaryAndCustomColors() {
    val tealRgb = Triple(0, 191, 165)
    val (h, s, v) = ColorPickerMath.rgbToHsv(tealRgb.first, tealRgb.second, tealRgb.third)
    val roundTripped = ColorPickerMath.hsvToRgb(h, s, v)
    assertEquals(tealRgb.first, roundTripped.first)
    assertEquals(tealRgb.second, roundTripped.second)
    assertEquals(tealRgb.third, roundTripped.third)

    val pureRed = ColorPickerMath.hsvToRgb(0f, 1f, 1f)
    assertEquals(Triple(255, 0, 0), pureRed)
  }

  @Test
  fun hexParseAndFormat_handlesRgbAndArgbOpacity() {
    val parsed6 = ColorPickerMath.parseHex("#00BFA5", defaultAlpha = 128)
    assertEquals(0x8000BFA5L, parsed6)

    val parsed8 = ColorPickerMath.parseHex("#CCFFAA00", defaultAlpha = 255)
    assertEquals(0xCCFFAA00L, parsed8)
    assertEquals("#CCFFAA00", ColorPickerMath.formatHex(parsed8!!, includeAlpha = true))
    assertEquals("#FFAA00", ColorPickerMath.formatHex(parsed8, includeAlpha = false))

    assertNull(ColorPickerMath.parseHex("INVALID"))
  }

  @Test
  fun colorTarget_containsStrokeAndFill() {
    assertEquals(listOf(ColorTarget.STROKE, ColorTarget.FILL), ColorTarget.entries)
  }
}
