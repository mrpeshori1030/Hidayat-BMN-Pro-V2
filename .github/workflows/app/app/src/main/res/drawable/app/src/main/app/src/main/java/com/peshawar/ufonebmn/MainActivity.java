package com.peshawar.ufonebmn;

import android.app.ActivityManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationCompat;

import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final String WA_LOCK_PREFS = "HidayatWaLockRegistry";
    private static final String KEY_LOCKED_WA = "locked_wa_number";
    private static final String BG_CHANNEL_ID = "hidayat_bmn_bg_channel";

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private boolean bgModeEnabled = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        int layoutId = getResources().getIdentifier("activity_main", "layout", getPackageName());
        if (layoutId != 0) {
            setContentView(layoutId);
        }

        View root = findViewById(android.R.id.content);
        if (root != null) {
            wireInputsAndLock(root);
        }
    }

    private void wireInputsAndLock(View root) {
        SharedPreferences lockPrefs = getSharedPreferences(WA_LOCK_PREFS, MODE_PRIVATE);
        String alreadyLockedWa = lockPrefs.getString(KEY_LOCKED_WA, "");
        if (!TextUtils.isEmpty(alreadyLockedWa)) {
            bindWhatsAppToThisDevice(alreadyLockedWa);
        }

        if (root instanceof ViewGroup) {
            attachWhatsAppGuards((ViewGroup) root);
        }
    }

    private void attachWhatsAppGuards(ViewGroup group) {
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child instanceof EditText) {
                EditText et = (EditText) child;
                String hint = et.getHint() != null ? et.getHint().toString().toLowerCase(Locale.ROOT) : "";
                if (hint.contains("whatsapp") || hint.contains("wa") || hint.contains("number") || hint.contains("03")) {
                    et.setOnFocusChangeListener((v, hasFocus) -> {
                        if (!hasFocus) {
                            String entered = et.getText().toString().trim();
                            if (!TextUtils.isEmpty(entered) && !bindWhatsAppToThisDevice(entered)) {
                                et.setText("");
                            }
                        }
                    });
                }
            } else if (child instanceof Button) {
                Button btn = (Button) child;
                String text = btn.getText() != null ? btn.getText().toString().toLowerCase(Locale.ROOT) : "";
                if (text.contains("save") || text.contains("lock") || text.contains("start") || text.contains("login")) {
                    btn.setOnClickListener(v -> {
                        EditText waInput = findWhatsAppEditText(getWindow().getDecorView());
                        if (waInput != null) {
                            String val = waInput.getText().toString().trim();
                            if (!TextUtils.isEmpty(val) && !bindWhatsAppToThisDevice(val)) {
                                waInput.setText("");
                            }
                        }
                    });
                }
            } else if (child instanceof ViewGroup) {
                attachWhatsAppGuards((ViewGroup) child);
            }
        }
    }

    private EditText findWhatsAppEditText(View view) {
        if (view instanceof EditText) {
            EditText et = (EditText) view;
            String hint = et.getHint() != null ? et.getHint().toString().toLowerCase(Locale.ROOT) : "";
            if (hint.contains("whatsapp") || hint.contains("wa") || hint.contains("03") || hint.contains("number")) {
                return et;
            }
        }
        if (view instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) view;
            for (int i = 0; i < vg.getChildCount(); i++) {
                EditText found = findWhatsAppEditText(vg.getChildAt(i));
                if (found != null) return found;
            }
        }
        return null;
    }

    private String getCurrentDeviceLockId() {
        String rawId = Settings.Secure.getString(getContentResolver(), Settings.Secure.ANDROID_ID);
        return (rawId == null || rawId.trim().isEmpty()) ? "UNKNOWN_DEVICE" : rawId.trim();
    }

    private String normalizeWaLockKey(String phone) {
        if (phone == null) return "";
        String digits = phone.replaceAll("[^0-9]", "");
        if (digits.startsWith("03") && digits.length() == 11) {
            return "92" + digits.substring(1);
        }
        return digits;
    }

    public boolean bindWhatsAppToThisDevice(String rawWhatsAppNumber) {
        String cleanWa = normalizeWaLockKey(rawWhatsAppNumber);
        if (cleanWa.isEmpty()) {
            return false;
        }

        SharedPreferences lockPrefs = getSharedPreferences(WA_LOCK_PREFS, MODE_PRIVATE);
        String currentDeviceId = getCurrentDeviceLockId();
        String lockKey = "wa_" + cleanWa;
        String ownerDeviceId = lockPrefs.getString(lockKey, null);

        if (ownerDeviceId != null && !ownerDeviceId.equals(currentDeviceId)) {
            Toast.makeText(
                    this,
                    "Is WhatsApp number par pehle se bana hua hai (kisi aur mobile par registered hai).",
                    Toast.LENGTH_LONG
            ).show();
            return false;
        }

        lockPrefs.edit()
                .putString(lockKey, currentDeviceId)
                .putString(KEY_LOCKED_WA, cleanWa)
                .apply();
        return true;
    }

    public String formatMyWaPhone(String rawPhone) {
        return normalizeWaLockKey(rawPhone);
    }

    public void sendToMyWhatsapp(String phoneNumber, String message) {
        if (!bindWhatsAppToThisDevice(phoneNumber)) {
            return;
        }
        try {
            String cleanPhone = formatMyWaPhone(phoneNumber);
            if (TextUtils.isEmpty(cleanPhone)) return;
            String url = "https://wa.me/" + cleanPhone + "?text=" + Uri.encode(message == null ? "" : message);
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "WhatsApp open nahi ho saka.", Toast.LENGTH_SHORT).show();
        }
    }

    public void notifyNewNumber(String matchedNumber, String waPhone) {
        if (TextUtils.isEmpty(matchedNumber)) return;
        if (!TextUtils.isEmpty(waPhone) && !bindWhatsAppToThisDevice(waPhone)) {
            return;
        }
        Toast.makeText(this, "Matched: " + matchedNumber, Toast.LENGTH_SHORT).show();
        if (!TextUtils.isEmpty(waPhone)) {
            sendToMyWhatsapp(waPhone, "Matched Number: " + matchedNumber);
        }
    }

    public void setBgMode(boolean enabled) {
        this.bgModeEnabled = enabled;
        Intent svcIntent = new Intent(this, HuntBgService.class);
        if (enabled) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(svcIntent);
            } else {
                startService(svcIntent);
            }
        } else {
            stopService(svcIntent);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (bgModeEnabled && !isHuntServiceRunning()) {
            setBgMode(true);
        }
    }

    private boolean isHuntServiceRunning() {
        ActivityManager manager = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
        if (manager == null) return false;
        for (ActivityManager.RunningServiceInfo info : manager.getRunningServices(Integer.MAX_VALUE)) {
            if (HuntBgService.class.getName().equals(info.service.getClassName())) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void run() {
        mainHandler.post(() -> {
            // UI runner hook
        });
    }

    public static class HuntBgService extends Service {
        @Override
        public void onCreate() {
            super.onCreate();
            createChannelIfNeeded();
            Notification notification = new NotificationCompat.Builder(this, BG_CHANNEL_ID)
                    .setContentTitle("Hidayat BMN Pro V2")
                    .setContentText("Background search active")
                    .setSmallIcon(android.R.drawable.ic_menu_search)
                    .setColor(Color.parseColor("#F5C43D"))
                    .build();
            startForeground(101, notification);
        }

        @Override
        public int onStartCommand(Intent intent, int flags, int startId) {
            return START_STICKY;
        }

        @Nullable
        @Override
        public IBinder onBind(Intent intent) {
            return null;
        }

        private void createChannelIfNeeded() {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
                if (nm != null) {
                    NotificationChannel ch = new NotificationChannel(
                            BG_CHANNEL_ID,
                            "Hidayat Background Service",
                            NotificationManager.IMPORTANCE_LOW
                    );
                    nm.createNotificationChannel(ch);
                }
            }
        }
    }
}
