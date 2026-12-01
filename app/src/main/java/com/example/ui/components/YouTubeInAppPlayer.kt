package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.data.model.QasidaVideo
import com.example.ui.theme.DangerRose
import com.example.ui.theme.FerozaBright
import com.example.ui.theme.FerozaPrimary
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LiquidGlassCircleButton
import com.example.ui.theme.LiquidGlassPill
import com.example.ui.theme.SanctuaryDeep
import com.example.ui.theme.ShrineGold
import com.example.ui.theme.ShrineGoldBright
import com.example.ui.theme.TextMutedLight
import com.example.ui.theme.TextPrimaryLight
import com.example.ui.theme.TextSecondaryLight
import com.example.ui.viewmodel.PlayerAction
import com.example.ui.viewmodel.PlayerCommand
import com.example.ui.viewmodel.QasidasUiState

private class YouTubeJsBridge(
    private val onState: (Int) -> Unit,
    private val onProgress: (Float, Float) -> Unit,
    private val onError: (Int) -> Unit
) {
    @JavascriptInterface
    fun onStateChange(stateCode: Int) {
        onState(stateCode)
    }

    @JavascriptInterface
    fun onProgressUpdate(currentSec: Float, durationSec: Float) {
        onProgress(currentSec, durationSec)
    }

    @JavascriptInterface
    fun onPlayerError(errorCode: Int) {
        onError(errorCode)
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PersistentYouTubeWebViewHost(
    videoId: String,
    command: PlayerCommand?,
    onStateChanged: (Int) -> Unit,
    onProgressChanged: (Float, Float) -> Unit,
    onError: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var crashCount by remember { mutableIntStateOf(0) }
    var useSoftwareSafeMode by remember { mutableStateOf(false) }

    if (crashCount >= 3) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(SanctuaryDeep)
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "تعذر تشغيل عارض الفيديو المدمج على هذا الجهاز",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondaryLight
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LiquidGlassPill(
                        selected = true,
                        accentColor = FerozaPrimary,
                        onClick = {
                            crashCount = 0
                            useSoftwareSafeMode = true
                        }
                    ) {
                        Text(
                            text = "إعادة المحاولة",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimaryLight
                        )
                    }
                    LiquidGlassPill(
                        selected = true,
                        accentColor = ShrineGold,
                        onClick = {
                            runCatching {
                                val intent = Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://www.youtube.com/watch?v=$videoId")
                                )
                                context.startActivity(intent)
                            }
                        }
                    ) {
                        Text(
                            text = "فتح في يوتيوب",
                            style = MaterialTheme.typography.labelLarge,
                            color = ShrineGoldBright
                        )
                    }
                }
            }
        }
        return
    }

    key(crashCount, useSoftwareSafeMode) {
        ManagedYouTubeWebView(
            videoId = videoId,
            command = command,
            useSoftwareLayer = useSoftwareSafeMode,
            onStateChanged = onStateChanged,
            onProgressChanged = onProgressChanged,
            onError = onError,
            onRendererCrashed = {
                useSoftwareSafeMode = true
                crashCount += 1
            },
            modifier = modifier
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun ManagedYouTubeWebView(
    videoId: String,
    command: PlayerCommand?,
    useSoftwareLayer: Boolean,
    onStateChanged: (Int) -> Unit,
    onProgressChanged: (Float, Float) -> Unit,
    onError: (Int) -> Unit,
    onRendererCrashed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestOnState by rememberUpdatedState(onStateChanged)
    val latestOnProgress by rememberUpdatedState(onProgressChanged)
    val latestOnError by rememberUpdatedState(onError)
    val latestOnCrashed by rememberUpdatedState(onRendererCrashed)

    var fullscreenView by remember { mutableStateOf<View?>(null) }
    var fullscreenCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }
    var isRendererDead by remember { mutableStateOf(false) }

    val webView = remember(context, useSoftwareLayer) {
        WebView(context).apply {
            setBackgroundColor(0xFF061015.toInt())
            if (useSoftwareLayer) {
                setLayerType(View.LAYER_TYPE_SOFTWARE, null)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                runCatching {
                    setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false)
                }
            }
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                mediaPlaybackRequiresUserGesture = false
                loadWithOverviewMode = true
                useWideViewPort = true
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            }
            runCatching { CookieManager.getInstance().setAcceptThirdPartyCookies(this, true) }
            addJavascriptInterface(
                YouTubeJsBridge(
                    onState = { code -> if (!isRendererDead) post { latestOnState(code) } },
                    onProgress = { cur, dur -> if (!isRendererDead) post { latestOnProgress(cur, dur) } },
                    onError = { err -> if (!isRendererDead) post { latestOnError(err) } }
                ),
                "AndroidBridge"
            )
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val host = request?.url?.host.orEmpty()
                    return !host.contains("youtube.com") && !host.contains("youtube-nocookie.com")
                }

                override fun onRenderProcessGone(
                    view: WebView?,
                    detail: RenderProcessGoneDetail?
                ): Boolean {
                    isRendererDead = true
                    runCatching {
                        (view?.parent as? ViewGroup)?.removeView(view)
                        view?.destroy()
                    }
                    latestOnCrashed()
                    return true
                }
            }
            webChromeClient = object : WebChromeClient() {
                override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                    fullscreenView = view
                    fullscreenCallback = callback
                }

                override fun onHideCustomView() {
                    fullscreenView = null
                    fullscreenCallback = null
                }
            }
        }
    }

    var pageInitialized by remember(webView) { mutableStateOf(false) }

    LaunchedEffect(videoId, webView) {
        if (isRendererDead) return@LaunchedEffect
        val safeId = videoId.replace(Regex("[^a-zA-Z0-9_-]"), "")
        if (!pageInitialized) {
            pageInitialized = true
            val baseUrl = if (useSoftwareLayer) "https://www.youtube-nocookie.com/" else "https://www.youtube.com/"
            webView.loadDataWithBaseURL(
                baseUrl,
                buildYouTubeIframeHtml(safeId, useNoCookie = useSoftwareLayer),
                "text/html",
                "UTF-8",
                baseUrl
            )
        } else {
            webView.evaluateJavascript("window.loadQasida('$safeId');", null)
        }
    }

    LaunchedEffect(command?.seq, webView) {
        if (isRendererDead) return@LaunchedEffect
        val cmd = command ?: return@LaunchedEffect
        when (cmd.action) {
            PlayerAction.PLAY -> webView.evaluateJavascript("window.playQasida();", null)
            PlayerAction.PAUSE -> webView.evaluateJavascript("window.pauseQasida();", null)
            PlayerAction.SEEK_TO -> webView.evaluateJavascript("window.seekQasida(${cmd.seekSeconds});", null)
            PlayerAction.RELOAD_NOCOOKIE -> {
                val safeId = videoId.replace(Regex("[^a-zA-Z0-9_-]"), "")
                webView.loadDataWithBaseURL(
                    "https://www.youtube-nocookie.com/",
                    buildYouTubeIframeHtml(safeId, useNoCookie = true),
                    "text/html",
                    "UTF-8",
                    "https://www.youtube-nocookie.com/"
                )
            }
        }
    }

    DisposableEffect(lifecycleOwner, webView) {
        val observer = LifecycleEventObserver { _, event ->
            if (isRendererDead) return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    runCatching {
                        webView.evaluateJavascript("window.pauseQasida && window.pauseQasida();", null)
                        webView.onPause()
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    runCatching { webView.onResume() }
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (!isRendererDead) {
                isRendererDead = true
                runCatching {
                    webView.stopLoading()
                    webView.removeJavascriptInterface("AndroidBridge")
                    webView.loadUrl("about:blank")
                    (webView.parent as? ViewGroup)?.removeView(webView)
                    webView.destroy()
                }
            }
        }
    }

    if (!isRendererDead) {
        AndroidView(
            factory = { webView },
            modifier = modifier
        )
    }

    val fsView = fullscreenView
    if (fsView != null) {
        BackHandler {
            fullscreenCallback?.onCustomViewHidden()
            fullscreenView = null
            fullscreenCallback = null
        }
        Dialog(
            onDismissRequest = {
                fullscreenCallback?.onCustomViewHidden()
                fullscreenView = null
                fullscreenCallback = null
            },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                AndroidView(
                    factory = { ctx ->
                        FrameLayout(ctx).apply {
                            (fsView.parent as? ViewGroup)?.removeView(fsView)
                            addView(
                                fsView,
                                FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            )
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
fun ExpandedQasidaPlayerOverlay(
    isExpanded: Boolean,
    state: QasidasUiState,
    isFavorite: Boolean,
    webViewSlot: @Composable (Modifier) -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Float) -> Unit,
    onToggleFavorite: (QasidaVideo) -> Unit,
    onToggleRepeatOne: () -> Unit,
    onCollapseToTasbih: () -> Unit,
    onCollapse: () -> Unit,
    onRetryNoCookie: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val video = state.currentQasida ?: return
    val duration = state.durationSec.coerceAtLeast(1f)
    var sliderPos by remember(video.videoId) { mutableStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }

    LaunchedEffect(state.currentPositionSec, isDragging) {
        if (!isDragging) {
            sliderPos = state.currentPositionSec.coerceIn(0f, duration)
        }
    }

    val containerModifier = if (isExpanded) {
        modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xEE050D12), Color(0xF507141B))
                )
            )
            .clickable(enabled = false) {}
            .padding(horizontal = 16.dp, vertical = 12.dp)
    } else {
        modifier
            .size(4.dp)
            .alpha(0.01f)
    }

    Box(
        modifier = containerModifier,
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassCard(
            goldAccent = true,
            contentPadding = if (isExpanded) PaddingValues(16.dp) else PaddingValues(0.dp),
            modifier = if (isExpanded) {
                Modifier
                    .fillMaxWidth()
                    .testTag("qasida_expanded_player_card")
            } else {
                Modifier.size(4.dp)
            }
        ) {
            Column(
                modifier = if (isExpanded) Modifier.fillMaxWidth() else Modifier.size(4.dp),
                verticalArrangement = if (isExpanded) Arrangement.spacedBy(12.dp) else Arrangement.Top
            ) {
                if (isExpanded) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LiquidGlassCircleButton(
                            onClick = onCollapse,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ExpandMore,
                                contentDescription = "تصغير المشغل",
                                tint = TextPrimaryLight
                            )
                        }

                        Text(
                            text = "مشغل القناة الرسمية • باسم الكربلائي",
                            style = MaterialTheme.typography.labelLarge,
                            color = ShrineGoldBright
                        )

                        LiquidGlassCircleButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "إغلاق المشغل",
                                tint = TextSecondaryLight
                            )
                        }
                    }
                }

                // 16:9 Live In-App Video Player Frame (keeps non-zero 4.dp surface when collapsed)
                Box(
                    modifier = if (isExpanded) {
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(SanctuaryDeep)
                    } else {
                        Modifier.size(4.dp)
                    },
                    contentAlignment = Alignment.Center
                ) {
                    webViewSlot(Modifier.fillMaxSize())

                    if (isExpanded && state.isBuffering && state.playerError == null) {
                        CircularProgressIndicator(
                            color = FerozaBright,
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    val err = if (isExpanded) state.playerError else null
                    if (err != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xCC061015))
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = DangerRose
                                )
                                LiquidGlassPill(
                                    selected = true,
                                    accentColor = FerozaPrimary,
                                    onClick = onRetryNoCookie
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Refresh,
                                            contentDescription = null,
                                            tint = FerozaBright,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "إعادة التشغيل بالوضع البديل",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = TextPrimaryLight
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (isExpanded) {
                    // Title & Favorite button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = video.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimaryLight,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = video.subtitle.ifBlank { "الرادود الحاج باسم الكربلائي" },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondaryLight,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { onToggleFavorite(video) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = "إضافة للمفضلة",
                                tint = if (isFavorite) DangerRose else TextSecondaryLight
                            )
                        }
                    }

                    // Seekbar + timestamps
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Slider(
                            value = sliderPos.coerceIn(0f, duration),
                            onValueChange = {
                                isDragging = true
                                sliderPos = it
                            },
                            onValueChangeFinished = {
                                isDragging = false
                                onSeek(sliderPos)
                            },
                            valueRange = 0f..duration,
                            colors = SliderDefaults.colors(
                                thumbColor = ShrineGoldBright,
                                activeTrackColor = FerozaPrimary,
                                inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                            )
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = formatDurationSec(sliderPos),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMutedLight
                            )
                            Text(
                                text = formatDurationSec(state.durationSec),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMutedLight
                            )
                        }
                    }

                    // Transport Controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onToggleRepeatOne,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.RepeatOne,
                                contentDescription = "تكرار القصيدة",
                                tint = if (state.repeatOne) ShrineGoldBright else TextMutedLight
                            )
                        }

                        LiquidGlassCircleButton(
                            onClick = onPrevious,
                            modifier = Modifier.size(50.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SkipPrevious,
                                contentDescription = "القصيدة السابقة",
                                tint = TextPrimaryLight
                            )
                        }

                        LiquidGlassCircleButton(
                            onClick = onTogglePlayPause,
                            accentColor = ShrineGoldBright,
                            containerColor = FerozaPrimary.copy(alpha = 0.34f),
                            modifier = Modifier
                                .size(62.dp)
                                .testTag("player_play_pause_button")
                        ) {
                            Icon(
                                imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (state.isPlaying) "إيقاف مؤقت" else "تشغيل",
                                tint = TextPrimaryLight,
                                modifier = Modifier.size(32.dp)
                            )
                        }

                        LiquidGlassCircleButton(
                            onClick = onNext,
                            modifier = Modifier.size(50.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SkipNext,
                                contentDescription = "القصيدة التالية",
                                tint = TextPrimaryLight
                            )
                        }

                        Spacer(modifier = Modifier.size(48.dp))
                    }

                    // Spiritual Tasbih Companion Action
                    LiquidGlassPill(
                        selected = true,
                        accentColor = FerozaPrimary,
                        onClick = onCollapseToTasbih,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("listen_and_tasbih_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.TouchApp,
                                contentDescription = null,
                                tint = FerozaBright,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "التسبيح بالمسبحة مع الاستماع للقصيدة",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimaryLight
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MiniQasidaPlayerBar(
    state: QasidasUiState,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val video = state.currentQasida ?: return
    val progress = if (state.durationSec > 0f) {
        (state.currentPositionSec / state.durationSec).coerceIn(0f, 1f)
    } else 0f

    LiquidGlassCard(
        goldAccent = true,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
        onClick = onExpand,
        modifier = modifier
            .fillMaxWidth()
            .testTag("qasida_mini_player_bar")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = video.thumbnailUrl,
                    contentDescription = video.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimaryLight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (state.isPlaying) "يُعزف الآن • باسم الكربلائي" else "متوقف مؤقتاً • اضغط للتوسيع",
                        style = MaterialTheme.typography.labelSmall,
                        color = ShrineGoldBright,
                        maxLines = 1
                    )
                }

                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (state.isPlaying) "إيقاف مؤقت" else "تشغيل",
                        tint = FerozaBright
                    )
                }
                IconButton(
                    onClick = onNext,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.SkipNext,
                        contentDescription = "التالي",
                        tint = TextPrimaryLight
                    )
                }
                IconButton(
                    onClick = onExpand,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ExpandLess,
                        contentDescription = "توسيع المشغل",
                        tint = ShrineGoldBright
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "إغلاق",
                        tint = TextMutedLight
                    )
                }
            }

            if (state.durationSec > 0f) {
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    color = FerozaPrimary,
                    trackColor = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(CircleShape)
                )
            }
        }
    }
}

