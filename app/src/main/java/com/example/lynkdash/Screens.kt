package com.example.lynkdash

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class Tab(val label: String, val icon: ImageVector) {
    Home("Αρχική", Icons.Outlined.Home),
    Vehicle("Όχημα", Icons.Outlined.DirectionsCar),
    Charge("Φόρτιση", Icons.Outlined.Bolt),
    Place("Χάρτης", Icons.Outlined.Map),
    Status("Κατάσταση", Icons.Outlined.FavoriteBorder),
}

/** Πλωτή γυάλινη κάτω μπάρα: η επιλεγμένη καρτέλα φωτίζεται με μπλε/κυανό και δείχνει ετικέτα. */
@Composable
fun NavBar(sel: Tab, dark: Boolean, onSel: (Tab) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp)
            .glass(RoundedCornerShape(34.dp), strong = true)
            .padding(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Tab.values().forEach { t ->
            val on = t == sel
            val pill = RoundedCornerShape(26.dp)
            Row(
                Modifier.clip(pill)
                    .then(if (on) Modifier.background(Brush.linearGradient(listOf(C.acc.copy(alpha = 0.40f), C.acc2.copy(alpha = 0.18f))))
                        .border(1.dp, C.acc2.copy(alpha = 0.35f), pill) else Modifier)
                    .clickable { onSel(t) }
                    .padding(horizontal = if (on) 14.dp else 11.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(t.icon, t.label, tint = if (on) C.acc2 else C.muted, modifier = Modifier.size(22.dp))
                if (on) {
                    Spacer(Modifier.width(7.dp))
                    Text(t.label, color = Color.White, fontSize = 14.sp, maxLines = 1)
                }
            }
        }
    }
}

/** Γυάλινη κάρτα. Η παράμετρος bg διατηρείται μόνο για συμβατότητα με παλιές κλήσεις. */
@Composable
private fun Box2(modifier: Modifier = Modifier, @Suppress("UNUSED_PARAMETER") bg: Color = Color.Unspecified,
                 pad: Dp = 18.dp, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.glass(RoundedCornerShape(26.dp)).padding(pad), content = content)
}

@Composable
private fun RoundIcon(icon: ImageVector, accent: Color = C.acc2, size: Dp = 44.dp) {
    Box(Modifier.size(size).glass(CircleShape), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = accent, modifier = Modifier.size(size * 0.5f))
    }
}

/** Υγρή τμηματική μπάρα (π.χ. μπαταρία, καύσιμο). */
@Composable
fun LiquidBar(pct: Double, color: Color, segments: Int = 10, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(segments) { i ->
            val fill = ((pct / 100 * segments) - i).coerceIn(0.0, 1.0).toFloat()
            Box(Modifier.weight(1f).height(11.dp).clip(RoundedCornerShape(7.dp)).background(Color(0x16FFFFFF))) {
                if (fill > 0f) Box(
                    Modifier.fillMaxHeight().fillMaxWidth(fill).background(
                        Brush.verticalGradient(listOf(lerp(color, Color.White, 0.55f), color, lerp(color, Color.Black, 0.3f)))
                    )
                )
            }
        }
    }
}

// ------------------------------------------------------------------ ΑΡΧΙΚΗ

