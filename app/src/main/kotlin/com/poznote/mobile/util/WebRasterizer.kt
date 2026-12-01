package com.poznote.mobile.util

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.coroutines.resume
import kotlin.math.ceil
import kotlin.math.min

/** Rasterizes local HTML with the Chromium engine used by the note preview. */
object WebRasterizer {
    @SuppressLint("SetJavaScriptEnabled")
    suspend fun render(
        context: Context,
        html: String,
        width: Int,
        height: Int,
        backgroundColor: Int,
        target: File,
        autoSize: Boolean = false,
        maxHeight: Int = height,
        beforeCapture: String? = null,
    ): File? = withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { continuation ->
            var finished = false
            val viewHeight = if (autoSize) maxHeight else height
            val web = WebView(context)

            fun cleanup() {
                runCatching {
                    (web.parent as? ViewGroup)?.removeView(web)
                    web.stopLoading()
                    web.destroy()
                }
            }

            fun capture(captureWidth: Int, captureHeight: Int) {
                if (finished) return
                finished = true
                val result = runCatching {
                    val bitmap = Bitmap.createBitmap(captureWidth, captureHeight, Bitmap.Config.ARGB_8888)
                    try {
                        val canvas = Canvas(bitmap)
                        canvas.drawColor(backgroundColor)
                        web.draw(canvas)
                        target.parentFile?.mkdirs()
                        FileOutputStream(target).use { output ->
                            bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
                        }
                        target
                    } finally {
                        bitmap.recycle()
                    }
                }.getOrNull()
                cleanup()
                if (continuation.isActive) continuation.resume(result)
            }

            fun measureAndCapture() {
                if (finished) return
                if (!autoSize) {
                    capture(width, height)
                    return
                }
                web.evaluateJavascript(
                    "(function(){var t=document.querySelector('table');" +
                        "if(!t)return '0,0';" +
                        "var r=t.getBoundingClientRect(),s=getComputedStyle(document.body);" +
                        "var px=(parseFloat(s.paddingLeft)||0)+(parseFloat(s.paddingRight)||0);" +
                        "var py=(parseFloat(s.paddingTop)||0)+(parseFloat(s.paddingBottom)||0);" +
                        "return Math.ceil(r.width+px+2)+','+Math.ceil(r.height+py+2);})()",
                ) { value ->
                    if (finished) return@evaluateJavascript
                    val clean = value.trim('"')
                    val parts = clean.split(',')
                    val cssWidth = parts.getOrNull(0)?.toFloatOrNull() ?: 0f
                    val cssHeight = parts.getOrNull(1)?.toFloatOrNull() ?: 0f
                    val density = context.resources.displayMetrics.density
                    val physicalWidth = if (cssWidth > 0f) {
                        ceil(cssWidth * density).toInt().coerceAtLeast(1)
                    } else {
                        width
                    }
                    val physicalHeight = if (cssHeight > 0f) {
                        ceil(cssHeight * density).toInt().coerceAtLeast(1)
                    } else {
                        viewHeight
                    }
                    capture(
                        min(physicalWidth, width).coerceAtLeast(1),
                        min(physicalHeight, maxHeight).coerceAtLeast(1),
                    )
                }
            }

            fun prepareAndCapture() {
                if (finished) return
                if (beforeCapture != null) {
                    web.evaluateJavascript(beforeCapture) { measureAndCapture() }
                } else {
                    measureAndCapture()
                }
            }

            web.setBackgroundColor(backgroundColor)
            web.settings.javaScriptEnabled = true
            web.settings.textZoom = 100
            web.settings.useWideViewPort = false
            web.settings.loadWithOverviewMode = false
            web.settings.builtInZoomControls = false
            web.settings.displayZoomControls = false
            web.isVerticalScrollBarEnabled = false
            web.isHorizontalScrollBarEnabled = false
            web.setLayerType(View.LAYER_TYPE_SOFTWARE, null)
            web.isClickable = false
            web.isFocusable = false
            web.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            web.addJavascriptInterface(
                object {
                    @JavascriptInterface
                    fun ready() {
                        web.post { prepareAndCapture() }
                    }
                },
                "PoznoteRaster",
            )

            val host = context.findActivity()?.window?.decorView as? ViewGroup
            if (host != null) {
                web.alpha = 0f
                host.addView(web, 0, ViewGroup.LayoutParams(width, viewHeight))
            }
            web.measure(
                View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(viewHeight, View.MeasureSpec.EXACTLY),
            )
            web.layout(0, 0, width, viewHeight)

            web.webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView, url: String) {
                    view.postDelayed({ prepareAndCapture() }, 3000)
                }
            }
            web.loadDataWithBaseURL(null, html + READY_SCRIPT, "text/html", "UTF-8", null)

            continuation.invokeOnCancellation {
                cleanup()
            }
        }
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

    private const val READY_SCRIPT = """
        <script>
          (function () {
            var sent = false;
            function done() {
              if (sent) return;
              sent = true;
              try { PoznoteRaster.ready(); } catch (e) {}
            }
            if (document.fonts && document.fonts.ready) {
              document.fonts.ready.then(function () { setTimeout(done, 120); });
            }
            setTimeout(done, 2500);
          })();
        </script>
    """
}
