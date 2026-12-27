package com.luiz419.filemanagerultimate

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import kotlinx.coroutines.launch
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.viewinterop.AndroidView
import android.widget.ImageView
import android.widget.VideoView
import android.media.MediaPlayer
import android.media.AudioManager
import android.media.ToneGenerator
import android.graphics.BitmapFactory
import android.view.ViewGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.github.junrar.Junrar
import org.apache.commons.net.ftp.FTPClient
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import org.apache.commons.compress.compressors.xz.XZCompressorInputStream
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.BLACK))
        window.decorView.setBackgroundColor(android.graphics.Color.BLACK)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) { window.attributes = window.attributes.apply { layoutInDisplayCutoutMode = android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES } }
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        window.decorView.systemUiVisibility = (android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or android.view.View.SYSTEM_UI_FLAG_FULLSCREEN or android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or android.view.View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE)
        requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        val prefs = getSharedPreferences("fm_settings", 0)
        // Recarrega a cor dos ícones de pasta salva para que não volte ao padrão ao reabrir.
        folderTint = when (prefs.getString("folder_tint", "Amarelo") ?: "Amarelo") {
            "Amarelo" -> Color(0xFFFFC857); "Roxo" -> Color(0xFFCE93D8); "Vermelho" -> Color(0xFFFF5252)
            "Azul" -> Color(0xFF42A5F5); "Verde" -> Color(0xFF69F0AE); "Branco" -> Color(0xFFECEFF1)
            "Laranja" -> Color(0xFFFFB74D); else -> Color(0xFFFFC857)
        }
        smoothAnimationsEnabled = prefs.getBoolean("smooth_animations", true)
        // Eleva o volume padrão dos efeitos; o usuário ainda pode ajustá-lo nas configurações.
        if (!prefs.getBoolean("sound_volume_boosted", false)) { prefs.edit().putFloat("sound_volume", 1.5f).putBoolean("sound_volume_boosted", true).apply() }
        thumbnailSizePref = prefs.getFloat("thumbnail_size", 36f).coerceIn(28f, 64f)
        // O som de inicialização deve tocar somente na abertura real do app, não em recriações por rotação.
        if (savedInstanceState == null && prefs.getBoolean("ui_sounds", true) && prefs.getBoolean("startup_sound", true)) playStartupSound(this)
        setContent {
            applyColorTheme(prefs.getString("color_theme", "Azul") ?: "Azul")
            applyAccentPreset(prefs.getString("accent_preset", "Azul") ?: "Azul")
            FileManagerTheme { FileManagerHome() }
        }
    }
}

private var appDark by mutableStateOf(Color(0xFF101820))
private var panelDark by mutableStateOf(Color(0xFF1B2632))
private var accentBlue by mutableStateOf(Color(0xFF42A5F5))
private var textBright by mutableStateOf(Color(0xFFEAF2F8))
private var themeIsLight by mutableStateOf(false)
private var smoothAnimationsEnabled by mutableStateOf(true)
private var thumbnailSizePref by mutableStateOf(36f)
private var folderTint: Color by mutableStateOf(Color(0xFFFFC857))

private fun applyAccentPreset(name: String) { accentBlue = when (name) {
    "Azul" -> Color(0xFF42A5F5); "Amarelo" -> Color(0xFFFFD600); "Verde" -> Color(0xFF69F0AE)
    "Rosa" -> Color(0xFFF48FB1); "Laranja" -> Color(0xFFFFB74D); "Ciano" -> Color(0xFF4DD0E1)
    "Branco" -> Color(0xFFECEFF1); "Vermelho" -> Color(0xFFFF5252); else -> Color(0xFF42A5F5)
} }

private fun applyColorTheme(name: String) { themeIsLight = name == "Claro"; when (name) {
"Roxo" -> { appDark=Color(0xFF170F24); panelDark=Color(0xFF281B3A); accentBlue=Color(0xFFCE93D8); textBright=Color(0xFFF5EAF8) }
"Verde" -> { appDark=Color(0xFF0E1D16); panelDark=Color(0xFF1A3024); accentBlue=Color(0xFF69F0AE); textBright=Color(0xFFE5F5EA) }
"Claro" -> { appDark=Color(0xFFF2F4F7); panelDark=Color(0xFFFFFFFF); accentBlue=Color(0xFF1976D2); textBright=Color(0xFF17202A) }
"Vermelho" -> { appDark=Color(0xFF211010); panelDark=Color(0xFF351B1B); accentBlue=Color(0xFFFF8A80); textBright=Color(0xFFFFEEEE) }
"AMOLED" -> { appDark=Color.Black; panelDark=Color(0xFF090909); accentBlue=Color(0xFF42A5F5); textBright=Color(0xFFF5F5F5) }
"Laranja" -> { appDark=Color(0xFF21170D); panelDark=Color(0xFF352515); accentBlue=Color(0xFFFFB74D); textBright=Color(0xFFFFF3E0) }
"Rosa" -> { appDark=Color(0xFF24121D); panelDark=Color(0xFF38202D); accentBlue=Color(0xFFF48FB1); textBright=Color(0xFFFFEAF1) }
"Oceano" -> { appDark=Color(0xFF071C2A); panelDark=Color(0xFF123348); accentBlue=Color(0xFF4DD0E1); textBright=Color(0xFFE1F7FA) }
"Cinza" -> { appDark=Color(0xFF17191C); panelDark=Color(0xFF292D32); accentBlue=Color(0xFFB0BEC5); textBright=Color(0xFFF0F2F4) }
"Turquesa" -> { appDark=Color(0xFF082422); panelDark=Color(0xFF123B38); accentBlue=Color(0xFF4DB6AC); textBright=Color(0xFFE0F2F1) }
"Dourado" -> { appDark=Color(0xFF251E0A); panelDark=Color(0xFF3B3014); accentBlue=Color(0xFFFFD54F); textBright=Color(0xFFFFF8E1) }
"Violeta" -> { appDark=Color(0xFF17102B); panelDark=Color(0xFF2A1C45); accentBlue=Color(0xFFB39DDB); textBright=Color(0xFFF3E5F5) }
"Grafite" -> { appDark=Color(0xFF101214); panelDark=Color(0xFF25282B); accentBlue=Color(0xFF90A4AE); textBright=Color(0xFFECEFF1) }
"Sonic" -> { appDark=Color(0xFF061C48); panelDark=Color(0xFF0D347A); accentBlue=Color(0xFFFFD600); textBright=Color(0xFFFFFFFF) }
else -> { appDark=Color(0xFF101820); panelDark=Color(0xFF1B2632); accentBlue=Color(0xFF42A5F5); textBright=Color(0xFFEAF2F8) }
} }

