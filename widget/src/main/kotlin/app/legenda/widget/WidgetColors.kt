package app.legenda.widget

import androidx.glance.unit.ColorProvider

/** Colours from docs/ui.md. The values-night resources supply the dark variants. */
internal object WidgetColors {
    private val stageColors = listOf(
        R.color.widget_stage_1,
        R.color.widget_stage_2,
        R.color.widget_stage_3,
        R.color.widget_stage_4,
        R.color.widget_stage_5,
    )

    val surface = ColorProvider(R.color.widget_surface)
    val raised = ColorProvider(R.color.widget_raised)
    val ink = ColorProvider(R.color.widget_ink)
    val inkMuted = ColorProvider(R.color.widget_ink_muted)
    val line = ColorProvider(R.color.widget_line)
    val primary = ColorProvider(R.color.widget_primary)
    val primaryEdge = ColorProvider(R.color.widget_primary_edge)
    val onPrimary = ColorProvider(R.color.widget_on_primary)
    val good = ColorProvider(R.color.widget_good)
    val mustard = ColorProvider(R.color.widget_mustard)
    val poster = ColorProvider(R.color.widget_poster)
    val onPoster = ColorProvider(R.color.widget_on_poster)
    val redEdge = ColorProvider(R.color.widget_red_edge)
    val redSoft = ColorProvider(R.color.widget_red_soft)

    fun stage(stage: Int): ColorProvider =
        ColorProvider(stageColors[(stage - 1).coerceIn(stageColors.indices)])
}
