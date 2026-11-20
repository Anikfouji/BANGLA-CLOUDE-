package com.example.localization

enum class AppLanguage(val code: String, val nativeName: String) {
  BENGALI("bn", "বাংলা"),
  ENGLISH("en", "English"),
  HINDI("hi", "हिन्दी");

  companion object {
    fun fromCode(code: String?): AppLanguage =
      entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: BENGALI
  }
}
