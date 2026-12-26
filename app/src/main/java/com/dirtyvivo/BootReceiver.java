package com.dirtyvivo;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        SharedPreferences sp = context.getSharedPreferences(AutoRunService.PREFS, Context.MODE_PRIVATE);
        if (!sp.getBoolean(AutoRunService.PREF_AUTORUN, false)) return;
        try {
            Intent i = new Intent(context, AutoRunService.class);
            if (Build.VERSION.SDK_INT >= 26) {
                context.startForegroundService(i);
            } else {
                context.startService(i);
            }
        } catch (Throwable ignored) {
        }
    }
}
