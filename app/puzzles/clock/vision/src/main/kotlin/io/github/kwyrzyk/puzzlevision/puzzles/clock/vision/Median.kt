package io.github.kwyrzyk.puzzlevision.puzzles.clock.vision

/** Median of the first [count] values, for a few of them; sorts them. */
internal fun DoubleArray.median(count: Int = size): Double {
    sort(0, count)
    return (this[(count - 1) / 2] + this[count / 2]) / 2
}

/**
 * Median of the values, each taken as many times as its weight, without repeating them;
 * quickselect, reorders both arrays.
 */
internal fun DoubleArray.median(weights: IntArray): Double {
    val total = weights.sum()
    // Of the two middle values of an even count, the larger one; then the smaller.
    val rank = total / 2
    var left = 0
    var right = lastIndex
    // Weight of the values before left, all of them smaller or equal.
    var before = 0
    while (left < right) {
        val pivot = this[(left + right) / 2]
        var i = left
        var j = right
        while (i <= j) {
            while (this[i] < pivot) i++
            while (this[j] > pivot) j--
            if (i <= j) {
                swap(i, j)
                weights.swap(i, j)
                i++
                j--
            }
        }
        var lower = 0
        for (idx in left..j) lower += weights[idx]
        if (rank < before + lower) {
            right = j
            continue
        }
        before += lower
        // One value equal to the pivot may be left between the parts.
        val middle = if (i - j == 2) weights[j + 1] else 0
        if (rank < before + middle) {
            left = j + 1
            break
        }
        before += middle
        left = i
    }
    val upper = this[left]
    if (total % 2 == 1 || rank > before) return upper
    var below = this[0]
    for (idx in 1 until left) below = maxOf(below, this[idx])
    return (below + upper) / 2
}

private fun DoubleArray.swap(i: Int, j: Int) {
    val value = this[i]
    this[i] = this[j]
    this[j] = value
}

private fun IntArray.swap(i: Int, j: Int) {
    val value = this[i]
    this[i] = this[j]
    this[j] = value
}
