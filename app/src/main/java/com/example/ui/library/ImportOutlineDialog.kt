package com.example.ui.library

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.parser.OutlineParser

private const val SAMPLE_OUTLINE_TEMPLATE = """No 42 L'effet de l'amour sur notre vie quotidienne
Objectif : Montrer comment l'amour sincère renforce nos relations et notre sérénité.

1. Un amour authentique et agissant (4 min)
- L'amour dépasse la simple émotion passagère (1 Corinthiens 13:4, 5)
- Il se manifeste par des gestes concrets [lire 1 Jean 3:18]
- Exemple d'entraide dans la famille [Image 1]

2. Surmonter les tensions avec patience (12 min)
- Écouter avant de répondre (Proverbes 18:13)
- Pardonner librement renforce la paix intérieure [lire Colossiens 3:13]
- Illustration : Le pont solide bâti pierre après pierre [Illustration]

3. Cultiver cette qualité chaque jour (14 min)
- Identifier un besoin chez notre prochain (Philippiens 2:4)
- La gratitude nourrit l'affection [lire 1 Corinthiens 16:14]
"""

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ImportOutlineDialog(
    onDismiss: () -> Unit,
    onImport: (String) -> Unit
) {
    val context = LocalContext.current
    var rawText by remember { mutableStateOf("") }
    var fileReadError by remember { mutableStateOf<String?>(null) }

    val openTextFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                    it.readText()
                }
                if (!content.isNullOrBlank()) {
                    rawText = content
                    fileReadError = null
                } else {
                    fileReadError = "Le fichier sélectionné est vide."
                }
            } catch (e: Exception) {
                fileReadError = "Impossible de lire ce fichier texte."
            }
        }
    }

    val previewTalk by remember(rawText) {
        derivedStateOf {
            if (rawText.isBlank()) null else OutlineParser.parse(rawText)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 620.dp)
                .padding(vertical = 16.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoFixHigh,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Importer un plan structuré",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_import_outline_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close_dialog)
                        )
                    }
                }

                Text(
                    text = "Collez un plan existant ou ouvrez un fichier .txt / .md : les titres « No X », durées « (4 min) », références « (Jean 17:3) », versets « [lire ...] » et médias « [Image 1] » sont détectés automatiquement.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            openTextFileLauncher.launch(arrayOf("text/*", "application/octet-stream"))
                        },
                        modifier = Modifier.testTag("import_outline_file_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Description,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_import_outline_file))
                    }

                    OutlinedButton(
                        onClick = {
                            rawText = SAMPLE_OUTLINE_TEMPLATE
                            fileReadError = null
                        },
                        modifier = Modifier.testTag("fill_sample_outline_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentPaste,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Charger un exemple")
                    }
                }

                fileReadError?.let { errorMsg ->
                    Text(
                        text = errorMsg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                OutlinedTextField(
                    value = rawText,
                    onValueChange = { rawText = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .testTag("import_outline_input"),
                    label = { Text("Texte du plan") },
                    placeholder = { Text("No 12 Titre du discours\n1. Introduction (4 min)\n- Idée clé [lire Jean 17:3]") }
                )

                previewTalk?.let { preview ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Aperçu détecté",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "${preview.talkNumber.ifBlank { "Thème" }} : ${preview.title}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            val nodeCount = preview.branches.sumOf { it.subNodes.size }
                            Text(
                                text = "${preview.branches.size} partie(s) • $nodeCount sous-nœud(s) • ${preview.totalDurationMinutes} min au total",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(onClick = onDismiss) {
                        Text("Annuler")
                    }
                    Spacer(modifier = Modifier.padding(horizontal = 6.dp))
                    Button(
                        onClick = { onImport(rawText) },
                        enabled = rawText.isNotBlank(),
                        modifier = Modifier.testTag("confirm_import_outline_button")
                    ) {
                        Text("Générer la carte")
                    }
                }
            }
        }
    }
}
