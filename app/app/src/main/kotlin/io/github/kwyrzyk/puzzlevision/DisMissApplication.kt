package io.github.kwyrzyk.puzzlevision

import android.app.Application
import io.github.kwyrzyk.puzzlevision.core.store.PickedScrambles
import io.github.kwyrzyk.puzzlevision.core.store.ScrambleRepository
import io.github.kwyrzyk.puzzlevision.data.store.PreferencesPickedScrambles
import io.github.kwyrzyk.puzzlevision.data.store.RoomScrambleRepository
import io.github.kwyrzyk.puzzlevision.puzzle.PuzzleRegistry
import org.opencv.android.OpenCVLoader

/** Dependencies shared by all screens, one per process. */
class DisMissApplication : Application() {
    val registry = PuzzleRegistry.DEFAULT

    /** The database opens on first use. */
    val repository: ScrambleRepository by lazy { RoomScrambleRepository(this) }

    val picks: PickedScrambles by lazy { PreferencesPickedScrambles(this) }

    override fun onCreate() {
        super.onCreate()
        check(OpenCVLoader.initLocal()) { "OpenCV not loaded" }
    }
}
