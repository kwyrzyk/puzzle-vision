package io.github.kwyrzyk.puzzlevision.core.scramble

/**
 * A scramble being edited: moves and one cursor in a gap between them.
 *
 * Typing starts, with no token at the cursor, either a new token ([newToken], insert) or a token
 * in place of the move before the cursor ([editToken], overwrite), goes on with [write] and ends
 * with [commit]: a token the notation reads becomes a move, any other is dropped and the move it
 * replaced comes back. Moving the cursor commits too. Which of these a key calls is up to the
 * puzzle's rules. Every change returns a new draft.
 */
class ScrambleDraft<M> private constructor(
    private val notation: Notation<M>,
    /** Moves, without the one being replaced by the token. */
    private val moves: List<M>,
    /** Gap of the cursor, 0..moves.size. */
    private val gap: Int,
    /** Token typed at the cursor, null if the cursor only stands there. */
    private val typing: Typing<M>?,
    /** The move before the cursor was selected to be overwritten. */
    private val overMove: Boolean
) {
    /** A token typed at the cursor. */
    private data class Typing<M>(
        val token: String,
        /** Move put back if the token is not a move; null for a new move. */
        val replaces: M?
    )

    /** Text of the move being typed, null if none. */
    val token: String? get() = typing?.token

    /** Text of every move, the token in its place. */
    val tokensText: List<String>
        get() {
            val texts = moves.map(notation::moveToken)
            return if (typing == null) texts else texts.take(gap) + typing.token + texts.drop(gap)
        }

    /** Move of every item of [tokensText]; null for a token that is not a move yet. */
    val tokenMoves: List<M?>
        get() {
            if (typing == null) return moves
            return moves.take(gap) + notation.parseMove(typing.token) + moves.drop(gap)
        }

    /** Position of the token being typed in [tokensText], null without a token. */
    val editingTokenIdx: Int? get() = gap.takeIf { typing != null }

    /** Position of the move selected to be overwritten in [tokensText], null if none. */
    val selectedMoveIdx: Int? get() = (gap - 1).takeIf { overMove }

    /** Gap of the cursor, null if it is on a token or a selected move. */
    val cursorGap: Int? get() = gap.takeIf { typing == null && !overMove }

    /** Text of the move typing goes on with: the token, or else the move before the cursor. */
    val currentTokenText: String?
        get() = token ?: moves.getOrNull(gap - 1)?.let(notation::moveToken)

    /** Moves of the draft as if the cursor left the token now. */
    fun moves(): List<M> = commit().moves

    /** Cursor in the gap before [tokensText] at [index]; [tokensText].size is the end. */
    fun toGap(index: Int): ScrambleDraft<M> {
        require(index in 0..tokensText.size) { "gap out of range: $index" }
        return commit().copy(gap = indexAfterCommit(index))
    }

    /** Cursor after the move at [index] of [tokensText], the move selected to be overwritten. */
    fun select(index: Int): ScrambleDraft<M> {
        require(index in tokensText.indices) { "move out of range: $index" }
        if (index == editingTokenIdx) return this
        return commit().copy(gap = indexAfterCommit(index) + 1, overMove = true)
    }

    /** Insert: a new token starts at the cursor. */
    fun newToken(text: String): ScrambleDraft<M> {
        require(typing == null) { "a token is being typed" }
        return copy(typing = Typing(text, replaces = null))
    }

    /** Overwrite: the move before the cursor is taken out and a token starts in its place. */
    fun editToken(text: String): ScrambleDraft<M> {
        require(typing == null) { "a token is being typed" }
        require(gap > 0) { "no move before the cursor" }
        return copy(
            moves = moves.withoutAt(gap - 1),
            gap = gap - 1,
            typing = Typing(text, replaces = moves[gap - 1])
        )
    }

    /** Typing goes on: the token becomes [text]. */
    fun write(text: String): ScrambleDraft<M> {
        requireNotNull(typing) { "no token to write" }
        return copy(typing = typing.copy(token = text))
    }

    /**
     * Removes the last [count] characters of the token, or else the move before the cursor. A
     * token left empty is removed with the move it replaced.
     */
    fun delete(count: Int = 1): ScrambleDraft<M> = when {
        typing == null && gap == 0 -> this
        typing == null -> copy(moves = moves.withoutAt(gap - 1), gap = gap - 1, overMove = false)
        typing.token.length <= count -> copy(typing = null)
        else -> copy(typing = typing.copy(token = typing.token.dropLast(count)))
    }

    /**
     * Ends typing: the token becomes its move, with the cursor after it, or is dropped and the
     * move it replaced comes back. No token or selection is left.
     */
    fun commit(): ScrambleDraft<M> {
        if (typing == null) return copy(overMove = false)
        val move = notation.parseMove(typing.token) ?: typing.replaces ?: return copy(typing = null)
        return copy(moves = moves.take(gap) + move + moves.drop(gap), gap = gap + 1, typing = null)
    }

    /**
     * A place in [tokensText] (a move or a gap) given by [index], as an index into the list left
     * after committing. Only a dropped token changes it: places after it move back by one.
     */
    private fun indexAfterCommit(index: Int): Int {
        val dropped = typing != null &&
            typing.replaces == null &&
            notation.parseMove(typing.token) == null
        return if (dropped && index > gap) index - 1 else index
    }

    private fun List<M>.withoutAt(index: Int) = filterIndexed { i, _ -> i != index }

    private fun copy(
        moves: List<M> = this.moves,
        gap: Int = this.gap,
        typing: Typing<M>? = this.typing,
        overMove: Boolean = false
    ) = ScrambleDraft(notation, moves, gap, typing, overMove)

    companion object {
        /** [moves] with the cursor at the end. */
        fun <M> of(notation: Notation<M>, moves: List<M> = emptyList()) =
            ScrambleDraft(notation, moves, moves.size, null, false)
    }
}
