package com.example

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.export.PdfExporter
import com.example.model.SpeechTalk
import com.example.ui.AppTab
import com.example.ui.OrateurViewModel
import com.example.ui.components.JwStudyReaderDialog
import com.example.ui.components.StudyReaderTarget
import com.example.ui.components.StudySource
import com.example.ui.library.LibraryScreen
import com.example.ui.mindmap.MindMapScreen
import com.example.ui.pupitre.PupitreScreen
import com.example.ui.theme.OrateurMindTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: OrateurViewModel = viewModel()
            val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()
            OrateurMindTheme(darkTheme = isDarkMode) {
                OrateurMindApp(viewModel = viewModel, isDarkMode = isDarkMode)
            }
        }
    }
}

@Composable
fun OrateurMindApp(
    viewModel: OrateurViewModel = viewModel(),
    isDarkMode: Boolean = false
) {
    val context = LocalContext.current
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val filteredTalks by viewModel.filteredTalks.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val activeTalk by viewModel.activeTalk.collectAsStateWithLifecycle()
    val timerState by viewModel.timerState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var pendingPdfTalk by remember { mutableStateOf<SpeechTalk?>(null) }
    var portalReaderTarget by remember { mutableStateOf<StudyReaderTarget?>(null) }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val json = viewModel.exportLibraryJson()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
                viewModel.showMessage("Bibliothèque exportée en JSON")
            } catch (e: Exception) {
                viewModel.showMessage("Échec de l'export JSON")
            }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                    it.readText()
                }
                if (raw != null) {
                    viewModel.importLibraryJson(raw)
                }
            } catch (e: Exception) {
                viewModel.showMessage("Impossible de lire le fichier sélectionné")
            }
        }
    }

    val exportPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri: Uri? ->
        val target = pendingPdfTalk
        pendingPdfTalk = null
        if (uri != null && target != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    PdfExporter.writeSpeechPdf(target, out)
                }
                viewModel.showMessage("PDF enregistré avec succès")
            } catch (e: Exception) {
                viewModel.showMessage("Échec de la création du PDF")
            }
        }
    }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearSnackbar()
    }

    // Handle system Back cleanly when using tab state switching
    BackHandler(enabled = currentTab != AppTab.LIBRARY) {
        when (currentTab) {
            AppTab.PUPITRE -> viewModel.selectTab(AppTab.MINDMAP)
            AppTab.MINDMAP -> viewModel.selectTab(AppTab.LIBRARY)
            AppTab.LIBRARY -> Unit
        }
    }

    if (currentTab == AppTab.PUPITRE) {
        PupitreScreen(
            talk = activeTalk,
            timerState = timerState,
            isDarkMode = isDarkMode,
            onToggleDarkMode = viewModel::toggleDarkMode,
            onExitPupitre = { viewModel.selectTab(AppTab.MINDMAP) },
            onToggleTimer = viewModel::toggleTimerRunning,
            onResetTimer = viewModel::resetTimer,
            onToggleCountdown = viewModel::toggleCountdownMode,
            onFocusBranch = viewModel::focusBranchInPupitre,
            onAdjustTextScale = viewModel::adjustPupitreTextScale
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useDesktopSidebar = maxWidth >= 1100.dp
        val useNavigationRail = maxWidth >= 600.dp && !useDesktopSidebar

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavigationRail && !useDesktopSidebar) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        NavigationBarItem(
                            selected = currentTab == AppTab.LIBRARY,
                            onClick = { viewModel.selectTab(AppTab.LIBRARY) },
                            icon = {
                                Icon(
                                    imageVector = if (currentTab == AppTab.LIBRARY) Icons.Rounded.LibraryBooks else Icons.Outlined.LibraryBooks,
                                    contentDescription = stringResource(R.string.tab_library)
                                )
                            },
                            label = { Text(stringResource(R.string.tab_library)) },
                            modifier = Modifier.testTag("nav_tab_library")
                        )
                        NavigationBarItem(
                            selected = currentTab == AppTab.MINDMAP,
                            onClick = { viewModel.selectTab(AppTab.MINDMAP) },
                            icon = {
                                Icon(
                                    imageVector = if (currentTab == AppTab.MINDMAP) Icons.Rounded.AccountTree else Icons.Outlined.AccountTree,
                                    contentDescription = stringResource(R.string.tab_mindmap)
                                )
                            },
                            label = { Text(stringResource(R.string.tab_mindmap)) },
                            modifier = Modifier.testTag("nav_tab_mindmap")
                        )
                        NavigationBarItem(
                            selected = false,
                            onClick = {
                                val target = activeTalk
                                if (target != null) {
                                    viewModel.openTalkInPupitre(target)
                                } else {
                                    viewModel.selectTab(AppTab.PUPITRE)
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = Icons.Outlined.PlayCircle,
                                    contentDescription = stringResource(R.string.tab_pupitre)
                                )
                            },
                            label = { Text(stringResource(R.string.tab_pupitre)) },
                            modifier = Modifier.testTag("nav_tab_pupitre")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useDesktopSidebar) {
                    DesktopSidebar(
                        currentTab = currentTab,
                        isDarkMode = isDarkMode,
                        onSelectTab = { tab ->
                            if (tab == AppTab.PUPITRE && activeTalk != null) {
                                viewModel.openTalkInPupitre(activeTalk!!)
                            } else {
                                viewModel.selectTab(tab)
                            }
                        },
                        onToggleDarkMode = viewModel::toggleDarkMode,
                        onOpenJwStudyBible = {
                            portalReaderTarget = StudyReaderTarget(
                                reference = "",
                                initialSource = StudySource.JW_STUDY_BIBLE
                            )
                        },
                        onOpenWol = {
                            portalReaderTarget = StudyReaderTarget(
                                reference = "",
                                initialSource = StudySource.WOL_LIBRARY
                            )
                        }
                    )
                    VerticalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                } else if (useNavigationRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        NavigationRailItem(
                            selected = currentTab == AppTab.LIBRARY,
                            onClick = { viewModel.selectTab(AppTab.LIBRARY) },
                            icon = {
                                Icon(
                                    imageVector = if (currentTab == AppTab.LIBRARY) Icons.Rounded.LibraryBooks else Icons.Outlined.LibraryBooks,
                                    contentDescription = stringResource(R.string.tab_library)
                                )
                            },
                            label = { Text(stringResource(R.string.tab_library)) },
                            modifier = Modifier.testTag("rail_tab_library")
                        )
                        NavigationRailItem(
                            selected = currentTab == AppTab.MINDMAP,
                            onClick = { viewModel.selectTab(AppTab.MINDMAP) },
                            icon = {
                                Icon(
                                    imageVector = if (currentTab == AppTab.MINDMAP) Icons.Rounded.AccountTree else Icons.Outlined.AccountTree,
                                    contentDescription = stringResource(R.string.tab_mindmap)
                                )
                            },
                            label = { Text(stringResource(R.string.tab_mindmap)) },
                            modifier = Modifier.testTag("rail_tab_mindmap")
                        )
                        NavigationRailItem(
                            selected = false,
                            onClick = {
                                val target = activeTalk
                                if (target != null) {
                                    viewModel.openTalkInPupitre(target)
                                } else {
                                    viewModel.selectTab(AppTab.PUPITRE)
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.PlayCircle,
                                    contentDescription = stringResource(R.string.tab_pupitre)
                                )
                            },
                            label = { Text(stringResource(R.string.tab_pupitre)) },
                            modifier = Modifier.testTag("rail_tab_pupitre")
                        )
                    }
                }

                Crossfade(
                    targetState = currentTab,
                    label = "mainTabCrossfade",
                    modifier = Modifier.weight(1f)
                ) { tab ->
                    when (tab) {
                        AppTab.LIBRARY -> LibraryScreen(
                            talks = filteredTalks,
                            searchQuery = searchQuery,
                            activeTalkId = activeTalk?.id,
                            isDarkMode = isDarkMode,
                            onToggleDarkMode = viewModel::toggleDarkMode,
                            onSearchChange = viewModel::updateSearchQuery,
                            onOpenMindMap = viewModel::openTalkInMindMap,
                            onOpenPupitre = viewModel::openTalkInPupitre,
                            onCreateTalk = viewModel::createTalk,
                            onUpdateTalkMeta = { talkId, number, title, objective, durationMinutes, rescaleBranches ->
                                viewModel.updateTalkMeta(
                                    talkId = talkId,
                                    talkNumber = number,
                                    title = title,
                                    objective = objective,
                                    targetDurationMinutes = durationMinutes,
                                    rescaleBranches = rescaleBranches
                                )
                            },
                            onImportOutline = viewModel::importOutline,
                            onDuplicateTalk = viewModel::duplicateTalk,
                            onDeleteTalk = viewModel::deleteTalk,
                            onExportJson = {
                                exportJsonLauncher.launch("FilDorateur_bibliotheque.json")
                            },
                            onImportJson = {
                                importJsonLauncher.launch(arrayOf("application/json", "*/*"))
                            },
                            onPrintPdf = { talk ->
                                PdfExporter.printSpeechPdf(context, talk)
                            },
                            onExportPdfFile = { talk ->
                                pendingPdfTalk = talk
                                val safeName = talk.title
                                    .replace(Regex("[^A-Za-z0-9_\\- ]"), "")
                                    .trim()
                                    .replace(" ", "_")
                                    .ifBlank { "discours" }
                                exportPdfLauncher.launch("$safeName.pdf")
                            }
                        )

                        AppTab.MINDMAP -> MindMapScreen(
                            talk = activeTalk,
                            isDarkMode = isDarkMode,
                            onToggleDarkMode = viewModel::toggleDarkMode,
                            onOpenPupitre = viewModel::openTalkInPupitre,
                            onUpdateTalkMeta = { number, title, objective, durationMinutes, rescaleBranches ->
                                viewModel.updateTalkMeta(
                                    talkId = null,
                                    talkNumber = number,
                                    title = title,
                                    objective = objective,
                                    targetDurationMinutes = durationMinutes,
                                    rescaleBranches = rescaleBranches
                                )
                            },
                            onAddBranch = viewModel::addBranch,
                            onUpdateBranch = viewModel::updateBranch,
                            onAdjustBranchDuration = viewModel::adjustBranchDuration,
                            onToggleBranchCollapse = viewModel::toggleBranchCollapsed,
                            onMoveBranch = viewModel::moveBranch,
                            onDeleteBranch = viewModel::deleteBranch,
                            onAddSubNode = viewModel::addSubNode,
                            onUpdateSubNode = viewModel::updateSubNode,
                            onMoveSubNode = viewModel::moveSubNode,
                            onDeleteSubNode = viewModel::deleteSubNode
                        )

                        AppTab.PUPITRE -> Unit
                    }
                }
            }
        }
    }

    portalReaderTarget?.let { target ->
        JwStudyReaderDialog(
            target = target,
            onDismiss = { portalReaderTarget = null }
        )
    }
}