@Composable
fun HomeScreen(car: Car, lastFetch: Long, onRefresh: () -> Unit) {
    val sub = (if (car.running) "Σε λειτουργία" else "Σταθμευμένο") +
        (car.address?.let { " · $it" } ?: "")
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 110.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.logo_white), "Lynk & Co", contentScale = ContentScale.Fit,
                modifier = Modifier.height(26.dp).padding(start = 6.dp))
            Spacer(Modifier.weight(1f))
            Box(Modifier.size(44.dp).glass(CircleShape).clickable { onRefresh() }, contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Refresh, "Ανανέωση", tint = C.ink, modifier = Modifier.size(22.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("Lynk & Co 01", fontSize = 22.sp, color = C.ink, modifier = Modifier.padding(start = 6.dp))
        Text(sub, fontSize = 13.sp, color = C.muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 6.dp))
        if (LynkConfig.USE_DEMO) Text("DEMO δεδομένα", fontSize = 11.sp, color = C.bad, modifier = Modifier.padding(start = 6.dp))
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            car.locked?.let { lk ->
                GlassChip(if (lk) "Κλειδωμένο" else "Ξεκλείδωτο", if (lk) C.ok else C.warn,
                    icon = if (lk) Icons.Outlined.Lock else Icons.Outlined.LockOpen)
            }
            if (car.hasOpenState) {
                if (car.openCount > 0) GlassChip("${car.openCount} ανοιχτά", C.bad, dot = true)
                else GlassChip("Όλα κλειστά", C.ok, dot = true)
            }
        }
        val age = ageText(car.carReportAt)
        val stale = (ageMinutes(car.carReportAt) ?: 0) > 360
        val checked = if (lastFetch > 0) java.text.SimpleDateFormat("HH:mm", EL).format(java.util.Date(lastFetch)) else "—"
        Spacer(Modifier.height(10.dp))
        Text("Αναφορά αυτοκινήτου: ${age ?: "—"} · έλεγχος cloud $checked",
            fontSize = 12.sp, color = if (stale) C.bad else C.muted, modifier = Modifier.padding(start = 6.dp))
        if (stale) Text("Το cloud δείχνει την τελευταία αναφορά του αυτοκινήτου, όχι ζωντανά δεδομένα.",
            fontSize = 12.sp, color = C.bad, modifier = Modifier.padding(start = 6.dp))

        // Φωτογραφία οχήματος: πάτα για να διαλέξεις άλλη
        val ctx = LocalContext.current
        var img by remember { mutableStateOf(CarImage.load(ctx)) }
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null && CarImage.save(ctx, uri)) img = CarImage.load(ctx)
        }
        Box(Modifier.fillMaxWidth().height(236.dp).clickable { picker.launch("image/*") }) {
            Box(Modifier.align(Alignment.Center).fillMaxWidth().height(200.dp).background(
                Brush.radialGradient(listOf(Color(0x551F7BFF), Color.Transparent))))
            img?.let {
                Image(it, "Φωτογραφία οχήματος", contentScale = ContentScale.Fit,
                    modifier = Modifier.align(Alignment.Center).fillMaxWidth().padding(top = 34.dp, bottom = 6.dp, start = 4.dp, end = 4.dp))
            }
            Column(Modifier.align(Alignment.TopStart).padding(top = 8.dp).glass(RoundedCornerShape(20.dp))
                .padding(horizontal = 14.dp, vertical = 9.dp)) {
                Text("Συνολική αυτονομία", fontSize = 11.sp, color = C.muted)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(fmt(car.totalRange), fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = C.ink)
                    Text(" km", fontSize = 12.sp, color = C.muted, modifier = Modifier.padding(bottom = 3.dp))
                }
            }
            Column(Modifier.align(Alignment.CenterEnd).padding(top = 60.dp).glass(RoundedCornerShape(20.dp))
                .padding(horizontal = 14.dp, vertical = 9.dp)) {
                Text("Εξωτερική", fontSize = 11.sp, color = C.muted)
                Text(if (car.outside == null) "—" else "${fmt(car.outside)}°C", fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold, color = C.ink)
            }
        }
        Spacer(Modifier.height(6.dp))

        // Μπαταρία + Καύσιμο
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box2(Modifier.weight(1f).fillMaxHeight(), pad = 16.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Bolt, null, tint = C.acc2, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp)); Text("Μπαταρία", fontSize = 13.sp, color = C.muted)
                }
                Spacer(Modifier.height(8.dp))
                Text(if (car.batteryPct == null) "—" else "${fmt(car.batteryPct)}%", fontSize = 36.sp,
                    fontWeight = FontWeight.SemiBold, color = C.ink)
                Spacer(Modifier.height(8.dp))
                LiquidBar(car.batteryPct ?: 0.0, C.acc)
                Spacer(Modifier.height(8.dp))
                Text("${fmt(car.evRange)} km · ${fmt(car.batteryKwh, 1)} kWh", fontSize = 12.sp, color = C.muted)
                Text(if (car.plugged) "συνδεδεμένο" else "δεν είναι συνδεδεμένο", fontSize = 11.sp,
                    color = if (car.plugged) C.ok else C.muted)
            }
            Box2(Modifier.weight(1f).fillMaxHeight(), pad = 16.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.LocalGasStation, null, tint = C.warn, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp)); Text("Καύσιμο", fontSize = 13.sp, color = C.muted)
                }
                Spacer(Modifier.height(8.dp))
                Text(if (car.fuelPct == null) "—" else "${fmt(car.fuelPct)}%", fontSize = 36.sp,
                    fontWeight = FontWeight.SemiBold, color = C.ink)
                Spacer(Modifier.height(8.dp))
                LiquidBar(car.fuelPct ?: 0.0, C.warn)
                Spacer(Modifier.height(8.dp))
                Text("${fmt(car.fuelL, 1)} L · ${fmt(car.fuelRange)} km", fontSize = 12.sp, color = C.muted)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Mini("Χιλιόμετρα", fmt(car.odometer), "km", Modifier.weight(1f))
            Mini("Μέση κατανάλωση", fmt(car.consumption, 1), "L/100", Modifier.weight(1f))
            Mini("Εσωτερική", if (car.inside == null) "—" else fmt(car.inside), "°C", Modifier.weight(1f))
        }
    }
}

