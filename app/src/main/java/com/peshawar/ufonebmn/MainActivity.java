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
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationCompat;

public class MainActivity extends AppCompatActivity {

    private static final String WA_LOCK_PREFS = "HidayatWaLockRegistry";
    private static final String KEY_LOCKED_WA = "locked_wa_number";
    private static final String BG_CHANNEL_ID = "hidayat_bmn_bg_channel";
    private static final String COLOR_BG = "#0B0A08";
    private static final String COLOR_CARD = "#17140D";
    private static final String COLOR_GOLD = "#F5C43D";
    private static final String COLOR_TEXT = "#EFE6CE";

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private boolean bgModeEnabled = false;
    private TextView tvStatus;
    private EditText etWaInput;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(Color.parseColor(COLOR_BG));
        scrollView.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(36, 36, 36, 36);
        scrollView.addView(root);

        TextView tvTitle = new TextView(this);
        tvTitle.setText("HIDAYAT BMN PRO V2");
        tvTitle.setTextColor(Color.parseColor(COLOR_GOLD));
        tvTitle.setTextSize(22f);
        tvTitle.setTypeface(null, Typeface.BOLD);
        root.addView(tvTitle);

        TextView tvDevice = new TextView(this);
        tvDevice.setText("Device ID: " + getCurrentDeviceLockId());
        tvDevice.setTextColor(Color.parseColor(COLOR_TEXT));
        tvDevice.setTextSize(13f);
        tvDevice.setPadding(0, 12, 0, 18);
        root.addView(tvDevice);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(28, 28, 28, 28);
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(Color.parseColor(COLOR_CARD));
        cardBg.setCornerRadius(20f);
        cardBg.setStroke(2, Color.parseColor(COLOR_GOLD));
        card.setBackground(cardBg);
        root.addView(card);

        TextView tvWaLabel = new TextView(this);
        tvWaLabel.setText("WhatsApp Number (1 Number = 1 Mobile)");
        tvWaLabel.setTextColor(Color.parseColor(COLOR_GOLD));
        tvWaLabel.setTextSize(14f);
        tvWaLabel.setTypeface(null, Typeface.BOLD);
        card.addView(tvWaLabel);

        etWaInput = new EditText(this);
        etWaInput.setHint("03xxxxxxxxx");
        etWaInput.setHintTextColor(Color.parseColor("#8C826A"));
        etWaInput.setTextColor(Color.WHITE);
        etWaInput.setInputType(InputType.TYPE_CLASS_PHONE);
        etWaInput.setPadding(24, 24, 24, 24);
        LinearLayout.LayoutParams etParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        etParams.setMargins(0, 16, 0, 18);
        etWaInput.setLayoutParams(etParams);
        card.addView(etWaInput);

        Button btnLockWa = new Button(this);
        btnLockWa.setText("Lock WhatsApp To This Mobile");
        btnLockWa.setBackgroundColor(Color.parseColor(COLOR_GOLD));
        btnLockWa.setTextColor(Color.parseColor("#0E0E0E"));
        btnLockWa.setTypeface(null, Typeface.BOLD);
        card.addView(btnLockWa);

        tvStatus = new TextView(this);
        tvStatus.setText("Status: Ready");
        tvStatus.setTextColor(Color.parseColor(COLOR_TEXT));
        tvStatus.setTextSize(14f);
        tvStatus.setPadding(0, 24, 0, 0);
        tvStatus.setGravity(Gravity.START);
        root.addView(tvStatus);

        SharedPreferences lockPrefs = getSharedPreferences(WA_LOCK_PREFS, MODE_PRIVATE);
        String savedWa = lockPrefs.getString(KEY_LOCKED_WA, "");
        if (!TextUtils.isEmpty(savedWa)) {
            etWaInput.setText(savedWa);
            bindWhatsAppToThisDevice(savedWa);
        }

        btnLockWa.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String entered = etWaInput.getText().toString().trim();
                if (TextUtils.isEmpty(entered)) {
                    Toast.makeText(MainActivity.this, "Pehle WhatsApp number likhein.", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (!bindWhatsAppToThisDevice(entered)) {
                    etWaInput.setText("");
                }
            }
        });

        setContentView(scrollView);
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
            String msg = "Is WhatsApp number pe pehle se ek mobile mein account chal raha hai.";
            if (tvStatus != null) tvStatus.setText("Status: Blocked - " + msg);
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
            return false;
        }

        lockPrefs.edit()
                .putString(lockKey, currentDeviceId)
                .putString(KEY_LOCKED_WA, cleanWa)
                .apply();

        if (tvStatus != null) {
            tvStatus.setText("Status: Locked to this device (" + cleanWa + ")");
        }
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
                    .setColor(Color.parseColor(COLOR_GOLD))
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
