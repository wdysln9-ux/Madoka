/*
 * Madoka — Android video player
 * Copyright (C) 2026 wdysln9-ux
 * Modified on 2026-12-07.
 *
 * This program is free software: you can redistribute it and/or modify it under
 * the terms of the GNU General Public License as published by the Free Software
 * Foundation, either version 3 of the License, or (at your option) any later version.
 * This program is distributed WITHOUT ANY WARRANTY; without even the implied
 * warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the LICENSE file for details.
 */
package app.madoka

import android.Manifest
import android.app.Activity
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import dev.jdtech.mpv.MPVLib
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val MadokaOrange = Color(0xFFF47521)
private val MadokaBackground = Color(0xFF101010)
private val MadokaSurface = Color(0xFF1D1D1D)
private const val PREFS = "madoka_settings"

private fun videoPermission(): String =
    if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_VIDEO
    else Manifest.permission.READ_EXTERNAL_STORAGE

data class MadokaVideo(
    val uri: Uri,
    val name: String,
    val duration: Long,
    val size: Long,
    val dateAdded: Long = 0L
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(16, 16, 16)
        window.navigationBarColor = android.graphics.Color.rgb(16, 16, 16)
        setContent { MadokaRoot() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MadokaRoot() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    var allowed by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, videoPermission()) == PackageManager.PERMISSION_GRANTED)
    }
    var videos by remember { mutableStateOf(emptyList<MadokaVideo>()) }
    var selected by remember { mutableStateOf<MadokaVideo?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var gridMode by remember { mutableStateOf(prefs.getBoolean("grid", true)) }
    var sortNewest by remember { mutableStateOf(prefs.getBoolean("newest", true)) }
    var cinematic by remember { mutableStateOf(prefs.getBoolean("cinematic", true)) }
    var blurAmount by remember { mutableFloatStateOf(prefs.getFloat("blur", 24f)) }
    var keepScreenOn by remember { mutableStateOf(prefs.getBoolean("keep_screen", true)) }

    fun scanVideos() {
        val found = mutableListOf<MadokaVideo>()
        val collection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        val columns = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DATE_ADDED
        )
        runCatching {
            context.contentResolver.query(
                collection, columns, null, null,
                if (sortNewest) MediaStore.Video.Media.DATE_ADDED + " DESC" else MediaStore.Video.Media.DATE_ADDED + " ASC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    found += MadokaVideo(
                        ContentUris.withAppendedId(collection, id),
                        cursor.getString(nameCol) ?: "Video",
                        cursor.getLong(durationCol),
                        cursor.getLong(sizeCol),
                        cursor.getLong(dateCol)
                    )
                }
            }
        }
        videos = found
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        allowed = granted
        if (granted) scanVideos()
    }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val item = readVideoMetadata(context, uri)
            videos = (videos.filterNot { it.uri == uri } + item)
            selected = item
        }
    }

    LaunchedEffect(allowed, sortNewest) { if (allowed) scanVideos() }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = MadokaOrange,
        secondary = MadokaOrange,
        background = MadokaBackground,
        surface = MadokaSurface,
        onPrimary = Color.Black
    )) {
        Surface(Modifier.fillMaxSize(), color = MadokaBackground) {
            when {
                selected != null -> MadokaPlayer(
                    video = selected!!,
                    cinematic = cinematic,
                    blurAmount = blurAmount,
                    keepScreenOn = keepScreenOn,
                    onBack = { selected = null }
                )
                showSettings -> MadokaSettings(
                    gridMode = gridMode,
                    onGridChange = { gridMode = it; prefs.edit().putBoolean("grid", it).apply() },
                    sortNewest = sortNewest,
                    onSortChange = { sortNewest = it; prefs.edit().putBoolean("newest", it).apply() },
                    cinematic = cinematic,
                    onCinematicChange = { cinematic = it; prefs.edit().putBoolean("cinematic", it).apply() },
                    blurAmount = blurAmount,
                    onBlurChange = { blurAmount = it; prefs.edit().putFloat("blur", it).apply() },
                    keepScreenOn = keepScreenOn,
                    onKeepScreenChange = { keepScreenOn = it; prefs.edit().putBoolean("keep_screen", it).apply() },
                    onBack = { showSettings = false }
                )
                else -> Scaffold(
                    containerColor = MadokaBackground,
                    topBar = {
                        TopAppBar(
                            title = {
                                Column {
                                    Text("Madoka", fontSize = 23.sp, fontWeight = FontWeight.Bold)
                                    Text("Pemutar video", fontSize = 12.sp, color = Color.Gray)
                                }
                            },
                            actions = {
                                IconButton(onClick = { filePicker.launch(arrayOf("video/*")) }) {
                                    Icon(Icons.Rounded.Add, "Buka file", tint = MadokaOrange)
                                }
                                IconButton(onClick = { showSettings = true }) {
                                    Icon(Icons.Rounded.Settings, "Pengaturan", tint = MadokaOrange)
                                }
                                IconButton(onClick = { if (allowed) scanVideos() }) {
                                    Icon(Icons.Rounded.Refresh, "Muat ulang", tint = MadokaOrange)
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MadokaBackground,
                                titleContentColor = Color.White
                            )
                        )
                    }
                ) { padding ->
                    Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Perpustakaan", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.weight(1f))
                            Text("${videos.size} video", color = Color.Gray, fontSize = 13.sp)
                        }
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            placeholder = { Text("Cari video…") },
                            leadingIcon = { Icon(Icons.Rounded.Search, null) },
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MadokaOrange,
                                unfocusedBorderColor = Color(0xFF343434),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            )
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(if (sortNewest) "Terbaru" else "Terlama", color = Color.Gray, fontSize = 12.sp)
                            Spacer(Modifier.weight(1f))
                            IconButton(onClick = { gridMode = !gridMode; prefs.edit().putBoolean("grid", gridMode).apply() }) {
                                Icon(if (gridMode) Icons.Rounded.ViewList else Icons.Rounded.GridView, "Ubah tampilan", tint = MadokaOrange)
                            }
                        }
                        val filtered = videos.filter { it.name.contains(search, ignoreCase = true) }
                        when {
                            !allowed && videos.isEmpty() -> MadokaEmpty("Akses video diperlukan", "Izinkan Madoka membaca video di perangkat.") {
                                permissionLauncher.launch(videoPermission())
                            }
                            filtered.isEmpty() -> MadokaEmpty(
                                if (search.isBlank()) "Belum ada video" else "Video tidak ditemukan",
                                if (search.isBlank()) "Pilih file video atau izinkan akses perpustakaan." else "Coba kata kunci lain."
                            ) { if (search.isBlank()) filePicker.launch(arrayOf("video/*")) else search = "" }
                            gridMode -> LazyVerticalGrid(
                                columns = GridCells.Adaptive(148.dp),
                                contentPadding = PaddingValues(bottom = 28.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(filtered, key = { it.uri.toString() }) { video ->
                                    MadokaVideoCard(video) { selected = video }
                                }
                            }
                            else -> LazyColumn(contentPadding = PaddingValues(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(filtered.size, key = { filtered[it].uri.toString() }) { index ->
                                    MadokaVideoRow(filtered[index]) { selected = filtered[index] }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MadokaVideoCard(video: MadokaVideo, onClick: () -> Unit) {
    Column(Modifier.clip(RoundedCornerShape(14.dp)).background(MadokaSurface).clickable(onClick = onClick).padding(10.dp)) {
        Box(
            Modifier.fillMaxWidth().height(96.dp).clip(RoundedCornerShape(9.dp)).background(Color(0xFF292421)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Movie, null, tint = MadokaOrange, modifier = Modifier.size(38.dp))
            Text(formatTime(video.duration), Modifier.align(Alignment.BottomEnd).padding(5.dp)
                .background(Color.Black.copy(alpha = .8f), RoundedCornerShape(4.dp)).padding(4.dp), fontSize = 10.sp)
        }
        Spacer(Modifier.height(9.dp))
        Text(video.name, maxLines = 2, overflow = TextOverflow.Ellipsis, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Text(formatSize(video.size), color = Color.Gray, fontSize = 11.sp)
    }
}

@Composable
private fun MadokaVideoRow(video: MadokaVideo, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MadokaSurface).clickable(onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(64.dp, 48.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF292421)), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Movie, null, tint = MadokaOrange)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(video.name, maxLines = 2, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium, fontSize = 13.sp)
            Text("${formatTime(video.duration)}  ·  ${formatSize(video.size)}", color = Color.Gray, fontSize = 11.sp)
        }
        Icon(Icons.Rounded.PlayArrow, null, tint = MadokaOrange)
    }
}

@Composable
private fun MadokaEmpty(title: String, message: String, action: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(Icons.Rounded.FolderOpen, null, tint = MadokaOrange, modifier = Modifier.size(52.dp))
        Spacer(Modifier.height(16.dp))
        Text(title, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text(message, color = Color.Gray)
        Spacer(Modifier.height(18.dp))
        Button(onClick = action, colors = ButtonDefaults.buttonColors(containerColor = MadokaOrange, contentColor = Color.Black)) {
            Text("Pilih video")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MadokaSettings(
    gridMode: Boolean,
    onGridChange: (Boolean) -> Unit,
    sortNewest: Boolean,
    onSortChange: (Boolean) -> Unit,
    cinematic: Boolean,
    onCinematicChange: (Boolean) -> Unit,
    blurAmount: Float,
    onBlurChange: (Float) -> Unit,
    keepScreenOn: Boolean,
    onKeepScreenChange: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    var showLegal by remember { mutableStateOf(false) }
    Scaffold(
        containerColor = MadokaBackground,
        topBar = {
            TopAppBar(
                title = { Text("Pengaturan", fontWeight = FontWeight.SemiBold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, "Kembali") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MadokaBackground, titleContentColor = Color.White)
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp)) {
            Text("Perpustakaan", color = MadokaOrange, fontWeight = FontWeight.SemiBold)
            SettingSwitch("Tampilan grid", "Tampilkan video dalam bentuk kartu", gridMode, onGridChange)
            SettingSwitch("Urutan terbaru", "Video terbaru ditampilkan lebih dahulu", sortNewest, onSortChange)
            Spacer(Modifier.height(16.dp))
            Text("Pemutar", color = MadokaOrange, fontWeight = FontWeight.SemiBold)
            SettingSwitch("Cinematic Lighting", "Gunakan warna video sebagai cahaya latar", cinematic, onCinematicChange)
            Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Intensitas blur", fontWeight = FontWeight.Medium)
                    Spacer(Modifier.weight(1f))
                    Text("${blurAmount.toInt()} dp", color = Color.Gray)
                }
                Slider(value = blurAmount, onValueChange = onBlurChange, valueRange = 0f..60f, enabled = cinematic, colors = SliderDefaults.colors(thumbColor = MadokaOrange, activeTrackColor = MadokaOrange))
                Text("Rentang 0–60 dp. Efek diterapkan pada cahaya latar, bukan pada gambar video.", color = Color.Gray, fontSize = 12.sp)
            }
            SettingSwitch("Layar tetap aktif", "Cegah layar mati saat video diputar", keepScreenOn, onKeepScreenChange)
            Spacer(Modifier.height(20.dp))
            Text("Tentang Madoka", color = MadokaOrange, fontWeight = FontWeight.SemiBold)
            Text("Madoka 1.0.0 · Pemutar video Android", color = Color.Gray, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp))
            TextButton(onClick = { showLegal = true }) {
                Text("Lisensi dan pemberitahuan hukum", color = MadokaOrange)
            }
        }
    }
    if (showLegal) {
        AlertDialog(
            onDismissRequest = { showLegal = false },
            title = { Text("Lisensi perangkat lunak") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Madoka · Hak cipta © 2026 wdysln9-ux.")
                    Text("Madoka didistribusikan berdasarkan GNU General Public License versi 3 atau versi lebih baru (GPL-3.0-or-later).")
                    Text("Kamu berhak membagikan dan mengubah aplikasi ini sesuai ketentuan GPL. Kode sumber tersedia di github.com/wdysln9-ux/Madoka.")
                    Text("Aplikasi ini disediakan TANPA GARANSI, sejauh diizinkan oleh hukum yang berlaku.")
                    Text("Salinan lisensi lengkap tersedia pada berkas LICENSE di repositori. Pemberitahuan komponen pihak ketiga tersedia pada THIRD_PARTY_NOTICES.md.")
                }
            },
            confirmButton = { TextButton(onClick = { showLegal = false }) { Text("Tutup") } }
        )
    }
}

@Composable
private fun SettingSwitch(title: String, description: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Medium)
            Text(description, color = Color.Gray, fontSize = 12.sp)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = MadokaOrange))
    }
}

