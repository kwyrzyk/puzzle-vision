package io.github.kwyrzyk.puzzlevision.core.store

import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleId
import java.time.Clock
import java.time.LocalDateTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** [ScrambleRepository] in memory, for tests of its clients; behaves as the Room one. */
class InMemoryScrambleRepository(private val clock: Clock = Clock.systemDefaultZone()) :
    ScrambleRepository {
    private val savedScrambles = MutableStateFlow(emptyList<SavedScramble>())
    private val savedSessions = MutableStateFlow(emptyList<Session>())
    private var lastScrambleId = 0L
    private var lastSessionId = 0L

    override suspend fun add(puzzle: PuzzleId, text: String, target: SaveTarget): SavedScramble {
        val sessionId = when (target) {
            SaveTarget.NoSession -> null

            is SaveTarget.ExistingSession -> target.id

            is SaveTarget.NewSession -> {
                val name = target.name ?: Session.defaultName(LocalDateTime.now(clock))
                val addedSession = Session(++lastSessionId, puzzle, name)
                savedSessions.update { it + addedSession }
                addedSession.id
            }
        }
        val addedScramble =
            SavedScramble(++lastScrambleId, puzzle, text, clock.instant(), sessionId, null)
        savedScrambles.update { it + addedScramble }
        return numbered(savedScrambles.value).last()
    }

    override fun scrambles(puzzle: PuzzleId): Flow<List<SavedScramble>> =
        savedScrambles.map { all -> numbered(all).filter { it.puzzle == puzzle } }

    private fun numbered(all: List<SavedScramble>): List<SavedScramble> {
        val lastNumbers = mutableMapOf<Long, Int>()
        return all.map { scramble ->
            scramble.copy(
                numberInSession = scramble.sessionId?.let { lastNumbers.merge(it, 1, Int::plus) }
            )
        }
    }

    override fun sessions(puzzle: PuzzleId): Flow<List<Session>> =
        savedSessions.map { all -> all.filter { it.puzzle == puzzle } }

    override suspend fun updateText(id: Long, text: String) = savedScrambles.update { all ->
        all.map { if (it.id == id) it.copy(text = text) else it }
    }

    override suspend fun renameSession(id: Long, name: String) = savedSessions.update { all ->
        all.map { if (it.id == id) it.copy(name = name) else it }
    }

    override suspend fun deleteScrambles(ids: Collection<Long>) {
        savedScrambles.update { all -> all.filter { it.id !in ids } }
        val usedSessionIds = savedScrambles.value.mapNotNull { it.sessionId }.toSet()
        savedSessions.update { all -> all.filter { it.id in usedSessionIds } }
    }

    override suspend fun deleteSession(id: Long) {
        savedScrambles.update { all -> all.filter { it.sessionId != id } }
        savedSessions.update { all -> all.filter { it.id != id } }
    }

    override suspend fun deleteAll(puzzle: PuzzleId) {
        savedScrambles.update { all -> all.filter { it.puzzle != puzzle } }
        savedSessions.update { all -> all.filter { it.puzzle != puzzle } }
    }
}