@Composable
fun FileManagerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (themeIsLight) lightColorScheme(
            primary = accentBlue,
            secondary = Color(0xFF00897B),
            background = appDark,
            surface = panelDark,
            onBackground = textBright,
            onSurface = textBright
        ) else darkColorScheme(
            primary = accentBlue,
            secondary = Color(0xFF80CBC4),
            background = appDark,
            surface = panelDark,
            onBackground = textBright,
            onSurface = textBright
        ),
        content = content
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileManagerHome() {
    val context = LocalContext.current
    val activity = context as ComponentActivity
    var currentFolder by remember { mutableStateOf(Environment.getExternalStorageDirectory()) }
    val openTabs = remember { mutableStateListOf(Environment.getExternalStorageDirectory().absolutePath) }
    var activeTabIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(currentFolder.absolutePath, activeTabIndex) { if (activeTabIndex in openTabs.indices) openTabs[activeTabIndex] = currentFolder.absolutePath }
    val folderStack = remember { mutableStateListOf<File>() }
    var refreshKey by remember { mutableIntStateOf(0) }
    var allFilesAccess by remember { mutableStateOf(hasAllFilesAccess()) }
    var searchText by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }
    var recursiveSearch by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<File?>(null) }
    var compressionSources by remember { mutableStateOf<List<File>>(emptyList()) }
    var compressionDialog by remember { mutableStateOf(false) }
    var bulkDeleteConfirm by remember { mutableStateOf(false) }
    var bulkRenameDialog by remember { mutableStateOf(false) }
    var bulkRenamePrefix by remember { mutableStateOf("") }
    var bulkRenameSuffix by remember { mutableStateOf("") }
    var renameText by remember { mutableStateOf("") }
    var createFolderDialog by remember { mutableStateOf(false) }
    var createTxtDialog by remember { mutableStateOf(false) }
    var newTxtName by remember { mutableStateOf("novo_arquivo.txt") }
    var newFolderName by remember { mutableStateOf("") }
    var viewerFile by remember { mutableStateOf<File?>(null) }
    var imageEditorFile by remember { mutableStateOf<File?>(null) }
    var hexEditorFile by remember { mutableStateOf<File?>(null) }
    var exeAnalyzerDialog by remember { mutableStateOf(false) }
    var exeAnalyzerReport by remember { mutableStateOf("Selecione exatamente um arquivo EXE na lista e abra esta ferramenta.") }
    var viewMode by remember { mutableStateOf(context.getSharedPreferences("fm_settings", 0).getString("view_mode", "Lista") ?: "Lista") }
    var sortMode by remember { mutableStateOf(context.getSharedPreferences("fm_settings", 0).getString("sort_mode", "Nome") ?: "Nome") }
    var fontScalePref by remember { mutableStateOf(context.getSharedPreferences("fm_settings", 0).getFloat("font_scale", 1f)) }
    var menuExpanded by remember { mutableStateOf(false) }
    val selectedFiles = remember { mutableStateListOf<File>() }
    val clipboardFiles = remember { mutableStateListOf<File>() }
    var clipboardCut by remember { mutableStateOf(false) }
    var transferInProgress by remember { mutableStateOf(false) }
    var transferProgress by remember { mutableIntStateOf(0) }
    var transferLabel by remember { mutableStateOf("") }
    var compactRows by remember { mutableStateOf(context.getSharedPreferences("fm_settings", 0).getBoolean("compact_rows", false)) }
    var showFileSize by remember { mutableStateOf(context.getSharedPreferences("fm_settings", 0).getBoolean("show_file_size", true)) }
    var editorFile by remember { mutableStateOf<File?>(null) }
    var editorText by remember { mutableStateOf("") }
    var archiveEditTarget by remember { mutableStateOf<Pair<File, String>?>(null) }
    var rootOutput by remember { mutableStateOf("") }
    var rootTerminalOpen by remember { mutableStateOf(false) }
    var rootCommand by remember { mutableStateOf("id") }
    var rarBrowseRoot by remember { mutableStateOf<File?>(null) }
    var rarBrowseCurrent by remember { mutableStateOf<File?>(null) }
    var showHidden by remember { mutableStateOf(context.getSharedPreferences("fm_settings", 0).getBoolean("show_hidden", false)) }
    val favoritePaths = remember { mutableStateListOf<String>().apply { addAll(context.getSharedPreferences("fm_settings", 0).getString("favorite_paths", "")?.split("\n")?.filter { it.isNotBlank() } ?: emptyList()) } }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()
    var settingsDialog by remember { mutableStateOf(false) }
    var backgroundUri by remember { mutableStateOf(context.getSharedPreferences("fm_settings", 0).getString("background_uri", null)) }
    var uiSounds by remember { mutableStateOf(context.getSharedPreferences("fm_settings", 0).getBoolean("ui_sounds", true)) }
    var soundVolume by remember { mutableFloatStateOf(context.getSharedPreferences("fm_settings", 0).getFloat("sound_volume", 1.5f)) }
    var appLanguage by remember { mutableStateOf(context.getSharedPreferences("fm_settings", 0).getString("app_language", "Português (Brasil)") ?: "Português (Brasil)") }
    var languageDialog by remember { mutableStateOf(false) }
    var backgroundMusicFile by remember { mutableStateOf<File?>(null) }
    var backgroundMusicPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var backgroundMusicPlaying by remember { mutableStateOf(false) }
    var backgroundMusicPosition by remember { mutableIntStateOf(0) }
    var backgroundMusicDuration by remember { mutableIntStateOf(0) }
    var hudOpacity by remember { mutableFloatStateOf(context.getSharedPreferences("fm_settings", 0).getFloat("hud_opacity", 0.88f).coerceIn(0.35f, 1f)) }
    var backgroundOpacity by remember { mutableFloatStateOf(context.getSharedPreferences("fm_settings", 0).getFloat("background_opacity", 0.72f)) }
    var ftpInfo by remember { mutableStateOf("FTP não iniciado • porta 2121") }
    var ftpControlOpen by remember { mutableStateOf(false) }
    var archiveBrowsingFile by remember { mutableStateOf<File?>(null) }
    var archiveBrowsingPath by remember { mutableStateOf("") }
    var isoBrowsingFile by remember { mutableStateOf<File?>(null) }
    var isoBrowsingPath by remember { mutableStateOf("") }

    // Botão voltar: fecha camadas abertas antes de navegar para a pasta anterior.
    BackHandler(enabled = drawerState.isOpen || settingsDialog || languageDialog || ftpControlOpen || rootTerminalOpen || editorFile != null || viewerFile != null || imageEditorFile != null || hexEditorFile != null || archiveBrowsingFile != null || isoBrowsingFile != null || rarBrowseCurrent != null || folderStack.isNotEmpty() || currentFolder.absolutePath != Environment.getExternalStorageDirectory().absolutePath || activeTabIndex > 0) {
        when {
            drawerState.isOpen -> coroutineScope.launch { drawerState.close() }
            languageDialog -> languageDialog = false
            settingsDialog -> settingsDialog = false
            ftpControlOpen -> ftpControlOpen = false
            rootTerminalOpen -> rootTerminalOpen = false
            editorFile != null -> { editorFile = null; archiveEditTarget = null }
            viewerFile != null -> viewerFile = null
            imageEditorFile != null -> imageEditorFile = null
            hexEditorFile != null -> hexEditorFile = null
            archiveBrowsingFile != null -> { if (archiveBrowsingPath.isNotEmpty()) { val parent = archiveBrowsingPath.substringBeforeLast("/", ""); archiveBrowsingPath = if (parent.isEmpty()) "" else "$parent/" } else { archiveBrowsingFile = null; archiveBrowsingPath = "" } }
            isoBrowsingFile != null -> { if (isoBrowsingPath.isNotEmpty()) { val p = isoBrowsingPath.trimEnd('/').substringBeforeLast("/", ""); isoBrowsingPath = if (p.isEmpty()) "" else "$p/" } else { isoBrowsingFile = null; isoBrowsingPath = "" } }
            rarBrowseCurrent != null && rarBrowseCurrent != rarBrowseRoot -> rarBrowseCurrent = rarBrowseCurrent?.parentFile
            rarBrowseCurrent != null -> { rarBrowseCurrent = null; rarBrowseRoot = null }
            folderStack.isNotEmpty() -> { currentFolder = folderStack.removeAt(folderStack.lastIndex); refreshKey++ }
            currentFolder.absolutePath != Environment.getExternalStorageDirectory().absolutePath -> { currentFolder = Environment.getExternalStorageDirectory(); refreshKey++ }
            activeTabIndex > 0 -> { activeTabIndex--; currentFolder = File(openTabs[activeTabIndex]); folderStack.clear(); refreshKey++ }
        }
    }

    fun startPaste() {
        if (transferInProgress || clipboardFiles.isEmpty()) return
        val sources = clipboardFiles.toList()
        val isCut = clipboardCut
        transferInProgress = true
        transferProgress = 0
        transferLabel = if (isCut) "Movendo ${sources.size} item(ns)…" else "Copiando ${sources.size} item(ns)…"
        Thread {
            var completed = 0L
            val total = sources.sumOf { calculateTotalBytes(it) }.coerceAtLeast(1L)
            var successCount = 0
            sources.forEach { source ->
                val ok = pasteFileWithProgress(source, currentFolder, isCut, { copiedBytes ->
                    val percent = ((completed + copiedBytes) * 100L / total).toInt().coerceIn(0, 100)
                    context.mainExecutor.execute { transferProgress = percent }
                })
                if (ok) successCount++
                completed += calculateTotalBytes(source)
            }
            context.mainExecutor.execute {
                transferInProgress = false
                transferProgress = 100
                transferLabel = "Concluído: $successCount/${sources.size} item(ns)"
                if (successCount == sources.size) { clipboardFiles.clear(); clipboardCut = false }
                Toast.makeText(context, transferLabel, Toast.LENGTH_LONG).show()
                refreshKey++
            }
        }.start()
    }

    val storagePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        allFilesAccess = hasAllFilesAccess()
        if (!allFilesAccess) Toast.makeText(context, "Permita o acesso ao armazenamento para navegar pelos arquivos.", Toast.LENGTH_LONG).show()
    }

    val allFilesAccessLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        allFilesAccess = hasAllFilesAccess()
        if (allFilesAccess) {
            currentFolder = Environment.getExternalStorageDirectory()
            folderStack.clear()
            refreshKey++
        }
    }

    fun requestStorageAccess() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                    data = Uri.parse("package:" + context.packageName)
                }
                allFilesAccessLauncher.launch(intent)
            } catch (_: Exception) {
                allFilesAccessLauncher.launch(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
            }
        } else {
            storagePermissionLauncher.launch(arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE))
        }
    }

    val backgroundPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
            backgroundUri = uri.toString()
            context.getSharedPreferences("fm_settings", 0).edit().putString("background_uri", backgroundUri).apply()
            Toast.makeText(context, "Imagem de fundo aplicada", Toast.LENGTH_SHORT).show()
        }
    }

    val rarPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            Toast.makeText(context, "Importando RAR para extração…", Toast.LENGTH_SHORT).show()
            Thread {
                try {
                    val input = context.contentResolver.openInputStream(uri) ?: error("Não foi possível abrir o arquivo")
                    val temp = File(context.cacheDir, "import_archive.rar")
                    input.use { source -> temp.outputStream().use { target -> source.copyTo(target) } }
                    val destination = File(currentFolder, temp.nameWithoutExtension + "_extraido")
                    destination.mkdirs()
                    Junrar.extract(temp, destination)
                    temp.delete()
                    context.mainExecutor.execute {
                        Toast.makeText(context, "RAR extraído em ${destination.name}", Toast.LENGTH_LONG).show()
                        refreshKey++
                    }
                } catch (e: Exception) {
                    context.mainExecutor.execute { Toast.makeText(context, "Erro ao extrair RAR: ${e.message}", Toast.LENGTH_LONG).show() }
                }
            }.start()
        }
    }

    val listedFiles by produceState(initialValue = emptyList<File>(), currentFolder, refreshKey, searchText, showHidden, recursiveSearch) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val found = if (recursiveSearch && searchText.isNotBlank()) {
                currentFolder.walkTopDown().filter { (showHidden || !it.name.startsWith(".")) && it.name.contains(searchText, ignoreCase = true) }.take(5000).toList()
            } else {
                (currentFolder.listFiles()?.toList() ?: emptyList()).filter { (showHidden || !it.name.startsWith(".")) && it.name.contains(searchText, ignoreCase = true) }
            }
            found.sortedWith(Comparator { a, b ->
                if (a.isDirectory != b.isDirectory) return@Comparator if (a.isDirectory) -1 else 1
                when (sortMode) {
                    "Tamanho" -> b.length().compareTo(a.length()).takeIf { it != 0 } ?: a.name.compareTo(b.name, ignoreCase = true)
                    "Data" -> b.lastModified().compareTo(a.lastModified()).takeIf { it != 0 } ?: a.name.compareTo(b.name, ignoreCase = true)
                    else -> a.name.compareTo(b.name, ignoreCase = true)
                }
            })
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(drawerContainerColor = appDark.copy(alpha = hudOpacity)) {
                AnimatedVisibility(
                    visible = drawerState.isOpen,
                    enter = fadeIn() + slideInHorizontally(initialOffsetX = { -it / 8 }),
                    exit = fadeOut() + slideOutHorizontally(targetOffsetX = { -it / 8 })
                ) {
                Column {
                Text("File Manager Ultimate", modifier = Modifier.padding(20.dp), style = MaterialTheme.typography.titleLarge)
                NavigationDrawerItem(label = { Text("Início • armazenamento") }, selected = false, icon = { Icon(Icons.Default.Home, null) }, onClick = { playUiSound(context, "select"); coroutineScope.launch { drawerState.close() }; currentFolder = Environment.getExternalStorageDirectory(); folderStack.clear(); refreshKey++ })
                NavigationDrawerItem(label = { Text("Lixeira • recuperar arquivos") }, selected = false, icon = { Icon(Icons.Default.Delete, null) }, onClick = { val trash = File(Environment.getExternalStorageDirectory(), ".fm_trash"); trash.mkdirs(); playUiSound(context, "select"); coroutineScope.launch { drawerState.close() }; folderStack.clear(); currentFolder = trash; refreshKey++ })
                favoritePaths.forEach { path -> NavigationDrawerItem(label = { Text("★ " + File(path).name.ifBlank { path }, maxLines = 1, overflow = TextOverflow.Ellipsis) }, selected = currentFolder.absolutePath == path, icon = { Icon(Icons.Default.Folder, null, tint = folderTint) }, onClick = { val target = File(path); if (target.isDirectory) { playUiSound(context, "select"); coroutineScope.launch { drawerState.close() }; folderStack.clear(); currentFolder = target; refreshKey++ } else Toast.makeText(context, "Pasta favorita não encontrada", Toast.LENGTH_SHORT).show() }) }
                NavigationDrawerItem(label = { Text("Configurações") }, selected = false, icon = { Icon(Icons.Default.Settings, null) }, onClick = { playUiSound(context, "select"); coroutineScope.launch { drawerState.close() }; settingsDialog = true })
                NavigationDrawerItem(label = { Text("Idiomas • $appLanguage") }, selected = false, icon = { Icon(Icons.Default.Settings, null) }, onClick = { playUiSound(context, "select"); coroutineScope.launch { drawerState.close() }; languageDialog = true })
                NavigationDrawerItem(label = { Text(if (showHidden) "Ocultos: mostrar (ligado)" else "Ocultos: mostrar (desligado)") }, selected = showHidden, icon = { Icon(Icons.Default.Visibility, null) }, onClick = { playUiSound(context, "select"); showHidden = !showHidden; context.getSharedPreferences("fm_settings", 0).edit().putBoolean("show_hidden", showHidden).apply(); refreshKey++ })
                Divider()
                Text("SERVIDOR FTP", modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp), style = MaterialTheme.typography.labelLarge, color = accentBlue)
                Text(ftpInfo, modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp), color = Color(0xFF9EADB9))
                NavigationDrawerItem(label = { Text("FTP • servidor e conexões") }, selected = false, icon = { Icon(Icons.Default.Wifi, null) }, onClick = { playUiSound(context, "select"); coroutineScope.launch { drawerState.close() }; ftpControlOpen = true })
                NavigationDrawerItem(label = { Text("Permissão de armazenamento") }, selected = false, icon = { Icon(Icons.Default.Storage, null) }, onClick = { playUiSound(context, "select"); coroutineScope.launch { drawerState.close() }; requestStorageAccess() })
                }
                }
            }
        }
    ) {
        Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("File Manager Ultimate", style = MaterialTheme.typography.titleMedium)
                        Text(currentFolder.absolutePath, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Color(0xFF9EADB9))
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { playUiSound(context, "lateralhud"); coroutineScope.launch { drawerState.open() } }) { Icon(Icons.Default.Home, contentDescription = "Painel lateral: configurações e FTP") }
                },
                actions = {
                    IconButton(onClick = { showSearch = !showSearch; if (!showSearch) searchText = "" }) {
                        Icon(Icons.Default.Search, contentDescription = "Pesquisar")
                    }
                    IconButton(onClick = { menuExpanded = true }) { Icon(Icons.Default.MoreVert, contentDescription = "Menu") }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(text = { Text("Abrir pasta atual em nova aba") }, onClick = { menuExpanded = false; openTabs.add(currentFolder.absolutePath); activeTabIndex = openTabs.lastIndex; Toast.makeText(context, "Nova aba criada", Toast.LENGTH_SHORT).show() })
                        DropdownMenuItem(text = { Text("Criar pasta") }, leadingIcon = { Icon(Icons.Default.CreateNewFolder, null) }, onClick = { menuExpanded = false; createFolderDialog = true })
                        DropdownMenuItem(text = { Text(if (favoritePaths.contains(currentFolder.absolutePath)) "★ Remover dos favoritos" else "★ Adicionar aos favoritos") }, onClick = { menuExpanded = false; val path = currentFolder.absolutePath; if (favoritePaths.contains(path)) favoritePaths.remove(path) else favoritePaths.add(path); context.getSharedPreferences("fm_settings", 0).edit().putString("favorite_paths", favoritePaths.joinToString("\n")).apply(); Toast.makeText(context, if (favoritePaths.contains(path)) "Pasta adicionada aos favoritos" else "Favorito removido", Toast.LENGTH_SHORT).show() })
                        DropdownMenuItem(text = { Text("Selecionar todos os arquivos") }, onClick = { menuExpanded = false; selectedFiles.clear(); selectedFiles.addAll(listedFiles) })
                        DropdownMenuItem(text = { Text("Limpar seleção") }, onClick = { menuExpanded = false; selectedFiles.clear() })
                        DropdownMenuItem(text = { Text("Criar arquivo TXT") }, onClick = { menuExpanded = false; newTxtName = "novo_arquivo.txt"; createTxtDialog = true })
                        DropdownMenuItem(text = { Text(if (clipboardCut) "Colar (mover)" else "Colar") }, onClick = { menuExpanded = false; startPaste() })
                        DropdownMenuItem(text = { Text("Abrir/importar RAR") }, leadingIcon = { Icon(Icons.Default.Archive, null) }, onClick = { menuExpanded = false; rarPicker.launch(arrayOf("application/vnd.rar", "application/x-rar-compressed", "*/*")) })
                        DropdownMenuItem(text = { Text("Permissão de armazenamento") }, leadingIcon = { Icon(Icons.Default.Storage, null) }, onClick = { menuExpanded = false; requestStorageAccess() })
                        DropdownMenuItem(text = { Text("Configurações") }, leadingIcon = { Icon(Icons.Default.Settings, null) }, onClick = { menuExpanded = false; settingsDialog = true })
                        
                        DropdownMenuItem(text = { Text("Analisador EXE → APK (experimental)") }, onClick = { menuExpanded = false; val exe = selectedFiles.singleOrNull(); if (exe == null || !exe.extension.equals("exe", true)) { Toast.makeText(context, "Selecione exatamente um arquivo .EXE antes de abrir o analisador.", Toast.LENGTH_LONG).show() } else { exeAnalyzerReport = analyzeWindowsExe(exe); exeAnalyzerDialog = true } })
                        DropdownMenuItem(text = { Text("Terminal ROOT") }, onClick = { menuExpanded = false; rootTerminalOpen = true })
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = appDark.copy(alpha = 0.32f), titleContentColor = textBright, navigationIconContentColor = textBright, actionIconContentColor = textBright)
            )
        },
        floatingActionButton = {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FloatingActionButton(onClick = { if (uiSounds) playUiSound(context); newTxtName = "novo_arquivo.txt"; createTxtDialog = true }, containerColor = accentBlue.copy(alpha = 0.78f), contentColor = Color.Black) {
                    Icon(Icons.Default.Edit, contentDescription = "Criar arquivo de texto")
                }
                FloatingActionButton(onClick = { if (uiSounds) playUiSound(context); newFolderName = ""; createFolderDialog = true }, containerColor = accentBlue, contentColor = Color.Black) {
                    Icon(Icons.Default.CreateNewFolder, contentDescription = "Criar pasta")
                }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            if (backgroundUri != null) {
                AndroidView(
                    factory = { ctx -> ImageView(ctx).apply { scaleType = ImageView.ScaleType.CENTER_CROP; alpha = backgroundOpacity } },
                    update = { view ->
                        try {
                            view.setImageURI(Uri.parse(backgroundUri))
                            view.alpha = backgroundOpacity
                        } catch (_: Exception) { view.setImageDrawable(null) }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
            Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).background(panelDark.copy(alpha = 0.65f)).padding(horizontal = 4.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                openTabs.forEachIndexed { index, path ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.background(if (index == activeTabIndex) accentBlue.copy(alpha = 0.25f) else Color.Transparent, RoundedCornerShape(8.dp)).padding(start = 5.dp, end = 1.dp)) {
                        TextButton(onClick = { activeTabIndex = index; val target = File(openTabs[index]); if (target.isDirectory) { currentFolder = target; folderStack.clear(); refreshKey++ } }, contentPadding = PaddingValues(horizontal = 7.dp, vertical = 0.dp)) { Text(File(path).name.ifBlank { "Início" }, maxLines = 1, overflow = TextOverflow.Ellipsis, color = if (index == activeTabIndex) accentBlue else textBright) }
                        IconButton(onClick = { if (openTabs.size > 1) { openTabs.removeAt(index); if (index < activeTabIndex) activeTabIndex--; else if (index == activeTabIndex) activeTabIndex = (index - 1).coerceAtLeast(0); currentFolder = File(openTabs[activeTabIndex]); folderStack.clear(); refreshKey++ } }, modifier = Modifier.size(28.dp)) { Text("×", color = Color(0xFF9EADB9)) }
                    }
                }
                IconButton(onClick = { openTabs.add(currentFolder.absolutePath); activeTabIndex = openTabs.lastIndex }) { Icon(Icons.Default.Add, contentDescription = "Nova aba", tint = accentBlue) }
            }
            if (transferInProgress || transferLabel.isNotBlank()) {
                Column(Modifier.fillMaxWidth().background(panelDark.copy(alpha = 0.32f)).padding(horizontal = 14.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(transferLabel, modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = textBright)
                        if (transferInProgress) Text("$transferProgress%", color = accentBlue, style = MaterialTheme.typography.labelMedium)
                        else TextButton(onClick = { transferLabel = "" }) { Text("Fechar") }
                    }
                    LinearProgressIndicator(progress = { transferProgress / 100f }, modifier = Modifier.fillMaxWidth())
                }
            }
            if (backgroundMusicFile != null) {
                Row(Modifier.fillMaxWidth().height(42.dp).background(panelDark.copy(alpha = 0.94f)).padding(horizontal = 4.dp, vertical = 1.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("♫", color = accentBlue, modifier = Modifier.padding(horizontal = 3.dp))
                    Text(backgroundMusicFile?.name ?: "Música", maxLines = 1, overflow = TextOverflow.Ellipsis, color = textBright, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                    IconButton(modifier = Modifier.size(34.dp), onClick = { backgroundMusicPlayer?.let { if (it.isPlaying) { it.pause(); backgroundMusicPlaying = false } else { it.start(); backgroundMusicPlaying = true } } }) { Text(if (backgroundMusicPlaying) "Ⅱ" else "▶", color = accentBlue) }
                    IconButton(modifier = Modifier.size(34.dp), onClick = { backgroundMusicPlayer?.seekTo((backgroundMusicPosition - 10000).coerceAtLeast(0)); backgroundMusicPosition = (backgroundMusicPosition - 10000).coerceAtLeast(0) }) { Text("−10", color = accentBlue, style = MaterialTheme.typography.labelSmall) }
                    IconButton(modifier = Modifier.size(34.dp), onClick = { backgroundMusicPlayer?.seekTo((backgroundMusicPosition + 10000).coerceAtMost(backgroundMusicDuration)); backgroundMusicPosition = (backgroundMusicPosition + 10000).coerceAtMost(backgroundMusicDuration) }) { Text("+10", color = accentBlue, style = MaterialTheme.typography.labelSmall) }
                    IconButton(modifier = Modifier.size(34.dp), onClick = { backgroundMusicPlayer?.stop(); backgroundMusicPlayer?.release(); backgroundMusicPlayer = null; backgroundMusicFile = null; backgroundMusicPlaying = false }) { Text("×", color = accentBlue) }
                }
            }
            if (showSearch) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
                    OutlinedTextField(value = searchText, onValueChange = { searchText = it }, modifier = Modifier.fillMaxWidth(), placeholder = { Text(if (recursiveSearch) "Pesquisar nesta pasta e subpastas…" else "Pesquisar nesta pasta…") }, singleLine = true)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Incluir subpastas na pesquisa", modifier = Modifier.weight(1f), color = textBright)
                        Switch(checked = recursiveSearch, onCheckedChange = { recursiveSearch = it })
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().background(panelDark).padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (folderStack.isEmpty()) "Armazenamento interno" else "‹  Voltar uma pasta",
                    color = accentBlue,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.clickable {
                        playUiSound(context, "back")
                        if (folderStack.isNotEmpty()) {
                            currentFolder = folderStack.removeAt(folderStack.lastIndex)
                            refreshKey++
                        } else {
                            currentFolder = Environment.getExternalStorageDirectory()
                            refreshKey++
                        }
                    }
                )
                Spacer(Modifier.weight(1f))
                Text("${listedFiles.size} itens", color = Color(0xFF9EADB9), style = MaterialTheme.typography.labelSmall)
            }
            if (selectedFiles.isNotEmpty() || clipboardFiles.isNotEmpty()) {
                Row(Modifier.fillMaxWidth().heightIn(max = 46.dp).horizontalScroll(androidx.compose.foundation.rememberScrollState()).background(panelDark).padding(horizontal = 4.dp, vertical = 1.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (selectedFiles.isNotEmpty()) {
                        Text("${selectedFiles.size} selecionado(s)", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                        TextButton(enabled = !transferInProgress, onClick = { selectedFiles.clear(); selectedFiles.addAll(listedFiles) }) { Text("Tudo") }
                        TextButton(enabled = !transferInProgress, onClick = { clipboardFiles.clear(); clipboardFiles.addAll(selectedFiles); clipboardCut = false; selectedFiles.clear(); transferLabel = "Copiado para a área de transferência"; playUiSound(context, "select") }) { Text("Copiar") }
                        TextButton(enabled = !transferInProgress, onClick = { clipboardFiles.clear(); clipboardFiles.addAll(selectedFiles); clipboardCut = true; selectedFiles.clear(); transferLabel = "Recortado para mover"; playUiSound(context, "select") }) { Text("Recortar") }
                        TextButton(enabled = !transferInProgress, onClick = { bulkRenameDialog = true }) { Text("Renomear lote") }
                        TextButton(enabled = !transferInProgress, onClick = { bulkDeleteConfirm = true }) { Text("Excluir") }
                        TextButton(enabled = !transferInProgress, onClick = { compressionSources = selectedFiles.toList(); compressionDialog = true }) { Text("Compactar") }
                        TextButton(onClick = { selectedFiles.clear() }) { Text("Limpar") }
                    } else {
                        Text("${clipboardFiles.size} item(ns) na área • ${if (clipboardCut) "mover" else "copiar"}", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall)
                    }
                    if (clipboardFiles.isNotEmpty()) Button(enabled = !transferInProgress, onClick = { startPaste() }) { Text("Colar aqui") }
                }
            }

            if (!allFilesAccess) {
                Card(
                    Modifier.fillMaxWidth().padding(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF263746)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Acesso ao armazenamento", style = MaterialTheme.typography.titleMedium, color = textBright)
                        Text("Para visualizar pastas e arquivos de todo o armazenamento interno, habilite “Permitir gerenciamento de todos os arquivos” nas configurações do Android.", color = Color(0xFFCFD8DC))
                        Button(onClick = { requestStorageAccess() }) { Text("Conceder acesso") }
                    }
                }
            }

            if (listedFiles.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(if (allFilesAccess) "Pasta vazia" else "Ative a permissão para começar", color = Color(0xFF9EADB9))
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 90.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(listedFiles, key = { it.absolutePath }) { file ->
                        FileRow(
                            file = file,
                            onOpen = {
                                playUiSound(context, "enter")
                                if (selectedFiles.isNotEmpty()) {
                                    selectedFiles.clear()
                                    Toast.makeText(context, "Seleção encerrada", Toast.LENGTH_SHORT).show()
                                }
                                if (file.isDirectory) {
                                    folderStack.add(currentFolder)
                                    currentFolder = file
                                    refreshKey++
                                } else if (file.extension.lowercase() in MEGADRIVE_BINARY_EXTENSIONS || file.extension.equals("obj", true)) {
                                    hexEditorFile = file
                                } else if (isEditableTextFile(file)) {
                                    if (file.length() <= 65536L) {
                                        try {
                                            val loadedText = readTextFileSafely(file)
                                            editorFile = file
                                            editorText = loadedText
                                        } catch (e: Exception) {
                                            Toast.makeText(context, "Não foi possível abrir texto: ${e.message}", Toast.LENGTH_LONG).show()
                                        }
                                    } else {
                                        Toast.makeText(context, "Arquivo texto muito grande (${readableSize(file.length())}). Limite seguro: 64 KB.", Toast.LENGTH_LONG).show()
                                    }
                                } else if (file.extension.lowercase() in listOf("mp3","ogg","wav","m4a","flac","aac","wma","opus","amr","aiff","aif","ape","mpc","3ga","ac3","eac3","dts","mka","mid","midi","mod","xm","it","s3m","m4b","caf","au","snd","voc")) {
                                    backgroundMusicFile = file
                                } else if (file.extension.lowercase() in listOf("png","jpg","jpeg","gif","bmp","webp","ico","tif","tiff","heic","heif","avif","jpe","jfif","pjpeg","pjp","psd","raw","dng","cr2","nef","arw","orf","rw2","svg","mp4","mkv","webm","3gp","mov","avi","m4v","mpeg","mpg","mpe","mpv","m2v","ts","mts","m2ts","vob","ogv","flv","wmv","asf","f4v","divx","xvid","mid","midi")) {
                                    viewerFile = file
                                } else if (file.extension.equals("iso", true)) { isoBrowsingFile = file; isoBrowsingPath = ""
                                } else if (file.extension.lowercase() in listOf("zip","rar","7z","tar","tgz","gz","bz2","xz","txz","jar","war","ear","apk","ar","cpio")) {
                                    if (file.extension.equals("zip", true) || file.extension.equals("jar", true) || file.extension.equals("apk", true)) { archiveBrowsingFile = file; archiveBrowsingPath = "" } else if (file.extension.equals("rar", true)) { val cacheRoot = File(context.cacheDir, "rar_browse_" + file.nameWithoutExtension); Thread { try { cacheRoot.deleteRecursively(); cacheRoot.mkdirs(); Junrar.extract(file, cacheRoot); context.mainExecutor.execute { rarBrowseRoot = cacheRoot; rarBrowseCurrent = cacheRoot } } catch (e: Exception) { context.mainExecutor.execute { Toast.makeText(context, "Erro ao abrir RAR: ${e.message}", Toast.LENGTH_LONG).show() } } }.start() } else extractRarFile(context, file, currentFolder) { message -> Toast.makeText(context, message, Toast.LENGTH_LONG).show(); refreshKey++ }
                                } else {
                                    // Sempre abrir internamente: formatos desconhecidos vão para o visualizador hexadecimal.
                                    hexEditorFile = file
                                }
                            },
                            onRename = { renameTarget = file; renameText = file.name },
                            onEdit = { if (file.length() <= 65536L) { try { editorText = readTextFileSafely(file); editorFile = file } catch (e: Exception) { Toast.makeText(context, "Não foi possível abrir texto: ${e.message}", Toast.LENGTH_LONG).show() } } else Toast.makeText(context, "Arquivo muito grande (${readableSize(file.length())}). Limite seguro: 64 KB.", Toast.LENGTH_LONG).show() },
                            onHex = { hexEditorFile = file },
                            selected = selectedFiles.contains(file),
                            selectionMode = selectedFiles.isNotEmpty(),
                            onToggleSelection = { playUiSound(context, "select"); if (selectedFiles.contains(file)) selectedFiles.remove(file) else selectedFiles.add(file) },
                            compactRows = compactRows,
                            showFileSize = showFileSize,
                            fontScalePref = fontScalePref,
                            onCopy = { clipboardFiles.clear(); clipboardFiles.add(file); clipboardCut = false; transferLabel = "Copiado: ${file.name}" },
                            onCut = { clipboardFiles.clear(); clipboardFiles.add(file); clipboardCut = true; transferLabel = "Recortado: ${file.name}" },
                            onZip = { playUiSound(context, "compress"); compressionSources = listOf(file); compressionDialog = true },
                            onDelete = {
                                Thread { val moved = moveToTrash(file); context.mainExecutor.execute { Toast.makeText(context, if (moved) "Item enviado para a Lixeira" else "Não foi possível mover para a Lixeira", Toast.LENGTH_SHORT).show(); refreshKey++ } }.start()
                            },
                            onExtract = {
                                playUiSound(context, "extract")
                                extractRarFile(context, file, currentFolder) { message ->
                                    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                                    refreshKey++
                                }
                            }
                        )
                    }
                }
            }
        }
    }
    }



    if (exeAnalyzerDialog) {
        AlertDialog(
            onDismissRequest = { exeAnalyzerDialog = false },
            title = { Text("Analisador EXE → APK") },
            text = {
                Column(modifier = Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState())) {
                    Text(exeAnalyzerReport)
                    Spacer(Modifier.height(10.dp))
                    Text("Aviso: análise de EXE não converte automaticamente o programa em APK. Para execução Android é necessário portar/reimplementar o código ou usar camada de compatibilidade/virtualização apropriada.", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { TextButton(onClick = { exeAnalyzerDialog = false }) { Text("Fechar") } }
        )
    }

    if (bulkRenameDialog) {
        AlertDialog(
            onDismissRequest = { bulkRenameDialog = false },
            title = { Text("Renomear em lote") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Adiciona prefixo/sufixo aos ${selectedFiles.size} itens selecionados. A extensão dos arquivos é preservada.")
                    OutlinedTextField(value = bulkRenamePrefix, onValueChange = { bulkRenamePrefix = it }, label = { Text("Prefixo") }, singleLine = true)
                    OutlinedTextField(value = bulkRenameSuffix, onValueChange = { bulkRenameSuffix = it }, label = { Text("Sufixo") }, singleLine = true)
                    Text("Exemplo: foto + _backup + .jpg → foto_backup.jpg", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(enabled = (bulkRenamePrefix.isNotEmpty() || bulkRenameSuffix.isNotEmpty()) && !transferInProgress, onClick = {
                    bulkRenameDialog = false
                    val items = selectedFiles.toList()
                    val prefix = bulkRenamePrefix
                    val suffix = bulkRenameSuffix
                    transferInProgress = true
                    transferLabel = "Renomeando ${items.size} itens…"
                    Thread {
                        var successes = 0
                        var failures = 0
                        items.forEach { item ->
                            val extension = if (item.isDirectory) "" else item.extension.takeIf { it.isNotBlank() }?.let { ".$it" } ?: ""
                            val stem = if (item.isDirectory || extension.isEmpty()) item.name else item.name.removeSuffix(extension)
                            val destination = File(item.parentFile, prefix + stem + suffix + extension)
                            if (destination.absolutePath != item.absolutePath && !destination.exists() && item.renameTo(destination)) successes++ else failures++
                        }
                        context.mainExecutor.execute {
                            transferInProgress = false
                            transferLabel = "Renomeação: $successes sucesso(s), $failures falha(s)"
                            selectedFiles.clear()
                            refreshKey++
                            Toast.makeText(context, transferLabel, Toast.LENGTH_LONG).show()
                        }
                    }.start()
                }) { Text("Renomear") }
            },
            dismissButton = { TextButton(onClick = { bulkRenameDialog = false }) { Text("Cancelar") } }
        )
    }

    if (bulkDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { bulkDeleteConfirm = false },
            title = { Text("Excluir itens selecionados?") },
            text = { Text("Os ${selectedFiles.size} item(ns) serão enviados para a Lixeira, podendo ser recuperados manualmente.") },
            confirmButton = { TextButton(onClick = { bulkDeleteConfirm = false; val chosen = selectedFiles.toList(); Thread { val ok = chosen.all { moveToTrash(it) }; context.mainExecutor.execute { selectedFiles.clear(); refreshKey++; Toast.makeText(context, if (ok) "Itens enviados para a Lixeira" else "Falha parcial ao mover para Lixeira", Toast.LENGTH_LONG).show() } }.start() }) { Text("Enviar para Lixeira") } },
            dismissButton = { TextButton(onClick = { bulkDeleteConfirm = false }) { Text("Cancelar") } }
        )
    }

    if (compressionDialog && compressionSources.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { compressionDialog = false; compressionSources = emptyList() },
            title = { Text("Compactar arquivos") },
            text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${compressionSources.size} item(ns) selecionado(s)")
                listOf("ZIP", "TAR", "TAR.GZ", "TAR.BZ2", "TAR.XZ").forEach { format ->
                    OutlinedButton(modifier = Modifier.fillMaxWidth(), onClick = {
                        val sources = compressionSources.toList()
                        compressionDialog = false; compressionSources = emptyList()
                        Thread {
                            val suffix = format.lowercase()
                            val stem = if (sources.size == 1) sources.first().name else "selecionados_${System.currentTimeMillis()}"
                            val out = File(currentFolder, "$stem.$suffix")
                            val ok = compressFiles(sources, out, format)
                            context.mainExecutor.execute { selectedFiles.clear(); refreshKey++; Toast.makeText(context, if (ok) "Arquivo criado: ${out.name}" else "Falha ao compactar", Toast.LENGTH_LONG).show() }
                        }.start()
                    }) { Text(format) }
                }
            } },
            confirmButton = { TextButton(onClick = { compressionDialog = false; compressionSources = emptyList() }) { Text("Cancelar") } }
        )
    }

    if (ftpControlOpen) {
        FtpControlDialog(onDismiss = { ftpControlOpen = false })
    }
    
    if (rarBrowseCurrent != null) {
        val browseFolder = rarBrowseCurrent!!
        val children = remember(browseFolder) { browseFolder.listFiles()?.sortedWith(compareBy<File> { !it.isDirectory }.thenBy { it.name.lowercase() }) ?: emptyList() }
        Dialog(onDismissRequest = { rarBrowseRoot = null; rarBrowseCurrent = null }, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
            Column(Modifier.fillMaxSize().background(appDark).padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("RAR • ${browseFolder.name}", color = textBright, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = { playUiSound(context, "exit"); rarBrowseRoot = null; rarBrowseCurrent = null }) { Text("Fechar") }
                }
                Text(browseFolder.absolutePath, color = Color(0xFF9EADB9), style = MaterialTheme.typography.labelSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(enabled = browseFolder.parentFile != null && browseFolder != rarBrowseRoot, onClick = { playUiSound(context, "back"); rarBrowseCurrent = browseFolder.parentFile }) { Text("← Voltar") }
                    Button(enabled = clipboardFiles.isNotEmpty() && !transferInProgress, onClick = { val sources = clipboardFiles.toList(); val cut = clipboardCut; Thread { var ok = 0; sources.forEach { source -> if (pasteFileWithProgress(source, browseFolder, cut) {}) ok++ }; context.mainExecutor.execute { if (ok == sources.size) { clipboardFiles.clear(); clipboardCut = false; Toast.makeText(context, "Colado nesta pasta ($ok item(ns)).", Toast.LENGTH_LONG).show() } else Toast.makeText(context, "Colagem parcial: $ok/${sources.size}.", Toast.LENGTH_LONG).show() } }.start() }) { Text(if (clipboardCut) "Colar aqui • mover" else "Colar aqui") }
                }
                Divider(color = Color(0xFF45515D), modifier = Modifier.padding(vertical = 8.dp))
                LazyColumn(Modifier.weight(1f)) {
                    items(children, key = { it.absolutePath }) { item ->
                        var expanded by remember(item.absolutePath) { mutableStateOf(false) }
                        Row(Modifier.fillMaxWidth().background(panelDark, RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                            Row(Modifier.weight(1f).clickable { playUiSound(context, "enter"); if (item.isDirectory) rarBrowseCurrent = item else openFile(context, item) }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(if (item.isDirectory) Icons.Default.Folder else Icons.Default.InsertDriveFile, null, tint = if (item.isDirectory) folderTint else accentBlue)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) { Text(item.name, color = textBright, maxLines = 1, overflow = TextOverflow.Ellipsis); Text(if (item.isDirectory) "Pasta" else readableSize(item.length()), color = Color(0xFF9EADB9), style = MaterialTheme.typography.labelSmall) }
                                Text("Abrir", color = accentBlue, style = MaterialTheme.typography.labelSmall)
                            }
                            Box { IconButton(onClick = { expanded = true }) { Icon(Icons.Default.MoreVert, null, tint = accentBlue) }; DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                DropdownMenuItem(text = { Text("Abrir") }, onClick = { expanded = false; if (item.isDirectory) rarBrowseCurrent = item else openFile(context, item) })
                                DropdownMenuItem(text = { Text("Copiar • área de transferência") }, onClick = { expanded = false; clipboardFiles.clear(); clipboardFiles.add(item); clipboardCut = false; Toast.makeText(context, "Copiado. Navegue ao destino e toque em Colar aqui.", Toast.LENGTH_LONG).show() })
                                DropdownMenuItem(text = { Text("Recortar • área de transferência") }, onClick = { expanded = false; clipboardFiles.clear(); clipboardFiles.add(item); clipboardCut = true; Toast.makeText(context, "Recortado. Escolha o destino e toque em Colar aqui.", Toast.LENGTH_LONG).show() })
                            } }
                        }
                    }
                }
            }
        }
    }
    
    if (rootTerminalOpen) {
        AlertDialog(
            onDismissRequest = { rootTerminalOpen = false },
            title = { Text("Terminal ROOT • comando") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = rootCommand,
                        onValueChange = { rootCommand = it },
                        label = { Text("Comando executado com su -c") },
                        singleLine = false
                    )
                    Text("ROOT deve estar autorizado. ADB Wi-Fi pode expor depuração na rede; use rede confiável.", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { try { context.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)) } catch (e: Exception) { rootOutput = "Erro ao abrir opções dev: " + e.message } }) { Text("USB / opções dev") }
                        Button(onClick = {
                            Thread {
                                val result = try {
                                    val process = Runtime.getRuntime().exec(arrayOf("su", "-c", "setprop service.adb.tcp.port 5555; stop adbd; start adbd"))
                                    val out = process.inputStream.bufferedReader().readText()
                                    val err = process.errorStream.bufferedReader().readText()
                                    process.waitFor()
                                    (out + err).ifBlank { "ADB Wi-Fi command executed; port 5555." }
                                } catch (e: Exception) { "ADB Wi-Fi ROOT error: " + e.message }
                                context.mainExecutor.execute { rootOutput = result }
                            }.start()
                        }) { Text("ADB Wi-Fi ROOT") }
                    }
                    if (rootOutput.isNotBlank()) {
                        Text(rootOutput, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val command = rootCommand.trim()
                    Thread {
                        val result = try {
                            val process = Runtime.getRuntime().exec(arrayOf("su", "-c", command))
                            val out = process.inputStream.bufferedReader().readText()
                            val err = process.errorStream.bufferedReader().readText()
                            process.waitFor()
                            val combined = out + (if (err.isBlank()) "" else "\\n" + err)
                            combined.ifBlank { "Comando terminou sem saída." }
                        } catch (e: Exception) {
                            "ROOT indisponível/negado: ${e.message}"
                        }
                        context.mainExecutor.execute { rootOutput = result }
                    }.start()
                }) { Text("Executar") }
            },
            dismissButton = {
                TextButton(onClick = { rootTerminalOpen = false }) { Text("Fechar") }
            }
        )
    }

    if (isoBrowsingFile != null) {
        val isoFile = isoBrowsingFile!!
        BackHandler(enabled = true) {
            val p = isoBrowsingPath.trimEnd('/').substringBeforeLast("/", "")
            if (isoBrowsingPath.isNotEmpty()) isoBrowsingPath = if (p.isEmpty()) "" else "$p/"
            else { isoBrowsingFile = null; isoBrowsingPath = "" }
        }
        val entries = remember(isoFile, isoBrowsingPath) { try { listIsoDirectory(isoFile, isoBrowsingPath) } catch (_: Exception) { emptyList() } }
        AlertDialog(
            modifier = Modifier.fillMaxSize(), shape = RoundedCornerShape(0.dp), containerColor = appDark,
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
            onDismissRequest = { isoBrowsingFile = null; isoBrowsingPath = "" },
            title = { Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isoBrowsingPath.isNotEmpty()) TextButton(onClick = { val p = isoBrowsingPath.trimEnd('/').substringBeforeLast("/", ""); isoBrowsingPath = if (p.isEmpty()) "" else "$p/" }) { Text("← Voltar") }
                    Text(isoFile.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text("/" + isoBrowsingPath, style = MaterialTheme.typography.labelSmall, color = Color(0xFF9EADB9))
            } },
            text = { Column(Modifier.fillMaxWidth().fillMaxHeight().verticalScroll(rememberScrollState())) {
                if (entries.isEmpty()) Text("Pasta vazia ou ISO não compatível.")
                entries.forEach { entry ->
                    Row(Modifier.fillMaxWidth().padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text((if (entry.isDirectory) "📁 " else "📄 ") + entry.name, Modifier.weight(1f).clickable {
                            if (entry.isDirectory) isoBrowsingPath += entry.name.trimEnd('/') + "/"
                            else Thread { try {
                                val tmp = File(context.cacheDir, "iso_preview_" + System.nanoTime() + "_" + entry.name.substringAfterLast('/'))
                                extractIsoEntry(isoFile, entry, tmp)
                                context.mainExecutor.execute { openFile(context, tmp) }
                            } catch (e: Exception) { context.mainExecutor.execute { Toast.makeText(context, "Erro ISO: " + e.message, Toast.LENGTH_LONG).show() } } }.start()
                        })
                        if (!entry.isDirectory) TextButton(onClick = { Thread { try {
                            val target = File(currentFolder, entry.name.substringAfterLast('/'))
                            extractIsoEntry(isoFile, entry, target)
                            context.mainExecutor.execute { Toast.makeText(context, "Extraído: " + target.name, Toast.LENGTH_SHORT).show(); refreshKey++ }
                        } catch (e: Exception) { context.mainExecutor.execute { Toast.makeText(context, "Falha: " + e.message, Toast.LENGTH_LONG).show() } } }.start() }) { Text("Extrair") }
                    }
                }
            } },
            confirmButton = { TextButton(onClick = { isoBrowsingFile = null; isoBrowsingPath = "" }) { Text("Fechar") } },
            dismissButton = { TextButton(onClick = { Thread { try {
                val dest = File(currentFolder, isoFile.nameWithoutExtension + "_ISO")
                extractIsoDirectory(isoFile, "", dest)
                context.mainExecutor.execute { Toast.makeText(context, "ISO extraída para " + dest.name, Toast.LENGTH_LONG).show(); refreshKey++ }
            } catch (e: Exception) { context.mainExecutor.execute { Toast.makeText(context, "Erro extração: " + e.message, Toast.LENGTH_LONG).show() } } }.start() }) { Text("Extrair tudo") } }
        )
    }

    if (archiveBrowsingFile != null) {
        // BackHandler local ao navegador de ZIP: intercepta o voltar do sistema antes
        // do dismiss do Dialog e sobe um nível; na raiz, fecha o arquivo compactado.
        BackHandler(enabled = true) {
            val normalized = archiveBrowsingPath.trimEnd('/')
            if (normalized.isNotEmpty()) {
                val slash = normalized.lastIndexOf('/')
                archiveBrowsingPath = if (slash >= 0) normalized.substring(0, slash + 1) else ""
            } else {
                archiveBrowsingFile = null
                archiveBrowsingPath = ""
            }
        }
        val archive = archiveBrowsingFile!!
        var entryMenu by remember { mutableStateOf<String?>(null) }
        var destinationDialogEntry by remember { mutableStateOf<String?>(null) }
        var destinationPath by remember { mutableStateOf(currentFolder.absolutePath) }
        var archiveRenameTarget by remember(archive) { mutableStateOf<String?>(null) }
        var archiveRenameText by remember(archive) { mutableStateOf("") }
        var archiveDeleteTarget by remember(archive) { mutableStateOf<String?>(null) }
        val zipEntries = remember(archive, archiveBrowsingPath) {
            try {
                java.util.zip.ZipFile(archive).use { zip ->
                    zip.entries().toList()
                        .filter { it.name.startsWith(archiveBrowsingPath) && it.name != archiveBrowsingPath }
                        .mapNotNull { entry ->
                            val rest = entry.name.removePrefix(archiveBrowsingPath)
                            val part = rest.substringBefore('/')
                            if (part.isBlank()) null
                            else (if (rest.contains('/') || entry.isDirectory) "DIR" else "FILE") to part
                        }
                        .distinct()
                        .sortedWith(compareBy<Pair<String, String>> { it.first != "DIR" }.thenBy { it.second.lowercase() })
                }
            } catch (_: Exception) { emptyList() }
        }
        AlertDialog(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(0.dp),
            containerColor = appDark,
            tonalElevation = 0.dp,
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
            onDismissRequest = { archiveBrowsingFile = null },
            title = {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (archiveBrowsingPath.isNotEmpty()) {
                            TextButton(onClick = {
                                playUiSound(context, "back")
                                val normalized = archiveBrowsingPath.trimEnd('/')
                                val slash = normalized.lastIndexOf('/')
                                archiveBrowsingPath = if (slash >= 0) normalized.substring(0, slash + 1) else ""
                            }) { Text("← Voltar") }
                        }
                        Text(archive.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text("/" + archiveBrowsingPath, style = MaterialTheme.typography.labelSmall, color = Color(0xFF9EADB9))
                }
            },
            text = {
                Column(Modifier.fillMaxWidth().fillMaxHeight().verticalScroll(androidx.compose.foundation.rememberScrollState())) {
                    if (zipEntries.isEmpty()) {
                        Text("Esta pasta está vazia", modifier = Modifier.padding(12.dp))
                    } else {
                        zipEntries.forEach { (kind, name) ->
                            val entryPath = archiveBrowsingPath + name + if (kind == "DIR") "/" else ""
                            var itemMenuExpanded by remember(entryPath) { mutableStateOf(false) }
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 2.dp).background(panelDark, RoundedCornerShape(8.dp)).padding(start = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    Modifier.weight(1f).clickable {
                                        if (kind == "DIR") {
                                            playUiSound(context, "enter")
                                            archiveBrowsingPath = entryPath
                                        } else {
                                            Thread {
                                                try {
                                                    val entryPathForOpen = archiveBrowsingPath + name
                                                    val extracted = File(context.cacheDir, "archive_preview_" + entryPathForOpen.replace('/', '_'))
                                                    java.util.zip.ZipFile(archive).use { zip ->
                                                        val entry = zip.getEntry(entryPathForOpen) ?: error("Entrada não encontrada")
                                                        zip.getInputStream(entry).use { input -> extracted.outputStream().use { output -> input.copyTo(output) } }
                                                    }
                                                    context.mainExecutor.execute {
                                                        if (isEditableTextFile(extracted) && extracted.length() <= 262144L) {
                                                            archiveEditTarget = archive to entryPathForOpen
                                                            editorFile = extracted
                                                            editorText = try { extracted.readText(Charsets.UTF_8) } catch (_: Exception) { extracted.readText() }
                                                        } else openFile(context, extracted)
                                                    }
                                                } catch (e: Exception) {
                                                    context.mainExecutor.execute { Toast.makeText(context, "Não foi possível abrir: ${e.message}", Toast.LENGTH_LONG).show() }
                                                }
                                            }.start()
                                        }
                                    }.padding(vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(if (kind == "DIR") Icons.Default.Folder else Icons.Default.InsertDriveFile, contentDescription = null, tint = if (kind == "DIR") folderTint else accentBlue)
                                    Spacer(Modifier.width(8.dp))
                                    Text(name, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, color = textBright)
                                    Text("Abrir", color = accentBlue, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 6.dp))
                                }
                                Box {
                                    IconButton(onClick = { itemMenuExpanded = true }) {
                                        Icon(Icons.Default.MoreVert, contentDescription = "Ações para $name", tint = accentBlue)
                                    }
                                    DropdownMenu(expanded = itemMenuExpanded, onDismissRequest = { itemMenuExpanded = false }) {
                                        DropdownMenuItem(text = { Text("Abrir") }, onClick = {
                                            itemMenuExpanded = false
                                            if (kind == "DIR") archiveBrowsingPath = entryPath
                                            else Thread {
                                                try {
                                                    val entryPathForOpen = archiveBrowsingPath + name
                                                    val extracted = File(context.cacheDir, "archive_preview_" + entryPathForOpen.replace('/', '_'))
                                                    java.util.zip.ZipFile(archive).use { zip ->
                                                        val entry = zip.getEntry(entryPathForOpen) ?: error("Entrada não encontrada")
                                                        zip.getInputStream(entry).use { input -> extracted.outputStream().use { output -> input.copyTo(output) } }
                                                    }
                                                    context.mainExecutor.execute {
                                                        if (isEditableTextFile(extracted) && extracted.length() <= 262144L) {
                                                            archiveEditTarget = archive to entryPathForOpen
                                                            editorFile = extracted
                                                            editorText = try { extracted.readText(Charsets.UTF_8) } catch (_: Exception) { extracted.readText() }
                                                        } else openFile(context, extracted)
                                                    }
                                                } catch (e: Exception) { context.mainExecutor.execute { Toast.makeText(context, "Falha ao abrir: ${e.message}", Toast.LENGTH_LONG).show() } }
                                            }.start()
                                        })
                                        DropdownMenuItem(text = { Text("Renomear dentro do ZIP") }, onClick = { itemMenuExpanded = false; archiveRenameTarget = entryPath; archiveRenameText = name })
                                        DropdownMenuItem(text = { Text("Excluir do ZIP") }, onClick = { itemMenuExpanded = false; archiveDeleteTarget = entryPath })
                                        if (kind == "FILE") {
                                            DropdownMenuItem(text = { Text("Copiar • área de transferência") }, onClick = {
                                                itemMenuExpanded = false
                                                Thread {
                                                    try {
                                                        val staged = File(context.cacheDir, "fm_archive_clip_" + System.nanoTime() + "_" + name)
                                                        java.util.zip.ZipFile(archive).use { zip ->
                                                            val entry = zip.getEntry(archiveBrowsingPath + name) ?: error("Entrada não encontrada")
                                                            zip.getInputStream(entry).use { input -> staged.outputStream().use { output -> input.copyTo(output) } }
                                                        }
                                                        context.mainExecutor.execute { clipboardFiles.clear(); clipboardFiles.add(staged); clipboardCut = false; Toast.makeText(context, "Item preparado. Navegue até o destino e toque em Colar aqui.", Toast.LENGTH_LONG).show() }
                                                    } catch (e: Exception) { context.mainExecutor.execute { Toast.makeText(context, "Falha ao preparar cópia: ${e.message}", Toast.LENGTH_LONG).show() } }
                                                }.start()
                                            })
                                            DropdownMenuItem(text = { Text("Recortar • área de transferência") }, onClick = {
                                                itemMenuExpanded = false
                                                Thread {
                                                    try {
                                                        val staged = File(context.cacheDir, "fm_archive_cut_" + System.nanoTime() + "_" + name)
                                                        java.util.zip.ZipFile(archive).use { zip ->
                                                            val entry = zip.getEntry(archiveBrowsingPath + name) ?: error("Entrada não encontrada")
                                                            zip.getInputStream(entry).use { input -> staged.outputStream().use { output -> input.copyTo(output) } }
                                                        }
                                                        context.mainExecutor.execute { clipboardFiles.clear(); clipboardFiles.add(staged); clipboardCut = true; Toast.makeText(context, "Item preparado para mover. Escolha o destino e toque em Colar aqui.", Toast.LENGTH_LONG).show() }
                                                    } catch (e: Exception) { context.mainExecutor.execute { Toast.makeText(context, "Falha ao preparar recorte: ${e.message}", Toast.LENGTH_LONG).show() } }
                                                }.start()
                                            })
                                            DropdownMenuItem(text = { Text("Extrair para…") }, onClick = {
                                                itemMenuExpanded = false
                                                destinationPath = currentFolder.absolutePath
                                                destinationDialogEntry = archiveBrowsingPath + name
                                            })
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { playUiSound(context, "exit"); archiveBrowsingFile = null }) { Text("Fechar") } },
            dismissButton = {
                TextButton(onClick = {
                    val destination = File(currentFolder, archive.nameWithoutExtension)
                    destination.mkdirs()
                    Thread {
                        try {
                            unzipFile(archive, destination)
                            context.mainExecutor.execute { Toast.makeText(context, "Extraído para ${destination.name}", Toast.LENGTH_LONG).show(); refreshKey++ }
                        } catch (e: Exception) { context.mainExecutor.execute { Toast.makeText(context, "Falha: ${e.message}", Toast.LENGTH_LONG).show() } }
                    }.start()
                    archiveBrowsingFile = null
                }) { Text("Extrair tudo") }
            }
        )
        if (archiveRenameTarget != null) {
            AlertDialog(onDismissRequest = { archiveRenameTarget = null }, title = { Text("Renomear entrada no ZIP") },
                text = { OutlinedTextField(value = archiveRenameText, onValueChange = { archiveRenameText = it.filter { ch -> ch != '/' && ch != 92.toChar() } }, label = { Text("Novo nome") }, singleLine = true) },
                confirmButton = { TextButton(onClick = {
                    val oldPath = archiveRenameTarget!!
                    val newName = archiveRenameText.trim()
                    if (newName.isNotBlank()) {
                        val replacement = archiveBrowsingPath + newName + if (oldPath.endsWith("/")) "/" else ""
                        archiveRenameTarget = null
                        Thread { val ok = rewriteZipEntry(archive, oldPath, replacement); context.mainExecutor.execute { Toast.makeText(context, if (ok) "Entrada renomeada no ZIP" else "Falha ao renomear no ZIP", Toast.LENGTH_LONG).show(); refreshKey++ } }.start()
                    }
                }) { Text("Renomear") } },
                dismissButton = { TextButton(onClick = { archiveRenameTarget = null }) { Text("Cancelar") } }
            )
        }
        if (archiveDeleteTarget != null) {
            AlertDialog(onDismissRequest = { archiveDeleteTarget = null }, title = { Text("Excluir entrada do ZIP?") },
                text = { Text("O conteúdo será removido permanentemente do arquivo compactado.") },
                confirmButton = { TextButton(onClick = { val target = archiveDeleteTarget!!; archiveDeleteTarget = null; Thread { val ok = rewriteZipEntry(archive, target, null); context.mainExecutor.execute { Toast.makeText(context, if (ok) "Entrada removida do ZIP" else "Falha ao remover entrada", Toast.LENGTH_LONG).show(); refreshKey++ } }.start() }) { Text("Excluir") } },
                dismissButton = { TextButton(onClick = { archiveDeleteTarget = null }) { Text("Cancelar") } }
            )
        }
        if (destinationDialogEntry != null) {
            AlertDialog(
                onDismissRequest = { destinationDialogEntry = null },
                title = { Text("Extrair item para…") },
                text = { OutlinedTextField(value = destinationPath, onValueChange = { destinationPath = it }, label = { Text("Pasta de destino") }, singleLine = true) },
                confirmButton = {
                    TextButton(onClick = {
                        val entryPath = destinationDialogEntry!!
                        val destination = File(destinationPath, entryPath.substringAfterLast('/'))
                        Thread {
                            try {
                                val parent = destination.parentFile ?: error("Destino inválido")
                                if (!parent.exists() && !parent.mkdirs()) error("Não foi possível criar a pasta")
                                java.util.zip.ZipFile(archive).use { zip ->
                                    val entry = zip.getEntry(entryPath) ?: error("Entrada não encontrada")
                                    zip.getInputStream(entry).use { input -> destination.outputStream().use { output -> input.copyTo(output) } }
                                }
                                context.mainExecutor.execute { Toast.makeText(context, "Extraído para ${destination.absolutePath}", Toast.LENGTH_LONG).show(); refreshKey++ }
                            } catch (e: Exception) { context.mainExecutor.execute { Toast.makeText(context, "Falha: ${e.message}", Toast.LENGTH_LONG).show() } }
                        }.start()
                        destinationDialogEntry = null
                    }) { Text("Extrair") }
                },
                dismissButton = { TextButton(onClick = { destinationDialogEntry = null }) { Text("Cancelar") } }
            )
        }
    }

    if (settingsDialog) {
        AlertDialog(onDismissRequest = { settingsDialog = false }, title = { Text("Configurações") }, text = {
            AnimatedVisibility(
                visible = true,
                enter = fadeIn(animationSpec = tween(180)) + slideInVertically(animationSpec = tween(180), initialOffsetY = { it / 8 }) + expandVertically(animationSpec = tween(180)),
                exit = fadeOut(animationSpec = tween(140)) + slideOutVertically(animationSpec = tween(140), targetOffsetY = { it / 8 }) + shrinkVertically(animationSpec = tween(140))
            ) {
            Column(modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(androidx.compose.foundation.rememberScrollState()).animateContentSize(animationSpec = if (smoothAnimationsEnabled) tween(180) else androidx.compose.animation.core.snap()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) { Text("Mostrar arquivos ocultos", modifier = Modifier.weight(1f)); Switch(checked = showHidden, onCheckedChange = { showHidden = it; context.getSharedPreferences("fm_settings", 0).edit().putBoolean("show_hidden", it).apply(); refreshKey++ }) }
                Row(verticalAlignment = Alignment.CenterVertically) { Text("Lista compacta", modifier = Modifier.weight(1f)); Switch(checked = compactRows, onCheckedChange = { compactRows = it; context.getSharedPreferences("fm_settings", 0).edit().putBoolean("compact_rows", it).apply() }) }
                Row(verticalAlignment = Alignment.CenterVertically) { Text("Mostrar tamanho dos arquivos", modifier = Modifier.weight(1f)); Switch(checked = showFileSize, onCheckedChange = { showFileSize = it; context.getSharedPreferences("fm_settings", 0).edit().putBoolean("show_file_size", it).apply() }) }
                Text("Ordenar arquivos")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Nome", "Tamanho", "Data").forEach { option ->
                        FilterChip(selected = sortMode == option, onClick = { sortMode = option; context.getSharedPreferences("fm_settings", 0).edit().putString("sort_mode", option).apply(); refreshKey++ }, label = { Text(option) })
                    }
                }
                Text("Modo de exibição")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Lista", "Compacta").forEach { mode -> FilterChip(selected = viewMode == mode, onClick = { viewMode = mode; compactRows = mode == "Compacta"; context.getSharedPreferences("fm_settings", 0).edit().putString("view_mode", mode).putBoolean("compact_rows", compactRows).apply() }, label = { Text(mode) }) }
                }
                Text("Tamanho do texto (editor e lista)")
                Slider(value = fontScalePref, onValueChange = { fontScalePref = it; context.getSharedPreferences("fm_settings", 0).edit().putFloat("font_scale", it).apply() }, valueRange = 0.7f..2.0f, steps = 12)
                Text("${(fontScalePref * 100).toInt()}%")
                Text("Idioma da interface")
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    listOf("Português (Brasil)", "Português (Portugal)", "Español", "English").forEach { language ->
                        FilterChip(selected = appLanguage == language, onClick = { appLanguage = language; context.getSharedPreferences("fm_settings", 0).edit().putString("app_language", language).apply() }, label = { Text(when(language) { "Português (Brasil)" -> "PT-BR"; "Português (Portugal)" -> "PT-PT"; "Español" -> "ES"; else -> "EN" }) })
                    }
                }
                Text("Idioma salvo. A tradução integral de todos os textos será aplicada progressivamente.")
                Text("Cor / tema")
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { listOf("Azul", "Roxo", "Verde", "Claro", "Vermelho", "AMOLED", "Laranja", "Rosa", "Oceano", "Cinza", "Turquesa", "Dourado", "Violeta", "Grafite", "Sonic").chunked(3).forEach { themeRow -> Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { themeRow.forEach { themeName -> FilterChip(selected = (context.getSharedPreferences("fm_settings", 0).getString("color_theme", "Azul") ?: "Azul") == themeName, onClick = { context.getSharedPreferences("fm_settings", 0).edit().putString("color_theme", themeName).apply(); applyColorTheme(themeName) }, label = { Text(themeName) }) } } } }
                Text("Personalização aplicada imediatamente e salva.")
                Text("Cor independente das pastas")
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf("Amarelo" to Color(0xFFFFC857), "Roxo" to Color(0xFFCE93D8), "Vermelho" to Color(0xFFFF5252), "Azul" to Color(0xFF42A5F5), "Verde" to Color(0xFF69F0AE), "Branco" to Color(0xFFECEFF1), "Laranja" to Color(0xFFFFB74D)).forEach { (label, tint) ->
                        FilterChip(selected = folderTint == tint, onClick = { folderTint = tint; context.getSharedPreferences("fm_settings", 0).edit().putString("folder_tint", label).apply() }, label = { Text(label) })
                    }
                }
                Text("Cor de destaque personalizada")
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Azul", "Amarelo", "Verde", "Rosa", "Laranja", "Ciano", "Branco", "Vermelho").chunked(4).forEach { palette ->
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) { palette.forEach { colorName ->
                            FilterChip(selected = (context.getSharedPreferences("fm_settings", 0).getString("accent_preset", "Azul") ?: "Azul") == colorName,
                                onClick = { context.getSharedPreferences("fm_settings", 0).edit().putString("accent_preset", colorName).apply(); applyAccentPreset(colorName) },
                                label = { Text(colorName) })
                        } }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) { Text("Animações suaves", modifier = Modifier.weight(1f)); Switch(checked = smoothAnimationsEnabled, onCheckedChange = { smoothAnimationsEnabled = it; context.getSharedPreferences("fm_settings", 0).edit().putBoolean("smooth_animations", it).apply() }) }
                Text("Tamanho das miniaturas: ${thumbnailSizePref.toInt()} dp")
                Slider(value = thumbnailSizePref, onValueChange = { thumbnailSizePref = it; context.getSharedPreferences("fm_settings", 0).edit().putFloat("thumbnail_size", it).apply() }, valueRange = 28f..64f, steps = 8)
                Text("Miniaturas maiores facilitam reconhecer fotos; menores deixam a lista mais leve.")
                Text("Paletas adicionais")
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { listOf("Turquesa", "Dourado", "Violeta", "Grafite", "Sonic").chunked(3).forEach { themeRow -> Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { themeRow.forEach { themeName -> FilterChip(selected = (context.getSharedPreferences("fm_settings", 0).getString("color_theme", "Azul") ?: "Azul") == themeName, onClick = { context.getSharedPreferences("fm_settings", 0).edit().putString("color_theme", themeName).apply(); applyColorTheme(themeName) }, label = { Text(themeName) }) } } } }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Sons da interface", modifier = Modifier.weight(1f))
                    Switch(checked = uiSounds, onCheckedChange = { uiSounds = it; context.getSharedPreferences("fm_settings", 0).edit().putBoolean("ui_sounds", it).apply() })
                }
                Text("Volume da interface: ${(soundVolume.coerceIn(0f, 2f) * 100).toInt()}% • limite seguro do aplicativo: 200%")
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = { soundVolume = (soundVolume - 0.25f).coerceIn(0f, 2f); context.getSharedPreferences("fm_settings", 0).edit().putFloat("sound_volume", soundVolume).apply() }) { Text("− 25%") }
                    Button(onClick = { soundVolume = (soundVolume + 0.25f).coerceAtMost(2f); context.getSharedPreferences("fm_settings", 0).edit().putFloat("sound_volume", soundVolume).apply() }) { Text("+ 25%") }
                    Text("Máximo 200%", color = Color(0xFF9EADB9), style = MaterialTheme.typography.bodySmall)
                }
                Text("O ganho é enviado diretamente ao player; o volume efetivo depende também do sistema e do alto-falante.")
                Text("Transparência da HUD lateral: ${(hudOpacity * 100).toInt()}%")
                Slider(value = hudOpacity, onValueChange = { hudOpacity = it; context.getSharedPreferences("fm_settings", 0).edit().putFloat("hud_opacity", it).apply() }, valueRange = 0.35f..1f)
                Text("Ajuste a transparência do painel lateral para combinar com o fundo.")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Imagem de fundo", modifier = Modifier.weight(1f))
                    TextButton(onClick = { backgroundPicker.launch(arrayOf("image/*")) }) { Text("Escolher") }
                    TextButton(onClick = { backgroundUri = null; context.getSharedPreferences("fm_settings", 0).edit().remove("background_uri").apply() }) { Text("Remover") }
                }
                if (backgroundUri != null) {
                    Text("Opacidade do fundo: ${(backgroundOpacity * 100).toInt()}%")
                    Slider(value = backgroundOpacity, onValueChange = { backgroundOpacity = it; context.getSharedPreferences("fm_settings", 0).edit().putFloat("background_opacity", it).apply() }, valueRange = 0.15f..0.95f)
                }
                Text("Servidor FTP e conexões remotas: gerencie pelo painel lateral.")
                Text("Acesso completo ao armazenamento: " + if (allFilesAccess) "concedido" else "pendente")
            }
            }
        }, confirmButton = { TextButton(onClick = { settingsDialog = false }) { Text("Fechar") } })
    }

    if (languageDialog) {
        AlertDialog(onDismissRequest = { languageDialog = false }, title = { Text("Idioma / Language") },
            text = { Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Português (Brasil)", "Português (Portugal)", "Español", "English").forEach { language ->
                    FilterChip(selected = appLanguage == language, onClick = { appLanguage = language; context.getSharedPreferences("fm_settings", 0).edit().putString("app_language", language).apply(); languageDialog = false }, label = { Text(language) })
                }
            } },
            confirmButton = { TextButton(onClick = { languageDialog = false }) { Text("Fechar") } })
    }

    LaunchedEffect(backgroundMusicFile) {
        backgroundMusicPlayer?.release()
        backgroundMusicPlayer = null
        backgroundMusicPlaying = false
        val selectedTrack = backgroundMusicFile
        if (selectedTrack != null) {
            try {
                val mp = MediaPlayer()
                backgroundMusicPlayer = mp
                mp.setDataSource(selectedTrack.absolutePath)
                mp.setOnPreparedListener { player ->
                    backgroundMusicDuration = player.duration.coerceAtLeast(1)
                    backgroundMusicPosition = 0
                    player.start()
                    backgroundMusicPlaying = true
                }
                mp.setOnCompletionListener { backgroundMusicPlaying = false; backgroundMusicPosition = backgroundMusicDuration }
                mp.setOnErrorListener { player, _, _ -> player.release(); backgroundMusicPlayer = null; backgroundMusicPlaying = false; Toast.makeText(context, "Formato de áudio não suportado neste aparelho.", Toast.LENGTH_LONG).show(); true }
                mp.prepareAsync()
            } catch (e: Exception) {
                backgroundMusicPlayer?.release()
                backgroundMusicPlayer = null
                backgroundMusicFile = null
                Toast.makeText(context, "Não foi possível reproduzir: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
    LaunchedEffect(backgroundMusicPlayer, backgroundMusicPlaying) {
        while (backgroundMusicPlayer != null && backgroundMusicPlaying) {
            backgroundMusicPosition = backgroundMusicPlayer?.currentPosition ?: 0
            kotlinx.coroutines.delay(500)
        }
    }

    if (renameTarget != null) {
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Renomear") },
            text = { OutlinedTextField(value = renameText, onValueChange = { renameText = it }, label = { Text("Nome") }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    val target = renameTarget
                    val newName = renameText.trim()
                    if (target != null && newName.isNotBlank()) {
                        val result = target.renameTo(File(target.parentFile, newName))
                        Toast.makeText(context, if (result) "Renomeado" else "Falha ao renomear", Toast.LENGTH_SHORT).show()
                        refreshKey++
                    }
                    renameTarget = null
                }) { Text("Salvar") }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Cancelar") } }
        )
    }

    if (editorFile != null) {
        val undoStack = remember(editorFile?.absolutePath) { mutableStateListOf<String>() }
        val redoStack = remember(editorFile?.absolutePath) { mutableStateListOf<String>() }
        var replaceDialogOpen by remember(editorFile?.absolutePath) { mutableStateOf(false) }
        var findText by remember(editorFile?.absolutePath) { mutableStateOf("") }
        var replaceText by remember(editorFile?.absolutePath) { mutableStateOf("") }
        Dialog(onDismissRequest = { editorFile = null; archiveEditTarget = null }, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
            Column(Modifier.fillMaxSize().background(appDark).padding(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(editorFile?.name ?: "Editor", modifier = Modifier.weight(1f), color = textBright, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    TextButton(enabled = undoStack.isNotEmpty(), onClick = { if (undoStack.isNotEmpty()) { redoStack.add(editorText); editorText = undoStack.removeAt(undoStack.lastIndex) } }) { Text("Desfazer") }
                    TextButton(enabled = redoStack.isNotEmpty(), onClick = { if (redoStack.isNotEmpty()) { undoStack.add(editorText); editorText = redoStack.removeAt(redoStack.lastIndex) } }) { Text("Refazer") }
                    TextButton(onClick = { replaceDialogOpen = true }) { Text("Substituir") }
                    TextButton(onClick = { playUiSound(context, "exit"); editorFile = null; archiveEditTarget = null }) { Text("Fechar") }
                    Button(onClick = {
                        val target = editorFile
                        if (target != null) Thread {
                            try {
                                val archiveTarget = archiveEditTarget
                                if (archiveTarget != null) {
                                    val (sourceArchive, zipEntryPath) = archiveTarget
                                    val staged = File(context.cacheDir, "fm_zip_edit_" + System.nanoTime() + "_" + target.name)
                                    staged.writeText(editorText, Charsets.UTF_8)
                                    val archiveBackup = File(sourceArchive.parentFile, sourceArchive.name + ".bak")
                                    sourceArchive.copyTo(archiveBackup, overwrite = true)
                                    if (!rewriteZipEntryWithFile(sourceArchive, zipEntryPath, staged)) error("Não foi possível substituir a entrada no ZIP")
                                    staged.delete()
                                    context.mainExecutor.execute { Toast.makeText(context, "Código salvo dentro do ZIP • backup .bak criado", Toast.LENGTH_SHORT).show(); refreshKey++ }
                                } else {
                                    if (target.exists() && target.isFile) {
                                        val backup = File(target.parentFile, target.name + ".bak")
                                        target.copyTo(backup, overwrite = true)
                                    }
                                    target.writeText(editorText, Charsets.UTF_8)
                                    context.mainExecutor.execute { Toast.makeText(context, "Arquivo salvo • backup .bak atualizado", Toast.LENGTH_SHORT).show(); refreshKey++ }
                                }
                            } catch (e: Exception) { context.mainExecutor.execute { Toast.makeText(context, "Falha ao salvar: ${e.message}", Toast.LENGTH_LONG).show() } }
                        }.start()
                    }) { Text("Salvar") }
                }
                Text("${editorText.length}/262144 caracteres • ${editorText.lineSequence().count()} linhas • limite para evitar travamentos", color = Color(0xFF9EADB9), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
                OutlinedTextField(value = editorText, onValueChange = { nextText ->
                    if (nextText.length <= 262144 && nextText != editorText) {
                        undoStack.add(editorText)
                        if (undoStack.size > 20) undoStack.removeAt(0)
                        redoStack.clear()
                        editorText = nextText
                    }
                }, modifier = Modifier.fillMaxSize().weight(1f), maxLines = 200, textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = (MaterialTheme.typography.bodyMedium.fontSize.value * fontScalePref).sp))
                if (replaceDialogOpen) AlertDialog(onDismissRequest = { replaceDialogOpen = false }, title = { Text("Buscar e substituir") }, text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { OutlinedTextField(value = findText, onValueChange = { findText = it }, label = { Text("Texto para buscar") }, singleLine = true); OutlinedTextField(value = replaceText, onValueChange = { replaceText = it }, label = { Text("Substituir por") }, singleLine = true); Text("Ocorrências: ${if (findText.isBlank()) 0 else Regex(Regex.escape(findText)).findAll(editorText).count()}") } }, confirmButton = { TextButton(onClick = { if (findText.isNotBlank()) { val count = Regex(Regex.escape(findText)).findAll(editorText).count(); editorText = editorText.replace(findText, replaceText); Toast.makeText(context, "$count ocorrência(s) substituída(s)", Toast.LENGTH_SHORT).show() }; replaceDialogOpen = false }) { Text("Substituir tudo") } }, dismissButton = { TextButton(onClick = { replaceDialogOpen = false }) { Text("Cancelar") } })
            }
        }
    }

    if (viewerFile != null) {
        MediaViewerDialog(file = viewerFile!!, onDismiss = { viewerFile = null }, onEditImage = { imageEditorFile = viewerFile; viewerFile = null })
    }
    if (imageEditorFile != null) {
        ImageEditorDialog(file = imageEditorFile!!, onDismiss = { imageEditorFile = null })
    }
    if (hexEditorFile != null) {
        HexEditorDialog(file = hexEditorFile!!, onDismiss = { hexEditorFile = null })
    }

    if (createTxtDialog) {
        AlertDialog(onDismissRequest = { createTxtDialog = false }, title = { Text("Criar arquivo TXT") },
            text = { OutlinedTextField(value = newTxtName, onValueChange = { newTxtName = it }, label = { Text("Nome do arquivo") }, singleLine = true) },
            confirmButton = { TextButton(onClick = {
                val name = newTxtName.trim().let { if (it.endsWith(".txt", true)) it else "$it.txt" }
                val file = File(currentFolder, name)
                val made = name.isNotBlank() && file.createNewFile()
                if (made) { editorFile = file; editorText = "" }
                Toast.makeText(context, if (made) "TXT criado" else "Não foi possível criar (já existe?)", Toast.LENGTH_SHORT).show()
                createTxtDialog = false; refreshKey++
            }) { Text("Criar e editar") } },
            dismissButton = { TextButton(onClick = { createTxtDialog = false }) { Text("Cancelar") } })
    }

    if (createFolderDialog) {
        AlertDialog(
            onDismissRequest = { createFolderDialog = false },
            title = { Text("Criar nova pasta") },
            text = { OutlinedTextField(value = newFolderName, onValueChange = { newFolderName = it }, label = { Text("Nome da pasta") }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    val name = newFolderName.trim()
                    val made = name.isNotBlank() && File(currentFolder, name).mkdir()
                    Toast.makeText(context, if (made) "Pasta criada" else "Não foi possível criar a pasta", Toast.LENGTH_SHORT).show()
                    newFolderName = ""
                    createFolderDialog = false
                    refreshKey++
                }) { Text("Criar") }
            },
            dismissButton = { TextButton(onClick = { createFolderDialog = false }) { Text("Cancelar") } }
        )
    }
}
}


