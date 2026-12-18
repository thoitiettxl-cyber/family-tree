package com.familytree.app.ui.glass

import top.yukonga.miuix.kmp.blur.highlight.Highlight

/** Shared tunables for the liquid-glass navigation bar. */
object GlassTokens {
    const val VIBRANCY = 1.5f
    const val BLUR_RADIUS_DP = 4.5f
    const val LENS_HEIGHT_DP = 24f
    const val LENS_AMOUNT_DP = 24f
    const val CHROMATIC_ABERRATION = 0.15f
    const val EFFECT_PADDING_DP = 40f
    const val NAV_BAR_HEIGHT_DP = 72f
    const val NAV_BAR_BOTTOM_MARGIN_DP = 12f
    const val NAV_BAR_HORIZONTAL_MARGIN_DP = 16f
    const val NAV_CORNER_RADIUS_DP = 32f

    /** Cached edge highlights so the effects/highlight lambdas do not allocate. */
    val NAV_HIGHLIGHT_LIGHT: Highlight = Highlight.GlassStrokeMiddleLight
    val NAV_HIGHLIGHT_DARK: Highlight = Highlight.GlassStrokeMiddleDark
}
