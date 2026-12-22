package com.example.ui.library

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.SpeechTalk
import com.example.ui.components.formatRelativeDateFr
import com.example.ui.mindmap.CreateOrEditTalkDialog

@Composable
fun LibraryScreen(
    talks: List<SpeechTalk>,
    searchQuery: String,
    activeTalkId: String?,
    onSearchChange: (String) -> Unit,
    onOpenMindMap: (SpeechTalk) -> Unit,
    onOpenPupitre: (SpeechTalk) -> Unit,
    onCreateTalk: (talkNumber: String, title: String, objective: String, durationMinutes: Int) -> Unit,
    onUpdateTalkMeta: (talkId: String, talkNumber: String, title: String, objective: String, durationMinutes: Int, rescaleBranches: Boolean) -> Unit,
    onImportOutline: (String) -> Unit,
    onDuplicateTalk: (SpeechTalk) -> Unit,
    onDeleteTalk: (SpeechTalk) -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onPrintPdf: (SpeechTalk) -> Unit,
    onExportPdfFile: (SpeechTalk) -> Unit,
    modifier: Modifier = Modifier
) {
    var showImportOutlineDialog by remember { mutableStateOf(false) }
    var showCreateTalkDialog by remember { mutableStateOf(false) }
    var talkBeingEdited by remember { mutableStateOf<SpeechTalk?>(null) }
    var talkPendingDelete by remember { mutableStateOf<SpeechTalk?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                LibraryHeroHeader(
                    talkCount = talks.size,
                    onImportOutlineClick = { showImportOutlineDialog = true },
                    onExportJsonClick = onExportJson,
                    onImportJsonClick = onImportJson
                )
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("library_search_input"),
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    placeholder = { Text(stringResource(R.string.search_talks_hint)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = stringResource(R.string.cd_search)
                        )
                    },
                    trailingIcon = {
                        AnimatedVisibility(visible = searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchChange("") },
                                modifier = Modifier.testTag("clear_search_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Clear,
                                    contentDescription = stringResource(R.string.cd_clear_search)
                                )
                            }
                        }
                    }
                )
            }

            if (talks.isEmpty()) {
                item {
                    EmptyLibraryCard(
                        hasSearchQuery = searchQuery.isNotBlank(),
                        onCreateBlank = { showCreateTalkDialog = true },
                        onImportOutline = { showImportOutlineDialog = true }
                    )
                }
            } else {
                items(talks, key = { it.id }) { talk ->
                    SpeechTalkCard(
                        talk = talk,
                        isActive = talk.id == activeTalkId,
                        onOpenMindMap = { onOpenMindMap(talk) },
                        onOpenPupitre = { onOpenPupitre(talk) },
                        onEditTalk = { talkBeingEdited = talk },
                        onDuplicate = { onDuplicateTalk(talk) },
                        onDelete = { talkPendingDelete = talk },
                        onPrintPdf = { onPrintPdf(talk) },
                        onExportPdf = { onExportPdfFile(talk) }
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SmallFloatingActionButton(
                onClick = { showImportOutlineDialog = true },
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.testTag("fab_import_outline")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoFixHigh,
                    contentDescription = stringResource(R.string.action_import_outline)
                )
            }
            FloatingActionButton(
                onClick = { showCreateTalkDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("fab_new_talk")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.action_new_talk)
                )
            }
        }
    }

    if (showCreateTalkDialog) {
        CreateOrEditTalkDialog(
            initialTalk = null,
            onDismiss = { showCreateTalkDialog = false },
            onSave = { number, title, objective, durationMinutes, _ ->
                showCreateTalkDialog = false
                onCreateTalk(number, title, objective, durationMinutes)
            }
        )
    }

    talkBeingEdited?.let { target ->
        CreateOrEditTalkDialog(
            initialTalk = target,
            onDismiss = { talkBeingEdited = null },
            onSave = { number, title, objective, durationMinutes, rescaleBranches ->
                talkBeingEdited = null
                onUpdateTalkMeta(target.id, number, title, objective, durationMinutes, rescaleBranches)
            }
        )
    }

    if (showImportOutlineDialog) {
        ImportOutlineDialog(
            onDismiss = { showImportOutlineDialog = false },
            onImport = { raw ->
                showImportOutlineDialog = false
                onImportOutline(raw)
            }
        )
    }

    talkPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { talkPendingDelete = null },
            title = { Text("Supprimer ce discours ?") },
            text = {
                Text("« ${target.title} » sera définitivement retiré de votre bibliothèque locale.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteTalk(target)
                        talkPendingDelete = null
                    },
                    modifier = Modifier.testTag("confirm_delete_talk_button")
                ) {
                    Text("Supprimer")
                }
            },
            dismissButton = {
                TextButton(onClick = { talkPendingDelete = null }) {
                    Text("Annuler")
                }
            }
        )
    }
}

