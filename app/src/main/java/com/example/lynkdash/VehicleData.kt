package com.example.lynkdash

import org.json.JSONArray
import org.json.JSONObject

/** Επίπεδος χάρτης "path -> τιμή", π.χ. "battery.level" -> "76". */
typealias Flat = Map<String, String>

fun flatten(json: JSONObject, prefix: String = "", out: MutableMap<String, String> = linkedMapOf()): Flat {
    for (k in json.keys()) {
        val key = if (prefix.isEmpty()) k else "$prefix.$k"
        when (val v = json.get(k)) {
            is JSONObject -> flatten(v, key, out)
            is JSONArray -> for (i in 0 until v.length()) {
                val item = v.get(i)
                if (item is JSONObject) flatten(item, "$key.$i", out) else out["$key.$i"] = item.toString()
            }
            JSONObject.NULL -> out[key] = "—"
            else -> out[key] = v.toString()
        }
    }
    return out
}

/**
 * Ορισμός ενός "πλακιδίου". Το `keys` είναι λίστα πιθανών paths στο JSON
 * (το πρώτο που υπάρχει κερδίζει). Paths από τα sensors του Hass-Lynk-Co.
 * `defaultVisible=false`: υπάρχει αλλά ξεκινά κρυφό (το ενεργοποιείς από το ✏️).
 */
data class TileDef(
    val id: String,
    val title: String,
    val keys: List<String>,
    val unit: String = "",
    val defaultVisible: Boolean = true,
)

object Tiles {
    private const val R = "vehicle_record."
    private const val S = "vehicle_shadow."
    val all = listOf(
        TileDef("battery", "Μπαταρία (EV)", listOf(R + "electricStatus.chargeLevel"), "%"),
        TileDef("ev_range", "Αυτονομία EV", listOf(R + "electricStatus.distanceToEmptyOnBatteryOnly"), "km"),
        TileDef("fuel", "Καύσιμο", listOf(R + "fuel.level"), "L"),
        TileDef("fuel_range", "Αυτονομία βενζίνης", listOf(R + "fuel.distanceToEmpty"), "km"),
        TileDef("odometer", "Χιλιόμετρα", listOf(R + "odometer.odometerKm"), "km"),
        TileDef("charger_conn", "Φις φόρτισης", listOf(S + "evs.chargerStatusData.chargerConnectionStatus")),
        TileDef("charge_state", "Κατάσταση φόρτισης", listOf(S + "evs.chargerStatusData.chargerState")),
        TileDef("time_to_full", "Χρόνος ως πλήρη", listOf(R + "electricStatus.timeToFullyCharged"), "min"),
        TileDef("locked", "Κλείδωμα", listOf(S + "vls.doorLocksStatus")),
        TileDef("engine", "Κινητήρας", listOf(S + "bvs.engineStatus")),
        TileDef("preclimate", "Pre-climate", listOf(R + "climate.preClimateActive")),
        TileDef("inside_temp", "Θερμ. εσωτερική", listOf(R + "climate.interiorTemp.temp"), "°C"),
        TileDef("outside_temp", "Θερμ. εξωτερική", listOf(R + "climate.exteriorTemp.temp"), "°C"),
        TileDef("speed", "Ταχύτητα", listOf(R + "speed.speed")),
        TileDef("address", "Τοποθεσία", listOf("vehicle_address")),
        TileDef("updated", "Τελευταία ενημέρωση", listOf(R + "updatedAt")),
        TileDef("battery12", "Μπαταρία 12V", listOf(R + "battery.chargeLevel"), "%", false),
        TileDef("health12", "Υγεία μπαταρίας 12V", listOf(R + "battery.health"), "", false),
        TileDef("volt12", "Τάση 12V", listOf(R + "battery.voltage"), "V", false),
        TileDef("consumption", "Μέση κατανάλωση", listOf(R + "fuel.averageConsumption"), "L/100km", false),
        TileDef("door_fl", "Πόρτα οδηγού (ανοιχτή)", listOf(S + "vls.doorOpenStatusDriver"), "", false),
        TileDef("door_fr", "Πόρτα συνοδηγού (ανοιχτή)", listOf(S + "vls.doorOpenStatusPassenger"), "", false),
        TileDef("door_rl", "Πίσω πόρτα οδηγού (ανοιχτή)", listOf(S + "vls.doorOpenStatusDriverRear"), "", false),
        TileDef("door_rr", "Πίσω πόρτα συνοδηγού (ανοιχτή)", listOf(S + "vls.doorOpenStatusPassengerRear"), "", false),
        TileDef("trunk", "Πορτμπαγκάζ", listOf(S + "vls.trunkOpenStatus"), "", false),
        TileDef("hood", "Καπό", listOf(S + "vls.engineHoodStatus"), "", false),
        TileDef("win_fl", "Παράθυρο οδηγού", listOf(S + "vls.windowStatusDriver"), "", false),
        TileDef("win_fr", "Παράθυρο συνοδηγού", listOf(S + "vls.windowStatusPassenger"), "", false),
        TileDef("sunroof", "Ηλιοροφή", listOf(S + "vls.sunroofOpenStatus"), "", false),
        TileDef("tank_flap", "Τάπα καυσίμου", listOf(S + "vls.tankFlapStatus"), "", false),
        TileDef("lat", "Γεωγρ. πλάτος", listOf(R + "position.latitude"), "", false),
        TileDef("lon", "Γεωγρ. μήκος", listOf(R + "position.longitude"), "", false),
    )
    fun byId(id: String) = all.firstOrNull { it.id == id }
}

fun TileDef.valueFrom(data: Flat): String {
    val hit = keys.firstNotNullOfOrNull { data[it] } ?: return "—"
    val shown = Translate.value(hit)
    return if (unit.isEmpty()) shown else "$shown $unit"
}
