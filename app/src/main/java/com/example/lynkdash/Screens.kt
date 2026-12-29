package com.example.lynkdash

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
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

/** Πλωτή κάτω μπάρα: η επιλεγμένη καρτέλα φαίνεται ως λευκό "χάπι" με ετικέτα. */
@Composable
fun NavBar(sel: Tab, dark: Boolean, onSel: (Tab) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp)
            .clip(RoundedCornerShape(36.dp))
            .background(if (dark) Color(0xFF23232C) else C.dark)
            .padding(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Tab.values().forEach { t ->
            val on = t == sel
            Row(
                Modifier.clip(RoundedCornerShape(30.dp))
                    .background(if (on) Color.White else Color.Transparent)
                    .clickable { onSel(t) }
                    .padding(horizontal = if (on) 16.dp else 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(t.icon, t.label, tint = if (on) C.ink else Color.White, modifier = Modifier.size(22.dp))
                if (on) {
                    Spacer(Modifier.width(8.dp))
                    Text(t.label, color = C.ink, fontSize = 15.sp, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun Box2(modifier: Modifier = Modifier, bg: Color = C.card, pad: Dp = 18.dp,
                 content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.clip(RoundedCornerShape(28.dp)).background(bg).padding(pad), content = content)
}

@Composable
private fun RoundIcon(icon: ImageVector, bg: Color, tint: Color, size: Dp = 44.dp) {
    Box(Modifier.size(size).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(size * 0.5f))
    }
}

// ------------------------------------------------------------------ ΑΡΧΙΚΗ

@Composable
fun HomeScreen(car: Car, lastFetch: Long, onRefresh: () -> Unit) {
    val sub = (if (car.running) "Σε λειτουργία" else "Σταθμευμένο") +
        (car.address?.let { " · $it" } ?: "")
    Column(
        Modifier.fillMaxSize().background(C.bg).verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 110.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RoundIcon(Icons.Outlined.DirectionsCar, C.dark, Color.White, 48.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Lynk & Co 01", fontSize = 20.sp, color = C.ink)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(C.dot))
                    Spacer(Modifier.width(6.dp))
                    Text(sub, fontSize = 13.sp, color = C.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (LynkConfig.USE_DEMO) Text("DEMO δεδομένα", fontSize = 11.sp, color = C.bad)
            }
            Box(Modifier.size(48.dp).clip(CircleShape).background(C.card).clickable { onRefresh() },
                contentAlignment = Alignment.Center) { Icon(Icons.Outlined.Refresh, "Ανανέωση", tint = C.ink) }
        }
        val age = ageText(car.carReportAt)
        val stale = (ageMinutes(car.carReportAt) ?: 0) > 360
        val checked = if (lastFetch > 0) java.text.SimpleDateFormat("HH:mm", EL).format(java.util.Date(lastFetch)) else "—"
        Spacer(Modifier.height(10.dp))
        Text("Αναφορά αυτοκινήτου: ${age ?: "—"} · έλεγχος cloud $checked",
            fontSize = 12.sp, color = if (stale) C.bad else C.muted)
        if (stale) Text("Το cloud δείχνει την τελευταία αναφορά του αυτοκινήτου, όχι ζωντανά δεδομένα.",
            fontSize = 12.sp, color = C.bad)
        Spacer(Modifier.height(22.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text("Συνολική αυτονομία", fontSize = 14.sp, color = C.muted)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(fmt(car.totalRange), fontSize = 64.sp, fontWeight = FontWeight.Light, color = C.ink)
                    Text(" km", fontSize = 22.sp, color = C.muted, modifier = Modifier.padding(bottom = 14.dp))
                }
            }
            val lk = car.locked
            if (lk != null) {
                Row(Modifier.clip(RoundedCornerShape(20.dp)).background(C.card).padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (lk) Icons.Outlined.Lock else Icons.Outlined.LockOpen, null, tint = C.ink, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (lk) "Κλειδωμένο" else "Ξεκλείδωτο", fontSize = 14.sp, color = C.ink)
                }
            }
        }
        // Φωτογραφία οχήματος: πάτα για να διαλέξεις άλλη
        val ctx = LocalContext.current
        var img by remember { mutableStateOf(CarImage.load(ctx)) }
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null && CarImage.save(ctx, uri)) img = CarImage.load(ctx)
        }
        Box(Modifier.fillMaxWidth().height(190.dp).clickable { picker.launch("image/*") },
            contentAlignment = Alignment.Center) {
            val bmp = img
            if (bmp != null) {
                Image(bmp, "Φωτογραφία οχήματος", contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp)))
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Outlined.DirectionsCar, null, tint = C.ink.copy(alpha = 0.85f), modifier = Modifier.size(120.dp))
                    Text("Πάτα για να βάλεις φωτογραφία του αυτοκινήτου", fontSize = 12.sp, color = C.muted)
                }
            }
        }
        Spacer(Modifier.height(8.dp))

        // Μπαταρία
        Box2(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RoundIcon(Icons.Outlined.Bolt, C.bg, C.ink)
                Spacer(Modifier.width(12.dp))
                Text("Μπαταρία", fontSize = 17.sp, color = C.ink)
                Text((if (car.plugged) "συνδεδεμένο" else "δεν είναι συνδεδεμένο") + " · ${fmt(LynkConfig.BATTERY_KWH, 1)} kWh",
                    fontSize = 12.sp, color = C.muted, textAlign = TextAlign.End, modifier = Modifier.weight(1f).padding(start = 8.dp))
            }
            Spacer(Modifier.height(16.dp))
            val pct = car.batteryPct ?: 0.0
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(6) { i ->
                        val fill = ((pct / 100 * 6) - i).coerceIn(0.0, 1.0).toFloat()
                        Box(Modifier.weight(1f).height(52.dp).clip(RoundedCornerShape(10.dp)).background(C.line)) {
                            Box(Modifier.fillMaxHeight().fillMaxWidth(fill).background(C.dark))
                        }
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(horizontalAlignment = Alignment.Start) {
                    Text(if (car.batteryPct == null) "—" else "${fmt(pct)}%", fontSize = 34.sp, color = C.ink)
                    Text("${fmt(car.evRange)} km ηλεκτρικά", fontSize = 13.sp, color = C.muted)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        // Καύσιμο + Κατανάλωση
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box2(Modifier.weight(1f).fillMaxHeight()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RoundIcon(Icons.Outlined.LocalGasStation, C.bg, C.ink, 40.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("Καύσιμο", fontSize = 17.sp, color = C.ink)
                }
                Spacer(Modifier.height(24.dp))
                Text(if (car.fuelPct == null) "—" else "${fmt(car.fuelPct)}%", fontSize = 34.sp, color = C.ink)
                Text("${fmt(car.fuelRange)} km · ${fmt(car.fuelL, 1)} L", fontSize = 13.sp, color = C.muted)
            }
            Box2(Modifier.weight(1f).fillMaxHeight(), bg = C.dark) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RoundIcon(Icons.Outlined.Speed, Color.White, C.ink, 40.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("Κατανάλωση", fontSize = 17.sp, color = Color.White, maxLines = 1)
                }
                Spacer(Modifier.height(24.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(fmt(car.consumption, 1), fontSize = 34.sp, color = Color.White)
                    Text(" L/100", fontSize = 14.sp, color = Color.White, modifier = Modifier.padding(bottom = 6.dp))
                }
                Text("μέσος όρος", fontSize = 13.sp, color = Color(0xFFD0CEDA))
            }
        }
        Spacer(Modifier.height(12.dp))
        // Μέσα / Έξω / Χιλιόμετρα
        Box2(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Stat("Μέσα", if (car.inside == null) "—" else "${fmt(car.inside)}°")
                Stat("Έξω", if (car.outside == null) "—" else "${fmt(car.outside)}°")
                Stat("Χιλιόμετρα", fmt(car.odometer))
            }
        }
    }
}

