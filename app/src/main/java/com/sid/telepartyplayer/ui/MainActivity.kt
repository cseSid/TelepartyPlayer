package com.sid.telepartyplayer.ui

import android.content.pm.ActivityInfo
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.PopupMenu
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import com.sid.telepartyplayer.databinding.ActivityMainBinding
import com.sid.telepartyplayer.model.VideoTrack
import com.sid.telepartyplayer.ui.viewmodel.PlayerViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var currentTracks: List<VideoTrack> = emptyList()
    private val vm: PlayerViewModel by viewModels()

    private var isFullscreen = false
    private val manifestUrl =
        "https://bitmovin-a.akamaihd.net/content/art-of-motion_drm/mpds/11331.mpd"
    private val licenseUrl = "https://cwip-shaka-proxy.appspot.com/no_auth"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        enableEdgeToEdge()
        handleInsets()
        preparePlayer()
        setupControls()
        setupControllerOverlay()
    }

    private fun enableEdgeToEdge() {
        window.decorView.systemUiVisibility =
            window.decorView.systemUiVisibility or
                    (View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN)
    }

    private fun handleInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { view, insets ->
            val statusBars = insets.getInsets(WindowInsetsCompat.Type.statusBars())
            view.setPadding(0, statusBars.top, 0, statusBars.bottom)
            insets
        }
    }

    private fun preparePlayer() {
        vm.prepare(manifestUrl, licenseUrl)

        lifecycleScope.launch {
            vm.player.collectLatest { player ->
                binding.playerView.player = player

                player?.addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(state: Int) {
                        binding.progressLoader.visibility =
                            if (state == Player.STATE_BUFFERING) View.VISIBLE else View.GONE
                    }

                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        if (isPlaying) binding.progressLoader.visibility = View.GONE
                    }
                })
            }
        }

        lifecycleScope.launch {
            vm.player.collectLatest { player ->
                player?.addListener(object : Player.Listener {
                    override fun onTracksChanged(tracks: Tracks) {
                        val videoTracks = vm.tracks.value
                        if (videoTracks.isNotEmpty()) {
                            currentTracks = videoTracks
                            binding.btnResolution.isEnabled = true
                        }
                    }
                })
            }
        }


    }

    private fun setupControls() {
        binding.btnFullscreen.setOnClickListener { toggleFullscreen() }
        binding.btnResolution.setOnClickListener {
            Log.d("TAG", "setupControls: ${currentTracks}")
            if (currentTracks.isNotEmpty()) {
                showResolutionMenu(it, currentTracks)
            }
        }
    }

    private fun setupControllerOverlay() {
        val controls = listOf(binding.btnResolution, binding.btnFullscreen)

        // Auto-hide after 3 sec
        hideControls(controls)

        binding.playerView.setOnClickListener {
            if (controls.first().visibility == View.VISIBLE) hideControls(controls)
            else showControls(controls)
        }
    }

    private fun showControls(controls: List<View>) {
        controls.forEach { it.visibility = View.VISIBLE }
        binding.playerView.removeCallbacks(hideRunnable)
        binding.playerView.postDelayed(hideRunnable, 3000)
    }

    private fun hideControls(controls: List<View>) {
        controls.forEach { it.visibility = View.GONE }
    }

    private val hideRunnable = Runnable {
        hideControls(listOf(binding.btnResolution, binding.btnFullscreen))
    }


    private fun showResolutionMenu(anchor: View, tracks: List<VideoTrack>) {
        val popupMenu = PopupMenu(this, anchor)
        tracks.forEachIndexed { index, track ->
            val label = if (track.height > 0) "${track.height}p" else "Auto"
            popupMenu.menu.add(0, index, index, label)
        }

        popupMenu.setOnMenuItemClickListener { menuItem ->
            tracks.getOrNull(menuItem.itemId)?.let {
                binding.progressLoader.visibility = View.VISIBLE
                vm.selectTrack(it)
            }
            true
        }

        popupMenu.show()
    }

    private fun toggleFullscreen() {
        isFullscreen = !isFullscreen
        val params = binding.playerView.layoutParams

        if (isFullscreen) {
            params.width = ViewGroup.LayoutParams.MATCH_PARENT
            params.height = ViewGroup.LayoutParams.MATCH_PARENT
            binding.playerView.layoutParams = params

            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE

            WindowInsetsControllerCompat(window, window.decorView).let { controller ->
                controller.hide(WindowInsetsCompat.Type.systemBars())
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }

            supportActionBar?.hide()
        } else {
            params.width = ViewGroup.LayoutParams.MATCH_PARENT
            params.height = 250.dpToPx()
            binding.playerView.layoutParams = params

            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED

            WindowInsetsControllerCompat(window, window.decorView)
                .show(WindowInsetsCompat.Type.systemBars())

            supportActionBar?.show()
        }

        binding.playerView.requestLayout()
    }

    private fun Int.dpToPx(): Int = (this * resources.displayMetrics.density).toInt()

    override fun onStop() {
        super.onStop()
        binding.playerView.player?.playWhenReady = false
    }

    override fun onDestroy() {
        super.onDestroy()
        binding.playerView.player = null
    }
}
