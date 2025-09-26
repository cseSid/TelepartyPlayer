package com.sid.telepartyplayer.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sid.telepartyplayer.data.PlayerRepository
import com.sid.telepartyplayer.model.VideoTrack
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class PlayerViewModel @Inject constructor(
    application: Application,
    private val repo: PlayerRepository
) : AndroidViewModel(application) {

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    val tracks: StateFlow<List<VideoTrack>> = repo.tracksFlow
        .catch { e -> Timber.e(e); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val player = repo.playerFlow

    fun prepare(manifestUrl: String, licenseUrl: String) {
        viewModelScope.launch {
            try {
                repo.prepare(manifestUrl, licenseUrl)
            } catch (t: Throwable) {
                Timber.e(t, "prepare failed")
                _error.value = t.localizedMessage ?: "Unknown error"
            }
        }
    }

    fun selectTrack(track: VideoTrack) {
        viewModelScope.launch {
            try {
                repo.overrideToTrack(track)
            } catch (t: Throwable) {
                Timber.e(t, "selectTrack failed")
                _error.value = t.localizedMessage ?: "track override failed"
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        repo.release()
    }
}