@Composable
private fun LibraryHeroHeader(
    talkCount: Int,
    onImportOutlineClick: () -> Unit,
    onExportJsonClick: () -> Unit,
    onImportJsonClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large),
        shape = MaterialTheme.shapes.large,
        tonalElevation = 4.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(172.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_library_banner_1797287852544),
                contentDescription = stringResource(R.string.cd_library_banner),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xEE0B1120),
                                Color(0xCC0B1120),
                                Color(0x440B1120)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "OrateurMind",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color(0xFFF8FAFC)
                    )
                    Text(
                        text = "$talkCount discours hors-ligne • Sauvegarde locale automatique",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFCBD5E1)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onImportOutlineClick,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("hero_import_outline_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoFixHigh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Importer un plan", style = MaterialTheme.typography.labelMedium)
                    }

                    OutlinedButton(
                        onClick = onExportJsonClick,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        border = BorderStroke(1.dp, Color(0x6694A3B8)),
                        modifier = Modifier.testTag("export_json_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = stringResource(R.string.action_export_json),
                            tint = Color(0xFFF8FAFC),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("JSON", color = Color(0xFFF8FAFC), style = MaterialTheme.typography.labelMedium)
                    }

                    OutlinedButton(
                        onClick = onImportJsonClick,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        border = BorderStroke(1.dp, Color(0x6694A3B8)),
                        modifier = Modifier.testTag("import_json_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.UploadFile,
                            contentDescription = stringResource(R.string.action_import_json),
                            tint = Color(0xFFF8FAFC),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Restaurer", color = Color(0xFFF8FAFC), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun SpeechTalkCard(
    talk: SpeechTalk,
    isActive: Boolean,
    onOpenMindMap: () -> Unit,
    onOpenPupitre: () -> Unit,
    onEditTalk: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onPrintPdf: () -> Unit,
    onExportPdf: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("speech_card_${talk.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = if (isActive) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
        },
        elevation = CardDefaults.cardElevation(defaultElevation = if (isActive) 4.dp else 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (talk.talkNumber.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = talk.talkNumber,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    val durationLabel = if (
                        talk.targetDurationMinutes > 0 &&
                        talk.branchesTotalMinutes != talk.targetDurationMinutes
                    ) {
                        "${talk.branchesTotalMinutes}/${talk.targetDurationMinutes} min"
                    } else {
                        "${talk.totalDurationMinutes} min"
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier
                            .clickable(onClick = onEditTalk)
                            .testTag("edit_duration_${talk.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = "Modifier la durée",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = durationLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }

                Text(
                    text = "${talk.branches.size} parties",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = talk.title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (talk.objective.isNotBlank()) {
                    Text(
                        text = talk.objective,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "Modifié le ${formatRelativeDateFr(talk.updatedAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = onOpenMindMap,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_mindmap_${talk.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountTree,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Carte", maxLines = 1)
                }

                Button(
                    onClick = onOpenPupitre,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_pupitre_${talk.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Pupitre", maxLines = 1)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onEditTalk,
                    modifier = Modifier.testTag("edit_talk_${talk.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Modifier le sujet et la durée"
                    )
                }
                IconButton(
                    onClick = onPrintPdf,
                    modifier = Modifier.testTag("print_pdf_${talk.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Print,
                        contentDescription = "Imprimer la feuille de route"
                    )
                }
                IconButton(
                    onClick = onExportPdf,
                    modifier = Modifier.testTag("export_pdf_${talk.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PictureAsPdf,
                        contentDescription = stringResource(R.string.action_export_pdf)
                    )
                }
                IconButton(
                    onClick = onDuplicate,
                    modifier = Modifier.testTag("duplicate_${talk.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = stringResource(R.string.cd_duplicate_talk)
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_${talk.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_talk),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyLibraryCard(
    hasSearchQuery: Boolean,
    onCreateBlank: () -> Unit,
    onImportOutline: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.AccountTree,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp)
            )
            Text(
                text = if (hasSearchQuery) "Aucun discours trouvé" else "Votre bibliothèque est vide",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = if (hasSearchQuery) {
                    "Essayez un autre mot-clé ou effacez la recherche."
                } else {
                    "Créez un discours ou importez un plan texte brut pour générer votre première carte mentale."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!hasSearchQuery) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onCreateBlank) {
                        Text("Nouveau discours")
                    }
                    Button(onClick = onImportOutline) {
                        Text("Importer un plan")
                    }
                }
            }
        }
    }
}
