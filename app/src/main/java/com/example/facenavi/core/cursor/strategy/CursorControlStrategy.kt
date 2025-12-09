package com.example.facenavi.core.cursor.strategy

import com.example.facenavi.domain.model.FaceData
import com.example.facenavi.domain.model.NormalizedCursorInput

/**
 * 游標控制策略介面
 *
 * 所有游標控制模式都必須實作此介面。
 * 策略負責將臉部資料轉換為正規化的游標輸入（-1 ~ +1）。
 *
 * 實作注意事項：
 * - processInput() 會在每個相機幀被呼叫，需要高效
 * - 狀態管理（如歷史數據）由策略內部維護
 * - recenter() 用於重新設定中心點
 * - reset() 用於清除所有內部狀態
 */
interface CursorControlStrategy {
    /**
     * 處理臉部資料，輸出正規化的游標輸入
     *
     * @param faceData 臉部偵測結果，包含 landmarks、headPose、blendshapes
     * @return 正規化的游標輸入（x, y 範圍 -1 ~ +1）
     */
    fun processInput(faceData: FaceData): NormalizedCursorInput

    /**
     * 重新定位中心點
     * 將當前臉部位置設為新的中心點（游標歸零）
     *
     * @param faceData 當前臉部資料作為新中心
     */
    fun recenter(faceData: FaceData)

    /**
     * 重置策略狀態
     * 清除所有內部狀態（歷史資料、濾波器狀態等）
     */
    fun reset()

    /**
     * 取得模式名稱
     * 用於 UI 顯示和日誌
     *
     * @return 模式的顯示名稱
     */
    fun getModeName(): String

    /**
     * 取得模式描述
     * 用於 UI 顯示詳細說明
     *
     * @return 模式的描述文字
     */
    fun getModeDescription(): String = ""
}
