package com.familytree.app.ui.glass

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Height reserved at the bottom of scrollable content so items clear the floating nav bar. */
@Composable
fun rememberNavBarBottomPadding(): Dp {
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return GlassTokens.NAV_BAR_HEIGHT_DP.dp +
        GlassTokens.NAV_BAR_BOTTOM_MARGIN_DP.dp +
        navInset
}

@Composable
fun rememberNavBarBottomPaddingPx(): Float {
    val padding = rememberNavBarBottomPadding()
    val density = LocalDensity.current
    return with(density) { padding.toPx() }
}
