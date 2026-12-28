package app.legenda.feature.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.unit.dp
import app.legenda.core.design.Lg
import app.legenda.core.design.LgIcon
import app.legenda.core.design.LgIconView
import app.legenda.core.design.RussianText
import app.legenda.core.design.Voron
import app.legenda.core.design.VoronMood
import app.legenda.core.engine.text.Ru

/**
 * The cover as an identity document: a coloured band with the Russian title and a raven emblem,
 * a photo field with a flat portrait, a printed seal over the photo corner, and a faint dot print.
 * Text stacks vertically and wraps, so it stays readable at font scale 2.
 */
@Composable
fun IdentityCard(
    first: String,
    patronymic: String,
    surname: String,
    gender: String,
    townRu: String,
    townEn: String,
    jobRu: String,
    jobEn: String,
    modifier: Modifier = Modifier,
) {
    val colors = Lg.colors
    val female = gender == "f"
    val dots = colors.line
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(Lg.shape.medium)
            .background(colors.raised)
            .border(1.5.dp, colors.line, Lg.shape.medium)
            .drawBehind { dotPrint(dots) },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.primary)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RussianText(
                "Удостовере́ние",
                style = Lg.type.label,
                color = colors.onPrimary,
                modifier = Modifier.weight(1f),
            )
            Voron(mood = VoronMood.IDLE, modifier = Modifier.size(32.dp), interactive = false)
        }
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .size(width = 96.dp, height = 120.dp)
                    .clip(Lg.shape.small)
                    .background(colors.primarySoft),
            ) {
                Canvas(modifier = Modifier.matchParentSize()) { portrait(female, colors.inkMuted) }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 14.dp, y = 14.dp)
                        .size(46.dp)
                        .border(2.dp, colors.red, CircleShape)
                        .background(colors.raised, CircleShape)
                        .border(1.dp, colors.red, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    LgIconView(icon = LgIcon.STAR, contentDescription = null, tint = colors.red, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Lg.space.xs)) {
                Text(if (female) "Female cover" else "Male cover", style = Lg.type.label, color = colors.inkMuted)
                RussianText(surname, style = Lg.type.title, color = colors.ink)
                RussianText("$first $patronymic", style = Lg.type.bodyStrong, color = colors.ink)
                Text(
                    "${Ru.latin(first)} ${Ru.latin(patronymic)} ${Ru.latin(surname)}",
                    style = Lg.type.small,
                    color = colors.inkMuted,
                )
            }
        }
        Column(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(Lg.space.xs),
        ) {
            IdentityRow("Town", townRu, townEn)
            IdentityRow("Job", jobRu, jobEn)
        }
    }
}

@Composable
private fun IdentityRow(label: String, ru: String, en: String) {
    val colors = Lg.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = Lg.type.small, color = colors.inkMuted, modifier = Modifier.width(44.dp))
        RussianText(ru, style = Lg.type.bodyStrong, color = colors.ink)
        Spacer(Modifier.width(Lg.space.sm))
        Text(en, style = Lg.type.small, color = colors.inkMuted)
    }
}

/** A flat silhouette: a head and shoulders, with long hair behind the head for the female cover. */
private fun DrawScope.portrait(female: Boolean, ink: Color) {
    val w = size.width
    val h = size.height
    if (female) {
        drawOval(ink, topLeft = Offset(w * 0.2f, h * 0.14f), size = Size(w * 0.6f, h * 0.56f))
    }
    drawCircle(ink, radius = w * 0.2f, center = Offset(w / 2f, h * 0.42f))
    drawOval(ink, topLeft = Offset(w * 0.08f, h * 0.68f), size = Size(w * 0.84f, h * 0.6f))
}

private fun DrawScope.dotPrint(color: Color) {
    val step = 14.dp.toPx()
    val radius = 1.dp.toPx()
    var y = step / 2f
    while (y < size.height) {
        var x = step / 2f
        while (x < size.width) {
            drawCircle(color.copy(alpha = 0.35f), radius = radius, center = Offset(x, y))
            x += step
        }
        y += step
    }
}
