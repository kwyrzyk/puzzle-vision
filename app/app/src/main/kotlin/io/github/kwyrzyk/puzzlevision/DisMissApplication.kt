package io.github.kwyrzyk.puzzlevision

import android.app.Application
import android.graphics.Bitmap
import io.github.kwyrzyk.puzzlevision.core.ocr.ScrambleTextReader
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleId
import io.github.kwyrzyk.puzzlevision.core.store.PickedScrambles
import io.github.kwyrzyk.puzzlevision.core.store.ScrambleBandPlaces
import io.github.kwyrzyk.puzzlevision.core.store.ScrambleLengths
import io.github.kwyrzyk.puzzlevision.core.store.ScrambleRepository
import io.github.kwyrzyk.puzzlevision.core.store.SeenInfo
import io.github.kwyrzyk.puzzlevision.data.store.PreferencesPickedScrambles
import io.github.kwyrzyk.puzzlevision.data.store.PreferencesScrambleBandPlaces
import io.github.kwyrzyk.puzzlevision.data.store.PreferencesScrambleLengths
import io.github.kwyrzyk.puzzlevision.data.store.PreferencesSeenInfo
import io.github.kwyrzyk.puzzlevision.data.store.RoomScrambleRepository
import io.github.kwyrzyk.puzzlevision.ocr.OnnxScrambleReader
import io.github.kwyrzyk.puzzlevision.puzzle.PuzzleRegistry
import io.github.kwyrzyk.puzzlevision.ui.capture.PhotoChoice
import org.opencv.android.OpenCVLoader

/** Dependencies shared by all screens, one per process. */
class DisMissApplication : Application() {
    val registry = PuzzleRegistry.DEFAULT

    /** The database opens on first use. */
    val repository: ScrambleRepository by lazy { RoomScrambleRepository(this) }

    val picks: PickedScrambles by lazy { PreferencesPickedScrambles(this) }

    val bandPlaces: ScrambleBandPlaces by lazy { PreferencesScrambleBandPlaces(this) }

    val scrambleLengths: ScrambleLengths by lazy { PreferencesScrambleLengths(this) }

    val seenInfo: SeenInfo by lazy { PreferencesSeenInfo(this) }

    /** Of a scramble of [puzzle]: set by the user, else the puzzle's default. */
    fun lengthsOf(puzzle: PuzzleId) =
        scrambleLengths[puzzle] ?: registry.byId(puzzle).editRules.defaultLengths

    /** Scrambles of the last photo with several, for the choice; in memory only. */
    var photoChoice: PhotoChoice<Bitmap>? = null

    /** Loads its networks on first use. */
    val scrambleReader: ScrambleTextReader<Bitmap> by lazy { OnnxScrambleReader(this) }

    override fun onCreate() {
        super.onCreate()
        check(OpenCVLoader.initLocal()) { "OpenCV not loaded" }
        DebugOptions.load(this)
    }
}
