package com.example.lynkdash

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/** Midnight / liquid glass παλέτα. Τα ονόματα dbg/dcard/dline/dmuted κρατήθηκαν για συμβατότητα. */
object C {
    val bg = Color(0xFF06080C)
    val card = Color(0x14FFFFFF)
    val ink = Color(0xFFFFFFFF)
    val muted = Color(0xFF8D97A8)
    val line = Color(0x22FFFFFF)
    val acc = Color(0xFF1F7BFF)
    val acc2 = Color(0xFF22D3FF)
    val ok = Color(0xFF2BE38F)
    val bad = Color(0xFFFF4D5A)
    val warn = Color(0xFFFFB020)
    val dot = ok
    val dark = Color(0xFF1B2230)
    val dbg = bg
    val dcard = card
    val dline = line
    val dmuted = muted
}

val LynkColors = darkColorScheme(
    primary = C.acc2,
    onPrimary = Color.Black,
    secondary = C.acc,
    background = C.bg,
    surface = Color(0xFF0E131B),
    onBackground = Color.White,
    onSurface = Color.White,
    onSurfaceVariant = C.muted,
    surfaceVariant = Color(0xFF151B25),
    error = C.bad,
    tertiary = C.warn,
    outline = Color(0x33FFFFFF),
)

/** Φόντο με θολές μπλε/κυανές/βιολετί λάμψεις, ώστε το "γυαλί" να έχει κάτι να διαθλά. */
fun Modifier.liquidBackground(): Modifier = this
    .background(C.bg)
    .drawBehind {
        val w = size.width
        val h = size.height
        drawRect(Brush.radialGradient(listOf(Color(0x881F7BFF), Color.Transparent), Offset(w * 0.0f, h * 0.22f), w * 0.9f))
        drawRect(Brush.radialGradient(listOf(Color(0x5522D3FF), Color.Transparent), Offset(w * 1.0f, h * 0.58f), w * 0.8f))
        drawRect(Brush.radialGradient(listOf(Color(0x445B3CFF), Color.Transparent), Offset(w * 0.15f, h * 0.95f), w * 0.8f))
    }

/** "Liquid glass": ημιδιαφανής βαθμίδα, φωτεινή άκρη, ανάκλαση στην πάνω-αριστερά γωνία και απαλή σκιά. */
fun Modifier.glass(shape: Shape = RoundedCornerShape(26.dp), strong: Boolean = false): Modifier = this
    .shadow(10.dp, shape, clip = false, ambientColor = Color.Black, spotColor = Color.Black)
    .clip(shape)
    .background(
        Brush.linearGradient(
            listOf(
                Color(if (strong) 0x38FFFFFF else 0x2BFFFFFF),
                Color(0x0DFFFFFF), Color(0x08FFFFFF), Color(0x1AFFFFFF),
            )
        )
    )
    .drawBehind {
        drawRect(
            Brush.radialGradient(
                listOf(Color(0x40FFFFFF), Color.Transparent),
                center = Offset(size.width * 0.12f, -size.height * 0.1f),
                radius = size.width * 0.8f,
            )
        )
        drawRect(
            Brush.radialGradient(
                listOf(Color(0x2A50AAFF), Color.Transparent),
                center = Offset(size.width, size.height * 1.1f),
                radius = size.width * 0.6f,
            )
        )
    }
    .border(
        1.dp,
        Brush.linearGradient(listOf(Color(0x77FFFFFF), Color(0x14FFFFFF), Color(0x33FFFFFF))),
        shape,
    )
