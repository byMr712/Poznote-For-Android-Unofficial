package com.poznote.mobile.ui

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import androidx.compose.ui.graphics.toArgb
import android.net.Uri
import android.util.Log
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.MimeTypeMap
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.ValueCallback
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.AlertDialog
import com.poznote.mobile.ui.components.AppPrimaryButton as Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.poznote.mobile.i18n.Text
import com.poznote.mobile.ui.components.AppTextButton as TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.poznote.mobile.AppUiState
import com.poznote.mobile.AppViewModel
import com.poznote.mobile.i18n.I18n
import com.poznote.mobile.ui.theme.LocalPoznotePalette
import org.json.JSONObject
import java.io.File
import java.util.UUID

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ExcalidrawScreen(state: AppUiState, vm: AppViewModel) {
    val session = state.excalidraw ?: return
    val palette = LocalPoznotePalette.current
    val context = LocalContext.current

    var webView by remember { mutableStateOf<WebView?>(null) }
    var dirty by remember { mutableStateOf(false) }
    var ready by remember { mutableStateOf(false) }
    var showExit by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }
    var fileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }

    val langCode = excalidrawLanguage(state.language)
    val editorTheme = state.activeTheme.name.lowercase()
    val editorBackground = "#%06X".format(0xFFFFFF and palette.background.toArgb())
    val touchHint = I18n.translate("Рамка — выделение, «рука» — холст, два пальца — масштаб")
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        val picked = uris.map { uri -> copyForExcalidraw(context, uri) ?: uri }.toTypedArray()
        fileCallback?.onReceiveValue(picked.takeIf { it.isNotEmpty() })
        fileCallback = null
    }

    val saving = state.excalidrawSaving
    val error = state.excalidrawError ?: localError

    fun requestSave() {
        if (saving) return
        webView?.evaluateJavascript("window.requestSave()", null)
    }

    fun closeEditor() {
        vm.closeExcalidraw()
    }

    BackHandler {
        if (saving) return@BackHandler
        if (dirty) showExit = true else closeEditor()
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.background)
            .appSafeDrawingPadding(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = {
                if (saving) return@IconButton
                if (dirty) showExit = true else closeEditor()
            }) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = I18n.translate("Назад"), tint = palette.text)
            }
            Icon(Icons.Outlined.Draw, contentDescription = null, tint = palette.accent, modifier = Modifier.size(21.dp))
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text("Схема Excalidraw", style = MaterialTheme.typography.titleMedium, color = palette.text)
                Text(
                    if (dirty) "Есть несохранённые изменения" else "Редактирование схемы",
                    color = if (dirty) palette.warning else palette.textMuted,
                    fontSize = 10.sp,
                )
            }
            if (saving) {
                CircularProgressIndicator(
                    color = palette.accent,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
            }
            Button(
                onClick = { requestSave() },
                enabled = !saving && ready,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent,
                ),
                shape = RoundedCornerShape(8.dp),
            ) {
                Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(5.dp))
                Text("Сохранить", fontSize = 12.sp)
            }
        }

        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            factory = { ctx ->
                WebView(ctx).apply {
                    setBackgroundColor(palette.background.toArgb())
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        allowFileAccess = true
                        allowContentAccess = true
                        @Suppress("DEPRECATION")
                        allowFileAccessFromFileURLs = true
                        @Suppress("DEPRECATION")
                        allowUniversalAccessFromFileURLs = true
                        mediaPlaybackRequiresUserGesture = false
                        mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                        textZoom = 100
                        builtInZoomControls = false
                        displayZoomControls = false
                    }
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            val web = view ?: return
                            web.evaluateJavascript(
                                "window.startEditor(${JSONObject.quote(session.json)}, ${JSONObject.quote(editorTheme)}, ${JSONObject.quote(langCode)}, ${JSONObject.quote(editorBackground)}, ${JSONObject.quote(touchHint)})",
                                null,
                            )
                        }

                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?,
                        ): Boolean {
                            val url = request?.url?.toString().orEmpty()
                            if (url.startsWith("http://") || url.startsWith("https://")) {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                }
                                return true
                            }
                            return false
                        }
                    }
                    webChromeClient = object : WebChromeClient() {
                        override fun onShowFileChooser(
                            webView: WebView?,
                            filePathCallback: ValueCallback<Array<Uri>>?,
                            fileChooserParams: FileChooserParams?,
                        ): Boolean {
                            fileCallback?.onReceiveValue(null)
                            fileCallback = filePathCallback
                            val types = fileChooserParams?.acceptTypes.orEmpty()
                                .flatMap { it.split(',') }
                                .map { it.trim() }
                                .filter { it.contains('/') }
                                .toTypedArray()
                            return try {
                                filePicker.launch(types.takeIf { it.isNotEmpty() } ?: arrayOf("image/*"))
                                true
                            } catch (e: Exception) {
                                fileCallback?.onReceiveValue(null)
                                fileCallback = null
                                false
                            }
                        }

                        override fun onConsoleMessage(message: ConsoleMessage): Boolean {
                            Log.d(
                                "ExcalidrawWeb",
                                "${message.message()} @${message.sourceId()}:${message.lineNumber()}",
                            )
                            return true
                        }
                    }
                    addJavascriptInterface(object {
                        @JavascriptInterface
                        fun ready() {
                            post {
                                ready = true
                                dirty = false
                            }
                        }

                        @JavascriptInterface
                        fun setDirty(value: Boolean) {
                            post { dirty = value }
                        }

                        @JavascriptInterface
                        fun save(json: String, svg: String) {
                            post {
                                ready = true
                                vm.saveExcalidraw(json, svg)
                            }
                        }

                        @JavascriptInterface
                        fun error(message: String) {
                            post { localError = message }
                        }
                    }, "Android")
                    loadUrl("file:///android_asset/excalidraw/editor.html?theme=${Uri.encode(editorTheme)}&bg=${Uri.encode(editorBackground)}&lang=${I18n.currentLanguage}&v=19")
                    webView = this
                }
            },
            update = { view -> webView = view },
        )
    }

    LaunchedEffect(editorTheme, editorBackground, webView) {
        webView?.evaluateJavascript(
            "window.applyEditorTheme && window.applyEditorTheme(${JSONObject.quote(editorTheme)}, ${JSONObject.quote(editorBackground)})",
            null,
        )
    }

    val activeWebView = webView
    DisposableEffect(activeWebView) {
        onDispose {
            fileCallback?.onReceiveValue(null)
            fileCallback = null
            activeWebView?.stopLoading()
        }
    }

    if (showExit) {
        AlertDialog(
            onDismissRequest = { showExit = false },
            title = { Text("Сохранить схему?") },
            text = { Text("В схеме есть изменения. Сохранить их перед выходом?") },
            confirmButton = {
                TextButton(onClick = {
                    showExit = false
                    requestSave()
                }) { Text("Сохранить") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        showExit = false
                        closeEditor()
                    }) { Text("Выйти без сохранения", color = palette.danger) }
                    TextButton(onClick = { showExit = false }) { Text("Отмена") }
                }
            },
        )
    }

    if (error != null) {
        AlertDialog(
            onDismissRequest = {
                localError = null
                vm.clearExcalidrawError()
            },
            title = { Text("Не удалось сохранить схему") },
            text = { Text(error) },
            confirmButton = {
                TextButton(onClick = {
                    localError = null
                    vm.clearExcalidrawError()
                    requestSave()
                }) { Text("Повторить") }
            },
            dismissButton = {
                TextButton(onClick = {
                    localError = null
                    vm.clearExcalidrawError()
                }) { Text("Закрыть") }
            },
        )
    }
}

