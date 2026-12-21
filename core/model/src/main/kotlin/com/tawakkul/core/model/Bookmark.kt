package com.tawakkul.core.model

import java.time.Instant

enum class BookmarkKind { Page, Verse }

data class Bookmark(val verse: VerseKey, val kind: BookmarkKind, val created: Instant)
