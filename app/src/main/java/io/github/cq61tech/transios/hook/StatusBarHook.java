package io.github.cq61tech.transios.hook;

import android.annotation.SuppressLint;
import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.database.ContentObserver;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.BatteryManager;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.telephony.ServiceState;
import android.telephony.SignalStrength;
import android.telephony.SubscriptionManager;
import android.telephony.TelephonyCallback;
import android.telephony.TelephonyDisplayInfo;
import android.telephony.TelephonyManager;
import android.text.format.DateFormat;
import android.util.Log;
import android.util.TypedValue;
import android.view.DisplayCutout;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.ViewTreeObserver;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.text.SimpleDateFormat;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

import io.github.cq61tech.transios.data.TransiOSPrefs;
import io.github.libxposed.api.XposedModule;

@SuppressLint({"DiscouragedApi", "MissingPermission"})
public final class StatusBarHook {
    private static final String TAG = "TransiOS-StatusBar";
    private static final String SYSTEMUI_PKG = "com.android.systemui";

    private static final String CLOCK_CLASS = "com.android.systemui.statusbar.policy.Clock";
    private static final String STATUS_BAR_VIEW_CLASS = "com.android.systemui.statusbar.phone.PhoneStatusBarView";
    private static final String PHONE_SB_CONTROLLER_CLASS = "com.android.systemui.statusbar.phone.PhoneStatusBarViewController";
    private static final String KEYGUARD_SB_VIEW_CLASS = "com.android.systemui.statusbar.phone.KeyguardStatusBarView";
    private static final String KEYGUARD_SB_CONTROLLER_CLASS = "com.android.systemui.statusbar.phone.KeyguardStatusBarViewController";
    private static final String STATUS_ICON_CONTAINER_CLASS = "com.android.systemui.statusbar.phone.StatusIconContainer";
    private static final String BATTERY_METER_VIEW_CLASS = "com.android.systemui.battery.BatteryMeterView";
    private static final String CARRIER_TEXT_CLASS = "com.android.keyguard.CarrierText";
    private static final String BATTERY_CONTROLLER_CLASS = "com.android.systemui.statusbar.policy.BatteryControllerImpl";
    private static final String MODERN_SB_VIEW_CLASS = "com.android.systemui.statusbar.pipeline.shared.ui.view.ModernStatusBarView";

    private static final String TAG_HOME_CLUSTER = "transios_sb_cluster_home";
    private static final String TAG_KEYGUARD_CLUSTER = "transios_sb_cluster_keyguard";
    private static final String TAG_DND_MOON = "transios_sb_dnd_moon";
    private static final String TAG_MIRROR_CLOCK = "transios_sb_mirror_clock";

    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    private static volatile XposedModule xposedModule;
    private static volatile SharedPreferences activePrefs;

    @SuppressWarnings("FieldCanBeLocal")
    private static SharedPreferences.OnSharedPreferenceChangeListener prefChangeListener;

    private static final Set<TextView> trackedHomeClocks =
            Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    private static final Set<View> trackedHomeRoots =
            Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    private static final Set<View> trackedKeyguardRoots =
            Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    private static final Set<IosStatusClusterView> trackedClusters =
            Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    private static final Set<IosDndMoonView> trackedMoonViews =
            Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    private static final Set<IosMirrorClockBox> trackedMirrorClocks =
            Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

    private static final Map<View, Integer> savedStockVisibilities =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<View, int[]> savedBarPaddings =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static final Set<ViewGroup> guardedHosts =
            Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

    private static final Set<Network> activeWifiNetworks =
            Collections.newSetFromMap(new ConcurrentHashMap<>());

    private static volatile boolean monitorsRegistered = false;
    private static volatile boolean loggedHomeAttach = false;
    private static volatile boolean loggedKeyguardAttach = false;
    private static volatile boolean layoutGuardRunning = false;
    private static volatile boolean secondsTickerRunning = false;

    private static volatile int batteryLevel = 84;
    private static volatile boolean batteryCharging = false;
    private static volatile boolean batteryPowerSave = false;

    private static volatile boolean airplaneMode = false;
    private static volatile boolean dndActive = false;

    private static volatile int mobileSignalLevel = 4;
    private static volatile int mobileMaxLevel = 4;
    private static volatile boolean mobileInService = true;
    private static volatile boolean mobileDataConnected = false;
    private static volatile String mobileDataTypeLabel = "";

    private static volatile boolean wifiConnected = false;
    private static volatile int wifiSignalLevel = 3;

    private static volatile int homeStatusBarTint = Color.WHITE;
    private static volatile int lastClockNaturalTint = Color.WHITE;
    private static volatile Collection<?> lastDarkAreas = null;

    private static volatile TelephonyManager boundTelephonyManager;
    private static volatile Object boundTelephonyCallback;
    private static volatile int boundSubId = SubscriptionManager.INVALID_SUBSCRIPTION_ID;

    private static final Runnable SECONDS_TICKER = new Runnable() {
        @Override
        public void run() {
            SharedPreferences prefs = activePrefs;
            if (prefs == null || !isActive(prefs) || !prefs.getBoolean(TransiOSPrefs.KEY_SB_CLOCK_SECONDS, false)) {
                secondsTickerRunning = false;
                return;
            }
            updateAllClockTextsOnly(prefs);
            long delay = 1000L - (System.currentTimeMillis() % 1000L);
            if (delay < 120L) delay += 1000L;
            MAIN_HANDLER.postDelayed(this, delay);
        }
    };

    private StatusBarHook() {}

    public static void install(XposedModule module, ClassLoader classLoader, SharedPreferences prefs) {
        xposedModule = module;
        activePrefs = prefs;
        registerLivePreferenceSync(prefs);
        hookClock(module, classLoader, prefs);
        hookStatusBarContainers(module, classLoader, prefs);
        hookBatteryAndTintSignals(module, classLoader, prefs);
        ensureSecondsTicker(prefs);
    }

    private static void logInfo(String msg) {
        XposedModule m = xposedModule;
        if (m != null) {
            m.log(Log.INFO, TAG, msg);
        }
    }

    private static void logWarn(String msg) {
        XposedModule m = xposedModule;
        if (m != null) {
            m.log(Log.WARN, TAG, msg);
        }
    }

    private static boolean isActive(SharedPreferences prefs) {
        return prefs != null
                && prefs.getBoolean(TransiOSPrefs.KEY_MASTER_ENABLED, true)
                && prefs.getBoolean(TransiOSPrefs.KEY_SB_ENABLED, true);
    }

    private static String currentEra(SharedPreferences prefs) {
        return prefs.getString(TransiOSPrefs.KEY_SB_ERA, "ios26");
    }

    private static String currentBatteryPercentMode(SharedPreferences prefs) {
        return prefs.getString(TransiOSPrefs.KEY_SB_BATTERY_PERCENT, "inside");
    }

    private static void registerLivePreferenceSync(SharedPreferences prefs) {
        prefChangeListener = (sharedPreferences, key) -> MAIN_HANDLER.post(() -> {
            activePrefs = sharedPreferences;
            ensureSecondsTicker(sharedPreferences);
            refreshAllViews(sharedPreferences);
        });
        try {
            prefs.registerOnSharedPreferenceChangeListener(prefChangeListener);
        } catch (Throwable ignored) {}
    }

    private static void ensureSecondsTicker(SharedPreferences prefs) {
        boolean needTicker = isActive(prefs) && prefs.getBoolean(TransiOSPrefs.KEY_SB_CLOCK_SECONDS, false);
        if (needTicker && !secondsTickerRunning) {
            secondsTickerRunning = true;
            MAIN_HANDLER.removeCallbacks(SECONDS_TICKER);
            long delay = 1000L - (System.currentTimeMillis() % 1000L);
            MAIN_HANDLER.postDelayed(SECONDS_TICKER, delay);
        } else if (!needTicker && secondsTickerRunning) {
            secondsTickerRunning = false;
            MAIN_HANDLER.removeCallbacks(SECONDS_TICKER);
        }
    }

    private static void refreshAllViews(SharedPreferences prefs) {
        synchronized (trackedHomeRoots) {
            for (View root : trackedHomeRoots) {
                if (root != null) {
                    applyBarInsets(root, prefs);
                    attachOrUpdateClusterOnRoot(root, TAG_HOME_CLUSTER, true, prefs);
                }
            }
        }
        synchronized (trackedKeyguardRoots) {
            for (View kgRoot : trackedKeyguardRoots) {
                if (kgRoot != null) {
                    attachOrUpdateClusterOnRoot(kgRoot, TAG_KEYGUARD_CLUSTER, false, prefs);
                    syncKeyguardClusterTint(kgRoot);
                }
            }
        }
        synchronized (trackedHomeClocks) {
            for (TextView tv : trackedHomeClocks) {
                if (tv != null) {
                    applyClockAndMoon(tv, prefs);
                }
            }
        }
        notifyClusterStateChanged();
        notifyDndStateChanged(prefs);
    }

