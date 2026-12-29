package com.prade.prismbrowser

import android.app.Application
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class PrismApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    var isExtractorReady: Boolean = false
        private set

    @Volatile
    var extractorInitError: String? = null
        private set

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            runCatching {
                YoutubeDL.getInstance().init(this@PrismApplication)
                FFmpeg.getInstance().init(this@PrismApplication)
            }.onSuccess {
                isExtractorReady = true
                extractorInitError = null
                // Keep yt-dlp patched in background so YouTube/social extractors stay current
                runCatching {
                    YoutubeDL.getInstance().updateYoutubeDL(
                        this@PrismApplication,
                        YoutubeDL.UpdateChannel._STABLE,
                    )
                }
            }.onFailure { err ->
                android.util.Log.e("PrismApplication", "Extractor init failed", err)
                val causeMsg = err.cause?.let { "${it.javaClass.simpleName}: ${it.message}" }
                extractorInitError = causeMsg ?: err.message ?: err.javaClass.simpleName
            }
        }
    }
}
