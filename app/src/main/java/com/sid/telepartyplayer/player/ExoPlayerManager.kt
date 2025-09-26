package com.sid.telepartyplayer.player

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import androidx.core.net.toUri

class ExoPlayerManager @OptIn(UnstableApi::class) constructor
    (
    private val context: Context,
    private val trackSelector: DefaultTrackSelector
) {
    private var player: ExoPlayer? = null

    @OptIn(UnstableApi::class)
    suspend fun buildPlayer(
        manifestUrl: String,
        licenseUrl: String
    ): ExoPlayer = withContext(Dispatchers.Main) {
        if (player != null) return@withContext player!!

        try {
            val mediaItem =  MediaItem.Builder()
                .setUri(manifestUrl.toUri())
                .setDrmConfiguration(
                    MediaItem.DrmConfiguration.Builder(C.WIDEVINE_UUID)
                        .setLicenseUri(licenseUrl)
                        .setMultiSession(true)
                        .build()
                )
                .build()

            val exo = ExoPlayer.Builder(context)
                .setTrackSelector(trackSelector)
                .build()

            exo.setMediaItem(mediaItem)
            exo.prepare()

            player = exo
            Timber.d("Media3 ExoPlayer built and prepared")
            return@withContext exo
        } catch (t: Throwable) {
            Timber.e(t, "Failed to build Media3 ExoPlayer")
            throw t
        }
    }

    fun getPlayer(): ExoPlayer? = player

    fun release() {
        player?.release()
        player = null
    }
}
