package com.familytree.app.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.familytree.app.ui.theme.HeirloomColors

/** Opaque fallback navigation bar used when the glass effect is disabled. */
@Composable
fun SimpleNavBar(
    items: List<NavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val container = if (isDark) HeirloomColors.NightSurface else HeirloomColors.PineDark
    val cream = HeirloomColors.Cream

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(GlassTokens.NAV_BAR_HEIGHT_DP.dp)
            .testTag("simple_nav_bar")
            .clip(NavBarShape)
            .background(container)
            .border(1.dp, cream.copy(alpha = 0.16f), NavBarShape),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.06f),
                            Color.Transparent,
                        ),
                    ),
                ),
        )
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEachIndexed { index, item ->
                NavBarTab(
                    item = item,
                    selected = index == selectedIndex,
                    onClick = { onSelect(index) },
                    modifier = Modifier.weight(1f),
                    selectedPillColor = HeirloomColors.Amber,
                    selectedContentColor = HeirloomColors.Ink,
                    unselectedContentColor = cream.copy(alpha = 0.90f),
                    labelShadow = NavLabelShadow,
                )
            }
        }
    }
}
