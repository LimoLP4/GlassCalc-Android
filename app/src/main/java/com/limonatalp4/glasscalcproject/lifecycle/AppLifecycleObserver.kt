package com.limonatalp4.glasscalcproject.lifecycle

import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object AppLifecycleObserver : DefaultLifecycleObserver {

    private val _isForeground = MutableStateFlow(true)
    val isForeground: StateFlow<Boolean> = _isForeground.asStateFlow()

    private val _lastLifecycleEvent = MutableStateFlow("INITIALIZED")
    val lastLifecycleEvent: StateFlow<String> = _lastLifecycleEvent.asStateFlow()

    private val callbackLock = Any()
    private var activeOwner: Any? = null
    @Volatile
    private var onStopCallback: (() -> Unit)? = null
    @Volatile
    private var onStartCallback: (() -> Unit)? = null
    private var isRegistered = false

    fun initialize(owner: Any? = null, onStop: () -> Unit, onStart: () -> Unit) {
        synchronized(callbackLock) {
            this.activeOwner = owner
            this.onStopCallback = onStop
            this.onStartCallback = onStart
            if (!isRegistered) {
                try {
                    ProcessLifecycleOwner.get().lifecycle.addObserver(this)
                    isRegistered = true
                } catch (_: Throwable) {
                    // Ignore registration errors in release
                }
            }
        }
    }

    fun clearCallbacks(owner: Any? = null) {
        synchronized(callbackLock) {
            if (owner == null || this.activeOwner === owner) {
                this.activeOwner = null
                this.onStopCallback = null
                this.onStartCallback = null
            }
        }
    }

    override fun onStart(owner: LifecycleOwner) {
        super.onStart(owner)
        _isForeground.value = true
        _lastLifecycleEvent.value = "ON_START"
        val cb = synchronized(callbackLock) { onStartCallback }
        cb?.invoke()
    }

    override fun onStop(owner: LifecycleOwner) {
        super.onStop(owner)
        _isForeground.value = false
        _lastLifecycleEvent.value = "ON_STOP"
        val cb = synchronized(callbackLock) { onStopCallback }
        cb?.invoke()
    }

    fun simulateBackground() {
        _isForeground.value = false
        _lastLifecycleEvent.value = "ON_STOP (Simuliert)"
        val cb = synchronized(callbackLock) { onStopCallback }
        cb?.invoke()
    }

    fun simulateForeground() {
        _isForeground.value = true
        _lastLifecycleEvent.value = "ON_START (Simuliert)"
        val cb = synchronized(callbackLock) { onStartCallback }
        cb?.invoke()
    }
}
