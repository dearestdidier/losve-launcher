package app.orchard.tv.ui.arrange

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.orchard.tv.R
import app.orchard.tv.apps.AppCatalog
import app.orchard.tv.apps.AppEntry
import app.orchard.tv.apps.AppNames
import app.orchard.tv.apps.CustomIcons
import app.orchard.tv.apps.Folder
import app.orchard.tv.apps.IconLibrary
import app.orchard.tv.settings.AerialSettings
import app.orchard.tv.system.Diagnostics
import app.orchard.tv.touch.fingerTarget
import app.orchard.tv.ui.components.Pressable
import app.orchard.tv.ui.components.consumeTaps
import app.orchard.tv.ui.components.dismissOnTap
import app.orchard.tv.ui.components.liquidGlass
import app.orchard.tv.ui.theme.Glyph
import app.orchard.tv.ui.theme.GlyphIcon
import app.orchard.tv.ui.theme.Palette
import app.orchard.tv.ui.theme.Type
import app.orchard.tv.wallpaper.ScreensaverVideo
import app.orchard.tv.wallpaper.ScreensaverVideos
import app.orchard.tv.wallpaper.WallpaperKind
import app.orchard.tv.wallpaper.Wallpapers
import app.orchard.tv.weather.Weather
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The native arrange screen. It replaces the old local web page: renaming, custom icons, the icon
 * library, sorting, folders, hiding, photos and videos, the weather city and diagnostics are all
 * done here, in Compose, with the system's own file picker. No server, no port, no token, no
 * browser, and no second app to find the way back from.
 */
private enum class Tab { Apps, Media, Weather, About }