@Composable
private fun DesktopSidebar(
    currentTab: AppTab,
    isDarkMode: Boolean,
    onSelectTab: (AppTab) -> Unit,
    onToggleDarkMode: () -> Unit,
    onOpenJwStudyBible: () -> Unit,
    onOpenWol: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        color = colors.surface,
        modifier = Modifier
            .width(232.dp)
            .fillMaxHeight()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                Text(
                    text = "Fil d'Orateur",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.primary
                )
                Text(
                    text = "Édition Bureau & Pupitre",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant
                )
            }

            HorizontalDivider(color = colors.outline.copy(alpha = 0.5f))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NavigationDrawerItem(
                    label = { Text(stringResource(R.string.tab_library)) },
                    selected = currentTab == AppTab.LIBRARY,
                    onClick = { onSelectTab(AppTab.LIBRARY) },
                    icon = {
                        Icon(
                            imageVector = if (currentTab == AppTab.LIBRARY) Icons.Rounded.LibraryBooks else Icons.Outlined.LibraryBooks,
                            contentDescription = null
                        )
                    },
                    modifier = Modifier.testTag("desktop_tab_library")
                )
                NavigationDrawerItem(
                    label = { Text(stringResource(R.string.tab_mindmap)) },
                    selected = currentTab == AppTab.MINDMAP,
                    onClick = { onSelectTab(AppTab.MINDMAP) },
                    icon = {
                        Icon(
                            imageVector = if (currentTab == AppTab.MINDMAP) Icons.Rounded.AccountTree else Icons.Outlined.AccountTree,
                            contentDescription = null
                        )
                    },
                    modifier = Modifier.testTag("desktop_tab_mindmap")
                )
                NavigationDrawerItem(
                    label = { Text(stringResource(R.string.tab_pupitre)) },
                    selected = false,
                    onClick = { onSelectTab(AppTab.PUPITRE) },
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.PlayCircle,
                            contentDescription = null
                        )
                    },
                    modifier = Modifier.testTag("desktop_tab_pupitre")
                )

                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(color = colors.outline.copy(alpha = 0.5f))

                Text(
                    text = "Sources officielles",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )

                OutlinedButton(
                    onClick = onOpenJwStudyBible,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("desktop_open_jworg_bible")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoStories,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Bible d'étude (jw.org)", style = MaterialTheme.typography.labelMedium)
                }

                OutlinedButton(
                    onClick = onOpenWol,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("desktop_open_wol")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MenuBook,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("wol.jw.org/fr", style = MaterialTheme.typography.labelMedium)
                }
            }

            OutlinedButton(
                onClick = onToggleDarkMode,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("desktop_theme_toggle")
            ) {
                Icon(
                    imageVector = if (isDarkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    if (isDarkMode) "Passer en thème clair" else "Passer en thème sombre",
                    style = MaterialTheme.typography.labelMedium
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Raccourcis PC",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text("Molette : Zoom carte", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    Text("+/− / 0 : Zoom / Centrer", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    Text("Espace : Chrono Pupitre", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                }
            }
        }
    }
}
