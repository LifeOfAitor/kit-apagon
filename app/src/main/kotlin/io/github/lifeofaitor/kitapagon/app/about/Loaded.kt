package io.github.lifeofaitor.kitapagon.app.about

/** What a text read from the app looks like while it is read, once read, or if it could not be read. */
internal sealed interface Loaded<out T> {
    data object Loading : Loaded<Nothing>

    data class Ready<T>(
        val value: T,
    ) : Loaded<T>

    data object Unavailable : Loaded<Nothing>
}
