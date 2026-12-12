package io.github.cq61tech.transios

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import io.github.cq61tech.transios.data.TransiOSConfig
import io.github.cq61tech.transios.data.TransiOSPrefs
import io.github.libxposed.service.XposedService
import io.github.libxposed.service.XposedServiceHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ModuleServiceState(
    val isActive: Boolean = false,
    val apiVersion: Int = 0,
    val frameworkName: String = ""
)

class TransiOSApp : Application() {
    private lateinit var deContext: Context
    private lateinit var localPrefs: SharedPreferences
    private lateinit var localStatePrefs: SharedPreferences
    private var remotePrefs: SharedPreferences? = null

    private val _serviceState = MutableStateFlow(ModuleServiceState())
    val serviceState: StateFlow<ModuleServiceState> = _serviceState.asStateFlow()

    private val _config = MutableStateFlow(TransiOSConfig())
    val config: StateFlow<TransiOSConfig> = _config.asStateFlow()

    private val _watchdogTripped = MutableStateFlow(false)
    val watchdogTripped: StateFlow<Boolean> = _watchdogTripped.asStateFlow()

    override fun onCreate() {
        super.onCreate()
        instance = this
        deContext = createDeviceProtectedStorageContext()
        localPrefs = deContext.getSharedPreferences(TransiOSPrefs.PREFS_NAME, Context.MODE_PRIVATE)
        localStatePrefs = deContext.getSharedPreferences(TransiOSPrefs.LOCAL_STATE_PREFS, Context.MODE_PRIVATE)

        _config.value = TransiOSPrefs.load(localPrefs)
        _watchdogTripped.value = localStatePrefs.getBoolean(TransiOSPrefs.KEY_WATCHDOG_TRIPPED, false)

        try {
            XposedServiceHelper.registerListener(object : XposedServiceHelper.OnServiceListener {
                override fun onServiceBind(service: XposedService) {
                    val rPrefs = service.getRemotePreferences(TransiOSPrefs.PREFS_NAME)
                    remotePrefs = rPrefs
                    if (!rPrefs.contains(TransiOSPrefs.KEY_MASTER_ENABLED)) {
                        TransiOSPrefs.save(rPrefs, _config.value)
                    } else {
                        val loaded = TransiOSPrefs.load(rPrefs)
                        _config.value = loaded
                        TransiOSPrefs.save(localPrefs, loaded)
                    }
                    _serviceState.value = ModuleServiceState(
                        isActive = true,
                        apiVersion = service.apiVersion,
                        frameworkName = service.frameworkName
                    )
                }

                override fun onServiceDied(service: XposedService) {
                    remotePrefs = null
                    _serviceState.value = ModuleServiceState(isActive = false)
                }
            })
        } catch (_: Throwable) {
            _serviceState.value = ModuleServiceState(isActive = false)
        }
    }

    fun updateConfig(transform: (TransiOSConfig) -> TransiOSConfig) {
        val next = transform(_config.value)
        _config.value = next
        TransiOSPrefs.save(localPrefs, next)
        remotePrefs?.let { TransiOSPrefs.save(it, next) }
    }

    fun clearWatchdogAndReenable() {
        localStatePrefs.edit().putBoolean(TransiOSPrefs.KEY_WATCHDOG_TRIPPED, false).apply()
        _watchdogTripped.value = false
        updateConfig { it.copy(watchdogResetToken = System.currentTimeMillis(), masterEnabled = true) }
    }

    fun prepareManualRestart() {
        localStatePrefs.edit().putBoolean(TransiOSPrefs.KEY_WATCHDOG_TRIPPED, false).apply()
        _watchdogTripped.value = false
        updateConfig { it.copy(watchdogResetToken = System.currentTimeMillis()) }
    }

    fun syncWatchdogPausedFromDisk(paused: Boolean) {
        if (paused && !_watchdogTripped.value) {
            localStatePrefs.edit().putBoolean(TransiOSPrefs.KEY_WATCHDOG_TRIPPED, true).apply()
            _watchdogTripped.value = true
        }
    }

    companion object {
        @Volatile
        var instance: TransiOSApp? = null
            private set

        @JvmStatic
        fun notifyWatchdogTrippedFromReceiver() {
            instance?._watchdogTripped?.value = true
        }
    }
}