@Composable
private fun MadokaPlayer(
    video: MadokaVideo,
    cinematic: Boolean,
    blurAmount: Float,
    keepScreenOn: Boolean,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    var speed by remember(video.uri) { mutableFloatStateOf(1f) }
    
    var showSpeed by remember { mutableStateOf(false) }
    var showVolume by remember { mutableStateOf(false) }
    var engine by remember(video.uri) { mutableStateOf("Media3") }
    var mpvView by remember(video.uri) { mutableStateOf<MadokaMpvView?>(null) }
    var audioBoost by remember(video.uri) { mutableFloatStateOf(1f) }
    var backdrop by remember(video.uri) { mutableStateOf<Bitmap?>(null) }
    val player = remember(video.uri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(video.uri))
            prepare()
            playWhenReady = true
        }
    }

    LaunchedEffect(video.uri) {
        backdrop = withContext(Dispatchers.IO) {
            runCatching {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context, video.uri)
                    retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                } finally {
                    retriever.release()
                }
            }.getOrNull()
        }
    }
    LaunchedEffect(keepScreenOn) {
        if (keepScreenOn) activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
    LaunchedEffect(engine) {
        player.playWhenReady = engine == "Media3"
        if (engine == "mpv") player.pause()
    }
    LaunchedEffect(engine, speed, mpvView) {
        if (engine == "mpv") mpvView?.setSpeed(speed)
    }
    LaunchedEffect(engine, audioBoost, mpvView) {
        if (engine == "mpv") mpvView?.setAudioBoost(audioBoost)
    }
    DisposableEffect(video.uri) {
        onDispose { mpvView?.release() }
    }
    DisposableEffect(player) {
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            player.release()
        }
    }
    var loudness by remember(player) { mutableStateOf<LoudnessEnhancer?>(null) }
    DisposableEffect(player) {
        val listener = object : androidx.media3.common.Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                loudness?.release()
                loudness = if (audioSessionId != 0) runCatching {
                    LoudnessEnhancer(audioSessionId).apply { enabled = true }
                }.getOrNull() else null
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            loudness?.release()
            loudness = null
        }
    }

    Box(Modifier.fillMaxSize().background(MadokaBackground)) {
        if (cinematic && backdrop != null && blurAmount > 0f) {
            androidx.compose.foundation.Image(
                bitmap = backdrop!!.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxWidth().height(360.dp).align(Alignment.TopCenter)
                    .blur(blurAmount.dp),
                alpha = .48f
            )
            Box(Modifier.fillMaxWidth().height(390.dp).align(Alignment.TopCenter)
                .background(MadokaBackground.copy(alpha = .38f)))
        }
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, "Kembali", tint = Color.White) }
                Text(video.name, Modifier.weight(1f), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
                IconButton(onClick = { showSpeed = true }) { Icon(Icons.Rounded.Speed, "Kecepatan", tint = MadokaOrange) }
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Media3", "mpv").forEach { option ->
                    FilterChip(
                        selected = engine == option,
                        onClick = { engine = option },
                        label = { Text(option) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MadokaOrange,
                            selectedLabelColor = Color.Black
                        )
                    )
                }
                if (engine == "mpv") {
                    Text("FFmpeg · libass", color = Color.Gray, fontSize = 11.sp, modifier = Modifier.align(Alignment.CenterVertically))
                }
            }
            if (engine == "Media3") {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            this.player = player
                            useController = true
                            setShowBuffering(PlayerView.SHOW_BUFFERING_ALWAYS)
                            setControllerAutoShow(true)
                        }
                    },
                    update = { it.player = player },
                    modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                )
            } else {
                AndroidView(
                    factory = { ctx ->
                        MadokaMpvView(ctx, video.uri, speed, audioBoost).also { mpvView = it }
                    },
                    update = {
                        it.setSpeed(speed)
                        it.setAudioBoost(audioBoost)
                        if (mpvView !== it) mpvView = it
                    },
                    onRelease = {
                        it.release()
                        if (mpvView === it) mpvView = null
                    },
                    modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(Color.Black)
                )
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(video.name, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text("${engine}  ·  ${speed}×", color = Color.Gray, fontSize = 12.sp)
                }
                IconButton(onClick = { showVolume = true }) {
                    Icon(Icons.Rounded.VolumeUp, "Audio boost", tint = MadokaOrange)
                }
            }
            Text("Kecepatan dan penguatan audio dapat diubah selama pemutaran.", Modifier.padding(horizontal = 18.dp), color = Color.Gray, fontSize = 12.sp)
        }
    }

    if (showSpeed) {
        AlertDialog(
            onDismissRequest = { showSpeed = false },
            title = { Text("Kecepatan pemutaran") },
            text = {
                Column {
                    listOf(.5f, .75f, 1f, 1.25f, 1.5f, 1.75f, 2f).forEach { value ->
                        TextButton(onClick = {
                            speed = value
                            player.playbackParameters = PlaybackParameters(value)
                            mpvView?.setSpeed(value)
                            showSpeed = false
                        }, modifier = Modifier.fillMaxWidth()) {
                            Text(if (speed == value) "✓  ${value}×" else "${value}×", color = if (speed == value) MadokaOrange else Color.White)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSpeed = false }) { Text("Tutup") } }
        )
    }
    if (showVolume) {
        AlertDialog(
            onDismissRequest = { showVolume = false },
            title = { Text("Audio boost") },
            text = {
                Column {
                    Text("${(audioBoost * 100).toInt()}%", color = Color.Gray)
                    Slider(
                        value = audioBoost,
                        onValueChange = {
                            audioBoost = it
                            loudness?.setTargetGain(((it - 1f) * 600f).toInt())
                            if (engine == "mpv") mpvView?.setAudioBoost(it)
                        },
                        valueRange = 0f..2f,
                        colors = SliderDefaults.colors(thumbColor = MadokaOrange, activeTrackColor = MadokaOrange)
                    )
                    Text("100% adalah volume normal. Penguatan di atas 100% dapat membuat audio pecah.", color = Color.Gray, fontSize = 12.sp)
                }
            },
            confirmButton = { TextButton(onClick = { showVolume = false }) { Text("Selesai") } },
            dismissButton = { TextButton(onClick = { audioBoost = 1f; loudness?.setTargetGain(0); showVolume = false }) { Text("Reset") } }
        )
    }
}

