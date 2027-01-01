package com.example.lynkdash

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Bundle
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Net.init(this)
        val store = TokenStore(this)
        val layout = LayoutPrefs(this)
        val repo = Repository(store)
        setContent {
            MaterialTheme(colorScheme = LynkColors) {
                CompositionLocalProvider(LocalContentColor provides Color.White) { App(store, layout, repo) }
            }
        }
    }
}

enum class Screen { Main, Edit, Raw, Params, Login }

@Composable
fun App(store: TokenStore, layout: LayoutPrefs, repo: Repository) {
    var screen by remember {
        mutableStateOf(if (LynkConfig.USE_DEMO || store.loggedIn) Screen.Main else Screen.Login)
    }
    var tab by remember { mutableStateOf(Tab.Home) }
    var data by remember { mutableStateOf<Flat>(emptyMap()) }
    var error by remember { mutableStateOf<String?>(null) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var autoSeconds by remember { mutableIntStateOf(900) }
    var lastFetch by remember { mutableStateOf(0L) }
    val car = remember(data) { Car(data) }

    // Live ανανέωση: κάθε autoSeconds δευτερόλεπτα + χειροκίνητα με refreshTick
    LaunchedEffect(screen == Screen.Login, refreshTick, autoSeconds) {
        if (screen == Screen.Login) return@LaunchedEffect
        while (true) {
            try {
                data = withContext(Dispatchers.IO) { repo.fetch() }
                lastFetch = System.currentTimeMillis()
                ChargeTracker.update(Car(data))
                error = null
            } catch (e: UnauthorizedException) {
                store.clear(); screen = Screen.Login; return@LaunchedEffect
            } catch (e: Exception) {
                error = e.message
            }
            delay(autoSeconds * 1000L)
        }
    }

    when (screen) {
        Screen.Login -> LoginScreen(store) { screen = Screen.Main }
        Screen.Edit -> EditLayout(layout) { screen = Screen.Main }
        Screen.Raw -> RawData(data) { screen = Screen.Main }
        Screen.Params -> Box(Modifier.fillMaxSize().liquidBackground()) { ParamsScreen { screen = Screen.Main } }
        Screen.Main -> Box(Modifier.fillMaxSize().liquidBackground()) {
            when (tab) {
                Tab.Home -> HomeScreen(car, lastFetch) { refreshTick++ }
                Tab.Vehicle -> Dashboard(
                    data, error, layout, autoSeconds,
                    onRefresh = { refreshTick++ },
                    onEdit = { screen = Screen.Edit },
                    onRaw = { screen = Screen.Raw },
                    onInterval = { autoSeconds = it },
                    onLogout = { store.clear(); screen = Screen.Login },
                )
                Tab.Charge -> ChargingScreen(car)
                Tab.Place -> PlaceScreen(car)
                Tab.Status -> StatusScreen(car, onRaw = { screen = Screen.Raw }, onParams = { screen = Screen.Params },
                    onLogout = { store.clear(); screen = Screen.Login })
            }
            if (error != null && tab != Tab.Vehicle) {
                Text("Σφάλμα: $error", color = Color.White, fontSize = 12.sp,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 88.dp)
                        .background(C.bad, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 6.dp))
            }
            NavBar(tab, tab == Tab.Charge, { tab = it }, Modifier.align(Alignment.BottomCenter))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Dashboard(
    data: Flat, error: String?, layout: LayoutPrefs, autoSeconds: Int,
    onRefresh: () -> Unit, onEdit: () -> Unit, onRaw: () -> Unit,
    onInterval: (Int) -> Unit, onLogout: () -> Unit,
) {
    val items = remember(data) { layout.load().filter { it.visible }.mapNotNull { Tiles.byId(it.id) } }
    val car = remember(data) { Car(data) }
    var menu by remember { mutableStateOf(false) }
    Scaffold(containerColor = Color.Transparent, contentColor = Color.White, topBar = {
        TopAppBar(
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            title = { Text("Όχημα") },
            actions = {
                IconButton(onClick = onRefresh) { Icon(Icons.Default.Refresh, "Ανανέωση") }
                IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, "Layout") }
                IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, "Μενού") }
                DropdownMenu(menu, { menu = false }) {
                    DropdownMenuItem(text = { Text("Ωμά δεδομένα API") }, onClick = { menu = false; onRaw() })
                    listOf(5, 15, 30, 60).map { it * 60 }.forEach { s ->
                        DropdownMenuItem(
                            text = { Text("Αυτόματη ανανέωση κάθε ${s / 60} λεπτά" + if (s == autoSeconds) " ✓" else "") },
                            onClick = { menu = false; onInterval(s) })
                    }
                    DropdownMenuItem(text = { Text("Αποσύνδεση") }, onClick = { menu = false; onLogout() })
                }
            })
    }) { pad ->
        Column(Modifier.padding(pad).padding(12.dp)) {
            if (LynkConfig.USE_DEMO) Text("DEMO δεδομένα", color = MaterialTheme.colorScheme.tertiary)
            error?.let { Text("Σφάλμα: $it", color = MaterialTheme.colorScheme.error) }
            LazyVerticalGrid(
                columns = GridCells.Fixed(layout.columns),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 110.dp),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "topview") {
                    Column {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            car.locked?.let { lk ->
                                GlassChip(if (lk) "Κλειδωμένο" else "Ξεκλείδωτο", if (lk) C.ok else C.warn,
                                    icon = if (lk) Icons.Default.Lock else Icons.Default.LockOpen)
                            }
                            if (car.hasOpenState) {
                                if (car.openCount > 0) GlassChip("Υπάρχουν ανοιχτά", C.bad, dot = true)
                                else GlassChip("Όλα κλειστά", C.ok, dot = true)
                            }
                        }
                        CarTopView(car)
                    }
                }
                items(items, key = { it.id }) { t ->
                    Box(Modifier.fillMaxWidth().glass(RoundedCornerShape(20.dp))) {
                        Column(Modifier.padding(14.dp)) {
                            Text(t.title, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(6.dp))
                            val shown = t.valueFrom(data)
                            // Μικρότερη γραμματοσειρά για μεγάλα κείμενα, ώστε να μη σπάνε
                            val size = when {
                                shown.length <= 9 -> 24.sp
                                shown.length <= 15 -> 20.sp
                                shown.length <= 24 -> 16.sp
                                else -> 13.sp
                            }
                            Text(shown, fontSize = size, maxLines = 3,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditLayout(layout: LayoutPrefs, onDone: () -> Unit) {
    var list by remember { mutableStateOf(layout.load()) }
    var cols by remember { mutableIntStateOf(layout.columns) }
    fun commit(n: List<LayoutPrefs.Item>) { list = n; layout.save(n) }
    Scaffold(topBar = {
        TopAppBar(title = { Text("Επεξεργασία layout") },
            actions = { TextButton(onClick = onDone) { Text("Τέλος") } })
    }) { pad ->
        Column(Modifier.padding(pad)) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Στήλες: ")
                listOf(1, 2, 3).forEach { c ->
                    FilterChip(cols == c, { cols = c; layout.columns = c }, { Text("$c") },
                        modifier = Modifier.padding(horizontal = 4.dp))
                }
            }
            LazyColumn {
                items(list.size) { i ->
                    val it = list[i]
                    ListItem(
                        headlineContent = { Text(Tiles.byId(it.id)?.title ?: it.id) },
                        leadingContent = {
                            Checkbox(it.visible, { v ->
                                commit(list.toMutableList().also { l -> l[i] = it.copy(visible = v) })
                            })
                        },
                        trailingContent = {
                            Row {
                                IconButton(enabled = i > 0, onClick = {
                                    commit(list.toMutableList().also { l -> l.add(i - 1, l.removeAt(i)) })
                                }) { Icon(Icons.Default.ArrowUpward, "Πάνω") }
                                IconButton(enabled = i < list.size - 1, onClick = {
                                    commit(list.toMutableList().also { l -> l.add(i + 1, l.removeAt(i)) })
                                }) { Icon(Icons.Default.ArrowDownward, "Κάτω") }
                            }
                        })
                    HorizontalDivider()
                }
            }
        }
    }
}

/** Δείχνει ΟΛΑ τα πεδία που επέστρεψε το API, για να ορίσεις νέα πλακίδια στο VehicleData.kt. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RawData(data: Flat, onBack: () -> Unit) {
    var q by remember { mutableStateOf("") }
    val rows = remember(data, q) {
        val t = q.trim()
        if (t.isEmpty()) data.entries.toList()
        else data.entries.filter { it.key.contains(t, ignoreCase = true) || it.value.contains(t, ignoreCase = true) }
    }
    Scaffold(topBar = {
        TopAppBar(title = { Text("Ωμά δεδομένα (${rows.size}/${data.size})") },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Πίσω") } })
    }) { pad ->
        Column(Modifier.padding(pad)) {
            OutlinedTextField(q, { q = it }, singleLine = true,
                label = { Text("Αναζήτηση (π.χ. health, soh, batt, volt)") },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp))
            LazyColumn {
                items(rows) { (k, v) ->
                    ListItem(headlineContent = { Text(v) }, supportingContent = { Text(k) })
                    HorizontalDivider()
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun LoginScreen(store: TokenStore, onDone: () -> Unit) {
    var vin by remember { mutableStateOf(store.vin) }
    var started by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    if (!started) {
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
            Text("Σύνδεση Lynk & Co", fontSize = 22.sp)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(vin, { vin = it; store.vin = it }, label = { Text("VIN (αν χρειάζεται)") },
                modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))
            Button(onClick = { started = true }) { Text("Login μέσω browser") }
            status?.let { androidx.compose.foundation.text.selection.SelectionContainer { Text(it, color = MaterialTheme.colorScheme.error) } }
            Text("Συνιστάται: φτιάξε στην επίσημη εφαρμογή έναν δεύτερο οδηγό (άλλο email) και συνδέσου εδώ με αυτόν. Με τον κύριο λογαριασμό, η Lynk αποσυνδέει την επίσημη εφαρμογή.",
                fontSize = 12.sp, modifier = Modifier.padding(top = 16.dp))
        }
        return
    }

    AndroidView(factory = { ctx ->
        WebView(ctx).apply {
            settings.javaScriptEnabled = true
            webViewClient = object : WebViewClient() {
                private fun intercept(url: String): Boolean {
                    if (!url.startsWith(LynkConfig.REDIRECT_PREFIX)) return false
                    val code = android.net.Uri.parse(url).getQueryParameter("code")
                    if (code != null) {
                        Thread {
                            try { Auth.exchangeCode(code, store); post { onDone() } }
                            catch (e: Exception) { post { status = e.message; started = false } }
                        }.start()
                    }
                    return true
                }
                override fun shouldOverrideUrlLoading(v: WebView, r: WebResourceRequest) = intercept(r.url.toString())
                override fun onPageStarted(v: WebView, url: String, f: Bitmap?) { intercept(url) }
            }
            loadUrl(Auth.buildAuthorizeUrl())
        }
    }, modifier = Modifier.fillMaxSize())
}