@Composable
private fun Mini(label: String, value: String, unit: String, modifier: Modifier) {
    Column(modifier.fillMaxHeight().glass(RoundedCornerShape(20.dp)).padding(horizontal = 12.dp, vertical = 10.dp)) {
        Text(label, fontSize = 11.sp, color = C.muted)
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(value, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = C.ink)
            Text(" $unit", fontSize = 11.sp, color = C.muted, modifier = Modifier.padding(bottom = 2.dp))
        }
    }
}

// ------------------------------------------------------------------ ΦΟΡΤΙΣΗ (σκοτεινή)

@Composable
fun ChargingScreen(car: Car) {
    val pct = car.batteryPct
    val chipText = when { car.charging -> "Φορτίζει"; car.plugged -> "Καλώδιο συνδεδεμένο"; else -> "Καλώδιο αποσυνδεδεμένο" }
    val statusText = when { car.charging -> "φορτίζει"; car.plugged -> "συνδεδεμένο"; else -> "δεν είναι συνδεδεμένο" }
    val kw = ChargeTracker.kw()
    val hours = car.timeToFull?.takeIf { car.plugged && it > 0 }?.div(60.0)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 110.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Φόρτιση", fontSize = 30.sp, color = Color.White, modifier = Modifier.weight(1f))
            GlassChip(chipText, if (car.plugged) C.ok else C.muted, dot = true)
        }
        Spacer(Modifier.height(24.dp))
        Box(Modifier.fillMaxWidth().height(250.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(240.dp)) {
                val sw = 16.dp.toPx()
                val inset = sw / 2
                val arcSize = Size(size.width - sw, size.height - sw)
                drawArc(Color(0x24FFFFFF), 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(sw))
                if (pct != null && pct > 0) {
                    val sweep = (360f * pct / 100).toFloat()
                    val f = (pct / 100).toFloat().coerceIn(0.02f, 1f)
                    rotate(-90f) {
                        drawArc(C.acc2.copy(alpha = 0.22f), 0f, sweep, false, Offset(inset, inset), arcSize,
                            style = Stroke(sw * 1.9f, cap = StrokeCap.Round))
                        drawArc(Brush.sweepGradient(0f to C.acc, f to C.acc2, 1f to C.acc2), 0f, sweep, false,
                            Offset(inset, inset), arcSize, style = Stroke(sw, cap = StrokeCap.Round))
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Outlined.Bolt, null, tint = C.acc2, modifier = Modifier.size(30.dp))
                Text(if (pct == null) "—" else "${fmt(pct)}%", fontSize = 56.sp, fontWeight = FontWeight.Medium, color = Color.White)
                Text(statusText, fontSize = 15.sp, color = C.dmuted)
            }
        }
        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box2(Modifier.weight(1f).fillMaxHeight()) {
                Text("Ταχύτητα", fontSize = 14.sp, color = C.dmuted)
                Spacer(Modifier.height(24.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(if (kw == null) "—" else fmt(kw, 1), fontSize = 30.sp, color = Color.White)
                    Text(" kW", fontSize = 18.sp, color = Color.White, modifier = Modifier.padding(bottom = 3.dp))
                }
                Text("κατά τη φόρτιση", fontSize = 13.sp, color = Color(0xFFCFCDDA))
            }
            Box2(Modifier.weight(1f).fillMaxHeight()) {
                Text("Μέχρι πλήρη", fontSize = 14.sp, color = C.dmuted)
                Spacer(Modifier.height(24.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(if (hours == null) "—" else fmt(hours, 1), fontSize = 30.sp, color = Color.White)
                    Text(" h", fontSize = 18.sp, color = Color.White, modifier = Modifier.padding(bottom = 3.dp))
                }
                Text(if (car.plugged) "μέχρι 100%" else "όταν συνδεθεί το καλώδιο", fontSize = 13.sp, color = Color(0xFFCFCDDA))
            }
        }
        Spacer(Modifier.height(12.dp))
        Box2(Modifier.fillMaxWidth()) {
            DRow("Φορτίστηκαν σε αυτή τη συνεδρία", ChargeTracker.sessionKwh()?.let { "${fmt(it, 1)} kWh" } ?: "–")
            DRow("Στη μπαταρία", "${fmt(car.batteryKwh, 1)} / ${fmt(LynkConfig.BATTERY_KWH, 1)} kWh")
            DRow("Ηλεκτρική αυτονομία", "${fmt(car.evRange)} km", last = true)
        }
        Spacer(Modifier.height(14.dp))
        Text("Η ταχύτητα εκτιμάται από την αύξηση της μπαταρίας μεταξύ δύο μετρήσεων — το αυτοκίνητο δεν την αναφέρει άμεσα.",
            fontSize = 13.sp, color = C.dmuted)
    }
}