/**
 * Surface-backed libmpv host. A file descriptor is kept alive for the entire
 * playback session so SAF and MediaStore content:// URIs remain readable.
 */
private class MadokaMpvView(
    context: Context,
    private val mediaUri: Uri,
    initialSpeed: Float,
    initialAudioBoost: Float
) : SurfaceView(context), SurfaceHolder.Callback {
    private var mpv: MPVLib? = null
    private var descriptor: ParcelFileDescriptor? = null
    private var surfaceAttached = false
    private var released = false
    private var speed = initialSpeed
    private var audioBoost = initialAudioBoost

    init {
        setBackgroundColor(android.graphics.Color.BLACK)
        holder.addCallback(this)
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        if (released) return
        runCatching {
            val instance = mpv ?: (MPVLib.create(context)
                ?: error("libmpv could not be created")).also { created ->
                created.setOptionString("vo", "gpu")
                created.setOptionString("gpu-context", "android")
                created.setOptionString("hwdec", "mediacodec-copy")
                created.setOptionString("sub-auto", "all")
                created.setOptionString("keep-open", "yes")
                created.setOptionString("config", "no")
                created.setOptionString("terminal", "no")
                created.init()
                mpv = created
            }

            instance.attachSurface(holder.surface)
            surfaceAttached = true

            val fd = descriptor ?: (context.contentResolver.openFileDescriptor(mediaUri, "r")
                ?: error("Cannot open selected video")).also { descriptor = it }
            instance.command(arrayOf("loadfile", "/proc/self/fd/${fd.fd}", "replace"))
            instance.setPropertyDouble("speed", speed.toDouble())
            instance.setPropertyDouble("volume", audioBoost.toDouble() * 100.0)
        }.onFailure {
            android.util.Log.e("Madoka", "libmpv failed to start playback", it)
        }
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) = Unit

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        if (surfaceAttached) {
            runCatching { mpv?.detachSurface() }
            surfaceAttached = false
        }
    }

    fun setSpeed(value: Float) {
        speed = value
        runCatching { mpv?.setPropertyDouble("speed", value.toDouble()) }
    }

    fun setAudioBoost(value: Float) {
        audioBoost = value
        runCatching { mpv?.setPropertyDouble("volume", value.toDouble() * 100.0) }
    }

    fun release() {
        if (released) return
        released = true
        holder.removeCallback(this)
        if (surfaceAttached) {
            runCatching { mpv?.detachSurface() }
            surfaceAttached = false
        }
        runCatching { mpv?.destroy() }
        mpv = null
        runCatching { descriptor?.close() }
        descriptor = null
    }
}

