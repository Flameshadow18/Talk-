package com.example.ui.mindmap

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.focusable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.SpeechBranch
import com.example.model.SpeechTalk
import com.example.model.SubNode
import com.example.model.SubNodeType
import com.example.ui.components.JwStudyReaderDialog
import com.example.ui.components.JwStudyReaderPanel
import com.example.ui.components.StudyReaderTarget
import com.example.ui.components.StudySource
import com.example.ui.components.SubNodeTypeChip
import com.example.ui.components.branchColorForIndex
import com.example.ui.theme.LocalIsDarkTheme
import java.io.File

private data class AnchorPair(
    val left: Offset,
    val right: Offset
)

@Composable
fun MindMapScreen(
    talk: SpeechTalk?,
    isDarkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    onOpenPupitre: (SpeechTalk) -> Unit,
    onUpdateTalkMeta: (talkNumber: String, title: String, objective: String, targetDurationMinutes: Int, rescaleBranches: Boolean) -> Unit,
    onAddBranch: (title: String, durationMinutes: Int, colorIndex: Int) -> Unit,
    onUpdateBranch: (branchId: String, title: String, durationMinutes: Int, colorIndex: Int) -> Unit,
    onAdjustBranchDuration: (branchId: String, deltaMinutes: Int) -> Unit,
    onToggleBranchCollapse: (branchId: String) -> Unit,
    onMoveBranch: (branchId: String, delta: Int) -> Unit,
    onDeleteBranch: (branchId: String) -> Unit,
    onAddSubNode: (branchId: String, type: SubNodeType, text: String, reference: String, verseFullText: String, imagePath: String) -> Unit,
    onUpdateSubNode: (branchId: String, nodeId: String, type: SubNodeType, text: String, reference: String, verseFullText: String, imagePath: String) -> Unit,
    onMoveSubNode: (branchId: String, nodeId: String, delta: Int) -> Unit,
    onDeleteSubNode: (branchId: String, nodeId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (talk == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = "Sélectionnez un discours dans la Bibliothèque.",
                style = MaterialTheme.typography.bodyLarge
            )
        }
        return
    }

    var showEditCentralDialog by remember { mutableStateOf(false) }
    var editingBranch by remember { mutableStateOf<SpeechBranch?>(null) }
    var showAddBranchDialog by remember { mutableStateOf(false) }
    var addingSubNodeForBranchId by remember { mutableStateOf<String?>(null) }
    var editingSubNodeTarget by remember { mutableStateOf<Pair<String, SubNode>?>(null) }
    var studyReaderTarget by remember { mutableStateOf<StudyReaderTarget?>(null) }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(talk.id) {
        runCatching { focusRequester.requestFocus() }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .clipToBounds()
    ) {
        val isWide = maxWidth >= 700.dp
        val isDesktopSplit = maxWidth >= 960.dp
        val initialZoom = if (isWide) 0.92f else 0.72f
        var zoom by remember(talk.id) { mutableFloatStateOf(initialZoom) }
        var panOffset by remember(talk.id) { mutableStateOf(Offset.Zero) }

        val gridDotColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)

        Row(
            modifier = Modifier
                .fillMaxSize()
                .focusRequester(focusRequester)
                .focusable()
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (event.key) {
                        Key.Equals, Key.NumPadAdd -> {
                            zoom = (zoom + 0.14f).coerceAtMost(1.8f)
                            true
                        }
                        Key.Minus, Key.NumPadSubtract -> {
                            zoom = (zoom - 0.14f).coerceAtLeast(0.42f)
                            true
                        }
                        Key.Zero, Key.NumPad0 -> {
                            zoom = initialZoom
                            panOffset = Offset.Zero
                            true
                        }
                        Key.Escape -> {
                            if (studyReaderTarget != null) {
                                studyReaderTarget = null
                                true
                            } else false
                        }
                        else -> false
                    }
                }
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clipToBounds()
            ) {
                // Subtle tactile dot-grid background
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = 32.dp.toPx()
                    val offsetX = (panOffset.x % step)
                    val offsetY = (panOffset.y % step)
                    var x = offsetX
                    while (x < size.width) {
                        var y = offsetY
                        while (y < size.height) {
                            drawCircle(
                                color = gridDotColor,
                                radius = 1.5.dp.toPx(),
                                center = Offset(x, y)
                            )
                            y += step
                        }
                        x += step
                    }
                }

                // Pan, Pinch-to-zoom & PC mouse scroll-wheel zoom canvas container
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(talk.id) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    if (event.type == PointerEventType.Scroll) {
                                        val scrollY = event.changes.firstOrNull()?.scrollDelta?.y ?: 0f
                                        if (scrollY != 0f) {
                                            val factor = if (scrollY < 0f) 1.1f else 0.91f
                                            zoom = (zoom * factor).coerceIn(0.42f, 1.8f)
                                            event.changes.forEach { it.consume() }
                                        }
                                    }
                                }
                            }
                        }
                        .pointerInput(talk.id) {
                            detectTransformGestures { _, pan, gestureZoom, _ ->
                                zoom = (zoom * gestureZoom).coerceIn(0.42f, 1.8f)
                                panOffset += pan
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    MindMapGraphContent(
                        talk = talk,
                        zoom = zoom,
                        panOffset = panOffset,
                        onEditCentral = { showEditCentralDialog = true },
                        onEditBranch = { editingBranch = it },
                        onAdjustBranchDuration = onAdjustBranchDuration,
                        onToggleCollapse = onToggleBranchCollapse,
                        onMoveBranch = onMoveBranch,
                        onAddSubNode = { addingSubNodeForBranchId = it },
                        onEditSubNode = { branchId, node -> editingSubNodeTarget = branchId to node },
                        onOpenReference = { node ->
                            studyReaderTarget = StudyReaderTarget(
                                reference = node.reference,
                                noteText = node.text,
                                localVerseText = node.verseFullText,
                                initialSource = StudySource.JW_STUDY_BIBLE
                            )
                        },
                        onMoveSubNode = onMoveSubNode
                    )
                }

        val durationSummary = if (
            talk.targetDurationMinutes > 0 &&
            talk.branchesTotalMinutes != talk.targetDurationMinutes
        ) {
            "${talk.branchesTotalMinutes}/${talk.targetDurationMinutes} min"
        } else {
            "${talk.totalDurationMinutes} min"
        }

        // Top compact status bar
        Surface(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .widthIn(max = 760.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
            tonalElevation = 4.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = buildString {
                            if (talk.talkNumber.isNotBlank()) append("${talk.talkNumber} • ")
                            append(talk.title)
                        },
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${talk.branches.size} parties • $durationSummary • Zoom ${(zoom * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                IconButton(
                    onClick = onToggleDarkMode,
                    modifier = Modifier.testTag("mindmap_theme_toggle")
                ) {
                    Icon(
                        imageVector = if (isDarkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = stringResource(R.string.cd_toggle_theme)
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                Button(
                    onClick = { onOpenPupitre(talk) },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("mindmap_to_pupitre_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Pupitre", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // Bottom-right tactile canvas controls: Add Branch + Zoom - / + / Recenter
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                tonalElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { zoom = (zoom - 0.14f).coerceAtLeast(0.42f) },
                        modifier = Modifier.testTag("zoom_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ZoomOut,
                            contentDescription = stringResource(R.string.cd_zoom_out)
                        )
                    }
                    IconButton(
                        onClick = {
                            zoom = initialZoom
                            panOffset = Offset.Zero
                        },
                        modifier = Modifier.testTag("recenter_map_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CenterFocusStrong,
                            contentDescription = stringResource(R.string.cd_recenter)
                        )
                    }
                    IconButton(
                        onClick = { zoom = (zoom + 0.14f).coerceAtMost(1.8f) },
                        modifier = Modifier.testTag("zoom_in_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ZoomIn,
                            contentDescription = stringResource(R.string.cd_zoom_in)
                        )
                    }
                }
            }

            SmallFloatingActionButton(
                onClick = { showAddBranchDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_branch_fab")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.cd_add_branch)
                )
            }
        }
            }

            if (isDesktopSplit && studyReaderTarget != null) {
                VerticalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                JwStudyReaderPanel(
                    target = studyReaderTarget!!,
                    onClose = { studyReaderTarget = null },
                    modifier = Modifier
                        .width(460.dp)
                        .fillMaxHeight()
                )
            }
        }

        if (!isDesktopSplit && studyReaderTarget != null) {
            JwStudyReaderDialog(
                target = studyReaderTarget!!,
                onDismiss = { studyReaderTarget = null }
            )
        }
    }

    if (showEditCentralDialog) {
        CreateOrEditTalkDialog(
            initialTalk = talk,
            onDismiss = { showEditCentralDialog = false },
            onSave = { number, title, objective, durationMinutes, rescaleBranches, _ ->
                onUpdateTalkMeta(number, title, objective, durationMinutes, rescaleBranches)
                showEditCentralDialog = false
            }
        )
    }

    if (showAddBranchDialog) {
        EditBranchDialog(
            initialBranch = null,
            defaultColorIndex = talk.branches.size % 6,
            onDismiss = { showAddBranchDialog = false },
            onSave = { title, duration, colorIdx ->
                onAddBranch(title, duration, colorIdx)
                showAddBranchDialog = false
            }
        )
    }

    editingBranch?.let { branch ->
        EditBranchDialog(
            initialBranch = branch,
            defaultColorIndex = branch.colorIndex,
            onDismiss = { editingBranch = null },
            onSave = { title, duration, colorIdx ->
                onUpdateBranch(branch.id, title, duration, colorIdx)
                editingBranch = null
            },
            onDelete = {
                onDeleteBranch(branch.id)
                editingBranch = null
            }
        )
    }

    addingSubNodeForBranchId?.let { branchId ->
        EditSubNodeDialog(
            initialNode = null,
            onDismiss = { addingSubNodeForBranchId = null },
            onSave = { type, text, ref, fullText, imagePath ->
                onAddSubNode(branchId, type, text, ref, fullText, imagePath)
                addingSubNodeForBranchId = null
            }
        )
    }

    editingSubNodeTarget?.let { (branchId, node) ->
        EditSubNodeDialog(
            initialNode = node,
            onDismiss = { editingSubNodeTarget = null },
            onSave = { type, text, ref, fullText, imagePath ->
                onUpdateSubNode(branchId, node.id, type, text, ref, fullText, imagePath)
                editingSubNodeTarget = null
            },
            onDelete = {
                onDeleteSubNode(branchId, node.id)
                editingSubNodeTarget = null
            }
        )
    }
}

@Composable
private fun MindMapGraphContent(
    talk: SpeechTalk,
    zoom: Float,
    panOffset: Offset,
    onEditCentral: () -> Unit,
    onEditBranch: (SpeechBranch) -> Unit,
    onAdjustBranchDuration: (String, Int) -> Unit,
    onToggleCollapse: (String) -> Unit,
    onMoveBranch: (String, Int) -> Unit,
    onAddSubNode: (String) -> Unit,
    onEditSubNode: (String, SubNode) -> Unit,
    onOpenReference: (SubNode) -> Unit,
    onMoveSubNode: (String, String, Int) -> Unit
) {
    var rootCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var centralAnchors by remember { mutableStateOf<AnchorPair?>(null) }
    val branchAnchors = remember { mutableStateMapOf<String, AnchorPair>() }
    val subNodeAnchors = remember { mutableStateMapOf<String, AnchorPair>() }

    // Split branches symmetrically left/right around the central theme node
    val leftBranches = remember(talk.branches) {
        talk.branches.mapIndexedNotNull { idx, b -> if (idx % 2 == 1) idx to b else null }
    }
    val rightBranches = remember(talk.branches) {
        talk.branches.mapIndexedNotNull { idx, b -> if (idx % 2 == 0) idx to b else null }
    }

    Box(
        modifier = Modifier
            .wrapContentSize(unbounded = true)
            .graphicsLayer {
                translationX = panOffset.x
                translationY = panOffset.y
                scaleX = zoom
                scaleY = zoom
            }
            .onGloballyPositioned { rootCoords = it }
    ) {
        // Bezier Curve Connector Layer
        val isDark = LocalIsDarkTheme.current
        Canvas(modifier = Modifier.matchParentSize()) {
            val center = centralAnchors ?: return@Canvas

            rightBranches.forEach { (_, branch) ->
                val bAnchor = branchAnchors[branch.id] ?: return@forEach
                val color = branchColorForIndex(branch.colorIndex, isDark)
                drawBezierLink(
                    start = center.right,
                    end = bAnchor.left,
                    color = color,
                    strokeWidth = 3.5.dp.toPx()
                )
                if (!branch.isCollapsed) {
                    branch.subNodes.forEach { node ->
                        val sAnchor = subNodeAnchors[node.id] ?: return@forEach
                        drawBezierLink(
                            start = bAnchor.right,
                            end = sAnchor.left,
                            color = color.copy(alpha = 0.65f),
                            strokeWidth = 2.dp.toPx()
                        )
                    }
                }
            }

            leftBranches.forEach { (_, branch) ->
                val bAnchor = branchAnchors[branch.id] ?: return@forEach
                val color = branchColorForIndex(branch.colorIndex, isDark)
                drawBezierLink(
                    start = center.left,
                    end = bAnchor.right,
                    color = color,
                    strokeWidth = 3.5.dp.toPx()
                )
                if (!branch.isCollapsed) {
                    branch.subNodes.forEach { node ->
                        val sAnchor = subNodeAnchors[node.id] ?: return@forEach
                        drawBezierLink(
                            start = bAnchor.left,
                            end = sAnchor.right,
                            color = color.copy(alpha = 0.65f),
                            strokeWidth = 2.dp.toPx()
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.padding(48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(76.dp)
        ) {
            // Left Wing
            if (leftBranches.isNotEmpty()) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(28.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    leftBranches.forEach { (globalIndex, branch) ->
                        BranchClusterRow(
                            isLeftWing = true,
                            orderNumber = globalIndex + 1,
                            totalBranches = talk.branches.size,
                            branch = branch,
                            rootCoordsProvider = { rootCoords },
                            onBranchPositioned = { branchAnchors[branch.id] = it },
                            onSubNodePositioned = { id, pair -> subNodeAnchors[id] = pair },
                            onEditBranch = { onEditBranch(branch) },
                            onAdjustDuration = { delta -> onAdjustBranchDuration(branch.id, delta) },
                            onToggleCollapse = { onToggleCollapse(branch.id) },
                            onMoveBranch = { delta -> onMoveBranch(branch.id, delta) },
                            onAddSubNode = { onAddSubNode(branch.id) },
                            onEditSubNode = { node -> onEditSubNode(branch.id, node) },
                            onOpenReference = onOpenReference,
                            onMoveSubNode = { nodeId, delta -> onMoveSubNode(branch.id, nodeId, delta) }
                        )
                    }
                }
            }

            // Central Node
            CentralThemeCard(
                talk = talk,
                onEdit = onEditCentral,
                modifier = Modifier.onGloballyPositioned { coords ->
                    val root = rootCoords ?: return@onGloballyPositioned
                    if (root.isAttached && coords.isAttached) {
                        val topLeft = root.localPositionOf(coords, Offset.Zero)
                        val midY = topLeft.y + coords.size.height / 2f
                        centralAnchors = AnchorPair(
                            left = Offset(topLeft.x, midY),
                            right = Offset(topLeft.x + coords.size.width, midY)
                        )
                    }
                }
            )

            // Right Wing
            if (rightBranches.isNotEmpty()) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(28.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    rightBranches.forEach { (globalIndex, branch) ->
                        BranchClusterRow(
                            isLeftWing = false,
                            orderNumber = globalIndex + 1,
                            totalBranches = talk.branches.size,
                            branch = branch,
                            rootCoordsProvider = { rootCoords },
                            onBranchPositioned = { branchAnchors[branch.id] = it },
                            onSubNodePositioned = { id, pair -> subNodeAnchors[id] = pair },
                            onEditBranch = { onEditBranch(branch) },
                            onAdjustDuration = { delta -> onAdjustBranchDuration(branch.id, delta) },
                            onToggleCollapse = { onToggleCollapse(branch.id) },
                            onMoveBranch = { delta -> onMoveBranch(branch.id, delta) },
                            onAddSubNode = { onAddSubNode(branch.id) },
                            onEditSubNode = { node -> onEditSubNode(branch.id, node) },
                            onOpenReference = onOpenReference,
                            onMoveSubNode = { nodeId, delta -> onMoveSubNode(branch.id, nodeId, delta) }
                        )
                    }
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawBezierLink(
    start: Offset,
    end: Offset,
    color: Color,
    strokeWidth: Float
) {
    val dx = (end.x - start.x) * 0.52f
    val path = Path().apply {
        moveTo(start.x, start.y)
        cubicTo(
            start.x + dx, start.y,
            end.x - dx, end.y,
            end.x, end.y
        )
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
    )
}

@Composable
private fun CentralThemeCard(
    talk: SpeechTalk,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val gradientColors = if (isDark) {
        listOf(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.tertiaryContainer
        )
    } else {
        listOf(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.tertiary
        )
    }
    val textColor = if (isDark) MaterialTheme.colorScheme.onPrimaryContainer else Color.White
    val badgeBg = textColor.copy(alpha = 0.16f)

    Surface(
        modifier = modifier
            .width(268.dp)
            .testTag("central_theme_node"),
        shape = RoundedCornerShape(24.dp),
        color = gradientColors.first(),
        shadowElevation = 10.dp,
        border = BorderStroke(1.5.dp, textColor.copy(alpha = 0.22f))
    ) {
        Box(
            modifier = Modifier
                .background(Brush.linearGradient(colors = gradientColors))
                .clickable(onClick = onEdit)
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = badgeBg
                    ) {
                        Text(
                            text = talk.talkNumber.ifBlank { "THÈME" },
                            style = MaterialTheme.typography.labelMedium,
                            color = textColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    val centralDurationText = if (
                        talk.targetDurationMinutes > 0 &&
                        talk.branchesTotalMinutes != talk.targetDurationMinutes
                    ) {
                        "${talk.branchesTotalMinutes}/${talk.targetDurationMinutes} min"
                    } else {
                        "${talk.totalDurationMinutes} min"
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = badgeBg
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = textColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = centralDurationText,
                                style = MaterialTheme.typography.labelMedium,
                                color = textColor
                            )
                        }
                    }
                }

                Text(
                    text = talk.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = textColor,
                    fontWeight = FontWeight.Bold
                )

                if (talk.objective.isNotBlank()) {
                    Text(
                        text = talk.objective,
                        style = MaterialTheme.typography.bodySmall,
                        color = textColor.copy(alpha = 0.88f),
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.cd_edit_node),
                            tint = textColor.copy(alpha = 0.85f),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Toucher pour modifier",
                            style = MaterialTheme.typography.labelSmall,
                            color = textColor.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BranchClusterRow(
    isLeftWing: Boolean,
    orderNumber: Int,
    totalBranches: Int,
    branch: SpeechBranch,
    rootCoordsProvider: () -> LayoutCoordinates?,
    onBranchPositioned: (AnchorPair) -> Unit,
    onSubNodePositioned: (String, AnchorPair) -> Unit,
    onEditBranch: () -> Unit,
    onAdjustDuration: (Int) -> Unit,
    onToggleCollapse: () -> Unit,
    onMoveBranch: (Int) -> Unit,
    onAddSubNode: () -> Unit,
    onEditSubNode: (SubNode) -> Unit,
    onOpenReference: (SubNode) -> Unit,
    onMoveSubNode: (String, Int) -> Unit
) {
    val branchColor = branchColorForIndex(branch.colorIndex, LocalIsDarkTheme.current)

    val branchCard: @Composable () -> Unit = {
        BranchNodeCard(
            orderNumber = orderNumber,
            totalBranches = totalBranches,
            branch = branch,
            accentColor = branchColor,
            onEdit = onEditBranch,
            onAdjustDuration = onAdjustDuration,
            onToggleCollapse = onToggleCollapse,
            onMoveUp = { onMoveBranch(-1) },
            onMoveDown = { onMoveBranch(1) },
            onAddSubNode = onAddSubNode,
            modifier = Modifier.onGloballyPositioned { coords ->
                val root = rootCoordsProvider() ?: return@onGloballyPositioned
                if (root.isAttached && coords.isAttached) {
                    val topLeft = root.localPositionOf(coords, Offset.Zero)
                    val midY = topLeft.y + coords.size.height / 2f
                    onBranchPositioned(
                        AnchorPair(
                            left = Offset(topLeft.x, midY),
                            right = Offset(topLeft.x + coords.size.width, midY)
                        )
                    )
                }
            }
        )
    }

    val subNodesColumn: @Composable () -> Unit = {
        AnimatedVisibility(visible = !branch.isCollapsed && branch.subNodes.isNotEmpty()) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = if (isLeftWing) Alignment.End else Alignment.Start
            ) {
                branch.subNodes.forEachIndexed { idx, node ->
                    SubNodeCard(
                        node = node,
                        canMoveUp = idx > 0,
                        canMoveDown = idx < branch.subNodes.lastIndex,
                        onEdit = { onEditSubNode(node) },
                        onOpenReference = { onOpenReference(node) },
                        onMoveUp = { onMoveSubNode(node.id, -1) },
                        onMoveDown = { onMoveSubNode(node.id, 1) },
                        modifier = Modifier.onGloballyPositioned { coords ->
                            val root = rootCoordsProvider() ?: return@onGloballyPositioned
                            if (root.isAttached && coords.isAttached) {
                                val topLeft = root.localPositionOf(coords, Offset.Zero)
                                val midY = topLeft.y + coords.size.height / 2f
                                onSubNodePositioned(
                                    node.id,
                                    AnchorPair(
                                        left = Offset(topLeft.x, midY),
                                        right = Offset(topLeft.x + coords.size.width, midY)
                                    )
                                )
                            }
                        }
                    )
                }
            }
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(48.dp)
    ) {
        if (isLeftWing) {
            subNodesColumn()
            branchCard()
        } else {
            branchCard()
            subNodesColumn()
        }
    }
}

@Composable
private fun BranchNodeCard(
    orderNumber: Int,
    totalBranches: Int,
    branch: SpeechBranch,
    accentColor: Color,
    onEdit: () -> Unit,
    onAdjustDuration: (Int) -> Unit,
    onToggleCollapse: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onAddSubNode: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .width(264.dp)
            .testTag("branch_node_${branch.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(2.dp, accentColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .clickable(onClick = onEdit)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .background(accentColor, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$orderNumber",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (LocalIsDarkTheme.current) MaterialTheme.colorScheme.background else Color.White
                        )
                    }

                    // Quick inline -1 / duration / +1 stepper
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = accentColor.copy(alpha = 0.14f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(28.dp)
                                    .clickable(enabled = branch.durationMinutes > 1) {
                                        onAdjustDuration(-1)
                                    }
                                    .testTag("branch_quick_minus_${branch.id}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Remove,
                                    contentDescription = "Retirer 1 minute",
                                    tint = if (branch.durationMinutes > 1) accentColor else accentColor.copy(alpha = 0.35f),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = "${branch.durationMinutes} min",
                                style = MaterialTheme.typography.labelMedium,
                                color = accentColor,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clickable(onClick = onEdit)
                                    .padding(horizontal = 2.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(28.dp)
                                    .clickable(enabled = branch.durationMinutes < 180) {
                                        onAdjustDuration(1)
                                    }
                                    .testTag("branch_quick_plus_${branch.id}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Ajouter 1 minute",
                                    tint = accentColor,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onToggleCollapse,
                    modifier = Modifier.testTag("toggle_branch_${branch.id}")
                ) {
                    Icon(
                        imageVector = if (branch.isCollapsed) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                        contentDescription = stringResource(R.string.cd_toggle_branch),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Text(
                text = branch.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(
                        onClick = onMoveUp,
                        enabled = orderNumber > 1,
                        modifier = Modifier.testTag("move_branch_up_${branch.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowUpward,
                            contentDescription = stringResource(R.string.cd_move_up),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onMoveDown,
                        enabled = orderNumber < totalBranches,
                        modifier = Modifier.testTag("move_branch_down_${branch.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowDownward,
                            contentDescription = stringResource(R.string.cd_move_down),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                FilledTonalIconButton(
                    onClick = onAddSubNode,
                    modifier = Modifier.testTag("add_subnode_${branch.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.cd_add_subnode),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SubNodeCard(
    node: SubNode,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onEdit: () -> Unit,
    onOpenReference: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isRefNode = (node.type == SubNodeType.VERSE_READ || node.type == SubNodeType.VERSE_REF) && node.reference.isNotBlank()
    Card(
        modifier = modifier
            .width(236.dp)
            .testTag("subnode_${node.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .clickable(onClick = onEdit)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SubNodeTypeChip(
                    type = node.type,
                    reference = node.reference,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .then(
                            if (isRefNode) {
                                Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable(onClick = onOpenReference)
                            } else Modifier
                        )
                )

                Row {
                    IconButton(
                        onClick = onMoveUp,
                        enabled = canMoveUp,
                        modifier = Modifier.testTag("move_subnode_up_${node.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowUpward,
                            contentDescription = stringResource(R.string.cd_move_up),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(
                        onClick = onMoveDown,
                        enabled = canMoveDown,
                        modifier = Modifier.testTag("move_subnode_down_${node.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowDownward,
                            contentDescription = stringResource(R.string.cd_move_down),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            if (node.imagePath.isNotBlank()) {
                AsyncImage(
                    model = File(node.imagePath),
                    contentDescription = "Illustration ${node.reference}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(94.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .testTag("subnode_image_${node.id}")
                )
            }

            if (node.text.isNotBlank()) {
                Text(
                    text = node.text,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isRefNode) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onOpenReference)
                        .testTag("open_subnode_ref_${node.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoStories,
                        contentDescription = "Ouvrir dans la Bible d'étude",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (node.verseFullText.isNotBlank()) "Lire (édition d'étude)" else "Ouvrir sur jw.org / wol",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
