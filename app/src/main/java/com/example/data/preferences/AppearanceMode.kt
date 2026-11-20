package com.example.data.preferences

enum class AppearanceMode(val key: String) {
  LIGHT("light"),
  DARK("dark"),
  SYSTEM("system");

  companion object {
    fun fromKey(key: String?): AppearanceMode =
      entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: LIGHT
  }
}
