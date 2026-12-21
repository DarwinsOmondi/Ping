package com.example.ping.di

import android.content.Context
import com.example.ping.data.local.DataStoreLocalStore
import com.example.ping.data.local.LocalPingRepository
import com.example.ping.data.remote.SupabaseClientProvider
import com.example.ping.data.remote.SupabasePingRepository
import com.example.ping.domain.repository.PingRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val localStore = DataStoreLocalStore(appContext)
    private val localRepository = LocalPingRepository(localStore)

    val repository: PingRepository = SupabaseClientProvider.getOrNull()?.let { client ->
        SupabasePingRepository(
            context = appContext,
            client = client,
            localStore = localStore,
            demoDelegate = localRepository
        )
    } ?: localRepository

    init {
        appScope.launch {
            repository.initialize()
        }
    }
}
