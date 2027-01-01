package com.example.lynkdash

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

// ---------------------------------------------------------------- ΜΟΝΤΕΛΟ

class ParamPoint(val ts: String, val value: String)

class Param(val ecu: String, val desc: String, val points: List<ParamPoint>) {
    val last: ParamPoint get() = points.last()
    /** Ο πρώτος αριθμός μέσα στην τελευταία τιμή (π.χ. "96 %" -> 96.0). */
    fun num(): Double? = Regex("-?\\d+(\\.\\d+)?").find(last.value)?.value?.toDoubleOrNull()
}

class ParamData(val params: List<Param>, val snapshots: Int, val firstTs: String, val lastTs: String) {
    private val index = params.associateBy { it.ecu.lowercase() + "|" + it.desc.lowercase() }
    fun find(ecu: String, desc: String): Param? = index[ecu.lowercase() + "|" + desc.lowercase()]
    fun ecus(): List<String> = params.map { it.ecu }.distinct().sorted()
}

/** Διαβάζει το JSON που εξάγεται από το Lynk & Co Data Portal (Diagnostics → Parameters). */
object ParamStore {
    private const val FILE = "parameters.json"

    fun parse(text: String): ParamData {
        val root = JSONObject(text)
        val obj = root.optJSONObject("parameters")
            ?: throw IllegalArgumentException("Το αρχείο δεν έχει πεδίο \"parameters\". Είναι το αρχείο Parameters από το portal;")
        val map = LinkedHashMap<String, MutableList<ParamPoint>>()
        val meta = HashMap<String, Pair<String, String>>()
        val stamps = obj.keys().asSequence().toList().sorted()
        for (ts in stamps) {
            val arr = obj.optJSONArray(ts) ?: continue
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val ecu = o.optString("ecuName")
                val desc = o.optString("description")
                val key = ecu + "\u0000" + desc
                meta[key] = ecu to desc
                map.getOrPut(key) { ArrayList() }.add(ParamPoint(ts, o.optString("value")))
            }
        }
        if (map.isEmpty()) throw IllegalArgumentException("Το αρχείο δεν περιέχει παραμέτρους.")
        val list = map.map { (k, pts) -> Param(meta[k]!!.first, meta[k]!!.second, pts) }
        return ParamData(list, stamps.size, stamps.first(), stamps.last())
    }

    fun save(ctx: Context, text: String) = File(ctx.filesDir, FILE).writeText(text)

    fun load(ctx: Context): ParamData? = try {
        val f = File(ctx.filesDir, FILE)
        if (f.exists()) parse(f.readText()) else null
    } catch (e: Exception) { null }

    fun clear(ctx: Context) { File(ctx.filesDir, FILE).delete() }
}

/** "2025-12-08T10:35:25.844Z" -> "08/12/2025" */
private fun day(ts: String): String {
    val p = ts.take(10).split("-")
    return if (p.size == 3) "${p[2]}/${p[1]}/${p[0]}" else ts
}

