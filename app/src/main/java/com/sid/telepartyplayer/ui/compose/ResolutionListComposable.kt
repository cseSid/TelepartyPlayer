import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.sid.telepartyplayer.model.VideoTrack
import com.sid.telepartyplayer.ui.viewmodel.PlayerViewModel
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState

@Composable
fun ResolutionRowComposable(vm: PlayerViewModel) {
    val tracks by vm.tracks.collectAsState()
    var selectedTrack by remember { mutableStateOf<VideoTrack?>(null) }

    Column(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
        Text(
            text = "Available Resolutions",
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tracks.forEach { track ->
                val isSelected = track == selectedTrack
                Text(
                    text = if (track.height > 0) "${track.height}p" else "Auto",
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .background(
                            color = if (isSelected) MaterialTheme.colorScheme.primary else Color.LightGray,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable {
                            selectedTrack = track
                            vm.selectTrack(track)
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    color = if (isSelected) Color.White else Color.Black
                )
            }
        }
    }
}
