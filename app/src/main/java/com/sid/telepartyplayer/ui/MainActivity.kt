package com.sid.telepartyplayer.ui



import android.content.pm.ActivityInfo
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.PopupMenu
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.sid.telepartyplayer.R
import com.sid.telepartyplayer.databinding.ActivityMainBinding
import com.sid.telepartyplayer.ui.viewmodel.PlayerViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch


@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val vm: PlayerViewModel by viewModels()
    private var isFullscreen = false

    private val manifestUrl = "https://bitmovin-a.akamaihd.net/content/art-of-motion_drm/mpds/11331.mpd"
    private val licenseUrl = "https://cwip-shaka-proxy.appspot.com/no_auth"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { view, insets ->
            val statusBars = insets.getInsets(WindowInsetsCompat.Type.statusBars())
            view.setPadding(0, statusBars.top, 0, statusBars.bottom)
            insets
        }

        preparePlayer()
        setupControls()
        setupControllerOverlay()
    }

    private fun preparePlayer() {
        vm.prepare(manifestUrl, licenseUrl)

        lifecycleScope.launch {
            vm.player.collectLatest { player ->
                binding.playerView.player = player
            }
        }
    }


    private fun setupControls() {
        binding.btnFullscreen.setOnClickListener { toggleFullscreen() }
        binding.btnResolution.setOnClickListener { showResolutionMenu(it) }
    }

    private fun setupControllerOverlay() {
        val controls = listOf(binding.btnResolution, binding.btnFullscreen)

        // Initially hide after 3 sec
        hideControls(controls)

        // Toggle controls on player tap
        binding.playerView.setOnClickListener {
            if (controls.first().visibility == View.VISIBLE) {
                hideControls(controls)
            } else {
                showControls(controls)
            }
        }
    }

    private fun showControls(controls: List<View>) {
        controls.forEach { it.visibility = View.VISIBLE }
        // Auto-hide after 3 seconds
        binding.playerView.removeCallbacks(hideRunnable)
        binding.playerView.postDelayed(hideRunnable, 3000)
    }

    private fun hideControls(controls: List<View>) {
        controls.forEach { it.visibility = View.GONE }
    }

    private val hideRunnable = Runnable {
        hideControls(listOf(binding.btnResolution, binding.btnFullscreen))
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
            // Fill parent
            params.width = ViewGroup.LayoutParams.MATCH_PARENT
            params.height = ViewGroup.LayoutParams.MATCH_PARENT
            binding.playerView.layoutParams = params

            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE

            // Hide status & nav bars
            WindowInsetsControllerCompat(window, window.decorView).let { controller ->
                controller.hide(WindowInsetsCompat.Type.systemBars())
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }

            supportActionBar?.hide()

        } else {
            // Restore default size
            params.width = ViewGroup.LayoutParams.MATCH_PARENT
            params.height = 250.dpToPx()
            binding.playerView.layoutParams = params

            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED

            // Show system UI
            WindowInsetsControllerCompat(window, window.decorView)
                .show(WindowInsetsCompat.Type.systemBars())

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
        super.onDestroy()
        binding.playerView.player = null
    }
}

