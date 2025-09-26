package com.sid.telepartyplayer.data

import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import com.sid.telepartyplayer.model.VideoTrack
import com.sid.telepartyplayer.player.ExoPlayerManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PlayerRepository @Inject constructor(
    private val exoPlayerManager: ExoPlayerManager,
    private val trackSelector: DefaultTrackSelector
) {

    private val _playerFlow = MutableStateFlow<ExoPlayer?>(null)
    val playerFlow: StateFlow<ExoPlayer?> = _playerFlow.asStateFlow()

    private val _tracksFlow = MutableStateFlow<List<VideoTrack>>(emptyList())
    val tracksFlow: StateFlow<List<VideoTrack>> = _tracksFlow.asStateFlow()

    private val repositoryScope = CoroutineScope(Dispatchers.Main)

    @OptIn(UnstableApi::class)
    fun prepare(manifestUrl: String, licenseUrl: String) {
        repositoryScope.launch {
            try {
                val player = exoPlayerManager.buildPlayer(manifestUrl, licenseUrl)
                _playerFlow.value = player

                // Listen for track changes
                player.addListener(object : Player.Listener {
                    override fun onTracksChanged(tracks: Tracks) {
                        repositoryScope.launch(Dispatchers.Default) {
                            extractVideoTracks(player)
                        }
                    }
                })

                // Initial extraction
                repositoryScope.launch(Dispatchers.Default) {
                    extractVideoTracks(player)
                }

            } catch (e: Exception) {
                Timber.e(e, "Failed to prepare player")
                _playerFlow.value = null
            }
        }
    }

    @OptIn(UnstableApi::class)
    private fun extractVideoTracks(player: ExoPlayer) {
        try {
            val trackList = mutableListOf<VideoTrack>()

            player.currentTracks.groups.forEachIndexed { groupIndex, group ->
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

                        trackList.add(VideoTrack(groupIndex, ti, width, height, label, group))
                    }
                }
            }

            _tracksFlow.value = trackList
                .sortedWith(compareByDescending<VideoTrack> { it.height }.thenBy { it.trackIndex })
                .toList() // immutable copy

        } catch (t: Throwable) {
            Timber.e(t, "Error extracting video tracks")
            _tracksFlow.value = emptyList()
        }
    }

    @OptIn(UnstableApi::class)
    fun overrideToTrack(track: VideoTrack) {
        try {
            val paramsBuilder = trackSelector.parameters.buildUpon()
            paramsBuilder.clearOverridesOfType(C.TRACK_TYPE_VIDEO)

            val override = TrackSelectionOverride(
                track.trackGroup.mediaTrackGroup,
                listOf(track.trackIndex)
            )
            paramsBuilder.addOverride(override)
            trackSelector.setParameters(paramsBuilder)

            Timber.d("Track override applied: ${track.label}")
        } catch (t: Throwable) {
            Timber.e(t, "Error overriding track")
        }
    }

    fun release() {
        exoPlayerManager.release()
        _playerFlow.value = null
        _tracksFlow.value = emptyList()
    }
}
