package io.github.kwyrzyk.puzzlevision.core.scramble

/** How the keys of a puzzle's keyboard edit a [ScrambleDraft]; one object per puzzle. */
interface MoveEditRules<M> {
    /** Keys of the keyboard, without delete; how they are laid out is up to the display. */
    val keys: List<String>

    /** Usual numbers of moves of a scramble, unless the user sets others. */
    val defaultLengths: IntRange

    /** Whether [key] can be typed into [draft] now. */
    fun enabled(key: String, draft: ScrambleDraft<M>): Boolean

    /** [draft] after typing [key], an enabled key. */
    fun typeKey(key: String, draft: ScrambleDraft<M>): ScrambleDraft<M>

    /** [draft] without the last key of the token, e.g. UR as a whole, or the move before the cursor. */
    fun delete(draft: ScrambleDraft<M>): ScrambleDraft<M> {
        val key = draft.token?.let { token ->
            keys.filter(token::endsWith).maxByOrNull { it.length }
        }
        return draft.delete(key?.length ?: 1)
    }

    /** [draft] with the next variant of the move at the cursor, e.g. R, R', R2, R again. */
    fun nextVariant(draft: ScrambleDraft<M>): ScrambleDraft<M>

    /** Whether [first] followed by [second] could be written as one move, e.g. R R'. */
    fun mergeable(first: M, second: M): Boolean
}

/** What looks wrong in a draft; it can still be saved. */
data class DraftWarnings(
    /** Positions in [ScrambleDraft.tokensText] of moves mergeable with the next one. */
    val mergeable: List<Int>,
    /** The number of moves is out of the lengths of [warnings]. */
    val lengthOutOfRange: Boolean
)

/** Warnings of [draft] under [rules]; a token that is not a move yet is skipped. */
fun <M> warnings(
    draft: ScrambleDraft<M>,
    rules: MoveEditRules<M>,
    lengths: IntRange = rules.defaultLengths
): DraftWarnings {
    val moves = draft.tokenMoves
    val mergeable = moves.indices.filter { i ->
        val first = moves[i]
        val second = moves.getOrNull(i + 1)
        first != null && second != null && rules.mergeable(first, second)
    }
    return DraftWarnings(mergeable, draft.moves().size !in lengths)
}
