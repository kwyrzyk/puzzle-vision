package io.github.kwyrzyk.puzzlevision.data.store

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "sessions")
internal data class SessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val puzzle: String,
    val name: String
)

@Entity(
    tableName = "scrambles",
    foreignKeys = [
        ForeignKey(
            entity = SessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sessionId"), Index("puzzle")]
)
internal data class ScrambleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val puzzle: String,
    val text: String,
    /** Epoch milliseconds. */
    val addedAt: Long,
    val sessionId: Long?
)

internal data class NumberedScramble(
    @Embedded val scramble: ScrambleEntity,
    val numberInSession: Int?
)