private fun trimMediaSegment(input: File, output: File, startMs: Long, endMs: Long, includeVideoSync: Boolean): String {
    if (startMs < 0L || endMs <= startMs) return "Intervalo de corte inválido."
    var extractor: android.media.MediaExtractor? = null
    var muxer: android.media.MediaMuxer? = null
    try {
        extractor = android.media.MediaExtractor()
        extractor.setDataSource(input.absolutePath)
        val trackMap = mutableMapOf<Int, Int>()
        val trackFormats = mutableMapOf<Int, android.media.MediaFormat>()
        var hasVideoTrack = false
        for (i in 0 until extractor.trackCount) {
            val format = extractor.getTrackFormat(i)
            val mime = format.getString(android.media.MediaFormat.KEY_MIME) ?: continue
            if (mime.startsWith("audio/") || (includeVideoSync && mime.startsWith("video/"))) {
                val outTrack = (muxer ?: run {
                    output.parentFile?.mkdirs()
                    android.media.MediaMuxer(output.absolutePath, android.media.MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4).also { muxer = it }
                }).addTrack(format)
                trackMap[i] = outTrack
                trackFormats[i] = format
                if (mime.startsWith("video/")) hasVideoTrack = true
                extractor.selectTrack(i)
            }
        }
        if (trackMap.isEmpty()) return "Não há faixa de áudio/vídeo compatível com o muxer MP4."
        if (includeVideoSync && !hasVideoTrack) return "O arquivo não contém faixa de vídeo."
        val activeMuxer = muxer ?: return "Não foi possível inicializar o exportador."
        activeMuxer.start()
        val startUs = startMs * 1000L
        val endUs = endMs * 1000L
        extractor.seekTo(startUs, android.media.MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
        var firstTimestampUs: Long? = null
        var samplesWritten = 0
        val maxBuffer = trackFormats.values.maxOfOrNull { format ->
            if (format.containsKey(android.media.MediaFormat.KEY_MAX_INPUT_SIZE)) format.getInteger(android.media.MediaFormat.KEY_MAX_INPUT_SIZE).coerceAtLeast(64 * 1024) else 1024 * 1024
        }?.coerceAtMost(8 * 1024 * 1024) ?: 1024 * 1024
        val buffer = java.nio.ByteBuffer.allocateDirect(maxBuffer)
        val info = android.media.MediaCodec.BufferInfo()
        while (true) {
            val sourceTrack = extractor.sampleTrackIndex
            if (sourceTrack < 0) break
            val sampleTime = extractor.sampleTime
            if (sampleTime > endUs) break
            val mime = trackFormats[sourceTrack]?.getString(android.media.MediaFormat.KEY_MIME) ?: ""
            val keepPreStartSync = includeVideoSync && mime.startsWith("video/")
            if (sampleTime >= startUs || keepPreStartSync) {
                buffer.clear()
                val size = extractor.readSampleData(buffer, 0)
                if (size < 0) break
                val base = firstTimestampUs ?: sampleTime.also { firstTimestampUs = it }
                info.set(0, size, (sampleTime - base).coerceAtLeast(0L), extractor.sampleFlags)
                buffer.position(0)
                buffer.limit(size)
                activeMuxer.writeSampleData(trackMap[sourceTrack] ?: break, buffer, info)
                samplesWritten++
            }
            if (!extractor.advance()) break
        }
        activeMuxer.stop()
        if (samplesWritten == 0) { output.delete(); return "Nenhuma amostra dentro do intervalo escolhido." }
        return "Trecho exportado: ${output.name}"
    } catch (e: Exception) {
        output.delete()
        return "Falha ao exportar trecho (codec/container pode não ser compatível): ${e.message}"
    } finally {
        try { muxer?.release() } catch (_: Exception) {}
        try { extractor?.release() } catch (_: Exception) {}
    }
}

@Composable
private fun MediaViewerDialog(file: File, onDismiss: () -> Unit, onEditImage: () -> Unit) {
    val context = LocalContext.current
    val ext = file.extension.lowercase()
    var audioPlayer by remember(file.absolutePath) { mutableStateOf<MediaPlayer?>(null) }
    var audioPlaying by remember { mutableStateOf(false) }
    var audioPrepared by remember { mutableStateOf(false) }
    var mediaDuration by remember(file.absolutePath) { mutableIntStateOf(0) }
    var mediaPosition by remember(file.absolutePath) { mutableIntStateOf(0) }
    var mediaVolume by remember(file.absolutePath) { mutableFloatStateOf(1f) }
    var videoView by remember(file.absolutePath) { mutableStateOf<VideoView?>(null) }
    var segmentStart by remember(file.absolutePath) { mutableIntStateOf(0) }
    var segmentEnd by remember(file.absolutePath) { mutableIntStateOf(0) }
    var mediaError by remember(file.absolutePath) { mutableStateOf("") }
    LaunchedEffect(audioPlayer, audioPlaying, videoView) {
        while (audioPlaying || videoView?.isPlaying == true) {
            try { mediaPosition = audioPlayer?.currentPosition ?: videoView?.currentPosition ?: 0 } catch (_: Exception) {}
            kotlinx.coroutines.delay(300)
        }
    }
    DisposableEffect(file.absolutePath) {
        onDispose { try { audioPlayer?.release() } catch (_: Exception) {}; try { videoView?.stopPlayback() } catch (_: Exception) {} }
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Column(Modifier.fillMaxSize().background(Color.Black).padding(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(file.name, modifier = Modifier.weight(1f), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (ext in listOf("png","jpg","jpeg","webp","bmp")) TextButton(onClick = onEditImage) { Text("Editar imagem") }
                TextButton(onClick = onDismiss) { Text("Fechar") }
            }
            when (ext) {
                "png", "jpg", "jpeg", "gif", "bmp", "webp", "ico", "tif", "tiff", "heic", "heif", "avif", "jpe", "jfif", "pjpeg", "pjp", "psd", "raw", "dng", "cr2", "nef", "arw", "orf", "rw2", "svg" -> AndroidView(
                    factory = { ctx -> ImageView(ctx).apply { scaleType = ImageView.ScaleType.FIT_CENTER; setImageBitmap(decodeThumbnailBitmap(file, 900)) } },
                    modifier = Modifier.fillMaxSize().weight(1f)
                )
                "mp4", "mkv", "webm", "3gp", "mov", "avi", "m4v", "mpeg", "mpg", "mpe", "mpv", "m2v", "ts", "mts", "m2ts", "vob", "ogv", "flv", "wmv", "asf", "f4v", "divx", "xvid" -> Column(Modifier.fillMaxSize().weight(1f)) {
                    AndroidView(
                        factory = { ctx -> VideoView(ctx).apply {
                            videoView = this
                            setVideoPath(file.absolutePath)
                            setOnPreparedListener { player ->
                                player.isLooping = false
                                mediaDuration = duration
                                segmentEnd = duration
                                start()
                            }
                            setOnErrorListener { _, what, extra -> mediaError = "Falha no vídeo ($what/$extra)"; true }
                        } },
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    )
                    Text("Posição: ${mediaPosition / 1000}s • duração: ${mediaDuration / 1000}s", color = Color.White, style = MaterialTheme.typography.labelSmall)
                    Slider(value = mediaPosition.toFloat().coerceIn(0f, mediaDuration.coerceAtLeast(1).toFloat()), onValueChange = { mediaPosition = it.toInt() }, onValueChangeFinished = { videoView?.seekTo(mediaPosition) }, valueRange = 0f..mediaDuration.coerceAtLeast(1).toFloat())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { segmentStart = mediaPosition }) { Text("Marcar início") }
                        OutlinedButton(onClick = { segmentEnd = mediaPosition }) { Text("Marcar fim") }
                        Button(onClick = { if (videoView?.isPlaying == true) videoView?.pause() else videoView?.start() }) { Text("Play/Pause") }
                    }
                    Text("Trecho marcado: ${segmentStart / 1000}s – ${segmentEnd / 1000}s", color = Color(0xFFCFD8DC), style = MaterialTheme.typography.bodySmall)
                    Button(enabled = segmentEnd > segmentStart, modifier = Modifier.fillMaxWidth(), onClick = {
                        val startMs = segmentStart.toLong(); val endMs = segmentEnd.toLong()
                        val output = File(file.parentFile, file.nameWithoutExtension + "_corte_${startMs}-${endMs}.mp4")
                        Thread {
                            val result = trimMediaSegment(file, output, startMs, endMs, includeVideoSync = true)
                            context.mainExecutor.execute { Toast.makeText(context, result, Toast.LENGTH_LONG).show() }
                        }.start()
                    }) { Text("Exportar trecho MP4") }
                    if (mediaError.isNotBlank()) Text(mediaError, color = Color(0xFFFF8A80))
                }
                 "mp3", "ogg", "wav", "m4a", "flac", "aac", "wma", "opus", "amr", "aiff", "aif", "ape", "mpc", "3ga", "ac3", "eac3", "dts", "mka", "mid", "midi", "mod", "xm", "it", "s3m", "m4b", "caf", "au", "snd", "voc" -> Column(Modifier.fillMaxSize().weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Icon(Icons.Default.InsertDriveFile, contentDescription = null, tint = accentBlue, modifier = Modifier.size(72.dp))
                    Text(file.name, color = Color.White)
                    if (mediaError.isNotBlank()) Text(mediaError, color = Color(0xFFFF8A80))
                    Button(enabled = audioPrepared || audioPlayer == null, onClick = {
                        try {
                            if (audioPlayer == null) {
                                audioPlayer = MediaPlayer().apply {
                                    setDataSource(file.absolutePath)
                                    setOnPreparedListener { mp -> mediaDuration = mp.duration; segmentEnd = mp.duration; audioPrepared = true; mp.setVolume(mediaVolume, mediaVolume); mp.start(); audioPlaying = true }
                                    setOnCompletionListener { audioPlaying = false; mediaPosition = mediaDuration }
                                    setOnErrorListener { _, what, extra -> mediaError = "Falha no áudio ($what/$extra)"; audioPrepared = false; true }
                                    prepareAsync()
                                }
                            } else if (audioPrepared) {
                                if (audioPlaying) { audioPlayer?.pause(); audioPlaying = false }
                                else { audioPlayer?.start(); audioPlaying = true }
                            }
                        } catch (e: Exception) { mediaError = "Falha ao reproduzir: ${e.message}" }
                    }) { Text(if (!audioPrepared) "Carregar áudio" else if (audioPlaying) "Pausar" else "Reproduzir") }
                    Text("Posição: ${mediaPosition / 1000}s • duração: ${mediaDuration / 1000}s", color = Color.White, style = MaterialTheme.typography.labelSmall)
                    Slider(enabled = audioPrepared, value = mediaPosition.toFloat().coerceIn(0f, mediaDuration.coerceAtLeast(1).toFloat()), onValueChange = { mediaPosition = it.toInt() }, onValueChangeFinished = { audioPlayer?.seekTo(mediaPosition) }, valueRange = 0f..mediaDuration.coerceAtLeast(1).toFloat())
                    Text("Volume: ${(mediaVolume * 100).toInt()}%", color = Color.White, style = MaterialTheme.typography.labelSmall)
                    Slider(value = mediaVolume, onValueChange = { mediaVolume = it; audioPlayer?.setVolume(it, it) }, valueRange = 0f..1f)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(enabled = audioPrepared, onClick = { segmentStart = mediaPosition }) { Text("Marcar início") }
                        OutlinedButton(enabled = audioPrepared, onClick = { segmentEnd = mediaPosition }) { Text("Marcar fim") }
                    }
                    Text("Trecho marcado: ${segmentStart / 1000}s – ${segmentEnd / 1000}s", color = Color(0xFFCFD8DC), style = MaterialTheme.typography.bodySmall)
                    Button(enabled = audioPrepared && segmentEnd > segmentStart, modifier = Modifier.fillMaxWidth(), onClick = {
                        val startMs = segmentStart.toLong(); val endMs = segmentEnd.toLong()
                        val output = File(file.parentFile, file.nameWithoutExtension + "_corte_${startMs}-${endMs}.m4a")
                        Thread {
                            val result = trimMediaSegment(file, output, startMs, endMs, includeVideoSync = false)
                            context.mainExecutor.execute { Toast.makeText(context, result, Toast.LENGTH_LONG).show() }
                        }.start()
                    }) { Text("Exportar trecho M4A") }
                }
                else -> Text("Formato não suportado pelo visualizador interno", color = Color.White)
            }
        }
    }
}


