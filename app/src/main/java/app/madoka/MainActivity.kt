package app.madoka

import android.Manifest
import android.content.ContentUris
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

private val MadokaOrange = Color(0xFFF47521)
private val MadokaBackground = Color(0xFF101010)
private val MadokaSurface = Color(0xFF1D1D1D)
private fun videoPermission() = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_VIDEO else Manifest.permission.READ_EXTERNAL_STORAGE

data class MadokaVideo(val uri: Uri, val name: String, val duration: Long, val size: Long)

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
    var allowed by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, videoPermission()) == PackageManager.PERMISSION_GRANTED) }
    var videos by remember { mutableStateOf(emptyList<MadokaVideo>()) }
    var selected by remember { mutableStateOf<MadokaVideo?>(null) }

    fun scanVideos() {
        val found = mutableListOf<MadokaVideo>()
        val collection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        val columns = arrayOf(MediaStore.Video.Media._ID, MediaStore.Video.Media.DISPLAY_NAME, MediaStore.Video.Media.DURATION, MediaStore.Video.Media.SIZE)
        context.contentResolver.query(collection, columns, null, null, MediaStore.Video.Media.DATE_ADDED + " DESC")?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                found += MadokaVideo(ContentUris.withAppendedId(collection, id), cursor.getString(nameCol) ?: "Video", cursor.getLong(durationCol), cursor.getLong(sizeCol))
            }
        }
        videos = found
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        allowed = granted
        if (granted) scanVideos()
    }
    LaunchedEffect(allowed) { if (allowed) scanVideos() }

    MaterialTheme(colorScheme = darkColorScheme(primary = MadokaOrange, secondary = MadokaOrange, background = MadokaBackground, surface = MadokaSurface)) {
        Surface(Modifier.fillMaxSize(), color = MadokaBackground) {
            if (selected != null) {
                MadokaPlayer(video = selected!!, onBack = { selected = null })
            } else {
                Scaffold(
                    containerColor = MadokaBackground,
                    topBar = {
                        TopAppBar(
                            title = { Column {
                                Text("Madoka", fontSize = 23.sp, fontWeight = FontWeight.Bold)
                                Text("Pemutar video", fontSize = 12.sp, color = Color.Gray)
                            } },
                            actions = { IconButton(onClick = { if (allowed) scanVideos() }) { Icon(Icons.Rounded.Refresh, "Muat ulang", tint = MadokaOrange) } },
                            colors = TopAppBarDefaults.topAppBarColors(containerColor = MadokaBackground, titleContentColor = Color.White)
                        )
                    }
                ) { padding ->
                    Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Perpustakaan", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.weight(1f))
                            Text("${videos.size} video", color = Color.Gray, fontSize = 13.sp)
                        }
                        Spacer(Modifier.height(14.dp))
                        when {
                            !allowed -> MadokaEmpty("Akses video diperlukan", "Izinkan Madoka membaca video di perangkat.") { permissionLauncher.launch(videoPermission()) }
                            videos.isEmpty() -> MadokaEmpty("Belum ada video", "Video lokal akan muncul di sini.") { scanVideos() }
                            else -> LazyVerticalGrid(
                                columns = GridCells.Adaptive(148.dp),
                                contentPadding = PaddingValues(bottom = 24.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(videos, key = { it.uri.toString() }) { video ->
                                    Column(
                                        Modifier.clip(RoundedCornerShape(14.dp)).background(MadokaSurface)
                                            .clickable { selected = video }.padding(10.dp)
                                    ) {
                                        Box(
                                            Modifier.fillMaxWidth().height(94.dp).clip(RoundedCornerShape(9.dp)).background(Color(0xFF292421)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.Movie, null, tint = MadokaOrange, modifier = Modifier.size(38.dp))
                                            Text(formatTime(video.duration), Modifier.align(Alignment.BottomEnd).padding(5.dp)
                                                .background(Color.Black, RoundedCornerShape(4.dp)).padding(4.dp), fontSize = 10.sp)
                                        }
                                        Spacer(Modifier.height(9.dp))
                                        Text(video.name, maxLines = 2, overflow = TextOverflow.Ellipsis, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                        Text(formatSize(video.size), color = Color.Gray, fontSize = 11.sp)
                                    }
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
private fun MadokaEmpty(title: String, message: String, action: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(Icons.Rounded.FolderOpen, null, tint = MadokaOrange, modifier = Modifier.size(52.dp))
        Spacer(Modifier.height(16.dp))
        Text(title, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text(message, color = Color.Gray)
        Spacer(Modifier.height(18.dp))
        Button(onClick = action, colors = ButtonDefaults.buttonColors(containerColor = MadokaOrange, contentColor = Color.Black)) { Text("Lanjutkan") }
    }
}

@Composable
private fun MadokaPlayer(video: MadokaVideo, onBack: () -> Unit) {
    val context = LocalContext.current
    val player = remember(video.uri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(video.uri))
            prepare()
            playWhenReady = true
        }
    }
    DisposableEffect(player) { onDispose { player.release() } }
    Column(Modifier.fillMaxSize().background(MadokaBackground)) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("‹", Modifier.clickable(onClick = onBack).padding(horizontal = 12.dp), fontSize = 32.sp, color = Color.White)
            Text(video.name, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
        }
        AndroidView(
            factory = { ctx -> PlayerView(ctx).apply {
                this.player = player
                useController = true
                setShowBuffering(PlayerView.SHOW_BUFFERING_ALWAYS)
            } },
            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)
        )
        Spacer(Modifier.height(16.dp))
        Text(video.name, Modifier.padding(horizontal = 18.dp), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Text("Pemutaran lokal · Media3", Modifier.padding(18.dp), color = Color.Gray, fontSize = 12.sp)
    }
}

private fun formatTime(ms: Long): String {
    val seconds = ms / 1000
    return "%d:%02d".format(seconds / 60, seconds % 60)
}
private fun formatSize(bytes: Long): String =
    if (bytes >= 1_000_000_000) "%.1f GB".format(bytes / 1_000_000_000.0) else "%.0f MB".format(bytes / 1_000_000.0)
