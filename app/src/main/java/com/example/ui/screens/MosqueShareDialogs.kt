package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.design.GlassAlertDialog
import com.example.core.design.GlassOutlinedTextField
import com.example.core.design.LocalAppColors
import com.example.core.design.SecondaryGlassButton
import com.example.core.design.findActivity
import com.example.core.design.launchSafely
import com.example.domain.model.QrMatrix
import com.example.domain.model.QrMatrixEncoder
import com.example.ui.AppViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.Locale

@Composable
internal fun QrCodeMatrixBox(
    matrix: QrMatrix,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .padding(14.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .sizeIn(maxWidth = 240.dp, maxHeight = 240.dp)
                .aspectRatio(1f)
        ) {
            if (matrix.size <= 0 || size.minDimension <= 1f) return@Canvas
            val moduleSize = size.width / matrix.size.toFloat()
            for (y in 0 until matrix.size) {
                for (x in 0 until matrix.size) {
                    if (matrix.get(x, y)) {
                        drawRect(
                            color = Color.Black,
                            topLeft = Offset(x * moduleSize, y * moduleSize),
                            size = Size(moduleSize + 0.35f, moduleSize + 0.35f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun MosqueQrShareDialog(
    mosqueId: String,
    mosqueName: String,
    viewModel: AppViewModel,
    onDismiss: () -> Unit
) {
    val c = LocalAppColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var prettyJson by remember(mosqueId) { mutableStateOf<String?>(null) }
    var compactJson by remember(mosqueId) { mutableStateOf<String?>(null) }
    var qrMatrix by remember(mosqueId) { mutableStateOf<QrMatrix?>(null) }

    LaunchedEffect(mosqueId) {
        val raw = viewModel.exportMosqueJson(mosqueId)
        prettyJson = raw
        if (raw != null) {
            val (minified, matrix) = withContext(Dispatchers.Default) {
                val min = runCatching { JSONObject(raw).toString() }.getOrDefault(raw)
                min to QrMatrixEncoder.encodeUtf8(min)
            }
            compactJson = minified
            qrMatrix = matrix
        }
    }

    val saveJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val raw = prettyJson ?: return@rememberLauncherForActivityResult
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val out = context.contentResolver.openOutputStream(uri)
                        ?: error("Android did not grant write access.")
                    out.bufferedWriter().use { it.write(raw) }
                }
            }.onSuccess {
                viewModel.reportInfo("Saved $mosqueName timetable JSON.")
            }.onFailure { err ->
                if (err is CancellationException) throw err
                viewModel.reportError("Mosque Export", err.message ?: "Could not save mosque JSON.")
            }
        }
    }

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Share $mosqueName", color = c.textPrimary) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val matrix = qrMatrix
                if (matrix != null) {
                    QrCodeMatrixBox(
                        matrix = matrix,
                        modifier = Modifier
                            .fillMaxWidth(0.86f)
                            .testTag("mosque_qr_matrix")
                    )
                    Text(
                        text = "Scan to transfer this mosque profile JSON offline (${compactJson?.length ?: 0} bytes · QR v${matrix.version}). Unentered slots stay blank.",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textSecondary
                    )
                } else if (prettyJson != null) {
                    Text(
                        text = "This profile has multiple large schedules (${compactJson?.length ?: 0} bytes), so save or send it directly as a .json file.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary
                    )
                } else {
                    Text(
                        text = "Preparing mosque timetable bundle...",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary
                    )
                }

                SecondaryGlassButton(
                    text = "Save .json file",
                    icon = Icons.Outlined.QrCode2,
                    onClick = {
                        val safeName = mosqueName.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "-").trim('-')
                        saveJsonLauncher.launchSafely("${safeName.ifBlank { "mosque" }}-timetable.json")
                            .onFailure {
                                viewModel.reportError("Mosque Export", "No file manager is available to save JSON files.")
                            }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mosque_save_json_button")
                )
                SecondaryGlassButton(
                    text = "Share JSON text",
                    icon = Icons.Outlined.Share,
                    onClick = {
                        val raw = prettyJson ?: return@SecondaryGlassButton
                        val sendIntent = Intent(Intent.ACTION_SEND)
                            .setType("text/plain")
                            .putExtra(Intent.EXTRA_SUBJECT, "$mosqueName timetable JSON")
                            .putExtra(Intent.EXTRA_TEXT, raw)
                        val chooser = Intent.createChooser(sendIntent, "Share mosque JSON").apply {
                            if (context.findActivity() == null) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        runCatching {
                            context.startActivity(chooser)
                        }.onFailure { err ->
                            viewModel.reportError("Export", err.message ?: "No app available to share JSON.")
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mosque_share_json_button")
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done", color = c.accentInk) }
        }
    )
}

@Composable
internal fun MosqueJsonPasteImportDialog(
    onDismiss: () -> Unit,
    onImportJson: (String) -> Unit
) {
    val c = LocalAppColors.current
    var rawJson by rememberSaveable { mutableStateOf("") }

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Paste mosque JSON / QR payload", color = c.textPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Paste a scanned QR text or shared mosque JSON bundle. Imported profiles arrive as a new mosque without overwriting existing ones.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary
                )
                GlassOutlinedTextField(
                    value = rawJson,
                    onValueChange = { rawJson = it },
                    label = { Text("Mosque JSON") },
                    minLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mosque_paste_json_input")
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (rawJson.isNotBlank()) {
                        onImportJson(rawJson.trim())
                        onDismiss()
                    }
                },
                modifier = Modifier.testTag("mosque_paste_json_confirm")
            ) { Text("Import", color = c.accentInk) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = c.textSecondary) }
        }
    )
}
