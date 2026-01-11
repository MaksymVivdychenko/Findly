package com.example.findly.utils

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat


@SuppressLint("StaticFieldLeak")
object NotificationAccessManger
{
    private lateinit var prefs: SharedPreferences
    private lateinit var context: Context

    // Цей метод треба викликати 1 раз при старті (в MainActivity)
    fun init(context: Context) {
        prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        this.context = context
    }
    fun GetAccess() : Boolean
    {
        val isFirstRun = prefs.getBoolean("is_first_run", true)

        if (isFirstRun) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val hasPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                return hasPermission
            }
            prefs.edit().putBoolean("is_first_run", false).apply()
        }
        return false
    }
}