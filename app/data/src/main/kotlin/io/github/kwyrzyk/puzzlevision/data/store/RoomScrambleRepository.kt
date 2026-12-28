package io.github.kwyrzyk.puzzlevision.data.store

import android.content.Context
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleId
import io.github.kwyrzyk.puzzlevision.core.store.SaveTarget
import io.github.kwyrzyk.puzzlevision.core.store.SavedScramble
import io.github.kwyrzyk.puzzlevision.core.store.ScrambleRepository
import io.github.kwyrzyk.puzzlevision.core.store.Session
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomScrambleRepository internal constructor(
    private val dao: ScrambleDao,
    private val clock: Clock
) : ScrambleRepository {
    constructor(
        context: Context
    ) : this(ScrambleDatabase.create(context).dao(), Clock.systemDefaultZone())

    override suspend fun add(puzzle: PuzzleId, text: String, target: SaveTarget): SavedScramble {
        val scramble = ScrambleEntity(
            puzzle = puzzle.value,
            text = text,
            addedAt = clock.millis(),
            sessionId = (target as? SaveTarget.ExistingSession)?.id
        )
        val addedId = when (target) {
            is SaveTarget.NewSession -> {
                val name = target.name ?: Session.defaultName(LocalDateTime.now(clock))
                dao.insert(scramble, SessionEntity(puzzle = puzzle.value, name = name))
            }

            else -> dao.insert(scramble)
        }
        return dao.scramble(addedId).toModel()
    }

    override fun scrambles(puzzle: PuzzleId): Flow<List<SavedScramble>> =
        dao.scrambles(puzzle.value).map { rows -> rows.map { it.toModel() } }

    override fun sessions(puzzle: PuzzleId): Flow<List<Session>> =
        dao.sessions(puzzle.value).map { rows -> rows.map { it.toModel() } }

    override suspend fun updateText(id: Long, text: String) = dao.updateText(id, text)

    override suspend fun renameSession(id: Long, name: String) = dao.renameSession(id, name)

    override suspend fun deleteScrambles(ids: Collection<Long>) = dao.deleteScrambles(ids)

    override suspend fun deleteSession(id: Long) = dao.deleteSession(id)

    override suspend fun deleteAll(puzzle: PuzzleId) = dao.deleteAll(puzzle.value)
}

private fun NumberedScramble.toModel() = SavedScramble(
    scramble.id,
    PuzzleId(scramble.puzzle),
    scramble.text,
    Instant.ofEpochMilli(scramble.addedAt),
    scramble.sessionId,
    numberInSession
)

private fun SessionEntity.toModel() = Session(id, PuzzleId(puzzle), name)
