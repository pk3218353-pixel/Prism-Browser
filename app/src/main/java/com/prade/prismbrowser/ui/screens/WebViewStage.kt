package com.prade.prismbrowser.ui.screens

import android.view.KeyEvent as AndroidKeyEvent
import android.view.ViewGroup
import android.webkit.WebView
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.prade.prismbrowser.ui.theme.LocalPrismColors
import com.prade.prismbrowser.webview.PrismWebViewManager
import kotlin.math.roundToInt

/**
 * Hosts the active WebView instance and, on Android TV, provides a glowing translucent
 * virtual pointer controlled via the TV remote's D-pad with edge auto-scrolling.
 */
@Composable
fun WebViewStage(
    tabId: String,
    isDesktopMode: Boolean,
    isIncognito: Boolean,
    isTvMode: Boolean,
    tvCursorEnabled: Boolean,
    webViewManager: PrismWebViewManager,
    modifier: Modifier = Modifier,
) {
    val colors = LocalPrismColors.current
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var cursorX by remember(tabId) { mutableFloatStateOf(420f) }
    var cursorY by remember(tabId) { mutableFloatStateOf(260f) }

    val tvKeyModifier = if (isTvMode) {
        Modifier
            .focusable()
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val code = keyEvent.nativeKeyEvent.keyCode
                val step = 36f
                val maxW = (containerSize.width - 28).coerceAtLeast(100).toFloat()
                val maxH = (containerSize.height - 28).coerceAtLeast(100).toFloat()

                if (tvCursorEnabled) {
                    when (code) {
                        AndroidKeyEvent.KEYCODE_DPAD_LEFT -> {
                            cursorX = (cursorX - step).coerceIn(16f, maxW)
                            true
                        }
                        AndroidKeyEvent.KEYCODE_DPAD_RIGHT -> {
                            cursorX = (cursorX + step).coerceIn(16f, maxW)
                            true
                        }
                        AndroidKeyEvent.KEYCODE_DPAD_UP -> {
                            if (cursorY <= containerSize.height * 0.14f) {
                                webViewManager.scrollBy(tabId, 0, -140)
                            }
                            cursorY = (cursorY - step).coerceIn(16f, maxH)
                            true
                        }
                        AndroidKeyEvent.KEYCODE_DPAD_DOWN -> {
                            if (cursorY >= containerSize.height * 0.86f) {
                                webViewManager.scrollBy(tabId, 0, 140)
                            }
                            cursorY = (cursorY + step).coerceIn(16f, maxH)
                            true
                        }
                        AndroidKeyEvent.KEYCODE_DPAD_CENTER,
                        AndroidKeyEvent.KEYCODE_ENTER,
                        -> {
                            webViewManager.dispatchTapAt(tabId, cursorX, cursorY)
                            true
                        }
                        else -> false
                    }
                } else {
                    when (code) {
                        AndroidKeyEvent.KEYCODE_DPAD_UP -> {
                            webViewManager.scrollBy(tabId, 0, -180)
                            true
                        }
                        AndroidKeyEvent.KEYCODE_DPAD_DOWN -> {
                            webViewManager.scrollBy(tabId, 0, 180)
                            true
                        }
                        else -> false
                    }
                }
            }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { size ->
                if (containerSize == IntSize.Zero && size.width > 0 && size.height > 0) {
                    cursorX = size.width / 2f
                    cursorY = size.height / 2f
                }
                containerSize = size
            }
            .then(tvKeyModifier),
    ) {
        AndroidView(
            factory = { ctx ->
                FrameLayout(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                }
            },
            update = { host ->
                val activeWebView: WebView = webViewManager.getOrCreateWebView(
                    tabId = tabId,
                    isDesktopMode = isDesktopMode,
                    isIncognito = isIncognito,
                )
                val currentChild = if (host.childCount > 0) host.getChildAt(0) else null
                if (currentChild !== activeWebView) {
                    host.removeAllViews()
                    (activeWebView.parent as? ViewGroup)?.removeView(activeWebView)
                    host.addView(activeWebView)
                }
            },
            modifier = Modifier.fillMaxSize(),
        )

        if (isTvMode && tvCursorEnabled && containerSize.width > 0) {
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (cursorX - 14f).roundToInt(),
                            (cursorY - 14f).roundToInt(),
                        )
                    }
                    .size(28.dp)
                    .shadow(8.dp, CircleShape)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                colors.accent.copy(alpha = 0.65f),
                                colors.accentSecondary.copy(alpha = 0.25f),
                            ),
                        ),
                    )
                    .border(2.dp, Color.White.copy(alpha = 0.92f), CircleShape),
            )
        }
    }
}
