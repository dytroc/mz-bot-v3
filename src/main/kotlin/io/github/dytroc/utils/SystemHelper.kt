package io.github.dytroc.utils

object SystemHelper {
    fun env(value: String): String = System.getenv(value)
}