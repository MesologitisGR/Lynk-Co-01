package com.example.lynkdash

import java.util.Locale

private const val R = "vehicle_record."
private const val S = "vehicle_shadow."
val EL: Locale = Locale("el", "GR")

fun fmt(v: Double?, dec: Int = 0): String =
    if (v == null) "—" else String.format(EL, "%,.${dec}f", v)

enum class St { GOOD, BAD, UNKNOWN, MISSING }

/** Εκτίμηση "εντάξει / πρόβλημα" από μια τιμή κατάστασης του API (οι ακριβείς τιμές δεν είναι επιβεβαιωμένες). */
fun judge(v: String?): St {
    if (v == null) return St.MISSING
    val u = v.trim().uppercase()
    if (u in setOf("OK", "NORMAL", "NONE", "FALSE", "0", "INACTIVE") ||
        u.endsWith("_OK") || u.startsWith("NO_") || u.startsWith("NOT_") || "NORMAL" in u
    ) return St.GOOD
    if (listOf("FAIL", "ERR", "FAULT", "WARN", "LOW", "CRIT", "DEFECT", "BROKEN", "TRIGGER", "ACTIVE").any { it in u })
        return St.BAD
    return St.UNKNOWN
}

/** true = ανοιχτό, false = κλειστό, null = άγνωστο */
fun openState(v: String?): Boolean? {
    if (v == null) return null
    val u = v.trim().uppercase()
    return when {
        "CLOSE" in u || "NOT_OPEN" in u || u == "FALSE" || u == "0" -> false
        "OPEN" in u || "AJAR" in u || u == "TRUE" || u == "1" -> true
        else -> null
    }
}

/** Τυποποιημένη προβολή των δεδομένων οχήματος. */
class Car(val d: Flat) {
    fun v(k: String): String? = d[k]?.takeIf { it != "—" }
    private fun n(k: String) = v(k)?.toDoubleOrNull()

    val batteryPct = n(R + "electricStatus.chargeLevel")
    val evRange = n(R + "electricStatus.distanceToEmptyOnBatteryOnly")
    val timeToFull = n(R + "electricStatus.timeToFullyCharged")
    val fuelL = n(R + "fuel.level")
    val fuelRange = n(R + "fuel.distanceToEmpty")
    val consumption = n(R + "fuel.averageConsumption")
    val odometer = n(R + "odometer.odometerKm")
    val inside = n(R + "climate.interiorTemp.temp")
    val outside = n(R + "climate.exteriorTemp.temp")
    val volt12 = n(R + "battery.voltage")
    val lat = n(R + "position.latitude")
    val lon = n(R + "position.longitude")
    val address = v("vehicle_address")
    val updatedAt = v(R + "updatedAt")
    /** Πότε έστειλε τελευταία φορά δεδομένα το ίδιο το αυτοκίνητο (όχι πότε τα διάβασε το cloud). */
    val carReportAt: String?
        get() = v(R + "electricStatus.vehicleUpdatedAt") ?: v(R + "fuel.vehicleUpdatedAt")
            ?: v(R + "odometer.vehicleUpdatedAt") ?: updatedAt
    val connection = v(S + "evs.chargerStatusData.chargerConnectionStatus")
    val chargeState = v(S + "evs.chargerStatusData.chargerState")
    private val lockStr = v(S + "vls.doorLocksStatus")
    private val engineStr = v(S + "bvs.engineStatus")

    val totalRange: Double?
        get() = if (evRange == null && fuelRange == null) null else (evRange ?: 0.0) + (fuelRange ?: 0.0)
    val fuelPct: Double?
        get() = fuelL?.let { (it / LynkConfig.TANK_LITERS * 100).coerceIn(0.0, 100.0) }
    val batteryKwh: Double?
        get() = batteryPct?.let { it / 100 * LynkConfig.BATTERY_KWH }
    val locked: Boolean?
        get() = lockStr?.uppercase()?.let { when { "UNLOCK" in it -> false; "LOCK" in it -> true; else -> null } }
    /** Πόρτες/παράθυρα ανά θέση. Οδηγός = αριστερά (τιμόνι αριστερά), συνοδηγός = δεξιά. true = ανοιχτό, null = άγνωστο. */
    private fun vls(k: String) = openState(v(S + "vls." + k))
    val doorFL = vls("doorOpenStatusDriver")
    val doorFR = vls("doorOpenStatusPassenger")
    val doorRL = vls("doorOpenStatusDriverRear")
    val doorRR = vls("doorOpenStatusPassengerRear")
    val winFL = vls("windowStatusDriver")
    val winFR = vls("windowStatusPassenger")
    val winRL = vls("windowStatusDriverRear")
    val winRR = vls("windowStatusPassengerRear")
    val trunkOpen = vls("trunkOpenStatus")
    val sunroofOpen = vls("sunroofOpenStatus")
    val hasOpenState: Boolean
        get() = listOf(doorFL, doorFR, doorRL, doorRR, winFL, winFR, winRL, winRR, trunkOpen, sunroofOpen).any { it != null }
    val openCount: Int
        get() = listOf(doorFL, doorFR, doorRL, doorRR, winFL, winFR, winRL, winRR, trunkOpen, sunroofOpen).count { it == true }

