package com.example.data

import com.example.model.AppearanceSettings
import com.example.model.FocusProfile
import com.example.model.FontWeightOption
import com.example.model.GestureAction
import com.example.model.GestureBinding
import com.example.model.GestureType
import com.example.model.ThemeMode
import com.example.model.WidgetPlacement
import com.example.ui.theme.LauncherFont
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class LauncherRepository(
    private val dao: LauncherDao,
    private val preferences: LauncherPreferences
) {
    val activeProfileId: Flow<String> = preferences.activeProfileId
    val appearanceSettings: Flow<AppearanceSettings> = preferences.appearanceSettings

    val profiles: Flow<List<FocusProfile>> = dao.observeProfiles().map { list ->
        list.map { FocusProfile(it.id, it.name, it.description, it.sortOrder, it.isDefault) }
    }

    val recentApps: Flow<Map<String, Long>> = dao.observeRecentApps().map { list ->
        list.associate { it.componentKey to it.lastUsedMs }
    }

    fun observeAppRules(profileId: String): Flow<Map<String, ProfileAppRuleEntity>> =
        dao.observeAppRules(profileId).map { list -> list.associateBy { it.componentKey } }

    fun observeWidgets(profileId: String): Flow<List<WidgetPlacement>> =
        dao.observeWidgetsForProfile(profileId).map { list ->
            list.map {
                WidgetPlacement(
                    appWidgetId = it.appWidgetId,
                    profileId = it.profileId,
                    providerPackage = it.providerPackage,
                    providerClass = it.providerClass,
                    xFraction = it.xFraction,
                    yFraction = it.yFraction,
                    widthFraction = it.widthFraction,
                    heightFraction = it.heightFraction,
                    label = it.label
                )
            }
        }

    fun observeGestures(profileId: String): Flow<List<GestureBinding>> =
        dao.observeGestures(profileId).map { entities ->
            val byKey = entities.associateBy { it.gestureKey }
            GestureType.entries.map { type ->
                val stored = byKey[type.storageKey]
                if (stored != null) {
                    GestureBinding(
                        type = type,
                        action = GestureAction.fromKey(stored.actionKey),
                        enabled = stored.enabled
                    )
                } else {
                    GestureBinding(
                        type = type,
                        action = type.defaultAction,
                        enabled = type.defaultAction != GestureAction.NO_ACTION
                    )
                }
            }
        }

    suspend fun ensureSeeded() {
        val existing = dao.getProfilesOnce()
        if (existing.isEmpty()) {
            val defaults = listOf(
                FocusProfileEntity("personal", "Personal", "Balanced everyday canvas", 0, isDefault = true),
                FocusProfileEntity("work", "Work", "Focused tools & deep work", 1, isDefault = true),
                FocusProfileEntity("rest", "Rest", "Quiet evenings & minimal apps", 2, isDefault = true)
            )
            dao.upsertProfiles(defaults)
            defaults.forEach { profile ->
                resetGesturesToDefault(profile.id)
            }
            preferences.setActiveProfileId("personal")
        }
    }

    suspend fun setActiveProfile(profileId: String) {
        preferences.setActiveProfileId(profileId)
    }

    suspend fun cycleProfile(): FocusProfile? {
        val all = dao.getProfilesOnce().sortedBy { it.sortOrder }
        if (all.isEmpty()) return null
        val currentId = preferences.activeProfileId.first()
        val idx = all.indexOfFirst { it.id == currentId }
        val next = all[(idx + 1) % all.size]
        preferences.setActiveProfileId(next.id)
        return FocusProfile(next.id, next.name, next.description, next.sortOrder, next.isDefault)
    }

    suspend fun addProfile(name: String, description: String): FocusProfile {
        val trimmed = name.trim().take(24)
        val id = "profile_${UUID.randomUUID().toString().take(8)}"
        val order = (dao.getProfilesOnce().maxOfOrNull { it.sortOrder } ?: 0) + 1
        val entity = FocusProfileEntity(id, trimmed, description.trim().take(80), order, isDefault = false)
        dao.upsertProfile(entity)
        resetGesturesToDefault(id)
        return FocusProfile(entity.id, entity.name, entity.description, entity.sortOrder, false)
    }

    suspend fun deleteProfile(profileId: String) {
        val all = dao.getProfilesOnce()
        if (all.size <= 1) return
        val target = all.firstOrNull { it.id == profileId } ?: return
        if (target.isDefault) return
        dao.deleteAppRulesForProfile(profileId)
        dao.deleteGesturesForProfile(profileId)
        dao.deleteWidgetsForProfile(profileId)
        dao.deleteProfile(profileId)
        if (preferences.activeProfileId.first() == profileId) {
            val fallback = all.firstOrNull { it.id != profileId }?.id ?: "personal"
            preferences.setActiveProfileId(fallback)
        }
    }

    suspend fun updateAppearance(transform: (AppearanceSettings) -> AppearanceSettings) {
        preferences.updateAppearance(transform)
    }

    suspend fun togglePin(profileId: String, componentKey: String) {
        val existing = dao.getAppRule(profileId, componentKey)
        if (existing?.isPinned == true) {
            dao.upsertAppRule(existing.copy(isPinned = false, pinOrder = Int.MAX_VALUE))
        } else {
            val nextOrder = dao.getMaxPinOrder(profileId) + 1
            dao.upsertAppRule(
                ProfileAppRuleEntity(
                    profileId = profileId,
                    componentKey = componentKey,
                    isPinned = true,
                    pinOrder = nextOrder,
                    isHidden = false
                )
            )
        }
    }

    suspend fun reorderPinnedApps(profileId: String, orderedComponentKeys: List<String>) {
        val rules = orderedComponentKeys.mapIndexed { index, key ->
            val current = dao.getAppRule(profileId, key)
            ProfileAppRuleEntity(
                profileId = profileId,
                componentKey = key,
                isPinned = true,
                pinOrder = index,
                isHidden = current?.isHidden ?: false
            )
        }
        dao.upsertAppRules(rules)
    }

    suspend fun toggleHide(profileId: String, componentKey: String) {
        val existing = dao.getAppRule(profileId, componentKey)
        val newHidden = !(existing?.isHidden ?: false)
        dao.upsertAppRule(
            ProfileAppRuleEntity(
                profileId = profileId,
                componentKey = componentKey,
                isPinned = if (newHidden) false else (existing?.isPinned ?: false),
                pinOrder = if (newHidden) Int.MAX_VALUE else (existing?.pinOrder ?: Int.MAX_VALUE),
                isHidden = newHidden
            )
        )
    }

    suspend fun recordAppLaunch(componentKey: String) {
        dao.upsertRecentApp(RecentAppEntity(componentKey, System.currentTimeMillis()))
    }

    suspend fun setGesture(profileId: String, type: GestureType, action: GestureAction, enabled: Boolean) {
        dao.upsertGesture(
            ProfileGestureEntity(
                profileId = profileId,
                gestureKey = type.storageKey,
                actionKey = action.storageKey,
                enabled = enabled
            )
        )
    }

    suspend fun resetGesturesToDefault(profileId: String) {
        val defaults = GestureType.entries.map { type ->
            ProfileGestureEntity(
                profileId = profileId,
                gestureKey = type.storageKey,
                actionKey = type.defaultAction.storageKey,
                enabled = type.defaultAction != GestureAction.NO_ACTION
            )
        }
        dao.upsertGestures(defaults)
    }

    suspend fun saveWidget(placement: WidgetPlacement) {
        dao.upsertWidget(
            WidgetPlacementEntity(
                appWidgetId = placement.appWidgetId,
                profileId = placement.profileId,
                providerPackage = placement.providerPackage,
                providerClass = placement.providerClass,
                xFraction = placement.xFraction.coerceIn(0f, 0.92f),
                yFraction = placement.yFraction.coerceIn(0f, 0.92f),
                widthFraction = placement.widthFraction.coerceIn(0.2f, 1f),
                heightFraction = placement.heightFraction.coerceIn(0.08f, 0.8f),
                label = placement.label
            )
        )
    }

    suspend fun removeWidget(appWidgetId: Int) {
        dao.deleteWidget(appWidgetId)
    }

    suspend fun getAllWidgetsOnce(): List<WidgetPlacementEntity> = dao.getAllWidgetsOnce()

    // JSON Backup & Restore (uses Android SDK org.json, safe widget metadata reconciliation)
    suspend fun exportBackupJson(): String {
        val appearance = preferences.appearanceSettings.first()
        val activeId = preferences.activeProfileId.first()
        val profiles = dao.getProfilesOnce()
        val rules = dao.getAllAppRulesOnce()
        val gestures = dao.getAllGesturesOnce()
        val widgets = dao.getAllWidgetsOnce()

        val root = JSONObject().apply {
            put("version", 1)
            put("exportedAtMs", System.currentTimeMillis())
            put("activeProfileId", activeId)
            put("appearance", JSONObject().apply {
                put("themeMode", appearance.themeMode.storageKey)
                put("dynamicColors", appearance.dynamicColors)
                put("font", appearance.font.storageKey)
                put("fontSizeSp", appearance.fontSizeSp.toDouble())
                put("fontWeight", appearance.fontWeight.storageKey)
                put("itemSpacingDp", appearance.itemSpacingDp.toDouble())
                put("drawerOpacity", appearance.drawerOpacity.toDouble())
                put("drawerBlurDp", appearance.drawerBlurDp.toDouble())
                put("drawerBgColorArgb", appearance.drawerBgColorArgb)
                put("drawerTextColorArgb", appearance.drawerTextColorArgb)
                put("showAppIcons", appearance.showAppIcons)
                put("showRecentApps", appearance.showRecentApps)
                put("showAlphabetIndex", appearance.showAlphabetIndex)
                put("wallpaperDim", appearance.wallpaperDim.toDouble())
                put("showHomeHint", appearance.showHomeHint)
                put("widgetGridColumns", appearance.widgetGridColumns)
                put("autoOpenKeyboardOnDrawer", appearance.autoOpenKeyboardOnDrawer)
                put("hideStatusBar", appearance.hideStatusBar)
            })
            put("profiles", JSONArray().apply {
                profiles.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("name", p.name)
                        put("description", p.description)
                        put("sortOrder", p.sortOrder)
                        put("isDefault", p.isDefault)
                    })
                }
            })
            put("appRules", JSONArray().apply {
                rules.forEach { r ->
                    put(JSONObject().apply {
                        put("profileId", r.profileId)
                        put("componentKey", r.componentKey)
                        put("isPinned", r.isPinned)
                        put("pinOrder", r.pinOrder)
                        put("isHidden", r.isHidden)
                    })
                }
            })
            put("gestures", JSONArray().apply {
                gestures.forEach { g ->
                    put(JSONObject().apply {
                        put("profileId", g.profileId)
                        put("gestureKey", g.gestureKey)
                        put("actionKey", g.actionKey)
                        put("enabled", g.enabled)
                    })
                }
            })
            put("widgetMetadata", JSONArray().apply {
                widgets.forEach { w ->
                    put(JSONObject().apply {
                        put("profileId", w.profileId)
                        put("providerPackage", w.providerPackage)
                        put("providerClass", w.providerClass)
                        put("xFraction", w.xFraction.toDouble())
                        put("yFraction", w.yFraction.toDouble())
                        put("widthFraction", w.widthFraction.toDouble())
                        put("heightFraction", w.heightFraction.toDouble())
                        put("label", w.label)
                    })
                }
            })
        }
        return root.toString(2)
    }

    data class RestoreSummary(
        val profilesRestored: Int,
        val rulesRestored: Int,
        val gesturesRestored: Int,
        val widgetMetadataCount: Int
    )

    suspend fun importBackupJson(rawJson: String): RestoreSummary {
        val root = JSONObject(rawJson)
        val appearanceObj = root.optJSONObject("appearance")
        if (appearanceObj != null) {
            preferences.updateAppearance { current ->
                current.copy(
                    themeMode = ThemeMode.fromKey(appearanceObj.optString("themeMode", current.themeMode.storageKey)),
                    dynamicColors = appearanceObj.optBoolean("dynamicColors", current.dynamicColors),
                    font = LauncherFont.fromKey(appearanceObj.optString("font", current.font.storageKey)),
                    fontSizeSp = appearanceObj.optDouble("fontSizeSp", current.fontSizeSp.toDouble()).toFloat(),
                    fontWeight = FontWeightOption.fromKey(appearanceObj.optString("fontWeight", current.fontWeight.storageKey)),
                    itemSpacingDp = appearanceObj.optDouble("itemSpacingDp", current.itemSpacingDp.toDouble()).toFloat(),
                    drawerOpacity = appearanceObj.optDouble("drawerOpacity", current.drawerOpacity.toDouble()).toFloat(),
                    drawerBlurDp = appearanceObj.optDouble("drawerBlurDp", current.drawerBlurDp.toDouble()).toFloat(),
                    drawerBgColorArgb = appearanceObj.optLong("drawerBgColorArgb", current.drawerBgColorArgb),
                    drawerTextColorArgb = appearanceObj.optLong("drawerTextColorArgb", current.drawerTextColorArgb),
                    showAppIcons = appearanceObj.optBoolean("showAppIcons", current.showAppIcons),
                    showRecentApps = appearanceObj.optBoolean("showRecentApps", current.showRecentApps),
                    showAlphabetIndex = appearanceObj.optBoolean("showAlphabetIndex", current.showAlphabetIndex),
                    wallpaperDim = appearanceObj.optDouble("wallpaperDim", current.wallpaperDim.toDouble()).toFloat(),
                    showHomeHint = appearanceObj.optBoolean("showHomeHint", current.showHomeHint),
                    widgetGridColumns = appearanceObj.optInt("widgetGridColumns", current.widgetGridColumns),
                    autoOpenKeyboardOnDrawer = appearanceObj.optBoolean("autoOpenKeyboardOnDrawer", current.autoOpenKeyboardOnDrawer),
                    hideStatusBar = appearanceObj.optBoolean("hideStatusBar", current.hideStatusBar)
                )
            }
        }

        val profilesArray = root.optJSONArray("profiles")
        val restoredProfiles = mutableListOf<FocusProfileEntity>()
        if (profilesArray != null) {
            for (i in 0 until profilesArray.length()) {
                val p = profilesArray.getJSONObject(i)
                restoredProfiles.add(
                    FocusProfileEntity(
                        id = p.getString("id"),
                        name = p.getString("name").take(24),
                        description = p.optString("description", "").take(80),
                        sortOrder = p.optInt("sortOrder", i),
                        isDefault = p.optBoolean("isDefault", false)
                    )
                )
            }
            if (restoredProfiles.isNotEmpty()) {
                dao.upsertProfiles(restoredProfiles)
            }
        }

        val rulesArray = root.optJSONArray("appRules")
        val restoredRules = mutableListOf<ProfileAppRuleEntity>()
        if (rulesArray != null) {
            for (i in 0 until rulesArray.length()) {
                val r = rulesArray.getJSONObject(i)
                restoredRules.add(
                    ProfileAppRuleEntity(
                        profileId = r.getString("profileId"),
                        componentKey = r.getString("componentKey"),
                        isPinned = r.optBoolean("isPinned", false),
                        pinOrder = r.optInt("pinOrder", Int.MAX_VALUE),
                        isHidden = r.optBoolean("isHidden", false)
                    )
                )
            }
            if (restoredRules.isNotEmpty()) {
                dao.upsertAppRules(restoredRules)
            }
        }

        val gesturesArray = root.optJSONArray("gestures")
        val restoredGestures = mutableListOf<ProfileGestureEntity>()
        if (gesturesArray != null) {
            for (i in 0 until gesturesArray.length()) {
                val g = gesturesArray.getJSONObject(i)
                restoredGestures.add(
                    ProfileGestureEntity(
                        profileId = g.getString("profileId"),
                        gestureKey = g.getString("gestureKey"),
                        actionKey = g.getString("actionKey"),
                        enabled = g.optBoolean("enabled", true)
                    )
                )
            }
            if (restoredGestures.isNotEmpty()) {
                dao.upsertGestures(restoredGestures)
            }
        }

        val activeId = root.optString("activeProfileId", "")
        if (activeId.isNotBlank() && dao.getProfilesOnce().any { it.id == activeId }) {
            preferences.setActiveProfileId(activeId)
        }

        val widgetMetaCount = root.optJSONArray("widgetMetadata")?.length() ?: 0
        return RestoreSummary(
            profilesRestored = restoredProfiles.size,
            rulesRestored = restoredRules.size,
            gesturesRestored = restoredGestures.size,
            widgetMetadataCount = widgetMetaCount
        )
    }
}
