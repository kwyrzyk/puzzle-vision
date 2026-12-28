package io.github.kwyrzyk.puzzlevision.core.store

/** The scramble picked for the scan and what can be picked instead. */
data class ScrambleChoice(
    val picked: SavedScramble? = null,
    /** Session of [picked]. */
    val session: Session? = null,
    /** Newest first. */
    val sessions: List<Session> = emptyList(),
    /** Those of [session] by number; with no session, the ones outside sessions, newest first. */
    val scrambles: List<SavedScramble> = emptyList(),
    /** Whether any scramble is outside sessions. */
    val anyOutside: Boolean = false
)

/** [all] in the order of adding; [pickedId] may be of a deleted scramble. */
fun scrambleChoice(
    all: List<SavedScramble>,
    sessions: List<Session>,
    pickedId: Long?,
    maxSessions: Int,
    maxScrambles: Int
): ScrambleChoice {
    val picked = all.find { it.id == pickedId }
    val session = sessions.find { it.id == picked?.sessionId }
    val inSession = all.filter { it.sessionId == session?.id }
    return ScrambleChoice(
        picked,
        session,
        sessions.sortedByDescending { it.id }.take(maxSessions),
        (if (session == null) inSession.asReversed() else inSession).take(maxScrambles),
        all.any { it.sessionId == null }
    )
}

/** The scramble picked with a session: its first one; for null, the newest outside sessions. */
fun firstPick(all: List<SavedScramble>, sessionId: Long?): SavedScramble? = if (sessionId == null) {
    all.lastOrNull { it.sessionId == null }
} else {
    all.firstOrNull { it.sessionId == sessionId }
}
