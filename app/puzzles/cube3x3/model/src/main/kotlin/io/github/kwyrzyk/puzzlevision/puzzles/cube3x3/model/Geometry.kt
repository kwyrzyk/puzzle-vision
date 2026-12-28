package io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model

/** Integer 3D vector, x points to R, y to U, z to F: a cubie position or a face normal. */
internal data class Vector(val x: Int, val y: Int, val z: Int) {
    operator fun plus(other: Vector) = Vector(x + other.x, y + other.y, z + other.z)

    operator fun times(k: Int) = Vector(k * x, k * y, k * z)

    infix fun dot(other: Vector) = x * other.x + y * other.y + z * other.z

    infix fun cross(other: Vector) =
        Vector(y * other.z - z * other.y, z * other.x - x * other.z, x * other.y - y * other.x)
}

internal val Cube3x3Face.normal: Vector
    get() = when (this) {
        Cube3x3Face.U -> Vector(0, 1, 0)
        Cube3x3Face.R -> Vector(1, 0, 0)
        Cube3x3Face.F -> Vector(0, 0, 1)
        Cube3x3Face.D -> Vector(0, -1, 0)
        Cube3x3Face.L -> Vector(-1, 0, 0)
        Cube3x3Face.B -> Vector(0, 0, -1)
    }

/** Face adjacent to the top edge of this face on Kociemba's net; defines facelet numbering. */
internal val Cube3x3Face.top: Cube3x3Face
    get() = when (this) {
        Cube3x3Face.U -> Cube3x3Face.B
        Cube3x3Face.D -> Cube3x3Face.F
        else -> Cube3x3Face.U
    }

internal fun faceOfNormal(normal: Vector): Cube3x3Face =
    Cube3x3Face.entries.first { it.normal == normal }
