package com.campus.lostfound.util

/**
 * Wraps data that is exposed via LiveData and represents an event
 * (e.g. navigation, showing a Toast) meant to be handled exactly once.
 */
open class Event<out T>(private val content: T) {
    var hasBeenHandled = false
        private set

    fun getContentIfNotHandled(): T? {
        return if (hasBeenHandled) null else {
            hasBeenHandled = true
            content
        }
    }

    fun peekContent(): T = content
}
