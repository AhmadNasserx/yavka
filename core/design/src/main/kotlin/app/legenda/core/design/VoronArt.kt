package app.legenda.core.design

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.PathParser

internal class VoronLayer(val part: VoronPart, val color: Color, val path: Path)

private val parsedPaths = HashMap<String, Path>()

private fun parseLayers(specs: List<VoronLayerSpec>): List<VoronLayer> = specs.map { spec ->
    val path = parsedPaths.getOrPut(spec.d) { PathParser().parsePathString(spec.d).toPath() }
    VoronLayer(spec.part, spec.color, path)
}

internal val voronIdleArt: List<VoronLayer> by lazy { parseLayers(voronIdleLayers) }

internal val voronTalkArt: List<VoronLayer> by lazy { parseLayers(voronTalkLayers) }

internal val voronGladArt: List<VoronLayer> by lazy { parseLayers(voronGladLayers) }

internal val voronAlertArt: List<VoronLayer> by lazy { parseLayers(voronAlertLayers) }

internal val voronAsleepArt: List<VoronLayer> by lazy { parseLayers(voronAsleepLayers) }

/** The talk mood with its open beak swapped for the idle closed beak. */
internal val voronTalkClosedArt: List<VoronLayer> by lazy {
    val closedBeak = voronIdleArt.first { it.part == VoronPart.BEAK_BOTTOM }
    voronTalkArt.mapNotNull { layer ->
        when (layer.part) {
            VoronPart.MOUTH -> closedBeak
            VoronPart.TONGUE -> null
            else -> layer
        }
    }
}