@Composable
private fun DRow(label: String, value: String, last: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 15.sp, color = C.dmuted, modifier = Modifier.weight(1f))
        Text(value, fontSize = 15.sp, color = Color.White, textAlign = TextAlign.End)
    }
    if (!last) Box(Modifier.fillMaxWidth().height(1.dp).background(C.dline))
}

// ------------------------------------------------------------------ ΧΑΡΤΗΣ

@Composable
fun PlaceScreen(car: Car) {
    val ctx = LocalContext.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())
        .padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 110.dp)) {
        Text("Τοποθεσία", fontSize = 30.sp, color = C.ink)
        Spacer(Modifier.height(16.dp))
        Box2(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RoundIcon(Icons.Outlined.Place)
                Spacer(Modifier.width(12.dp))
                Text(if (car.running) "Σε λειτουργία" else "Σταθμευμένο", fontSize = 17.sp, color = C.ink)
            }
            Spacer(Modifier.height(14.dp))
            Text(car.address ?: "Μη διαθέσιμη διεύθυνση", fontSize = 20.sp, color = C.ink)
            Spacer(Modifier.height(6.dp))
            Text("${fmt(car.lat, 5)}, ${fmt(car.lon, 5)}", fontSize = 14.sp, color = C.muted)
        }
        Spacer(Modifier.height(14.dp))
        if (car.lat != null && car.lon != null) {
            Box(Modifier.glass(RoundedCornerShape(30.dp), strong = true).clickable {
                val uri = Uri.parse("geo:${car.lat},${car.lon}?q=${car.lat},${car.lon}(Lynk%20%26%20Co)")
                runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
            }.padding(horizontal = 22.dp, vertical = 14.dp)) {
                Text("Άνοιγμα στους Χάρτες", color = C.acc2, fontSize = 15.sp)
            }
        }
    }
}

// ------------------------------------------------------------------ ΚΑΤΑΣΤΑΣΗ

private data class Line(val label: String, val text: String, val st: St)

private fun statusLine(label: String, raw: String?): Line {
    val s = judge(raw)
    return Line(label, when (s) { St.MISSING -> "—"; St.GOOD -> "Εντάξει"; else -> Translate.value(raw!!) }, s)
}

