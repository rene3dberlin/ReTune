package de.retune.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.media.MediaMetadataRetriever
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.net.URL
import org.json.JSONObject

private data class RecordingMatch(
    val title: String,
    val artist: String,
    val date: String,
    val releaseId: String
)

private suspend fun findRecordings(title: String, artist: String): List<RecordingMatch> = withContext(Dispatchers.IO) {
    val query = buildString {
        if (title.isNotBlank()) append("recording:\"").append(title.replace("\"", "")).append("\"")
        if (artist.isNotBlank()) {
            if (isNotEmpty()) append(" AND ")
            append("artist:\"").append(artist.replace("\"", "")).append("\"")
        }
    }
    if (query.isBlank()) return@withContext emptyList()
    val encoded = URLEncoder.encode(query, "UTF-8")
    val connection = (URL("https://musicbrainz.org/ws/2/recording/?query=$encoded&fmt=json&limit=8").openConnection() as HttpURLConnection)
    try {
        connection.connectTimeout = 10000
        connection.readTimeout = 12000
        connection.setRequestProperty("User-Agent", "ReTune/0.1 (Android music metadata lookup)")
        connection.setRequestProperty("Accept", "application/json")
        val body = connection.inputStream.bufferedReader().use { it.readText() }
        val recordings = JSONObject(body).optJSONArray("recordings") ?: return@withContext emptyList()
        buildList {
            for (i in 0 until recordings.length()) {
                val item = recordings.optJSONObject(i) ?: continue
                val credits = item.optJSONArray("artist-credit")
                val artistName = if (credits != null && credits.length() > 0) {
                    credits.optJSONObject(0)?.optJSONObject("artist")?.optString("name").orEmpty()
                        .ifBlank { credits.optJSONObject(0)?.optString("name").orEmpty() }
                } else ""
                val releases = item.optJSONArray("releases")
                val release = releases?.optJSONObject(0)
                add(RecordingMatch(
                    title = item.optString("title"),
                    artist = artistName,
                    date = release?.optString("date").orEmpty().ifBlank { "Jahr unbekannt" },
                    releaseId = release?.optString("id").orEmpty()
                ))
            }
        }
    } finally {
        connection.disconnect()
    }
}

private val Ink = Color(0xFF080D17)
private val Panel = Color(0xFF111B2B)
private val Cyan = Color(0xFF4DD9E8)
private val Muted = Color(0xFF91A2B8)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ReTuneApp() }
    }
}

