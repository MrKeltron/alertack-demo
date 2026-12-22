package com.mrkeltron.alertack;

import android.Manifest;
import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * AlertAck - a small, honest work sample for reliable alert delivery on Android.
 *
 * Demonstrates: high-priority alert notifications (with full-screen intent),
 * acknowledgement buttons in the notification, an on-device acknowledgement log,
 * and a retry/backoff simulation for failed deliveries.
 */
public class MainActivity extends Activity {
    public static final String PREFS = "alertack";
    public static final String CHANNEL_ID = "alertack_alerts";
    public static final String ACTION_ACK = "com.mrkeltron.alertack.ACTION_ACK";
    public static final String EXTRA_ALERT_ID = "alert_id";
    public static final String EXTRA_CHOICE = "choice";

    private static final SimpleDateFormat TIME = new SimpleDateFormat("HH:mm:ss", Locale.US);

    private TextView logView;
    private SharedPreferences prefs;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private int nextAlertId = 1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        setContentView(buildUi());
        ensureChannel();
        requestNotificationPermission();
        log("AlertAck ready. Channel '" + CHANNEL_ID + "' active.");
        if (Build.VERSION.SDK_INT >= 34) {
            boolean can = getSystemService(NotificationManager.class).canUseFullScreenIntent();
            log("Full-screen intent permission: " + (can ? "allowed" : "not granted - alerts will show as heads-up notifications"));
        }
        refreshLog();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshLog();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    private View buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(18), dp(20), dp(18));
        root.setBackgroundColor(Color.parseColor("#0F172A"));

        TextView title = new TextView(this);
        title.setText("AlertAck");
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Reliable alert delivery demo: high-priority notification, acknowledgement buttons, ack log, and delivery retry.");
        sub.setTextColor(Color.parseColor("#94A3B8"));
        sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        sub.setPadding(0, dp(4), 0, dp(8));
        root.addView(sub);

        root.addView(button("Send alert now", new View.OnClickListener() {
            @Override public void onClick(View v) {
                sendAlert("Test alert", "This is a test alert. Please acknowledge.", true);
            }
        }));
        root.addView(button("Send alert in 10 seconds (press Home to background)", new View.OnClickListener() {
            @Override public void onClick(View v) {
                scheduleAlert(10);
            }
        }));
        root.addView(button("Simulate failed delivery + retry (3 attempts)", new View.OnClickListener() {
            @Override public void onClick(View v) {
                simulateRetry();
            }
        }));

        TextView logTitle = new TextView(this);
        logTitle.setText("ACKNOWLEDGEMENT LOG");
        logTitle.setTextColor(Color.parseColor("#38BDF8"));
        logTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        logTitle.setTypeface(Typeface.DEFAULT_BOLD);
        logTitle.setPadding(0, dp(12), 0, dp(4));
        root.addView(logTitle);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#1E293B"));
        logView = new TextView(this);
        logView.setTypeface(Typeface.MONOSPACE);
        logView.setTextColor(Color.parseColor("#E2E8F0"));
        logView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        logView.setPadding(dp(10), dp(10), dp(10), dp(10));
        logView.setTextIsSelectable(true);
        scroll.addView(logView, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        slp.setMargins(0, dp(2), 0, dp(8));
        root.addView(scroll, slp);

        root.addView(button("Clear log", new View.OnClickListener() {
            @Override public void onClick(View v) {
                prefs.edit().putString("log", "").apply();
                refreshLog();
            }
        }));
        return root;
    }

    private Button button(String label, View.OnClickListener onClick) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        b.setOnClickListener(onClick);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(4), 0, dp(4));
        b.setLayoutParams(lp);
        return b;
    }

    private int dp(int value) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics()));
    }

    private void ensureChannel() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        NotificationChannel ch = new NotificationChannel(CHANNEL_ID, "Alerts", NotificationManager.IMPORTANCE_HIGH);
        ch.setDescription("High-priority alerts that require acknowledgement");
        ch.enableVibration(true);
        ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        nm.createNotificationChannel(ch);
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 100);
        }
    }

    private void scheduleAlert(int seconds) {
        log("Alert scheduled in " + seconds + "s - press Home now to background the app.");
        handler.postDelayed(new Runnable() {
            @Override public void run() {
                sendAlert("Scheduled alert", "This alert fired " + seconds + "s after scheduling - app was in the background.", true);
            }
        }, seconds * 1000L);
    }

    private void simulateRetry() {
        final String queued = "Alert queued for delivery (offline) - attempt 1/3 failed (timeout), retry in 2s";
        log(queued);
        handler.postDelayed(new Runnable() {
            @Override public void run() {
                log("Delivery attempt 2/3 failed (HTTP 503), retry in 2s");
            }
        }, 2000);
        handler.postDelayed(new Runnable() {
            @Override public void run() {
                log("Delivery attempt 3/3 succeeded");
            }
        }, 4000);
        handler.postDelayed(new Runnable() {
            @Override public void run() {
                sendAlert("Retried alert", "Delivered on attempt 3 after 2 failed attempts.", false);
            }
        }, 4300);
    }

    private void sendAlert(String title, String body, boolean fullScreen) {
        int id = nextAlertId++;
        NotificationManager nm = getSystemService(NotificationManager.class);

        Intent open = new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent contentIntent = PendingIntent.getActivity(
                this, id, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        PendingIntent ackGotIt = actionIntent(id, "Got it", 0);
        PendingIntent ackHelp = actionIntent(id, "Need help", 1);

        Notification.Builder nb = new Notification.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new Notification.BigTextStyle().bigText(body))
                .setPriority(Notification.PRIORITY_MAX)
                .setCategory(Notification.CATEGORY_ALARM)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setAutoCancel(false)
                .setContentIntent(contentIntent)
                .addAction(new Notification.Action.Builder(
                        Icon.createWithResource(this, android.R.drawable.ic_menu_info_details), "Got it", ackGotIt).build())
                .addAction(new Notification.Action.Builder(
                        Icon.createWithResource(this, android.R.drawable.ic_menu_help), "Need help", ackHelp).build());
        if (fullScreen) {
            nb.setFullScreenIntent(contentIntent, true);
        }
        nm.notify(id, nb.build());
        log("Alert #" + id + " delivered: \"" + title + "\" (full-screen intent: " + fullScreen + ")");
    }

    private PendingIntent actionIntent(int alertId, String choice, int choiceIndex) {
        Intent i = new Intent(this, AlertActionReceiver.class);
        i.setAction(ACTION_ACK);
        i.putExtra(EXTRA_ALERT_ID, alertId);
        i.putExtra(EXTRA_CHOICE, choice);
        return PendingIntent.getBroadcast(
                this, alertId * 10 + choiceIndex, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private void log(String line) {
        String entry = TIME.format(new Date()) + "  " + line;
        String existing = prefs.getString("log", "");
        prefs.edit().putString("log", existing + entry + "\n").apply();
        refreshLog();
    }

    private void refreshLog() {
        if (logView != null) {
            logView.setText(prefs.getString("log", ""));
        }
    }
}
