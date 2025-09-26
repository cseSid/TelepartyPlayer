package com.sid.telepartyplayer.di

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import com.sid.telepartyplayer.player.ExoPlayerManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ExoPlayerModule {
    @OptIn(UnstableApi::class)
    @Provides
    @Singleton
    fun provideExoPlayerManager(@ApplicationContext context: Context, selector: DefaultTrackSelector): ExoPlayerManager {
        return ExoPlayerManager(context, selector)
    }
}