@Composable
fun StatusScreen(car: Car, onRaw: () -> Unit, onParams: () -> Unit, onLogout: () -> Unit) {
    val m = "vehicle_record.maintenanceStatus."
    val s = "vehicle_shadow."
    val fluids = listOf(
        statusLine("Υγρό υαλοκαθαριστήρων", car.v(m + "washerFluidLevelStatus")),
        statusLine("Στάθμη λαδιού", car.v(m + "engineOilLevelStatus")),
        statusLine("Πίεση λαδιού", car.v(m + "engineOilPressureStatus")),
        // Το portal της Lynk δείχνει το σωστό όνομα: coolantLevelStatus (κρατάμε και το παλιό ως εφεδρικό)
        statusLine("Ψυκτικό υγρό", car.v(m + "coolantLevelStatus") ?: car.v(m + "engineCoolantLevelStatus")
            ?: car.v(s + "vms.coolantLevelStatus")),
        statusLine("Υγρό φρένων", car.v(m + "brakeFluidLevelStatus")),
    ).filter { it.st != St.MISSING }

    val tyreKeys = listOf("driverFrontTyre", "passengerFrontTyre", "driverRearTyre", "passengerRearTyre")
    val tyres = tyreKeys.mapNotNull { car.v(s + "vrs.vehicleTyresStatus.$it.pressure") }
    val bulbKeys = listOf("leftTurnAny", "rightTurnAny", "lowBeamAny", "lowBeamLeft", "lowBeamRight", "highBeamAny",
        "highBeamLeft", "highBeamRight", "fogFrontAny", "fogRearAny", "stopAny", "positionAny", "dayRunningAny")
    val bulbs = bulbKeys.mapNotNull { car.v(s + "vms.bulbStatus.$it") }
    val bulbJudg = bulbs.map { judge(it) }
    val bulbLine = if (bulbs.isEmpty()) null else Line(
        "Λαμπτήρες (${bulbs.size} έλεγχοι)",
        when {
            bulbJudg.any { it == St.BAD } -> "${bulbJudg.count { it == St.BAD }} προβλήματα"
            bulbJudg.all { it == St.GOOD } -> "Όλα λειτουργούν"
            else -> "${bulbs.size} τιμές"
        },
        when { bulbJudg.any { it == St.BAD } -> St.BAD; bulbJudg.all { it == St.GOOD } -> St.GOOD; else -> St.UNKNOWN })
    val tyreLine = if (tyres.isEmpty()) null else Line("Ελαστικά (${tyres.size})",
        tyres.joinToString(" · ") { fmt(it.toDoubleOrNull(), 1) }, St.UNKNOWN)
    val alarmLine = statusLine("Συναγερμός", car.v(s + "vls.alarmStatusData")).takeIf { it.st != St.MISSING }
    val airbagLine = statusLine("Αερόσακοι", car.v(s + "vrs.airbagStatus.srsStatus")).takeIf { it.st != St.MISSING }
    val safety = listOfNotNull(tyreLine, bulbLine, alarmLine, airbagLine)

    val doorKeys = listOf("doorOpenStatusDriver", "doorOpenStatusPassenger", "doorOpenStatusDriverRear",
        "doorOpenStatusPassengerRear", "trunkOpenStatus", "engineHoodStatus", "windowStatusDriver",
        "windowStatusPassenger", "windowStatusDriverRear", "windowStatusPassengerRear", "sunroofOpenStatus")
    val doorStates = doorKeys.mapNotNull { car.v(s + "vls.$it") }.map { openState(it) }
    val openCount = doorStates.count { it == true }
    val doorsText = when {
        doorStates.isEmpty() -> "—"
        openCount > 0 -> "$openCount ανοιχτά"
        doorStates.all { it == false } -> "Όλα κλειστά"
        else -> "${doorStates.size} τιμές"
    }

    val checks = fluids + listOfNotNull(bulbLine, alarmLine, airbagLine)
    val bad = checks.count { it.st == St.BAD }
    val good = checks.count { it.st == St.GOOD }
    val summary = when {
        checks.isEmpty() -> ""
        bad > 0 -> "$bad προειδοποιήσεις από ${checks.size} ελέγχους."
        good == checks.size -> "Όλοι οι ${checks.size} έλεγχοι είναι εντάξει."
        else -> "$good από ${checks.size} έλεγχοι εντάξει."
    }

    val days = car.v(m + "daysToService")?.toDoubleOrNull()
    val dist = car.v(m + "distanceToService")?.toDoubleOrNull()
    val hrs = car.v(m + "engineHoursToService")?.toDoubleOrNull()
    val warn = judge(car.v(m + "serviceWarningStatus"))

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())
        .padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 110.dp)) {
        Text("Κατάσταση", fontSize = 30.sp, color = C.ink)
        if (summary.isNotEmpty()) Text(summary, fontSize = 14.sp, color = C.muted)
        Spacer(Modifier.height(14.dp))

        Box2(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth()) {
                Text("Μέχρι το σέρβις", fontSize = 16.sp, color = Color.White, modifier = Modifier.weight(1f))
                Text(when (warn) { St.GOOD -> "χωρίς προειδοποιήσεις"; St.BAD -> "προειδοποίηση"; else -> "" },
                    fontSize = 12.sp, color = Color(0xFFD0CEDA))
            }
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(fmt(days), fontSize = 54.sp, fontWeight = FontWeight.Light, color = Color.White)
                Text(" ημέρες", fontSize = 18.sp, color = Color.White, modifier = Modifier.padding(bottom = 10.dp))
            }
            Text("${fmt(dist)} km · ${fmt(hrs)} ώρες κινητήρα", fontSize = 14.sp, color = Color(0xFFD0CEDA))
        }
        Spacer(Modifier.height(12.dp))

        if (fluids.isNotEmpty() || car.v(m + "engineCoolantTemperature") != null) {
            Box2(Modifier.fillMaxWidth()) {
                Section("ΥΓΡΑ ΚΑΙ ΚΙΝΗΤΗΡΑΣ")
                fluids.forEach { LRow(it.label, it.text, it.st) }
                car.v(m + "engineCoolantTemperature")?.toDoubleOrNull()?.let {
                    LRow("Θερμοκρασία ψυκτικού", "${fmt(it)} °C", St.UNKNOWN)
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        Box2(Modifier.fillMaxWidth()) {
            Section("ΕΛΑΣΤΙΚΑ, ΦΩΤΑ, ΑΣΦΑΛΕΙΑ")
            safety.forEach { LRow(it.label, it.text, it.st) }
            car.volt12?.let { LRow("Μπαταρία 12 V", "≈ ${fmt(it, 1)} V", St.UNKNOWN) }
        }
        Spacer(Modifier.height(12.dp))
        Box2(Modifier.fillMaxWidth()) {
            Section("ΠΟΡΤΕΣ ΚΑΙ ΠΑΡΑΘΥΡΑ")
            LRow(doorsText, "${doorStates.size} έλεγχοι",
                if (openCount > 0) St.BAD else if (doorStates.isNotEmpty() && doorStates.all { it == false }) St.GOOD else St.UNKNOWN)
            listOf(
                Triple("Πόρτα οδηγού", car.doorFL, "Ανοιχτή"), Triple("Πίσω πόρτα οδηγού", car.doorRL, "Ανοιχτή"),
                Triple("Πόρτα συνοδηγού", car.doorFR, "Ανοιχτή"), Triple("Πίσω πόρτα συνοδηγού", car.doorRR, "Ανοιχτή"),
                Triple("Παράθυρο οδηγού", car.winFL, "Ανοιχτό"), Triple("Πίσω παράθυρο οδηγού", car.winRL, "Ανοιχτό"),
                Triple("Παράθυρο συνοδηγού", car.winFR, "Ανοιχτό"), Triple("Πίσω παράθυρο συνοδηγού", car.winRR, "Ανοιχτό"),
                Triple("Πορτμπαγκάζ", car.trunkOpen, "Ανοιχτό"), Triple("Ηλιοροφή", car.sunroofOpen, "Ανοιχτή"),
            ).forEach { (label, st, openWord) ->
                if (st != null) LRow(label, if (st) openWord else if (openWord.endsWith("ή")) "Κλειστή" else "Κλειστό",
                    if (st) St.BAD else St.GOOD)
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("Δεδομένα οχήματος ${utcText(car.carReportAt)}" + (ageText(car.carReportAt)?.let { " ($it)" } ?: ""),
            fontSize = 13.sp, color = C.muted)
        Spacer(Modifier.height(18.dp))
        val vctx = LocalContext.current
        val ver = remember { runCatching { vctx.packageManager.getPackageInfo(vctx.packageName, 0).versionName }.getOrNull() ?: "?" }
        Text("Lynk&Co 01 · έκδοση $ver", fontSize = 12.sp, color = C.muted)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.clickable { onParams() }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.BatteryChargingFull, null, tint = C.ink, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp)); Text("Παράμετροι διαγνωστικών (αρχείο JSON)", fontSize = 15.sp, color = C.ink)
        }
        Row(Modifier.clickable { onRaw() }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.DataObject, null, tint = C.ink, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp)); Text("Ωμά δεδομένα API", fontSize = 15.sp, color = C.ink)
        }
        Row(Modifier.clickable { onLogout() }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Logout, null, tint = C.ink, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp)); Text("Αποσύνδεση", fontSize = 15.sp, color = C.ink)
        }
    }
}

@Composable
private fun Section(t: String) {
    Text(t, fontSize = 12.sp, color = C.muted, letterSpacing = 0.8.sp, modifier = Modifier.padding(bottom = 6.dp))
}

@Composable
private fun LRow(label: String, value: String, st: St) {
    val col = when (st) { St.GOOD -> C.ok; St.BAD -> C.bad; else -> C.ink }
    Row(Modifier.fillMaxWidth().padding(vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 15.sp, color = C.ink, modifier = Modifier.weight(1f))
        Text(value, fontSize = 15.sp, color = col, textAlign = TextAlign.End)
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(C.line))
}