    private static void updateAllClockTextsOnly(SharedPreferences prefs) {
        synchronized (trackedHomeClocks) {
            for (TextView tv : trackedHomeClocks) {
                if (tv != null && tv.isAttachedToWindow()) {
                    String formatted = formatIosClockText(tv.getContext(), prefs);
                    tv.setText(formatted);
                }
            }
        }
        synchronized (trackedMirrorClocks) {
            for (IosMirrorClockBox box : trackedMirrorClocks) {
                if (box != null && box.isAttachedToWindow() && box.getVisibility() == View.VISIBLE) {
                    box.clockText.setText(formatIosClockText(box.getContext(), prefs));
                }
            }
        }
    }

    private static void hookClock(XposedModule module, ClassLoader classLoader, SharedPreferences prefs) {
        try {
            Class<?> clockClass = Class.forName(CLOCK_CLASS, false, classLoader);
            int hookedCount = 0;
            for (Method method : clockClass.getDeclaredMethods()) {
                String name = method.getName();
                if ("updateClock".equals(name)) {
                    try {
                        module.deoptimize(method);
                    } catch (Throwable ignored) {}
                    module.hook(method).intercept(chain -> {
                        Object result = chain.proceed();
                        try {
                            if (chain.getThisObject() instanceof TextView tv) {
                                ensureSystemStateMonitorsRegistered(tv.getContext());
                                View homeRoot = findAncestorByClassName(tv, STATUS_BAR_VIEW_CLASS);
                                if (homeRoot != null && isPrimaryHomeClock(tv, homeRoot)) {
                                    trackedHomeClocks.add(tv);
                                    trackedHomeRoots.add(homeRoot);
                                    ensureSecondsTicker(prefs);
                                    applyClockAndMoon(tv, prefs);
                                    attachOrUpdateClusterOnRoot(homeRoot, TAG_HOME_CLUSTER, true, prefs);
                                }
                            }
                        } catch (Throwable t) {
                            logWarn("Clock update hook error: " + t.getMessage());
                        }
                        return result;
                    });
                    hookedCount++;
                } else if ("onDarkChanged".equals(name)) {
                    module.hook(method).intercept(chain -> {
                        Object result = chain.proceed();
                        try {
                            Object target = chain.getThisObject();
                            Object[] args = chain.getArgs().toArray();
                            if (target instanceof TextView tv && args.length >= 3 && args[2] instanceof Integer rawTint) {
                                View homeRoot = findAncestorByClassName(tv, STATUS_BAR_VIEW_CLASS);
                                if (homeRoot != null && isPrimaryHomeClock(tv, homeRoot)) {
                                    Collection<?> areas = (args[0] instanceof Collection<?> c) ? c : null;
                                    lastDarkAreas = areas;
                                    int naturalTint = computeAreaTint(areas, tv, rawTint);
                                    lastClockNaturalTint = naturalTint;
                                    if (isActive(prefs) && prefs.getBoolean(TransiOSPrefs.KEY_SB_CLOCK_PILL, false)) {
                                        tv.setTextColor(Color.WHITE);
                                    }
                                    updateMoonAndMirrorTint(naturalTint, prefs);
                                    updateHomeClustersTint(areas, rawTint);
                                }
                            }
                        } catch (Throwable ignored) {}
                        return result;
                    });
                    hookedCount++;
                } else if ("onColorsChanged".equals(name)) {
                    module.hook(method).intercept(chain -> {
                        Object result = chain.proceed();
                        try {
                            if (chain.getThisObject() instanceof TextView tv) {
                                View homeRoot = findAncestorByClassName(tv, STATUS_BAR_VIEW_CLASS);
                                if (homeRoot != null && isPrimaryHomeClock(tv, homeRoot)) {
                                    int natural = tv.getCurrentTextColor();
                                    lastClockNaturalTint = natural;
                                    if (isActive(prefs) && prefs.getBoolean(TransiOSPrefs.KEY_SB_CLOCK_PILL, false)) {
                                        tv.setTextColor(Color.WHITE);
                                    }
                                    updateMoonAndMirrorTint(natural, prefs);
                                }
                            }
                        } catch (Throwable ignored) {}
                        return result;
                    });
                    hookedCount++;
                }
            }
            logInfo("Hooked Clock methods: " + hookedCount);
        } catch (Throwable t) {
            logWarn("Failed to hook Clock: " + t.getMessage());
        }
    }

    private static boolean isPrimaryHomeClock(TextView tv, View homeRoot) {
        View startClock = findFirstClockInStartArea(homeRoot);
        return startClock == null || startClock == tv;
    }

    private static View findFirstClockInStartArea(View homeRoot) {
        if (!(homeRoot instanceof ViewGroup rootGroup)) return null;
        for (int i = 0; i < rootGroup.getChildCount(); i++) {
            View child = rootGroup.getChildAt(i);
            if (child instanceof LinearLayout barContents && barContents.getOrientation() == LinearLayout.HORIZONTAL) {
                if (barContents.getChildCount() > 0) {
                    View firstHalf = barContents.getChildAt(0);
                    View clock = findDescendantByClassName(firstHalf, CLOCK_CLASS);
                    if (clock != null) return clock;
                }
            }
        }
        return findDescendantByClassName(homeRoot, CLOCK_CLASS);
    }

    private static void hookStatusBarContainers(XposedModule module, ClassLoader classLoader, SharedPreferences prefs) {
        try {
            Class<?> barClass = Class.forName(STATUS_BAR_VIEW_CLASS, false, classLoader);
            int hooked = 0;
            for (Method m : barClass.getDeclaredMethods()) {
                String n = m.getName();
                if ("onAttachedToWindow".equals(n) || "onFinishInflate".equals(n)) {
                    module.hook(m).intercept(chain -> {
                        Object result = chain.proceed();
                        try {
                            if (chain.getThisObject() instanceof View view) {
                                trackedHomeRoots.add(view);
                                ensureSystemStateMonitorsRegistered(view.getContext());
                                applyBarInsets(view, prefs);
                                attachOrUpdateClusterOnRoot(view, TAG_HOME_CLUSTER, true, prefs);
                                view.post(() -> {
                                    applyBarInsets(view, prefs);
                                    attachOrUpdateClusterOnRoot(view, TAG_HOME_CLUSTER, true, prefs);
                                });
                            }
                        } catch (Throwable t) {
                            logWarn("PhoneStatusBarView hook error: " + t.getMessage());
                        }
                        return result;
                    });
                    hooked++;
                }
            }
            logInfo("Hooked PhoneStatusBarView lifecycle methods: " + hooked);
        } catch (Throwable t) {
            logWarn("PhoneStatusBarView hook skipped: " + t.getMessage());
        }

        try {
            Class<?> kgViewClass = Class.forName(KEYGUARD_SB_VIEW_CLASS, false, classLoader);
            int hooked = 0;
            for (Method m : kgViewClass.getDeclaredMethods()) {
                String n = m.getName();
                if ("onAttachedToWindow".equals(n) || "onFinishInflate".equals(n)) {
                    module.hook(m).intercept(chain -> {
                        Object res = chain.proceed();
                        try {
                            if (chain.getThisObject() instanceof View kgRoot) {
                                trackedKeyguardRoots.add(kgRoot);
                                ensureSystemStateMonitorsRegistered(kgRoot.getContext());
                                attachOrUpdateClusterOnRoot(kgRoot, TAG_KEYGUARD_CLUSTER, false, prefs);
                                syncKeyguardClusterTint(kgRoot);
                                kgRoot.post(() -> {
                                    attachOrUpdateClusterOnRoot(kgRoot, TAG_KEYGUARD_CLUSTER, false, prefs);
                                    syncKeyguardClusterTint(kgRoot);
                                });
                            }
                        } catch (Throwable t) {
                            logWarn("KeyguardStatusBarView hook error: " + t.getMessage());
                        }
                        return res;
                    });
                    hooked++;
                } else if ("onThemeChanged".equals(n) || "updateIconsAndTextColors".equals(n)) {
                    module.hook(m).intercept(chain -> {
                        Object res = chain.proceed();
                        try {
                            if (chain.getThisObject() instanceof View kgRoot) {
                                syncKeyguardClusterTint(kgRoot);
                            }
                        } catch (Throwable ignored) {}
                        return res;
                    });
                    hooked++;
                }
            }
            logInfo("Hooked KeyguardStatusBarView methods: " + hooked);
        } catch (Throwable t) {
            logWarn("KeyguardStatusBarView hook skipped: " + t.getMessage());
        }

        hookViewControllerAttach(module, classLoader, PHONE_SB_CONTROLLER_CLASS, TAG_HOME_CLUSTER, true, prefs);
        hookViewControllerAttach(module, classLoader, KEYGUARD_SB_CONTROLLER_CLASS, TAG_KEYGUARD_CLUSTER, false, prefs);
    }

