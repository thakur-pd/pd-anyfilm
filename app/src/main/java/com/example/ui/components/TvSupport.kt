package com.example.ui.components

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.ui.theme.CinematicRed
import com.example.ui.theme.ObsidianDark
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

fun isTvDevice(context: Context): Boolean {
    if (BuildConfig.IS_TV) return true
    return try {
        val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
    } catch (_: Throwable) {
        false
    }
}

@Composable
fun rememberTvMode(): Boolean {
    val context = LocalContext.current
    return remember(context) { isTvDevice(context) }
}

/**
 * Adds crisp D-Pad focus scale and Crimson Red focus border for Android TV remotes,
 * while remaining completely transparent on touchscreens.
 */
fun Modifier.tvFocusable(
    cornerRadius: Dp = 10.dp,
    scaleOnFocus: Float = 1.06f,
    enabled: Boolean = true
): Modifier = composed {
    if (!enabled) return@composed this
    val isTv = rememberTvMode()
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused && isTv) scaleOnFocus else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "tv_focus_scale"
    )
    this
        .scale(scale)
        .onFocusChanged { isFocused = it.isFocused || it.hasFocus }
        .focusable()
        .then(
            if (isFocused && isTv) {
                Modifier.border(
                    width = 2.5.dp,
                    color = CinematicRed,
                    shape = RoundedCornerShape(cornerRadius)
                )
            } else {
                Modifier
            }
        )
}

private data class TvNavEntry(
    val id: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
fun TvSidebarRail(
    activeTab: String,
    isForceUpdateActive: Boolean,
    onSelectTab: (String) -> Unit
) {
    val items = remember(isForceUpdateActive) {
        if (isForceUpdateActive) {
            listOf(TvNavEntry("download", "Download", Icons.Filled.Download, Icons.Outlined.Download))
        } else {
            listOf(
                TvNavEntry("home", "Home", Icons.Filled.Home, Icons.Outlined.Home),
                TvNavEntry("search", "Search", Icons.Filled.Search, Icons.Outlined.Search),
                TvNavEntry("livetv", "Live TV", Icons.Filled.LiveTv, Icons.Outlined.LiveTv),
                TvNavEntry("download", "Download", Icons.Filled.Download, Icons.Outlined.Download),
                TvNavEntry("settings", "Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
            )
        }
    }

    Column(
        modifier = Modifier
            .width(104.dp)
            .fillMaxHeight()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A0608), ObsidianDark)
                )
            )
            .border(
                width = 1.dp,
                color = Color(0x26E50914)
            )
            .padding(vertical = 20.dp, horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_popup_logo),
            contentDescription = "Pd AnyFilm TV",
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
        )
        Text(
            text = "PD TV",
            color = CinematicRed,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.sp
        )

        Spacer(modifier = Modifier.height(10.dp))

        items.forEach { item ->
            val selected = activeTab == item.id
            var focused by remember { mutableStateOf(false) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        when {
                            focused -> Color(0x45E50914)
                            selected -> Color(0x2BE50914)
                            else -> Color.Transparent
                        }
                    )
                    .border(
                        width = if (focused) 2.dp else if (selected) 1.dp else 0.dp,
                        color = if (focused) CinematicRed else if (selected) Color(0x66E50914) else Color.Transparent,
                        shape = RoundedCornerShape(14.dp)
                    )
                    .onFocusChanged { focused = it.isFocused || it.hasFocus }
                    .focusable()
                    .clickable { onSelectTab(item.id) }
                    .padding(vertical = 10.dp, horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                    contentDescription = item.label,
                    tint = if (selected || focused) CinematicRed else TextSecondary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = item.label,
                    fontSize = 11.sp,
                    fontWeight = if (selected || focused) FontWeight.ExtraBold else FontWeight.SemiBold,
                    color = if (selected || focused) TextPrimary else TextSecondary
                )
            }
        }
    }
}
