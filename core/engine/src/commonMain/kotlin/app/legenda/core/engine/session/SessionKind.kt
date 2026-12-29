package app.legenda.core.engine.session

import kotlinx.serialization.Serializable

@Serializable
enum class SessionKind { LESSON, REVIEW, QUICK, DRILL, LISTENING, EXAM }