    /** Πίεση ελαστικού σε bar. Η μονάδα του API δεν είναι επιβεβαιωμένη: εκτιμάται από το μέγεθος της τιμής. */
    private fun tyreBar(key: String): Double? = n(S + "vrs.vehicleTyresStatus.$key.pressure")?.let {
        when {
            it >= 100 -> it / 100          // kPa
            it >= 20 -> it * 0.0689476     // psi
            else -> it                     // bar
        }
    }
    val tyreFL = tyreBar("driverFrontTyre")
    val tyreFR = tyreBar("passengerFrontTyre")
    val tyreRL = tyreBar("driverRearTyre")
    val tyreRR = tyreBar("passengerRearTyre")

    val running: Boolean
        get() = engineStr?.uppercase()?.let { it == "TRUE" || it == "ON" || it == "1" || ("RUNNING" in it && "NOT" !in it) } ?: false
    val plugged: Boolean
        get() = connection?.let { !it.endsWith("DISCONNECTED") && !it.endsWith("UNSPECIFIED") } ?: false
    val charging: Boolean
        get() = chargeState?.endsWith("CHARGN") ?: false
}

/** "2026-12-05T20:07:11Z" -> "2026-12-05 20:07 UTC" */
fun utcText(iso: String?): String =
    if (iso == null) "—" else iso.replace('T', ' ').take(16) + " UTC"

/** Εκτίμηση ισχύος φόρτισης από την αύξηση του % μεταξύ μετρήσεων (το αυτοκίνητο δεν τη δίνει). */
object ChargeTracker {
    private val pts = ArrayDeque<Pair<Long, Double>>()
    private var startPct: Double? = null

    fun update(car: Car) {
        val pct = car.batteryPct
        if (!car.charging || pct == null) { pts.clear(); startPct = null; return }
        if (startPct == null) startPct = pct
        val now = System.currentTimeMillis()
        pts.addLast(now to pct)
        while (pts.isNotEmpty() && now - pts.first().first > 30 * 60_000L) pts.removeFirst()
    }

    fun kw(): Double? {
        val first = pts.firstOrNull() ?: return null
        val last = pts.lastOrNull() ?: return null
        val hours = (last.first - first.first) / 3_600_000.0
        if (hours < 5 / 60.0 || last.second <= first.second) return null
        return (last.second - first.second) / 100 * LynkConfig.BATTERY_KWH / hours
    }

    fun sessionKwh(): Double? {
        val s = startPct ?: return null
        val last = pts.lastOrNull()?.second ?: return null
        return ((last - s) / 100 * LynkConfig.BATTERY_KWH).coerceAtLeast(0.0)
    }
}

fun parseInstant(s: String?): java.time.Instant? = s?.let {
    runCatching { java.time.Instant.parse(it) }.getOrNull()
        ?: runCatching { java.time.OffsetDateTime.parse(it).toInstant() }.getOrNull()
        ?: runCatching { java.time.LocalDateTime.parse(it).toInstant(java.time.ZoneOffset.UTC) }.getOrNull()
}

fun ageMinutes(iso: String?): Long? =
    parseInstant(iso)?.let { java.time.Duration.between(it, java.time.Instant.now()).toMinutes().coerceAtLeast(0) }

fun ageText(iso: String?): String? = ageMinutes(iso)?.let { m ->
    when {
        m < 1 -> "μόλις τώρα"
        m < 60 -> "πριν $m λεπτά"
        m < 48 * 60 -> "πριν ${m / 60} ώρες"
        else -> "πριν ${m / 1440} ημέρες"
    }
}
