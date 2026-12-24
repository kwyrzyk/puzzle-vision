package io.github.kwyrzyk.puzzlevision.core.store

/** Screens whose info the user has closed; an info may open by itself until then. */
interface SeenInfo {
    operator fun contains(screen: String): Boolean

    fun add(screen: String)
}
