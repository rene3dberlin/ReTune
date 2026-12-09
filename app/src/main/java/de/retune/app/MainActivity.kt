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
    var audioUri by remember { mutableStateOf<Uri?>(null) }
    var audioName by remember { mutableStateOf("Noch kein Titel ausgewählt") }
    var artist by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var outputUri by remember { mutableStateOf<Uri?>(null) }
    var status by remember { mutableStateOf("Bereit für deine Musik") }
    var sourceMatches by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current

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
        }
    }
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            outputUri = uri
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
                OutlinedButton(onClick = { folderPicker.launch(null) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Folder, null); Spacer(Modifier.width(8.dp)); Text(if (outputUri == null) "Speicherordner festlegen" else "Speicherordner ausgewählt")
                }
                Spacer(Modifier.height(12.dp))
                Button(onClick = {
                    status = when {
                        audioUri == null -> "Bitte zuerst eine Musikdatei öffnen."
                        outputUri == null -> "Bitte zuerst den Zielordner festlegen."
                        else -> "Import bereit. Quellenabgleich und Audio-Engine werden als nächste Verarbeitungsschritte aktiviert."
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
