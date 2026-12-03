package me.dizzykitty3.androidtoolkitty.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val defaultTypography = Typography()

private val baseTypography = defaultTypography.copy(
    titleLarge = defaultTypography.titleLarge.copy(fontWeight = FontWeight.Medium),
    titleMedium = defaultTypography.titleMedium.copy(fontSize = 18.sp, lineHeight = 24.sp),
    titleSmall = defaultTypography.titleSmall.copy(fontSize = 16.sp, lineHeight = 24.sp),
)

val AppTypography = baseTypography.copy(
    titleLargeEmphasized = baseTypography.titleLarge.copy(fontWeight = FontWeight.Bold),
    titleMediumEmphasized = baseTypography.titleMedium.copy(fontWeight = FontWeight.Bold),
    titleSmallEmphasized = baseTypography.titleSmall.copy(fontWeight = FontWeight.Bold),
)
