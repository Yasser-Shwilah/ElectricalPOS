package com.hassani.electricalpos.electrical_pos_mobile.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hassani.electricalpos.electrical_pos_mobile.core.LocalReducedMotion
import com.hassani.electricalpos.electrical_pos_mobile.theme.LocalPosSemanticColors
import com.kyant.capsule.ContinuousRoundedRectangle
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.ui.GlasmioButton
import io.github.neoruaa.glasmio.ui.GlasmioButtonSize
import kotlinx.coroutines.delay

/**
 * Delays skeleton rendering by [delayMs] so ultra-fast responses never flash loading placeholders.
 */
@Composable
fun rememberDelayedSkeletonVisibility(isLoading: Boolean, delayMs: Long = 180L): Boolean {
    var show by remember { mutableStateOf(false) }
    LaunchedEffect(isLoading) {
        if (isLoading) {
            delay(delayMs)
            show = true
        } else {
            show = false
        }
    }
    return isLoading && show
}

@Composable
fun rememberPosShimmerBrush(): Brush {
    val semantic = LocalPosSemanticColors.current
    val isDark = semantic.isDark
    val reducedMotion = LocalReducedMotion.current
    val base = if (isDark) semantic.glass.chipSurfaceSubtle else semantic.glass.barTrack
    val highlight = if (isDark) Color(0x36FFFFFF) else Color(0x2EFFFFFF)

    if (reducedMotion) {
        return remember(isDark) {
            Brush.linearGradient(listOf(base, base))
        }
    }

    val transition = rememberInfiniteTransition(label = "pos_skeleton_shimmer")
    val shift by transition.animateFloat(
        initialValue = -320f,
        targetValue = 980f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1280, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmer_shift",
    )

    return Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(shift, 0f),
        end = Offset(shift + 320f, 180f),
    )
}

@Composable
fun PosSkeletonBlock(
    modifier: Modifier = Modifier,
    brush: Brush = rememberPosShimmerBrush(),
    shape: Shape = ContinuousRoundedRectangle(com.hassani.electricalpos.electrical_pos_mobile.theme.PosRadii.xs),
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(brush),
    )
}

/**
 * Exact layout-matched skeleton for DashboardScreen (Hero card + 2x2 KPIs + chart placeholder)
 * so zero layout shift occurs when real financial data arrives.
 */
@Composable
fun DashboardSkeletonSection(modifier: Modifier = Modifier) {
    val brush = rememberPosShimmerBrush()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = "جارٍ تحميل مؤشرات لوحة التحكم" },
        verticalArrangement = Arrangement.spacedBy(com.hassani.electricalpos.electrical_pos_mobile.theme.PosSpacing.lg),
    ) {
        PosFrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 28.dp) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        PosSkeletonBlock(Modifier.size(46.dp), brush, ContinuousRoundedRectangle(14.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            PosSkeletonBlock(Modifier.width(92.dp).height(14.dp), brush)
                            PosSkeletonBlock(Modifier.width(126.dp).height(10.dp), brush)
                        }
                    }
                    PosSkeletonBlock(Modifier.width(96.dp).height(24.dp), brush, CircleShape)
                }
                Spacer(Modifier.height(2.dp))
                PosSkeletonBlock(Modifier.width(178.dp).height(34.dp), brush)
                PosSkeletonBlock(Modifier.width(132.dp).height(14.dp), brush)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PosSkeletonBlock(Modifier.width(94.dp).height(24.dp), brush, CircleShape)
                    PosSkeletonBlock(Modifier.width(78.dp).height(24.dp), brush, CircleShape)
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    repeat(2) {
                        PosFrostedCard(modifier = Modifier.weight(1f), cornerRadius = 24.dp) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    PosSkeletonBlock(Modifier.width(72.dp).height(12.dp), brush)
                                    PosSkeletonBlock(Modifier.size(30.dp), brush, ContinuousRoundedRectangle(9.dp))
                                }
                                PosSkeletonBlock(Modifier.width(96.dp).height(24.dp), brush)
                                PosSkeletonBlock(Modifier.width(110.dp).height(11.dp), brush)
                            }
                        }
                    }
                }
            }
        }

        PosFrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 26.dp) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PosSkeletonBlock(Modifier.width(180.dp).height(16.dp), brush)
                PosSkeletonBlock(Modifier.width(140.dp).height(11.dp), brush)
                Spacer(Modifier.height(4.dp))
                PosSkeletonBlock(Modifier.fillMaxWidth().height(150.dp), brush, ContinuousRoundedRectangle(16.dp))
            }
        }
    }
}

