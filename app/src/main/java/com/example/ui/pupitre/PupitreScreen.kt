package com.example.ui.pupitre

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.JwOrgVerseHelper
import com.example.model.SpeechBranch
import com.example.model.SpeechTalk
import com.example.model.SubNode
import com.example.model.SubNodeType
import com.example.ui.PupitreTimerState
import com.example.ui.components.SubNodeTypeChip
import com.example.ui.components.branchColorForIndex
import com.example.ui.components.formatDurationTimer
import com.example.ui.theme.AlertOrange
import com.example.ui.theme.AlertSoftRed
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.PupitreNightBg
import com.example.ui.theme.PupitreOutline
import com.example.ui.theme.PupitreSurface
import com.example.ui.theme.PupitreSurfaceElevated
import com.example.ui.theme.PupitreTextPrimary
import com.example.ui.theme.PupitreTextSecondary
import java.io.File

@Composable
fun PupitreScreen(
    talk: SpeechTalk?,
    timerState: PupitreTimerState,
    onExitPupitre: () -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onToggleCountdown: () -> Unit,
    onFocusBranch: (String) -> Unit,
    onAdjustTextScale: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    // Keep screen awake while timer is actively running at the podium
    val currentView = LocalView.current
    DisposableEffect(timerState.isRunning) {
        currentView.keepScreenOn = timerState.isRunning
        onDispose {
            currentView.keepScreenOn = false
        }
    }

    var versePopupNode by remember { mutableStateOf<SubNode?>(null) }
    var illustrationPopupNode by remember { mutableStateOf<SubNode?>(null) }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = PupitreNightBg,
        contentColor = PupitreTextPrimary
    ) {
        if (talk == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Aucun discours sélectionné", color = PupitreTextPrimary)
                    Button(onClick = onExitPupitre) {
                        Text("Retour à la bibliothèque")
                    }
                }
            }
            return@Surface
        }

        val activeBranch = talk.branches.find { it.id == timerState.activeBranchId }
            ?: talk.branches.firstOrNull()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            PupitreTopHud(
                talk = talk,
                activeBranch = activeBranch,
                timerState = timerState,
                onExitPupitre = onExitPupitre,
                onToggleTimer = onToggleTimer,
                onResetTimer = onResetTimer,
                onToggleCountdown = onToggleCountdown,
                onAdjustTextScale = onAdjustTextScale
            )

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWideTablet = maxWidth >= 840.dp
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 980.dp)
                        .align(Alignment.TopCenter),
                    contentPadding = PaddingValues(
                        start = if (isWideTablet) 28.dp else 14.dp,
                        end = if (isWideTablet) 28.dp else 14.dp,
                        top = 12.dp,
                        bottom = 36.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        PupitreCentralHeader(
                            talk = talk,
                            textScale = timerState.textScale
                        )
                    }

                    itemsIndexed(talk.branches, key = { _, branch -> branch.id }) { index, branch ->
                        val isFocused = activeBranch?.id == branch.id
                        val branchElapsed = timerState.branchElapsedSeconds[branch.id] ?: 0L
                        PupitreBranchCard(
                            orderNumber = index + 1,
                            branch = branch,
                            isFocused = isFocused,
                            branchElapsedSeconds = branchElapsed,
                            textScale = timerState.textScale,
                            onFocus = { onFocusBranch(branch.id) },
                            onOpenVerse = { node -> versePopupNode = node },
                            onOpenIllustration = { node -> illustrationPopupNode = node }
                        )
                    }
                }
            }
        }
    }

    versePopupNode?.let { node ->
        VerseReaderModal(
            node = node,
            textScale = timerState.textScale,
            onDismiss = { versePopupNode = null }
        )
    }

    illustrationPopupNode?.let { node ->
        IllustrationViewerModal(
            node = node,
            textScale = timerState.textScale,
            onDismiss = { illustrationPopupNode = null }
        )
    }
}

