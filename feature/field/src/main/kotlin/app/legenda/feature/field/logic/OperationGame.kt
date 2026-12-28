package app.legenda.feature.field.logic

import app.legenda.core.engine.model.Node
import app.legenda.core.engine.model.Operation
import app.legenda.core.engine.model.Reply
import kotlin.random.Random

enum class Quality(val points: Int) {
    GOOD(0), OK(-10), BAD(-30);

    companion object {
        fun of(value: String): Quality = entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: BAD
    }
}

enum class CoverState {
    SOLID, THIN, BLOWN;

    companion object {
        const val SOLID_AT = 70
        const val THIN_AT = 30

        fun of(cover: Int): CoverState = when {
            cover >= SOLID_AT -> SOLID
            cover >= THIN_AT -> THIN
            else -> BLOWN
        }
    }
}

enum class SceneEnd { CLEAN, THIN, BLOWN }

data class ChatEntry(
    val npc: Boolean,
    val nodeId: String?,
    val ru: String,
    val en: String,
    val quality: Quality? = null,
    val feedback: String? = null,
)

/**
 * A cover conversation. The NPC speaks from a node; the learner picks one of three replies, shown in a
 * stable shuffled order for that node. The scene ends at a missing node or the END marker, or when the cover is gone.
 */
data class OperationGame(
    val unitId: String,
    val operation: Operation,
    val nodeId: String?,
    val cover: Int,
    val chat: List<ChatEntry>,
    val replies: Int = 0,
    val good: Int = 0,
    val goodRun: Int = 0,
    val bestCombo: Int = 0,
    val revealed: Set<String> = emptySet(),
    val end: SceneEnd? = null,
) {
    val node: Node? get() = nodeId?.let { id -> operation.nodes.firstOrNull { it.id == id } }
    val state: CoverState get() = CoverState.of(cover)
    val leanIns: Int get() = revealed.size
    val isRunning: Boolean get() = end == null

    /** The replies of the current node in the order they are shown. */
    fun shownReplies(): List<Reply> {
        val current = node ?: return emptyList()
        return ReplyOrder.of(unitId, current.id, current.replies.size).map { current.replies[it] }
    }

    /** Translation of the current NPC line. Free, but counted. */
    fun leanIn(): OperationGame {
        val id = nodeId ?: return this
        if (!isRunning || id in revealed) return this
        return copy(revealed = revealed + id)
    }

    fun choose(shownIndex: Int): OperationGame {
        if (!isRunning) return this
        val reply = shownReplies().getOrNull(shownIndex) ?: return this
        val quality = Quality.of(reply.quality)
        val newCover = (cover + quality.points).coerceAtLeast(0)
        val isGood = quality == Quality.GOOD
        val newRun = if (isGood) goodRun + 1 else 0
        val learnerLine = ChatEntry(
            npc = false,
            nodeId = null,
            ru = reply.ru,
            en = reply.en,
            quality = quality,
            feedback = reply.feedback,
        )
        val base = copy(
            cover = newCover,
            chat = chat + learnerLine,
            replies = replies + 1,
            good = good + if (isGood) 1 else 0,
            goodRun = newRun,
            bestCombo = maxOf(bestCombo, newRun),
        )
        if (newCover <= 0) {
            return base.copy(nodeId = null, end = SceneEnd.BLOWN)
        }
        val nextNode = operation.nodes.firstOrNull { it.id == reply.next }
        if (reply.next == END || nextNode == null) {
            val ending = if (newCover >= CoverState.SOLID_AT) SceneEnd.CLEAN else SceneEnd.THIN
            return base.copy(nodeId = null, end = ending)
        }
        return base.copy(
            nodeId = nextNode.id,
            chat = base.chat + ChatEntry(npc = true, nodeId = nextNode.id, ru = nextNode.ru, en = nextNode.en),
        )
    }

    companion object {
        const val END = "END"

        fun start(unitId: String, operation: Operation): OperationGame {
            val first = operation.nodes.firstOrNull { it.id == operation.start }
            return if (first == null) {
                OperationGame(unitId, operation, null, START_COVER, emptyList(), end = SceneEnd.CLEAN)
            } else {
                OperationGame(
                    unitId = unitId,
                    operation = operation,
                    nodeId = first.id,
                    cover = START_COVER,
                    chat = listOf(ChatEntry(npc = true, nodeId = first.id, ru = first.ru, en = first.en)),
                )
            }
        }

        const val START_COVER = 100
    }
}

/** Shuffled reply order per node. Stable for a given unit and node, so a shown reply never moves. */
object ReplyOrder {
    fun of(unitId: String, nodeId: String, size: Int): List<Int> {
        val indices = (0 until size).toMutableList()
        indices.shuffle(Random("$unitId/$nodeId".hashCode().toLong()))
        return indices
    }
}