@Composable
private fun Stat(label: String, value: String) {
    Column {
        Text(label, fontSize = 13.sp, color = C.muted)
        Text(value, fontSize = 26.sp, color = C.ink)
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
        Modifier.fillMaxSize().background(C.dbg).verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 110.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Φόρτιση", fontSize = 30.sp, color = Color.White, modifier = Modifier.weight(1f))
            Row(Modifier.clip(RoundedCornerShape(20.dp)).background(C.dcard).padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(9.dp).clip(CircleShape).background(if (car.plugged) C.dot else Color(0xFF8A8895)))
                Spacer(Modifier.width(8.dp))
                Text(chipText, fontSize = 13.sp, color = Color.White)
            }
        }
        Spacer(Modifier.height(24.dp))
        Box(Modifier.fillMaxWidth().height(250.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(240.dp)) {
                val sw = 16.dp.toPx()
                val inset = sw / 2
                val arcSize = Size(size.width - sw, size.height - sw)
                drawArc(C.dline, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(sw))
                if (pct != null) drawArc(Color.White, -90f, (360f * pct / 100).toFloat(), false,
                    Offset(inset, inset), arcSize, style = Stroke(sw, cap = StrokeCap.Round))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Outlined.Bolt, null, tint = C.dmuted, modifier = Modifier.size(30.dp))
                Text(if (pct == null) "—" else "${fmt(pct)}%", fontSize = 56.sp, fontWeight = FontWeight.Medium, color = Color.White)
                Text(statusText, fontSize = 15.sp, color = C.dmuted)
            }
        }
        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box2(Modifier.weight(1f).fillMaxHeight(), bg = C.dcard) {
                Text("Ταχύτητα", fontSize = 14.sp, color = C.dmuted)
                Spacer(Modifier.height(24.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(if (kw == null) "—" else fmt(kw, 1), fontSize = 30.sp, color = Color.White)
                    Text(" kW", fontSize = 18.sp, color = Color.White, modifier = Modifier.padding(bottom = 3.dp))
                }
                Text("κατά τη φόρτιση", fontSize = 13.sp, color = Color(0xFFCFCDDA))
            }
            Box2(Modifier.weight(1f).fillMaxHeight(), bg = C.dcard) {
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
        Box2(Modifier.fillMaxWidth(), bg = C.dcard) {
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
    Column(Modifier.fillMaxSize().background(C.bg).verticalScroll(rememberScrollState())
        .padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 110.dp)) {
        Text("Τοποθεσία", fontSize = 30.sp, color = C.ink)
        Spacer(Modifier.height(16.dp))
        Box2(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RoundIcon(Icons.Outlined.Place, C.bg, C.ink)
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
            Box(Modifier.clip(RoundedCornerShape(30.dp)).background(C.dark).clickable {
                val uri = Uri.parse("geo:${car.lat},${car.lon}?q=${car.lat},${car.lon}(Lynk%20%26%20Co)")
                runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
            }.padding(horizontal = 22.dp, vertical = 14.dp)) {
                Text("Άνοιγμα στους Χάρτες", color = Color.White, fontSize = 15.sp)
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
fun StatusScreen(car: Car, onRaw: () -> Unit, onLogout: () -> Unit) {
    val m = "vehicle_record.maintenanceStatus."
    val s = "vehicle_shadow."
    val fluids = listOf(
        statusLine("Υγρό υαλοκαθαριστήρων", car.v(m + "washerFluidLevelStatus")),
        statusLine("Στάθμη λαδιού", car.v(m + "engineOilLevelStatus")),
        statusLine("Πίεση λαδιού", car.v(m + "engineOilPressureStatus")),
        // Εικασία ονομάτων πεδίων: κρύβονται αν δεν υπάρχουν στο API
        statusLine("Ψυκτικό υγρό", car.v(m + "engineCoolantLevelStatus")),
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

    Column(Modifier.fillMaxSize().background(C.bg).verticalScroll(rememberScrollState())
        .padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 110.dp)) {
        Text("Κατάσταση", fontSize = 30.sp, color = C.ink)
        if (summary.isNotEmpty()) Text(summary, fontSize = 14.sp, color = C.muted)
        Spacer(Modifier.height(14.dp))

        Box2(Modifier.fillMaxWidth(), bg = C.dark) {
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
        }
        Spacer(Modifier.height(16.dp))
        Text("Δεδομένα οχήματος ${utcText(car.carReportAt)}" + (ageText(car.carReportAt)?.let { " ($it)" } ?: ""),
            fontSize = 13.sp, color = C.muted)
        Spacer(Modifier.height(18.dp))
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
