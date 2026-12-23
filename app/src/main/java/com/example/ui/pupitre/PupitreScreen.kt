package com.example.ui.pupitre

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LightMode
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
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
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
import com.example.ui.components.JwStudyReaderDialog
import com.example.ui.components.JwStudyReaderPanel
import com.example.ui.components.StudyReaderTarget
import com.example.ui.components.StudySource
import com.example.ui.components.SubNodeTypeChip
import com.example.ui.components.branchColorForIndex
import com.example.ui.components.formatDurationTimer
import com.example.ui.theme.AlertOrange
import com.example.ui.theme.AlertOrangeLight
import com.example.ui.theme.AlertSoftRed
import com.example.ui.theme.AlertSoftRedLight
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.EmeraldOkLight
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.NodeVerseReadColor
import com.example.ui.theme.NodeVerseReadColorLight
import java.io.File

@Composable
fun PupitreScreen(
    talk: SpeechTalk?,
    timerState: PupitreTimerState,
    isDarkMode: Boolean,
    onToggleDarkMode: () -> Unit,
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
    var studyReaderTarget by remember { mutableStateOf<StudyReaderTarget?>(null) }
    var isDesktopSplitMode by remember { mutableStateOf(false) }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(talk?.id) {
        runCatching { focusRequester.requestFocus() }
    }

    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown || talk == null) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.Spacebar -> {
                        onToggleTimer()
                        true
                    }
                    Key.R -> {
                        onResetTimer()
                        true
                    }
                    Key.Equals, Key.NumPadAdd -> {
                        onAdjustTextScale(0.1f)
                        true
                    }
                    Key.Minus, Key.NumPadSubtract -> {
                        onAdjustTextScale(-0.1f)
                        true
                    }
                    Key.DirectionDown -> {
                        val idx = talk.branches.indexOfFirst { it.id == timerState.activeBranchId }
                        val nextIdx = (idx + 1).coerceIn(0, (talk.branches.size - 1).coerceAtLeast(0))
                        talk.branches.getOrNull(nextIdx)?.let { onFocusBranch(it.id) }
                        true
                    }
                    Key.DirectionUp -> {
                        val idx = talk.branches.indexOfFirst { it.id == timerState.activeBranchId }
                        val prevIdx = (idx - 1).coerceIn(0, (talk.branches.size - 1).coerceAtLeast(0))
                        talk.branches.getOrNull(prevIdx)?.let { onFocusBranch(it.id) }
                        true
                    }
                    Key.Escape -> {
                        when {
                            studyReaderTarget != null -> { studyReaderTarget = null; true }
                            versePopupNode != null -> { versePopupNode = null; true }
                            illustrationPopupNode != null -> { illustrationPopupNode = null; true }
                            else -> false
                        }
                    }
                    else -> false
                }
            },
        color = colors.background,
        contentColor = colors.onBackground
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
                    Text("Aucun discours sélectionné", color = colors.onBackground)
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
                isDarkMode = isDarkMode,
                onToggleDarkMode = onToggleDarkMode,
                onExitPupitre = onExitPupitre,
                onToggleTimer = onToggleTimer,
                onResetTimer = onResetTimer,
                onToggleCountdown = onToggleCountdown,
                onAdjustTextScale = onAdjustTextScale
            )

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWideTablet = maxWidth >= 840.dp
                val isDesktopSplit = maxWidth >= 960.dp
                isDesktopSplitMode = isDesktopSplit

                val outlineList: @Composable (Modifier) -> Unit = { listMod ->
                    LazyColumn(
                        modifier = listMod.fillMaxHeight(),
                        contentPadding = PaddingValues(
                            start = if (isWideTablet) 24.dp else 14.dp,
                            end = if (isWideTablet) 24.dp else 14.dp,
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
                                onOpenVerse = { node ->
                                    if (isDesktopSplit) {
                                        studyReaderTarget = StudyReaderTarget(
                                            reference = node.reference,
                                            noteText = node.text,
                                            localVerseText = node.verseFullText,
                                            initialSource = if (node.verseFullText.isNotBlank()) StudySource.LOCAL_TEXT else StudySource.JW_STUDY_BIBLE
                                        )
                                    } else {
                                        versePopupNode = node
                                    }
                                },
                                onOpenStudyBible = { node, source ->
                                    studyReaderTarget = StudyReaderTarget(
                                        reference = node.reference,
                                        noteText = node.text,
                                        localVerseText = node.verseFullText,
                                        initialSource = source
                                    )
                                },
                                onOpenIllustration = { node -> illustrationPopupNode = node }
                            )
                        }
                    }
                }

                if (isDesktopSplit) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        outlineList(Modifier.weight(0.56f))
                        VerticalDivider(color = colors.outline.copy(alpha = 0.5f))
                        Box(
                            modifier = Modifier
                                .weight(0.44f)
                                .fillMaxHeight()
                        ) {
                            val activeReader = studyReaderTarget
                            if (activeReader != null) {
                                JwStudyReaderPanel(
                                    target = activeReader,
                                    textScale = timerState.textScale,
                                    onClose = { studyReaderTarget = null },
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                PupitreDesktopSideNavigator(
                                    talk = talk,
                                    activeBranchId = activeBranch?.id,
                                    branchElapsedSeconds = timerState.branchElapsedSeconds,
                                    onFocusBranch = onFocusBranch,
                                    onOpenStudyBibleHome = {
                                        studyReaderTarget = StudyReaderTarget(
                                            reference = "",
                                            initialSource = StudySource.JW_STUDY_BIBLE
                                        )
                                    },
                                    onOpenWolHome = {
                                        studyReaderTarget = StudyReaderTarget(
                                            reference = "",
                                            initialSource = StudySource.WOL_LIBRARY
                                        )
                                    }
                                )
                            }
                        }
                    }
                } else {
                    outlineList(
                        Modifier
                            .fillMaxSize()
                            .widthIn(max = 980.dp)
                            .align(Alignment.TopCenter)
                    )
                }
            }
        }
    }

    versePopupNode?.let { node ->
        VerseReaderModal(
            node = node,
            textScale = timerState.textScale,
            onOpenStudyBible = { source ->
                versePopupNode = null
                studyReaderTarget = StudyReaderTarget(
                    reference = node.reference,
                    noteText = node.text,
                    localVerseText = node.verseFullText,
                    initialSource = source
                )
            },
            onDismiss = { versePopupNode = null }
        )
    }

    if (studyReaderTarget != null && !isDesktopSplitMode) {
        JwStudyReaderDialog(
            target = studyReaderTarget!!,
            textScale = timerState.textScale,
            onDismiss = { studyReaderTarget = null }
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
    isDarkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    onExitPupitre: () -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onToggleCountdown: () -> Unit,
    onAdjustTextScale: (Float) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val warnColor = if (isDarkMode) AlertOrange else AlertOrangeLight
    val dangerColor = if (isDarkMode) AlertSoftRed else AlertSoftRedLight
    val okColor = if (isDarkMode) EmeraldOk else EmeraldOkLight

    val totalTargetSeconds = (talk.totalDurationMinutes * 60L).coerceAtLeast(60L)
    val globalDisplaySeconds = if (timerState.isCountdown) {
        totalTargetSeconds - timerState.globalElapsedSeconds
    } else {
        timerState.globalElapsedSeconds
    }
    val globalProgress = timerState.globalElapsedSeconds.toFloat() / totalTargetSeconds.toFloat()
    val globalColor by animateColorAsState(
        targetValue = when {
            globalProgress > 1f -> dangerColor
            globalProgress >= 0.8f -> warnColor
            else -> colors.onSurface
        },
        label = "globalTimerColor"
    )

    val activeBranchAllocatedSec = ((activeBranch?.durationMinutes ?: 1) * 60L).coerceAtLeast(60L)
    val activeBranchElapsed = activeBranch?.let { timerState.branchElapsedSeconds[it.id] ?: 0L } ?: 0L
    val branchRatio = activeBranchElapsed.toFloat() / activeBranchAllocatedSec.toFloat()
    val branchColor by animateColorAsState(
        targetValue = when {
            branchRatio > 1f -> dangerColor
            branchRatio >= 0.8f -> warnColor
            else -> okColor
        },
        label = "branchTimerColor"
    )

    Surface(
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline),
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Row 1: Exit, Talk Title, Theme toggle, A- / A+ Text Scale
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
                            tint = colors.onSurface
                        )
                    }
                    Text(
                        text = talk.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onToggleDarkMode,
                    modifier = Modifier.testTag("pupitre_theme_toggle")
                ) {
                    Icon(
                        imageVector = if (isDarkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = stringResource(R.string.cd_toggle_theme),
                        tint = colors.onSurface
                    )
                }

                // Instant A- / A+ Font Scaling
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.surfaceVariant,
                    border = BorderStroke(1.dp, colors.outline)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { onAdjustTextScale(-0.1f) }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .testTag("pupitre_text_smaller"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "A-",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.onSurface
                            )
                        }
                        Text(
                            text = "${(timerState.textScale * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant
                        )
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { onAdjustTextScale(0.1f) }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .testTag("pupitre_text_larger"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "A+",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.onSurface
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
                    color = colors.surfaceVariant,
                    border = BorderStroke(1.dp, globalColor.copy(alpha = 0.45f)),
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
                                color = colors.onSurfaceVariant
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
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Active Branch Mini Timer
                activeBranch?.let { branch ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.surfaceVariant,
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
                                    color = colors.onSurfaceVariant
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
                                trackColor = colors.outline.copy(alpha = 0.45f),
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
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onToggleTimer,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (timerState.isRunning) warnColor else okColor,
                            contentColor = Color.White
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
                        modifier = Modifier.testTag("pupitre_reset_timer_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(colors.surfaceVariant, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.cd_timer_reset),
                                tint = colors.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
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
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline),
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
                        color = colors.secondary
                    )
                    Text("•", color = colors.onSurfaceVariant)
                }
                Text(
                    text = "${talk.totalDurationMinutes} minutes",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant
                )
            }
            Text(
                text = talk.title,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = (21 * textScale).sp,
                    lineHeight = (27 * textScale).sp
                ),
                color = colors.onSurface
            )
            if (talk.objective.isNotBlank()) {
                Text(
                    text = talk.objective,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = (14 * textScale).sp,
                        lineHeight = (20 * textScale).sp
                    ),
                    color = colors.onSurfaceVariant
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
    onOpenStudyBible: (SubNode, StudySource) -> Unit,
    onOpenIllustration: (SubNode) -> Unit
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val colors = MaterialTheme.colorScheme
    val branchColor = branchColorForIndex(branch.colorIndex, isDark)
    val verseAccent = if (isDark) NodeVerseReadColor else NodeVerseReadColorLight
    val okAccent = if (isDark) EmeraldOk else EmeraldOkLight
    val warnAccent = if (isDark) AlertOrange else AlertOrangeLight
    val dangerAccent = if (isDark) AlertSoftRed else AlertSoftRedLight

    val allocatedSeconds = (branch.durationMinutes * 60L).coerceAtLeast(60L)
    val ratio = branchElapsedSeconds.toFloat() / allocatedSeconds.toFloat()

    val statusColor = when {
        ratio > 1f -> dangerAccent
        ratio >= 0.8f -> warnAccent
        else -> branchColor
    }

    val cardAlpha by animateFloatAsState(
        targetValue = if (isFocused) 1f else 0.62f,
        label = "branchFocusAlpha"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(cardAlpha)
            .clickable(onClick = onFocus)
            .testTag("pupitre_branch_${branch.id}"),
        shape = RoundedCornerShape(20.dp),
        color = if (isFocused) colors.surface else colors.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(
            width = if (isFocused) 2.dp else 1.dp,
            color = if (isFocused) statusColor else colors.outline
        ),
        shadowElevation = if (isFocused) 3.dp else 0.dp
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
                            color = if (isDark) colors.background else Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = branch.title,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = (18 * textScale).sp,
                            lineHeight = (24 * textScale).sp
                        ),
                        color = colors.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = statusColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f))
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
                    trackColor = colors.outline.copy(alpha = 0.45f),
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
                        color = colors.background.copy(alpha = 0.85f),
                        border = BorderStroke(
                            1.dp,
                            if (node.type == SubNodeType.VERSE_READ) {
                                verseAccent.copy(alpha = 0.5f)
                            } else {
                                colors.outline.copy(alpha = 0.7f)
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
                                            color = okAccent.copy(alpha = 0.14f),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clickable { onOpenIllustration(node) }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Image,
                                                    contentDescription = "Voir l'illustration",
                                                    tint = okAccent,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = "Image",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = okAccent
                                                )
                                            }
                                        }
                                    }

                                    if (hasVerseText) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = verseAccent.copy(alpha = 0.14f),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clickable { onOpenVerse(node) }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Visibility,
                                                    contentDescription = "Lire le verset dans l'application",
                                                    tint = verseAccent,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = "Lire",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = verseAccent
                                                )
                                            }
                                        }
                                    }

                                    if (isVerseNode && node.reference.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = colors.surfaceVariant,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clickable {
                                                    onOpenStudyBible(node, StudySource.JW_STUDY_BIBLE)
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.AutoStories,
                                                    contentDescription = "Ouvrir dans la Bible d'étude",
                                                    tint = colors.primary,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = "Bible d'étude",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.primary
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

@Composable
private fun VerseReaderModal(
    node: SubNode,
    textScale: Float,
    onOpenStudyBible: (StudySource) -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val colors = MaterialTheme.colorScheme
    val verseAccent = if (isDark) NodeVerseReadColor else NodeVerseReadColorLight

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
            color = colors.surface,
            border = BorderStroke(1.5.dp, verseAccent)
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
                            tint = verseAccent,
                            modifier = Modifier.size(28.dp)
                        )
                        Column {
                            Text(
                                text = node.reference.ifBlank { "Verset à lire" },
                                style = MaterialTheme.typography.headlineSmall,
                                color = verseAccent,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = JwOrgVerseHelper.JW_STUDY_BIBLE_EDITION_LABEL,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant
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
                            tint = colors.onSurface
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.background,
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "« ${node.verseFullText} »",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = (22 * textScale).sp,
                            lineHeight = (33 * textScale).sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = colors.onBackground,
                        modifier = Modifier.padding(20.dp)
                    )
                }

                if (node.text.isNotBlank()) {
                    Text(
                        text = "Point clé : ${node.text}",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = (15 * textScale).sp
                        ),
                        color = colors.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { onOpenStudyBible(StudySource.JW_STUDY_BIBLE) },
                        border = BorderStroke(1.dp, colors.outline),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.primary)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoStories,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Édition d'étude")
                    }

                    OutlinedButton(
                        onClick = { onOpenStudyBible(StudySource.WOL_LIBRARY) },
                        border = BorderStroke(1.dp, colors.outline),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.onSurfaceVariant)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("wol.jw.org")
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, verseAccent),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.onSurface)
                    ) {
                        Text("Fermer")
                    }
                }
            }
        }
    }
}

