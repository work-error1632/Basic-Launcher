package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LauncherDao {
    // Profiles
    @Query("SELECT * FROM focus_profiles ORDER BY sortOrder ASC")
    fun observeProfiles(): Flow<List<FocusProfileEntity>>

    @Query("SELECT * FROM focus_profiles ORDER BY sortOrder ASC")
    suspend fun getProfilesOnce(): List<FocusProfileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: FocusProfileEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfiles(profiles: List<FocusProfileEntity>)

    @Query("DELETE FROM focus_profiles WHERE id = :profileId")
    suspend fun deleteProfile(profileId: String)

    // App rules per profile (pin / order / hide)
    @Query("SELECT * FROM profile_app_rules WHERE profileId = :profileId")
    fun observeAppRules(profileId: String): Flow<List<ProfileAppRuleEntity>>

    @Query("SELECT * FROM profile_app_rules")
    suspend fun getAllAppRulesOnce(): List<ProfileAppRuleEntity>

    @Query("SELECT * FROM profile_app_rules WHERE profileId = :profileId AND componentKey = :componentKey LIMIT 1")
    suspend fun getAppRule(profileId: String, componentKey: String): ProfileAppRuleEntity?

    @Query("SELECT COALESCE(MAX(pinOrder), -1) FROM profile_app_rules WHERE profileId = :profileId AND isPinned = 1")
    suspend fun getMaxPinOrder(profileId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAppRule(rule: ProfileAppRuleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAppRules(rules: List<ProfileAppRuleEntity>)

    @Query("DELETE FROM profile_app_rules WHERE profileId = :profileId")
    suspend fun deleteAppRulesForProfile(profileId: String)

    // Widget placements per profile
    @Query("SELECT * FROM widget_placements WHERE profileId = :profileId")
    fun observeWidgetsForProfile(profileId: String): Flow<List<WidgetPlacementEntity>>

    @Query("SELECT * FROM widget_placements")
    suspend fun getAllWidgetsOnce(): List<WidgetPlacementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWidget(widget: WidgetPlacementEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWidgets(widgets: List<WidgetPlacementEntity>)

    @Query("DELETE FROM widget_placements WHERE appWidgetId = :appWidgetId")
    suspend fun deleteWidget(appWidgetId: Int)

    @Query("DELETE FROM widget_placements WHERE profileId = :profileId")
    suspend fun deleteWidgetsForProfile(profileId: String)

    // Recent apps
    @Query("SELECT * FROM recent_apps ORDER BY lastUsedMs DESC")
    fun observeRecentApps(): Flow<List<RecentAppEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecentApp(recent: RecentAppEntity)

    @Query("DELETE FROM recent_apps WHERE componentKey = :componentKey")
    suspend fun deleteRecentApp(componentKey: String)

    // Gestures per profile
    @Query("SELECT * FROM profile_gestures WHERE profileId = :profileId")
    fun observeGestures(profileId: String): Flow<List<ProfileGestureEntity>>

    @Query("SELECT * FROM profile_gestures")
    suspend fun getAllGesturesOnce(): List<ProfileGestureEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGesture(gesture: ProfileGestureEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGestures(gestures: List<ProfileGestureEntity>)

    @Query("DELETE FROM profile_gestures WHERE profileId = :profileId")
    suspend fun deleteGesturesForProfile(profileId: String)
}
