package com.prade.prismbrowser.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Merge
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.VpnLock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.prade.prismbrowser.media.MediaDownloader
import com.prade.prismbrowser.media.MediaSniffer
import com.prade.prismbrowser.model.DetectedMedia
import com.prade.prismbrowser.model.DohProvider
import com.prade.prismbrowser.model.GlassIntensity
import com.prade.prismbrowser.model.MediaKind
import com.prade.prismbrowser.model.MediaVariant
import com.prade.prismbrowser.model.TabWorkspace
import com.prade.prismbrowser.model.ThemeMode
import com.prade.prismbrowser.model.ThemePalette
import com.prade.prismbrowser.model.TrackRole
import com.prade.prismbrowser.model.VpnConnectionState
import com.prade.prismbrowser.model.VpnMode
import com.prade.prismbrowser.privacy.SearchEngine
import com.prade.prismbrowser.ui.components.GlassIconButton
import com.prade.prismbrowser.ui.components.GlassPillBadge
import com.prade.prismbrowser.ui.components.GlassSurface
import com.prade.prismbrowser.ui.components.rememberThumbnailBitmap
import com.prade.prismbrowser.ui.theme.LocalPrismColors
import com.prade.prismbrowser.viewmodel.ActiveSheet
import com.prade.prismbrowser.viewmodel.BrowserUiState
import com.prade.prismbrowser.viewmodel.BrowserViewModel

@Composable
fun GlassModalHost(
    state: BrowserUiState,
    viewModel: BrowserViewModel,
) {
    if (state.activeSheet == ActiveSheet.NONE) return
    val colors = LocalPrismColors.current

    Box(
        contentAlignment = if (state.isTvMode) Alignment.Center else Alignment.BottomCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (colors.isDark) 0.56f else 0.34f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = viewModel::closeSheet,
            ),
    ) {
        GlassSurface(
            elevated = true,
            shape = if (state.isTvMode) {
                RoundedCornerShape(28.dp)
            } else {
                RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            },
            modifier = Modifier
                .fillMaxWidth(if (state.isTvMode) 0.76f else 1f)
                .fillMaxHeight(if (state.isTvMode) 0.88f else 0.85f)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
        ) {
            when (state.activeSheet) {
                ActiveSheet.TABS -> TabsOverlayContent(state, viewModel)
                ActiveSheet.PRIVACY_DASHBOARD -> PrivacyDashboardContent(state, viewModel)
                ActiveSheet.MEDIA_SNIFFER -> MediaSnifferContent(state, viewModel)
                ActiveSheet.VPN -> VpnOverlayContent(state, viewModel)
                ActiveSheet.BOOKMARKS_HISTORY -> LibraryOverlayContent(state, viewModel)
                ActiveSheet.DOWNLOADS -> DownloadsOverlayContent(state, viewModel)
                ActiveSheet.SETTINGS -> SettingsOverlayContent(state, viewModel)
                ActiveSheet.NONE -> Unit
            }
        }
    }
}

