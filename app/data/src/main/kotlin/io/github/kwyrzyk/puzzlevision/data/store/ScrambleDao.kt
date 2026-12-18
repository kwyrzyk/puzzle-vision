package io.github.kwyrzyk.puzzlevision.data.store

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
internal interface ScrambleDao {
    @Insert
    suspend fun insert(scramble: ScrambleEntity): Long

    @Insert
    suspend fun insert(session: SessionEntity): Long

    /** [scramble] in a new session [session], both inserted or none. */
    @Transaction
    suspend fun insert(scramble: ScrambleEntity, session: SessionEntity): ScrambleEntity {
        val addedSessionId = insert(session)
        val addedScramble = scramble.copy(sessionId = addedSessionId)
        return addedScramble.copy(id = insert(addedScramble))
    }

    @Query("SELECT * FROM scrambles WHERE puzzle = :puzzle ORDER BY id")
    fun scrambles(puzzle: String): Flow<List<ScrambleEntity>>

    @Query("SELECT * FROM sessions WHERE puzzle = :puzzle ORDER BY id")
    fun sessions(puzzle: String): Flow<List<SessionEntity>>

    @Query("UPDATE scrambles SET text = :text WHERE id = :id")
    suspend fun updateText(id: Long, text: String)

    @Query("UPDATE sessions SET name = :name WHERE id = :id")
    suspend fun renameSession(id: Long, name: String)

    @Query("DELETE FROM scrambles WHERE id IN (:ids)")
    suspend fun deleteScrambleRows(ids: Collection<Long>)

    @Query(
        "DELETE FROM sessions WHERE id NOT IN " +
            "(SELECT sessionId FROM scrambles WHERE sessionId IS NOT NULL)"
    )
    suspend fun deleteEmptySessions()

    @Transaction
    suspend fun deleteScrambles(ids: Collection<Long>) {
        deleteScrambleRows(ids)
        deleteEmptySessions()
    }

    /** Its scrambles go too (cascade). */
    @Query("DELETE FROM sessions WHERE id = :id")
    suspend fun deleteSession(id: Long)

    @Query("DELETE FROM scrambles WHERE puzzle = :puzzle")
    suspend fun deleteScramblesOf(puzzle: String)

    @Query("DELETE FROM sessions WHERE puzzle = :puzzle")
    suspend fun deleteSessionsOf(puzzle: String)

    @Transaction
    suspend fun deleteAll(puzzle: String) {
        deleteScramblesOf(puzzle)
        deleteSessionsOf(puzzle)
    }
}
