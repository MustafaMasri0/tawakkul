package com.tawakkul.core.database.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "recent_search", indices = [Index("query", unique = true)])
data class RecentSearchEntity(val query: String, @PrimaryKey(autoGenerate = true) val id: Long = 0)
