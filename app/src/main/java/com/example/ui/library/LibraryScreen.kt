package com.example.ui.library

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.VerticalDivider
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
import com.example.model.SpeechBranch
import com.example.model.SpeechTalk
import com.example.model.SubNodeType
import com.example.ui.components.JwStudyReaderDialog
import com.example.ui.components.JwStudyReaderPanel
import com.example.ui.components.StudyReaderTarget
import com.example.ui.components.StudySource
import com.example.ui.components.SubNodeTypeChip
import com.example.ui.components.branchColorForIndex
import com.example.ui.components.formatRelativeDateFr
import com.example.ui.mindmap.CreateOrEditTalkDialog
import com.example.ui.theme.LocalIsDarkTheme

@Composable
fun LibraryScreen(
    talks: List<SpeechTalk>,
    searchQuery: String,
    activeTalkId: String?,
    isDarkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    onSearchChange: (String) -> Unit,
    onOpenMindMap: (SpeechTalk) -> Unit,
    onOpenPupitre: (SpeechTalk) -> Unit,
    onCreateTalk: (talkNumber: String, title: String, objective: String, durationMinutes: Int, initialBranches: List<SpeechBranch>?) -> Unit,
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
    var selectedPreviewId by remember(activeTalkId) { mutableStateOf(activeTalkId) }
    var studyReaderTarget by remember { mutableStateOf<StudyReaderTarget?>(null) }

    val previewTalk = remember(talks, selectedPreviewId, activeTalkId) {
        talks.find { it.id == selectedPreviewId }
            ?: talks.find { it.id == activeTalkId }
            ?: talks.firstOrNull()
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isDesktopSplit = maxWidth >= 960.dp

        val listContent: @Composable (Modifier) -> Unit = { listMod ->
            Box(modifier = listMod.fillMaxHeight()) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (isDesktopSplit) Modifier else Modifier.widthIn(max = 860.dp)
                        )
                        .align(Alignment.TopCenter),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        LibraryHeroHeader(
                            talkCount = talks.size,
                            isDarkMode = isDarkMode,
                            onToggleDarkMode = onToggleDarkMode,
                            onCreateTalkClick = { showCreateTalkDialog = true },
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
                        isActive = talk.id == (previewTalk?.id ?: activeTalkId),
                        onSelectPreview = { selectedPreviewId = talk.id },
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
        }

        if (isDesktopSplit) {
            Row(modifier = Modifier.fillMaxSize()) {
                listContent(Modifier.weight(0.5f))
                VerticalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                Box(
                    modifier = Modifier
                        .weight(0.5f)
                        .fillMaxHeight()
                ) {
                    val activeReader = studyReaderTarget
                    if (activeReader != null) {
                        JwStudyReaderPanel(
                            target = activeReader,
                            onClose = { studyReaderTarget = null },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (previewTalk != null) {
                        TalkPreviewDetailPane(
                            talk = previewTalk,
                            onOpenMindMap = { onOpenMindMap(previewTalk) },
                            onOpenPupitre = { onOpenPupitre(previewTalk) },
                            onPrintPdf = { onPrintPdf(previewTalk) },
                            onOpenReference = { ref, note, localText ->
                                studyReaderTarget = StudyReaderTarget(
                                    reference = ref,
                                    noteText = note,
                                    localVerseText = localText,
                                    initialSource = StudySource.JW_STUDY_BIBLE
                                )
                            }
                        )
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (talks.isEmpty()) {
                                    "Aucun plan disponible. Créez un discours ou importez un plan."
                                } else {
                                    "Sélectionnez un discours pour afficher son aperçu."
                                },
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        } else {
            listContent(Modifier.fillMaxSize())
        }

        if (studyReaderTarget != null && !isDesktopSplit) {
            JwStudyReaderDialog(
                target = studyReaderTarget!!,
                onDismiss = { studyReaderTarget = null }
            )
        }
    }

    if (showCreateTalkDialog) {
        CreateOrEditTalkDialog(
            initialTalk = null,
            onDismiss = { showCreateTalkDialog = false },
            onSave = { number, title, objective, durationMinutes, _, initialBranches ->
                showCreateTalkDialog = false
                onCreateTalk(number, title, objective, durationMinutes, initialBranches)
            }
        )
    }

    talkBeingEdited?.let { target ->
        CreateOrEditTalkDialog(
            initialTalk = target,
            onDismiss = { talkBeingEdited = null },
            onSave = { number, title, objective, durationMinutes, rescaleBranches, _ ->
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LibraryHeroHeader(
    talkCount: Int,
    isDarkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    onCreateTalkClick: () -> Unit,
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
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_library_banner_1797287852544),
                contentDescription = stringResource(R.string.cd_library_banner),
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xF00B2229),
                                Color(0xD90B2229),
                                Color(0x880B2229)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Fil d'Orateur",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color(0xFFFDFBF7)
                        )
                        Text(
                            text = "$talkCount discours hors-ligne • Sauvegarde automatique",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFDDE7E9)
                        )
                    }

                    IconButton(
                        onClick = onToggleDarkMode,
                        modifier = Modifier.testTag("library_theme_toggle")
                    ) {
                        Icon(
                            imageVector = if (isDarkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = stringResource(R.string.cd_toggle_theme),
                            tint = Color(0xFFFDFBF7)
                        )
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onCreateTalkClick,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("hero_create_talk_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Créer de A à Z", style = MaterialTheme.typography.labelMedium)
                    }

                    OutlinedButton(
                        onClick = onImportOutlineClick,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        border = BorderStroke(1.dp, Color(0xAAFFFFFF)),
                        modifier = Modifier.testTag("hero_import_outline_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoFixHigh,
                            contentDescription = null,
                            tint = Color(0xFFFDFBF7),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Importer un plan", color = Color(0xFFFDFBF7), style = MaterialTheme.typography.labelMedium)
                    }

                    OutlinedButton(
                        onClick = onExportJsonClick,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        border = BorderStroke(1.dp, Color(0x66DCEEF1)),
                        modifier = Modifier.testTag("export_json_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = stringResource(R.string.action_export_json),
                            tint = Color(0xFFFDFBF7),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("JSON", color = Color(0xFFFDFBF7), style = MaterialTheme.typography.labelMedium)
                    }

                    OutlinedButton(
                        onClick = onImportJsonClick,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        border = BorderStroke(1.dp, Color(0x66DCEEF1)),
                        modifier = Modifier.testTag("import_json_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.UploadFile,
                            contentDescription = stringResource(R.string.action_import_json),
                            tint = Color(0xFFFDFBF7),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Restaurer", color = Color(0xFFFDFBF7), style = MaterialTheme.typography.labelMedium)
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
    onSelectPreview: () -> Unit,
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
            .clickable(onClick = onSelectPreview)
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
                        Text("Créer de A à Z")
                    }
                    Button(onClick = onImportOutline) {
                        Text("Importer un plan")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TalkPreviewDetailPane(
    talk: SpeechTalk,
    onOpenMindMap: () -> Unit,
    onOpenPupitre: () -> Unit,
    onPrintPdf: () -> Unit,
    onOpenReference: (reference: String, noteText: String, localVerseText: String) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val colors = MaterialTheme.colorScheme

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (talk.talkNumber.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colors.primaryContainer
                        ) {
                            Text(
                                text = talk.talkNumber,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Text(
                        text = "${talk.branches.size} parties • ${talk.totalDurationMinutes} min",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant
                    )
                }

                Text(
                    text = talk.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.onBackground
                )

                if (talk.objective.isNotBlank()) {
                    Text(
                        text = talk.objective,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(onClick = onOpenPupitre) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Mode Pupitre")
                    }
                    FilledTonalButton(onClick = onOpenMindMap) {
                        Icon(
                            imageVector = Icons.Rounded.AccountTree,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Carte Mentale")
                    }
                    OutlinedButton(onClick = onPrintPdf) {
                        Icon(
                            imageVector = Icons.Rounded.Print,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Imprimer PDF")
                    }
                }
            }
        }

        items(talk.branches, key = { it.id }) { branch ->
            val accent = branchColorForIndex(branch.colorIndex, isDark)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = branch.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${branch.durationMinutes} min",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                    }

                    branch.subNodes.forEach { node ->
                        val isRef = (node.type == SubNodeType.VERSE_READ || node.type == SubNodeType.VERSE_REF) && node.reference.isNotBlank()
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (isRef) {
                                        Modifier.clickable {
                                            onOpenReference(node.reference, node.text, node.verseFullText)
                                        }
                                    } else {
                                        Modifier
                                    }
                                )
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SubNodeTypeChip(
                                        type = node.type,
                                        reference = node.reference
                                    )
                                    if (isRef) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoStories,
                                                contentDescription = "Ouvrir dans la Bible d'étude",
                                                tint = colors.primary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "Ouvrir",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.primary
                                            )
                                        }
                                    }
                                }
                                if (node.text.isNotBlank()) {
                                    Text(
                                        text = node.text,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
