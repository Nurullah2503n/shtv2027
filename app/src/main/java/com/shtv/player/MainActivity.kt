package com.shtv.player

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.shtv.player.ui.HomeScreen
import com.shtv.player.ui.PlayerScreen
import com.shtv.player.ui.TvViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: TvViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val playingItem = viewModel.currentPlayingItem
                    if (playingItem != null) {
                        PlayerScreen(
                            item = playingItem,
                            channelList = viewModel.currentPlayableList(),
                            onSelectChannel = { selected -> viewModel.playItem(selected) },
                            onNextChannel = { viewModel.playNextChannel() },
                            onPreviousChannel = { viewModel.playPreviousChannel() },
                            onSelectByNumber = { number -> viewModel.playByNumber(number) },
                            onClose = { viewModel.closePlayer() }
                        )
                    } else {
                        HomeScreen(viewModel = viewModel)
                    }
                }
            }
        }
    }
}
