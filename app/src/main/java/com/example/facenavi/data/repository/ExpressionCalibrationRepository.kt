package com.example.facenavi.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.facenavi.domain.model.ExpressionCalibrationProfile
import com.example.facenavi.domain.model.FaceGesture
import com.example.facenavi.domain.model.GestureCalibrationResult
import com.example.facenavi.domain.model.PeakSample
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

private val Context.expressionCalibrationDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "expression_calibration"
)

/**
 * 表情校正資料庫
 *
 * 負責儲存和讀取使用者的表情校正數據。
 * 使用 DataStore 進行持久化，數據格式為 JSON。
 *
 * 二次開發指南：
 * 1. 修改儲存格式：調整 serialize/deserialize 方法
 * 2. 新增欄位：更新 JSON 結構並處理向後相容
 * 3. 資料遷移：在 deserialize 中處理舊版本資料
 */
@Singleton
class ExpressionCalibrationRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val dataStore = context.expressionCalibrationDataStore

    private object Keys {
        val CALIBRATION_DATA = stringPreferencesKey("calibration_data")
        val CALIBRATION_TIME = longPreferencesKey("calibration_time")
        val HAS_CALIBRATION = stringPreferencesKey("has_calibration")
    }

    /**
     * 觀察校正 Profile
     */
    val profileFlow: Flow<ExpressionCalibrationProfile?> = dataStore.data.map { preferences ->
        val data = preferences[Keys.CALIBRATION_DATA]
        if (data != null) {
            deserializeProfile(data)
        } else {
            null
        }
    }

    /**
     * 是否有校正資料
     */
    val hasCalibrationFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[Keys.HAS_CALIBRATION] == "true"
    }

    /**
     * 上次校正時間
     */
    val lastCalibrationTimeFlow: Flow<Long> = dataStore.data.map { preferences ->
        preferences[Keys.CALIBRATION_TIME] ?: 0L
    }

    /**
     * 取得目前的校正 Profile（同步）
     */
    suspend fun getProfile(): ExpressionCalibrationProfile? {
        return profileFlow.first()
    }

    /**
     * 儲存校正 Profile
     */
    suspend fun saveProfile(profile: ExpressionCalibrationProfile) {
        dataStore.edit { preferences ->
            preferences[Keys.CALIBRATION_DATA] = serializeProfile(profile)
            preferences[Keys.CALIBRATION_TIME] = profile.calibratedAt
            preferences[Keys.HAS_CALIBRATION] = "true"
        }
    }

    /**
     * 更新單一手勢的校正結果
     */
    suspend fun updateGestureCalibration(result: GestureCalibrationResult) {
        val current = getProfile() ?: return
        val updated = current.copy(
            gestureCalibrations = current.gestureCalibrations + (result.gesture to result),
            calibratedAt = System.currentTimeMillis()
        )
        saveProfile(updated)
    }

    /**
     * 更新 baseline
     */
    suspend fun updateBaseline(baseline: Map<String, Float>) {
        val current = getProfile()
        val updated = if (current != null) {
            current.copy(
                baselineSnapshot = baseline,
                calibratedAt = System.currentTimeMillis()
            )
        } else {
            ExpressionCalibrationProfile(
                baselineSnapshot = baseline,
                gestureCalibrations = emptyMap(),
                calibratedAt = System.currentTimeMillis()
            )
        }
        saveProfile(updated)
    }

    /**
     * 清除所有校正資料
     */
    suspend fun clearAll() {
        dataStore.edit { preferences ->
            preferences.remove(Keys.CALIBRATION_DATA)
            preferences.remove(Keys.CALIBRATION_TIME)
            preferences[Keys.HAS_CALIBRATION] = "false"
        }
    }

    /**
     * 取得特定手勢的校正結果
     */
    suspend fun getGestureCalibration(gesture: FaceGesture): GestureCalibrationResult? {
        return getProfile()?.gestureCalibrations?.get(gesture)
    }

    /**
     * 取得所有個人化閾值
     */
    suspend fun getAllThresholds(): Map<FaceGesture, Float> {
        return getProfile()?.getAllThresholds() ?: emptyMap()
    }

    /**
     * 取得 baseline 快照
     */
    suspend fun getBaseline(): Map<String, Float> {
        return getProfile()?.baselineSnapshot ?: emptyMap()
    }

    // ==================== 序列化/反序列化 ====================

    private fun serializeProfile(profile: ExpressionCalibrationProfile): String {
        val json = JSONObject()

        // Baseline snapshot
        val baselineJson = JSONObject()
        profile.baselineSnapshot.forEach { (key, value) ->
            baselineJson.put(key, value.toDouble())
        }
        json.put("baseline", baselineJson)

        // Gesture calibrations
        val calibrationsJson = JSONArray()
        profile.gestureCalibrations.forEach { (gesture, result) ->
            val resultJson = JSONObject().apply {
                put("gesture", gesture.name)
                put("primaryBlendshape", result.primaryBlendshape)
                put("baselineValue", result.baselineValue.toDouble())
                put("calculatedThreshold", result.calculatedThreshold.toDouble())
                put("isSkipped", result.isSkipped)
                put("calibratedAt", result.calibratedAt)

                // Peak samples
                val peaksJson = JSONArray()
                result.peakSamples.forEach { peak ->
                    val peakJson = JSONObject().apply {
                        put("value", peak.value.toDouble())
                        put("timestamp", peak.timestamp)
                    }
                    peaksJson.put(peakJson)
                }
                put("peakSamples", peaksJson)
            }
            calibrationsJson.put(resultJson)
        }
        json.put("calibrations", calibrationsJson)

        // Metadata
        json.put("calibratedAt", profile.calibratedAt)
        json.put("appVersion", profile.appVersion ?: "")

        return json.toString()
    }

    private fun deserializeProfile(data: String): ExpressionCalibrationProfile? {
        return try {
            val json = JSONObject(data)

            // Baseline snapshot
            val baselineJson = json.getJSONObject("baseline")
            val baseline = mutableMapOf<String, Float>()
            baselineJson.keys().forEach { key ->
                baseline[key] = baselineJson.getDouble(key).toFloat()
            }

            // Gesture calibrations
            val calibrationsJson = json.getJSONArray("calibrations")
            val calibrations = mutableMapOf<FaceGesture, GestureCalibrationResult>()

            for (i in 0 until calibrationsJson.length()) {
                val resultJson = calibrationsJson.getJSONObject(i)

                val gestureName = resultJson.getString("gesture")
                val gesture = try {
                    FaceGesture.valueOf(gestureName)
                } catch (e: IllegalArgumentException) {
                    continue // 跳過無法識別的手勢
                }

                // Peak samples
                val peaksJson = resultJson.getJSONArray("peakSamples")
                val peaks = mutableListOf<PeakSample>()
                for (j in 0 until peaksJson.length()) {
                    val peakJson = peaksJson.getJSONObject(j)
                    peaks.add(
                        PeakSample(
                            value = peakJson.getDouble("value").toFloat(),
                            timestamp = peakJson.getLong("timestamp")
                        )
                    )
                }

                val result = GestureCalibrationResult(
                    gesture = gesture,
                    primaryBlendshape = resultJson.getString("primaryBlendshape"),
                    baselineValue = resultJson.getDouble("baselineValue").toFloat(),
                    peakSamples = peaks,
                    calculatedThreshold = resultJson.getDouble("calculatedThreshold").toFloat(),
                    isSkipped = resultJson.optBoolean("isSkipped", false),
                    calibratedAt = resultJson.optLong("calibratedAt", 0L)
                )

                calibrations[gesture] = result
            }

            ExpressionCalibrationProfile(
                baselineSnapshot = baseline,
                gestureCalibrations = calibrations,
                calibratedAt = json.getLong("calibratedAt"),
                appVersion = json.optString("appVersion", null)
            )
        } catch (e: Exception) {
            null
        }
    }
}