@Composable
private fun PupitreDesktopSideNavigator(
    talk: SpeechTalk,
    activeBranchId: String?,
    branchElapsedSeconds: Map<String, Long>,
    onFocusBranch: (String) -> Unit,
    onOpenStudyBibleHome: () -> Unit,
    onOpenWolHome: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Plan de l'orateur",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = colors.onBackground
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            talk.branches.forEachIndexed { idx, branch ->
                val isSelected = branch.id == activeBranchId
                val elapsed = branchElapsedSeconds[branch.id] ?: 0L
                val branchAccent = branchColorForIndex(branch.colorIndex, isDark)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) branchAccent.copy(alpha = 0.14f) else colors.surface,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) branchAccent else colors.outline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onFocusBranch(branch.id) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${idx + 1}. ${branch.title}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${formatDurationTimer(elapsed)} / ${branch.durationMinutes}m",
                            style = MaterialTheme.typography.labelSmall,
                            color = branchAccent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Bible d'étude & Références",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = JwOrgVerseHelper.JW_STUDY_BIBLE_EDITION_LABEL,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onOpenStudyBibleHome,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("jw.org/fr", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onOpenWolHome,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("wol.jw.org", maxLines = 1)
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = colors.surfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Raccourcis clavier PC",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurface
                )
                Text("Espace : Démarrer / Pause chrono", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                Text("R : Réinitialiser le chronomètre", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                Text("↑ / ↓ : Changer de partie active", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                Text("+ / - : Taille du texte • Échap : Fermer", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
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
    val isDark = LocalIsDarkTheme.current
    val colors = MaterialTheme.colorScheme
    val okAccent = if (isDark) EmeraldOk else EmeraldOkLight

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
            color = colors.surface,
            border = BorderStroke(1.5.dp, okAccent)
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
                            tint = okAccent,
                            modifier = Modifier.size(26.dp)
                        )
                        Text(
                            text = node.reference.ifBlank { "Illustration" },
                            style = MaterialTheme.typography.headlineSmall,
                            color = okAccent,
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
                            tint = colors.onSurface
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
                        .background(colors.background)
                )

                if (node.text.isNotBlank()) {
                    Text(
                        text = node.text,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = (16 * textScale).sp,
                            lineHeight = (24 * textScale).sp
                        ),
                        color = colors.onSurface
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, okAccent),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.onSurface)
                    ) {
                        Text("Fermer")
                    }
                }
            }
        }
    }
}
