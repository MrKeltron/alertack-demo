package com.mrkeltron.alertack;

import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Handles "Got it" / "Need help" acknowledgement actions from alert notifications. */
public class AlertActionReceiver extends BroadcastReceiver {
    private static final SimpleDateFormat TIME = new SimpleDateFormat("HH:mm:ss", Locale.US);

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !MainActivity.ACTION_ACK.equals(intent.getAction())) {
            return;
        }
        int alertId = intent.getIntExtra(MainActivity.EXTRA_ALERT_ID, 0);
        String choice = intent.getStringExtra(MainActivity.EXTRA_CHOICE);
        if (choice == null) {
            choice = "acknowledged";
        }
        SharedPreferences prefs = context.getSharedPreferences(MainActivity.PREFS, Context.MODE_PRIVATE);
        String entry = TIME.format(new Date()) + "  ACK alert #" + alertId + ": \"" + choice + "\" (logged on device)\n";
        prefs.edit().putString("log", prefs.getString("log", "") + entry).apply();

        NotificationManager nm = context.getSystemService(NotificationManager.class);
        nm.cancel(alertId);
        Toast.makeText(context, "Acknowledged: " + choice, Toast.LENGTH_SHORT).show();
    }
}
