package com.example.facenavi.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.facenavi.domain.model.ComboAction
import com.example.facenavi.domain.model.ComboStep
import com.example.facenavi.domain.model.ComboStepType
import com.example.facenavi.domain.model.FaceGesture
import com.example.facenavi.domain.model.ScreenOffset
import com.example.facenavi.domain.model.ScreenPosition
import com.example.facenavi.domain.model.SystemAction
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.comboActionDataStore: DataStore<Preferences> by preferencesDataStore(name = "combo_actions")

/**
 * 組合動作資料庫
 *
 * 負責儲存和管理組合動作（ComboAction）。
 *
 * 二次開發指南：
 * 1. comboActionsFlow：取得所有組合動作的 Flow
 * 2. getComboActionForGesture()：根據手勢取得對應的組合動作
 * 3. 新增/更新/刪除操作都會自動持久化到 DataStore
 *
 * 序列化格式：使用自訂分隔符避免與資料內容衝突
 * - 組合動作之間用 "|||" 分隔
 * - 欄位之間用 ";;;" 分隔
 * - 步驟之間用 "~~~" 分隔
 * - 步驟欄位之間用 ":::" 分隔
 */
@Singleton
class ComboActionRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val COMBO_ACTIONS = stringPreferencesKey("combo_actions_data")
    }

    private object Delimiters {
        const val COMBO_ACTION = "|||"
        const val FIELD = ";;;"
        const val STEP = "~~~"
        const val STEP_FIELD = ":::"
    }

    /**
     * 取得所有組合動作的 Flow
     */
    val comboActionsFlow: Flow<List<ComboAction>> = context.comboActionDataStore.data.map { preferences ->
        val data = preferences[Keys.COMBO_ACTIONS]
        if (data != null && data.isNotEmpty()) {
            deserializeComboActions(data)
        } else {
            emptyList()
        }
    }

    /**
     * 取得所有組合動作（同步）
     */
    suspend fun getComboActions(): List<ComboAction> = comboActionsFlow.first()

    /**
     * 儲存所有組合動作
     */
    suspend fun saveComboActions(comboActions: List<ComboAction>) {
        context.comboActionDataStore.edit { preferences ->
            preferences[Keys.COMBO_ACTIONS] = serializeComboActions(comboActions)
        }
    }

    /**
     * 新增組合動作
     */
    suspend fun addComboAction(comboAction: ComboAction) {
        val currentActions = getComboActions().toMutableList()
        currentActions.add(comboAction)
        saveComboActions(currentActions)
    }

    /**
     * 更新組合動作
     */
    suspend fun updateComboAction(comboAction: ComboAction) {
        val currentActions = getComboActions().toMutableList()
        val index = currentActions.indexOfFirst { it.id == comboAction.id }
        if (index >= 0) {
            currentActions[index] = comboAction.copy(updatedAt = System.currentTimeMillis())
            saveComboActions(currentActions)
        }
    }

    /**
     * 刪除組合動作
     */
    suspend fun deleteComboAction(id: String) {
        val currentActions = getComboActions().toMutableList()
        currentActions.removeIf { it.id == id }
        saveComboActions(currentActions)
    }

    /**
     * 切換組合動作啟用狀態
     */
    suspend fun toggleComboAction(id: String) {
        val currentActions = getComboActions().toMutableList()
        val index = currentActions.indexOfFirst { it.id == id }
        if (index >= 0) {
            val action = currentActions[index]
            currentActions[index] = action.copy(
                enabled = !action.enabled,
                updatedAt = System.currentTimeMillis()
            )
            saveComboActions(currentActions)
        }
    }

    /**
     * 根據手勢取得對應的組合動作
     * 如果有多個組合動作使用同一手勢，返回第一個啟用的
     */
    fun getComboActionForGesture(gesture: FaceGesture, comboActions: List<ComboAction>): ComboAction? {
        return comboActions.firstOrNull { it.enabled && it.gesture == gesture }
    }

    /**
     * 取得指定手勢的所有組合動作
     */
    fun getComboActionsForGesture(gesture: FaceGesture, comboActions: List<ComboAction>): List<ComboAction> {
        return comboActions.filter { it.gesture == gesture }
    }

    /**
     * 檢查手勢是否有對應的組合動作
     */
    fun hasComboActionForGesture(gesture: FaceGesture, comboActions: List<ComboAction>): Boolean {
        return comboActions.any { it.enabled && it.gesture == gesture }
    }

    /**
     * 清除所有組合動作
     */
    suspend fun clearAll() {
        context.comboActionDataStore.edit { preferences ->
            preferences.remove(Keys.COMBO_ACTIONS)
        }
    }

    // ==================== 序列化/反序列化 ====================

    private fun serializeComboActions(comboActions: List<ComboAction>): String {
        return comboActions.joinToString(Delimiters.COMBO_ACTION) { action ->
            val stepsData = action.steps.joinToString(Delimiters.STEP) { step ->
                serializeStep(step)
            }
            listOf(
                action.id,
                escapeString(action.name),
                escapeString(action.description),
                action.gesture.name,
                action.enabled.toString(),
                action.createdAt.toString(),
                action.updatedAt.toString(),
                stepsData
            ).joinToString(Delimiters.FIELD)
        }
    }

    private fun serializeStep(step: ComboStep): String {
        val positionStr = step.position?.let { "${it.x},${it.y}" } ?: "null"
        val offsetStr = step.relativeOffset?.let { "${it.dx},${it.dy}" } ?: "null"
        val actionStr = step.systemAction?.name ?: "null"
        val paramStr = step.parameter?.let { escapeString(it) } ?: "null"

        return listOf(
            step.id,
            step.type.name,
            actionStr,
            positionStr,
            offsetStr,
            step.waitDurationMs.toString(),
            step.delayAfterMs.toString(),
            paramStr
        ).joinToString(Delimiters.STEP_FIELD)
    }

    private fun deserializeComboActions(data: String): List<ComboAction> {
        if (data.isEmpty()) return emptyList()

        return try {
            data.split(Delimiters.COMBO_ACTION).mapNotNull { actionData ->
                deserializeComboAction(actionData)
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun deserializeComboAction(data: String): ComboAction? {
        return try {
            val parts = data.split(Delimiters.FIELD)
            if (parts.size < 8) return null

            val stepsData = parts[7]
            val steps = if (stepsData.isNotEmpty()) {
                stepsData.split(Delimiters.STEP).mapNotNull { stepData ->
                    deserializeStep(stepData)
                }
            } else {
                emptyList()
            }

            ComboAction(
                id = parts[0],
                name = unescapeString(parts[1]),
                description = unescapeString(parts[2]),
                gesture = FaceGesture.valueOf(parts[3]),
                enabled = parts[4].toBooleanStrictOrNull() ?: true,
                createdAt = parts[5].toLongOrNull() ?: System.currentTimeMillis(),
                updatedAt = parts[6].toLongOrNull() ?: System.currentTimeMillis(),
                steps = steps
            )
        } catch (e: Exception) {
            null
        }
    }

    private fun deserializeStep(data: String): ComboStep? {
        return try {
            val parts = data.split(Delimiters.STEP_FIELD)
            if (parts.size < 8) return null

            val position = if (parts[3] != "null") {
                val posParts = parts[3].split(",")
                if (posParts.size == 2) {
                    ScreenPosition(
                        x = posParts[0].toFloatOrNull() ?: 0f,
                        y = posParts[1].toFloatOrNull() ?: 0f
                    )
                } else null
            } else null

            val offset = if (parts[4] != "null") {
                val offsetParts = parts[4].split(",")
                if (offsetParts.size == 2) {
                    ScreenOffset(
                        dx = offsetParts[0].toFloatOrNull() ?: 0f,
                        dy = offsetParts[1].toFloatOrNull() ?: 0f
                    )
                } else null
            } else null

            val systemAction = if (parts[2] != "null") {
                try {
                    SystemAction.valueOf(parts[2])
                } catch (e: IllegalArgumentException) {
                    null
                }
            } else null

            ComboStep(
                id = parts[0],
                type = ComboStepType.valueOf(parts[1]),
                systemAction = systemAction,
                position = position,
                relativeOffset = offset,
                waitDurationMs = parts[5].toLongOrNull() ?: 0,
                delayAfterMs = parts[6].toLongOrNull() ?: 0,
                parameter = if (parts[7] != "null") unescapeString(parts[7]) else null
            )
        } catch (e: Exception) {
            null
        }
    }

    // 轉義特殊字元
    private fun escapeString(str: String): String {
        return str
            .replace("\\", "\\\\")
            .replace(Delimiters.COMBO_ACTION, "\\|\\|\\|")
            .replace(Delimiters.FIELD, "\\;\\;\\;")
            .replace(Delimiters.STEP, "\\~\\~\\~")
            .replace(Delimiters.STEP_FIELD, "\\:\\:\\:")
    }

    // 還原轉義字元
    private fun unescapeString(str: String): String {
        return str
            .replace("\\:\\:\\:", Delimiters.STEP_FIELD)
            .replace("\\~\\~\\~", Delimiters.STEP)
            .replace("\\;\\;\\;", Delimiters.FIELD)
            .replace("\\|\\|\\|", Delimiters.COMBO_ACTION)
            .replace("\\\\", "\\")
    }
}
