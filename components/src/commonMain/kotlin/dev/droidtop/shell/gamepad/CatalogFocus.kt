package dev.droidtop.shell.gamepad

/** A live row may move. If it disappears, return to the first usable stop, not the stranger at its old index. */
internal fun catalogFocusIndex(
    ids: List<String>,
    anchor: String?,
    previousIndex: Int,
    isStop: (Int) -> Boolean,
): Int {
    if (ids.isEmpty()) return 0
    if (anchor != null) {
        val found = ids.indexOf(anchor)
        if (found >= 0 && isStop(found)) return found
        return ids.indices.firstOrNull(isStop) ?: 0
    }
    val previous = previousIndex.coerceIn(ids.indices)
    return (previous..ids.lastIndex).firstOrNull(isStop)
        ?: (previous downTo 0).firstOrNull(isStop)
        ?: previous
}