@Composable
fun ArrangeScreen(visible: Boolean, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    if (!visible) return
    var tab by remember { mutableStateOf(Tab.Apps) }
    var selected by remember { mutableStateOf<String?>(null) }
    var folderId by remember { mutableStateOf<String?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }
    // AppCatalog's fields are plain @Volatile values, not Compose state. Every saved edit bumps
    // this so the apps tab re-reads the arrangement Home has just rebuilt.
    var revision by remember { mutableIntStateOf(0) }

    fun say(text: String) { notice = text; revision++ }
    LaunchedEffect(notice) {
        if (notice != null) { delay(2600); notice = null }
    }

    BackHandler(onBack = onDismiss)
    Box(
        modifier
            .fillMaxSize()
            .dismissOnTap(onDismiss)
            .background(Color.Black.copy(alpha = 0.55f)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                // Portrait's canvas is 600 dp wide: the panel takes nearly all of it.
                .fillMaxWidth(if (AerialSettings.portrait) 0.96f else 0.92f)
                .fillMaxHeight(0.9f)
                .consumeTaps()
                .liquidGlass(28.dp)
                .padding(24.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlyphIcon(Glyph.Gear, Palette.SecondaryLabel, 24.dp)
                Spacer(Modifier.width(12.dp))
                BasicText(stringResource(R.string.arrange_page_title), style = Type.LargeTitle, modifier = Modifier.weight(1f))
                BigButton(stringResource(R.string.arrange_close), Glyph.ChevronLeft, onDismiss)
            }
            Spacer(Modifier.height(6.dp))
            BasicText(stringResource(R.string.arrange_page_body), style = Type.Callout)
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Tab.entries.forEach { t ->
                    TabButton(stringResource(tabLabel(t)), tab == t) { tab = t; selected = null; folderId = null }
                }
            }
            Spacer(Modifier.height(14.dp))
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (tab) {
                    Tab.Apps -> AppsTab(
                        revision = revision,
                        selected = selected,
                        onSelect = { selected = it; folderId = null },
                        folderId = folderId,
                        onFolder = { folderId = it; selected = null },
                        notify = ::say,
                    )
                    Tab.Media -> MediaTab(notify = ::say)
                    Tab.Weather -> WeatherTab(notify = ::say)
                    Tab.About -> AboutTab(notify = ::say)
                }
            }
            notice?.let {
                Spacer(Modifier.height(6.dp))
                BasicText(it, style = Type.Callout.copy(color = Palette.Green, textAlign = TextAlign.Center), modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

private fun tabLabel(tab: Tab) = when (tab) {
    Tab.Apps -> R.string.arrange_tab_apps
    Tab.Media -> R.string.arrange_tab_media
    Tab.Weather -> R.string.arrange_tab_weather
    Tab.About -> R.string.arrange_tab_about
}

@Composable
private fun TabButton(label: String, on: Boolean, onClick: () -> Unit) {
    Pressable(onClick = onClick) {
        Row(
            Modifier
                .fingerTarget()
                .clip(RoundedCornerShape(14.dp))
                .background(if (on) Palette.FillStrong else Palette.Fill)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(label, style = Type.Body.copy(color = Palette.Label))
        }
    }
}

@Composable
private fun BigButton(label: String, glyph: Glyph, onClick: () -> Unit) {
    Pressable(onClick = onClick) {
        Row(
            Modifier
                .fingerTarget()
                .clip(RoundedCornerShape(16.dp))
                .background(Palette.FillStrong)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            GlyphIcon(glyph, Palette.Label, 16.dp)
            BasicText(label, style = Type.Body)
        }
    }
}

@Composable
private fun Action(label: String, glyph: Glyph, destructive: Boolean = false, onClick: () -> Unit) {
    Pressable(onClick = onClick) {
        Row(
            Modifier
                .fingerTarget()
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Palette.Fill)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            GlyphIcon(glyph, if (destructive) Palette.Red else Palette.SecondaryLabel, 18.dp)
            BasicText(label, style = Type.Body.copy(color = if (destructive) Palette.Red else Palette.Label))
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    BasicText(text, style = Type.Headline.copy(color = Palette.SecondaryLabel), modifier = Modifier.padding(bottom = 8.dp))
}

/** The apps tab: a grid of every installed app, plus the folders and the hidden ones. */
@Composable
private fun AppsTab(
    revision: Int,
    selected: String?,
    onSelect: (String?) -> Unit,
    folderId: String?,
    onFolder: (String?) -> Unit,
    notify: (String) -> Unit,
) {
    // The revision is read here on purpose: the AppCatalog fields below are plain @Volatile
    // values written by HomeViewModel.arrange(), so a recomposition has to re-read them.
    val all = revision.let { AppCatalog.loaded }
    val hidden = AppCatalog.hiddenApps.map { it.key }.toSet()
    val folders = AppCatalog.folders.mapNotNull { it.folder }
    // The editor beside the list in landscape; under it in portrait, where 600 dp cannot carry
    // both and the editor is what a finger reaches for once a card is chosen.
    if (AerialSettings.portrait) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(150.dp),
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(all, key = { it.key }) { app ->
                    AppCard(app, label = AppNames.of(app.key) ?: app.label, chosen = app.key == selected,
                        dimmed = app.key in hidden) { onSelect(if (selected == app.key) null else app.key) }
                }
            }
            AppsEditor(folders, selected, folderId, revision, notify, onFolder, Modifier.fillMaxWidth().height(300.dp))
        }
    } else {
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(170.dp),
                modifier = Modifier.weight(1f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(all, key = { it.key }) { app ->
                    AppCard(app, label = AppNames.of(app.key) ?: app.label, chosen = app.key == selected,
                        dimmed = app.key in hidden) { onSelect(if (selected == app.key) null else app.key) }
                }
            }
            AppsEditor(folders, selected, folderId, revision, notify, onFolder, Modifier.width(300.dp).fillMaxHeight())
        }
    }
}

/** What the Apps tab shows beside (or under) the list: the folders, or the chosen app's or folder's editor. */
@Composable
private fun AppsEditor(
    folders: List<Folder>,
    selected: String?,
    folderId: String?,
    revision: Int,
    notify: (String) -> Unit,
    onFolder: (String?) -> Unit,
    modifier: Modifier,
) {
    Column(
        modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (selected == null && folderId == null) {
            SectionTitle(stringResource(R.string.arrange_pick_hint))
            folders.forEach { f ->
                Action(f.name, Glyph.Folder) { onFolder(f.id) }
            }
        } else if (folderId != null) {
            FolderEditor(folderId, revision, notify)
        } else {
            AppEditor(selected!!, revision, notify)
        }
    }
}

