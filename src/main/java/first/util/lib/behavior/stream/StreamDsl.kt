package first.util.lib.behavior.stream

/** Kotlin shorthand: `val ballLoaded = stream(false)`. */
fun <T> stream(initial: T): Stream.Source<T> = Stream.source(initial)