@Composable
private fun HexEditorDialog(file: File, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var data by remember(file.absolutePath) { mutableStateOf(try { if (file.length() <= 8L * 1024L * 1024L) file.readBytes() else ByteArray(0) } catch (_: Exception) { ByteArray(0) }) }
    var offsetText by remember(file.absolutePath) { mutableStateOf("0") }
    var byteText by remember(file.absolutePath) { mutableStateOf("00") }
    var errorText by remember(file.absolutePath) { mutableStateOf(if (file.length() > 8L * 1024L * 1024L) "Editor hexadecimal limitado a arquivos de até 8 MiB para preservar memória." else "") }
    var dirty by remember(file.absolutePath) { mutableStateOf(false) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Column(Modifier.fillMaxSize().background(appDark).padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("HEX • ${file.name}", modifier = Modifier.weight(1f), color = textBright, maxLines = 1, overflow = TextOverflow.Ellipsis)
                TextButton(onClick = onDismiss) { Text("Fechar") }
                Button(enabled = dirty && errorText.isBlank(), onClick = {
                    Thread {
                        try {
                            val backup = File(file.parentFile, file.name + ".bak")
                            file.copyTo(backup, overwrite = true)
                            file.writeBytes(data)
                            context.mainExecutor.execute { dirty = false; Toast.makeText(context, "Bytes salvos; backup .bak criado", Toast.LENGTH_LONG).show() }
                        } catch (e: Exception) { context.mainExecutor.execute { errorText = "Erro ao salvar: ${e.message}" } }
                    }.start()
                }) { Text("Salvar") }
            }
            Text("Tamanho: ${data.size} bytes • offset hexadecimal • edição em memória", color = Color(0xFF9EADB9), style = MaterialTheme.typography.labelSmall)
            if (errorText.isNotBlank()) Text(errorText, color = Color(0xFFFF8A80))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(offsetText, { offsetText = it.filter { ch -> ch.isDigit() || ch.lowercaseChar() in 'a'..'f' }.take(8) }, label = { Text("Offset (hex)") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(byteText, { byteText = it.filter { ch -> ch.isDigit() || ch.lowercaseChar() in 'a'..'f' }.take(2) }, label = { Text("Byte (hex)") }, modifier = Modifier.weight(1f), singleLine = true)
                Button(enabled = errorText.isBlank() && byteText.length in 1..2, onClick = {
                    val pos = offsetText.toLongOrNull(16)
                    val value = byteText.toIntOrNull(16)
                    if (pos != null && value != null && pos >= 0 && pos < data.size) {
                        val changed = data.copyOf(); changed[pos.toInt()] = value.toByte(); data = changed; dirty = true
                        Toast.makeText(context, "Byte atualizado no offset 0x${pos.toString(16).uppercase()}", Toast.LENGTH_SHORT).show()
                    } else errorText = "Offset ou byte inválido."
                }) { Text("Aplicar") }
            }
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(vertical = 8.dp)) {
                val rows = (data.size + 15) / 16
                items(rows) { row ->
                    val start = row * 16
                    val chunk = data.sliceArray(start until minOf(start + 16, data.size))
                    val hex = chunk.joinToString(" ") { "%02X".format(it.toInt() and 0xFF) }.padEnd(47)
                    val ascii = chunk.map { b -> val c = b.toInt() and 0xFF; if (c in 32..126) c.toChar() else '.' }.joinToString("")
                    Text("%08X  %s  |%s|".format(start, hex, ascii), color = textBright, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun ImageEditorDialog(file: File, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var bitmap by remember(file.absolutePath) { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(file.absolutePath) {
        bitmap = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { decodeThumbnailBitmap(file, 900) }
    }
    var rotation by remember(file.absolutePath) { mutableIntStateOf(0) }
    var quality by remember(file.absolutePath) { mutableIntStateOf(92) }
    var error by remember(file.absolutePath) { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Column(Modifier.fillMaxSize().background(appDark).padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Editor de imagem", modifier = Modifier.weight(1f), color = textBright)
                TextButton(onClick = onDismiss) { Text("Fechar") }
            }
            Text(file.name, color = Color(0xFF9EADB9), style = MaterialTheme.typography.labelSmall)
            if (bitmap != null) AndroidView(factory = { ctx -> ImageView(ctx).apply { scaleType = ImageView.ScaleType.FIT_CENTER } }, update = { it.setImageBitmap(bitmap) }, modifier = Modifier.weight(1f).fillMaxWidth())
            else Text("Não foi possível decodificar esta imagem.", color = Color(0xFFFF8A80))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(enabled = bitmap != null, onClick = {
                    val source = bitmap ?: return@OutlinedButton
                    val matrix = android.graphics.Matrix().apply { postRotate(90f) }
                    bitmap = android.graphics.Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
                    rotation = (rotation + 90) % 360
                }) { Text("Girar 90°") }
                OutlinedButton(enabled = bitmap != null, onClick = {
                    val source = bitmap ?: return@OutlinedButton
                    bitmap = android.graphics.Bitmap.createBitmap(source, 0, 0, source.width, source.height, android.graphics.Matrix().apply { postScale(-1f, 1f) }, true)
                }) { Text("Espelhar") }
            }
            Text("Qualidade JPEG: $quality%")
            Slider(value = quality.toFloat(), onValueChange = { quality = it.toInt() }, valueRange = 50f..100f, steps = 9)
            if (error.isNotBlank()) Text(error, color = Color(0xFFFF8A80))
            Button(enabled = bitmap != null, modifier = Modifier.fillMaxWidth(), onClick = {
                val source = bitmap ?: return@Button
                val output = File(file.parentFile, file.nameWithoutExtension + "_editado.jpg")
                Thread {
                    try {
                        output.outputStream().use { stream -> source.compress(android.graphics.Bitmap.CompressFormat.JPEG, quality, stream) }
                        context.mainExecutor.execute { Toast.makeText(context, "Cópia salva: ${output.name}", Toast.LENGTH_LONG).show() }
                    } catch (e: Exception) { context.mainExecutor.execute { error = "Falha: ${e.message}" } }
                }.start()
            }) { Text("Salvar cópia JPEG") }
            Text("A imagem é carregada em resolução reduzida para evitar falta de memória. O original não é sobrescrito.", color = Color(0xFF9EADB9), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileRow(file: File, selected: Boolean, selectionMode: Boolean, onToggleSelection: () -> Unit, compactRows: Boolean, showFileSize: Boolean, fontScalePref: Float, onOpen: () -> Unit, onRename: () -> Unit, onDelete: () -> Unit, onExtract: () -> Unit, onCopy: () -> Unit, onCut: () -> Unit, onZip: () -> Unit, onEdit: () -> Unit, onHex: () -> Unit) {
    var menuExpanded by remember { mutableStateOf(false) }
    val rowColor by animateColorAsState(targetValue = if (selected) Color(0xFF243D52) else panelDark.copy(alpha = 0.42f), animationSpec = if (smoothAnimationsEnabled) tween(180) else androidx.compose.animation.core.snap(), label = "fileRowColor")
    val rowScale by animateFloatAsState(targetValue = if (selected) 1.015f else 1f, animationSpec = if (smoothAnimationsEnabled) tween(180) else androidx.compose.animation.core.snap(), label = "fileRowScale")
    Row(
        Modifier.fillMaxWidth().graphicsLayer { scaleX = rowScale; scaleY = rowScale }.animateContentSize(animationSpec = if (smoothAnimationsEnabled) tween(180) else androidx.compose.animation.core.snap()).background(rowColor, RoundedCornerShape(8.dp)).combinedClickable(onClick = onOpen, onLongClick = onToggleSelection).padding(horizontal = 8.dp, vertical = if (compactRows) 4.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!file.isDirectory && file.extension.lowercase() in listOf("png","jpg","jpeg","gif","bmp","webp","ico","tif","tiff","heic","heif","avif")) {
            val thumbnail by produceState<android.graphics.Bitmap?>(initialValue = null, file.absolutePath, thumbnailSizePref) {
                value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { decodeThumbnailBitmap(file, thumbnailSizePref.toInt()) }
            }
            AndroidView(factory = { ctx -> ImageView(ctx).apply { scaleType = ImageView.ScaleType.CENTER_CROP } }, update = { it.setImageBitmap(thumbnail) }, modifier = Modifier.size(thumbnailSizePref.dp))
        } else {
            Icon(imageVector = if (file.isDirectory) Icons.Default.Folder else if (file.extension.equals("rar", true) || file.extension.equals("zip", true) || file.extension.equals("7z", true)) Icons.Default.Archive else Icons.Default.InsertDriveFile, contentDescription = null, tint = if (file.isDirectory) folderTint else accentBlue, modifier = Modifier.size(32.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(file.name, color = textBright, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyLarge.copy(fontSize = (MaterialTheme.typography.bodyLarge.fontSize.value * fontScalePref).sp))
            if (showFileSize) Text(if (file.isDirectory) "Pasta" else readableSize(file.length()), color = Color(0xFF9EADB9), style = MaterialTheme.typography.labelSmall)
        }
        if (selectionMode || selected) {
            Checkbox(checked = selected, onCheckedChange = { onToggleSelection() }, modifier = Modifier.size(44.dp))
        }
        IconButton(onClick = { menuExpanded = true }) { Icon(Icons.Default.MoreVert, contentDescription = "Ações", tint = Color(0xFF9EADB9)) }
        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
            if (!file.isDirectory && file.extension.lowercase() in listOf("zip","rar","7z","tar","tgz","gz","bz2","xz","txz","jar","war","ear","apk","ar","cpio")) {
                DropdownMenuItem(text = { Text("Extrair aqui / abrir arquivo compactado") }, leadingIcon = { Icon(Icons.Default.Archive, null) }, onClick = { menuExpanded = false; onExtract() })
            }
            if (!file.isDirectory && file.extension.lowercase() in listOf("txt","text","md","markdown","rst","rtf","json","jsonc","json5","lua","xml","html","htm","xhtml","kt","kts","java","ini","cfg","conf","config","log","csv","tsv","yaml","yml","toml","properties","sh","bash","zsh","py","python","js","jsx","ts","tsx","css","scss","sass","less","sql","c","h","cpp","cc","hpp","cs","go","rs","rb","php","pl","pm","swift","dart","gradle","makefile","dockerfile","bat","cmd","ps1","diff","patch","r","tex","asm","s","inc","gitignore","env","editorconfig","svg","lib","equ","s28","tst")) DropdownMenuItem(text = { Text("Editar código/ASM Mega Drive") }, onClick = { menuExpanded = false; onEdit() })
            DropdownMenuItem(text = { Text("Editor hexadecimal") }, onClick = { menuExpanded = false; onHex() })
            DropdownMenuItem(text = { Text("Copiar") }, onClick = { menuExpanded = false; onCopy() })
            DropdownMenuItem(text = { Text("Recortar") }, onClick = { menuExpanded = false; onCut() })
            DropdownMenuItem(text = { Text("Compactar ZIP") }, onClick = { menuExpanded = false; onZip() })
            DropdownMenuItem(text = { Text("Renomear") }, onClick = { menuExpanded = false; onRename() })
            DropdownMenuItem(text = { Text("Excluir") }, onClick = { menuExpanded = false; onDelete() })
        }
    }
}


@Composable
private fun FtpControlDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val prefs = context.getSharedPreferences("ftp_settings", 0)
    var portText by remember { mutableStateOf(prefs.getInt("port", 2121).toString()) }
    var username by remember { mutableStateOf(prefs.getString("user", "fileuser") ?: "fileuser") }
    var password by remember { mutableStateOf(prefs.getString("password", "filepass123") ?: "filepass123") }
    var rootPath by remember { mutableStateOf(prefs.getString("root", Environment.getExternalStorageDirectory().absolutePath) ?: Environment.getExternalStorageDirectory().absolutePath) }
    var host by remember { mutableStateOf("") }
    var remotePort by remember { mutableStateOf("2121") }
    var remoteUser by remember { mutableStateOf("anonymous") }
    var remotePassword by remember { mutableStateOf("") }
    var profileName by remember { mutableStateOf("") }
    var resultText by remember { mutableStateOf("") }
    val remoteEntries = remember { mutableStateListOf<String>() }
    var remotePath by remember { mutableStateOf("/") }
    var remoteTargetPath by remember { mutableStateOf("") }
    var localPath by remember { mutableStateOf(Environment.getExternalStorageDirectory().absolutePath + "/ftp_download.bin") }
    var profiles by remember { mutableStateOf(context.getSharedPreferences("ftp_saved_connections", 0).getString("data", "") ?: "") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("FTP • servidor e conexões") },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 550.dp).verticalScroll(androidx.compose.foundation.rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("SERVIDOR DESTE CELULAR", color = accentBlue, style = MaterialTheme.typography.titleSmall)
                Text("IP local: " + getLocalFtpIp() + " • aparelhos na mesma rede Wi-Fi", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(portText, { portText = it.filter(Char::isDigit).take(5) }, label = { Text("Porta") }, singleLine = true)
                OutlinedTextField(username, { username = it }, label = { Text("Usuário") }, singleLine = true)
                OutlinedTextField(password, { password = it }, label = { Text("Senha") }, singleLine = true)
                OutlinedTextField(rootPath, { rootPath = it }, label = { Text("Pasta compartilhada") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(onClick = {
                        val p = portText.toIntOrNull()
                        if (p == null || p !in 1..65535 || username.isBlank() || password.isBlank() || !File(rootPath).isDirectory) {
                            resultText = "Porta, credenciais ou pasta inválidas."
                        } else {
                            prefs.edit().putInt("port", p).putString("user", username).putString("password", password).putString("root", rootPath).putBoolean("server_active", true).apply()
                            context.startService(Intent(context, FtpServerService::class.java).putExtra("action", "start"))
                            resultText = "Servidor solicitado em " + getLocalFtpIp() + ":" + p
                        }
                    }) { Text("Iniciar") }
                    OutlinedButton(onClick = { context.startService(Intent(context, FtpServerService::class.java).putExtra("action", "stop")); prefs.edit().putBoolean("server_active", false).apply(); resultText = "Servidor parado." }) { Text("Parar") }
                }
                Text("OUTRO APARELHO • CLIENTE FTP", color = accentBlue, style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(profileName, { profileName = it }, label = { Text("Nome para salvar conexão") }, singleLine = true)
                OutlinedTextField(host, { host = it }, label = { Text("IP ou hostname remoto") }, singleLine = true)
                OutlinedTextField(remotePort, { remotePort = it.filter(Char::isDigit).take(5) }, label = { Text("Porta remota") }, singleLine = true)
                OutlinedTextField(remoteUser, { remoteUser = it }, label = { Text("Usuário remoto") }, singleLine = true)
                OutlinedTextField(remotePassword, { remotePassword = it }, label = { Text("Senha remota") }, singleLine = true)
                Button(onClick = {
                    val p = remotePort.toIntOrNull()
                    if (profileName.isBlank() || host.isBlank() || p == null || p !in 1..65535 || remoteUser.isBlank()) {
                        resultText = "Preencha nome, host, porta e usuário."
                    } else {
                        val row = listOf(profileName, host, p.toString(), remoteUser, remotePassword).joinToString("|")
                        profiles = (profiles.split("\n").filter { it.isNotBlank() && !it.startsWith(profileName + "|") } + row).joinToString("\n")
                        context.getSharedPreferences("ftp_saved_connections", 0).edit().putString("data", profiles).apply()
                        resultText = "Perfil salvo. Conectando…"
                        Thread {
                            val message = try {
                                val ftp = FTPClient()
                                try {
                                    ftp.connect(host.trim(), p)
                                    if (!ftp.login(remoteUser, remotePassword)) throw IllegalStateException("Login recusado")
                                    ftp.enterLocalPassiveMode()
                                    ftp.setFileType(org.apache.commons.net.ftp.FTP.BINARY_FILE_TYPE)
                                    val files: Array<org.apache.commons.net.ftp.FTPFile> = ftp.listFiles(remotePath)
                                    val entries: String = files.filter { it.name != "." && it.name != ".." }.joinToString(separator = "\n") { item ->
                                        (if (item.isDirectory) "[DIR] " else "[FILE] ") + item.name
                                    }
                                    context.mainExecutor.execute { remoteEntries.clear(); remoteEntries.addAll(files.filter { it.name != "." && it.name != ".." }.map { (if (it.isDirectory) "[DIR] " else "[FILE] ") + it.name }) }
                                    ftp.logout()
                                    "Conectado em $host:$p\n${if (entries.isEmpty()) "(pasta vazia)" else entries}"
                                } finally {
                                    if (ftp.isConnected) ftp.disconnect()
                                }
                            } catch (e: Exception) { "Erro FTP: " + e.message }
                            context.mainExecutor.execute { resultText = message }
                        }.start()
                    }
                }) { Text("Salvar e conectar") }
                Text("GERENCIAR ARQUIVOS REMOTOS", color = accentBlue, style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(remotePath, { remotePath = it }, label = { Text("Caminho remoto (arquivo ou pasta)") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { val p=remotePort.toIntOrNull(); Thread { val ftp=FTPClient(); val message=try { ftp.connect(host.trim(), p!!); if (!ftp.login(remoteUser, remotePassword)) error("Login recusado"); ftp.enterLocalPassiveMode(); val rows=ftp.listFiles(remotePath); val formatted=rows.filter { it.name != "." && it.name != ".." }.map { (if (it.isDirectory) "[DIR] " else "[FILE] ") + it.name }; context.mainExecutor.execute { remoteEntries.clear(); remoteEntries.addAll(formatted); resultText="Listagem atualizada: ${formatted.size} item(ns)" }; "Listagem concluída" } catch(e:Exception) { "Erro: ${e.message}" } finally { try { if(ftp.isConnected) ftp.disconnect() } catch(_:Exception){} }; context.mainExecutor.execute { resultText=message } }.start() }, enabled = host.isNotBlank() && (remotePort.toIntOrNull() ?: 0) in 1..65535) { Text("Listar/atualizar") }
                    OutlinedButton(onClick = { remotePath=remotePath.substringBeforeLast("/", "").ifBlank { "/" } }, enabled = remotePath != "/") { Text("Pasta anterior") }
                }
                remoteEntries.forEach { entry ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(entry, modifier = Modifier.weight(1f).clickable { val name=entry.removePrefix("[DIR] ").removePrefix("[FILE] "); if(entry.startsWith("[DIR]")) remotePath=remotePath.removeSuffix("/") + "/" + name else remotePath=remotePath.removeSuffix("/") + "/" + name; localPath=Environment.getExternalStorageDirectory().absolutePath + "/" + name })
                        if(entry.startsWith("[FILE]")) TextButton(onClick = { val p=remotePort.toIntOrNull(); val name=entry.removePrefix("[FILE] "); val remote=remotePath.removeSuffix("/") + "/" + name; val local=Environment.getExternalStorageDirectory().absolutePath + "/" + name; Thread { val msg=performFtpAction(host,p,remoteUser,remotePassword,"download",remote,local,""); context.mainExecutor.execute { resultText=msg } }.start() }) { Text("Baixar") }
                    }
                }
                OutlinedTextField(localPath, { localPath = it }, label = { Text("Caminho local para upload/download") }, singleLine = true)
                OutlinedTextField(remoteTargetPath, { remoteTargetPath = it }, label = { Text("Destino remoto (renomear/mover)") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = { val p=remotePort.toIntOrNull(); Thread { val result=performFtpAction(host,p,remoteUser,remotePassword,"download",remotePath,localPath,remoteTargetPath); context.mainExecutor.execute { resultText=result } }.start() }, enabled = host.isNotBlank() && (remotePort.toIntOrNull() ?: 0) in 1..65535) { Text("Baixar") }
                    Button(onClick = { val p=remotePort.toIntOrNull(); Thread { val result=performFtpAction(host,p,remoteUser,remotePassword,"upload",remotePath,localPath,remoteTargetPath); context.mainExecutor.execute { resultText=result } }.start() }, enabled = host.isNotBlank() && (remotePort.toIntOrNull() ?: 0) in 1..65535) { Text("Enviar") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { val p=remotePort.toIntOrNull(); Thread { val result=performFtpAction(host,p,remoteUser,remotePassword,"rename",remotePath,localPath,remoteTargetPath); context.mainExecutor.execute { resultText=result } }.start() }, enabled = remoteTargetPath.isNotBlank() && host.isNotBlank() && (remotePort.toIntOrNull() ?: 0) in 1..65535) { Text("Renomear/mover") }
                    OutlinedButton(onClick = { val p=remotePort.toIntOrNull(); Thread { val result=performFtpAction(host,p,remoteUser,remotePassword,"delete",remotePath,localPath,remoteTargetPath); context.mainExecutor.execute { resultText=result } }.start() }, enabled = remotePath.isNotBlank() && host.isNotBlank() && (remotePort.toIntOrNull() ?: 0) in 1..65535) { Text("Excluir remoto") }
                }
                OutlinedButton(onClick = { val p=remotePort.toIntOrNull(); Thread { val result=performFtpAction(host,p,remoteUser,remotePassword,"mkdir",remotePath,localPath,remoteTargetPath); context.mainExecutor.execute { resultText=result } }.start() }, enabled = remotePath.isNotBlank() && host.isNotBlank() && (remotePort.toIntOrNull() ?: 0) in 1..65535) { Text("Criar pasta remota") }
                if (profiles.isNotBlank()) {
                    Text("PERFIS SALVOS", style = MaterialTheme.typography.titleSmall)
                    profiles.split("\n").filter { it.isNotBlank() }.forEach { profile ->
                        val fields = profile.split("|")
                        if (fields.size >= 5) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(fields[0] + " • " + fields[1] + ":" + fields[2], modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                                TextButton(onClick = { profileName=fields[0]; host=fields[1]; remotePort=fields[2]; remoteUser=fields[3]; remotePassword=fields[4] }) { Text("Usar") }
                                TextButton(onClick = {
                                    profiles = profiles.split("\n").filter { it != profile }.joinToString("\n")
                                    context.getSharedPreferences("ftp_saved_connections", 0).edit().putString("data", profiles).apply()
                                }) { Text("Remover") }
                            }
                        }
                    }
                }
                if (resultText.isNotBlank()) Text(resultText, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Fechar") } }
    )
}

private fun performFtpAction(host: String, port: Int?, user: String, password: String, action: String, remotePath: String, localPath: String, targetPath: String): String {
    if (port == null || port !in 1..65535 || host.isBlank()) return "Host ou porta inválidos."
    val ftp = FTPClient()
    return try {
        ftp.connect(host.trim(), port)
        if (!ftp.login(user, password)) error("Login FTP recusado")
        ftp.enterLocalPassiveMode()
        ftp.setFileType(org.apache.commons.net.ftp.FTP.BINARY_FILE_TYPE)
        val success = when (action) {
            "download" -> {
                val target = File(localPath)
                target.parentFile?.mkdirs()
                target.outputStream().buffered().use { ftp.retrieveFile(remotePath, it) }
            }
            "upload" -> File(localPath).inputStream().buffered().use { ftp.storeFile(remotePath, it) }
            "rename" -> ftp.rename(remotePath, targetPath)
            "delete" -> ftp.deleteFile(remotePath)
            "mkdir" -> ftp.makeDirectory(remotePath)
            else -> false
        }
        if (success) "FTP: ação '$action' concluída." else "FTP: ação '$action' falhou: " + ftp.replyString
    } catch (e: Exception) { "FTP: " + e.message }
    finally { try { if (ftp.isConnected) { ftp.logout(); ftp.disconnect() } } catch (_: Exception) {} }
}

private fun playUiSound(context: android.content.Context, event: String = "click") {
    if (!context.getSharedPreferences("fm_settings", 0).getBoolean("ui_sounds", true)) return
    try {
        val soundRes = R.raw.lateralhud
        val player = MediaPlayer.create(context, soundRes) ?: return
        val volume = context.getSharedPreferences("fm_settings", 0).getFloat("sound_volume", 1.5f).coerceIn(0f, 2f)
        player.setVolume(volume.coerceAtMost(1f), volume.coerceAtMost(1f))
        player.setOnCompletionListener { mp -> mp.release() }
        player.setOnErrorListener { mp, _, _ -> mp.release(); true }
        player.start()
    } catch (_: Exception) {}
}

private fun playStartupSound(context: android.content.Context) {
    if (!context.getSharedPreferences("fm_settings", 0).getBoolean("ui_sounds", true) ||
        !context.getSharedPreferences("fm_settings", 0).getBoolean("startup_sound", true)) return
    try {
        val player = MediaPlayer.create(context, R.raw.startup) ?: return
        val volume = context.getSharedPreferences("fm_settings", 0).getFloat("sound_volume", 1.5f).coerceIn(0f, 2f)
        player.setVolume(volume.coerceAtMost(1f), volume.coerceAtMost(1f))
        player.setOnCompletionListener { mp -> mp.release() }
        player.setOnErrorListener { mp, _, _ -> mp.release(); true }
        player.start()
    } catch (_: Exception) {}
}

private fun getLocalFtpIp(): String {
    return try {
        java.net.NetworkInterface.getNetworkInterfaces().toList().flatMap { it.inetAddresses.toList() }
            .filterIsInstance<java.net.Inet4Address>()
            .firstOrNull { !it.isLoopbackAddress && (it.hostAddress.startsWith("192.") || it.hostAddress.startsWith("10.") || it.hostAddress.startsWith("172.")) }
            ?.hostAddress ?: "IP não disponível"
    } catch (_: Exception) { "IP não disponível" }
}

private fun hasAllFilesAccess(): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Environment.isExternalStorageManager() else true

private fun extractRarFile(context: android.content.Context, rar: File, currentFolder: File, callback: (String) -> Unit) {
    if (rar.extension.equals("zip", true)) {
        Thread { try { unzipFile(rar, currentFolder); context.mainExecutor.execute { callback("ZIP extraído aqui") } } catch (e: Exception) { context.mainExecutor.execute { callback("Erro ZIP: ${e.message}") } } }.start(); return
    }
    Thread {
        try {
            val ext = rar.extension.lowercase()
            val destination = File(currentFolder, rar.nameWithoutExtension)
            destination.mkdirs()
            if (ext == "rar") Junrar.extract(rar, destination)
            else if (ext in listOf("tar", "tgz", "gz", "bz2", "xz", "txz", "jar", "war", "ear", "apk", "ar", "cpio")) {
                var stream: java.io.InputStream = rar.inputStream().buffered()
                if (ext == "gz" || ext == "tgz") stream = GzipCompressorInputStream(stream)
                if (ext == "bz2") stream = BZip2CompressorInputStream(stream)
                if (ext == "xz" || ext == "txz") stream = XZCompressorInputStream(stream)
                TarArchiveInputStream(stream).use { tar ->
                    var entry = tar.nextTarEntry
                    while (entry != null) {
                        val out = File(destination, entry.name)
                        if (!out.canonicalPath.startsWith(destination.canonicalPath + File.separator)) throw SecurityException("Entrada inválida")
                        if (entry.isDirectory) out.mkdirs() else { out.parentFile?.mkdirs(); out.outputStream().buffered().use { tar.copyTo(it) } }
                        entry = tar.nextTarEntry
                    }
                }
            } else if (ext == "7z") {
                org.apache.commons.compress.archivers.sevenz.SevenZFile.builder().setFile(rar).get().use { sevenZ ->
                    val buffer = ByteArray(8192)
                    var entry = sevenZ.nextEntry
                    while (entry != null) {
                        val out = File(destination, entry.name)
                        if (!out.canonicalPath.startsWith(destination.canonicalPath + File.separator) && out.canonicalPath != destination.canonicalPath) throw SecurityException("Entrada 7z inválida")
                        if (entry.isDirectory) out.mkdirs() else {
                            out.parentFile?.mkdirs()
                            out.outputStream().buffered().use { output ->
                                var read = sevenZ.read(buffer)
                                while (read > 0) { output.write(buffer, 0, read); read = sevenZ.read(buffer) }
                            }
                        }
                        entry = sevenZ.nextEntry
                    }
                }
            } else throw IllegalArgumentException("Formato não suportado")
            context.mainExecutor.execute { callback("Extraído: " + destination.name) }
        } catch (e: Exception) {
            context.mainExecutor.execute { callback("Erro ao extrair: " + e.message) }
        }
    }.start()
}

private fun openFile(context: android.content.Context, file: File) {
    val extension = file.extension.lowercase()
    val mime = when (extension) { "doc" -> "application/msword"; "obj" -> "application/octet-stream"; "s28" -> "text/plain"; else -> MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension) ?: "*/*" }
    val uri = FileProvider.getUriForFile(context, context.packageName + ".provider", file)
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, mime)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    try { context.startActivity(Intent.createChooser(intent, "Abrir arquivo")) }
    catch (_: Exception) { Toast.makeText(context, "Nenhum aplicativo compatível encontrado.", Toast.LENGTH_SHORT).show() }
}

private fun decodeThumbnailBitmap(file: File, targetSizeDp: Int): android.graphics.Bitmap? {
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val targetPixels = (targetSizeDp * 2).coerceIn(56, 1800)
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= targetPixels && bounds.outHeight / (sample * 2) >= targetPixels) sample *= 2
        BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample.coerceAtLeast(1); inPreferredConfig = android.graphics.Bitmap.Config.RGB_565 })
    } catch (_: Exception) { null }
}

private val MEGADRIVE_BINARY_EXTENSIONS = setOf(
    "dat","bin","68k","rom","md","gen","smd","sms","gg","sg","32x",
    "art","tile","tiles","map","mapp","met","mne","nem","kos","kosinski",
    "pal","palette","plc","dplc","raw","unc","pcm","wav","vram","cram",
    "spr","sprite","obj","ani","anim","frame","tbl","table","offset",
    "macro","mac","lst","rel","abs","o","out","pat","pattern","chunk",
    "block","layout","collision","col","height","angle","sfx","mus","bin",
    "s1","s2","s3","s3k","scd","ssf","p"
)

private fun readTextFileSafely(file: File): String {
    require(file.isFile) { "Não é um arquivo regular." }
    require(file.length() <= 65536L) { "O arquivo ultrapassa 64 KB." }
    val bytes = file.inputStream().use { input ->
        val buffer = ByteArray(65537)
        val count = input.read(buffer)
        if (count > 65536) throw IllegalArgumentException("O arquivo ultrapassa 64 KB.")
        buffer.copyOf(count.coerceAtLeast(0))
    }
    if (bytes.any { it == 0.toByte() }) throw IllegalArgumentException("O arquivo contém dados binários.")
    return String(bytes, Charsets.UTF_8).removePrefix("\uFEFF")
}

private fun isEditableTextFile(file: File): Boolean {
    return file.extension.lowercase() in setOf(
        "txt","text","md","markdown","rst","rtf","json","jsonc","json5","lua","xml","html","htm","xhtml",
        "kt","kts","java","ini","cfg","conf","config","log","csv","tsv","yaml","yml","toml","properties",
        "sh","bash","zsh","py","python","js","jsx","ts","tsx","css","scss","sass","less","sql","c","h","cpp",
        "cc","hpp","cs","go","rs","rb","php","pl","pm","swift","dart","gradle","makefile","dockerfile","bat",
        "cmd","ps1","diff","patch","r","tex","asm","s","inc","gitignore","env","editorconfig","svg",
        "lib","equ","s28","tst","lst","mac","bin"
    )
}


private data class IsoEntry(val name: String, val extentSector: Long, val size: Long, val isDirectory: Boolean)
private fun isoUInt32LE(bytes: ByteArray, offset: Int): Long =
    (bytes[offset].toLong() and 0xFF) or ((bytes[offset + 1].toLong() and 0xFF) shl 8) or
    ((bytes[offset + 2].toLong() and 0xFF) shl 16) or ((bytes[offset + 3].toLong() and 0xFF) shl 24)

private fun isoRootEntry(iso: File): IsoEntry {
    java.io.RandomAccessFile(iso, "r").use { raf ->
        raf.seek(16L * 2048L)
        val pvd = ByteArray(2048); raf.readFully(pvd)
        if ((pvd[0].toInt() and 0xFF) != 1 || String(pvd, 1, 5, Charsets.US_ASCII) != "CD001")
            throw IllegalArgumentException("ISO 9660 inválida ou não suportada")
        val length = pvd[156].toInt() and 0xFF
        if (length < 34) throw IllegalArgumentException("Registro raiz inválido")
        val rec = pvd.copyOfRange(156, 156 + length)
        return IsoEntry("", isoUInt32LE(rec, 2), isoUInt32LE(rec, 10), true)
    }
}
private fun listIsoDirectory(iso: File, path: String): List<IsoEntry> {
    var dir = isoRootEntry(iso)
    for (part in path.trim('/').split('/').filter { it.isNotBlank() }) {
        dir = listIsoRecords(iso, dir).firstOrNull { it.isDirectory && it.name.equals(part, true) }
            ?: throw IllegalArgumentException("Diretório ISO não encontrado: $part")
    }
    return listIsoRecords(iso, dir).sortedWith(compareBy<IsoEntry> { !it.isDirectory }.thenBy { it.name.lowercase() })
}
private fun listIsoRecords(iso: File, directory: IsoEntry): List<IsoEntry> {
    if (directory.size <= 0 || directory.size > 64L * 1024L * 1024L) throw IllegalArgumentException("Tamanho do diretório ISO inválido")
    java.io.RandomAccessFile(iso, "r").use { raf ->
        raf.seek(directory.extentSector * 2048L)
        val data = ByteArray(directory.size.toInt()); raf.readFully(data)
        val result = mutableListOf<IsoEntry>(); var pos = 0
        while (pos < data.size) {
            val length = data[pos].toInt() and 0xFF
            if (length == 0) { pos = ((pos / 2048) + 1) * 2048; continue }
            if (length < 34 || pos + length > data.size) break
            val rec = data.copyOfRange(pos, pos + length); val nameLength = rec[32].toInt() and 0xFF
            if (nameLength > 0 && 33 + nameLength <= rec.size) {
                val rawName = rec.copyOfRange(33, 33 + nameLength)
                val special = rawName.size == 1 && (rawName[0].toInt() == 0 || rawName[0].toInt() == 1)
                if (!special) {
                    val name = String(rawName, Charsets.US_ASCII).substringBefore(';').trimEnd('.')
                    val isDir = (rec[25].toInt() and 0x02) != 0
                    if (name.isNotBlank()) result.add(IsoEntry(name, isoUInt32LE(rec, 2), isoUInt32LE(rec, 10), isDir))
                }
            }
            pos += length
        }
        return result
    }
}
private fun extractIsoEntry(iso: File, entry: IsoEntry, target: File) {
    if (entry.isDirectory) { target.mkdirs(); return }
    if (entry.size < 0 || entry.size > 2L * 1024L * 1024L * 1024L) throw IllegalArgumentException("Arquivo ISO muito grande ou tamanho inválido")
    target.parentFile?.mkdirs()
    java.io.RandomAccessFile(iso, "r").use { input ->
        input.seek(entry.extentSector * 2048L)
        target.outputStream().buffered().use { output ->
            val buffer = ByteArray(65536); var remaining = entry.size
            while (remaining > 0) {
                val count = input.read(buffer, 0, minOf(buffer.size.toLong(), remaining).toInt())
                if (count <= 0) throw java.io.EOFException("ISO terminou inesperadamente")
                output.write(buffer, 0, count); remaining -= count
            }
        }
    }
}
private fun extractIsoDirectory(iso: File, path: String, destination: File) {
    destination.mkdirs()
    for (entry in listIsoDirectory(iso, path)) {
        val safeName = entry.name.replace('/', '_').replace('\\', '_')
        val target = File(destination, safeName)
        if (entry.isDirectory) extractIsoDirectory(iso, path + entry.name.trimEnd('/') + "/", target)
        else extractIsoEntry(iso, entry, target)
    }
}

private fun rewriteZipEntryWithFile(archive: File, targetPath: String, replacementFile: File): Boolean {
    val temp = File(archive.parentFile, archive.name + ".edit_" + System.nanoTime())
    return try {
        java.util.zip.ZipFile(archive).use { sourceZip ->
            java.util.zip.ZipOutputStream(temp.outputStream().buffered()).use { outputZip ->
                val entries = sourceZip.entries()
                var replaced = false
                while (entries.hasMoreElements()) {
                    val entry = entries.nextElement()
                    val outputEntry = java.util.zip.ZipEntry(entry.name).apply {
                        comment = entry.comment
                        time = entry.time
                    }
                    outputZip.putNextEntry(outputEntry)
                    if (entry.name == targetPath) {
                        replacementFile.inputStream().buffered().use { it.copyTo(outputZip) }
                        replaced = true
                    } else if (!entry.isDirectory) {
                        sourceZip.getInputStream(entry).use { it.copyTo(outputZip) }
                    }
                    outputZip.closeEntry()
                }
                if (!replaced) error("Entrada não encontrada no ZIP")
            }
        }
        java.nio.file.Files.move(temp.toPath(), archive.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING)
        true
    } catch (_: Exception) {
        temp.delete()
        false
    }
}

private fun rewriteZipEntry(archive: File, targetPath: String, replacementPath: String?): Boolean {
    val temp = File(archive.parentFile, archive.name + ".rewrite_" + System.nanoTime())
    return try {
        java.util.zip.ZipFile(archive).use { sourceZip ->
            java.util.zip.ZipOutputStream(temp.outputStream().buffered()).use { outputZip ->
                val entries = sourceZip.entries()
                while (entries.hasMoreElements()) {
                    val entry = entries.nextElement()
                    val matches = if (targetPath.endsWith("/")) entry.name.startsWith(targetPath) else entry.name == targetPath
                    if (replacementPath == null && matches) continue
                    val outputName = if (replacementPath != null && matches) replacementPath + entry.name.removePrefix(targetPath) else entry.name
                    val outputEntry = java.util.zip.ZipEntry(outputName).apply { comment = entry.comment; time = entry.time; if (entry.method == java.util.zip.ZipEntry.STORED) { method = java.util.zip.ZipEntry.STORED; size = entry.size; compressedSize = entry.size; crc = entry.crc } }
                    outputZip.putNextEntry(outputEntry)
                    if (!entry.isDirectory) sourceZip.getInputStream(entry).use { it.copyTo(outputZip) }
                    outputZip.closeEntry()
                }
            }
        }
        java.nio.file.Files.move(temp.toPath(), archive.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING)
        true
    } catch (_: Exception) { temp.delete(); false }
}

private fun moveToTrash(source: File): Boolean {
    return try {
        val trash = File(Environment.getExternalStorageDirectory(), ".fm_trash")
        if (!trash.exists() && !trash.mkdirs()) return false
        val target = File(trash, System.currentTimeMillis().toString() + "_" + source.name)
        if (source.renameTo(target)) true else {
            copyRecursivelyWithProgress(source, target) { }
            source.deleteRecursively()
        }
    } catch (_: Exception) { false }
}

private fun readableSize(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    if (bytes < 1024 * 1024) return "%.1f KB".format(bytes / 1024.0)
    if (bytes < 1024L * 1024L * 1024L) return "%.1f MB".format(bytes / (1024.0 * 1024.0))
    return "%.2f GB".format(bytes / (1024.0 * 1024.0 * 1024.0))
}

private fun calculateTotalBytes(file: File): Long {
    if (file.isFile) return file.length()
    return file.listFiles()?.sumOf { calculateTotalBytes(it) } ?: 0L
}

private fun pasteFileWithProgress(source: File, destinationFolder: File, cut: Boolean, onProgress: (Long) -> Unit): Boolean {
    return try {
        val target = File(destinationFolder, source.name)
        if (source.canonicalFile == destinationFolder.canonicalFile || destinationFolder.canonicalPath.startsWith(source.canonicalPath + File.separator)) return false
        if (cut && source.renameTo(target)) {
            onProgress(calculateTotalBytes(source))
            true
        } else {
            var copied = 0L
            copyRecursivelyWithProgress(source, target) { chunk ->
                copied += chunk
                onProgress(copied)
            }
            if (cut) source.deleteRecursively()
            true
        }
    } catch (_: Exception) { false }
}

private fun copyRecursivelyWithProgress(source: File, target: File, onChunk: (Long) -> Unit) {
    if (source.isDirectory) {
        target.mkdirs()
        source.listFiles()?.forEach { child -> copyRecursivelyWithProgress(child, File(target, child.name), onChunk) }
    } else {
        target.parentFile?.mkdirs()
        source.inputStream().buffered().use { input ->
            target.outputStream().buffered().use { output ->
                val buffer = ByteArray(64 * 1024)
                var read = input.read(buffer)
                while (read > 0) {
                    output.write(buffer, 0, read)
                    onChunk(read.toLong())
                    read = input.read(buffer)
                }
            }
        }
    }
}

private fun zipFileOrFolder(source: File, zip: File): Boolean {
    return try {
        java.util.zip.ZipOutputStream(zip.outputStream().buffered()).use { zos ->
            zos.setLevel(java.util.zip.Deflater.BEST_COMPRESSION)
            fun add(entryFile: File, base: String) {
                val entryName = if (base.isEmpty()) entryFile.name else base + "/" + entryFile.name
                if (entryFile.isDirectory) {
                    zos.putNextEntry(java.util.zip.ZipEntry(entryName.trimEnd('/') + "/"))
                    zos.closeEntry()
                    entryFile.listFiles()?.forEach { add(it, entryName) }
                } else {
                    zos.putNextEntry(java.util.zip.ZipEntry(entryName))
                    entryFile.inputStream().buffered().use { it.copyTo(zos) }
                    zos.closeEntry()
                }
            }
            add(source, "")
        }
        true
    } catch (_: Exception) { zip.delete(); false }
}

private fun unzipFile(zip: File, destination: File) {
    java.util.zip.ZipInputStream(zip.inputStream().buffered()).use { zis ->
        var entry = zis.nextEntry
        while (entry != null) {
            val target = File(destination, entry.name)
            if (!target.canonicalPath.startsWith(destination.canonicalPath + File.separator) && target.canonicalPath != destination.canonicalPath) throw SecurityException("Entrada ZIP inválida")
            if (entry.isDirectory) target.mkdirs() else {
                target.parentFile?.mkdirs()
                target.outputStream().buffered().use { zis.copyTo(it) }
            }
            zis.closeEntry()
            entry = zis.nextEntry
        }
    }
}

private fun zipFilesToArchive(sources: List<File>, zip: File): Boolean {
    return try {
        java.util.zip.ZipOutputStream(zip.outputStream().buffered()).use { zos ->
            zos.setLevel(java.util.zip.Deflater.BEST_COMPRESSION)
            sources.forEach { source ->
                fun add(file: File, entryName: String) {
                    if (file.isDirectory) {
                        val dirName = entryName.trimEnd('/') + "/"
                        zos.putNextEntry(java.util.zip.ZipEntry(dirName)); zos.closeEntry()
                        file.listFiles()?.forEach { child -> add(child, dirName + child.name) }
                    } else {
                        zos.putNextEntry(java.util.zip.ZipEntry(entryName))
                        file.inputStream().buffered().use { it.copyTo(zos) }
                        zos.closeEntry()
                    }
                }
                add(source, source.name)
            }
        }
        true
    } catch (_: Exception) { zip.delete(); false }
}


private fun compressFiles(sources: List<File>, output: File, format: String): Boolean {
    return try {
        if (format == "ZIP") return zipFilesToArchive(sources, output)
        var stream: java.io.OutputStream = output.outputStream().buffered()
        stream = when (format) {
            "TAR.GZ" -> org.apache.commons.compress.compressors.gzip.GzipCompressorOutputStream(stream)
            "TAR.BZ2" -> org.apache.commons.compress.compressors.bzip2.BZip2CompressorOutputStream(stream)
            "TAR.XZ" -> org.apache.commons.compress.compressors.xz.XZCompressorOutputStream(stream)
            else -> stream
        }
        org.apache.commons.compress.archivers.tar.TarArchiveOutputStream(stream).use { tar ->
            fun add(file: File, entryName: String) {
                val entry = org.apache.commons.compress.archivers.tar.TarArchiveEntry(file, entryName)
                tar.putArchiveEntry(entry)
                if (file.isFile) file.inputStream().buffered().use { it.copyTo(tar) }
                tar.closeArchiveEntry()
                if (file.isDirectory) file.listFiles()?.forEach { child -> add(child, entryName.trimEnd('/') + "/" + child.name) }
            }
            sources.forEach { source -> add(source, source.name) }
            tar.finish()
        }
        true
    } catch (_: Exception) { output.delete(); false }
}
