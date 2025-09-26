package com.sid.telepartyplayer.ui

import android.content.pm.ActivityInfo
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.PopupMenu
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.sid.telepartyplayer.databinding.ActivityMainBinding
import com.sid.telepartyplayer.ui.viewmodel.PlayerViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val vm: PlayerViewModel by viewModels()
    private var isFullscreen = false
    private val handler = Handler(Looper.getMainLooper())
    private val hideControlsRunnable = Runnable {
        hideControls()
    }

    private val HIDE_DELAY = 3000L // 3 seconds

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        enableEdgeToEdge()
        applyWindowInsets()
        preparePlayer()
        setupControls()
        setupControllerOverlay()
    }

    private fun enableEdgeToEdge() {
        window.decorView.systemUiVisibility = window.decorView.systemUiVisibility or
                (View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN)
    }

    private fun applyWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { view, insets ->
            val statusBars = insets.getInsets(WindowInsetsCompat.Type.statusBars())
            view.setPadding(0, statusBars.top, 0, statusBars.bottom)
            insets
        }
    }

    private fun preparePlayer() {
        vm.prepare(
            "https://bitmovin-a.akamaihd.net/content/art-of-motion_drm/mpds/11331.mpd",
            "https://cwip-shaka-proxy.appspot.com/no_auth"
        )

        lifecycleScope.launch {
            repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
                vm.player.collect { player ->
                    binding.playerView.player = player
                    addPlayerListener(player)
                }
            }
        }
    }

    private fun addPlayerListener(player: ExoPlayer?) {
        player?.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                binding.progressLoader.visibility =
                    if (playbackState == Player.STATE_BUFFERING) View.VISIBLE else View.GONE
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) binding.progressLoader.visibility = View.GONE
            }
        })
    }

    private fun setupControls() {
        binding.btnFullscreen.setOnClickListener { toggleFullscreen() }
        binding.btnResolution.setOnClickListener { showResolutionMenu(it) }
    }

    private fun setupControllerOverlay() {
        binding.playerView.setOnClickListener {
            if (binding.btnResolution.visibility == View.VISIBLE) hideControls()
            else showControls()
        }
        // Initially hide after delay
        showControls()
    }

    private fun showControls() {
        binding.btnResolution.visibility = View.VISIBLE
        binding.btnFullscreen.visibility = View.VISIBLE
        handler.removeCallbacks(hideControlsRunnable)
        handler.postDelayed(hideControlsRunnable, HIDE_DELAY)
    }

    private fun hideControls() {
        binding.btnResolution.visibility = View.GONE
        binding.btnFullscreen.visibility = View.GONE
    }

    private fun showResolutionMenu(anchor: View) {
        val popupMenu = PopupMenu(this, anchor)
        val tracks = vm.tracks.value
        tracks.forEachIndexed { index, track ->
            val label = if (track.height > 0) "${track.height}p" else "Auto"
            popupMenu.menu.add(0, index, index, label)
        }
        popupMenu.setOnMenuItemClickListener { menuItem ->
            val selectedTrack = tracks[menuItem.itemId]
            vm.selectTrack(selectedTrack)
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
            WindowInsetsControllerCompat(window, window.decorView).hide(WindowInsetsCompat.Type.systemBars())
            supportActionBar?.hide()
        } else {
            params.width = ViewGroup.LayoutParams.MATCH_PARENT
            params.height = 250.dpToPx()
            binding.playerView.layoutParams = params
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            WindowInsetsControllerCompat(window, window.decorView).show(WindowInsetsCompat.Type.systemBars())
            supportActionBar?.show()
        }
        binding.playerView.requestLayout()
    }

    fun Int.dpToPx(): Int = (this * resources.displayMetrics.density).toInt()

    override fun onStop() {
        super.onStop()
        binding.playerView.player?.playWhenReady = false
    }

    override fun onDestroy() {
        handler.removeCallbacks(hideControlsRunnable)
        binding.playerView.player = null
        super.onDestroy()
    }
}
