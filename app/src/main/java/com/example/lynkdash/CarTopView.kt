package com.example.lynkdash

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Μικρό "γυάλινο" chip με προαιρετικό εικονίδιο ή τελεία. */
@Composable
fun GlassChip(text: String, color: Color = C.ink, icon: ImageVector? = null, dot: Boolean = false) {
    Row(
        Modifier.glass(RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = color, modifier = Modifier.size(15.dp)); Spacer(Modifier.width(6.dp))
        } else if (dot) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(color)); Spacer(Modifier.width(7.dp))
        }
        Text(text, color = color, fontSize = 12.sp, maxLines = 1)
    }
}

// Συντεταγμένες πάνω στην εικόνα top_car (πρωτότυπο 800x1500, περικοπή 40..750 x 40..1420)
private const val X0 = 40f
private const val Y0 = 40f
private const val IW = 710f
private const val IH = 1380f
private fun fx(x: Float) = (x - X0) / IW
private fun fy(y: Float) = (y - Y0) / IH

private fun stateColor(open: Boolean?): Color = when (open) {
    true -> C.bad
    false -> C.ok
    null -> Color(0x33FFFFFF)
}

private fun DrawScope.glowRect(left: Float, top: Float, w: Float, h: Float, c: Color) {
    val r = minOf(w, h) / 2
    drawRoundRect(c.copy(alpha = 0.16f), Offset(left - w * 1.5f, top - w * 1.5f), Size(w * 4f, h + w * 3f), CornerRadius(r * 4))
    drawRoundRect(c.copy(alpha = 0.32f), Offset(left - w * 0.6f, top - w * 0.6f), Size(w * 2.2f, h + w * 1.2f), CornerRadius(r * 2.2f))
    drawRoundRect(c, Offset(left, top), Size(w, h), CornerRadius(r))
}

private fun DrawScope.vBar(x: Float, y0: Float, y1: Float, open: Boolean?, thick: Dp) {
    val t = thick.toPx()
    val c = stateColor(open)
    val px = fx(x) * size.width
    val top = fy(y0) * size.height
    val bottom = fy(y1) * size.height
    val h = bottom - top
    if (open == null) drawRoundRect(c, Offset(px - t / 2, top), Size(t, h), CornerRadius(t / 2))
    else glowRect(px - t / 2, top, t, h, c)
}

private fun DrawScope.hBar(y: Float, x0: Float, x1: Float, open: Boolean?, thick: Dp) {
    val t = thick.toPx()
    val c = stateColor(open)
    val py = fy(y) * size.height
    val left = fx(x0) * size.width
    val w = fx(x1) * size.width - left
    if (open == null) drawRoundRect(c, Offset(left, py - t / 2), Size(w, t), CornerRadius(t / 2))
    else {
        drawRoundRect(c.copy(alpha = 0.16f), Offset(left - t, py - t * 2.2f), Size(w + 2 * t, t * 4.4f), CornerRadius(t * 2))
        drawRoundRect(c.copy(alpha = 0.32f), Offset(left - t * 0.4f, py - t * 1.2f), Size(w + t * 0.8f, t * 2.4f), CornerRadius(t))
        drawRoundRect(c, Offset(left, py - t / 2), Size(w, t), CornerRadius(t / 2))
    }
}

