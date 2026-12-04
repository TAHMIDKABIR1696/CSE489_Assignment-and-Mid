package com.example.landmarks.ui

/** Makes sure a message is shown only once. */
class Event<T>(private val content: T) {
    private var handled = false
    fun get(): T? = if (handled) null else { handled = true; content }
}

data class UiMsg(val text: String, val isError: Boolean, val undoId: Int? = null)