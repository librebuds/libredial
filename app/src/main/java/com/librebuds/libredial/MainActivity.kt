package com.librebuds.libredial

import android.Manifest.permission.CALL_PHONE
import android.Manifest.permission.READ_CONTACTS
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import android.provider.ContactsContract.Contacts as C
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val dark = isSystemInDarkTheme()
            MaterialTheme(if (dark) dynamicDarkColorScheme(this) else dynamicLightColorScheme(this)) { Screen() }
        }
    }

    override fun onStart() { super.onStart(); TileWidget.refresh(this) }
}

/** Time after the system long press; together about one second. */
private const val MENU_DELAY_MS = 600L

/** A picked contact and every way to call them. */
private data class Person(val name: String, val lookup: Uri, val options: List<Pair<Method, String>>)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Screen() {
    val context = LocalContext.current
    val resources = LocalResources.current
    val prefs = remember { Store(context) }
    var tiles by remember { mutableStateOf(prefs.tiles) }
    var columns by remember { mutableIntStateOf(prefs.columns) }
    var names by remember { mutableStateOf(prefs.showNames) }
    var adding by remember { mutableStateOf<Person?>(null) }
    var replacing by remember { mutableStateOf<Tile?>(null) }
    var callOnce by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf<Tile?>(null) }
    var photoFor by rememberSaveable { mutableLongStateOf(0L) }
    val scope = rememberCoroutineScope()
    var settings by remember { mutableStateOf(false) }
    val needed = arrayOf(READ_CONTACTS, CALL_PHONE)
    var granted by remember { mutableStateOf(needed.all { context.checkSelfPermission(it) == PERMISSION_GRANTED }) }

    var confirmOn by remember { mutableStateOf(ConfirmService.enabled(context)) }
    LifecycleResumeEffect(Unit) {
        confirmOn = ConfirmService.enabled(context)
        onPauseOrDispose { }
    }

    fun store(value: List<Tile>) { tiles = value; prefs.tiles = value }
    fun call(tile: Tile) = context.startActivity(tile.fill(Intent(context, CallActivity::class.java)))
    fun person(uri: Uri): Person? = context.contentResolver.query(
        uri, arrayOf(C._ID, C.LOOKUP_KEY, C.DISPLAY_NAME), null, null, null,
    )?.use { c ->
        if (!c.moveToFirst()) return@use null
        val lookup = C.getLookupUri(c.getLong(0), c.getString(1))
        val options = Method.entries.flatMap { m ->
            Contacts.rows(context, lookup, m).map { m to it.address }.distinctBy { it.second.filter(Char::isDigit) }
        }
        Person(c.getString(2).orEmpty(), lookup, options)
    }

    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        granted = needed.all { p -> context.checkSelfPermission(p) == PERMISSION_GRANTED }
    }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickContact()) { uri ->
        if (uri != null) adding = person(uri)
    }

    fun say(text: String) = Toast.makeText(context, text, Toast.LENGTH_LONG).show()
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val id = photoFor
        if (uri != null) scope.launch {
            runCatching { withContext(Dispatchers.IO) { TilePhotos.add(context, uri) } }
                .onSuccess { photo -> store(tiles.map { if (it.id == id) it.copy(photo = photo) else it }) }
                .onFailure { say(resources.getString(R.string.photo_failed)) }
        }
    }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) runCatching {
            context.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(TileJson.encode(tiles).toByteArray()) }
        }.onSuccess { say(resources.getString(R.string.exported)) }.onFailure { say(resources.getString(R.string.export_failed)) }
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching {
            TileJson.merge(tiles, TileJson.decode(context.contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() }))
        }.onSuccess { say(resources.getString(R.string.imported, it.size - tiles.size)); store(it) }
            .onFailure { say(resources.getString(R.string.import_failed)) }
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text(stringResource(R.string.app_name)) }, actions = { TextButton({ settings = true }) { Text(stringResource(R.string.look)) } })
        },
        floatingActionButton = {
            if (granted) ExtendedFloatingActionButton({ replacing = null; callOnce = false; pick.launch(null) }) { Text(stringResource(R.string.add_person)) }
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when {
                !granted -> Column(
                    Modifier.align(Alignment.Center).padding(32.dp), Arrangement.spacedBy(16.dp), Alignment.CenterHorizontally,
                ) {
                    Text(stringResource(R.string.permissions))
                    Button({ ask.launch(needed) }) { Text(stringResource(R.string.allow)) }
                }
                tiles.isEmpty() -> Text(stringResource(R.string.first_person), Modifier.align(Alignment.Center))
                else -> Column {
                    if (!confirmOn && tiles.any { it.method.pkg == "com.whatsapp" }) ConfirmCard()
                    Grid(tiles, columns, names, { tiles = it }, { store(tiles) }, ::call) { menu = it }
                }
            }
        }
    }

    adding?.let { p ->
        AlertDialog(
            onDismissRequest = { adding = null },
            title = { Text(p.name) },
            text = {
                if (p.options.isEmpty()) Text(stringResource(R.string.no_methods))
                LazyColumn {
                    items(p.options) { (method, address) ->
                        ListItem(
                            headlineContent = { Text(stringResource(method.label)) },
                            supportingContent = { Text(address.substringBefore('@')) },
                            modifier = Modifier.clickable {
                                val old = replacing
                                val tile = old?.copy(lookup = p.lookup.toString(), address = address, method = method)
                                    ?: Tile(System.currentTimeMillis(), p.name, p.lookup.toString(), address, method)
                                adding = null
                                when {
                                    callOnce -> call(tile)
                                    old == null -> store(tiles + tile)
                                    else -> store(tiles.map { if (it.id == old.id) tile else it })
                                }
                            },
                        )
                    }
                }
            },
            confirmButton = { TextButton({ adding = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    menu?.let { tile ->
        @Composable
        fun Item(label: Int, action: () -> Unit) = ListItem(
            headlineContent = { Text(stringResource(label)) },
            modifier = Modifier.clickable { menu = null; action() },
        )
        fun choose(once: Boolean) {
            val person = person(Uri.parse(tile.lookup)) ?: return say(resources.getString(R.string.no_contact))
            replacing = tile; callOnce = once; adding = person.copy(name = tile.name)
        }
        AlertDialog(
            onDismissRequest = { menu = null },
            title = { Text("${tile.name}, ${stringResource(tile.method.label)}") },
            text = {
                Column {
                    Item(R.string.change_method) { choose(once = false) }
                    Item(R.string.change_photo) {
                        photoFor = tile.id
                        pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                    if (tile.photo != 0L) Item(R.string.contact_photo) {
                        store(tiles.map { if (it.id == tile.id) it.copy(photo = 0) else it })
                    }
                    Item(R.string.call_other) { choose(once = true) }
                    Item(R.string.remove_tile) { store(tiles.filter { it.id != tile.id }) }
                }
            },
            confirmButton = { TextButton({ menu = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    if (settings) AlertDialog(
        onDismissRequest = { settings = false },
        title = { Text(stringResource(R.string.look)) },
        text = {
            Column {
                Text(stringResource(R.string.hold_hint), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(16.dp))
                Text(stringResource(R.string.columns, columns))
                Slider(columns.toFloat(), { columns = it.toInt() }, valueRange = 3f..6f, steps = 2,
                    onValueChangeFinished = { prefs.columns = columns })
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.show_names), Modifier.weight(1f))
                    Switch(names, { names = it; prefs.showNames = it })
                }
                TextButton({
                    settings = false
                    AppWidgetManager.getInstance(context)
                        .requestPinAppWidget(ComponentName(context, TileWidget::class.java), null, null)
                }) { Text(stringResource(R.string.pin_widget)) }
                TextButton({ settings = false; save.launch("libredial-tiles.json") }, enabled = tiles.isNotEmpty()) {
                    Text(stringResource(R.string.export))
                }
                TextButton({ settings = false; open.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }) {
                    Text(stringResource(R.string.import_tiles))
                }
            }
        },
        confirmButton = { TextButton({ settings = false }) { Text(stringResource(R.string.done)) } },
    )
}

@Composable
private fun ConfirmCard() {
    val context = LocalContext.current
    Card(Modifier.fillMaxWidth().padding(12.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(stringResource(R.string.confirm_card))
            TextButton({ context.startActivity(Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)) }) {
                Text(stringResource(R.string.open_settings))
            }
        }
    }
}

@Composable
private fun Grid(
    tiles: List<Tile>, columns: Int, names: Boolean,
    onMove: (List<Tile>) -> Unit, onDrop: () -> Unit, onCall: (Tile) -> Unit, onMenu: (Tile) -> Unit,
) {
    val context = LocalContext.current
    val state = rememberLazyGridState()
    val current by rememberUpdatedState(tiles)
    var dragged by remember { mutableStateOf<Long?>(null) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var moved by remember { mutableStateOf(false) }
    var hold by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()

    LazyVerticalGrid(GridCells.Fixed(columns), Modifier.fillMaxSize(), state, PaddingValues(12.dp, 12.dp, 12.dp, 96.dp)) {
        itemsIndexed(tiles, key = { _, t -> t.id }) { _, tile ->
            val image = remember(tile) { TileImage.draw(context, tile).asImageBitmap() }
            val latest by rememberUpdatedState(tile)
            val callLabel = stringResource(R.string.call)
            val method = stringResource(tile.method.label)
            val active = dragged == tile.id
            Column(
                Modifier.zIndex(if (active) 1f else 0f)
                    .graphicsLayer { if (active) { translationX = offset.x; translationY = offset.y; scaleX = 1.1f; scaleY = 1.1f } }
                    .semantics(mergeDescendants = true) {
                        contentDescription = "${tile.name}, $method"
                        onClick(callLabel) { onCall(latest); true }
                    }
                    // onLongPress must be set, otherwise lifting the finger after a long press would also call.
                    .pointerInput(tile.id) { detectTapGestures(onLongPress = {}, onTap = { onCall(latest) }) }
                    .pointerInput(tile.id) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = {
                                dragged = tile.id; offset = Offset.Zero; moved = false
                                // Holding still opens the menu under the finger, moving starts a drag instead.
                                hold = scope.launch { delay(MENU_DELAY_MS); dragged = null; onMenu(latest) }
                            },
                            onDragCancel = { hold?.cancel(); if (dragged != null) { dragged = null; onDrop() } },
                            onDragEnd = {
                                hold?.cancel()
                                if (dragged != null) { dragged = null; if (moved) onDrop() else onMenu(latest) }
                            },
                        ) { change, amount ->
                            change.consume()
                            if (dragged == null) return@detectDragGesturesAfterLongPress
                            offset += amount
                            // Distance from the start, not the path: a trembling finger is still holding.
                            if (!moved && offset.getDistance() < viewConfiguration.touchSlop) return@detectDragGesturesAfterLongPress
                            moved = true
                            hold?.cancel()
                            val visible = state.layoutInfo.visibleItemsInfo
                            val me = visible.find { it.key == tile.id } ?: return@detectDragGesturesAfterLongPress
                            val x = me.offset.x + me.size.width / 2 + offset.x
                            val y = me.offset.y + me.size.height / 2 + offset.y
                            val target = visible.find {
                                it.key != tile.id && x >= it.offset.x && x < it.offset.x + it.size.width &&
                                    y >= it.offset.y && y < it.offset.y + it.size.height
                            } ?: return@detectDragGesturesAfterLongPress
                            val list = current.toMutableList()
                            val from = list.indexOfFirst { it.id == tile.id }
                            if (from < 0 || target.index !in list.indices) return@detectDragGesturesAfterLongPress
                            list.add(target.index, list.removeAt(from))
                            offset += Offset((me.offset.x - target.offset.x).toFloat(), (me.offset.y - target.offset.y).toFloat())
                            onMove(list)
                        }
                    }
                    .padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Image(image, null, Modifier.fillMaxWidth().aspectRatio(1f))
                if (names) Text(tile.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
