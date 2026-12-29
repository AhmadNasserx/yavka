package app.legenda.core.engine.model

import kotlinx.serialization.Serializable

/** Content of content/extras/tray.json (Kim's Game). */
@Serializable
data class TrayPack(val sets: List<TraySet>)

@Serializable
data class TraySet(val id: String, val title: String, val cefr: String, val items: List<TrayItem>)

@Serializable
data class TrayItem(val ru: String, val en: String, val emoji: String)
