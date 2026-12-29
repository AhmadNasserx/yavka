package app.legenda.core.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled

@Composable
internal actual fun rememberSystemReduceMotion(): Boolean = remember { UIAccessibilityIsReduceMotionEnabled() }
