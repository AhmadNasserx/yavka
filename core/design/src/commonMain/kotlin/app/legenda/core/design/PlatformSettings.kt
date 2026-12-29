package app.legenda.core.design

import androidx.compose.runtime.Composable

/** True when the system asks for less motion, for example when animations are switched off. */
@Composable
internal expect fun rememberSystemReduceMotion(): Boolean
