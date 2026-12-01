package com.peshawar.ufonebmn;

import android.annotation.SuppressLint;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.Locale;
import java.util.Random;

public class MainActivity extends AppCompatActivity {

    private static final String CONFIG_URL = "https://raw.githubusercontent.com/mrpeshori1030/Hidayat-BMN-Pro-V2/main/config.json";

    private WebView webView;
    private LinearLayout webHolder;
    private EditText etCustomDigits, etSevenDigits, etUserName, etUserPhone;
    private Button btnHunt, btnToggleWeb, btnDateFilter, btnWhatsAppAdmin, btnRenewTop, btnSearch7;
    private TextView tvStats, tvStatusBadge, tvLiveSeries, tvNoticeBanner, tvLockTitle, tvLockReason, tvDeviceBadge;
    private LinearLayout listContainer, presetContainer, lockOverlay, registerOverlay;

    private String activeMode = "CODE9";
    private String selectedDateFilter = "ALL";
    private String targetOffer = "Classic Offer";
    private String adminWhatsApp = "923359005000";
    private String deviceId = "HDY-0000";
    private String userName = "", userPhone = "";

    private int trialDays = 7;
    private int paidDaysGranted = 0;
    private int delayMin = 3800, delayMax = 5500;
    private boolean isHunting = false, isWebVisible = false, isAppLocked = false;
    private int totalScanned = 0;

    private long seqStart = 9000, seqCurrent = 9000, seqEnd = 99999999L, seqStep = 1, stepCounter = 0;
    private int seqLen = 4;

    private final ArrayList<String> savedNumbers = new ArrayList<>();
    private final ArrayList<String> savedDates = new ArrayList<>();
    private final ArrayList<String> savedTags = new ArrayList<>();
    private final HashSet<String> seenNumbers = new HashSet<>();

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random random = new Random();

    private final Runnable huntRunnable = new Runnable() {
        @Override
        public void run() {
            if (!isHunting || isAppLocked) return;
            String query = getNextQuery();
            stepCounter++;
            String modeTag = "CODE9".equals(activeMode) ? "0330-0337 + 9" : "AUTO SCAN";
            tvLiveSeries.setText(modeTag + ": \"" + query + "\"  •  Loop #" + stepCounter);
            runUfoneScraperJS(query);
            int span = Math.max(500, delayMax - delayMin);
            handler.postDelayed(this, delayMin + random.nextInt(span));
        }
    };

    private final Runnable remoteSyncRunnable = new Runnable() {
        @Override
        public void run() {
            fetchRemoteConfig();
            handler.postDelayed(this, 10000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        try {
            initUserAndDevice();

            FrameLayout frameRoot = new FrameLayout(this);

            LinearLayout root = new LinearLayout(this);
            root.setOrientation(LinearLayout.VERTICAL);
            root.setBackgroundColor(Color.parseColor("#060D1A"));
            root.setPadding(dp(6), dp(5), dp(6), dp(5));

            LinearLayout header = new LinearLayout(this);
            header.setOrientation(LinearLayout.VERTICAL);
            header.setBackground(box("#12233E", "#FF6B00", 10));
            header.setPadding(dp(8), dp(6), dp(8), dp(6));

            LinearLayout titleRow = new LinearLayout(this);
            titleRow.setOrientation(LinearLayout.HORIZONTAL);
            titleRow.setGravity(Gravity.CENTER_VERTICAL);

            TextView simBadge = new TextView(this);
            simBadge.setText(" SIM ");
            simBadge.setTextColor(Color.parseColor("#060D1A"));
            simBadge.setTextSize(11);
            simBadge.setTypeface(null, Typeface.BOLD);
            simBadge.setBackground(box("#F5D06F", "#FF6B00", 6));
            simBadge.setPadding(dp(6), dp(2), dp(6), dp(2));

            TextView tvTitle = new TextView(this);
            tvTitle.setText("  HIDAYAT UFONE BMN PRO");
            tvTitle.setTextColor(Color.parseColor("#FF7A1A"));
            tvTitle.setTextSize(16);
            tvTitle.setTypeface(null, Typeface.BOLD);
            tvTitle.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));

            tvStatusBadge = new TextView(this);
            tvStatusBadge.setText("● TRIAL");
            tvStatusBadge.setTextColor(Color.parseColor("#4ADE80"));
            tvStatusBadge.setTextSize(11);
            tvStatusBadge.setTypeface(null, Typeface.BOLD);

            titleRow.addView(simBadge);
            titleRow.addView(tvTitle);
            titleRow.addView(tvStatusBadge);
            header.addView(titleRow);

            LinearLayout idRow = rowLayout(dp(3), 0);
            idRow.setGravity(Gravity.CENTER_VERTICAL);
            tvDeviceBadge = new TextView(this);
            tvDeviceBadge.setText("ID: " + deviceId + " | " + getRemainingLabel());
            tvDeviceBadge.setTextColor(Color.parseColor("#38BDF8"));
            tvDeviceBadge.setTextSize(11);
            tvDeviceBadge.setTypeface(null, Typeface.BOLD);
            tvDeviceBadge.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));

            btnRenewTop = makeBtn("💬 WHATSAPP ADMIN", "#15803D", "#4ADE80", 10, 32);
            btnRenewTop.setLayoutParams(new LinearLayout.LayoutParams(-2, dp(32)));
            btnRenewTop.setPadding(dp(10), 0, dp(10), 0);
            btnRenewTop.setOnClickListener(v -> openWhatsAppAdmin("Assalam-o-Alaikum Hidayat Bhai! Mujhe Ufone BMN Pro ka 30-din ka package chahiye."));

            idRow.addView(tvDeviceBadge);
            idRow.addView(btnRenewTop);
            header.addView(idRow);

