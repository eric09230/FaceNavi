package com.example.facenavi.di

import com.example.facenavi.core.playback.FullscreenDetector
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * Hilt EntryPoint for accessing playback-related singletons from non-injectable classes
 * (e.g., AccessibilityService which doesn't support direct Hilt injection)
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface PlaybackEntryPoint {
    fun fullscreenDetector(): FullscreenDetector
}
