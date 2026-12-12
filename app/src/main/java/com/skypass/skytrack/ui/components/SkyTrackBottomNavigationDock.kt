package com.skypass.skytrack.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.skypass.skytrack.ui.theme.SkyTheme
import com.skypass.skytrack.ui.theme.SkyType

enum class SkyTrackNavTab {
    HOME,
    LEAVES,
    STATISTICS,
    PROFILE
}

/**
 * The bottom system navigation bar when it shows buttons (3-button or 2-button navigation).
 * With gesture navigation the bar isn't tappable, so this is empty and the layout is unchanged.
 */
val WindowInsets.Companion.buttonNavigationBar: WindowInsets
    @Composable get() = WindowInsets.tappableElement.only(WindowInsetsSides.Bottom)

/** Height of the button navigation bar, 0 with gesture navigation; add it to bottom padding */
@Composable
fun buttonNavigationBarHeight(): Dp = WindowInsets.buttonNavigationBar.asPaddingValues().calculateBottomPadding()

private data class NavItem(val tab: SkyTrackNavTab, val label: String, @DrawableRes val icon: Int)

private val navItems = listOf(
    NavItem(SkyTrackNavTab.HOME, "Home", SkyIcons.home),
    NavItem(SkyTrackNavTab.LEAVES, "Leave", SkyIcons.calendar),
    NavItem(SkyTrackNavTab.STATISTICS, "Monthly", SkyIcons.chart),
    NavItem(SkyTrackNavTab.PROFILE, "Profile", SkyIcons.user)
)

/**
 * Floating pill navigation from the design: the current tab is a red pill with its label,
 * the others show an icon over a small label.
 */
@Composable
fun SkyTrackBottomNavigationDock(
    currentTab: SkyTrackNavTab,
    modifier: Modifier = Modifier,
    onHomeClick: () -> Unit = {},
    onLeavesClick: () -> Unit = {},
    onAnalyticsClick: () -> Unit = {},
    onProfileClick: () -> Unit = {}
) {
    val c = SkyTheme.colors
    val shape = RoundedCornerShape(30.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.buttonNavigationBar)
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 400.dp)
                .fillMaxWidth()
                .height(60.dp)
                .shadow(20.dp, shape, ambientColor = Color(0x1A000000), spotColor = Color(0x1A000000))
                .clip(shape)
                .background(c.surface.copy(alpha = 0.94f))
                .border(1.dp, c.border, shape)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            navItems.forEach { item ->
                val onClick = when (item.tab) {
                    SkyTrackNavTab.HOME -> onHomeClick
                    SkyTrackNavTab.LEAVES -> onLeavesClick
                    SkyTrackNavTab.STATISTICS -> onAnalyticsClick
                    SkyTrackNavTab.PROFILE -> onProfileClick
                }
                if (item.tab == currentTab) {
                    Row(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(c.red)
                            .clickable(role = Role.Tab, onClick = onClick)
                            .padding(horizontal = 18.dp)
                            .animateContentSize(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SkyIcon(item.icon, c.onRed)
                        Spacer(Modifier.width(8.dp))
                        Text(item.label, style = SkyType.button14.copy(fontSize = SkyType.subtitle.fontSize), color = c.onRed)
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .width(66.dp)
                            .height(48.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Tab, onClick = onClick),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
                    ) {
                        SkyIcon(item.icon, c.text2, contentDescription = item.label)
                        Text(item.label, style = SkyType.tab, color = c.text2)
                    }
                }
            }
        }
    }
}
