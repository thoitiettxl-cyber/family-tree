package com.familytree.app.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.familytree.app.ui.theme.HeirloomColors
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.blur
import top.yukonga.miuix.kmp.blur.drawBackdrop

/** One destination in the bottom navigation bar. */
data class NavItem(
    val label: String,
    val icon: ImageVector,
    val testTag: String,
)

internal val NavBarShape = RoundedCornerShape(GlassTokens.NAV_CORNER_RADIUS_DP.dp)
internal val NavTabShape = RoundedCornerShape(26.dp)
internal val NavLabelShadow = Shadow(
    color = Color.Black.copy(alpha = 0.38f),
    offset = Offset(0f, 1f),
    blurRadius = 2f,
)
internal val NoLabelShadow = Shadow(
    color = Color.Transparent,
    offset = Offset.Zero,
    blurRadius = 0f,
)

@Composable
internal fun NavBarTab(
    item: NavItem,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectedPillColor: Color,
    selectedContentColor: Color,
    unselectedContentColor: Color,
    labelShadow: Shadow,
) {
    val contentColor = if (selected) selectedContentColor else unselectedContentColor
    val effectiveShadow = if (selected) NoLabelShadow else labelShadow
    Box(
        modifier = modifier
            .fillMaxHeight()
            .heightIn(min = 64.dp)
            .widthIn(min = 48.dp)
            .padding(horizontal = 2.dp)
            .clip(NavTabShape)
            .then(
                if (selected) {
                    Modifier
                        .background(selectedPillColor, NavTabShape)
                        .border(
                            width = 1.dp,
                            color = Color.White.copy(alpha = 0.42f),
                            shape = NavTabShape,
                        )
                } else {
                    Modifier
                },
            )
            .testTag(item.testTag)
            .semantics(mergeDescendants = true) {
                role = Role.Tab
                this.selected = selected
                contentDescription = item.label
            }
            .clickable(role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 4.dp),
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = item.label,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(
                    fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    shadow = effectiveShadow,
                ),
            )
        }
    }
}

@Composable
fun LiquidGlassNavBar(
    backdrop: Backdrop,
    items: List<NavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val lensPaddingPx = remember(density) { with(density) { GlassTokens.EFFECT_PADDING_DP.dp.toPx() } }
    val blurPx = remember(density) { with(density) { GlassTokens.BLUR_RADIUS_DP.dp.toPx() } }
    val lensHeightPx = remember(density) { with(density) { GlassTokens.LENS_HEIGHT_DP.dp.toPx() } }
    val lensAmountPx = remember(density) { with(density) { GlassTokens.LENS_AMOUNT_DP.dp.toPx() } }
    val isDark = colors.background.luminance() < 0.5f
    // Deep botanical glass tint: dark enough to read cream labels on bright screens,
    // translucent enough that the lens/blur remain visible and edges never go black.
    val surfaceTint = if (isDark) {
        HeirloomColors.NightSurface.copy(alpha = 0.60f)
    } else {
        HeirloomColors.DeepPine.copy(alpha = 0.46f)
    }
    val selectedPillColor = HeirloomColors.Amber.copy(alpha = 0.95f)
    val selectedContentColor = HeirloomColors.Ink
    val unselectedContentColor = if (isDark) {
        HeirloomColors.Cream.copy(alpha = 0.90f)
    } else {
        HeirloomColors.Ink
    }
    val labelShadow = if (isDark) NavLabelShadow else NoLabelShadow
    val navHighlight = if (isDark) {
        GlassTokens.NAV_HIGHLIGHT_DARK
    } else {
        GlassTokens.NAV_HIGHLIGHT_LIGHT
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(GlassTokens.NAV_BAR_HEIGHT_DP.dp)
            .testTag("glass_nav_bar")
            .drawBackdrop(
                backdrop = backdrop,
                shape = { NavBarShape },
                effects = {
                    padding = maxOf(padding, lensPaddingPx)
                    vibrancy()
                    blur(blurPx, blurPx)
                    lens(
                        refractionHeight = lensHeightPx,
                        refractionAmount = lensAmountPx,
                        chromaticAberration = GlassTokens.CHROMATIC_ABERRATION,
                    )
                },
                highlight = { navHighlight },
                onDrawSurface = { drawRect(surfaceTint) },
            )
            .clip(NavBarShape),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.16f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.08f),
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
                    selectedPillColor = selectedPillColor,
                    selectedContentColor = selectedContentColor,
                    unselectedContentColor = unselectedContentColor,
                    labelShadow = labelShadow,
                )
            }
        }
    }
}