@Composable
private fun AppCard(app: AppEntry, label: String, chosen: Boolean, dimmed: Boolean, onClick: () -> Unit) {
    val picture by produceState<ImageBitmap?>(null, app.key, CustomIcons.version, IconLibrary.version) {
        value = withContext(Dispatchers.IO) {
            // The owner's own picture first, as the tile itself chooses it (Apps.kt): a custom
            // icon wins over the library's, so the list shows what Home shows.
            (CustomIcons.load(app.key) ?: IconLibrary.load(app.key))?.asImageBitmap()
        }
    }
    Pressable(onClick = onClick) {
        Row(
            Modifier
                .fingerTarget()
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(if (chosen) Palette.FillStrong else Palette.Fill)
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(Modifier.size(38.dp).clip(RoundedCornerShape(9.dp)).background(Palette.Glass)) {
                val bmp = picture
                if (bmp != null) Image(bmp, null, Modifier.fillMaxSize())
                else GlyphIcon(Glyph.Home, Palette.SecondaryLabel, 20.dp, Modifier.align(Alignment.Center))
            }
            Column(Modifier.weight(1f)) {
                BasicText(label, style = Type.Body, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (dimmed) BasicText(stringResource(R.string.arrange_hidden), style = Type.Caption)
            }
        }
    }
}

/** Rename, custom icon, icon library, hide, folders and ordering for one app. */
@Composable
private fun AppEditor(key: String, revision: Int, notify: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val app = revision.let { AppCatalog.loaded.firstOrNull { it.key == key } }
    val hidden = AppCatalog.hiddenApps.any { it.key == key }
    val folders = AppCatalog.folders.mapNotNull { it.folder }
    var name by remember(key) { mutableStateOf(AppNames.of(key) ?: app?.label ?: "") }
    var libraryOpen by remember(key) { mutableStateOf(false) }
    var borrowOpen by remember(key) { mutableStateOf(false) }

    val pickIcon = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        CustomIcons.save(key, input, context.cacheDir)
                    } ?: false
                }.getOrDefault(false)
            }
            if (ok) {
                IconLibrary.choose(key, null)
                CustomIcons.changed(); IconLibrary.changed()
                notify(context.getString(R.string.arrange_icon_saved))
            } else notify(context.getString(R.string.arrange_icon_failed))
        }
    }

    SectionTitle(AppNames.of(key) ?: app?.label ?: key)
    BasicText(stringResource(R.string.arrange_rename), style = Type.Callout)
    BasicTextField(
        value = name,
        onValueChange = { name = it.take(AppNames.MAX_NAME) },
        singleLine = true,
        textStyle = Type.Body,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = {
            AppNames.rename(key, name)
            notify(context.getString(R.string.arrange_saved))
        }),
        modifier = Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(12.dp))
            .background(Palette.FillStrong).padding(horizontal = 14.dp, vertical = 14.dp),
    )
    Action(stringResource(R.string.arrange_save_name), Glyph.Check) {
        AppNames.rename(key, name); notify(context.getString(R.string.arrange_saved))
    }
    Spacer(Modifier.height(10.dp))
    SectionTitle(stringResource(R.string.arrange_icon_section))
    Action(stringResource(R.string.arrange_icon_upload), Glyph.Photo) { pickIcon.launch("image/*") }
    Action(stringResource(R.string.arrange_icon_library), Glyph.Folder) { libraryOpen = !libraryOpen }
    if (libraryOpen) {
        val choices = IconLibrary.choices(key)
        if (choices.isEmpty()) BasicText(stringResource(R.string.arrange_icon_none), style = Type.Caption)
        choices.forEach { c ->
            Action(c.by.ifBlank { c.id }, Glyph.Photo) {
                IconLibrary.choose(key, IconLibrary.Pick.Library, c.id)
                CustomIcons.changed(); IconLibrary.changed()
                notify(context.getString(R.string.arrange_saved))
            }
        }
    }
    // Borrowing is a choice of its own, not a page inside the ready-made ones: it was hidden
    // behind the library list and looked missing.
    Action(stringResource(R.string.arrange_icon_borrow), Glyph.Gear) { borrowOpen = !borrowOpen }
    if (borrowOpen) {
        IconLibrary.catalog().forEach { (from, list) ->
            if (from != key) list.firstOrNull()?.let { c ->
                Action("${from.substringAfterLast('.')} · ${c.by.ifBlank { c.id }}", Glyph.Photo) {
                    scope.launch {
                        val ok = withContext(Dispatchers.IO) { IconLibrary.fetch(c) }
                        if (ok) {
                            IconLibrary.choose(key, IconLibrary.Pick.Library, c.id, from)
                            CustomIcons.changed(); IconLibrary.changed()
                            notify(context.getString(R.string.arrange_saved))
                        } else notify(context.getString(R.string.arrange_icon_failed))
                    }
                }
            }
        }
    }
    Action(stringResource(R.string.arrange_icon_reset), Glyph.ChevronLeft) {
        scope.launch {
            withContext(Dispatchers.IO) { CustomIcons.clear(key); IconLibrary.choose(key, null) }
            CustomIcons.changed(); IconLibrary.changed()
            notify(context.getString(R.string.arrange_saved))
        }
    }
    Spacer(Modifier.height(10.dp))
    SectionTitle(stringResource(R.string.arrange_place_section))
    val ops = AppCatalog.layout
    Action(
        stringResource(if (hidden) R.string.arrange_unhide else R.string.arrange_hide),
        Glyph.EyeSlash,
    ) {
        if (hidden) ops?.unhide(key) else ops?.hide(key)
        notify(context.getString(R.string.arrange_saved))
    }
    folders.forEach { f ->
        Action(stringResource(R.string.arrange_to_folder, f.name), Glyph.Folder) {
            ops?.toFolder(key, f.id); notify(context.getString(R.string.arrange_saved))
        }
    }
    Action(stringResource(R.string.arrange_new_folder), Glyph.Folder) {
        ops?.toFolder(key, null); notify(context.getString(R.string.arrange_saved))
    }
    if (AppCatalog.folderApps.any { (_, list) -> list.any { it.key == key } }) {
        Action(stringResource(R.string.arrange_out_of_folder), Glyph.ChevronRight) {
            ops?.outOfFolder(key); notify(context.getString(R.string.arrange_saved))
        }
    }
    // Ordering: move one slot at a time, the same step the web page's grid made.
    val home = AppCatalog.home
    val at = home.indexOfFirst { it.key == key }
    if (at > 0) Action(stringResource(R.string.arrange_move_left), Glyph.ChevronLeft) {
        ops?.move(key, home[at - 1].key); notify(context.getString(R.string.arrange_saved))
    }
    if (at >= 0 && at < home.lastIndex) Action(stringResource(R.string.arrange_move_right), Glyph.ChevronRight) {
        ops?.move(key, home[at + 1].key); notify(context.getString(R.string.arrange_saved))
    }
    app?.folder?.let { folder ->
        Action(stringResource(R.string.arrange_ungroup), Glyph.Trash, destructive = true) {
            ops?.ungroup(folder.id); notify(context.getString(R.string.arrange_saved))
        }
    }
}

