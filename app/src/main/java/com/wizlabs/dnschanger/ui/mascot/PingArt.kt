package com.wizlabs.dnschanger.ui.mascot

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import com.wizlabs.dnschanger.engine.PingAntenna
import com.wizlabs.dnschanger.ui.Pal

/** Ping geometry (100x100 box) and colours. Immutable; the matching hand-written SVG is store-assets/mascot/ping.svg. */
object PingArt {
    const val BODY_L = 18f; const val BODY_T = 18f; const val BODY_W = 64f; const val BODY_H = 58f; const val BODY_R = 20f
    const val VISOR_L = 28f; const val VISOR_T = 28f; const val VISOR_W = 44f; const val VISOR_H = 22f
    const val EYE_W = 6f; const val EYE_H = 12f; const val EYE_Y = 39f; const val EYE_LX = 41f; const val EYE_RX = 59f
    const val ARM_W = 8f; const val ARM_H = 18f; const val SHOULDER_Y = 46f
    const val ANT_X = 50f; const val ANT_TOP = 6f; const val ANT_TIP_R = 4f
    const val LEG_W = 10f; const val LEG_H = 8f; const val LEG_Y = 76f

    class Colors(val body: Color, val rim: Color, val visor: Color, val eyes: Color, val shield: Brush, val dim: Color)

    fun colors(p: Pal): Colors {
        val shield = Brush.linearGradient(listOf(p.accent, p.signal), Offset(44f, 56f), Offset(56f, 70f))
        return if (p.dark) Colors(Color(0xFF16203A), Color(0xFF3D7BFF), Color(0xFF070B14), Color(0xFF22D3EE), shield, Color(0xFF8A97B8))
        else Colors(Color.White, Color(0xFF2457E6), Color(0xFF0B1220), Color(0xFF22D3EE), shield, Color(0xFF5B6785))
    }

    fun antennaColor(a: PingAntenna, p: Pal): Color = when (a) {
        PingAntenna.GOOD -> p.good
        PingAntenna.WARN -> p.warn
        PingAntenna.BAD -> p.bad
        PingAntenna.OFF -> p.muted
        PingAntenna.PRIMARY -> p.accent
    }
}