private fun excalidrawLanguage(language: String): String = when (language.lowercase()) {
    "ru" -> "ru-RU"
    "fr" -> "fr-FR"
    "de", "de-ch" -> "de-DE"
    "es" -> "es-ES"
    "pt" -> "pt-PT"
    "ca" -> "ca-ES"
    "nl" -> "nl-NL"
    "ja" -> "ja-JP"
    "ko" -> "ko-KR"
    "zh-cn" -> "zh-CN"
    else -> "en"
}

/**
 * Excalidraw's file input receives the URI from the WebView. Chromium cannot
 * always reopen a SAF content:// URI inside the page, so hand it a private
 * cache copy instead; the picked image is embedded into the diagram on save.
 */
private fun copyForExcalidraw(context: Context, uri: Uri): Uri? = runCatching {
    val mime = context.contentResolver.getType(uri) ?: "image/png"
    val extension = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime) ?: "png"
    val directory = File(context.cacheDir, "excalidraw-pick").apply { mkdirs() }
    val file = File(directory, "picked-${UUID.randomUUID()}.$extension")
    context.contentResolver.openInputStream(uri)?.use { input ->
        file.outputStream().use { output -> input.copyTo(output) }
    } ?: return@runCatching null
    file.takeIf { it.length() > 0L }?.let { Uri.fromFile(it) }
}.getOrNull()
