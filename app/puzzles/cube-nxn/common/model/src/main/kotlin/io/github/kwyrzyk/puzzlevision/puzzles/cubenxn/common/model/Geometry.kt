package io.github.kwyrzyk.puzzlevision.puzzles.cubenxn.common.model

/** Integer 3D vector, x points to R, y to U, z to F: a cubie position or a face normal. */
data class Vector(val x: Int, val y: Int, val z: Int) {
    operator fun plus(other: Vector) = Vector(x + other.x, y + other.y, z + other.z)

    operator fun times(k: Int) = Vector(k * x, k * y, k * z)

    infix fun dot(other: Vector) = x * other.x + y * other.y + z * other.z

    infix fun cross(other: Vector) =
        Vector(y * other.z - z * other.y, z * other.x - x * other.z, x * other.y - y * other.x)
}

val CubeFace.normal: Vector
    get() = when (this) {
        CubeFace.U -> Vector(0, 1, 0)
        CubeFace.R -> Vector(1, 0, 0)
        CubeFace.F -> Vector(0, 0, 1)
        CubeFace.D -> Vector(0, -1, 0)
        CubeFace.L -> Vector(-1, 0, 0)
        CubeFace.B -> Vector(0, 0, -1)
    }

/** Face adjacent to the top edge of this face on Kociemba's net; defines facelet numbering. */
val CubeFace.top: CubeFace
    get() = when (this) {
        CubeFace.U -> CubeFace.B
        CubeFace.D -> CubeFace.F
        else -> CubeFace.U
    }

fun faceOfNormal(normal: Vector): CubeFace = CubeFace.entries.first { it.normal == normal }
