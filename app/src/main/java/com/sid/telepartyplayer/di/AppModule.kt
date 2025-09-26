package com.sid.telepartyplayer.di

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @OptIn(UnstableApi::class)
    @Provides
    @Singleton
    fun provideDefaultTrackSelector(@ApplicationContext context: Context): DefaultTrackSelector {
        val selector = DefaultTrackSelector(context)
        // Use the builder without context (deprecation-safe)
        selector.parameters = DefaultTrackSelector.ParametersBuilder().build()
        return selector
    }
}

