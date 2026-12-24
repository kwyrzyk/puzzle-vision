package io.github.kwyrzyk.puzzlevision.data.store

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [ScrambleEntity::class, SessionEntity::class], version = 1)
internal abstract class ScrambleDatabase : RoomDatabase() {
    abstract fun dao(): ScrambleDao

    companion object {
        fun create(context: Context) =
            Room.databaseBuilder(context, ScrambleDatabase::class.java, "scrambles.db").build()
    }
}