@Composable
private fun TyreBubble(value: Double?, modifier: Modifier) {
    if (value == null) return
    Column(modifier.width(56.dp).glass(RoundedCornerShape(18.dp)).padding(vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Text(fmt(value, 1), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = C.ink)
        Text("bar", fontSize = 10.sp, color = C.muted)
    }
}

/** Κάτοψη του οχήματος με πράσινες/κόκκινες λωρίδες για πόρτες, παράθυρα, πορτμπαγκάζ, ηλιοροφή και κλείδωμα. */
@Composable
fun CarTopView(car: Car, modifier: Modifier = Modifier) {
    val imgH = 380.dp
    val imgW = imgH * (IW / IH)
    Column(modifier.fillMaxWidth()) {
        BoxWithConstraints(Modifier.fillMaxWidth().height(392.dp)) {
            // Λάμψη πίσω από το αυτοκίνητο
            Box(Modifier.align(Alignment.Center).size(imgW * 1.5f, imgH).background(
                Brush.radialGradient(listOf(Color(0x381F7BFF), Color.Transparent))))
            Box(Modifier.align(Alignment.Center).size(imgW, imgH)) {
                Image(
                    painterResource(R.drawable.top_car), "Κάτοψη οχήματος",
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.fillMaxSize()
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                Brush.horizontalGradient(0f to Color.Transparent, 0.12f to Color.Black, 0.88f to Color.Black, 1f to Color.Transparent),
                                blendMode = BlendMode.DstIn)
                            drawRect(
                                Brush.verticalGradient(0f to Color.Transparent, 0.05f to Color.Black, 0.95f to Color.Black, 1f to Color.Transparent),
                                blendMode = BlendMode.DstIn)
                        }
                )
                Canvas(Modifier.fillMaxSize()) {
                    val d = 5.dp
                    // πόρτες (εξωτερική άκρη): οδηγός αριστερά, συνοδηγός δεξιά
                    vBar(128f, 495f, 750f, car.doorFL, d); vBar(128f, 765f, 1045f, car.doorRL, d)
                    vBar(683f, 495f, 750f, car.doorFR, d); vBar(683f, 765f, 1045f, car.doorRR, d)
                    // παράθυρα (προς το εσωτερικό)
                    vBar(214f, 535f, 745f, car.winFL, d); vBar(214f, 770f, 1030f, car.winRL, d)
                    vBar(603f, 535f, 745f, car.winFR, d); vBar(603f, 770f, 1030f, car.winRR, d)
                    // ηλιοροφή και πορτμπαγκάζ
                    hBar(1100f, 305f, 515f, car.sunroofOpen, 4.dp)
                    hBar(1376f, 250f, 565f, car.trunkOpen, 6.dp)
                }
                val lk = car.locked
                if (lk != null) {
                    val col = if (lk) C.ok else C.warn
                    Box(
                        Modifier.offset(x = imgW * fx(405f) - 24.dp, y = imgH * fy(905f) - 24.dp)
                            .size(48.dp).glass(CircleShape, strong = true),
                        contentAlignment = Alignment.Center,
                    ) { Icon(if (lk) Icons.Outlined.Lock else Icons.Outlined.LockOpen, if (lk) "Κλειδωμένο" else "Ξεκλείδωτο",
                        tint = col, modifier = Modifier.size(24.dp)) }
                }
            }
            TyreBubble(car.tyreFL, Modifier.align(Alignment.TopStart).offset(x = 14.dp, y = 60.dp))
            TyreBubble(car.tyreFR, Modifier.align(Alignment.TopEnd).offset(x = (-14).dp, y = 60.dp))
            TyreBubble(car.tyreRL, Modifier.align(Alignment.TopStart).offset(x = 14.dp, y = 287.dp))
            TyreBubble(car.tyreRR, Modifier.align(Alignment.TopEnd).offset(x = (-14).dp, y = 287.dp))
        }
        Row(Modifier.fillMaxWidth().padding(top = 2.dp), horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically) {
            LegendDash(C.ok, "Κλειστό"); Spacer(Modifier.width(18.dp)); LegendDash(C.bad, "Ανοιχτό")
            if (!car.hasOpenState) { Spacer(Modifier.width(18.dp)); LegendDash(Color(0x55FFFFFF), "Χωρίς δεδομένα") }
        }
    }
}

@Composable
private fun LegendDash(c: Color, text: String) {
    Box(Modifier.size(14.dp, 4.dp).clip(RoundedCornerShape(2.dp)).background(c))
    Spacer(Modifier.width(6.dp))
    Text(text, fontSize = 11.sp, color = C.muted)
}
