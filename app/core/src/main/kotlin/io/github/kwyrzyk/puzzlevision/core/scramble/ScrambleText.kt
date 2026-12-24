package io.github.kwyrzyk.puzzlevision.core.scramble

/** Text of a scramble as in WCA scrambles: moves separated by whitespace. */
object ScrambleText {
    private val WHITESPACE = Regex("\\s+")

    /** Moves of [text], or its first token that is not a move of [notation]. */
    fun <M> parse(text: String, notation: Notation<M>): ParseResult<M> {
        val tokens = text.split(WHITESPACE).filter { it.isNotEmpty() }
        val moves = mutableListOf<M>()
        for ((index, token) in tokens.withIndex()) {
            moves += notation.parseMove(token) ?: return ParseResult.Invalid(index, token)
        }
        return ParseResult.Valid(moves)
    }

    /** Moves of [text], skipping tokens that are not moves of [notation], e.g. one being typed. */
    fun <M> completeMoves(text: String, notation: Notation<M>): List<M> =
        text.split(WHITESPACE).mapNotNull(notation::parseMove)

    /** Text of [moves] in [notation], separated by single spaces. */
    fun <M> format(moves: List<M>, notation: Notation<M>): String =
        moves.joinToString(" ", transform = notation::moveToken)
}

sealed interface ParseResult<out M> {
    data class Valid<M>(val moves: List<M>) : ParseResult<M>

    /** The first invalid token and its index among the tokens. */
    data class Invalid(val tokenIndex: Int, val token: String) : ParseResult<Nothing>
}
