package com.sid.telepartyplayer.ui


import ResolutionRowComposable
import android.content.pm.ActivityInfo
import android.os.Bundle
import android.view.View
import android.view.ViewGroup

import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.lifecycle.lifecycleScope
import com.sid.telepartyplayer.databinding.ActivityMainBinding
import com.sid.telepartyplayer.ui.viewmodel.PlayerViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private val vm: PlayerViewModel by viewModels()
    private lateinit var binding: ActivityMainBinding
    private var isFullscreen = false

    private val manifestUrl =
        "https://bitmovin-a.akamaihd.net/content/art-of-motion_drm/mpds/11331.mpd"
    private val licenseUrl = "https://cwip-shaka-proxy.appspot.com/no_auth"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Edge-to-edge insets
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.updatePadding(
                left = systemBars.left,
                top = systemBars.top,
                right = systemBars.right,
                bottom = systemBars.bottom
            )
            insets
        }

        // Prepare player
        vm.prepare(manifestUrl, licenseUrl)

        // Observe player
        lifecycleScope.launch {
            vm.player.collectLatest { player ->
                binding.playerView.player = player
            }
        }

        // Compose resolution selector
        // Compose resolution selector
        binding.composeResolutionList.setContent {
           Surface {
               ResolutionRowComposable(vm)
            }
        }
        binding.btnFullscreen.setOnClickListener {
            toggleFullscreen()
        }


        // Error observer
        lifecycleScope.launch {
            vm.error.collectLatest { err ->
                if (!err.isNullOrEmpty()) {
                    Toast.makeText(this@MainActivity, "Error: $err", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun toggleFullscreen() {
        isFullscreen = !isFullscreen

        if (isFullscreen) {
            // Expand PlayerView
            binding.playerView.layoutParams.height = ViewGroup.LayoutParams.MATCH_PARENT
            binding.playerView.layoutParams.width = ViewGroup.LayoutParams.MATCH_PARENT
            binding.composeResolutionList.visibility = View.GONE

            // Landscape
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE

            // Hide status bar and nav bar
            window.decorView.systemUiVisibility = (
                    View.SYSTEM_UI_FLAG_FULLSCREEN or
                            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    )
            supportActionBar?.hide()
        } else {
            // Restore PlayerView size
            binding.playerView.layoutParams.height = 250.dpToPx()
            binding.playerView.layoutParams.width = ViewGroup.LayoutParams.MATCH_PARENT
            binding.composeResolutionList.visibility = View.VISIBLE

            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_VISIBLE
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

    private fun enableEdgeToEdge() {
        window.decorView.systemUiVisibility =
            window.decorView.systemUiVisibility or
                    (View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN)
    }
}
