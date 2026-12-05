package com.example

import android.app.Application
import com.example.ads.AdsManager
import com.example.billing.BillingManager
import com.example.data.content.ContentRepository
import com.example.data.db.PassPlayDatabase
import com.example.data.prefs.PreferencesRepository
import com.example.data.repo.PassPlayRepository
import com.example.engine.FeedbackEngine

class AppContainer(application: Application) {
    val database: PassPlayDatabase = PassPlayDatabase.getInstance(application)
    val prefs: PreferencesRepository = PreferencesRepository(application)
    val content: ContentRepository = ContentRepository(application, database.customItemDao())
    val repository: PassPlayRepository = PassPlayRepository(database, prefs, content)
    val feedback: FeedbackEngine = FeedbackEngine(application)
    val adsManager: AdsManager = AdsManager(application, prefs).also {
        it.attachToApplication(application)
    }
    val billingManager: BillingManager = BillingManager(application, prefs)
}

class PassPlayApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
