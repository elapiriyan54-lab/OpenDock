package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.net.http.SslError
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PublicOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.SiteCredentials
import com.example.data.StudySiteEntity
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateBorderSubtle
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmGold
import com.example.ui.theme.WarmGoldBorder
import com.example.util.AutoFillHelper
import com.example.util.AutoFillStatus
import com.example.util.InputSanitizer
import com.example.util.UrlValidator

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun InAppBrowserOverlay(
    site: StudySiteEntity,
    credentialsProvider: (StudySiteEntity, String) -> SiteCredentials?,
    onClose: () -> Unit,
    onNoBrowser: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var currentUrl by remember(site.id, site.url) { mutableStateOf(site.url) }
    var pageTitle by remember(site.id, site.name) { mutableStateOf(site.name) }
    var loadProgress by remember(site.id) { mutableIntStateOf(0) }
    var isLoading by remember(site.id) { mutableStateOf(true) }
    var hasLoadError by remember(site.id) { mutableStateOf(false) }
    var autoFillBannerStatus by remember(site.id) { mutableStateOf<AutoFillStatus?>(null) }

    // Track already-injected URLs so we never loop auto-submit on failed logins.
    val injectedUrls = remember(site.id) { mutableSetOf<String>() }
    val webViewRef = remember(site.id) { mutableStateOf<WebView?>(null) }

    val openExternally: () -> Unit = {
        val candidate = currentUrl.takeIf { UrlValidator.isSafeHttpUrl(it) } ?: site.url
        if (!UrlValidator.isSafeHttpUrl(candidate)) {
            onNoBrowser()
        } else {
            runCatching {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(candidate)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }.onFailure {
                onNoBrowser()
            }
        }
    }

    BackHandler(enabled = true) {
        val webView = webViewRef.value
        if (webView != null && webView.canGoBack() && !hasLoadError) {
            webView.goBack()
        } else {
            onClose()
        }
    }

    DisposableEffect(site.id) {
        onDispose {
            runCatching { CookieManager.getInstance().flush() }
            webViewRef.value?.let { wv ->
                wv.stopLoading()
                wv.loadUrl("about:blank")
                wv.clearHistory()
                wv.destroy()
            }
            webViewRef.value = null
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianCanvas)
            .testTag("in_app_browser_overlay")
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = ObsidianSurface,
            border = BorderStroke(1.dp, SlateBorderSubtle)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("viewer_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = TextPrimary
                        )
                    }

                    SiteLogoAvatar(
                        siteName = site.name,
                        logoBase64 = site.logoBase64,
                        size = 34.dp,
                        cornerRadius = 10.dp,
                        useGoldStyle = site.isPinned
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = pageTitle.ifBlank { site.name },
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = UrlValidator.extractDisplayDomain(currentUrl),
                            style = MaterialTheme.typography.bodySmall,
                            color = CyanAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = {
                            hasLoadError = false
                            autoFillBannerStatus = null
                            injectedUrls.clear()
                            webViewRef.value?.reload()
                        },
                        modifier = Modifier.testTag("viewer_reload_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.action_reload),
                            tint = TextPrimary
                        )
                    }

                    IconButton(
                        onClick = openExternally,
                        modifier = Modifier.testTag("viewer_external_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = stringResource(R.string.action_open_external),
                            tint = CyanAccent
                        )
                    }
                }

                if (isLoading && loadProgress in 1..99) {
                    LinearProgressIndicator(
                        progress = { loadProgress / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp),
                        color = ElectricIndigo,
                        trackColor = ObsidianSurfaceHigh
                    )
                } else {
                    Spacer(modifier = Modifier.height(2.5.dp))
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("viewer_webview"),
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        setBackgroundColor(android.graphics.Color.parseColor("#0B0D12"))
                        val cookieManager = CookieManager.getInstance()
                        cookieManager.setAcceptCookie(true)
                        cookieManager.setAcceptThirdPartyCookies(this, false)
                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            allowFileAccess = false
                            allowContentAccess = false
                            @Suppress("DEPRECATION")
                            allowFileAccessFromFileURLs = false
                            @Suppress("DEPRECATION")
                            allowUniversalAccessFromFileURLs = false
                            @Suppress("DEPRECATION")
                            saveFormData = false
                            javaScriptCanOpenWindowsAutomatically = false
                            setSupportMultipleWindows(false)
                            loadWithOverviewMode = true
                            useWideViewPort = true
                            builtInZoomControls = true
                            displayZoomControls = false
                            setSupportZoom(true)
                            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                            cacheMode = WebSettings.LOAD_DEFAULT
                        }

                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                loadProgress = newProgress
                                isLoading = newProgress < 100
                            }

                            override fun onReceivedTitle(view: WebView?, title: String?) {
                                if (!title.isNullOrBlank() && title != "about:blank") {
                                    val safeTitle = InputSanitizer.sanitizeName(title)
                                    if (safeTitle.isNotEmpty()) {
                                        pageTitle = safeTitle
                                    }
                                }
                            }
                        }

                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val targetUri = request?.url ?: return true
                                val scheme = targetUri.scheme?.lowercase() ?: return true
                                return when (scheme) {
                                    "http", "https" -> false
                                    "tel", "mailto" -> {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, targetUri).apply {
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                            )
                                        }
                                        true
                                    }
                                    // Block javascript:, data:, file:, content:, intent:, etc.
                                    else -> true
                                }
                            }

                            override fun onPageStarted(
                                view: WebView?,
                                url: String?,
                                favicon: Bitmap?
                            ) {
                                hasLoadError = false
                                isLoading = true
                                if (UrlValidator.isSafeHttpUrl(url)) {
                                    currentUrl = url!!
                                }
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                isLoading = false
                                loadProgress = 100
                                if (url == null || !UrlValidator.isSafeHttpUrl(url)) return
                                currentUrl = url

                                if (hasLoadError) return
                                // Strictly guard Auto-Fill injection:
                                // 1. Enabled on this website
                                // 2. Exact scheme + host + port origin match (never third-party redirects)
                                // 3. Only attempt once per page URL to prevent submit loops
                                if (!site.autoFillEnabled) return
                                if (!AutoFillHelper.isExactSameOrigin(site.url, url)) return

                                val normalizedKey = url.substringBefore('#')
                                if (!injectedUrls.add(normalizedKey)) return

                                val creds = credentialsProvider(site, url) ?: return
                                val expectedOrigin = AutoFillHelper.extractOrigin(site.url) ?: return
                                val script = AutoFillHelper.buildAutoFillScript(
                                    expectedOrigin = expectedOrigin,
                                    username = creds.username,
                                    password = creds.password,
                                    autoSubmit = site.autoFillAutoSubmit
                                )

                                view?.evaluateJavascript(script) { rawResult ->
                                    val status = AutoFillHelper.parseResult(rawResult)
                                    when (status) {
                                        AutoFillStatus.FILLED,
                                        AutoFillStatus.FILLED_SUBMITTED,
                                        AutoFillStatus.FILLED_CAPTCHA_DETECTED,
                                        AutoFillStatus.ERROR -> {
                                            autoFillBannerStatus = status
                                        }
                                        // Silent when simply browsing an already-logged-in page with no password field.
                                        AutoFillStatus.NO_PASSWORD_FIELD,
                                        AutoFillStatus.ORIGIN_MISMATCH -> Unit
                                    }
                                }
                            }

                            override fun onReceivedSslError(
                                view: WebView?,
                                handler: SslErrorHandler?,
                                error: SslError?
                            ) {
                                // Never bypass TLS certificate errors; cancel and surface external browser fallback.
                                handler?.cancel()
                                hasLoadError = true
                                isLoading = false
                            }

                            override fun onReceivedError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                error: WebResourceError?
                            ) {
                                if (request?.isForMainFrame == true) {
                                    hasLoadError = true
                                    isLoading = false
                                }
                            }

                            override fun onReceivedHttpError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                errorResponse: WebResourceResponse?
                            ) {
                                if (request?.isForMainFrame == true) {
                                    val code = errorResponse?.statusCode ?: 200
                                    if (code == 403 || code >= 500) {
                                        hasLoadError = true
                                        isLoading = false
                                    }
                                }
                            }
                        }

                        loadUrl(site.url)
                        webViewRef.value = this
                    }
                },
                update = { _ -> }
            )

            // Guarded Auto-Fill Status & One-Tap External Browser Fallback Banner
            androidx.compose.animation.AnimatedVisibility(
                visible = !hasLoadError && autoFillBannerStatus != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 14.dp, vertical = 14.dp)
            ) {
                val status = autoFillBannerStatus
                if (status != null) {
                    val isWarning = status == AutoFillStatus.FILLED_CAPTCHA_DETECTED ||
                        status == AutoFillStatus.ERROR
                    val messageRes = when (status) {
                        AutoFillStatus.FILLED -> R.string.autofill_status_filled
                        AutoFillStatus.FILLED_SUBMITTED -> R.string.autofill_status_submitted
                        AutoFillStatus.FILLED_CAPTCHA_DETECTED -> R.string.autofill_status_captcha
                        else -> R.string.autofill_status_fallback
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("autofill_status_banner"),
                        shape = RoundedCornerShape(16.dp),
                        color = ObsidianSurfaceElevated.copy(alpha = 0.96f),
                        border = BorderStroke(
                            1.dp,
                            if (isWarning) WarmGoldBorder.copy(alpha = 0.7f) else SlateBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isWarning) Icons.Rounded.WarningAmber else Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = if (isWarning) WarmGold else EmeraldAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(messageRes),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (isWarning) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = ObsidianSurfaceHigh,
                                    border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(50))
                                        .clickable(onClick = openExternally)
                                        .testTag("autofill_fallback_external_button")
                                ) {
                                    Text(
                                        text = stringResource(R.string.autofill_open_browser_short),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = CyanAccent,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = { autoFillBannerStatus = null },
                                modifier = Modifier.testTag("autofill_banner_dismiss")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.cd_close_modal),
                                    tint = TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = hasLoadError,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ObsidianCanvas)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = ObsidianSurface,
                        border = BorderStroke(1.dp, SlateBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                modifier = Modifier.size(64.dp),
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.errorContainer
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PublicOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }

                            Text(
                                text = stringResource(R.string.viewer_blocked_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = stringResource(R.string.viewer_blocked_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            GradientPillButton(
                                onClick = openExternally,
                                height = 48.dp,
                                contentPadding = PaddingValues(horizontal = 24.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("viewer_error_open_external_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text = stringResource(R.string.action_open_external))
                            }

                            OutlinedButton(
                                onClick = {
                                    hasLoadError = false
                                    isLoading = true
                                    autoFillBannerStatus = null
                                    injectedUrls.clear()
                                    webViewRef.value?.loadUrl(currentUrl.ifBlank { site.url })
                                },
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, SlateBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("viewer_error_retry_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    tint = TextPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.action_retry),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
