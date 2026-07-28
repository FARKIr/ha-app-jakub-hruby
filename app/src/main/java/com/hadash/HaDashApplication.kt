package com.hadash

import android.app.Application
import android.content.Context
import com.hadash.data.HaRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class HaDashApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        ServiceLocator.init(this)
    }
}

/**
 * Tiny manual dependency container.
 *
 * The app has exactly one long-lived object graph, so a full DI framework
 * would cost build time without buying anything.
 */
object ServiceLocator {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    private var repositoryInstance: HaRepository? = null

    fun init(context: Context) {
        repository(context)
    }

    fun repository(context: Context): HaRepository =
        repositoryInstance ?: synchronized(this) {
            repositoryInstance ?: HaRepository(context.applicationContext, appScope).also {
                repositoryInstance = it
            }
        }
}
