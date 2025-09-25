package com.sid.telepartyplayer;

import android.app.Application;

import com.google.android.exoplayer2.BuildConfig;

import dagger.hilt.android.HiltAndroidApp;
import timber.log.Timber;


@HiltAndroidApp
public class TeleApp  extends Application {

        @Override
        public void onCreate() {
            super.onCreate();
            // Plant the debug tree
            if (BuildConfig.DEBUG) {
                Timber.plant(new Timber.DebugTree());
            }
        }
    }
