package com.virata.hasbele.core.domain.reminder

enum class VerseKind { AYET, HADIS }

data class DailyVerse(
    val id: String,
    val kind: VerseKind,
    val title: String,
    val text: String,
    val source: String,
)
