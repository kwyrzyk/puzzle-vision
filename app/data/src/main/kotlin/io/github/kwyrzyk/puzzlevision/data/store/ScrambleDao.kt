package io.github.kwyrzyk.puzzlevision.data.store

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

private const val NUMBERED_SCRAMBLES =
    "SELECT s.*, CASE WHEN s.sessionId IS NOT NULL THEN " +
        "(SELECT COUNT(*) FROM scrambles o WHERE o.sessionId = s.sessionId AND o.id <= s.id) " +
        "END AS numberInSession FROM scrambles s"

@Dao
internal interface ScrambleDao {
    @Insert
    suspend fun insert(scramble: ScrambleEntity): Long

    @Insert
    suspend fun insert(session: SessionEntity): Long

    /** [scramble] in a new session [session], both inserted or none. */
    @Transaction
    suspend fun insert(scramble: ScrambleEntity, session: SessionEntity): Long =
        insert(scramble.copy(sessionId = insert(session)))

    @Query("$NUMBERED_SCRAMBLES WHERE s.puzzle = :puzzle ORDER BY s.id")
    fun scrambles(puzzle: String): Flow<List<NumberedScramble>>

    @Query("$NUMBERED_SCRAMBLES WHERE s.id = :id")
    suspend fun scramble(id: Long): NumberedScramble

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