@Composable
private fun PupitreTopHud(
    talk: SpeechTalk,
    activeBranch: SpeechBranch?,
    timerState: PupitreTimerState,
    onExitPupitre: () -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onToggleCountdown: () -> Unit,
    onAdjustTextScale: (Float) -> Unit
) {
    val totalTargetSeconds = (talk.totalDurationMinutes * 60L).coerceAtLeast(60L)
    val globalDisplaySeconds = if (timerState.isCountdown) {
        totalTargetSeconds - timerState.globalElapsedSeconds
    } else {
        timerState.globalElapsedSeconds
    }
    val globalProgress = timerState.globalElapsedSeconds.toFloat() / totalTargetSeconds.toFloat()
    val globalColor by animateColorAsState(
        targetValue = when {
            globalProgress > 1f -> AlertSoftRed
            globalProgress >= 0.8f -> AlertOrange
            else -> PupitreTextPrimary
        },
        label = "globalTimerColor"
    )

    val activeBranchAllocatedSec = ((activeBranch?.durationMinutes ?: 1) * 60L).coerceAtLeast(60L)
    val activeBranchElapsed = activeBranch?.let { timerState.branchElapsedSeconds[it.id] ?: 0L } ?: 0L
    val branchRatio = activeBranchElapsed.toFloat() / activeBranchAllocatedSec.toFloat()
    val branchColor by animateColorAsState(
        targetValue = when {
            branchRatio > 1f -> AlertSoftRed
            branchRatio >= 0.8f -> AlertOrange
            else -> EmeraldOk
        },
        label = "branchTimerColor"
    )

    Surface(
        color = PupitreSurface,
        border = BorderStroke(1.dp, PupitreOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Row 1: Exit, Talk Title, A- / A+ Text Scale
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onExitPupitre,
                        modifier = Modifier.testTag("pupitre_exit_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_exit_pupitre),
                            tint = PupitreTextPrimary
                        )
                    }
                    Text(
                        text = talk.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = PupitreTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Instant A- / A+ Font Scaling
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = PupitreSurfaceElevated,
                        border = BorderStroke(1.dp, PupitreOutline)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "A-",
                                style = MaterialTheme.typography.labelLarge,
                                color = PupitreTextPrimary,
                                modifier = Modifier
                                    .clickable { onAdjustTextScale(-0.1f) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("pupitre_text_smaller")
                            )
                            Text(
                                text = "${(timerState.textScale * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = PupitreTextSecondary
                            )
                            Text(
                                text = "A+",
                                style = MaterialTheme.typography.labelLarge,
                                color = PupitreTextPrimary,
                                modifier = Modifier
                                    .clickable { onAdjustTextScale(0.1f) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("pupitre_text_larger")
                            )
                        }
                    }
                }
            }

            // Row 2: Dual Timer HUD (Global + Active Part + Play/Pause/Reset)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Global Timer Pill (tap to toggle countdown/stopwatch)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PupitreSurfaceElevated,
                    border = BorderStroke(1.dp, globalColor.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .clickable(onClick = onToggleCountdown)
                        .testTag("pupitre_global_timer")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Column {
                            Text(
                                text = if (timerState.isCountdown) "RESTANT" else "ÉCOULÉ",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = PupitreTextSecondary
                            )
                            Text(
                                text = formatDurationTimer(globalDisplaySeconds),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = MaterialTheme.typography.labelMedium.fontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = globalColor
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.SwapVert,
                            contentDescription = "Basculer compte à rebours ou chrono",
                            tint = PupitreTextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Active Branch Mini Timer
                activeBranch?.let { branch ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = PupitreSurfaceElevated,
                        border = BorderStroke(1.dp, branchColor.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                            .testTag("pupitre_branch_timer")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "PARTIE ACTIVE",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = PupitreTextSecondary
                                )
                                Text(
                                    text = "${formatDurationTimer(activeBranchElapsed)} / ${branch.durationMinutes}m",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = branchColor,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            LinearProgressIndicator(
                                progress = { branchRatio.coerceIn(0f, 1f) },
                                color = branchColor,
                                trackColor = PupitreOutline.copy(alpha = 0.5f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                            )
                        }
                    }
                }

                // Timer Controls: Play/Pause + Reset
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onToggleTimer,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (timerState.isRunning) AlertOrange else EmeraldOk,
                            contentColor = PupitreNightBg
                        ),
                        modifier = Modifier.testTag("pupitre_play_pause_button")
                    ) {
                        Icon(
                            imageVector = if (timerState.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(R.string.cd_timer_play_pause),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    IconButton(
                        onClick = onResetTimer,
                        modifier = Modifier
                            .size(40.dp)
                            .background(PupitreSurfaceElevated, CircleShape)
                            .testTag("pupitre_reset_timer_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.cd_timer_reset),
                            tint = PupitreTextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PupitreCentralHeader(
    talk: SpeechTalk,
    textScale: Float
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = PupitreSurface,
        border = BorderStroke(1.dp, PupitreOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (talk.talkNumber.isNotBlank()) {
                    Text(
                        text = talk.talkNumber,
                        style = MaterialTheme.typography.labelMedium,
                        color = AlertOrange
                    )
                    Text("•", color = PupitreTextSecondary)
                }
                Text(
                    text = "${talk.totalDurationMinutes} minutes",
                    style = MaterialTheme.typography.labelMedium,
                    color = PupitreTextSecondary
                )
            }
            Text(
                text = talk.title,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = (21 * textScale).sp,
                    lineHeight = (27 * textScale).sp
                ),
                color = PupitreTextPrimary
            )
            if (talk.objective.isNotBlank()) {
                Text(
                    text = talk.objective,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = (14 * textScale).sp,
                        lineHeight = (20 * textScale).sp
                    ),
                    color = PupitreTextSecondary
                )
            }
        }
    }
}

@Composable
private fun PupitreBranchCard(
    orderNumber: Int,
    branch: SpeechBranch,
    isFocused: Boolean,
    branchElapsedSeconds: Long,
    textScale: Float,
    onFocus: () -> Unit,
    onOpenVerse: (SubNode) -> Unit,
    onOpenIllustration: (SubNode) -> Unit
) {
    val context = LocalContext.current
    val branchColor = branchColorForIndex(branch.colorIndex)
    val allocatedSeconds = (branch.durationMinutes * 60L).coerceAtLeast(60L)
    val ratio = branchElapsedSeconds.toFloat() / allocatedSeconds.toFloat()

    val statusColor = when {
        ratio > 1f -> AlertSoftRed
        ratio >= 0.8f -> AlertOrange
        else -> branchColor
    }

    val cardAlpha by animateFloatAsState(
        targetValue = if (isFocused) 1f else 0.56f,
        label = "branchFocusAlpha"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(cardAlpha)
            .clickable(onClick = onFocus)
            .testTag("pupitre_branch_${branch.id}"),
        shape = RoundedCornerShape(20.dp),
        color = if (isFocused) PupitreSurfaceElevated else PupitreSurface,
        border = BorderStroke(
            width = if (isFocused) 2.dp else 1.dp,
            color = if (isFocused) statusColor else PupitreOutline
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .background(branchColor, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$orderNumber",
                            style = MaterialTheme.typography.labelLarge,
                            color = PupitreNightBg,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = branch.title,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = (18 * textScale).sp,
                            lineHeight = (24 * textScale).sp
                        ),
                        color = PupitreTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = statusColor.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "${formatDurationTimer(branchElapsedSeconds)} / ${branch.durationMinutes} min",
                        style = MaterialTheme.typography.labelMedium,
                        color = statusColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            if (isFocused) {
                LinearProgressIndicator(
                    progress = { ratio.coerceIn(0f, 1f) },
                    color = statusColor,
                    trackColor = PupitreOutline.copy(alpha = 0.45f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                branch.subNodes.forEach { node ->
                    val hasVerseText = node.verseFullText.isNotBlank()
                    val hasImage = node.imagePath.isNotBlank()
                    val isVerseNode = node.type == SubNodeType.VERSE_READ || node.type == SubNodeType.VERSE_REF

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = PupitreNightBg.copy(alpha = 0.72f),
                        border = BorderStroke(
                            1.dp,
                            if (node.type == SubNodeType.VERSE_READ) {
                                Color(0xFF38BDF8).copy(alpha = 0.45f)
                            } else {
                                PupitreOutline.copy(alpha = 0.55f)
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                when {
                                    hasVerseText -> Modifier.clickable { onOpenVerse(node) }
                                    hasImage -> Modifier.clickable { onOpenIllustration(node) }
                                    else -> Modifier
                                }
                            )
                            .testTag("pupitre_subnode_${node.id}")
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
                                SubNodeTypeChip(
                                    type = node.type,
                                    reference = node.reference,
                                    fontSize = (11 * textScale.coerceAtMost(1.25f)).sp
                                )

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (hasImage) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = EmeraldOk.copy(alpha = 0.16f),
                                            modifier = Modifier.clickable { onOpenIllustration(node) }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Image,
                                                    contentDescription = "Voir l'illustration",
                                                    tint = EmeraldOk,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = "Image",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = EmeraldOk
                                                )
                                            }
                                        }
                                    }

                                    if (hasVerseText) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(0xFF38BDF8).copy(alpha = 0.16f),
                                            modifier = Modifier.clickable { onOpenVerse(node) }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Visibility,
                                                    contentDescription = "Lire le verset en grand",
                                                    tint = Color(0xFF38BDF8),
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = "Afficher",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color(0xFF38BDF8)
                                                )
                                            }
                                        }
                                    } else if (isVerseNode && node.reference.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = PupitreSurfaceElevated,
                                            modifier = Modifier.clickable {
                                                JwOrgVerseHelper.openOnJwOrg(context, node.reference)
                                            }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                                    contentDescription = "Ouvrir sur jw.org",
                                                    tint = PupitreTextSecondary,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = "jw.org",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = PupitreTextSecondary
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (hasImage) {
                                AsyncImage(
                                    model = File(node.imagePath),
                                    contentDescription = "Illustration ${node.reference}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(140.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onOpenIllustration(node) }
                                        .testTag("pupitre_image_${node.id}")
                                )
                            }

                            if (node.text.isNotBlank()) {
                                Text(
                                    text = node.text,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = (16 * textScale).sp,
                                        lineHeight = (23 * textScale).sp
                                    ),
                                    color = PupitreTextPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VerseReaderModal(
    node: SubNode,
    textScale: Float,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 720.dp)
                .testTag("verse_reader_modal"),
            shape = RoundedCornerShape(26.dp),
            color = PupitreSurfaceElevated,
            border = BorderStroke(1.5.dp, Color(0xFF38BDF8))
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoStories,
                            contentDescription = null,
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size(28.dp)
                        )
                        Column {
                            Text(
                                text = node.reference.ifBlank { "Verset à lire" },
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color(0xFF38BDF8),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Traduction du monde nouveau • jw.org",
                                style = MaterialTheme.typography.labelSmall,
                                color = PupitreTextSecondary
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_verse_reader_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close_dialog),
                            tint = PupitreTextPrimary
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = PupitreNightBg,
                    border = BorderStroke(1.dp, PupitreOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "« ${node.verseFullText} »",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = (22 * textScale).sp,
                            lineHeight = (33 * textScale).sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = PupitreTextPrimary,
                        modifier = Modifier.padding(20.dp)
                    )
                }

                if (node.text.isNotBlank()) {
                    Text(
                        text = "Point clé : ${node.text}",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = (15 * textScale).sp
                        ),
                        color = PupitreTextSecondary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { JwOrgVerseHelper.openOnJwOrg(context, node.reference) },
                        border = BorderStroke(1.dp, PupitreOutline),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PupitreTextSecondary)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Voir sur jw.org")
                    }

                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, Color(0xFF38BDF8)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PupitreTextPrimary)
                    ) {
                        Text("Fermer la lecture")
                    }
                }
            }
        }
    }
}

@Composable
private fun IllustrationViewerModal(
    node: SubNode,
    textScale: Float,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 820.dp)
                .testTag("illustration_viewer_modal"),
            shape = RoundedCornerShape(24.dp),
            color = PupitreSurfaceElevated,
            border = BorderStroke(1.5.dp, EmeraldOk)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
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
                            imageVector = Icons.Rounded.Image,
                            contentDescription = null,
                            tint = EmeraldOk,
                            modifier = Modifier.size(26.dp)
                        )
                        Text(
                            text = node.reference.ifBlank { "Illustration" },
                            style = MaterialTheme.typography.headlineSmall,
                            color = EmeraldOk,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_illustration_viewer_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close_dialog),
                            tint = PupitreTextPrimary
                        )
                    }
                }

                AsyncImage(
                    model = File(node.imagePath),
                    contentDescription = "Illustration ${node.reference}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(PupitreNightBg)
                )

                if (node.text.isNotBlank()) {
                    Text(
                        text = node.text,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = (16 * textScale).sp,
                            lineHeight = (24 * textScale).sp
                        ),
                        color = PupitreTextPrimary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, EmeraldOk),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PupitreTextPrimary)
                    ) {
                        Text("Fermer")
                    }
                }
            }
        }
    }
}
