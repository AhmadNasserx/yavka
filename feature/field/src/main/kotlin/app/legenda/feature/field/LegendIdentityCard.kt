package app.legenda.feature.field

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.legenda.core.data.LegendProfile
import app.legenda.core.design.Lg
import app.legenda.core.design.LgIcon
import app.legenda.core.design.LgIconView
import app.legenda.core.design.RussianText
import app.legenda.core.engine.model.LegendPack
import app.legenda.core.engine.text.Ru
import app.legenda.feature.field.logic.LegendIdentity

/**
 * The cover identity as a document: a coloured band with the stage ink, a flat silhouette portrait, the details,
 * and a printed seal.
 */
@Composable
fun IdentityDocument(pack: LegendPack, profile: LegendProfile, ink: Color) {
    val colors = Lg.colors
    val town = LegendIdentity.townOf(profile, pack)?.ru ?: profile.townRu
    val job = LegendIdentity.jobOf(profile, pack)?.ru ?: profile.jobRu
    val full = "${profile.first} ${profile.patronymic} ${profile.surname}"
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.raised, Lg.shape.medium),
    ) {
        Box(modifier = Modifier.fillMaxWidth().background(colors.red, Lg.shape.medium).padding(horizontal = Lg.space.md, vertical = Lg.space.xs)) {
            Text("Legend", style = Lg.type.label, color = colors.onRed)
        }
        Row(modifier = Modifier.padding(Lg.space.md), verticalAlignment = Alignment.Top) {
            Portrait(ink = colors.ink, modifier = Modifier.size(76.dp).clip(Lg.shape.small).background(colors.primarySoft))
            Spacer(Modifier.width(Lg.space.md))
            Column(modifier = Modifier.weight(1f)) {
                RussianText(full, style = Lg.type.bodyStrong, color = colors.ink)
                Text(Ru.latin(full), style = Lg.type.small, color = colors.inkMuted)
                Spacer(Modifier.height(Lg.space.sm))
                DocumentField("Town", town)
                DocumentField("Work", job)
            }
            Seal(ink = colors.red)
        }
    }
}

@Composable
private fun DocumentField(label: String, value: String) {
    Column(modifier = Modifier.padding(bottom = Lg.space.xs)) {
        Text(label, style = Lg.type.small, color = Lg.colors.inkMuted)
        RussianText(value, style = Lg.type.bodyStrong, color = Lg.colors.ink)
    }
}

/** A flat head and shoulders in the ink, on the portrait ground. */
@Composable
private fun Portrait(ink: Color, modifier: Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawCircle(color = ink, radius = w * 0.2f, center = Offset(w / 2f, h * 0.38f))
        drawRoundRect(
            color = ink,
            topLeft = Offset(w * 0.14f, h * 0.62f),
            size = Size(w * 0.72f, h * 0.5f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.36f),
        )
    }
}

@Composable
private fun Seal(ink: Color) {
    Box(
        modifier = Modifier
            .size(56.dp)
            .border(2.dp, ink, CircleShape)
            .padding(4.dp)
            .border(1.dp, ink, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        LgIconView(icon = LgIcon.EYE, contentDescription = null, tint = ink)
    }
}
