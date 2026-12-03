package com.shtv.player

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.shtv.player.ui.HomeScreen
import com.shtv.player.ui.PlayerScreen
import com.shtv.player.ui.TvViewModel

private val StudioDarkColors = darkColorScheme(
    primary = Color(0xFFE11D48),
    onPrimary = Color.White,
    secondary = Color(0xFFFBBF24),
    onSecondary = Color(0xFF111318),
    background = Color(0xFF07090F),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF0E1320),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF131B2E),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF23304A)
)

private val StudioTypography = Typography(
    titleLarge = MaterialTheme.typography.titleLarge.copy(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 24.sp
    ),
    titleMedium = MaterialTheme.typography.titleMedium.copy(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp
    ),
    bodyLarge = MaterialTheme.typography.bodyLarge.copy(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp
    ),
    labelLarge = MaterialTheme.typography.labelLarge.copy(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp
    )
)

class MainActivity : ComponentActivity() {

    private val viewModel: TvViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(
                colorScheme = StudioDarkColors,
                typography = StudioTypography
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFF07090F)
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
