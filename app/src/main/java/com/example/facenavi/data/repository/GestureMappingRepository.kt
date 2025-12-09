package com.example.facenavi.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.facenavi.data.DefaultMappings
import com.example.facenavi.domain.model.FaceGesture
import com.example.facenavi.domain.model.GestureMapping
import com.example.facenavi.domain.model.SystemAction
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.gestureMappingDataStore: DataStore<Preferences> by preferencesDataStore(name = "gesture_mappings")

/**
 * 手勢映射資料庫
 *
 * 二次開發指南：
 * 1. mappingsFlow：取得所有映射的 Flow
 * 2. getActionForGesture()：查詢手勢對應的操作
 * 3. getMappingForGesture()：取得完整映射資料（含 actionParameter）
 * 4. 新增/更新/刪除操作都會自動持久化
 *
 * 序列化格式：
 * id,gesture,action,enabled,priority,actionParameter|...
 * actionParameter 為空時存為 "null"
 */
@Singleton
class GestureMappingRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val GESTURE_MAPPINGS = stringPreferencesKey("gesture_mappings_data")
    }

    /**
     * 取得所有手勢映射的 Flow
     */
    val mappingsFlow: Flow<List<GestureMapping>> = context.gestureMappingDataStore.data.map { preferences ->
        val data = preferences[Keys.GESTURE_MAPPINGS]
        if (data != null) {
            deserializeMappings(data)
        } else {
            DefaultMappings.DEFAULTS
        }
    }

    /**
     * 儲存所有映射
     */
    suspend fun saveMappings(mappings: List<GestureMapping>) {
        context.gestureMappingDataStore.edit { preferences ->
            preferences[Keys.GESTURE_MAPPINGS] = serializeMappings(mappings)
        }
    }

    /**
     * 新增映射
     */
    suspend fun addMapping(mapping: GestureMapping) {
        val currentMappings = mappingsFlow.first().toMutableList()
        currentMappings.add(mapping)
        saveMappings(currentMappings)
    }

    /**
     * 更新映射
     */
    suspend fun updateMapping(mapping: GestureMapping) {
        val currentMappings = mappingsFlow.first().toMutableList()
        val index = currentMappings.indexOfFirst { it.id == mapping.id }
        if (index >= 0) {
            currentMappings[index] = mapping
            saveMappings(currentMappings)
        }
    }

    /**
     * 刪除映射
     */
    suspend fun deleteMapping(id: String) {
        val currentMappings = mappingsFlow.first().toMutableList()
        currentMappings.removeIf { it.id == id }
        saveMappings(currentMappings)
    }

    /**
     * 切換映射啟用狀態
     */
    suspend fun toggleMapping(id: String) {
        val currentMappings = mappingsFlow.first().toMutableList()
        val index = currentMappings.indexOfFirst { it.id == id }
        if (index >= 0) {
            val mapping = currentMappings[index]
            currentMappings[index] = mapping.copy(enabled = !mapping.enabled)
            saveMappings(currentMappings)
        }
    }

    /**
     * 重置為預設值
     */
    suspend fun resetToDefaults() {
        context.gestureMappingDataStore.edit { preferences ->
            preferences.remove(Keys.GESTURE_MAPPINGS)
        }
    }

    /**
     * 套用預設組合
     */
    suspend fun applyPreset(presetName: String) {
        val preset = DefaultMappings.PRESETS[presetName] ?: DefaultMappings.DEFAULTS
        saveMappings(preset)
    }

    /**
     * 根據手勢取得對應的操作
     */
    fun getActionForGesture(gesture: FaceGesture, mappings: List<GestureMapping>): SystemAction {
        return mappings
            .filter { it.enabled && it.gesture == gesture }
            .maxByOrNull { it.priority }
            ?.action ?: SystemAction.NONE
    }

    /**
     * 根據手勢取得完整映射資料（含 actionParameter）
     */
    fun getMappingForGesture(gesture: FaceGesture, mappings: List<GestureMapping>): GestureMapping? {
        return mappings
            .filter { it.enabled && it.gesture == gesture }
            .maxByOrNull { it.priority }
    }

    /**
     * 取得指定手勢的所有映射
     */
    fun getMappingsForGesture(gesture: FaceGesture, mappings: List<GestureMapping>): List<GestureMapping> {
        return mappings.filter { it.gesture == gesture }
    }

    /**
     * 取得指定操作的所有映射
     */
    fun getMappingsForAction(action: SystemAction, mappings: List<GestureMapping>): List<GestureMapping> {
        return mappings.filter { it.action == action }
    }

    /**
     * 檢查手勢是否已被映射
     */
    fun isGestureMapped(gesture: FaceGesture, mappings: List<GestureMapping>): Boolean {
        return mappings.any { it.gesture == gesture && it.enabled }
    }

    // === 序列化/反序列化 ===

    private fun serializeMappings(mappings: List<GestureMapping>): String {
        return mappings.joinToString("|") { mapping ->
            val param = mapping.actionParameter?.replace(",", "\\,")?.replace("|", "\\|") ?: "null"
            "${mapping.id},${mapping.gesture.name},${mapping.action.name},${mapping.enabled},${mapping.priority},$param"
        }
    }

    private fun deserializeMappings(data: String): List<GestureMapping> {
        if (data.isEmpty()) return DefaultMappings.DEFAULTS

        return try {
            data.split("|").mapNotNull { line ->
                val parts = line.split(",")
                if (parts.size >= 5) {
                    try {
                        val actionParameter = if (parts.size >= 6 && parts[5] != "null") {
                            parts[5].replace("\\,", ",").replace("\\|", "|")
                        } else null

                        GestureMapping(
                            id = parts[0],
                            gesture = FaceGesture.valueOf(parts[1]),
                            action = SystemAction.valueOf(parts[2]),
                            enabled = parts[3].toBooleanStrictOrNull() ?: true,
                            priority = parts[4].toIntOrNull() ?: 0,
                            actionParameter = actionParameter
                        )
                    } catch (e: IllegalArgumentException) {
                        null // 跳過無效的枚舉值
                    }
                } else null
            }.ifEmpty { DefaultMappings.DEFAULTS }
        } catch (e: Exception) {
            DefaultMappings.DEFAULTS
        }
    }
}
