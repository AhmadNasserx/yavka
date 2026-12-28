package app.legenda.widget

import android.content.Context
import app.legenda.core.data.AppGraph

object Widgets {
    /** Registers the refresh hook so every progress change also refreshes the widgets. */
    fun install(graph: AppGraph) {
        AppGraph.onProgressChanged = { context -> refresh(context) }
    }

    suspend fun refresh(context: Context) {
    }
}