// ---------------------------------------------------------------- ΟΘΟΝΗ

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParamsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var data by remember { mutableStateOf<ParamData?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var q by remember { mutableStateOf("") }
    var ecu by remember { mutableStateOf<String?>(null) }
    var showCluster by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        data = withContext(Dispatchers.IO) { ParamStore.load(ctx) }
        loading = false
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        loading = true; error = null
        scope.launch {
            try {
                val parsed = withContext(Dispatchers.IO) {
                    val text = ctx.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                        ?: throw IllegalArgumentException("Δεν ήταν δυνατή η ανάγνωση του αρχείου.")
                    val d = ParamStore.parse(text)
                    ParamStore.save(ctx, text)
                    d
                }
                data = parsed; q = ""; ecu = null
            } catch (e: Exception) {
                error = "Αποτυχία εισαγωγής: " + (e.message ?: e.javaClass.simpleName)
            }
            loading = false
        }
    }
    val pick = { picker.launch(arrayOf("application/json", "text/plain", "*/*")) }

    Scaffold(
        containerColor = Color.Transparent, contentColor = Color.White,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                title = { Text("Παράμετροι διαγνωστικών") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Πίσω") } },
                actions = {
                    IconButton(onClick = pick) { Icon(Icons.Default.UploadFile, "Εισαγωγή αρχείου") }
                    if (data != null) IconButton(onClick = { ParamStore.clear(ctx); data = null }) {
                        Icon(Icons.Default.Delete, "Διαγραφή δεδομένων")
                    }
                },
            )
        },
    ) { pad ->
        val d = data
        Box(Modifier.padding(pad).fillMaxSize()) {
            when {
                loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                d == null -> EmptyParams(error, pick)
                else -> {
                    val rows = remember(d, q, ecu, showCluster) {
                        val t = q.trim()
                        d.params.filter { p ->
                            (ecu == null || p.ecu == ecu) &&
                                (showCluster || t.isNotEmpty() || !p.desc.contains("_CLUSTER_")) &&
                                (t.isEmpty() || p.desc.contains(t, true) || p.last.value.contains(t, true) || p.ecu.contains(t, true))
                        }.sortedWith(compareBy({ it.ecu }, { it.desc }))
                    }
                    LazyColumn(
                        Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        item {
                            Text("${d.params.size} παράμετροι · ${d.snapshots} καταγραφές · ${day(d.firstTs)} – ${day(d.lastTs)}",
                                fontSize = 13.sp, color = C.muted)
                            if (error != null) Text(error!!, color = C.bad, fontSize = 13.sp)
                        }
                        item { HealthCard(d) }
                        item { FactsCard(d) }
                        item {
                            OutlinedTextField(q, { q = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                                label = { Text("Αναζήτηση (π.χ. SOH, grid, voltage)") })
                        }
                        item {
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(ecu == null, { ecu = null }, label = { Text("Όλα") })
                                d.ecus().forEach { e ->
                                    FilterChip(ecu == e, { ecu = if (ecu == e) null else e }, label = { Text(e) })
                                }
                            }
                        }
                        item {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Switch(showCluster, { showCluster = it })
                                Spacer(Modifier.width(10.dp))
                                Text("Εμφάνιση τεχνικών καταχωρήσεων (CLUSTER)", fontSize = 13.sp, color = C.muted)
                            }
                        }
                        item { Text("${rows.size} αποτελέσματα", fontSize = 12.sp, color = C.muted) }
                        items(rows, key = { it.ecu + "\u0000" + it.desc }) { p ->
                            val key = p.ecu + "\u0000" + p.desc
                            ParamRow(p, expanded == key) { expanded = if (expanded == key) null else key }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyParams(error: String?, onPick: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.fillMaxWidth().glass(RoundedCornerShape(26.dp)).padding(22.dp)) {
            Text("Εισαγωγή αρχείου Parameters", fontSize = 20.sp, color = C.ink)
            Spacer(Modifier.height(8.dp))
            Text("Κατέβασε το αρχείο JSON από το Lynk & Co Data Portal (Diagnostics → Parameters) και επίλεξέ το εδώ. " +
                "Το αρχείο μένει μόνο στο κινητό σου και δεν ανεβαίνει πουθενά.", fontSize = 14.sp, color = C.muted)
            if (error != null) { Spacer(Modifier.height(8.dp)); Text(error, color = C.bad, fontSize = 13.sp) }
            Spacer(Modifier.height(16.dp))
            Button(onClick = onPick) { Icon(Icons.Default.UploadFile, null); Spacer(Modifier.width(8.dp)); Text("Επιλογή αρχείου") }
        }
    }
}

// ---------------------------------------------------------------- ΚΑΡΤΕΣ

@Composable
private fun HealthCard(d: ParamData) {
    val cap = d.find("BECM", "State Of Health Pack Capacity")
    val cells = d.params.filter { it.ecu == "BECM" && Regex("SOH Capacity Cell \\d+").matches(it.desc) }
        .mapNotNull { it.num() }
    val rows = listOf(
        "Ενέργεια πακέτου" to d.find("BECM", "State Of Health Pack Present Energy"),
        "Ισχύς πακέτου" to d.find("BECM", "State Of Health Pack Power"),
        "Ισχύς εκκίνησης" to d.find("BECM", "State Of Health Crank Power"),
        "Αντίσταση πακέτου" to d.find("BECM", "SOH Pack Resistance Percent"),
    ).filter { it.second != null }
    if (cap == null && rows.isEmpty()) return

    val pct = cap?.num()
    val col = when { pct == null -> C.acc2; pct >= 90 -> C.ok; pct >= 80 -> C.warn; else -> C.bad }
    val usable = d.find("BECM", "Usable energy remaining")?.num()
    val soc = d.find("BECM", "Avg Cell SOC")?.num()
    val quality = d.find("BECM", "SOH Capacity Quality Factor")?.last?.value

    Column(Modifier.fillMaxWidth().glass(RoundedCornerShape(26.dp), strong = true).padding(18.dp)) {
        Text("ΥΓΕΙΑ ΜΠΑΤΑΡΙΑΣ ΥΨΗΛΗΣ ΤΑΣΗΣ", fontSize = 12.sp, color = C.muted, letterSpacing = 0.8.sp)
        Spacer(Modifier.height(6.dp))
        if (pct != null) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(fmt(pct), fontSize = 54.sp, fontWeight = FontWeight.Light, color = col)
                Text(" %  χωρητικότητα (SoH)", fontSize = 16.sp, color = C.ink, modifier = Modifier.padding(bottom = 10.dp))
            }
            LiquidBar(pct, col)
            Spacer(Modifier.height(8.dp))
        }
        rows.forEach { (label, p) ->
            PRow(label, "${fmt(p!!.num())} %")
        }
        if (cells.isNotEmpty()) {
            PRow("Κυψέλες (${cells.size})", "${fmt(cells.min())}–${fmt(cells.max())} % χωρητικότητα")
        }
        if (usable != null && soc != null && soc > 0) {
            PRow("Εκτίμηση χρήσιμης ενέργειας στο 100 %", "≈ ${fmt(usable / soc * 100 / 1000, 1)} kWh")
        }
        if (quality != null) PRow("Ποιότητα μέτρησης", quality)
        Spacer(Modifier.height(6.dp))
        Text("Καταγραφή ${day(cap?.last?.ts ?: rows.first().second!!.last.ts)} · ακέραιες τιμές από το αυτοκίνητο · μία μέτρηση, όχι τάση στον χρόνο.",
            fontSize = 12.sp, color = C.muted)
    }
}

@Composable
private fun FactsCard(d: ParamData) {
    val facts = listOfNotNull(
        d.find("ASDM", "Total Distance")?.let { "Χιλιόμετρα (ASDM)" to it.last.value },
        d.find("ECM", "Total grid energy into the battery (Lifetime)")?.let { "Ενέργεια από το δίκτυο (σύνολο)" to it.last.value },
        d.find("ECM", "Total distance traveled in charge depleting operation with engine off (Lifetime)")
            ?.let { "Χλμ μόνο ηλεκτρικά (σύνολο)" to it.last.value },
        d.find("ECM", "Total Fuel Consumed (Lifetime)")?.let { "Καύσιμο (σύνολο)" to it.last.value },
        d.find("ECM", "Ignition Cycle Counter")?.let { "Κύκλοι ανάφλεξης" to it.last.value },
        d.find("ECM", "# of DTCs stored in this ECU")?.let { "Αποθηκευμένα DTC (ECM)" to it.last.value },
        d.find("ECM", "Malfunction Indicator Lamp (MIL) Status")?.let { "Λυχνία βλάβης (MIL)" to it.last.value },
    )
    if (facts.isEmpty()) return
    Column(Modifier.fillMaxWidth().glass(RoundedCornerShape(26.dp)).padding(18.dp)) {
        Text("ΒΑΣΙΚΑ ΣΤΟΙΧΕΙΑ", fontSize = 12.sp, color = C.muted, letterSpacing = 0.8.sp)
        Spacer(Modifier.height(4.dp))
        facts.forEach { (l, v) -> PRow(l, v) }
    }
}

@Composable
private fun PRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 14.sp, color = C.ink, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(10.dp))
        Text(value, fontSize = 14.sp, color = C.ink, textAlign = TextAlign.End)
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(C.line))
}

@Composable
private fun ParamRow(p: Param, open: Boolean, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().glass(RoundedCornerShape(18.dp)).clickable { onClick() }.padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(p.desc, fontSize = 14.sp, color = C.ink)
                Text(p.ecu + " · " + day(p.last.ts) + if (p.points.size > 1) " · ${p.points.size} τιμές" else "",
                    fontSize = 11.sp, color = C.muted)
            }
            Spacer(Modifier.width(10.dp))
            Text(p.last.value, fontSize = 14.sp, color = C.acc2, textAlign = TextAlign.End)
        }
        if (open && p.points.size > 1) {
            Spacer(Modifier.height(8.dp))
            p.points.takeLast(40).reversed().forEach { pt ->
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                    Text(day(pt.ts) + " " + pt.ts.drop(11).take(5), fontSize = 12.sp, color = C.muted, modifier = Modifier.weight(1f))
                    Text(pt.value, fontSize = 12.sp, color = C.ink)
                }
            }
            if (p.points.size > 40) Text("… εμφανίζονται οι τελευταίες 40 από ${p.points.size}", fontSize = 11.sp, color = C.muted)
        }
    }
}
