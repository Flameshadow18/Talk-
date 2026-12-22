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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.export.PdfExporter
import com.example.model.SpeechTalk
import com.example.ui.AppTab
import com.example.ui.OrateurViewModel
import com.example.ui.library.LibraryScreen
import com.example.ui.mindmap.MindMapScreen
import com.example.ui.pupitre.PupitreScreen
import com.example.ui.theme.OrateurMindTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OrateurMindTheme {
                OrateurMindApp()
            }
        }
    }
}

@Composable
fun OrateurMindApp(
    viewModel: OrateurViewModel = viewModel()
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
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavigationRail) {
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
                if (useNavigationRail) {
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
                                exportJsonLauncher.launch("OrateurMind_bibliotheque.json")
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
}
