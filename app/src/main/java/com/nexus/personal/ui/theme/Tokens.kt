package com.nexus.personal.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
object NexusSpacing {
    val xxs: Dp = 4.dp
    val xs: Dp = 8.dp
    val sm: Dp = 12.dp
    val md: Dp = 16.dp
    val screenHorizontal: Dp = 20.dp
    val lg: Dp = 24.dp
    val xl: Dp = 32.dp
    val xxl: Dp = 48.dp
    val minTouchTarget: Dp = 48.dp
}

@Immutable
object NexusRadius {
    val xs: Dp = 6.dp
    val sm: Dp = 10.dp
    val md: Dp = 14.dp
    val lg: Dp = 20.dp
    val pill: Dp = 999.dp
}

@Immutable
object NexusBorder {
    val hairline: Dp = 1.dp
    val emphasis: Dp = 1.5.dp
}

@Immutable
object NexusElevation {
    val flat: Dp = 0.dp
    val subtle: Dp = 1.dp
    val overlay: Dp = 3.dp
}

@Immutable
object NexusIconSize {
    val xs: Dp = 14.dp
    val sm: Dp = 16.dp
    val md: Dp = 20.dp
    val lg: Dp = 24.dp
    val xl: Dp = 32.dp
}

val NexusShapes = Shapes(
    extraSmall = RoundedCornerShape(NexusRadius.xs),
    small = RoundedCornerShape(NexusRadius.sm),
    medium = RoundedCornerShape(NexusRadius.md),
    large = RoundedCornerShape(NexusRadius.lg),
    extraLarge = RoundedCornerShape(24.dp)
)
