package io.github.dytroc.utils

import kotlinx.serialization.json.Json

object JsonParser {
    val appJson = Json {
        prettyPrint = false
        ignoreUnknownKeys = true
    }
}