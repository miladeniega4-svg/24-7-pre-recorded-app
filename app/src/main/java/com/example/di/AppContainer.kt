package com.example.di

import android.content.Context
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesStore
import com.example.data.local.StudioRepository
import com.example.data.network.LinkParser
import com.example.sdk.LiveStreamSdk

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val database: AppDatabase by lazy { AppDatabase.getInstance(appContext) }
    val repository: StudioRepository by lazy {
        StudioRepository(
            database.mediaItemDao(),
            database.sourceHistoryDao(),
            database.scheduleDao()
        )
    }
    val preferencesStore: PreferencesStore by lazy { PreferencesStore(appContext) }
    val linkParser: LinkParser by lazy { LinkParser() }
    val liveStreamSdk: LiveStreamSdk by lazy {
        LiveStreamSdk(appContext, repository, preferencesStore)
    }
}
