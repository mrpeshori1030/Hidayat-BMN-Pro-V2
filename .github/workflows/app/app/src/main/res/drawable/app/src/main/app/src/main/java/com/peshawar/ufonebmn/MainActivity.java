package com.peshawar.ufonebmn;

import android.annotation.SuppressLint;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.text.*;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import org.json.*;
import java.io.*;
import java.net.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends AppCompatActivity {
    private static final String CFG_URL = "https://raw.githubusercontent.com/mrpeshori1030/Hidayat-BMN-Pro-V2/main/config.json";
    private WebView webView;
    private LinearLayout webHolder, listContainer, presetContainer, lockOverlay, registerOverlay;
    private EditText etCustom, etSeven, etName, etPhone;
    private Button btnHunt, btnWeb, btnDate, btnWaLock, btnSearch7;
    private TextView tvStats, tvStatus, tvLive, tvNotice, tvLockTitle, tvLockMsg, tvDev;
    private String mode = "CODE9", dateFilter = "ALL", offer = "Classic Offer", waAdmin = "923359005000", devId = "HDY-0000", uName = "", uPhone = "";
    private int trialDays = 7, paidDays = 0, dMin = 3800, dMax = 5500, scanned = 0, seqLen = 4;
    private boolean hunting = false, webVis = false, locked = false;
    private long seqStart = 9000, seqCur = 9000, seqEnd = 99999999L, seqStep = 1, loopCnt = 0;
    private final ArrayList<String> nums = new ArrayList<>(), dts = new ArrayList<>(), tgs = new ArrayList<>();
    private final HashSet<String> seen = new HashSet<>();
    private final Handler h = new Handler(Looper.getMainLooper());
    private final Random rnd = new Random();

    private final Runnable huntTask = new Runnable() {
        @Override public void run() {
            if (!hunting || locked) return;
            if (seqCur > seqEnd) seqCur = seqStart;
            String q = String.format(Locale.US, "%0" + seqLen + "d", seqCur);
            seqCur += seqStep; loopCnt++;
            tvLive.setText(("CODE9".equals(mode) ? "0330-0337 + 9" : "AUTO SCAN") + ": \"" + q + "\" • Loop #" + loopCnt);
            scrapeJS(q);
            h.postDelayed(this, dMin + rnd.nextInt(Math.max(500, dMax - dMin)));
        }
    };

    private final Runnable syncTask = new Runnable() {
        @Override public void run() { syncConfig(); h.postDelayed(this, 10000); }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        try {
            initDevice();
            FrameLayout rootFrame = new FrameLayout(this);
            LinearLayout root = col("#060D1A", 6);

            LinearLayout hdr = col("#12233E", 7); hdr.setBackground(box("#12233E", "#FF6B00", 10));
            LinearLayout r1 = row(0, 0); r1.setGravity(Gravity.CENTER_VERTICAL);
            TextView sim = txt(" SIM ", "#060D1A", 11); sim.setBackground(box("#F5D06F", "#FF6B00", 6)); sim.setPadding(dp(6), dp(2), dp(6), dp(2));
            TextView ttl = txt("  HIDAYAT UFONE BMN PRO", "#FF7A1A", 16); ttl.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
            tvStatus = txt("● TRIAL", "#4ADE80", 11);
            r1.addView(sim); r1.addView(ttl); r1.addView(tvStatus); hdr.addView(r1);

            LinearLayout r2 = row(3, 0); r2.setGravity(Gravity.CENTER_VERTICAL);
            tvDev = txt("ID: " + devId + " | " + remLabel(), "#38BDF8", 11); tvDev.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
            Button bWa = btn("💬 WHATSAPP ADMIN", "#15803D", "#4ADE80", 10, 32);
            bWa.setLayoutParams(new LinearLayout.LayoutParams(-2, dp(32))); bWa.setPadding(dp(10), 0, dp(10), 0);
            bWa.setOnClickListener(v -> openWA("Assalam-o-Alaikum Hidayat Bhai! Mujhe Ufone BMN Pro ka 30-din ka package chahiye."));
            r2.addView(tvDev); r2.addView(bWa); hdr.addView(r2);

            tvNotice = txt("Classic Offer Locked • Safe Speed • 0330-0337 Exact Match", "#F5D06F", 11);
            tvStats = txt("Scanned: 0  |  Saved: 0", "#FFFFFF", 12);
            tvLive = txt