    private static void hookViewControllerAttach(
            XposedModule module,
            ClassLoader classLoader,
            String controllerClassName,
            String clusterTag,
            boolean isHome,
            SharedPreferences prefs
    ) {
        try {
            Class<?> ctrlClass = Class.forName(controllerClassName, false, classLoader);
            for (Method m : ctrlClass.getDeclaredMethods()) {
                if ("onViewAttached".equals(m.getName())) {
                    module.hook(m).intercept(chain -> {
                        Object res = chain.proceed();
                        try {
                            Field viewField = findFieldRecursive(chain.getThisObject().getClass(), "mView");
                            if (viewField != null && viewField.get(chain.getThisObject()) instanceof View root) {
                                if (isHome) trackedHomeRoots.add(root);
                                else trackedKeyguardRoots.add(root);
                                ensureSystemStateMonitorsRegistered(root.getContext());
                                attachOrUpdateClusterOnRoot(root, clusterTag, isHome, prefs);
                                if (!isHome) {
                                    syncKeyguardClusterTint(root);
                                }
                            }
                        } catch (Throwable ignored) {}
                        return res;
                    });
                }
            }
        } catch (Throwable ignored) {}
    }

    private static void hookBatteryAndTintSignals(XposedModule module, ClassLoader classLoader, SharedPreferences prefs) {
        try {
            Class<?> bcClass = Class.forName(BATTERY_CONTROLLER_CLASS, false, classLoader);
            for (Method m : bcClass.getDeclaredMethods()) {
                String n = m.getName();
                if ("fireBatteryLevelChanged".equals(n)
                        || "firePowerSaveChanged".equals(n)
                        || "onReceive".equals(n)
                        || "dispatchSafeChange".equals(n)) {
                    module.hook(m).intercept(chain -> {
                        Object res = chain.proceed();
                        try {
                            syncStateFromBatteryController(chain.getThisObject(), prefs);
                        } catch (Throwable ignored) {}
                        return res;
                    });
                }
            }
        } catch (Throwable ignored) {}

        try {
            Class<?> modernClass = Class.forName(MODERN_SB_VIEW_CLASS, false, classLoader);
            for (Method m : modernClass.getDeclaredMethods()) {
                if ("onDarkChangedWithContrast".equals(m.getName())) {
                    module.hook(m).intercept(chain -> {
                        Object res = chain.proceed();
                        try {
                            Object[] args = chain.getArgs().toArray();
                            if (args.length >= 2 && args[1] instanceof Integer rawTint) {
                                Collection<?> areas = (args[0] instanceof Collection<?> c) ? c : null;
                                lastDarkAreas = areas;
                                updateHomeClustersTint(areas, rawTint);
                            }
                        } catch (Throwable ignored) {}
                        return res;
                    });
                }
            }
        } catch (Throwable ignored) {}
    }

    private static String formatIosClockText(Context ctx, SharedPreferences prefs) {
        boolean showSeconds = prefs.getBoolean(TransiOSPrefs.KEY_SB_CLOCK_SECONDS, false);
        String era = currentEra(prefs);
        boolean use24h = DateFormat.is24HourFormat(ctx);
        String timeBase = use24h
                ? (showSeconds ? "HH:mm:ss" : "HH:mm")
                : (showSeconds ? "h:mm:ss" : "h:mm");
        String pattern = "ipados".equals(era) ? (timeBase + "  EEE, MMM d") : timeBase;
        return new SimpleDateFormat(pattern, Locale.getDefault()).format(new Date());
    }

    private static void applyClockAndMoon(TextView tv, SharedPreferences prefs) {
        View homeRoot = findAncestorByClassName(tv, STATUS_BAR_VIEW_CLASS);
        boolean active = isActive(prefs);
        float density = tv.getResources().getDisplayMetrics().density;

        if (!active) {
            tv.setAlpha(1f);
            tv.setLetterSpacing(0f);
            if (tv.getBackground() instanceof GradientDrawable) {
                tv.setBackground(null);
                tv.setPaddingRelative(0, 0, 0, 0);
                tv.setTextColor(lastClockNaturalTint);
            }
            IosDndMoonView moon = findDndMoonNextToClock(tv);
            if (moon != null) moon.setVisibility(View.GONE);
            if (homeRoot != null) {
                IosMirrorClockBox mirror = homeRoot.findViewWithTag(TAG_MIRROR_CLOCK);
                if (mirror != null) mirror.setVisibility(View.GONE);
            }
            try {
                Method upd = tv.getClass().getDeclaredMethod("updateClock");
                upd.setAccessible(true);
                upd.invoke(tv);
            } catch (Throwable ignored) {}
            return;
        }

        float sizeSp = prefs.getFloat(TransiOSPrefs.KEY_SB_CLOCK_SIZE, 15f);
        boolean bold = prefs.getBoolean(TransiOSPrefs.KEY_SB_CLOCK_BOLD, true);
        boolean bluePill = prefs.getBoolean(TransiOSPrefs.KEY_SB_CLOCK_PILL, false);
        String clockPos = prefs.getString(TransiOSPrefs.KEY_SB_CLOCK_POS, "left");
        int cutoutMarginPx = Math.round(prefs.getInt(TransiOSPrefs.KEY_SB_CUTOUT_MARGIN, 8) * density);

        Typeface tf = bold
                ? Typeface.create(Typeface.SANS_SERIF, 600, false)
                : Typeface.create(Typeface.SANS_SERIF, 400, false);

        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        tv.setTypeface(tf);
        tv.setLetterSpacing(-0.02f);
        String formattedTime = formatIosClockText(tv.getContext(), prefs);
        tv.setText(formattedTime);

        applyPillOrNaturalStyle(tv, bluePill, density, lastClockNaturalTint);

        if (tv.getLayoutParams() instanceof ViewGroup.MarginLayoutParams mlp) {
            int desiredEnd = dndActive ? Math.round(3.5f * density) : cutoutMarginPx;
            if (mlp.getMarginEnd() != desiredEnd) {
                mlp.setMarginEnd(desiredEnd);
                tv.setLayoutParams(mlp);
            }
        }

        boolean useLeft = !"center".equals(clockPos) && !"right".equals(clockPos);
        tv.setAlpha(useLeft ? 1f : 0f);

        IosDndMoonView startMoon = ensureDndMoonNextToClock(tv);
        if (startMoon != null) {
            startMoon.setTintColor(lastClockNaturalTint);
            startMoon.setVisibility((useLeft && dndActive) ? View.VISIBLE : View.GONE);
            if (startMoon.getLayoutParams() instanceof ViewGroup.MarginLayoutParams moonLp) {
                if (moonLp.getMarginEnd() != cutoutMarginPx) {
                    moonLp.setMarginEnd(cutoutMarginPx);
                    startMoon.setLayoutParams(moonLp);
                }
            }
        }

        if (homeRoot instanceof ViewGroup rootGroup) {
            updateMirrorClock(rootGroup, clockPos, formattedTime, sizeSp, tf, bluePill, density);
        }
    }

    private static void applyPillOrNaturalStyle(TextView tv, boolean bluePill, float density, int naturalTint) {
        if (bluePill) {
            GradientDrawable pill = new GradientDrawable();
            pill.setColor(Color.parseColor("#0A84FF"));
            pill.setCornerRadius(999f);
            tv.setBackground(pill);
            tv.setTextColor(Color.WHITE);
            int padH = Math.round(8f * density);
            int padV = Math.round(2f * density);
            tv.setPaddingRelative(padH, padV, padH, padV);
        } else {
            if (tv.getBackground() instanceof GradientDrawable) {
                tv.setBackground(null);
                tv.setPaddingRelative(0, 0, 0, 0);
            }
            tv.setTextColor(naturalTint);
        }
    }

    private static IosDndMoonView findDndMoonNextToClock(TextView tv) {
        if (tv.getParent() instanceof ViewGroup parent) {
            return parent.findViewWithTag(TAG_DND_MOON);
        }
        return null;
    }