private fun formatDurationSec(seconds: Float): String {
    val total = seconds.toInt().coerceAtLeast(0)
    val hrs = total / 3600
    val mins = (total % 3600) / 60
    val secs = total % 60
    return if (hrs > 0) {
        String.format("%d:%02d:%02d", hrs, mins, secs)
    } else {
        String.format("%02d:%02d", mins, secs)
    }
}

private fun buildYouTubeIframeHtml(initialVideoId: String, useNoCookie: Boolean): String {
    val host = if (useNoCookie) "https://www.youtube-nocookie.com" else "https://www.youtube.com"
    return """
<!DOCTYPE html>
<html>
<head>
<meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
<style>
  html, body { margin: 0; padding: 0; width: 100%; height: 100%; background: #061015; overflow: hidden; }
  #player { width: 100%; height: 100%; }
</style>
</head>
<body>
<div id="player"></div>
<script src="https://www.youtube.com/iframe_api"></script>
<script>
  var player = null;
  var pendingVideoId = '$initialVideoId';
  var playerReady = false;
  var progressTimer = null;

  function onYouTubeIframeAPIReady() {
    player = new YT.Player('player', {
      width: '100%',
      height: '100%',
      videoId: pendingVideoId,
      host: '$host',
      playerVars: {
        autoplay: 1,
        playsinline: 1,
        controls: 1,
        rel: 0,
        fs: 1,
        modestbranding: 1,
        enablejsapi: 1,
        hl: 'ar',
        origin: '$host'
      },
      events: {
        onReady: function(event) {
          playerReady = true;
          event.target.playVideo();
          startProgressTimer();
        },
        onStateChange: function(event) {
          if (window.AndroidBridge) {
            window.AndroidBridge.onStateChange(event.data);
          }
        },
        onError: function(event) {
          if (window.AndroidBridge) {
            window.AndroidBridge.onPlayerError(event.data);
          }
        }
      }
    });
  }

  function startProgressTimer() {
    if (progressTimer) clearInterval(progressTimer);
    progressTimer = setInterval(function() {
      if (player && playerReady && player.getCurrentTime && player.getDuration) {
        var cur = player.getCurrentTime() || 0;
        var dur = player.getDuration() || 0;
        if (window.AndroidBridge && dur > 0) {
          window.AndroidBridge.onProgressUpdate(cur, dur);
        }
      }
    }, 800);
  }

  window.loadQasida = function(vid) {
    pendingVideoId = vid;
    if (player && playerReady && player.loadVideoById) {
      player.loadVideoById(vid);
    }
  };
  window.playQasida = function() {
    if (player && playerReady && player.playVideo) player.playVideo();
  };
  window.pauseQasida = function() {
    if (player && playerReady && player.pauseVideo) player.pauseVideo();
  };
  window.seekQasida = function(sec) {
    if (player && playerReady && player.seekTo) player.seekTo(sec, true);
  };
</script>
</body>
</html>
""".trimIndent()
}
