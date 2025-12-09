package com.example.facenavi.di

import android.content.Context
import com.example.facenavi.core.vision.AdaptiveThresholdManager
import com.example.facenavi.core.vision.FaceDetector
import com.example.facenavi.core.vision.MediaPipeFaceDetector
import com.example.facenavi.data.source.camera.CameraSource
import com.example.facenavi.data.source.camera.CameraSourceImpl
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object VisionModule {

    @Provides
    @Singleton
    fun provideAdaptiveThresholdManager(): AdaptiveThresholdManager {
        return AdaptiveThresholdManager()
    }

    @Provides
    @Singleton
    fun provideFaceDetector(
        @ApplicationContext context: Context,
        adaptiveThresholdManager: AdaptiveThresholdManager
    ): FaceDetector {
        return MediaPipeFaceDetector(context, adaptiveThresholdManager)
    }

    @Provides
    @Singleton
    fun provideCameraSource(
        @ApplicationContext context: Context
    ): CameraSource {
        return CameraSourceImpl(context)
    }
}
