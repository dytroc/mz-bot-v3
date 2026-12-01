package io.github.dytroc.utils.display

object NumberParser {
    val Number.comma
        get() = "%,d".format(this)
}