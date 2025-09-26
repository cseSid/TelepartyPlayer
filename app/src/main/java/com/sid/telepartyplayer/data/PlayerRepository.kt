package com.sid.telepartyplayer.data

import android.content.Context
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import com.sid.telepartyplayer.model.VideoTrack
import com.sid.telepartyplayer.player.ExoPlayerManager
import dagger.hilt.android.qualifiers.ApplicationContext

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.collections.get

@Singleton
class PlayerRepository
@OptIn(UnstableApi::class)
@Inject constructor(
    @ApplicationContext private val context: Context,
    private val exoPlayerManager: ExoPlayerManager,
    private val trackSelector: DefaultTrackSelector
) {
    private val _playerFlow = MutableStateFlow<ExoPlayer?>(null)
    val playerFlow = _playerFlow.asStateFlow()

    private val _tracksFlow = MutableStateFlow<List<VideoTrack>>(emptyList())
    val tracksFlow: Flow<List<VideoTrack>> = _tracksFlow.asStateFlow()

    suspend fun prepare(manifestUrl: String, licenseUrl: String) {
        val player = exoPlayerManager.buildPlayer(manifestUrl, licenseUrl)
        Log.d("TAG", "prepare:${player} ")
        _playerFlow.value = player

        player.addListener(object : Player.Listener {
            override fun onTracksChanged(tracks: Tracks) {
                try {
                    extractVideoTracks(player)
                } catch (t: Throwable) {
                    Timber.e(t, "Error extracting tracks")
                }
            }
        })

        extractVideoTracks(player)
    }


    @OptIn(UnstableApi::class)
    private fun extractVideoTracks(player: ExoPlayer) {
        try {
            val tracks = player.currentTracks
            val list = mutableListOf<VideoTrack>()

            tracks.groups.forEachIndexed { groupIndex, group ->
                if (group.type == C.TRACK_TYPE_VIDEO) {
                    for (ti in 0 until group.mediaTrackGroup.length) {
                        val format = group.mediaTrackGroup.getFormat(ti)
                        val width = format.width.takeIf { it > 0 } ?: -1
                        val height = format.height.takeIf { it > 0 } ?: -1
                        val bitrate = format.bitrate.takeIf { it > 0 } ?: -1
                        val label = buildString {
                            if (height > 0) append("${height}p ")
                            if (bitrate > 0) append("• ${bitrate / 1000} kbps")
                        }.ifBlank { "Unknown" }

                        list.add(
                            VideoTrack(
                                groupIndex,
                                ti,
                                width,
                                height,
                                 label,
                                 group
                            )
                        )
                    }
                }
            }

            _tracksFlow.tryEmit(
                list.sortedWith(compareByDescending<VideoTrack> { it.height }.thenBy { it.trackIndex })
            )
        } catch (t: Throwable) {
            Timber.e(t, "extractVideoTracks error")
            _tracksFlow.tryEmit(emptyList())
        }
    }


    @OptIn(UnstableApi::class)
    fun overrideToTrack(track: VideoTrack) {
        try {
            val paramsBuilder = trackSelector.parameters.buildUpon()
            paramsBuilder.clearOverridesOfType(C.TRACK_TYPE_VIDEO)

            // Media3 TrackSelectionOverride requires MediaTrackGroup
            val override = TrackSelectionOverride(
                track.trackGroup.mediaTrackGroup,
                listOf(track.trackIndex)
            )

            paramsBuilder.addOverride(override)
            trackSelector.setParameters(paramsBuilder)

            Timber.d("Track override applied: ${track.label}")
        } catch (t: Throwable) {
            Timber.e(t, "overrideToTrack error")
        }
    }




    fun release() {
        exoPlayerManager.release()
        _playerFlow.tryEmit(null)
    }
}