@Composable
private fun SheetHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClose: () -> Unit,
) {
    val colors = LocalPrismColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            trailing()
            Spacer(modifier = Modifier.width(8.dp))
        }
        GlassIconButton(
            icon = Icons.Rounded.Close,
            contentDescription = "Close",
            onClick = onClose,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MediaSnifferContent(
    state: BrowserUiState,
    viewModel: BrowserViewModel,
) {
    val colors = LocalPrismColors.current
    val activeTab = state.activeTab
    val mediaList = activeTab.detectedMedia
    val videoOnlyTracks = mediaList.filter { it.trackRole == TrackRole.VIDEO_ONLY }
    val audioTracks = mediaList.filter { it.trackRole == TrackRole.AUDIO }

    Column(modifier = Modifier.fillMaxSize()) {
        SheetHeader(
            title = "Media Extractor & Sniffer",
            subtitle = activeTab.title.ifBlank { "yt-dlp + FFmpeg muxer & WebView sniffer" },
            trailing = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GlassIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "Rescan & Extract",
                        size = 38.dp,
                        onClick = viewModel::rescanCurrentTabMedia,
                    )
                    if (mediaList.isNotEmpty()) {
                        GlassIconButton(
                            icon = Icons.Rounded.DeleteSweep,
                            contentDescription = "Clear detected list",
                            tint = colors.fireCoral,
                            size = 38.dp,
                            onClick = viewModel::clearCurrentTabMedia,
                        )
                    }
                }
            },
            onClose = viewModel::closeSheet,
        )

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
        ) {
            // Save Location Bar (defaults to Downloads/PrismBrowser + SAF Choose Folder)
            item {
                GlassSurface(
                    shape = RoundedCornerShape(16.dp),
                    accentTint = colors.shieldGreen,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Save to: ${state.downloadFolderLabel}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.textPrimary,
                                )
                                if (state.ytDlpVersion.isNotBlank()) {
                                    Text(
                                        text = "yt-dlp ${state.ytDlpVersion}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.textSecondary,
                                    )
                                }
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            GlassPillBadge(
                                text = "Choose Folder",
                                icon = Icons.Rounded.Download,
                                tint = colors.accent,
                                onClick = viewModel::requestChooseDownloadFolder,
                            )
                            if (state.downloadFolderUri.isNotBlank()) {
                                GlassPillBadge(
                                    text = "Use Downloads/PrismBrowser",
                                    tint = colors.shieldGreen,
                                    onClick = viewModel::resetDownloadFolderToDefault,
                                )
                            }
                            GlassPillBadge(
                                text = "Downloads (${state.downloads.size})",
                                icon = Icons.Rounded.Download,
                                tint = colors.accentSecondary,
                                onClick = { viewModel.openSheet(ActiveSheet.DOWNLOADS) },
                            )
                        }
                    }
                }
            }

            // Section 1: Reliable yt-dlp + FFmpeg Extractor
            item {
                GlassSurface(
                    shape = RoundedCornerShape(20.dp),
                    accentTint = colors.accent,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(14.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = colors.accent,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Smart Page Extractor (yt-dlp + FFmpeg)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                )
                                Text(
                                    text = "Extracts & merges HD video + audio from YouTube, social sites, HLS & DASH",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textSecondary,
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            GlassPillBadge(
                                text = if (state.isExtractingMedia) "Analyzing…" else "Analyze Page",
                                icon = Icons.Rounded.Movie,
                                tint = colors.accent,
                                onClick = viewModel::extractCurrentPageMedia,
                            )
                            GlassPillBadge(
                                text = if (state.isUpdatingExtractor) "Updating…" else "Update yt-dlp",
                                icon = Icons.Rounded.SystemUpdate,
                                tint = colors.accentSecondary,
                                onClick = viewModel::updateVideoExtractor,
                            )
                        }

                        if (state.isExtractingMedia) {
                            LinearProgressIndicator(
                                color = colors.accent,
                                trackColor = Color.Transparent,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        state.extractorDownloadProgress?.let { pct ->
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = "Downloading & muxing with FFmpeg: ${(pct * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.shieldGreen,
                                        modifier = Modifier.weight(1f),
                                    )
                                    GlassPillBadge(
                                        text = "Cancel Download",
                                        icon = Icons.Rounded.Close,
                                        tint = colors.fireCoral,
                                        onClick = viewModel::cancelExtractorDownload,
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { pct.coerceIn(0.02f, 1f) },
                                    color = colors.shieldGreen,
                                    trackColor = Color.Transparent,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }

                        state.extractorError?.let { err ->
                            GlassSurface(
                                shape = RoundedCornerShape(14.dp),
                                accentTint = colors.fireCoral,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(10.dp),
                                ) {
                                    Text(
                                        text = err,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.fireCoral,
                                    )
                                    GlassPillBadge(
                                        text = "Update yt-dlp & Retry",
                                        icon = Icons.Rounded.SystemUpdate,
                                        tint = colors.accent,
                                        onClick = {
                                            viewModel.updateVideoExtractor()
                                            viewModel.extractCurrentPageMedia()
                                        },
                                    )
                                }
                            }
                        }

                        state.extractedMedia?.let { extracted ->
                            Text(
                                text = extracted.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (extracted.uploader.isNotBlank() || extracted.durationSec > 0) {
                                Text(
                                    text = listOfNotNull(
                                        extracted.uploader.takeIf { it.isNotBlank() },
                                        extracted.durationSec.takeIf { it > 0 }?.let { formatDuration(it) },
                                    ).joinToString(" • "),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textSecondary,
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Select Version (${extracted.options.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textSecondary,
                                )
                                extracted.options.forEach { opt ->
                                    val sizeLabel = MediaSniffer.formatExpectedSize(
                                        bytes = opt.fileSizeBytes,
                                        approximate = opt.isApproximateSize,
                                    )
                                    val rowTint = if (opt.isAudioOnly) colors.accentSecondary else colors.shieldGreen
                                    GlassSurface(
                                        shape = RoundedCornerShape(14.dp),
                                        accentTint = rowTint,
                                        onClick = { viewModel.downloadExtractedOption(opt) },
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                        ) {
                                            Icon(
                                                imageVector = if (opt.isAudioOnly) Icons.Rounded.Audiotrack else Icons.Rounded.Download,
                                                contentDescription = null,
                                                tint = rowTint,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = opt.label,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = colors.textPrimary,
                                                )
                                                Text(
                                                    text = opt.detail.ifBlank { opt.extension.uppercase() },
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = colors.textSecondary,
                                                )
                                            }
                                            GlassPillBadge(
                                                text = sizeLabel.ifBlank { "Est. Auto" },
                                                tint = if (sizeLabel.isNotBlank()) rowTint else colors.textSecondary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Section 2: WebView Sniffed Streams
            item {
                Text(
                    text = "Live WebView Sniffed Streams (${mediaList.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            if (videoOnlyTracks.isNotEmpty() && audioTracks.isNotEmpty()) {
                val bestVideo = videoOnlyTracks.maxByOrNull { it.sizeBytes ?: 0L } ?: videoOnlyTracks.first()
                val bestAudio = audioTracks.maxByOrNull { it.sizeBytes ?: 0L } ?: audioTracks.first()
                item {
                    GlassSurface(
                        shape = RoundedCornerShape(18.dp),
                        accentTint = colors.shieldGreen,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(14.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Merge,
                                    contentDescription = null,
                                    tint = colors.shieldGreen,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Separate Video + Audio Streams Sniffed",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textPrimary,
                                    )
                                    Text(
                                        text = "Use Smart Page Extractor above for auto-merged MP4, or save raw tracks below.",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.textSecondary,
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                GlassPillBadge(
                                    text = "Raw Video (${bestVideo.quality.ifBlank { bestVideo.formatLabel }})",
                                    icon = Icons.Rounded.Download,
                                    tint = colors.shieldGreen,
                                    onClick = { viewModel.downloadSniffedMedia(bestVideo) },
                                )
                                GlassPillBadge(
                                    text = "Raw Audio (${bestAudio.quality.ifBlank { bestAudio.formatLabel }})",
                                    icon = Icons.Rounded.Audiotrack,
                                    tint = colors.accent,
                                    onClick = { viewModel.downloadSniffedMedia(bestAudio) },
                                )
                            }
                        }
                    }
                }
            }

            if (mediaList.isEmpty()) {
                item {
                    GlassSurface(
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "No raw WebView streams detected yet. Play a video or use Smart Page Extractor above.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            } else {
                state.mediaDownloadError?.let { dlErr ->
                    item {
                        GlassSurface(
                            shape = RoundedCornerShape(14.dp),
                            accentTint = colors.fireCoral,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Download error: $dlErr",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.fireCoral,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                }
                items(mediaList, key = { it.id }) { media ->
                    SniffedMediaCard(
                        media = media,
                        isDownloading = media.id in state.downloadingMediaIds,
                        progress = state.downloadingMediaProgress[media.id],
                        onDownload = { viewModel.downloadSniffedMedia(media) },
                        onCancel = { viewModel.cancelMediaDownload(media.id) },
                        onDownloadVariant = { variant -> viewModel.downloadHlsVariant(media, variant) },
                        onSaveAs = { viewModel.requestSaveAsSniffedMedia(media) },
                        onCopy = { viewModel.copyToClipboard("stream URL", media.downloadUrl) },
                    )
                }
            }
            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }
}

private fun formatDuration(totalSec: Int): String {
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) {
        "%d:%02d:%02d".format(h, m, s)
    } else {
        "%d:%02d".format(m, s)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SniffedMediaCard(
    media: DetectedMedia,
    isDownloading: Boolean,
    progress: Float?,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onDownloadVariant: (MediaVariant) -> Unit,
    onSaveAs: () -> Unit,
    onCopy: () -> Unit,
) {
    val colors = LocalPrismColors.current
    val isEstimatedHls = media.kind == MediaKind.HLS && media.variants.isNotEmpty()
    val sizeText = MediaSniffer.formatExpectedSize(media.sizeBytes, approximate = isEstimatedHls)
    val kindColor = when (media.kind) {
        MediaKind.VIDEO -> colors.accent
        MediaKind.AUDIO -> colors.accentSecondary
        MediaKind.HLS -> colors.shieldGreen
        MediaKind.DASH -> colors.fireCoral
    }

    GlassSurface(
        shape = RoundedCornerShape(18.dp),
        accentTint = kindColor,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = if (media.kind == MediaKind.AUDIO) Icons.Rounded.Audiotrack else Icons.Rounded.Movie,
                    contentDescription = null,
                    tint = kindColor,
                    modifier = Modifier.size(20.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = media.title.ifBlank { media.formatLabel + " Stream" },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = media.downloadUrl,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                GlassPillBadge(text = media.formatLabel, tint = kindColor)
                if (media.quality.isNotBlank()) {
                    GlassPillBadge(text = media.quality, tint = colors.shieldGreen)
                }
                GlassPillBadge(text = media.trackRole.label, tint = colors.textSecondary)
                if (sizeText.isNotBlank()) {
                    GlassPillBadge(text = sizeText, tint = colors.accentSecondary)
                }
                if (media.durationSec > 0) {
                    GlassPillBadge(text = formatDuration(media.durationSec), tint = colors.textSecondary)
                }
                GlassPillBadge(text = media.source.uppercase(), tint = colors.textSecondary)
            }

            if (isDownloading) {
                LinearProgressIndicator(
                    progress = { (progress ?: 0.05f).coerceIn(0.02f, 1f) },
                    color = colors.shieldGreen,
                    trackColor = Color.Transparent,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (media.variants.isNotEmpty() && !isDownloading) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Versions (${media.variants.size})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textSecondary,
                    )
                    media.variants.forEach { variant ->
                        val vSize = MediaSniffer.formatExpectedSize(
                            variant.estimatedSizeBytes,
                            approximate = true,
                        )
                        val bwLabel = if (variant.bandwidthBps > 0L) {
                            "${(variant.bandwidthBps / 1000L)} kbps"
                        } else {
                            ""
                        }
                        val metaText = listOfNotNull(
                            vSize.takeIf { it.isNotBlank() },
                            bwLabel.takeIf { it.isNotBlank() },
                        ).joinToString(" • ")
                        GlassSurface(
                            shape = RoundedCornerShape(12.dp),
                            accentTint = colors.shieldGreen,
                            onClick = { onDownloadVariant(variant) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = null,
                                        tint = colors.shieldGreen,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = variant.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textPrimary,
                                    )
                                }
                                if (metaText.isNotBlank()) {
                                    GlassPillBadge(
                                        text = metaText,
                                        tint = colors.accentSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (MediaDownloader.isDownloadableDirectly(media)) {
                    if (isDownloading) {
                        val pctText = progress?.let { "${(it * 100).toInt()}%" } ?: "Downloading…"
                        GlassPillBadge(text = pctText, tint = colors.shieldGreen)
                        GlassPillBadge(
                            text = "Cancel",
                            icon = Icons.Rounded.Close,
                            tint = colors.fireCoral,
                            onClick = onCancel,
                        )
                    } else {
                        val dlLabel = when {
                            media.kind == MediaKind.HLS && media.variants.isNotEmpty() -> "Save Best (${media.variants.first().label})"
                            media.kind == MediaKind.HLS -> "Save HLS (.ts)"
                            else -> "Save to Downloads${if (sizeText.isNotBlank()) " ($sizeText)" else ""}"
                        }
                        GlassPillBadge(
                            text = dlLabel,
                            icon = Icons.Rounded.Download,
                            tint = colors.shieldGreen,
                            onClick = onDownload,
                        )
                        if (media.kind != MediaKind.HLS) {
                            GlassPillBadge(
                                text = "Save As…",
                                icon = Icons.Rounded.Download,
                                tint = colors.accentSecondary,
                                onClick = onSaveAs,
                            )
                        }
                    }
                }
                GlassPillBadge(
                    text = "Copy URL",
                    icon = Icons.Rounded.ContentCopy,
                    tint = colors.accent,
                    onClick = onCopy,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VpnOverlayContent(
    state: BrowserUiState,
    viewModel: BrowserViewModel,
) {
    val colors = LocalPrismColors.current
    val vpn = state.vpnStatus
    var profileName by remember { mutableStateOf("") }
    var configText by remember { mutableStateOf("") }
    var showAddForm by remember { mutableStateOf(false) }

    val statusColor = when (vpn.connectionState) {
        VpnConnectionState.CONNECTED -> colors.shieldGreen
        VpnConnectionState.CONNECTING -> colors.accent
        VpnConnectionState.ERROR -> colors.fireCoral
        VpnConnectionState.DISCONNECTED -> colors.textSecondary
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SheetHeader(
            title = "Prism Embedded VPN",
            subtitle = "${vpn.mode.label} • ${vpn.connectionState.label}",
            onClose = viewModel::closeSheet,
        )

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
        ) {
            // Connection Status Banner
            item {
                GlassSurface(
                    shape = RoundedCornerShape(20.dp),
                    accentTint = statusColor,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(16.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = if (vpn.connectionState == VpnConnectionState.CONNECTED) {
                                    Icons.Rounded.VpnLock
                                } else {
                                    Icons.Rounded.VpnKey
                                },
                                contentDescription = null,
                                tint = statusColor,
                                modifier = Modifier.size(28.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (vpn.connectionState == VpnConnectionState.CONNECTED) {
                                        "Connected: ${vpn.activeProfileName}"
                                    } else {
                                        "VPN ${vpn.connectionState.label}"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                )
                                Text(
                                    text = when (vpn.mode) {
                                        VpnMode.TOR_ONION -> vpn.torBootstrapStatus.ifBlank {
                                            "3-hop Tor onion routing • Changes public IP & country"
                                        }
                                        VpnMode.LOCAL_DOH -> "Blocked DNS trackers: ${vpn.blockedDnsQueries} • Same public IP"
                                        VpnMode.WIREGUARD -> "RX ${MediaSniffer.formatBytes(vpn.rxBytes).ifBlank { "0 B" }} • TX ${MediaSniffer.formatBytes(vpn.txBytes).ifBlank { "0 B" }}"
                                        VpnMode.OFF -> "Use Tor Onion VPN (free, changes IP) or your WireGuard server"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textSecondary,
                                )
                            }
                        }

                        // Public IP & Exit Location Verification
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.glassFill.copy(alpha = 0.35f))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                val ipInfo = state.publicIpInfo
                                Text(
                                    text = if (ipInfo != null) {
                                        "Public IP: ${ipInfo.ip}"
                                    } else if (state.isCheckingPublicIp) {
                                        "Checking public IP…"
                                    } else {
                                        "Public IP: Tap Check IP"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.textPrimary,
                                )
                                if (ipInfo != null) {
                                    val meta = listOf(ipInfo.city, ipInfo.country, ipInfo.isp)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" • ")
                                    if (meta.isNotBlank()) {
                                        Text(
                                            text = meta,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                            if (state.isCheckingPublicIp) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = colors.accent,
                                    modifier = Modifier.size(18.dp),
                                )
                            } else {
                                GlassPillBadge(
                                    text = "Check IP",
                                    icon = Icons.Rounded.Refresh,
                                    tint = colors.accent,
                                    onClick = viewModel::checkPublicIp,
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (vpn.connectionState == VpnConnectionState.CONNECTED ||
                                vpn.connectionState == VpnConnectionState.CONNECTING
                            ) {
                                GlassPillBadge(
                                    text = "Disconnect",
                                    icon = Icons.Rounded.PowerSettingsNew,
                                    tint = colors.fireCoral,
                                    onClick = viewModel::disconnectVpn,
                                )
                            }
                            if (vpn.mode == VpnMode.TOR_ONION &&
                                vpn.connectionState == VpnConnectionState.CONNECTED
                            ) {
                                GlassPillBadge(
                                    text = "New Exit IP",
                                    icon = Icons.Rounded.Refresh,
                                    tint = colors.accentSecondary,
                                    onClick = viewModel::requestNewTorIdentity,
                                )
                            }
                            GlassPillBadge(
                                text = "Tor Onion VPN (Changes IP)",
                                icon = Icons.Rounded.VpnLock,
                                tint = colors.shieldGreen,
                                onClick = viewModel::startTorVpn,
                            )
                            GlassPillBadge(
                                text = "Local DoH DNS Shield",
                                icon = Icons.Rounded.Shield,
                                tint = colors.accent,
                                onClick = viewModel::startLocalDohVpn,
                            )
                            GlassPillBadge(
                                text = "Own WireGuard Server",
                                icon = Icons.Rounded.VpnKey,
                                tint = colors.accentSecondary,
                                onClick = viewModel::startWireGuardVpn,
                            )
                        }

                        vpn.errorMessage?.let { err ->
                            Text(
                                text = err,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.fireCoral,
                            )
                        }
                    }
                }
            }

            // Split Tunneling
            item {
                SettingToggleRow(
                    title = "Browser-Only Split Tunnel",
                    subtitle = "Route only Prism Browser through the VPN (off = whole device)",
                    checked = vpn.browserOnlySplitTunnel,
                    onCheckedChange = viewModel::setVpnSplitTunnel,
                )
            }

            // Mode 1: DoH DNS Providers
            item {
                Text(
                    text = "Mode 1: Local DoH Privacy Provider (Zero-Server)",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DohProvider.entries.forEach { provider ->
                        val selected = vpn.dohProvider == provider
                        GlassPillBadge(
                            text = provider.label,
                            tint = if (selected) colors.shieldGreen else colors.textSecondary,
                            onClick = { viewModel.setDohProvider(provider) },
                        )
                    }
                }
            }

            // Mode 2: Own WireGuard Server Profiles
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Mode 2: Your Own WireGuard Profiles (${state.vpnProfiles.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassPillBadge(
                            text = if (showAddForm) "Cancel" else "+ Add .conf",
                            icon = Icons.Rounded.Add,
                            tint = colors.accent,
                            onClick = { showAddForm = !showAddForm },
                        )
                        GlassPillBadge(
                            text = "Gen KeyPair",
                            icon = Icons.Rounded.Key,
                            tint = colors.accentSecondary,
                            onClick = viewModel::generateWireGuardKeyPair,
                        )
                    }
                }
            }

            state.generatedWgKeyPair?.let { (priv, pub) ->
                item {
                    GlassSurface(
                        shape = RoundedCornerShape(16.dp),
                        accentTint = colors.accentSecondary,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(12.dp),
                        ) {
                            Text(
                                text = "Generated WireGuard KeyPair",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = "Public Key (add to server): $pub",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                GlassPillBadge(
                                    text = "Copy Public Key",
                                    icon = Icons.Rounded.ContentCopy,
                                    tint = colors.accent,
                                    onClick = { viewModel.copyToClipboard("WireGuard public key", pub) },
                                )
                                GlassPillBadge(
                                    text = "Copy Private Key",
                                    icon = Icons.Rounded.ContentCopy,
                                    tint = colors.accentSecondary,
                                    onClick = { viewModel.copyToClipboard("WireGuard private key", priv) },
                                )
                            }
                        }
                    }
                }
            }

            if (showAddForm) {
                item {
                    GlassSurface(
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(14.dp),
                        ) {
                            Text(
                                text = "Profile Name",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary,
                            )
                            BasicTextField(
                                value = profileName,
                                onValueChange = { profileName = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                                cursorBrush = SolidColor(colors.accent),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.glassFill.copy(alpha = 0.35f))
                                    .padding(10.dp),
                            )

                            Text(
                                text = "Paste WireGuard .conf ([Interface] + [Peer])",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary,
                            )
                            BasicTextField(
                                value = configText,
                                onValueChange = { configText = it },
                                textStyle = MaterialTheme.typography.labelMedium.copy(color = colors.textPrimary),
                                cursorBrush = SolidColor(colors.accent),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(130.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.glassFill.copy(alpha = 0.35f))
                                    .padding(10.dp),
                            )

                            GlassPillBadge(
                                text = "Save Profile",
                                icon = Icons.Rounded.Add,
                                tint = colors.shieldGreen,
                                onClick = {
                                    if (viewModel.addVpnProfile(profileName, configText)) {
                                        profileName = ""
                                        configText = ""
                                        showAddForm = false
                                    }
                                },
                            )
                        }
                    }
                }
            }

            items(state.vpnProfiles, key = { it.id }) { profile ->
                val selected = profile.id == state.activeVpnProfileId
                GlassSurface(
                    shape = RoundedCornerShape(16.dp),
                    elevated = selected,
                    accentTint = if (selected) colors.accent else null,
                    onClick = { viewModel.selectVpnProfile(profile.id) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VpnKey,
                            contentDescription = null,
                            tint = if (selected) colors.accent else colors.textSecondary,
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = profile.endpointHost.ifBlank { "WireGuard Peer" },
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary,
                            )
                        }
                        GlassIconButton(
                            icon = Icons.Rounded.Close,
                            contentDescription = "Delete profile",
                            size = 32.dp,
                            onClick = { viewModel.removeVpnProfile(profile.id) },
                        )
                    }
                }
            }

            item {
                GlassSurface(
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(14.dp),
                    ) {
                        Text(
                            text = "How to run your own VPN server",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = "Run server/setup-wireguard.sh on any Ubuntu VPS or Raspberry Pi. It configures WireGuard + AdGuard DNS (94.140.14.14) and prints the client .conf to paste above.",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary,
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun TabsOverlayContent(
    state: BrowserUiState,
    viewModel: BrowserViewModel,
) {
    val colors = LocalPrismColors.current
    val workspaceTabs = state.tabs.filter { it.workspaceId == state.activeWorkspace.id }

    Column(modifier = Modifier.fillMaxSize()) {
        SheetHeader(
            title = "Tabs & Workspaces (${workspaceTabs.size})",
            subtitle = "Fulguris-inspired session workspaces",
            onClose = viewModel::closeSheet,
        )

        // Workspace Selector Pills
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp),
        ) {
            TabWorkspace.entries.forEach { ws ->
                val count = state.tabs.count { it.workspaceId == ws.id }
                val active = state.activeWorkspace == ws
                GlassPillBadge(
                    text = "${ws.label} ($count)",
                    tint = if (active) colors.accent else colors.textSecondary,
                    onClick = { viewModel.selectWorkspace(ws) },
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp),
        ) {
            GlassPillBadge(
                text = "New Tab",
                icon = Icons.Rounded.Add,
                tint = colors.accent,
                onClick = { viewModel.createNewTab(incognito = false) },
            )
            GlassPillBadge(
                text = "Private Tab",
                icon = Icons.Rounded.VisibilityOff,
                tint = colors.incognitoTint,
                onClick = { viewModel.createNewTab(incognito = true) },
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        val columns = if (state.isTvMode) 3 else 2
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            gridItems(workspaceTabs, key = { it.id }) { tab ->
                val isSelected = tab.id == state.activeTabId
                val thumb = rememberThumbnailBitmap(tab.thumbnailPath)
                val accent = when {
                    tab.isIncognito -> colors.incognitoTint
                    isSelected -> colors.accent
                    else -> colors.glassBorderStart
                }
                val hostLabel = remember(tab.url) {
                    if (tab.url.isBlank()) {
                        "Home Dashboard"
                    } else {
                        com.prade.prismbrowser.privacy.UrlResolver.extractHost(tab.url)?.removePrefix("www.") ?: tab.url
                    }
                }

                GlassSurface(
                    shape = RoundedCornerShape(20.dp),
                    elevated = isSelected,
                    accentTint = when {
                        tab.isIncognito -> colors.incognitoTint
                        isSelected -> colors.accent
                        else -> null
                    },
                    onClick = { viewModel.selectTab(tab.id) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (state.isTvMode) 216.dp else 204.dp)
                        .then(
                            if (isSelected) {
                                Modifier.border(
                                    width = 1.6.dp,
                                    brush = Brush.linearGradient(listOf(colors.accent, colors.accentSecondary)),
                                    shape = RoundedCornerShape(20.dp),
                                )
                            } else {
                                Modifier
                            },
                        ),
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Top bar of card: Tab title + close button
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 10.dp, end = 6.dp, top = 7.dp, bottom = 6.dp),
                        ) {
                            Icon(
                                imageVector = when {
                                    tab.isIncognito -> Icons.Rounded.VisibilityOff
                                    tab.isHome -> Icons.Rounded.Home
                                    else -> Icons.Rounded.Shield
                                },
                                contentDescription = null,
                                tint = when {
                                    tab.isIncognito -> colors.incognitoTint
                                    isSelected -> colors.accent
                                    else -> colors.textSecondary
                                },
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = tab.title.ifBlank { if (tab.isHome) "Home" else "New Tab" },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            GlassIconButton(
                                icon = Icons.Rounded.Close,
                                contentDescription = "Close tab",
                                size = 24.dp,
                                onClick = { viewModel.closeTab(tab.id) },
                            )
                        }

                        // Visual Page Thumbnail Preview
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(horizontal = 6.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            accent.copy(alpha = if (colors.isDark) 0.22f else 0.16f),
                                            colors.accentSecondary.copy(alpha = if (colors.isDark) 0.14f else 0.10f),
                                        ),
                                    ),
                                ),
                        ) {
                            if (thumb != null) {
                                Image(
                                    bitmap = thumb,
                                    contentDescription = tab.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(accent.copy(alpha = 0.22f)),
                                    ) {
                                        if (tab.isHome || tab.isIncognito) {
                                            Icon(
                                                imageVector = if (tab.isIncognito) Icons.Rounded.VisibilityOff else Icons.Rounded.Home,
                                                contentDescription = null,
                                                tint = if (tab.isIncognito) colors.incognitoTint else colors.accent,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        } else {
                                            Text(
                                                text = hostLabel.take(1).uppercase(),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.textPrimary,
                                            )
                                        }
                                    }
                                    if (tab.isIncognito) {
                                        Text(
                                            text = "Private",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.incognitoTint,
                                        )
                                    }
                                }
                            }

                            if (tab.totalBlockedCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(6.dp)
                                        .clip(CircleShape)
                                        .background(colors.glassElevatedFill.copy(alpha = 0.85f))
                                        .padding(horizontal = 7.dp, vertical = 3.dp),
                                ) {
                                    Text(
                                        text = "${tab.totalBlockedCount} blocked",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.shieldGreen,
                                    )
                                }
                            }
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(6.dp)
                                        .clip(CircleShape)
                                        .background(colors.accent.copy(alpha = 0.90f))
                                        .padding(horizontal = 7.dp, vertical = 3.dp),
                                ) {
                                    Text(
                                        text = "Active",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                    )
                                }
                            }
                        }

                        // Host / URL Footer
                        Text(
                            text = hostLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        )
                    }
                }
            }
            item(span = { GridItemSpan(columns) }) { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PrivacyDashboardContent(
    state: BrowserUiState,
    viewModel: BrowserViewModel,
) {
    val colors = LocalPrismColors.current
    val active = state.activeTab
    val host = state.currentHost
    val shieldsPaused = state.isCurrentHostAllowlisted
    val siteRule = state.currentSiteRule

    Column(modifier = Modifier.fillMaxSize()) {
        SheetHeader(
            title = "Privacy Shield & Site Controls",
            subtitle = host ?: "Global Protection Summary",
            onClose = viewModel::closeSheet,
        )

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
        ) {
            item {
                GlassSurface(
                    shape = RoundedCornerShape(20.dp),
                    accentTint = if (shieldsPaused) colors.fireCoral else colors.shieldGreen,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(16.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = if (active.isHttps || active.isHome) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                contentDescription = null,
                                tint = if (active.isHttps || active.isHome) colors.shieldGreen else colors.fireCoral,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when {
                                        active.isHome -> "All Shields Armed"
                                        shieldsPaused -> "Shields Paused for $host"
                                        active.isHttps -> "Encrypted HTTPS Connection"
                                        else -> "Unencrypted HTTP Connection"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                )
                                Text(
                                    text = "Trackers blocked: ${active.totalBlockedCount} • URL params stripped: ${active.strippedParamsCount}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textSecondary,
                                )
                            }
                        }

                        if (host != null) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                GlassPillBadge(
                                    text = if (shieldsPaused) "Resume Shields" else "Pause Shields",
                                    icon = Icons.Rounded.Shield,
                                    tint = if (shieldsPaused) colors.shieldGreen else colors.fireCoral,
                                    onClick = viewModel::toggleAllowlistForCurrentHost,
                                )
                                val jsOn = siteRule?.jsEnabled ?: true
                                GlassPillBadge(
                                    text = if (jsOn) "JS: On" else "JS: Blocked",
                                    icon = Icons.Rounded.Code,
                                    tint = if (jsOn) colors.accent else colors.fireCoral,
                                    onClick = viewModel::toggleCurrentSiteJs,
                                )
                                val cookiesOn = siteRule?.cookiesEnabled ?: true
                                GlassPillBadge(
                                    text = if (cookiesOn) "Cookies: On" else "Cookies: Off",
                                    icon = Icons.Rounded.Cookie,
                                    tint = if (cookiesOn) colors.accent else colors.fireCoral,
                                    onClick = viewModel::toggleCurrentSiteCookies,
                                )
                                val antiFpOn = siteRule?.antiFingerprint ?: state.settings.antiFingerprintEnabled
                                GlassPillBadge(
                                    text = if (antiFpOn) "Anti-FP: On" else "Anti-FP: Off",
                                    icon = Icons.Rounded.Fingerprint,
                                    tint = if (antiFpOn) colors.shieldGreen else colors.textSecondary,
                                    onClick = viewModel::toggleCurrentSiteAntiFp,
                                )
                            }
                        }
                    }
                }
            }

            item {
                GlassSurface(
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                    ) {
                        StatCounter("Trackers Blocked", state.settings.totalLifetimeTrackersBlocked.toString(), colors.shieldGreen)
                        StatCounter("HTTPS Upgrades", state.settings.totalLifetimeHttpsUpgrades.toString(), colors.accent)
                        StatCounter("Params Stripped", state.settings.totalLifetimeParamsStripped.toString(), colors.accentSecondary)
                    }
                }
            }

            if (active.blockedTrackers.isNotEmpty()) {
                item {
                    Text(
                        text = "Blocked Trackers on Current Page",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary,
                    )
                }
                items(active.blockedTrackers, key = { it.host }) { tracker ->
                    GlassSurface(
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PrivacyTip,
                                contentDescription = null,
                                tint = colors.shieldGreen,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tracker.host,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.textPrimary,
                                )
                                Text(
                                    text = tracker.category.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textSecondary,
                                )
                            }
                            Text(
                                text = "×${tracker.count}",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.shieldGreen,
                            )
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun StatCounter(label: String, value: String, color: Color) {
    val colors = LocalPrismColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = color,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.textSecondary,
        )
    }
}

@Composable
private fun LibraryOverlayContent(
    state: BrowserUiState,
    viewModel: BrowserViewModel,
) {
    val colors = LocalPrismColors.current
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        SheetHeader(
            title = "Library",
            subtitle = "Bookmarks, History & Downloads",
            onClose = viewModel::closeSheet,
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
        ) {
            GlassPillBadge(
                text = "Bookmarks (${state.bookmarks.size})",
                icon = Icons.Rounded.Bookmark,
                tint = if (selectedTab == 0) colors.accent else colors.textSecondary,
                onClick = { selectedTab = 0 },
            )
            GlassPillBadge(
                text = "History (${state.history.size})",
                icon = Icons.Rounded.History,
                tint = if (selectedTab == 1) colors.accent else colors.textSecondary,
                onClick = { selectedTab = 1 },
            )
            GlassPillBadge(
                text = "Downloads (${state.downloads.size})",
                icon = Icons.Rounded.Download,
                tint = if (selectedTab == 2) colors.accent else colors.textSecondary,
                onClick = { selectedTab = 2 },
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
        ) {
            when (selectedTab) {
                0 -> {
                    if (state.bookmarks.isEmpty()) {
                        item { EmptyLibraryNote("No bookmarks saved yet.") }
                    } else {
                        items(state.bookmarks, key = { it.id }) { bm ->
                            GlassSurface(
                                shape = RoundedCornerShape(16.dp),
                                onClick = {
                                    viewModel.closeSheet()
                                    viewModel.loadUrlInActiveTab(bm.url)
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = bm.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = bm.url,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    GlassIconButton(
                                        icon = Icons.Rounded.Close,
                                        contentDescription = "Delete bookmark",
                                        size = 32.dp,
                                        onClick = { viewModel.removeBookmark(bm.id) },
                                    )
                                }
                            }
                        }
                    }
                }

                1 -> {
                    if (state.history.isNotEmpty()) {
                        item {
                            GlassPillBadge(
                                text = "Clear History",
                                icon = Icons.Rounded.DeleteSweep,
                                tint = colors.fireCoral,
                                onClick = viewModel::clearHistory,
                            )
                        }
                    }
                    if (state.history.isEmpty()) {
                        item { EmptyLibraryNote("History is clean.") }
                    } else {
                        items(state.history, key = { it.id }) { item ->
                            GlassSurface(
                                shape = RoundedCornerShape(16.dp),
                                onClick = {
                                    viewModel.closeSheet()
                                    viewModel.loadUrlInActiveTab(item.url)
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                ) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = item.url,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                else -> {
                    if (state.downloads.isNotEmpty()) {
                        item {
                            GlassPillBadge(
                                text = "Clear List",
                                icon = Icons.Rounded.DeleteSweep,
                                tint = colors.fireCoral,
                                onClick = viewModel::clearDownloads,
                            )
                        }
                    }
                    if (state.downloads.isEmpty()) {
                        item { EmptyLibraryNote("No downloads saved yet. Files save to ${state.downloadFolderLabel}.") }
                    } else {
                        items(state.downloads, key = { it.id }) { dl ->
                            DownloadItemCard(
                                item = dl,
                                onOpen = { viewModel.openDownloadedFile(dl) },
                                onShare = { viewModel.shareDownloadedFile(dl) },
                                onRemove = { viewModel.removeDownload(dl.id) },
                            )
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DownloadsOverlayContent(
    state: BrowserUiState,
    viewModel: BrowserViewModel,
) {
    val colors = LocalPrismColors.current
    Column(modifier = Modifier.fillMaxSize()) {
        SheetHeader(
            title = "Downloads (${state.downloads.size})",
            subtitle = "Save location: ${state.downloadFolderLabel}",
            trailing = {
                if (state.downloads.isNotEmpty()) {
                    GlassIconButton(
                        icon = Icons.Rounded.DeleteSweep,
                        contentDescription = "Clear downloads list",
                        tint = colors.fireCoral,
                        size = 38.dp,
                        onClick = viewModel::clearDownloads,
                    )
                }
            },
            onClose = viewModel::closeSheet,
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp),
        ) {
            GlassPillBadge(
                text = "Choose Folder",
                icon = Icons.Rounded.Download,
                tint = colors.accent,
                onClick = viewModel::requestChooseDownloadFolder,
            )
            GlassPillBadge(
                text = "Media Extractor",
                icon = Icons.Rounded.Movie,
                tint = colors.shieldGreen,
                onClick = { viewModel.openSheet(ActiveSheet.MEDIA_SNIFFER) },
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
        ) {
            if (state.downloads.isEmpty()) {
                item {
                    EmptyLibraryNote("No downloads yet. Videos, audio & PDFs saved here can be tapped to open or share.")
                }
            } else {
                items(state.downloads, key = { it.id }) { dl ->
                    DownloadItemCard(
                        item = dl,
                        onOpen = { viewModel.openDownloadedFile(dl) },
                        onShare = { viewModel.shareDownloadedFile(dl) },
                        onRemove = { viewModel.removeDownload(dl.id) },
                    )
                }
            }
            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DownloadItemCard(
    item: com.prade.prismbrowser.model.DownloadItem,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onRemove: () -> Unit,
) {
    val colors = LocalPrismColors.current
    val lowerName = item.fileName.lowercase()
    val lowerMime = item.mimeType.lowercase()
    val (typeIcon, typeColor) = when {
        lowerMime.startsWith("audio/") || lowerName.endsWith(".m4a") || lowerName.endsWith(".mp3") ->
            Icons.Rounded.Audiotrack to colors.accentSecondary
        lowerMime == "application/pdf" || lowerName.endsWith(".pdf") ->
            Icons.Rounded.PictureAsPdf to colors.fireCoral
        lowerMime.startsWith("video/") || lowerName.endsWith(".mp4") || lowerName.endsWith(".ts") || lowerName.endsWith(".webm") ->
            Icons.Rounded.Movie to colors.shieldGreen
        else -> Icons.Rounded.Download to colors.accent
    }
    val sizeLabel = if (item.sizeBytes > 0L) MediaSniffer.formatBytes(item.sizeBytes) else ""
    val dateLabel = remember(item.timestamp) {
        java.text.SimpleDateFormat("MMM d, HH:mm", java.util.Locale.getDefault())
            .format(java.util.Date(item.timestamp))
    }

    GlassSurface(
        shape = RoundedCornerShape(18.dp),
        accentTint = typeColor,
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(typeColor.copy(alpha = 0.18f)),
                ) {
                    Icon(
                        imageVector = typeIcon,
                        contentDescription = null,
                        tint = typeColor,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.fileName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = listOfNotNull(
                            sizeLabel.takeIf { it.isNotBlank() },
                            dateLabel,
                        ).joinToString(" • "),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary,
                    )
                }
                GlassIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Remove from list",
                    size = 30.dp,
                    onClick = onRemove,
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GlassPillBadge(
                    text = "Open",
                    icon = Icons.Rounded.OpenInNew,
                    tint = typeColor,
                    onClick = onOpen,
                )
                GlassPillBadge(
                    text = "Share",
                    icon = Icons.Rounded.Share,
                    tint = colors.accent,
                    onClick = onShare,
                )
            }
        }
    }
}

@Composable
private fun EmptyLibraryNote(text: String) {
    val colors = LocalPrismColors.current
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = colors.textSecondary,
        modifier = Modifier.padding(vertical = 24.dp),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsOverlayContent(
    state: BrowserUiState,
    viewModel: BrowserViewModel,
) {
    val colors = LocalPrismColors.current
    val settings = state.settings
    var cityInput by remember(settings.weatherCityOverride) {
        mutableStateOf(settings.weatherCityOverride)
    }
    var customFilterInput by remember(settings.customFilterRules) {
        mutableStateOf(settings.customFilterRules.joinToString("\n"))
    }
    var newScriptName by remember { mutableStateOf("") }
    var newScriptUrl by remember { mutableStateOf("*") }
    var newScriptBody by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        SheetHeader(
            title = "Appearance, Privacy & Userscripts",
            subtitle = "Theme, search engine, filters, anti-fingerprinting & scripts",
            onClose = viewModel::closeSheet,
        )

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
        ) {
            item {
                Text(
                    text = "Theme Mode",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ThemeMode.entries.forEach { mode ->
                        val selected = settings.themeMode == mode
                        GlassPillBadge(
                            text = mode.label,
                            icon = when (mode) {
                                ThemeMode.LIGHT -> Icons.Rounded.LightMode
                                ThemeMode.DARK -> Icons.Rounded.DarkMode
                                ThemeMode.SYSTEM -> Icons.Rounded.Smartphone
                            },
                            tint = if (selected) colors.accent else colors.textSecondary,
                            onClick = { viewModel.setThemeMode(mode) },
                        )
                    }
                }
            }

            item {
                Text(
                    text = "Color Palette Theme",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ThemePalette.entries.forEach { palette ->
                        val selected = settings.themePalette == palette
                        val swatch = Color(palette.previewHex)
                        GlassPillBadge(
                            text = if (selected) "✓ ${palette.label}" else palette.label,
                            tint = if (selected) swatch else swatch.copy(alpha = 0.72f),
                            onClick = { viewModel.setThemePalette(palette) },
                        )
                    }
                }
            }

            item {
                Text(
                    text = "Background Wallpaper",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    GlassPillBadge(
                        text = if (settings.customWallpaperPath.isNotBlank()) "Change Wallpaper" else "Choose Wallpaper Image",
                        icon = Icons.Rounded.Add,
                        tint = colors.accent,
                        onClick = viewModel::requestChooseWallpaper,
                    )
                    if (settings.customWallpaperPath.isNotBlank()) {
                        GlassPillBadge(
                            text = "Reset Gradient",
                            icon = Icons.Rounded.Close,
                            tint = colors.fireCoral,
                            onClick = viewModel::clearCustomWallpaper,
                        )
                    }
                }
            }

            item {
                Text(
                    text = "Glass Translucent Intensity",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    GlassIntensity.entries.forEach { level ->
                        val selected = settings.glassIntensity == level
                        GlassPillBadge(
                            text = level.label,
                            tint = if (selected) colors.accentSecondary else colors.textSecondary,
                            onClick = { viewModel.setGlassIntensity(level) },
                        )
                    }
                }
            }

            item {
                Text(
                    text = "Default Search Engine",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SearchEngine.entries.forEach { engine ->
                        val selected = settings.searchEngineId == engine.id
                        GlassPillBadge(
                            text = engine.displayName,
                            tint = if (selected) colors.accent else colors.textSecondary,
                            onClick = { viewModel.setSearchEngine(engine) },
                        )
                    }
                }
            }

            item {
                SettingToggleRow(
                    title = "Live Search & Address Suggestions",
                    subtitle = "Matches bookmarks, history & live search engine autocomplete",
                    checked = settings.liveSearchSuggestions,
                    onCheckedChange = viewModel::setLiveSearchSuggestions,
                )
            }
            item {
                SettingToggleRow(
                    title = "Video & Media Sniffer + yt-dlp",
                    subtitle = "Captures MP4, HLS (.m3u8), DASH & adaptive video streams",
                    checked = settings.videoSnifferEnabled,
                    onCheckedChange = viewModel::setVideoSnifferEnabled,
                )
            }
            item {
                SettingToggleRow(
                    title = "Anti-Fingerprinting Shield (Cromite-style)",
                    subtitle = "Protects Canvas, WebGL & hardware concurrency from tracking",
                    checked = settings.antiFingerprintEnabled,
                    onCheckedChange = viewModel::setAntiFingerprintEnabled,
                )
            }
            item {
                SettingToggleRow(
                    title = "Home Weather & Live News Feed",
                    subtitle = "Displays current forecast & top headlines on New Tab",
                    checked = settings.showHomeWeatherAndNews,
                    onCheckedChange = viewModel::setShowHomeWeatherAndNews,
                )
            }

            item {
                GlassSurface(
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Weather City (blank = auto)",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary,
                            )
                            BasicTextField(
                                value = cityInput,
                                onValueChange = { cityInput = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = colors.textPrimary,
                                ),
                                cursorBrush = SolidColor(colors.accent),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(
                                    onDone = { viewModel.setWeatherCityOverride(cityInput) },
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                            )
                        }
                        GlassPillBadge(
                            text = "Apply",
                            tint = colors.accent,
                            onClick = { viewModel.setWeatherCityOverride(cityInput) },
                        )
                    }
                }
            }

            item {
                SettingToggleRow(
                    title = "Block Ads & Trackers",
                    subtitle = "Intercepts third-party ad, analytics & filter-list URLs",
                    checked = settings.adTrackerBlocking,
                    onCheckedChange = viewModel::setTrackerBlocking,
                )
            }
            item {
                SettingToggleRow(
                    title = "HTTPS Auto-Upgrade",
                    subtitle = "Upgrades HTTP links to HTTPS with automatic fallback",
                    checked = settings.httpsUpgrade,
                    onCheckedChange = viewModel::setHttpsUpgrade,
                )
            }
            item {
                SettingToggleRow(
                    title = "Strip Tracking Parameters",
                    subtitle = "Removes utm_*, fbclid, gclid, and referral tags",
                    checked = settings.stripTrackingParams,
                    onCheckedChange = viewModel::setStripTrackingParams,
                )
            }
            item {
                SettingToggleRow(
                    title = "Global Privacy Control (Sec-GPC)",
                    subtitle = "Sends Sec-GPC: 1 and DNT headers to websites",
                    checked = settings.sendGpcHeader,
                    onCheckedChange = viewModel::setGpcHeader,
                )
            }
            item {
                SettingToggleRow(
                    title = "Block Third-Party Cookies",
                    subtitle = "Restricts cross-site tracking cookies in WebView",
                    checked = settings.blockThirdPartyCookies,
                    onCheckedChange = viewModel::setBlockThirdPartyCookies,
                )
            }
            item {
                SettingToggleRow(
                    title = "Default to Desktop Sites",
                    subtitle = "Useful on large screens and Android TV",
                    checked = settings.desktopModeDefault,
                    onCheckedChange = viewModel::setDesktopDefault,
                )
            }

            // Custom ABP Filter Rules
            item {
                GlassSurface(
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(14.dp),
                    ) {
                        Text(
                            text = "Custom AdBlock Rules (one per line, e.g. ||ads.example.com^)",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary,
                        )
                        BasicTextField(
                            value = customFilterInput,
                            onValueChange = { customFilterInput = it },
                            textStyle = MaterialTheme.typography.labelMedium.copy(color = colors.textPrimary),
                            cursorBrush = SolidColor(colors.accent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(80.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.glassFill.copy(alpha = 0.35f))
                                .padding(8.dp),
                        )
                        GlassPillBadge(
                            text = "Save Filter Rules",
                            tint = colors.accent,
                            onClick = { viewModel.setCustomFilterRules(customFilterInput) },
                        )
                    }
                }
            }

            // Userscripts Section (Fulguris-inspired)
            item {
                Text(
                    text = "Userscripts (${state.userscripts.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                )
            }

            items(state.userscripts, key = { it.id }) { script ->
                GlassSurface(
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = script.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = "Match: ${script.urlContains}",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary,
                            )
                        }
                        Switch(
                            checked = script.enabled,
                            onCheckedChange = { viewModel.toggleUserscript(script.id) },
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        GlassIconButton(
                            icon = Icons.Rounded.Close,
                            contentDescription = "Delete userscript",
                            size = 30.dp,
                            onClick = { viewModel.removeUserscript(script.id) },
                        )
                    }
                }
            }

            item {
                GlassSurface(
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(14.dp),
                    ) {
                        Text(
                            text = "Add Custom Userscript",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary,
                        )
                        BasicTextField(
                            value = newScriptName,
                            onValueChange = { newScriptName = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                            cursorBrush = SolidColor(colors.accent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.glassFill.copy(alpha = 0.35f))
                                .padding(8.dp),
                        )
                        BasicTextField(
                            value = newScriptUrl,
                            onValueChange = { newScriptUrl = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.labelMedium.copy(color = colors.textSecondary),
                            cursorBrush = SolidColor(colors.accent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.glassFill.copy(alpha = 0.35f))
                                .padding(8.dp),
                        )
                        BasicTextField(
                            value = newScriptBody,
                            onValueChange = { newScriptBody = it },
                            textStyle = MaterialTheme.typography.labelMedium.copy(color = colors.textPrimary),
                            cursorBrush = SolidColor(colors.accent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(68.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.glassFill.copy(alpha = 0.35f))
                                .padding(8.dp),
                        )
                        GlassPillBadge(
                            text = "Add Userscript",
                            icon = Icons.Rounded.Add,
                            tint = colors.accentSecondary,
                            onClick = {
                                viewModel.addUserscript(newScriptName, newScriptUrl, newScriptBody)
                                newScriptName = ""
                                newScriptUrl = "*"
                                newScriptBody = ""
                            },
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = LocalPrismColors.current
    GlassSurface(
        shape = RoundedCornerShape(16.dp),
        onClick = { onCheckedChange(!checked) },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = colors.textPrimary,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
            )
        }
    }
}
