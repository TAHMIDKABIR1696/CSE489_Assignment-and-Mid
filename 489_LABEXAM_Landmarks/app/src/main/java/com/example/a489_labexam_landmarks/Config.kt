package com.example.landmarks

object Config {
    const val BASE_URL = "https://labs.anontech.info/cse489/exm3/"
    const val API_KEY = "22301696"

    // API gives a relative path like "uploads/123.jpg"
    fun imageUrl(path: String?): String? =
        if (path.isNullOrBlank()) null else BASE_URL + path.trimStart('/')
}