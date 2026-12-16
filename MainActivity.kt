package com.mypocketai.app

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import org.json.JSONObject

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { PocketScreen(this) }
    }
}

@Composable
fun PocketScreen(context: Context) {
    val audio = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    var message by remember { mutableStateOf("Ready") }
    var syncBusy by remember { mutableStateOf(false) }
    val dark = Color(0xFF101322)
    val panel = Color(0xFF1B2135)
    val accent = Color(0xFF8B7CFF)
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) message = "Photo permission granted. Tap Sync Photos again."
        else message = "Photo permission denied."
    }

    MaterialTheme(colorScheme = darkColorScheme(
        background = dark, surface = panel, primary = accent,
        onBackground = Color.White, onSurface = Color.White
    )) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().background(dark).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text("MyPocket AI", fontSize = 29.sp, color = Color.White)
                Text("Your personal pocket assistant", color = Color.LightGray)
            }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(22.dp)) {
                    Column(Modifier.padding(18.dp)) {
                        Text("SYSTEM STATUS", color = accent, fontSize = 12.sp)
                        Spacer(Modifier.height(8.dp))
                        Text(message, color = Color.White)
                        Spacer(Modifier.height(12.dp))
                        Button(
                            enabled = !syncBusy,
                            onClick = {
                                if (Build.VERSION.SDK_INT <= 32 &&
                                    context.checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                                    permission.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
                                } else {
                                    syncBusy = true
                                    message = "Sync started..."
                                    Thread {
                                        val result = syncPhotos(context)
                                        (context as ComponentActivity).runOnUiThread {
                                            message = result
                                            syncBusy = false
                                        }
                                    }.start()
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (syncBusy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            else Icon(Icons.Default.CloudUpload, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Sync Photos to Telegram Backend")
                        }
                        Text("Only files synced from this phone can be retrieved by the Telegram bot.", color = Color.LightGray, fontSize = 11.sp)
                    }
                }
            }
            item { Text("VOLUME CONTROL", color = accent, fontSize = 13.sp) }
            item { VolumeCard("Media", AudioManager.STREAM_MUSIC, audio, Icons.Default.MusicNote) }
            item { VolumeCard("Call", AudioManager.STREAM_VOICE_CALL, audio, Icons.Default.Call) }
            item { VolumeCard("Ringtone", AudioManager.STREAM_RING, audio, Icons.Default.Notifications) }
            item { VolumeCard("Alarm", AudioManager.STREAM_ALARM, audio, Icons.Default.Alarm) }
            item {
                Text("Telegram commands: /start  /help  /status  /photos  /recent  /get ID",
                    color = Color.LightGray, fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun VolumeCard(title: String, stream: Int, audio: AudioManager, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    val max = remember(stream) { audio.getStreamMaxVolume(stream).coerceAtLeast(1) }
    var current by remember(stream) { mutableFloatStateOf(audio.getStreamVolume(stream).toFloat()) }
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1B2135)), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = Color(0xFF8B7CFF))
                Spacer(Modifier.width(10.dp))
                Text(title, color = Color.White)
                Spacer(Modifier.weight(1f))
                Text("${(current / max * 100).toInt()}%", color = Color(0xFFB8B0FF))
            }
            Slider(
                value = current, onValueChange = {
                    current = it
                    audio.setStreamVolume(stream, it.toInt(), 0)
                }, valueRange = 0f..max.toFloat()
            )
            Row {
                TextButton(onClick = { current = 0f; audio.setStreamVolume(stream, 0, 0) }) { Text("Mute") }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = {
                    current = (current + 1).coerceAtMost(max.toFloat())
                    audio.setStreamVolume(stream, current.toInt(), 0)
                }) { Text("+") }
                TextButton(onClick = {
                    current = (current - 1).coerceAtLeast(0f)
                    audio.setStreamVolume(stream, current.toInt(), 0)
                }) { Text("−") }
            }
        }
    }
}

data class PhotoItem(val uri: Uri, val name: String, val date: Long, val mime: String)

fun syncPhotos(context: Context): String {
    if (ServerConfig.BASE_URL.contains("YOUR-BACKEND-DOMAIN") ||
        ServerConfig.APP_API_KEY.startsWith("REPLACE_")) return "Set backend URL and app API key in ServerConfig.kt first."
    val resolver = context.contentResolver
    val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
    val projection = arrayOf(MediaStore.Images.Media._ID, MediaStore.Images.Media.DISPLAY_NAME,
        MediaStore.Images.Media.DATE_ADDED, MediaStore.Images.Media.MIME_TYPE)
    var sent = 0
    try {
        resolver.query(collection, projection, null, null, "${MediaStore.Images.Media.DATE_ADDED} DESC")?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
            val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.MIME_TYPE)
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val name = cursor.getString(nameCol) ?: "photo_$id"
                val date = cursor.getLong(dateCol) * 1000
                val mime = cursor.getString(mimeCol) ?: "image/jpeg"
                val uri = ContentUris.withAppendedId(collection, id)
                val temp = File(context.cacheDir, "sync_$id")
                resolver.openInputStream(uri)?.use { input -> FileOutputStream(temp).use { output -> input.copyTo(output) } } ?: continue
                val meta = JSONObject().put("name", name).put("mime", mime).put("createdAt", date)
                val body = MultipartBody.Builder().setType(MultipartBody.FORM)
                    .addFormDataPart("meta", meta.toString())
                    .addFormDataPart("file", name, temp.asRequestBody(mime.toMediaType())).build()
                val request = Request.Builder().url(ServerConfig.BASE_URL.trimEnd('/') + "/api/index")
                    .addHeader("x-api-key", ServerConfig.APP_API_KEY).post(body).build()
                val client = OkHttpClient.Builder().callTimeout(90, TimeUnit.SECONDS).build()
                client.newCall(request).execute().use { response -> if (response.isSuccessful) sent++ }
                temp.delete()
            }
        }
        return "Sync complete: $sent photo(s) uploaded."
    } catch (e: Exception) { return "Sync failed: ${e.message ?: "unknown error"}" }
}
