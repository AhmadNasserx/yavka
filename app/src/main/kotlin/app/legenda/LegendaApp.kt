package app.legenda

import android.app.Application
import app.legenda.core.data.AppGraph
import app.legenda.widget.Widgets

class LegendaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Widgets.install(AppGraph.get(this))
        Widgets.ensureRefreshScheduled(this)
    }
}