            tvNoticeBanner = new TextView(this);
            tvNoticeBanner.setText("Classic Offer Locked • Safe Speed • 0330-0337 Exact Match");
            tvNoticeBanner.setTextColor(Color.parseColor("#F5D06F"));
            tvNoticeBanner.setTextSize(11);
            tvNoticeBanner.setTypeface(null, Typeface.BOLD);
            tvNoticeBanner.setPadding(0, dp(2), 0, 0);
            header.addView(tvNoticeBanner);

            tvStats = new TextView(this);
            tvStats.setText("Scanned: 0  |  Saved: 0");
            tvStats.setTextColor(Color.WHITE);
            tvStats.setTextSize(12);
            tvStats.setTypeface(null, Typeface.BOLD);
            header.addView(tvStats);

            tvLiveSeries = new TextView(this);
            tvLiveSeries.setText("Tap any Series button below or Search 7 Digits");
            tvLiveSeries.setTextColor(Color.parseColor("#38BDF8"));
            tvLiveSeries.setTextSize(11);
            tvLiveSeries.setTypeface(null, Typeface.BOLD);
            header.addView(tvLiveSeries);
            root.addView(header);

            presetContainer = new LinearLayout(this);
            presetContainer.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams pcLp = new LinearLayout.LayoutParams(-1, -2);
            pcLp.setMargins(0, dp(4), 0, dp(2));
            presetContainer.setLayoutParams(pcLp);
            root.addView(presetContainer);
            loadDefaultPresets();

            LinearLayout sevenCard = rowLayout(dp(1), dp(3));
            sevenCard.setBackground(box("#172554", "#3B82F6", 9));
            sevenCard.setPadding(dp(5), dp(4), dp(5), dp(4));

            etSevenDigits = new EditText(this);
            etSevenDigits.setHint("7-Digit Manual (e.g. 5551234)");
            etSevenDigits.setInputType(InputType.TYPE_CLASS_NUMBER);
            etSevenDigits.setFilters(new InputFilter[]{new InputFilter.LengthFilter(7)});
            etSevenDigits.setHintTextColor(Color.parseColor("#93C5FD"));
            etSevenDigits.setTextColor(Color.WHITE);
            etSevenDigits.setTextSize(13);
            etSevenDigits.setTypeface(null, Typeface.BOLD);
            etSevenDigits.setBackground(box("#0F172A", "#60A5FA", 7));
            etSevenDigits.setPadding(dp(8), dp(6), dp(8), dp(6));
            etSevenDigits.setLayoutParams(new LinearLayout.LayoutParams(0, dp(44), 1.35f));

            btnSearch7 = makeBtn("🔍 7-DIGIT FINDER", "#2563EB", "#93C5FD", 12, 44);
            LinearLayout.LayoutParams s7Lp = new LinearLayout.LayoutParams(0, dp(44), 1.0f);
            s7Lp.setMargins(dp(4), 0, 0, 0);
            btnSearch7.setLayoutParams(s7Lp);
            btnSearch7.setOnClickListener(v -> {
                if (isAppLocked) return;
                String d7 = etSevenDigits.getText().toString().trim();
                if (d7.length() != 7) {
                    Toast.makeText(this, "Meharbani karke pooray 7 digits likhein!", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (isHunting) toggleHunt();
                activeMode = "EXACT7";
                btnSearch7.setText("⏳ CHECKING...");
                tvLiveSeries.setText("Checking 0330-0337 + " + d7 + " (Intezar karein...)");
                runUfoneScraperJS(d7);
            });
            sevenCard.addView(etSevenDigits);
            sevenCard.addView(btnSearch7);
            root.addView(sevenCard);

            LinearLayout ctrlCard = new LinearLayout(this);
            ctrlCard.setOrientation(LinearLayout.VERTICAL);
            ctrlCard.setBackground(box("#0F1D33", "#334155", 9));
            ctrlCard.setPadding(dp(5), dp(5), dp(5), dp(5));

            etCustomDigits = new EditText(this);
            etCustomDigits.setHint("4 Hindse (e.g. 9123) ya Custom Series likhein");
            etCustomDigits.setInputType(InputType.TYPE_CLASS_NUMBER);
            etCustomDigits.setHintTextColor(Color.parseColor("#94A3B8"));
            etCustomDigits.setTextColor(Color.WHITE);
            etCustomDigits.setTextSize(13);
            etCustomDigits.setTypeface(null, Typeface.BOLD);
            etCustomDigits.setBackground(box("#162844", "#475569", 7));
            etCustomDigits.setPadding(dp(8), dp(7), dp(8), dp(7));
            ctrlCard.addView(etCustomDigits);

            LinearLayout actRow = rowLayout(dp(4), 0);
            btnHunt = makeBtn("▶ START AUTO HUNT", "#16A34A", "#4ADE80", 14, 46);
            btnHunt.setLayoutParams(new LinearLayout.LayoutParams(0, dp(46), 1.55f));
            btnHunt.setOnClickListener(v -> {
                if (!isHunting) {
                    String txt = etCustomDigits.getText().toString().trim();
                    if (!txt.isEmpty()) activateCustom(txt);
                }
                toggleHunt();
            });

            btnToggleWeb = makeBtn("LIVE SITE", "#1E3A5F", "#38BDF8", 12, 46);
            LinearLayout.LayoutParams wLp = new LinearLayout.LayoutParams(0, dp(46), 0.75f);
            wLp.setMargins(dp(4), 0, 0, 0);
            btnToggleWeb.setLayoutParams(wLp);
            btnToggleWeb.setOnClickListener(v -> {
                isWebVisible = !isWebVisible;
                webHolder.setVisibility