@Composable
private fun FolderEditor(id: String, revision: Int, notify: (String) -> Unit) {
    val context = LocalContext.current
    val folder = revision.let { AppCatalog.folders.firstOrNull { it.folder?.id == id }?.folder } ?: return
    var name by remember(id) { mutableStateOf(folder.name) }
    SectionTitle(folder.name)
    BasicTextField(
        value = name,
        onValueChange = { name = it.take(24) },
        singleLine = true,
        textStyle = Type.Body,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = {
            AppCatalog.renameFolder?.invoke(id, name); notify(context.getString(R.string.arrange_saved))
        }),
        modifier = Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(12.dp))
            .background(Palette.FillStrong).padding(horizontal = 14.dp, vertical = 14.dp),
    )
    Action(stringResource(R.string.arrange_save_name), Glyph.Check) {
        AppCatalog.renameFolder?.invoke(id, name); notify(context.getString(R.string.arrange_saved))
    }
    Action(stringResource(R.string.arrange_ungroup), Glyph.Trash, destructive = true) {
        AppCatalog.layout?.ungroup(id); notify(context.getString(R.string.arrange_saved))
    }
}

/** Photos and videos: the system's file picker replaces the web page's upload form. */
@Composable
private fun MediaTab(notify: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tick by remember { mutableIntStateOf(0) }
    // A delete is irreversible and the rows are finger-sized: the first tap only arms it, the
    // second one, on the same row, carries it out.
    var armed by remember { mutableStateOf<String?>(null) }
    // Wallpapers.items is Compose state: addPhoto/deletePhoto rebuild it, so no tick is needed here.
    val photos = Wallpapers.items.filter { it.kind == WallpaperKind.Photo }
    val videos by produceState<List<ScreensaverVideo>>(emptyList(), tick) {
        value = withContext(Dispatchers.IO) { ScreensaverVideos.all(context) }
    }

    val pickPhotos = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            var added = 0
            uris.forEach { uri ->
                // addPhoto is a suspend function; withContext gives it a suspend scope.
                val id = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { Wallpapers.addPhoto(it) }
                    }.getOrNull()
                }
                if (id != null) added++
            }
            tick++
            notify(context.getString(R.string.arrange_photos_added, added))
        }
    }
    val pickVideo = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val saved = withContext(Dispatchers.IO) {
                runCatching {
                    val length = context.contentResolver.openFileDescriptor(uri, "r")?.use { it.statSize } ?: -1L
                    val name = displayName(context, uri) ?: "video.mp4"
                    context.contentResolver.openInputStream(uri)?.use {
                        ScreensaverVideos.receive(context, it, length, name) != null
                    } ?: false
                }.getOrDefault(false)
            }
            if (saved) Wallpapers.videosChanged()
            tick++
            notify(context.getString(if (saved) R.string.arrange_video_saved else R.string.arrange_video_failed))
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(stringResource(R.string.arrange_photos_section))
        Action(stringResource(R.string.arrange_add_photos), Glyph.Photo) { pickPhotos.launch("image/*") }
        photos.forEach { p ->
            val sure = armed == "photo:${p.id}"
            Action(
                stringResource(if (sure) R.string.arrange_delete_confirm else R.string.arrange_delete_photo, p.title),
                Glyph.Trash, destructive = true,
            ) {
                if (!sure) armed = "photo:${p.id}"
                else {
                    armed = null
                    Wallpapers.deletePhoto(p.id); tick++; notify(context.getString(R.string.arrange_saved))
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.arrange_videos_section))
        Action(stringResource(R.string.arrange_add_video), Glyph.Play) { pickVideo.launch("video/*") }
        videos.forEach { v ->
            val sure = armed == "video:${v.id}"
            Action(
                stringResource(if (sure) R.string.arrange_delete_confirm else R.string.arrange_delete_video, v.name),
                Glyph.Trash, destructive = true,
            ) {
                if (!sure) armed = "video:${v.id}"
                else {
                    armed = null
                    scope.launch {
                        withContext(Dispatchers.IO) { ScreensaverVideos.delete(context, v.id) }
                        Wallpapers.videosChanged(); tick++; notify(context.getString(R.string.arrange_saved))
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        BasicText(stringResource(R.string.arrange_media_hint), style = Type.Callout)
    }
}

private fun displayName(context: Context, uri: Uri): String? = runCatching {
    context.contentResolver.query(uri, null, null, null, null)?.use { c ->
        val i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (i >= 0 && c.moveToFirst()) c.getString(i) else null
    }
}.getOrNull()

/** Weather: a city typed here, or back to the network's guess. */
@Composable
private fun WeatherTab(notify: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var city by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(stringResource(R.string.arrange_weather_section))
        BasicText(stringResource(R.string.arrange_weather_city_now, Weather.place ?: "-"), style = Type.Body)
        BasicTextField(
            value = city,
            onValueChange = { city = it.take(40) },
            singleLine = true,
            textStyle = Type.Body,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = {
                if (city.isBlank()) notify(context.getString(R.string.arrange_city_empty))
                else scope.launch {
                    val found = Weather.choose(city)
                    notify(context.getString(if (found) R.string.arrange_saved else R.string.arrange_city_not_found))
                }
            }),
            modifier = Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(12.dp))
                .background(Palette.FillStrong).padding(horizontal = 14.dp, vertical = 14.dp),
        )
        Action(stringResource(R.string.arrange_weather_use), Glyph.Globe) {
            // An empty box would ask the network for a city named nothing.
            if (city.isBlank()) notify(context.getString(R.string.arrange_city_empty))
            else scope.launch {
                val found = Weather.choose(city)
                notify(context.getString(if (found) R.string.arrange_saved else R.string.arrange_city_not_found))
            }
        }
        Action(stringResource(R.string.arrange_weather_auto), Glyph.Globe) {
            Weather.useNetworkLocation(); notify(context.getString(R.string.arrange_saved))
        }
        Spacer(Modifier.height(14.dp))
        BasicText(stringResource(R.string.arrange_weather_hint), style = Type.Callout)
    }
}

/** Diagnostics, as the web page's "More" tab had it. */
@Composable
private fun AboutTab(notify: (String) -> Unit) {
    val context = LocalContext.current
    val report by produceState("") { value = withContext(Dispatchers.IO) { Diagnostics.report(context) } }
    Column(Modifier.fillMaxSize()) {
        Action(stringResource(R.string.arrange_copy_report), Glyph.Info) {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText("losve-tab diagnostics", report))
            notify(context.getString(R.string.arrange_saved))
        }
        Spacer(Modifier.height(10.dp))
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).heightIn(min = 200.dp)) {
            BasicText(report, style = Type.Caption)
        }
    }
}