@Composable
private fun ReTuneApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val preferences = remember { context.getSharedPreferences("retune_settings", android.content.Context.MODE_PRIVATE) }
    var audioUri by remember { mutableStateOf<Uri?>(null) }
    var audioName by remember { mutableStateOf("Noch kein Titel ausgewählt") }
    var artist by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var outputUri by remember { mutableStateOf(preferences.getString("output_tree_uri", null)?.let(Uri::parse)) }
    var status by remember { mutableStateOf("Bereit für deine Musik") }
    var sourceMatches by remember { mutableStateOf(false) }
    var matches by remember { mutableStateOf<List<RecordingMatch>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            audioUri = uri
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            audioName = uri.lastPathSegment?.substringAfterLast('/') ?: "Audiodatei"
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE).orEmpty()
                artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST).orEmpty()
                if (title.isBlank()) title = audioName.substringBeforeLast('.', audioName)
            } catch (_: Exception) { title = audioName.substringBeforeLast('.', audioName) }
            finally { retriever.release() }
            status = "Datei geladen – bereit zur Analyse"
            sourceMatches = false
            matches = emptyList()
        }
    }
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            outputUri = uri
            preferences.edit().putString("output_tree_uri", uri.toString()).apply()
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            status = "Zielordner gespeichert"
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Ink, surface = Panel, primary = Cyan, onBackground = Color.White,
        onSurface = Color.White, secondary = Muted
    )) {
        Surface(Modifier.fillMaxSize(), color = Ink) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(44.dp).background(Brush.linearGradient(listOf(Cyan, Color(0xFF3475D5))), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.GraphicEq, null, tint = Ink, modifier = Modifier.size(27.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("ReTune", fontSize = 25.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("MUSIC RESTORATION STUDIO", fontSize = 9.sp, color = Muted, letterSpacing = 2.sp)
                    }
                    Spacer(Modifier.weight(1f))
                    Surface(color = Color(0xFF15313B), shape = CircleShape) {
                        Text("LOCAL", Modifier.padding(horizontal = 11.dp, vertical = 6.dp), color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(28.dp))
                Text("Deine Musik. Neu erlebt.", fontSize = 27.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                Text("Aufnahme finden, Klang prüfen und sauber restaurieren.", color = Muted, fontSize = 14.sp)
                Spacer(Modifier.height(22.dp))
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
                    Column(Modifier.fillMaxWidth().padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.LibraryMusic, null, tint = Cyan)
                            Spacer(Modifier.width(9.dp))
                            Text("QUELLDATEI", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(audioName, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                        if (audioUri != null) Text("Importiert · Original bleibt unverändert", color = Cyan, fontSize = 12.sp)
                        Spacer(Modifier.height(14.dp))
                        Button(onClick = { audioPicker.launch(arrayOf("audio/*")) }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF203449))) {
                            Icon(Icons.Rounded.FolderOpen, null); Spacer(Modifier.width(8.dp)); Text("Musik vom Handy öffnen")
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
                    Column(Modifier.padding(18.dp)) {
                        Text("RESTAURIERUNGS-MODUS", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AutoFixHigh, null, tint = Cyan)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Intelligente Restaurierung", color = Color.White, fontWeight = FontWeight.SemiBold)
                                Text("Original suchen – sonst Aufnahme reparieren", color = Muted, fontSize = 12.sp)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
                    Column(Modifier.padding(18.dp)) {
                        Text("DATEI-INFORMATIONEN", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(title, { title = it }, label = { Text("Titel") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(artist, { artist = it }, label = { Text("Interpret") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
                    Column(Modifier.fillMaxWidth().padding(18.dp)) {
                        Text("ORIGINALAUFNAHME FINDEN", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                        Spacer(Modifier.height(8.dp))
                        Text("ReTune sucht anhand von Titel und Interpret nach passenden Musikdatenbank-Einträgen. Du entscheidest, welcher Treffer stimmt.", color = Muted, fontSize = 12.sp)
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = {
                                val searchText = listOf(title, artist).filter { it.isNotBlank() }.joinToString(" ")
                                val encoded = URLEncoder.encode(searchText, "UTF-8")
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=$encoded"))
                                context.startActivity(intent)
                                status = "YouTube-Suche geöffnet. Wiedergabe erfolgt offiziell in YouTube; ReTune übernimmt keine Tonspur."
                            },
                            enabled = title.isNotBlank() || artist.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Search, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Titel auf YouTube suchen")
                        }
                        Text("YouTube dient hier zum Finden und offiziellen Abspielen. Eine Audio-Extraktion oder Stream-Aufzeichnung findet nicht statt.", color = Muted, fontSize = 11.sp)
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                searching = true
                                matches = emptyList()
                                status = "Suche in MusicBrainz läuft …"
                                scope.launch {
                                    val result = runCatching { findRecordings(title, artist) }
                                    matches = result.getOrDefault(emptyList())
                                    searching = false
                                    status = when {
                                        result.isFailure -> "Quellenabgleich fehlgeschlagen. Bitte Internetverbindung prüfen."
                                        matches.isEmpty() -> "Keine eindeutigen Treffer. Du kannst Titel und Interpret prüfen."
                                        else -> "${matches.size} mögliche Aufnahme(n) gefunden – bitte bestätigen."
                                    }
                                }
                            },
                            enabled = audioUri != null && !searching && (title.isNotBlank() || artist.isNotBlank()),
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF203449))
                        ) {
                            if (searching) CircularProgressIndicator(Modifier.size(18.dp), color = Cyan, strokeWidth = 2.dp)
                            else Icon(Icons.Rounded.Search, null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (searching) "Suche läuft …" else "Passende Originale suchen")
                        }
                        matches.forEach { match ->
                            Spacer(Modifier.height(9.dp))
                            Surface(color = Color(0xFF19283A), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().clickable {
                                title = match.title
                                artist = match.artist
                                sourceMatches = true
                                status = "Metadaten-Treffer bestätigt. Die Audiodatei wurde noch nicht ersetzt."
                            }) {
                                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(match.title, color = Color.White, fontWeight = FontWeight.SemiBold)
                                        Text(match.artist, color = Muted, fontSize = 12.sp)
                                        Text(match.date, color = Muted, fontSize = 11.sp)
                                    }
                                    Icon(Icons.Rounded.CheckCircle, null, tint = if (sourceMatches && title == match.title && artist == match.artist) Cyan else Muted)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                OutlinedButton(onClick = { folderPicker.launch(null) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Folder, null); Spacer(Modifier.width(8.dp)); Text(if (outputUri == null) "Speicherordner festlegen" else "Speicherordner ausgewählt")
                }
                Spacer(Modifier.height(12.dp))
                Button(onClick = {
                    status = when {
                        audioUri == null -> "Bitte zuerst eine Musikdatei öffnen."
                        outputUri == null -> "Bitte zuerst den Zielordner festlegen."
                        else -> "Import bereit. Bitte zuerst passende Originalaufnahmen suchen oder Metadaten prüfen."
                    }
                }, modifier = Modifier.fillMaxWidth().height(54.dp), enabled = audioUri != null, colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Ink)) {
                    Icon(Icons.Rounded.GraphicEq, null); Spacer(Modifier.width(9.dp)); Text("Analyse starten", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(12.dp))
                Text(status, color = Muted, fontSize = 12.sp)
                Spacer(Modifier.height(20.dp))
                Text("ReTune verarbeitet deine Audiodateien auf dem Gerät. Online-Abfragen werden nur für Musik-Metadaten und Cover verwendet.", color = Muted, fontSize = 11.sp)
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
