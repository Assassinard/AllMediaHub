package com.allmedia.hub

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.webkit.URLUtil
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { AllMediaHub() } }
    }
}

private fun mediaDir(ctx: Context): File =
    File(ctx.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "AllMediaHub").apply { mkdirs() }

@Composable
fun AllMediaHub() {
    val ctx = LocalContext.current
    val player = remember { ExoPlayer.Builder(ctx).build() }
    DisposableEffect(Unit) { onDispose { player.release() } }

    var tab by remember { mutableIntStateOf(0) }
    var url by remember { mutableStateOf("") }
    var files by remember { mutableStateOf(mediaDir(ctx).listFiles()?.toList() ?: emptyList()) }

    fun play(uri: Uri) {
        player.setMediaItem(MediaItem.fromUri(uri)); player.prepare(); player.play()
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) { play(uri); tab = 0 }
    }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        AndroidView(
            factory = { PlayerView(it).apply { this.player = player } },
            modifier = Modifier.fillMaxWidth().height(220.dp)
        )
        TabRow(selectedTabIndex = tab) {
            Tab(tab == 0, { tab = 0 }, text = { Text("Player") })
            Tab(tab == 1, { tab = 1 }, text = { Text("Downloader") })
        }
        Column(Modifier.padding(16.dp)) {
            if (tab == 0) {
                Button(onClick = { picker.launch("*/*") }) { Text("Datei öffnen") }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = url, onValueChange = { url = it },
                    label = { Text("Stream-URL (mp3, mp4, m3u8 …)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(onClick = { if (url.isNotBlank()) play(Uri.parse(url.trim())) }) { Text("Abspielen") }
            } else {
                OutlinedTextField(
                    value = url, onValueChange = { url = it },
                    label = { Text("Direkter Datei-Link") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row {
                    Button(onClick = {
                        val u = url.trim()
                        if (!URLUtil.isNetworkUrl(u)) {
                            Toast.makeText(ctx, "Ungültiger Link", Toast.LENGTH_SHORT).show()
                        } else {
                            val name = URLUtil.guessFileName(u, null, null)
                            val req = DownloadManager.Request(Uri.parse(u))
                                .setTitle(name)
                                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                                .setDestinationInExternalFilesDir(ctx, Environment.DIRECTORY_DOWNLOADS, "AllMediaHub/$name")
                            (ctx.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).enqueue(req)
                            Toast.makeText(ctx, "Download gestartet", Toast.LENGTH_SHORT).show()
                        }
                    }) { Text("Herunterladen") }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(onClick = { files = mediaDir(ctx).listFiles()?.toList() ?: emptyList() }) { Text("Aktualisieren") }
                }
                Text("Nur für Inhalte, die du herunterladen darfst.", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                LazyColumn {
                    items(files) { f ->
                        Text(f.name, Modifier.fillMaxWidth().clickable { play(Uri.fromFile(f)); tab = 0 }.padding(vertical = 12.dp))
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}