    private static IosDndMoonView ensureDndMoonNextToClock(TextView tv) {
        if (!(tv.getParent() instanceof ViewGroup parent)) return null;
        IosDndMoonView moon = parent.findViewWithTag(TAG_DND_MOON);
        if (moon == null) {
            moon = new IosDndMoonView(tv.getContext(), TAG_DND_MOON);
            trackedMoonViews.add(moon);
            int clockIdx = parent.indexOfChild(tv);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    moon.drawable.getIntrinsicWidth(),
                    moon.drawable.getIntrinsicHeight()
            );
            lp.gravity = Gravity.CENTER_VERTICAL;
            lp.setMarginStart(Math.round(2.5f * tv.getResources().getDisplayMetrics().density));
            parent.addView(moon, Math.min(parent.getChildCount(), clockIdx + 1), lp);
        }
        return moon;
    }

    private static void updateMirrorClock(
            ViewGroup homeRoot,
            String clockPos,
            String formattedTime,
            float sizeSp,
            Typeface tf,
            boolean bluePill,
            float density
    ) {
        boolean showMirror = "center".equals(clockPos) || "right".equals(clockPos);
        IosMirrorClockBox box = homeRoot.findViewWithTag(TAG_MIRROR_CLOCK);
        if (!showMirror) {
            if (box != null) box.setVisibility(View.GONE);
            return;
        }
        if (box == null) {
            box = new IosMirrorClockBox(homeRoot.getContext());
            trackedMirrorClocks.add(box);
        }

        box.clockText.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        box.clockText.setTypeface(tf);
        box.clockText.setLetterSpacing(-0.02f);
        box.clockText.setText(formattedTime);
        applyPillOrNaturalStyle(box.clockText, bluePill, density, lastClockNaturalTint);
        box.moonView.setTintColor(lastClockNaturalTint);
        box.moonView.setVisibility(dndActive ? View.VISIBLE : View.GONE);
        box.setVisibility(View.VISIBLE);

        if ("center".equals(clockPos)) {
            if (box.getParent() != homeRoot) {
                removeFromParent(box);
                FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        Gravity.CENTER
                );
                homeRoot.addView(box, lp);
            }
        } else {
            HostPair pair = resolveHosts(homeRoot, true);
            ViewGroup endHost = pair.endSideHost;
            if (endHost != null && box.getParent() != endHost) {
                removeFromParent(box);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );
                lp.gravity = Gravity.CENTER_VERTICAL;
                lp.setMarginStart(Math.round(5f * density));
                endHost.addView(box, lp);
            }
        }
    }

    private static void updateMoonAndMirrorTint(int naturalTint, SharedPreferences prefs) {
        boolean bluePill = isActive(prefs) && prefs.getBoolean(TransiOSPrefs.KEY_SB_CLOCK_PILL, false);
        synchronized (trackedMoonViews) {
            for (IosDndMoonView m : trackedMoonViews) {
                if (m != null) m.setTintColor(naturalTint);
            }
        }
        synchronized (trackedMirrorClocks) {
            for (IosMirrorClockBox box : trackedMirrorClocks) {
                if (box != null) {
                    float density = box.getResources().getDisplayMetrics().density;
                    applyPillOrNaturalStyle(box.clockText, bluePill, density, naturalTint);
                    box.moonView.setTintColor(naturalTint);
                }
            }
        }
    }

    private static void applyBarInsets(View root, SharedPreferences prefs) {
        View target = findHorizontalContentsRow(root);
        if (target == null) target = root;

        int[] orig = savedBarPaddings.get(target);
        if (orig == null) {
            orig = new int[]{
                    target.getPaddingStart(),
                    target.getPaddingTop(),
                    target.getPaddingEnd(),
                    target.getPaddingBottom()
            };
            savedBarPaddings.put(target, orig);
        }

        if (!isActive(prefs)) {
            target.setPaddingRelative(orig[0], orig[1], orig[2], orig[3]);
            return;
        }

        float density = root.getResources().getDisplayMetrics().density;
        int padStart = Math.round(prefs.getInt(TransiOSPrefs.KEY_SB_PAD_START, 14) * density);
        int padEnd = Math.round(prefs.getInt(TransiOSPrefs.KEY_SB_PAD_END, 14) * density);
        int safeMargin = Math.round(prefs.getInt(TransiOSPrefs.KEY_SB_CUTOUT_MARGIN, 8) * density);
        String cutoutMode = prefs.getString(TransiOSPrefs.KEY_SB_CUTOUT_POS, "auto");

        int extraStart = 0;
        int extraEnd = 0;
        if ("left".equals(cutoutMode)) {
            extraStart = safeMargin;
        } else if ("right".equals(cutoutMode)) {
            extraEnd = safeMargin;
        } else if ("auto".equals(cutoutMode)) {
            WindowInsets insets = root.getRootWindowInsets();
            if (insets != null && insets.getDisplayCutout() != null) {
                DisplayCutout cutout = insets.getDisplayCutout();
                if (cutout.getSafeInsetLeft() > 0) extraStart = safeMargin;
                if (cutout.getSafeInsetRight() > 0) extraEnd = safeMargin;
            }
        }

        target.setPaddingRelative(
                padStart + extraStart,
                orig[1],
                padEnd + extraEnd,
                orig[3]
        );
    }

    private static View findHorizontalContentsRow(View root) {
        if (!(root instanceof ViewGroup vg)) return null;
        for (int i = 0; i < vg.getChildCount(); i++) {
            View c = vg.getChildAt(i);
            if (c instanceof LinearLayout ll
                    && ll.getOrientation() == LinearLayout.HORIZONTAL
                    && ll.getChildCount() >= 2) {
                return ll;
            }
        }
        return null;
    }

    private static final class HostPair {
        final ViewGroup endSideHost;
        final ViewGroup systemIcons;

        HostPair(ViewGroup endSideHost, ViewGroup systemIcons) {
            this.endSideHost = endSideHost;
            this.systemIcons = systemIcons;
        }
    }

    private static HostPair resolveHosts(View root, boolean isHome) {
        View statusIconContainer = findDescendantByClassName(root, STATUS_ICON_CONTAINER_CLASS);
        if (statusIconContainer != null) {
            ViewGroup sysIcons = (statusIconContainer.getParent() instanceof ViewGroup vg1) ? vg1 : null;
            ViewGroup endHost = sysIcons;
            if (sysIcons != null && sysIcons.getParent() instanceof ViewGroup vg2 && vg2 != root) {
                endHost = vg2;
            }
            return new HostPair(endHost, sysIcons);
        }

        Resources res = root.getResources();
        String pkg = root.getContext().getPackageName();
        String hostName = isHome ? "status_bar_end_side_content" : "system_icons_container";
        int hostId = findId(res, hostName, pkg);
        int sysId = findId(res, "system_icons", pkg);
        ViewGroup hostVg = (hostId != 0 && root.findViewById(hostId) instanceof ViewGroup h) ? h : null;
        ViewGroup sysVg = (sysId != 0 && root.findViewById(sysId) instanceof ViewGroup s) ? s : null;
        if (hostVg != null || sysVg != null) {
            return new HostPair(hostVg != null ? hostVg : sysVg, sysVg);
        }

        if (isHome) {
            View contents = findHorizontalContentsRow(root);
            if (contents instanceof ViewGroup row && row.getChildCount() >= 2) {
                View lastHalf = row.getChildAt(row.getChildCount() - 1);
                if (lastHalf instanceof ViewGroup endContainer && endContainer.getChildCount() > 0) {
                    View inner = endContainer.getChildAt(0);
                    if (inner instanceof ViewGroup endContent) {
                        return new HostPair(endContent, null);
                    }
                    return new HostPair(endContainer, null);
                }
            }
        }
        return new HostPair(null, null);
    }

    private static int findId(Resources res, String name, String runtimePkg) {
        int id = res.getIdentifier(name, "id", SYSTEMUI_PKG);
        if (id == 0 && runtimePkg != null && !SYSTEMUI_PKG.equals(runtimePkg)) {
            id = res.getIdentifier(name, "id", runtimePkg);
        }
        return id;
    }

    private static void attachOrUpdateClusterOnRoot(
            View root,
            String clusterTag,
            boolean isHome,
            SharedPreferences prefs
    ) {
        if (root == null) return;
        HostPair hosts = resolveHosts(root, isHome);
        ViewGroup endHost = hosts.endSideHost;
        if (endHost == null) {
            logWarn("Unable to locate endSideHost on " + root.getClass().getSimpleName());
            return;
        }

        IosStatusClusterView cluster = root.findViewWithTag(clusterTag);
        if (cluster == null) {
            cluster = new IosStatusClusterView(root.getContext(), clusterTag, isHome);
            trackedClusters.add(cluster);
        }

        if (cluster.getParent() != endHost) {
            removeFromParent(cluster);
            if (endHost instanceof LinearLayout) {
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );
                lp.gravity = Gravity.CENTER_VERTICAL | Gravity.END;
                endHost.addView(cluster, lp);
            } else if (endHost instanceof FrameLayout) {
                FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        Gravity.END | Gravity.CENTER_VERTICAL
                );
                endHost.addView(cluster, lp);
            } else {
                endHost.addView(cluster, new ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                ));
            }
        }

        installHostVisibilityGuard(endHost, hosts.systemIcons, root, isHome);

        boolean active = isActive(prefs);
        int hiddenCount = applyStockIconsVisibility(endHost, hosts.systemIcons, active);
        cluster.refresh(prefs);

        if (isHome && !loggedHomeAttach) {
            loggedHomeAttach = true;
            logInfo("Attached iOS cluster to Home endHost=" + endHost.getClass().getSimpleName()
                    + ", hiddenStockViews=" + hiddenCount);
        } else if (!isHome && !loggedKeyguardAttach) {
            loggedKeyguardAttach = true;
            logInfo("Attached iOS cluster to Keyguard endHost=" + endHost.getClass().getSimpleName()
                    + ", hiddenStockViews=" + hiddenCount);
        }
    }

    private static void installHostVisibilityGuard(
            ViewGroup endHost,
            ViewGroup systemIcons,
            View root,
            boolean isHome
    ) {
        if (endHost == null || !guardedHosts.add(endHost)) return;

        endHost.setOnHierarchyChangeListener(new ViewGroup.OnHierarchyChangeListener() {
            @Override
            public void onChildViewAdded(View parent, View child) {
                SharedPreferences prefs = activePrefs;
                if (prefs != null && isActive(prefs) && isStockIconView(child, systemIcons)) {
                    hideStockView(child);
                }
            }

            @Override
            public void onChildViewRemoved(View parent, View child) {}
        });

        ViewTreeObserver.OnGlobalLayoutListener layoutGuard = () -> {
            if (layoutGuardRunning) return;
            SharedPreferences prefs = activePrefs;
            if (prefs == null || !isActive(prefs)) return;
            layoutGuardRunning = true;
            try {
                HostPair current = resolveHosts(root, isHome);
                applyStockIconsVisibility(endHost, current.systemIcons != null ? current.systemIcons : systemIcons, true);
            } finally {
                layoutGuardRunning = false;
            }
        };
        endHost.getViewTreeObserver().addOnGlobalLayoutListener(layoutGuard);
    }

    private static int applyStockIconsVisibility(ViewGroup endHost, ViewGroup systemIcons, boolean hide) {
        if (endHost == null) return 0;
        int affected = 0;

        if (systemIcons != null) {
            if (hide) {
                if (hideStockView(systemIcons)) affected++;
            } else {
                restoreStockView(systemIcons);
            }
            for (int i = 0; i < systemIcons.getChildCount(); i++) {
                View sub = systemIcons.getChildAt(i);
                if (isStockIconView(sub, systemIcons)) {
                    if (hide) {
                        if (hideStockView(sub)) affected++;
                    } else {
                        restoreStockView(sub);
                    }
                }
            }
        }

        for (int i = 0; i < endHost.getChildCount(); i++) {
            View child = endHost.getChildAt(i);
            if (isStockIconView(child, systemIcons)) {
                if (hide) {
                    if (hideStockView(child)) affected++;
                } else {
                    restoreStockView(child);
                }
            }
        }
        return affected;
    }

    private static boolean isStockIconView(View view, ViewGroup systemIcons) {
        if (view == null) return false;
        if (view instanceof IosStatusClusterView || view instanceof IosMirrorClockBox || view instanceof IosDndMoonView) {
            return false;
        }
        Object tag = view.getTag();
        if (TAG_HOME_CLUSTER.equals(tag) || TAG_KEYGUARD_CLUSTER.equals(tag) || TAG_MIRROR_CLOCK.equals(tag)) {
            return false;
        }
        if (view == systemIcons) return true;
        if (isInstanceOfClassName(view, STATUS_ICON_CONTAINER_CLASS)) return true;
        if (isInstanceOfClassName(view, BATTERY_METER_VIEW_CLASS)) return true;
        if (isComposeView(view)) return true;
        return findDescendantByClassName(view, STATUS_ICON_CONTAINER_CLASS) != null
                || findDescendantByClassName(view, BATTERY_METER_VIEW_CLASS) != null;
    }

    private static boolean isComposeView(View view) {
        Class<?> cur = view.getClass();
        while (cur != null && cur != View.class && cur != Object.class) {
            String name = cur.getName();
            if (name.endsWith(".ComposeView") || name.endsWith(".AbstractComposeView")) {
                return true;
            }
            cur = cur.getSuperclass();
        }
        return false;
    }

    private static boolean hideStockView(View view) {
        if (!savedStockVisibilities.containsKey(view)) {
            savedStockVisibilities.put(view, view.getVisibility());
        }
        if (view.getVisibility() != View.GONE) {
            view.setVisibility(View.GONE);
            return true;
        }
        return false;
    }

    private static void restoreStockView(View view) {
        Integer orig = savedStockVisibilities.remove(view);
        if (orig != null) {
            view.setVisibility(orig);
        } else if (view.getVisibility() == View.GONE) {
            view.setVisibility(View.VISIBLE);
        }
    }

    private static void ensureSystemStateMonitorsRegistered(Context context) {
        if (monitorsRegistered || context == null) return;
        synchronized (StatusBarHook.class) {
            if (monitorsRegistered) return;
            Context appCtx = context.getApplicationContext();
            if (appCtx == null) appCtx = context;
            monitorsRegistered = true;

            registerBatteryAndSystemBroadcasts(appCtx);
            registerConnectivityMonitors(appCtx);
            registerTelephonyMonitors(appCtx);
        }
    }

    private static void registerBatteryAndSystemBroadcasts(Context appCtx) {
        try {
            PowerManager pm = appCtx.getSystemService(PowerManager.class);
            if (pm != null) {
                batteryPowerSave = pm.isPowerSaveMode();
            }
        } catch (Throwable ignored) {}

        try {
            airplaneMode = Settings.Global.getInt(
                    appCtx.getContentResolver(),
                    Settings.Global.AIRPLANE_MODE_ON,
                    0
            ) != 0;
            appCtx.getContentResolver().registerContentObserver(
                    Settings.Global.getUriFor(Settings.Global.AIRPLANE_MODE_ON),
                    false,
                    new ContentObserver(MAIN_HANDLER) {
                        @Override
                        public void onChange(boolean selfChange) {
                            airplaneMode = Settings.Global.getInt(
                                    appCtx.getContentResolver(),
                                    Settings.Global.AIRPLANE_MODE_ON,
                                    0
                            ) != 0;
                            notifyClusterStateChanged();
                        }
                    }
            );
        } catch (Throwable ignored) {}

        try {
            NotificationManager nm = appCtx.getSystemService(NotificationManager.class);
            if (nm != null) {
                dndActive = isDndFilterActive(nm.getCurrentInterruptionFilter());
            }
        } catch (Throwable ignored) {}

        try {
            IntentFilter filter = new IntentFilter();
            filter.addAction(Intent.ACTION_BATTERY_CHANGED);
            filter.addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED);
            filter.addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED);
            filter.addAction(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED);
            filter.addAction(WifiManager.RSSI_CHANGED_ACTION);
            filter.addAction(WifiManager.NETWORK_STATE_CHANGED_ACTION);
            filter.addAction(SubscriptionManager.ACTION_DEFAULT_SUBSCRIPTION_CHANGED);
            filter.addAction("android.intent.action.ACTION_DEFAULT_DATA_SUBSCRIPTION_CHANGED");
            filter.addAction("android.intent.action.ACTION_DEFAULT_VOICE_SUBSCRIPTION_CHANGED");

            BroadcastReceiver receiver = new BroadcastReceiver() {
                @Override
                public void onReceive(Context ctx, Intent intent) {
                    if (intent == null || intent.getAction() == null) return;
                    String act = intent.getAction();
                    switch (act) {
                        case Intent.ACTION_BATTERY_CHANGED -> {
                            readBatteryIntent(intent);
                            MAIN_HANDLER.post(StatusBarHook::notifyClusterStateChanged);
                        }
                        case PowerManager.ACTION_POWER_SAVE_MODE_CHANGED -> {
                            PowerManager p = appCtx.getSystemService(PowerManager.class);
                            if (p != null) batteryPowerSave = p.isPowerSaveMode();
                            MAIN_HANDLER.post(StatusBarHook::notifyClusterStateChanged);
                        }
                        case Intent.ACTION_AIRPLANE_MODE_CHANGED -> {
                            airplaneMode = Settings.Global.getInt(
                                    appCtx.getContentResolver(),
                                    Settings.Global.AIRPLANE_MODE_ON,
                                    0
                            ) != 0;
                            MAIN_HANDLER.post(StatusBarHook::notifyClusterStateChanged);
                        }
                        case NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED -> {
                            NotificationManager n = appCtx.getSystemService(NotificationManager.class);
                            if (n != null) {
                                dndActive = isDndFilterActive(n.getCurrentInterruptionFilter());
                                MAIN_HANDLER.post(() -> notifyDndStateChanged(activePrefs));
                            }
                        }
                        case WifiManager.RSSI_CHANGED_ACTION -> {
                            int rssi = intent.getIntExtra(WifiManager.EXTRA_NEW_RSSI, -55);
                            wifiSignalLevel = rssiToIosWifiBars(appCtx, rssi);
                            MAIN_HANDLER.post(StatusBarHook::notifyClusterStateChanged);
                        }
                        case WifiManager.NETWORK_STATE_CHANGED_ACTION -> {
                            refreshWifiSnapshot(appCtx);
                            MAIN_HANDLER.post(StatusBarHook::notifyClusterStateChanged);
                        }
                        case SubscriptionManager.ACTION_DEFAULT_SUBSCRIPTION_CHANGED,
                             "android.intent.action.ACTION_DEFAULT_DATA_SUBSCRIPTION_CHANGED",
                             "android.intent.action.ACTION_DEFAULT_VOICE_SUBSCRIPTION_CHANGED" ->
                                MAIN_HANDLER.post(() -> bindActiveSubscriptionTelephony(appCtx));
                    }
                }
            };

            Intent sticky = appCtx.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED);
            if (sticky != null) {
                readBatteryIntent(sticky);
            }
        } catch (Throwable t) {
            logWarn("System broadcast registration warning: " + t.getMessage());
        }
    }

    private static boolean isDndFilterActive(int filter) {
        return filter != NotificationManager.INTERRUPTION_FILTER_ALL
                && filter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN;
    }

    private static void registerConnectivityMonitors(Context appCtx) {
        refreshWifiSnapshot(appCtx);
        try {
            ConnectivityManager cm = appCtx.getSystemService(ConnectivityManager.class);
            if (cm == null) return;

            NetworkRequest wifiRequest = new NetworkRequest.Builder()
                    .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                    .build();

            ConnectivityManager.NetworkCallback wifiCallback = createWifiNetworkCallback(appCtx);
            try {
                cm.registerNetworkCallback(wifiRequest, wifiCallback);
            } catch (Throwable ignored) {}

            cm.registerDefaultNetworkCallback(new ConnectivityManager.NetworkCallback() {
                @Override
                public void onCapabilitiesChanged(@NonNull Network network, @NonNull NetworkCapabilities caps) {
                    boolean hasWifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI);
                    boolean hasCell = caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR);
                    mobileDataConnected = hasCell && !hasWifi;
                    if (hasWifi) {
                        activeWifiNetworks.add(network);
                        wifiConnected = true;
                        updateWifiLevelFromCaps(appCtx, caps);
                    }
                    MAIN_HANDLER.post(StatusBarHook::notifyClusterStateChanged);
                }

                @Override
                public void onLost(@NonNull Network network) {
                    activeWifiNetworks.remove(network);
                    refreshWifiSnapshot(appCtx);
                    MAIN_HANDLER.post(StatusBarHook::notifyClusterStateChanged);
                }
            });
        } catch (Throwable t) {
            logWarn("Connectivity monitor warning: " + t.getMessage());
        }
    }

    private static ConnectivityManager.NetworkCallback createWifiNetworkCallback(Context appCtx) {
        try {
            return new ConnectivityManager.NetworkCallback(
                    ConnectivityManager.NetworkCallback.FLAG_INCLUDE_LOCATION_INFO
            ) {
                @Override
                public void onAvailable(@NonNull Network network) {
                    activeWifiNetworks.add(network);
                    wifiConnected = true;
                    refreshWifiSnapshot(appCtx);
                    MAIN_HANDLER.post(StatusBarHook::notifyClusterStateChanged);
                }

                @Override
                public void onCapabilitiesChanged(@NonNull Network network, @NonNull NetworkCapabilities caps) {
                    activeWifiNetworks.add(network);
                    wifiConnected = true;
                    updateWifiLevelFromCaps(appCtx, caps);
                    MAIN_HANDLER.post(StatusBarHook::notifyClusterStateChanged);
                }

                @Override
                public void onLost(@NonNull Network network) {
                    activeWifiNetworks.remove(network);
                    wifiConnected = !activeWifiNetworks.isEmpty();
                    if (!wifiConnected) {
                        refreshWifiSnapshot(appCtx);
                    }
                    MAIN_HANDLER.post(StatusBarHook::notifyClusterStateChanged);
                }
            };
        } catch (Throwable ignored) {
            return new ConnectivityManager.NetworkCallback() {
                @Override
                public void onAvailable(@NonNull Network network) {
                    activeWifiNetworks.add(network);
                    wifiConnected = true;
                    refreshWifiSnapshot(appCtx);
                    MAIN_HANDLER.post(StatusBarHook::notifyClusterStateChanged);
                }

                @Override
                public void onCapabilitiesChanged(@NonNull Network network, @NonNull NetworkCapabilities caps) {
                    activeWifiNetworks.add(network);
                    wifiConnected = true;
                    updateWifiLevelFromCaps(appCtx, caps);
                    MAIN_HANDLER.post(StatusBarHook::notifyClusterStateChanged);
                }

                @Override
                public void onLost(@NonNull Network network) {
                    activeWifiNetworks.remove(network);
                    wifiConnected = !activeWifiNetworks.isEmpty();
                    MAIN_HANDLER.post(StatusBarHook::notifyClusterStateChanged);
                }
            };
        }
    }

    @SuppressWarnings("deprecation")
    private static void refreshWifiSnapshot(Context appCtx) {
        try {
            ConnectivityManager cm = appCtx.getSystemService(ConnectivityManager.class);
            if (cm != null) {
                Network active = cm.getActiveNetwork();
                NetworkCapabilities caps = active != null ? cm.getNetworkCapabilities(active) : null;
                if (caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                    wifiConnected = true;
                    updateWifiLevelFromCaps(appCtx, caps);
                    return;
                }
                mobileDataConnected = caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR);
            }
            if (activeWifiNetworks.isEmpty()) {
                wifiConnected = false;
            }
            WifiManager wm = appCtx.getSystemService(WifiManager.class);
            if (wm != null && wm.isWifiEnabled()) {
                WifiInfo info = wm.getConnectionInfo();
                if (info != null && info.getNetworkId() != -1 && info.getRssi() > -127) {
                    wifiConnected = true;
                    wifiSignalLevel = rssiToIosWifiBars(appCtx, info.getRssi());
                }
            }
        } catch (Throwable ignored) {}
    }

    @SuppressWarnings("deprecation")
    private static void updateWifiLevelFromCaps(Context appCtx, NetworkCapabilities caps) {
        int rssi = caps.getSignalStrength();
        if (rssi == NetworkCapabilities.SIGNAL_STRENGTH_UNSPECIFIED || rssi <= -127 || rssi >= 0) {
            if (caps.getTransportInfo() instanceof WifiInfo wi && wi.getRssi() > -127) {
                rssi = wi.getRssi();
            } else {
                try {
                    WifiManager wm = appCtx.getSystemService(WifiManager.class);
                    if (wm != null && wm.getConnectionInfo() != null) {
                        rssi = wm.getConnectionInfo().getRssi();
                    }
                } catch (Throwable ignored) {}
            }
        }
        if (rssi > -127 && rssi < 0) {
            wifiSignalLevel = rssiToIosWifiBars(appCtx, rssi);
        }
    }

    private static int rssiToIosWifiBars(Context appCtx, int rssi) {
        try {
            WifiManager wm = appCtx.getSystemService(WifiManager.class);
            if (wm != null) {
                int max = Math.max(1, wm.getMaxSignalLevel());
                int raw = wm.calculateSignalLevel(rssi);
                if (raw <= 0) return 1;
                int scaled = Math.round((raw / (float) max) * 3f);
                return Math.max(1, Math.min(3, scaled));
            }
        } catch (Throwable ignored) {}
        if (rssi >= -66) return 3;
        if (rssi >= -80) return 2;
        return 1;
    }

    private static void registerTelephonyMonitors(Context appCtx) {
        bindActiveSubscriptionTelephony(appCtx);
    }

    private static void bindActiveSubscriptionTelephony(Context appCtx) {
        try {
            TelephonyManager baseTm = appCtx.getSystemService(TelephonyManager.class);
            if (baseTm == null) return;

            int subId = SubscriptionManager.getActiveDataSubscriptionId();
            if (subId == SubscriptionManager.INVALID_SUBSCRIPTION_ID) {
                subId = SubscriptionManager.getDefaultDataSubscriptionId();
            }
            if (subId == SubscriptionManager.INVALID_SUBSCRIPTION_ID) {
                subId = SubscriptionManager.getDefaultVoiceSubscriptionId();
            }

            if (boundTelephonyManager != null && boundTelephonyCallback instanceof TelephonyCallback prevCb) {
                if (subId == boundSubId) return;
                try {
                    boundTelephonyManager.unregisterTelephonyCallback(prevCb);
                } catch (Throwable ignored) {}
            }

            TelephonyManager tm = (subId != SubscriptionManager.INVALID_SUBSCRIPTION_ID)
                    ? baseTm.createForSubscriptionId(subId)
                    : baseTm;

            boundSubId = subId;
            boundTelephonyManager = tm;
            mobileMaxLevel = 4;

            try {
                SignalStrength ss = tm.getSignalStrength();
                if (ss != null) {
                    mobileSignalLevel = ss.getLevel();
                }
            } catch (Throwable ignored) {}

            try {
                mobileDataConnected = tm.getDataState() == TelephonyManager.DATA_CONNECTED;
                String initialType = mapNetworkTypeToIosLabel(tm.getDataNetworkType(), TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NONE);
                if (!initialType.isEmpty()) {
                    mobileDataTypeLabel = initialType;
                }
            } catch (Throwable ignored) {}

            try {
                ServiceState st = tm.getServiceState();
                if (st != null) {
                    mobileInService = isServiceActive(st);
                }
            } catch (Throwable ignored) {}

            IosTelephonyListener callback = new IosTelephonyListener();
            boundTelephonyCallback = callback;
            tm.registerTelephonyCallback(appCtx.getMainExecutor(), callback);
            notifyClusterStateChanged();
        } catch (Throwable t) {
            logWarn("Telephony monitor warning: " + t.getMessage());
        }
    }

    private static boolean isServiceActive(ServiceState state) {
        if (state == null) return true;
        int voice = state.getState();
        if (voice == ServiceState.STATE_IN_SERVICE) return true;
        return voice != ServiceState.STATE_POWER_OFF && mobileDataConnected;
    }

    private static final class IosTelephonyListener extends TelephonyCallback implements
            TelephonyCallback.SignalStrengthsListener,
            TelephonyCallback.ServiceStateListener,
            TelephonyCallback.DisplayInfoListener,
            TelephonyCallback.DataConnectionStateListener {

        @Override
        public void onSignalStrengthsChanged(@NonNull SignalStrength signalStrength) {
            mobileSignalLevel = signalStrength.getLevel();
            MAIN_HANDLER.post(StatusBarHook::notifyClusterStateChanged);
        }

        @Override
        public void onServiceStateChanged(@NonNull ServiceState serviceState) {
            mobileInService = isServiceActive(serviceState);
            MAIN_HANDLER.post(StatusBarHook::notifyClusterStateChanged);
        }

        @Override
        public void onDisplayInfoChanged(@NonNull TelephonyDisplayInfo displayInfo) {
            mobileDataTypeLabel = mapNetworkTypeToIosLabel(
                    displayInfo.getNetworkType(),
                    displayInfo.getOverrideNetworkType()
            );
            MAIN_HANDLER.post(StatusBarHook::notifyClusterStateChanged);
        }

        @Override
        public void onDataConnectionStateChanged(int state, int networkType) {
            mobileDataConnected = (state == TelephonyManager.DATA_CONNECTED);
            if (mobileDataTypeLabel.isEmpty() || !mobileDataConnected) {
                mobileDataTypeLabel = mapNetworkTypeToIosLabel(
                        networkType,
                        TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NONE
                );
            }
            MAIN_HANDLER.post(StatusBarHook::notifyClusterStateChanged);
        }
    }

    private static String mapNetworkTypeToIosLabel(int networkType, int overrideType) {
        if (overrideType == TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_ADVANCED) {
            return "5G+";
        }
        if (overrideType == TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_NSA) {
            return "5G";
        }
        if (overrideType == TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_LTE_ADVANCED_PRO
                || overrideType == TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_LTE_CA) {
            return "LTE";
        }
        return switch (networkType) {
            case TelephonyManager.NETWORK_TYPE_NR -> "5G";
            case TelephonyManager.NETWORK_TYPE_LTE, TelephonyManager.NETWORK_TYPE_IWLAN -> "LTE";
            case TelephonyManager.NETWORK_TYPE_HSPAP,
                 TelephonyManager.NETWORK_TYPE_HSPA,
                 TelephonyManager.NETWORK_TYPE_HSDPA,
                 TelephonyManager.NETWORK_TYPE_HSUPA,
                 TelephonyManager.NETWORK_TYPE_UMTS,
                 TelephonyManager.NETWORK_TYPE_TD_SCDMA,
                 TelephonyManager.NETWORK_TYPE_EVDO_0,
                 TelephonyManager.NETWORK_TYPE_EVDO_A,
                 TelephonyManager.NETWORK_TYPE_EVDO_B,
                 TelephonyManager.NETWORK_TYPE_EHRPD -> "3G";
            case TelephonyManager.NETWORK_TYPE_EDGE -> "E";
            case TelephonyManager.NETWORK_TYPE_GPRS,
                 TelephonyManager.NETWORK_TYPE_1xRTT,
                 TelephonyManager.NETWORK_TYPE_CDMA -> "G";
            default -> "";
        };
    }

    private static void readBatteryIntent(Intent intent) {
        int lvl = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        if (lvl >= 0 && scale > 0) {
            batteryLevel = Math.max(0, Math.min(100, Math.round((lvl * 100f) / scale)));
        }
        int status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        int plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0);
        batteryCharging = (status == BatteryManager.BATTERY_STATUS_CHARGING)
                || (status == BatteryManager.BATTERY_STATUS_FULL && plugged != 0)
                || (plugged != 0);
    }

    private static void syncStateFromBatteryController(Object controller, SharedPreferences prefs) throws Throwable {
        if (controller == null) return;
        Class<?> cls = controller.getClass();
        Field lvlF = findFieldRecursive(cls, "mLevel");
        Field plugF = findFieldRecursive(cls, "mPluggedIn");
        Field chgF = findFieldRecursive(cls, "mCharging");
        Field wlF = findFieldRecursive(cls, "mWirelessCharging");
        Field psF = findFieldRecursive(cls, "mPowerSave");

        if (lvlF != null && lvlF.get(controller) instanceof Integer l) {
            batteryLevel = Math.max(0, Math.min(100, l));
        }
        boolean p = plugF != null && plugF.get(controller) instanceof Boolean b1 && b1;
        boolean c = chgF != null && chgF.get(controller) instanceof Boolean b2 && b2;
        boolean w = wlF != null && wlF.get(controller) instanceof Boolean b3 && b3;
        if (plugF != null || chgF != null) {
            batteryCharging = p || c || w;
        }
        if (psF != null && psF.get(controller) instanceof Boolean ps) {
            batteryPowerSave = ps;
        }
        MAIN_HANDLER.post(() -> {
            SharedPreferences cur = activePrefs != null ? activePrefs : prefs;
            synchronized (trackedClusters) {
                for (IosStatusClusterView cluster : trackedClusters) {
                    if (cluster != null) cluster.refresh(cur);
                }
            }
        });
    }

    private static void notifyClusterStateChanged() {
        SharedPreferences prefs = activePrefs;
        synchronized (trackedClusters) {
            for (IosStatusClusterView cluster : trackedClusters) {
                if (cluster != null) {
                    if (prefs != null) {
                        cluster.refresh(prefs);
                    } else {
                        cluster.updateLiveValues();
                    }
                }
            }
        }
    }

    private static void notifyDndStateChanged(SharedPreferences prefs) {
        if (prefs == null) return;
        synchronized (trackedHomeClocks) {
            for (TextView tv : trackedHomeClocks) {
                if (tv != null) {
                    applyClockAndMoon(tv, prefs);
                }
            }
        }
    }

    private static void updateHomeClustersTint(Collection<?> areas, int fallbackTint) {
        homeStatusBarTint = fallbackTint;
        synchronized (trackedClusters) {
            for (IosStatusClusterView cluster : trackedClusters) {
                if (cluster != null && cluster.isHome) {
                    int resolved = computeAreaTint(areas, cluster, fallbackTint);
                    cluster.setTintColor(resolved);
                }
            }
        }
    }

    private static int computeAreaTint(Collection<?> areas, View target, int darkModeTint) {
        if (areas == null || areas.isEmpty()) {
            return darkModeTint;
        }
        if (target == null || target.getWidth() <= 0) {
            return darkModeTint;
        }
        int[] loc = new int[2];
        target.getLocationOnScreen(loc);
        int left = loc[0];
        int width = target.getWidth();
        for (Object item : areas) {
            if (item instanceof Rect area) {
                int intersectStart = Math.max(left, area.left);
                int intersectEnd = Math.min(left + width, area.right);
                int intersectAmount = Math.max(0, intersectEnd - intersectStart);
                if (area.top <= 0 && 2 * intersectAmount > width) {
                    return darkModeTint;
                }
            }
        }
        return Color.WHITE;
    }

    private static void syncKeyguardClusterTint(View kgRoot) {
        if (kgRoot == null) return;
        int resolvedTint = Color.WHITE;
        try {
            View carrier = findDescendantByClassName(kgRoot, CARRIER_TEXT_CLASS);
            if (carrier instanceof TextView tv) {
                resolvedTint = tv.getCurrentTextColor();
            } else {
                int id = findId(kgRoot.getResources(), "keyguard_carrier_text", kgRoot.getContext().getPackageName());
                if (id != 0 && kgRoot.findViewById(id) instanceof TextView tv2) {
                    resolvedTint = tv2.getCurrentTextColor();
                }
            }
        } catch (Throwable ignored) {}

        synchronized (trackedClusters) {
            for (IosStatusClusterView cluster : trackedClusters) {
                if (cluster != null && !cluster.isHome) {
                    cluster.setTintColor(resolvedTint);
                }
            }
        }
    }

    private static final class IosDndMoonView extends ImageView {
        final IosStatusBarIcons.IosMoonDrawable drawable;

        IosDndMoonView(Context context, String tag) {
            super(context);
            setTag(tag);
            float density = context.getResources().getDisplayMetrics().density;
            drawable = new IosStatusBarIcons.IosMoonDrawable(density);
            setScaleType(ScaleType.FIT_CENTER);
            setImageDrawable(drawable);
        }

        void setTintColor(int tint) {
            drawable.setTint(tint);
        }
    }

    private static final class IosMirrorClockBox extends LinearLayout {
        final TextView clockText;
        final IosDndMoonView moonView;

        IosMirrorClockBox(Context context) {
            super(context);
            setTag(TAG_MIRROR_CLOCK);
            setOrientation(HORIZONTAL);
            setGravity(Gravity.CENTER_VERTICAL);
            float density = context.getResources().getDisplayMetrics().density;

            clockText = new TextView(context);
            clockText.setSingleLine(true);
            clockText.setIncludeFontPadding(false);
            addView(clockText, new LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            ));

            moonView = new IosDndMoonView(context, TAG_DND_MOON + "_mirror");
            LayoutParams moonLp = new LayoutParams(
                    moonView.drawable.getIntrinsicWidth(),
                    moonView.drawable.getIntrinsicHeight()
            );
            moonLp.gravity = Gravity.CENTER_VERTICAL;
            moonLp.setMarginStart(Math.round(3.5f * density));
            addView(moonView, moonLp);
        }
    }

    private static final class IosStatusClusterView extends LinearLayout {
        final boolean isHome;
        private final ImageView signalView;
        private final IosStatusBarIcons.IosSignalDrawable signalDrawable;
        private final ImageView wifiView;
        private final IosStatusBarIcons.IosWifiDrawable wifiDrawable;
        private final TextView dataTypeText;
        private final TextView batteryPercentText;
        private final ImageView batteryView;
        private final IosStatusBarIcons.IosBatteryDrawable batteryDrawable;

        private String lastEra = "ios26";
        private String lastPercentMode = "inside";
        private int currentTint;

        IosStatusClusterView(Context context, String tag, boolean isHome) {
            super(context);
            this.isHome = isHome;
            this.currentTint = isHome ? homeStatusBarTint : Color.WHITE;
            setTag(tag);
            setOrientation(HORIZONTAL);
            setGravity(Gravity.CENTER_VERTICAL);
            setClipChildren(false);
            setClipToPadding(false);

            float density = context.getResources().getDisplayMetrics().density;
            int iconGapPx = Math.round(5.0f * density);

            signalDrawable = new IosStatusBarIcons.IosSignalDrawable(density, lastEra, mobileSignalLevel, mobileMaxLevel);
            signalDrawable.setTint(currentTint);
            signalView = new ImageView(context);
            signalView.setScaleType(ImageView.ScaleType.FIT_CENTER);
            signalView.setImageDrawable(signalDrawable);
            LayoutParams sigLp = new LayoutParams(
                    signalDrawable.getIntrinsicWidth(),
                    signalDrawable.getIntrinsicHeight()
            );
            sigLp.gravity = Gravity.CENTER_VERTICAL;
            addView(signalView, sigLp);

            wifiDrawable = new IosStatusBarIcons.IosWifiDrawable(density, lastEra, wifiSignalLevel);
            wifiDrawable.setTint(currentTint);
            wifiView = new ImageView(context);
            wifiView.setScaleType(ImageView.ScaleType.FIT_CENTER);
            wifiView.setImageDrawable(wifiDrawable);
            LayoutParams wifiLp = new LayoutParams(
                    wifiDrawable.getIntrinsicWidth(),
                    wifiDrawable.getIntrinsicHeight()
            );
            wifiLp.gravity = Gravity.CENTER_VERTICAL;
            wifiLp.setMarginStart(iconGapPx);
            addView(wifiView, wifiLp);

            dataTypeText = new TextView(context);
            dataTypeText.setSingleLine(true);
            dataTypeText.setIncludeFontPadding(false);
            dataTypeText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            dataTypeText.setTypeface(Typeface.create(Typeface.SANS_SERIF, 600, false));
            dataTypeText.setLetterSpacing(-0.02f);
            dataTypeText.setTextColor(currentTint);
            dataTypeText.setVisibility(View.GONE);
            LayoutParams dataLp = new LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            dataLp.gravity = Gravity.CENTER_VERTICAL;
            dataLp.setMarginStart(iconGapPx);
            addView(dataTypeText, dataLp);

            batteryPercentText = new TextView(context);
            batteryPercentText.setSingleLine(true);
            batteryPercentText.setIncludeFontPadding(false);
            batteryPercentText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
            batteryPercentText.setTypeface(Typeface.create(Typeface.SANS_SERIF, 600, false));
            batteryPercentText.setLetterSpacing(-0.02f);
            batteryPercentText.setTextColor(currentTint);
            LayoutParams pctLp = new LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            pctLp.gravity = Gravity.CENTER_VERTICAL;
            pctLp.setMarginStart(iconGapPx);
            addView(batteryPercentText, pctLp);

            batteryDrawable = new IosStatusBarIcons.IosBatteryDrawable(density);
            batteryView = new ImageView(context);
            batteryView.setScaleType(ImageView.ScaleType.FIT_CENTER);
            batteryView.setImageDrawable(batteryDrawable);
            LayoutParams batLp = new LayoutParams(
                    batteryDrawable.getIntrinsicWidth(),
                    batteryDrawable.getIntrinsicHeight()
            );
            batLp.gravity = Gravity.CENTER_VERTICAL;
            batLp.setMarginStart(iconGapPx);
            addView(batteryView, batLp);
        }

        void refresh(SharedPreferences prefs) {
            boolean active = isActive(prefs);
            setVisibility(active ? View.VISIBLE : View.GONE);
            if (!active) return;

            lastEra = currentEra(prefs);
            lastPercentMode = currentBatteryPercentMode(prefs);
            if (isHome && lastDarkAreas != null) {
                setTintColor(computeAreaTint(lastDarkAreas, this, homeStatusBarTint));
            }
            updateLiveValues();
        }

        void updateLiveValues() {
            float density = getResources().getDisplayMetrics().density;
            int iconGapPx = Math.round(5.0f * density);
            int besideGapPx = Math.round(3.5f * density);

            signalDrawable.updateState(
                    lastEra,
                    mobileSignalLevel,
                    mobileMaxLevel,
                    !mobileInService,
                    airplaneMode
            );
            signalDrawable.setTint(currentTint);
            syncDrawableSize(signalView, signalDrawable.getIntrinsicWidth(), signalDrawable.getIntrinsicHeight());

            if (wifiConnected) {
                wifiDrawable.updateState(lastEra, wifiSignalLevel);
                wifiDrawable.setTint(currentTint);
                wifiView.setVisibility(View.VISIBLE);
                dataTypeText.setVisibility(View.GONE);
            } else if (!airplaneMode && mobileDataConnected && !mobileDataTypeLabel.isEmpty()) {
                wifiView.setVisibility(View.GONE);
                dataTypeText.setText(mobileDataTypeLabel);
                dataTypeText.setTextColor(currentTint);
                dataTypeText.setVisibility(View.VISIBLE);
            } else {
                wifiView.setVisibility(View.GONE);
                dataTypeText.setVisibility(View.GONE);
            }

            boolean beside = "beside".equals(lastPercentMode);
            batteryPercentText.setVisibility(beside ? View.VISIBLE : View.GONE);
            if (beside) {
                batteryPercentText.setText(batteryLevel + "%");
                batteryPercentText.setTextColor(currentTint);
            }

            if (batteryView.getLayoutParams() instanceof LayoutParams batLp) {
                int targetMargin = beside ? besideGapPx : iconGapPx;
                if (batLp.getMarginStart() != targetMargin) {
                    batLp.setMarginStart(targetMargin);
                    batteryView.setLayoutParams(batLp);
                }
            }

            batteryDrawable.updateState(
                    lastEra,
                    lastPercentMode,
                    batteryLevel,
                    batteryCharging,
                    batteryPowerSave,
                    currentTint
            );
            syncDrawableSize(batteryView, batteryDrawable.getIntrinsicWidth(), batteryDrawable.getIntrinsicHeight());
        }

        private static void syncDrawableSize(ImageView view, int targetW, int targetH) {
            ViewGroup.LayoutParams lp = view.getLayoutParams();
            if (lp != null && (lp.width != targetW || lp.height != targetH)) {
                lp.width = targetW;
                lp.height = targetH;
                view.setLayoutParams(lp);
            }
        }

        void setTintColor(int tint) {
            if (this.currentTint != tint) {
                this.currentTint = tint;
                signalDrawable.setTint(tint);
                wifiDrawable.setTint(tint);
                dataTypeText.setTextColor(tint);
                batteryPercentText.setTextColor(tint);
                batteryDrawable.setTintColor(tint);
            }
        }
    }

    private static View findAncestorByClassName(View start, String className) {
        if (start == null) return null;
        ViewParent p = start.getParent();
        while (p instanceof View v) {
            if (isInstanceOfClassName(v, className)) return v;
            p = v.getParent();
        }
        return null;
    }

    private static View findDescendantByClassName(View root, String className) {
        if (root == null) return null;
        if (isInstanceOfClassName(root, className)) return root;
        if (root instanceof ViewGroup vg) {
            for (int i = 0; i < vg.getChildCount(); i++) {
                View found = findDescendantByClassName(vg.getChildAt(i), className);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static boolean isInstanceOfClassName(View view, String className) {
        if (view == null) return false;
        Class<?> cur = view.getClass();
        while (cur != null && cur != Object.class) {
            if (className.equals(cur.getName())) return true;
            cur = cur.getSuperclass();
        }
        return false;
    }

    private static Field findFieldRecursive(Class<?> cls, String name) {
        Class<?> cur = cls;
        while (cur != null && cur != Object.class) {
            try {
                Field f = cur.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException ignored) {
                cur = cur.getSuperclass();
            }
        }
        return null;
    }

    private static void removeFromParent(View view) {
        if (view != null && view.getParent() instanceof ViewGroup vg) {
            vg.removeView(view);
        }
    }
}
