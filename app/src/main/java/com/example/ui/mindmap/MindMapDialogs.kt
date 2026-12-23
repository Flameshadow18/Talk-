package com.example.ui.mindmap

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ImageStorageHelper
import com.example.data.JwOrgVerseHelper
import com.example.model.SpeechBranch
import com.example.model.SpeechTalk
import com.example.model.SubNode
import com.example.model.SubNodeType
import com.example.ui.components.JwStudyReaderDialog
import com.example.ui.components.StudyReaderTarget
import com.example.ui.components.StudySource
import com.example.ui.components.icon
import com.example.ui.components.labelFr
import com.example.ui.theme.BranchPalette
import com.example.ui.theme.BranchPaletteDark
import com.example.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

private val TALK_DURATION_PRESETS = listOf(5, 10, 15, 20, 30, 45)
private val BRANCH_DURATION_PRESETS = listOf(2, 4, 5, 7, 10, 15)

private enum class CreationMode(val label: String) {
    GUIDED("Plan guidé (3 parties)"),
    FROM_SCRATCH("De A à Z (personnalisé)"),
    BLANK("Feuille blanche")
}

private data class DraftBranch(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val durationMinutes: Int
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateOrEditTalkDialog(
    initialTalk: SpeechTalk?,
    onDismiss: () -> Unit,
    onSave: (
        talkNumber: String,
        title: String,
        objective: String,
        durationMinutes: Int,
        rescaleBranches: Boolean,
        initialBranches: List<SpeechBranch>?
    ) -> Unit
) {
    val initialDuration = initialTalk?.totalDurationMinutes?.takeIf { it > 0 } ?: 15
    var number by remember(initialTalk?.id) { mutableStateOf(initialTalk?.talkNumber ?: "") }
    var title by remember(initialTalk?.id) { mutableStateOf(initialTalk?.title ?: "") }
    var objective by remember(initialTalk?.id) { mutableStateOf(initialTalk?.objective ?: "") }
    var durationMinutes by remember(initialTalk?.id) { mutableIntStateOf(initialDuration) }
    var rescaleBranches by remember(initialTalk?.id) { mutableStateOf(true) }

    var creationMode by remember(initialTalk?.id) { mutableStateOf(CreationMode.GUIDED) }
    val draftBranches = remember(initialTalk?.id) {
        mutableStateListOf(
            DraftBranch(title = "Introduction", durationMinutes = 3),
            DraftBranch(title = "Développement", durationMinutes = 9),
            DraftBranch(title = "Conclusion", durationMinutes = 3)
        )
    }
    var newBranchTitle by remember { mutableStateOf("") }
    var newBranchDuration by remember { mutableIntStateOf(4) }

    val customTotalMinutes = draftBranches.sumOf { it.durationMinutes }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 560.dp),
            shape = MaterialTheme.shapes.large,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (initialTalk == null) "Créer un plan de A à Z" else "Modifier le sujet et sa durée",
                    style = MaterialTheme.typography.titleLarge
                )

                if (initialTalk == null) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Structure de départ", style = MaterialTheme.typography.labelLarge)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CreationMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = creationMode == mode,
                                    onClick = { creationMode = mode },
                                    label = { Text(mode.label) },
                                    modifier = Modifier.testTag("creation_mode_${mode.name}")
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = number,
                    onValueChange = { number = it },
                    label = { Text("Numéro (optionnel, ex: N° 12)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_talk_number_input")
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Titre du sujet / discours") },
                    placeholder = { Text("Ex: L'hospitalité chrétienne") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_talk_title_input")
                )

                OutlinedTextField(
                    value = objective,
                    onValueChange = { objective = it },
                    label = { Text("Sous-titre / Objectif pour l'orateur") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_talk_objective_input")
                )

                if (initialTalk == null && creationMode == CreationMode.FROM_SCRATCH) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Parties du plan (${draftBranches.size})",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(
                                    text = "Total : $customTotalMinutes min",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            draftBranches.forEachIndexed { idx, branch ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${idx + 1}. ${branch.title}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = {
                                                if (branch.durationMinutes > 1) {
                                                    draftBranches[idx] = branch.copy(durationMinutes = branch.durationMinutes - 1)
                                                }
                                            },
                                            modifier = Modifier.testTag("draft_branch_minus_$idx")
                                        ) {
                                            Icon(Icons.Rounded.Remove, contentDescription = "Retirer 1 min")
                                        }
                                        Text(
                                            text = "${branch.durationMinutes}m",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        IconButton(
                                            onClick = {
                                                if (branch.durationMinutes < 180) {
                                                    draftBranches[idx] = branch.copy(durationMinutes = branch.durationMinutes + 1)
                                                }
                                            },
                                            modifier = Modifier.testTag("draft_branch_plus_$idx")
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = "Ajouter 1 min")
                                        }
                                        IconButton(
                                            onClick = { draftBranches.removeAt(idx) },
                                            modifier = Modifier.testTag("draft_branch_delete_$idx")
                                        ) {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = "Retirer cette partie",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = newBranchTitle,
                                    onValueChange = { newBranchTitle = it },
                                    label = { Text("Nouvelle partie") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("draft_branch_title_input")
                                )
                                OutlinedTextField(
                                    value = newBranchDuration.toString(),
                                    onValueChange = { txt ->
                                        txt.filter { it.isDigit() }.toIntOrNull()?.let {
                                            newBranchDuration = it.coerceIn(1, 180)
                                        }
                                    },
                                    label = { Text("Min") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.width(68.dp)
                                )
                                IconButton(
                                    onClick = {
                                        val clean = newBranchTitle.trim()
                                        if (clean.isNotEmpty()) {
                                            draftBranches.add(
                                                DraftBranch(
                                                    title = clean,
                                                    durationMinutes = newBranchDuration
                                                )
                                            )
                                            newBranchTitle = ""
                                            newBranchDuration = 4
                                        }
                                    },
                                    enabled = newBranchTitle.isNotBlank(),
                                    modifier = Modifier.testTag("draft_branch_add_button")
                                ) {
                                    Icon(
                                        Icons.Rounded.Add,
                                        contentDescription = "Ajouter la partie",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Durée du sujet (minutes)", style = MaterialTheme.typography.labelLarge)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TALK_DURATION_PRESETS.forEach { preset ->
                                FilterChip(
                                    selected = durationMinutes == preset,
                                    onClick = { durationMinutes = preset },
                                    label = { Text("$preset min") },
                                    modifier = Modifier.testTag("talk_duration_preset_$preset")
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { durationMinutes = (durationMinutes - 1).coerceAtLeast(1) },
                                modifier = Modifier.testTag("talk_duration_minus")
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Diminuer")
                            }
                            OutlinedTextField(
                                value = durationMinutes.toString(),
                                onValueChange = { text ->
                                    val parsed = text.filter { it.isDigit() }.toIntOrNull()
                                    if (parsed != null) durationMinutes = parsed.coerceIn(1, 240)
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .width(96.dp)
                                    .testTag("talk_duration_input")
                            )
                            OutlinedButton(
                                onClick = { durationMinutes = (durationMinutes + 1).coerceAtMost(240) },
                                modifier = Modifier.testTag("talk_duration_plus")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Augmenter")
                            }
                        }

                        if (initialTalk != null && initialTalk.branches.isNotEmpty()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { rescaleBranches = !rescaleBranches }
                            ) {
                                Checkbox(
                                    checked = rescaleBranches,
                                    onCheckedChange = { rescaleBranches = it },
                                    modifier = Modifier.testTag("rescale_branches_checkbox")
                                )
                                Text(
                                    text = "Adapter proportionnellement le temps des ${initialTalk.branches.size} parties",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Annuler") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val branchesToPass: List<SpeechBranch>? = if (initialTalk == null) {
                                when (creationMode) {
                                    CreationMode.GUIDED -> null
                                    CreationMode.BLANK -> emptyList()
                                    CreationMode.FROM_SCRATCH -> draftBranches.mapIndexed { idx, db ->
                                        SpeechBranch(
                                            id = UUID.randomUUID().toString(),
                                            title = db.title,
                                            durationMinutes = db.durationMinutes.coerceIn(1, 180),
                                            colorIndex = idx % 6,
                                            subNodes = emptyList()
                                        )
                                    }
                                }
                            } else {
                                null
                            }
                            val effectiveDuration = if (initialTalk == null && creationMode == CreationMode.FROM_SCRATCH && customTotalMinutes > 0) {
                                customTotalMinutes
                            } else {
                                durationMinutes
                            }
                            onSave(number, title, objective, effectiveDuration, rescaleBranches, branchesToPass)
                        },
                        enabled = title.isNotBlank(),
                        modifier = Modifier.testTag("save_talk_meta_button")
                    ) {
                        Text(if (initialTalk == null) "Créer le plan" else "Enregistrer")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditBranchDialog(
    initialBranch: SpeechBranch?,
    defaultColorIndex: Int,
    onDismiss: () -> Unit,
    onSave: (title: String, durationMinutes: Int, colorIndex: Int) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var title by remember { mutableStateOf(initialBranch?.title ?: "") }
    var minutes by remember { mutableIntStateOf(initialBranch?.durationMinutes ?: 5) }
    var colorIndex by remember { mutableIntStateOf(initialBranch?.colorIndex ?: defaultColorIndex) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 520.dp),
            shape = MaterialTheme.shapes.large,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = if (initialBranch == null) "Nouvelle branche principale" else "Modifier la branche",
                    style = MaterialTheme.typography.titleLarge
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Titre de la partie") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_branch_title_input")
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Durée allouée (minutes)", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BRANCH_DURATION_PRESETS.forEach { preset ->
                            FilterChip(
                                selected = minutes == preset,
                                onClick = { minutes = preset },
                                label = { Text("$preset min") },
                                modifier = Modifier.testTag("branch_duration_preset_$preset")
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { minutes = (minutes - 1).coerceAtLeast(1) },
                            modifier = Modifier.testTag("branch_duration_minus")
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Diminuer")
                        }
                        OutlinedTextField(
                            value = minutes.toString(),
                            onValueChange = { text ->
                                val parsed = text.filter { it.isDigit() }.toIntOrNull()
                                if (parsed != null) minutes = parsed.coerceIn(1, 180)
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .width(92.dp)
                                .testTag("branch_duration_input")
                        )
                        OutlinedButton(
                            onClick = { minutes = (minutes + 1).coerceAtMost(180) },
                            modifier = Modifier.testTag("branch_duration_plus")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Augmenter")
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Couleur de la branche", style = MaterialTheme.typography.labelLarge)
                    val isDark = LocalIsDarkTheme.current
                    val palette = if (isDark) BranchPaletteDark else BranchPalette
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        palette.forEachIndexed { index, color ->
                            val selected = colorIndex == index
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .clickable { colorIndex = index }
                                    .testTag("branch_color_$index"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Sélectionnée",
                                        tint = if (isDark) MaterialTheme.colorScheme.background else Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onDelete != null) {
                        TextButton(
                            onClick = onDelete,
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            modifier = Modifier.testTag("delete_branch_button")
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Supprimer")
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    Row {
                        TextButton(onClick = onDismiss) { Text("Annuler") }
                        Spacer(modifier = Modifier.width(6.dp))
                        Button(
                            onClick = { onSave(title, minutes, colorIndex) },
                            enabled = title.isNotBlank(),
                            modifier = Modifier.testTag("save_branch_button")
                        ) {
                            Text("Enregistrer")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditSubNodeDialog(
    initialNode: SubNode?,
    onDismiss: () -> Unit,
    onSave: (
        type: SubNodeType,
        text: String,
        reference: String,
        verseFullText: String,
        imagePath: String
    ) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var type by remember { mutableStateOf(initialNode?.type ?: SubNodeType.IDEA) }
    var text by remember { mutableStateOf(initialNode?.text ?: "") }
    var reference by remember { mutableStateOf(initialNode?.reference ?: "") }
    var verseFullText by remember { mutableStateOf(initialNode?.verseFullText ?: "") }
    var imagePath by remember { mutableStateOf(initialNode?.imagePath ?: "") }
    var inAppReaderTarget by remember { mutableStateOf<StudyReaderTarget?>(null) }
    var showAiIllustrationDialog by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val savedPath = ImageStorageHelper.saveIllustrationFromUri(context, uri)
                if (savedPath != null) {
                    imagePath = savedPath
                }
            }
        }
    }

    val matchedLocalVerse = remember(reference) {
        JwOrgVerseHelper.findLocalNwtVerse(reference)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 560.dp),
            shape = MaterialTheme.shapes.large,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (initialNode == null) "Nouveau sous-nœud" else "Modifier le sous-nœud",
                    style = MaterialTheme.typography.titleLarge
                )

                Text("Type de contenu", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SubNodeType.entries.forEach { candidate ->
                        FilterChip(
                            selected = type == candidate,
                            onClick = { type = candidate },
                            label = { Text(candidate.labelFr()) },
                            leadingIcon = {
                                Icon(
                                    imageVector = candidate.icon(),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier.testTag("subnode_type_${candidate.name}")
                        )
                    }
                }

                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = {
                        Text(
                            when (type) {
                                SubNodeType.IDEA -> "Idée clé concise"
                                SubNodeType.VERSE_READ -> "Idée introduisant le verset"
                                SubNodeType.VERSE_REF -> "Point appuyé par la référence"
                                SubNodeType.MEDIA -> "Description de l'illustration ou média"
                            }
                        )
                    },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("subnode_text_input")
                )

                if (type != SubNodeType.IDEA) {
                    OutlinedTextField(
                        value = reference,
                        onValueChange = { reference = it },
                        label = {
                            Text(
                                if (type == SubNodeType.MEDIA) "Étiquette média (ex: Image 1, Illustration)"
                                else "Référence biblique (ex: Jean 17:3)"
                            )
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("subnode_reference_input")
                    )
                }

                if (type == SubNodeType.VERSE_READ || type == SubNodeType.VERSE_REF) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoStories,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = JwOrgVerseHelper.JW_STUDY_BIBLE_EDITION_LABEL,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (matchedLocalVerse != null) {
                                    OutlinedButton(
                                        onClick = { verseFullText = matchedLocalVerse },
                                        modifier = Modifier.testTag("autofill_nwt_verse_button")
                                    ) {
                                        Text("Remplir texte officiel")
                                    }
                                }

                                OutlinedButton(
                                    onClick = {
                                        inAppReaderTarget = StudyReaderTarget(
                                            reference = reference,
                                            noteText = text,
                                            localVerseText = verseFullText,
                                            initialSource = StudySource.JW_STUDY_BIBLE
                                        )
                                    },
                                    modifier = Modifier.testTag("open_jworg_verse_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoStories,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Bible d'étude (jw.org)")
                                }

                                OutlinedButton(
                                    onClick = {
                                        inAppReaderTarget = StudyReaderTarget(
                                            reference = reference,
                                            noteText = text,
                                            localVerseText = verseFullText,
                                            initialSource = StudySource.WOL_LIBRARY
                                        )
                                    },
                                    modifier = Modifier.testTag("open_wol_verse_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("wol.jw.org")
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = verseFullText,
                        onValueChange = { verseFullText = it },
                        label = { Text("Texte du verset (Traduction du monde nouveau — édition d'étude)") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("subnode_verse_fulltext_input")
                    )
                }

                // Illustration Image Picker (zero-permission Android Photo Picker)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Image d'illustration (hors-ligne)",
                                style = MaterialTheme.typography.labelLarge
                            )
                            if (imagePath.isNotBlank()) {
                                IconButton(
                                    onClick = { imagePath = "" },
                                    modifier = Modifier.testTag("remove_illustration_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Retirer l'image"
                                    )
                                }
                            }
                        }

                        if (imagePath.isNotBlank()) {
                            AsyncImage(
                                model = File(imagePath),
                                contentDescription = "Aperçu de l'illustration",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .testTag("edit_illustration_preview")
                            )
                        }

                        OutlinedButton(
                            onClick = { showAiIllustrationDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("generate_ai_illustration_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.ai_illustration_button))
                        }

                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pick_illustration_image_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (imagePath.isBlank()) "Choisir une image dans la galerie"
                                else "Changer l'image d'illustration"
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onDelete != null) {
                        TextButton(
                            onClick = onDelete,
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            modifier = Modifier.testTag("delete_subnode_button")
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Supprimer")
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    Row {
                        TextButton(onClick = onDismiss) { Text("Annuler") }
                        Spacer(modifier = Modifier.width(6.dp))
                        Button(
                            onClick = { onSave(type, text, reference, verseFullText, imagePath) },
                            enabled = text.isNotBlank() || reference.isNotBlank() || imagePath.isNotBlank(),
                            modifier = Modifier.testTag("save_subnode_button")
                        ) {
                            Text("Enregistrer")
                        }
                    }
                }
            }
        }
    }

    inAppReaderTarget?.let { target ->
        JwStudyReaderDialog(
            target = target,
            onDismiss = { inAppReaderTarget = null }
        )
    }

    if (showAiIllustrationDialog) {
        val suggestedPrompt = listOf(text.trim(), reference.trim())
            .filter { it.isNotBlank() }
            .joinToString(" — ")
        AiIllustrationDialog(
            initialPrompt = suggestedPrompt,
            contextTitle = reference,
            onDismiss = { showAiIllustrationDialog = false },
            onApplyImage = { generatedPath ->
                imagePath = generatedPath
                showAiIllustrationDialog = false
            }
        )
    }
}
