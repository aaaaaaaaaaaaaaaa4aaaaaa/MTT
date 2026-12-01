package com.charlietaff.mytalkingtaff

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.charlietaff.mytalkingtaff.ui.screenFilter
import com.charlietaff.mytalkingtaff.ui.screens.ChessScreen
import com.charlietaff.mytalkingtaff.ui.screens.HomeScreen
import com.charlietaff.mytalkingtaff.ui.screens.OracleScreen
import com.charlietaff.mytalkingtaff.ui.screens.PenaltyScreen
import com.charlietaff.mytalkingtaff.ui.screens.ShopScreen
import com.charlietaff.mytalkingtaff.ui.screens.TerminalScreen
import com.charlietaff.mytalkingtaff.ui.theme.TaffColors
import kotlinx.coroutines.delay

enum class Dest(val label: String, val icon: String) {
    DEN("Den", "🦊"),
    CHESS("Chess", "♞︎"),
    ORACLE("8-Ball", "🎱"),
    PENS("Pens", "⚽"),
    TERMINAL("Kali", ">_"),
    SHOP("Shop", "🛒"),
}

@Composable
fun TaffApp(vm: TaffViewModel) {
    val player by vm.player.collectAsStateWithLifecycle()
    var dest by rememberSaveable { mutableStateOf(Dest.DEN) }
    var toast by remember { mutableStateOf<Toast?>(null) }

    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) vm.setVoiceEcho(true)
        vm.onMicPermissionResult(granted)
    }
    val requestMic = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) }

    LaunchedEffect(Unit) {
        vm.toasts.collect { t ->
            toast = t
            delay(2600)
            toast = null
        }
    }

    Scaffold(
        modifier = Modifier.screenFilter(player.screenFilter),
        containerColor = TaffColors.Night,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF070B18), tonalElevation = 0.dp) {
                Dest.entries.forEach { d ->
                    NavigationBarItem(
                        selected = dest == d,
                        onClick = {
                            if (dest != d) {
                                dest = d
                                vm.sfx.play(com.charlietaff.mytalkingtaff.audio.Sfx.CLACK, 0.4f)
                            }
                        },
                        icon = { Text(d.icon, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = if (d == Dest.TERMINAL) TaffColors.Kali else Color.Unspecified) },
                        label = { Text(d.label, fontSize = 11.sp, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = TaffColors.Blue.copy(alpha = 0.35f),
                            selectedTextColor = Color.White,
                            unselectedTextColor = TaffColors.Muted,
                        ),
                    )
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (dest) {
                Dest.DEN -> HomeScreen(vm, requestMic)
                Dest.CHESS -> ChessScreen(vm)
                Dest.ORACLE -> OracleScreen(vm)
                Dest.PENS -> PenaltyScreen(vm)
                Dest.TERMINAL -> TerminalScreen(vm)
                Dest.SHOP -> ShopScreen(vm)
            }
            AnimatedVisibility(
                visible = toast != null,
                enter = slideInVertically { -it } + fadeIn(),
                exit = slideOutVertically { -it } + fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp),
            ) {
                val t = toast
                if (t != null) ToastCard(t)
            }
        }
    }
}

@Composable
private fun ToastCard(t: Toast) {
    Row(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xF0101830))
            .border(1.dp, TaffColors.Gold.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(t.emoji, fontSize = 26.sp)
        Spacer(Modifier.width(10.dp))
        Column {
            Text(t.title, color = TaffColors.Gold, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(t.body, color = Color.White, fontSize = 12.sp)
        }
    }
}
