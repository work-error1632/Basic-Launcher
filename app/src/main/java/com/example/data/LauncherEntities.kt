package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "focus_profiles")
data class FocusProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val sortOrder: Int,
    val isDefault: Boolean = false
)

@Entity(
    tableName = "profile_app_rules",
    primaryKeys = ["profileId", "componentKey"]
)
data class ProfileAppRuleEntity(
    val profileId: String,
    val componentKey: String,
    val isPinned: Boolean = false,
    val pinOrder: Int = Int.MAX_VALUE,
    val isHidden: Boolean = false
)

@Entity(tableName = "widget_placements")
data class WidgetPlacementEntity(
    @PrimaryKey val appWidgetId: Int,
    val profileId: String,
    val providerPackage: String,
    val providerClass: String,
    val xFraction: Float,
    val yFraction: Float,
    val widthFraction: Float,
    val heightFraction: Float,
    val label: String
)

@Entity(tableName = "recent_apps")
data class RecentAppEntity(
    @PrimaryKey val componentKey: String,
    val lastUsedMs: Long
)

@Entity(
    tableName = "profile_gestures",
    primaryKeys = ["profileId", "gestureKey"]
)
data class ProfileGestureEntity(
    val profileId: String,
    val gestureKey: String,
    val actionKey: String,
    val enabled: Boolean
)
