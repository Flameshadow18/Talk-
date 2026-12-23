package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.JwOrgVerseHelper
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.NodeVerseReadColor
import com.example.ui.theme.NodeVerseReadColorLight

/**
 * Target opened inside the embedded official jw.org / wol.jw.org reader.
 */
data class StudyReaderTarget(
    val reference: String,
    val noteText: String = "",
    val localVerseText: String = "",
    val initialSource: StudySource = StudySource.JW_STUDY_BIBLE
)

enum class StudySource(val shortLabel: String) {
    JW_STUDY_BIBLE("jw.org (Édition d'étude)"),
    WOL_LIBRARY("wol.jw.org"),
    LOCAL_TEXT("Texte local")
}

@Composable
fun JwStudyReaderDialog(
    target: StudyReaderTarget,
    textScale: Float = 1f,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 980.dp)
                .fillMaxHeight(0.92f)
                .testTag("jw_study_reader_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            JwStudyReaderPanel(
                target = target,
                textScale = textScale,
                onClose = onDismiss,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun JwStudyReaderPanel(
    target: StudyReaderTarget,
    textScale: Float = 1f,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val colors = MaterialTheme.colorScheme
    val accent = if (isDark) NodeVerseReadColor else NodeVerseReadColorLight

    val hasLocalText = target.localVerseText.isNotBlank()
    val isBibleRef = remember(target.reference) {
        JwOrgVerseHelper.isBibleReference(target.reference)
    }

    var selectedSource by remember(target.reference, target.initialSource) {
        mutableStateOf(
            if (target.initialSource == StudySource.LOCAL_TEXT && !hasLocalText) {
                StudySource.JW_STUDY_BIBLE
            } else {
                target.initialSource
            }
        )
    }

    val activeUrl = remember(target.reference, selectedSource) {
        when (selectedSource) {
            StudySource.JW_STUDY_BIBLE -> JwOrgVerseHelper.buildJwStudyBibleUrl(target.reference)
            StudySource.WOL_LIBRARY -> JwOrgVerseHelper.buildWolStudyBibleUrl(target.reference)
            StudySource.LOCAL_TEXT -> ""
        }
    }

    var loadProgress by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(false) }
    var loadError by remember(activeUrl) { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.stopLoading()
            webViewRef?.destroy()
            webViewRef = null
        }
    }

    Surface(
        modifier = modifier,
        color = colors.surface,
        contentColor = colors.onSurface
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Surface(
                color = colors.surfaceVariant.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (isBibleRef) Icons.Rounded.AutoStories else Icons.Rounded.MenuBook,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = target.reference.ifBlank { "Bible d'étude & Références" },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isBibleRef) {
                                        JwOrgVerseHelper.JW_STUDY_BIBLE_EDITION_LABEL
                                    } else {
                                        "Sources officielles : jw.org/fr & wol.jw.org/fr"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (selectedSource != StudySource.LOCAL_TEXT && activeUrl.isNotBlank()) {
                                IconButton(
                                    onClick = { JwOrgVerseHelper.openUrlExternally(context, activeUrl) },
                                    modifier = Modifier.testTag("jw_reader_open_external")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = "Ouvrir dans le navigateur",
                                        tint = colors.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(
                                onClick = onClose,
                                modifier = Modifier.testTag("jw_reader_close_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Fermer le lecteur",
                                    tint = colors.onSurface
                                )
                            }
                        }
                    }

                    // Source tabs (jw.org Study Bible / wol.jw.org / local offline text)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = selectedSource == StudySource.JW_STUDY_BIBLE,
                            onClick = {
                                loadError = false
                                selectedSource = StudySource.JW_STUDY_BIBLE
                            },
                            label = {
                                Text(
                                    if (isBibleRef) "jw.org (Édition d'étude)" else "jw.org/fr",
                                    maxLines = 1
                                )
                            },
                            modifier = Modifier.testTag("jw_source_jworg")
                        )
                        FilterChip(
                            selected = selectedSource == StudySource.WOL_LIBRARY,
                            onClick = {
                                loadError = false
                                selectedSource = StudySource.WOL_LIBRARY
                            },
                            label = { Text("wol.jw.org/fr", maxLines = 1) },
                            modifier = Modifier.testTag("jw_source_wol")
                        )
                        if (hasLocalText) {
                            FilterChip(
                                selected = selectedSource == StudySource.LOCAL_TEXT,
                                onClick = { selectedSource = StudySource.LOCAL_TEXT },
                                label = { Text("Texte local", maxLines = 1) },
                                modifier = Modifier.testTag("jw_source_local")
                            )
                        }
                    }

                    // WebView navigation controls
                    if (selectedSource != StudySource.LOCAL_TEXT) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { webViewRef?.goBack() },
                                    enabled = canGoBack,
                                    modifier = Modifier.testTag("jw_reader_back")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "Page précédente"
                                    )
                                }
                                IconButton(
                                    onClick = { webViewRef?.goForward() },
                                    enabled = canGoForward,
                                    modifier = Modifier.testTag("jw_reader_forward")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = "Page suivante"
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        loadError = false
                                        webViewRef?.reload()
                                    },
                                    modifier = Modifier.testTag("jw_reader_reload")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "Actualiser"
                                    )
                                }
                            }

                            Text(
                                text = if (selectedSource == StudySource.JW_STUDY_BIBLE) {
                                    "www.jw.org/fr"
                                } else {
                                    "wol.jw.org/fr"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (selectedSource != StudySource.LOCAL_TEXT && isLoading && loadProgress in 1..99) {
                LinearProgressIndicator(
                    progress = { loadProgress / 100f },
                    color = accent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                )
            }

            // Content Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(colors.background)
            ) {
                if (selectedSource == StudySource.LOCAL_TEXT) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = colors.surface,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = target.reference,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = accent
                                )
                                Text(
                                    text = "« ${target.localVerseText} »",
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontSize = (21 * textScale).sp,
                                        lineHeight = (31 * textScale).sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = colors.onSurface
                                )
                                Text(
                                    text = JwOrgVerseHelper.JW_STUDY_BIBLE_EDITION_LABEL,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }

                        if (target.noteText.isNotBlank()) {
                            Text(
                                text = "Point clé du plan : ${target.noteText}",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = (15 * textScale).sp
                                ),
                                color = colors.onSurfaceVariant
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    loadError = false
                                    selectedSource = StudySource.JW_STUDY_BIBLE
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoStories,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Notes d'étude sur jw.org")
                            }
                            OutlinedButton(
                                onClick = {
                                    loadError = false
                                    selectedSource = StudySource.WOL_LIBRARY
                                }
                            ) {
                                Text("Ouvrir sur wol.jw.org")
                            }
                        }
                    }
                } else {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                settings.apply {
                                    javaScriptEnabled = true
                                    domStorageEnabled = true
                                    builtInZoomControls = true
                                    displayZoomControls = false
                                    loadWithOverviewMode = true
                                    useWideViewPort = true
                                    allowFileAccess = false
                                    allowContentAccess = false
                                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                }
                                webChromeClient = object : WebChromeClient() {
                                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                        loadProgress = newProgress
                                    }
                                }
                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): Boolean {
                                        val nextUrl = request?.url?.toString() ?: return false
                                        return if (JwOrgVerseHelper.isAllowedOfficialUrl(nextUrl)) {
                                            false
                                        } else {
                                            JwOrgVerseHelper.openUrlExternally(ctx, nextUrl)
                                            true
                                        }
                                    }

                                    override fun onPageStarted(
                                        view: WebView?,
                                        url: String?,
                                        favicon: Bitmap?
                                    ) {
                                        isLoading = true
                                        loadError = false
                                        canGoBack = view?.canGoBack() == true
                                        canGoForward = view?.canGoForward() == true
                                    }

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        isLoading = false
                                        canGoBack = view?.canGoBack() == true
                                        canGoForward = view?.canGoForward() == true
                                    }

                                    override fun onReceivedError(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                        error: WebResourceError?
                                    ) {
                                        if (request?.isForMainFrame == true) {
                                            isLoading = false
                                            loadError = true
                                        }
                                    }
                                }
                                webViewRef = this
                                tag = activeUrl
                                loadUrl(activeUrl)
                            }
                        },
                        update = { webView ->
                            webViewRef = webView
                            if (activeUrl.isNotBlank() && webView.tag != activeUrl) {
                                webView.tag = activeUrl
                                webView.loadUrl(activeUrl)
                            }
                        }
                    )

                    if (loadError) {
                        Surface(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            shape = RoundedCornerShape(18.dp),
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.outline)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudOff,
                                    contentDescription = null,
                                    tint = colors.onSurfaceVariant,
                                    modifier = Modifier.size(44.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Connexion requise pour charger cette page officielle",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Vérifiez votre accès Internet ou consultez le texte enregistré localement.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            loadError = false
                                            webViewRef?.loadUrl(activeUrl)
                                        }
                                    ) {
                                        Text("Réessayer")
                                    }
                                    if (hasLocalText) {
                                        OutlinedButton(
                                            onClick = { selectedSource = StudySource.LOCAL_TEXT }
                                        ) {
                                            Text("Voir le texte local")
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { JwOrgVerseHelper.openUrlExternally(context, activeUrl) }
                                    ) {
                                        Text("Navigateur externe")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
