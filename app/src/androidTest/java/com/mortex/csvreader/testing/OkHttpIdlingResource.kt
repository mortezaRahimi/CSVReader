package com.mortex.csvreader.testing

import androidx.test.espresso.IdlingResource
import okhttp3.Dispatcher

class OkHttpIdlingResource(private val dispatcher: Dispatcher) : IdlingResource {

    @Volatile
    private var callback: IdlingResource.ResourceCallback? = null

    init {
        dispatcher.idleCallback = Runnable { callback?.onTransitionToIdle() }
    }

    override fun getName(): String = "OkHttp"

    override fun isIdleNow(): Boolean = dispatcher.runningCallsCount() == 0

    override fun registerIdleTransitionCallback(callback: IdlingResource.ResourceCallback) {
        this.callback = callback
    }
}