private fun readVideoMetadata(context: Context, uri: Uri): MadokaVideo {
    var name = uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':') ?: "Video pilihan"
    var size = 0L
    var duration = 0L
    runCatching {
        context.contentResolver.query(uri, arrayOf(
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.SIZE,
            MediaStore.Video.VideoColumns.DURATION
        ), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(MediaStore.MediaColumns.SIZE)
                val durationIndex = cursor.getColumnIndex(MediaStore.Video.VideoColumns.DURATION)
                if (nameIndex >= 0) name = cursor.getString(nameIndex) ?: name
                if (sizeIndex >= 0) size = cursor.getLong(sizeIndex)
                if (durationIndex >= 0) duration = cursor.getLong(durationIndex)
            }
        }
    }
    return MadokaVideo(uri, name, duration, size)
}

private fun formatTime(ms: Long): String {
    if (ms <= 0L) return "--:--"
    val seconds = ms / 1000
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val remainder = seconds % 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, remainder) else "%d:%02d".format(minutes, remainder)
}

private fun formatSize(bytes: Long): String = when {
    bytes <= 0L -> "Ukuran tidak diketahui"
    bytes >= 1_000_000_000 -> "%.1f GB".format(bytes / 1_000_000_000.0)
    else -> "%.0f MB".format(bytes / 1_000_000.0)
}
