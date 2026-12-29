package io.github.jack01930.dayloop

import android.app.Activity
import android.content.pm.ActivityInfo.*
import android.content.res.Configuration
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.OrientationEventListener
import android.view.Surface

// Leave a dead zone at diagonals and hold the last supported pose when inverted.
internal fun phoneOrientation(degrees: Int): Int? = when (degrees) {
    in 0..35, in 325..359 -> SCREEN_ORIENTATION_PORTRAIT
    in 55..125 -> SCREEN_ORIENTATION_REVERSE_LANDSCAPE
    in 235..305 -> SCREEN_ORIENTATION_LANDSCAPE
    else -> null
}

internal class PhoneRotation(private val host: Activity) {
    private val resolver = host.contentResolver
    private val setting = Settings.System.ACCELEROMETER_ROTATION
    private val listener = object : OrientationEventListener(host) {
        override fun onOrientationChanged(orientation: Int) {
            phoneOrientation(orientation)?.let(::request)
        }
    }
    private val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) = update()
    }

    private fun request(target: Int) {
        if (!host.isFinishing && !host.isInMultiWindowMode && host.requestedOrientation != target) {
            host.requestedOrientation = target
        }
    }

    @Suppress("DEPRECATION")
    private fun update() {
        listener.disable()
        val rotation = host.windowManager.defaultDisplay.rotation
        val sideways = rotation == Surface.ROTATION_90 || rotation == Surface.ROTATION_270
        val landscape = host.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        if (host.isInMultiWindowMode || sideways != landscape) return

        // During launch the display can still have the launcher's orientation.
        val automatic = Settings.System.getInt(resolver, setting, 1) == 1
        val target = if (automatic) rotation else Settings.System.getInt(resolver, Settings.System.USER_ROTATION, rotation)
        request(when (target) {
            Surface.ROTATION_90 -> SCREEN_ORIENTATION_LANDSCAPE
            Surface.ROTATION_270 -> SCREEN_ORIENTATION_REVERSE_LANDSCAPE
            else -> SCREEN_ORIENTATION_PORTRAIT
        })
        if (automatic && listener.canDetectOrientation()) {
            listener.enable()
        }
    }

    fun start() {
        resolver.registerContentObserver(Settings.System.getUriFor(setting), false, observer)
        update()
    }

    fun stop() {
        listener.disable()
        resolver.unregisterContentObserver(observer)
    }
}