/**
 * Grouped list-row skeleton matching CatalogScreen, InvoicesSheet, PurchasesSheet, CashbookSheet, and ShopExpensesSheet.
 */
@Composable
fun PosListRowsSkeleton(
    rowCount: Int = 5,
    modifier: Modifier = Modifier,
    rowVerticalPadding: Dp = 13.dp,
) {
    val brush = rememberPosShimmerBrush()
    Column(modifier = modifier.fillMaxWidth()) {
        repeat(rowCount) { idx ->
            PosLazyGroupedCardItem(
                isFirst = idx == 0,
                isLast = idx == rowCount - 1,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = rowVerticalPadding),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PosSkeletonBlock(Modifier.size(38.dp), brush, ContinuousRoundedRectangle(12.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        PosSkeletonBlock(Modifier.fillMaxWidth(0.68f).height(14.dp), brush)
                        PosSkeletonBlock(Modifier.fillMaxWidth(0.45f).height(10.dp), brush)
                    }
                    Spacer(Modifier.width(12.dp))
                    PosSkeletonBlock(Modifier.width(62.dp).height(22.dp), brush, CircleShape)
                }
            }
        }
    }
}

/**
 * Skeleton placeholder matching ReportsSheet summary cards & grouped breakdowns.
 */
@Composable
fun ReportsSkeletonSection(modifier: Modifier = Modifier) {
    val brush = rememberPosShimmerBrush()
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PosFrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                repeat(5) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        PosSkeletonBlock(Modifier.width(136.dp).height(13.dp), brush)
                        PosSkeletonBlock(Modifier.width(84.dp).height(14.dp), brush)
                    }
                }
            }
        }
        PosFrostedCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                repeat(2) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        PosSkeletonBlock(Modifier.width(148.dp).height(13.dp), brush)
                        PosSkeletonBlock(Modifier.width(74.dp).height(13.dp), brush)
                    }
                }
            }
        }
    }
}

/**
 * Consistent glass error & retry card used whenever remote loading fails.
 */
@Composable
fun PosErrorRetryCard(
    title: String,
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = GlasmioTheme.colors
    val semantic = LocalPosSemanticColors.current
    PosFrostedCard(modifier = modifier.fillMaxWidth(), cornerRadius = 24.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            GlassIconBadge(
                systemName = "wifi.exclamationmark",
                tint = semantic.danger,
                background = semantic.dangerSoft,
                sizeDp = 46,
            )
            Text(
                text = title,
                style = GlasmioTheme.typography.titleMedium.copy(
                    color = colors.content,
                    fontWeight = FontWeight.Bold,
                ),
                textAlign = TextAlign.Center,
            )
            Text(
                text = message,
                style = GlasmioTheme.typography.bodySmall.copy(
                    color = colors.secondaryContent,
                    lineHeight = 20.sp,
                ),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(2.dp))
            GlasmioButton(
                onClick = onRetry,
                size = GlasmioButtonSize.Medium,
                emphasis = GlassEmphasis.Regular,
            ) {
                SfIcon("arrow.clockwise", null, tint = semantic.accent, size = 15.dp)
                Spacer(Modifier.width(6.dp))
                Text("إعادة المحاولة", color = semantic.accent, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
