package io.github.cq61tech.transios.hook;

import android.annotation.SuppressLint;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.BatteryManager;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.text.format.DateFormat;
import android.util.Log;
import android.util.TypedValue;
import android.view.DisplayCutout;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.lang.ref.WeakReference;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

import io.github.cq61tech.transios.data.TransiOSPrefs;
import io.github.libxposed.api.XposedModule;

@SuppressLint("DiscouragedApi")
public final class StatusBarHook {
    private static final String TAG = "TransiOS-StatusBar";
    private static final String SYSTEMUI_PKG = "com.android.systemui";

    private static final String CLOCK_CLASS = "com.android.systemui.statusbar.policy.Clock";
    private static final String STATUS_BAR_VIEW_CLASS = "com.android.systemui.statusbar.phone.PhoneStatusBarView";
    private static final String PHONE_SB_CONTROLLER_CLASS = "com.android.systemui.statusbar.phone.PhoneStatusBarViewController";
    private static final String KEYGUARD_SB_VIEW_CLASS = "com.android.systemui.statusbar.phone.KeyguardStatusBarView";
    private static final String KEYGUARD_SB_CONTROLLER_CLASS = "com.android.systemui.statusbar.phone.KeyguardStatusBarViewController";
    private static final String SIGNAL_DRAWABLE_CLASS = "com.android.settingslib.graph.SignalDrawable";
    private static final String COMPOSE_MOBILE_ICON_KT = "com.android.systemui.statusbar.pipeline.mobile.ui.compose.MobileIconKt";
    private static final String WIFI_ICON_COMPANION_CLASS = "com.android.systemui.statusbar.pipeline.wifi.ui.model.WifiIcon$Companion";
    private static final String COMPOSE_WIFI_VM_CLASS = "com.android.systemui.statusbar.systemstatusicons.wifi.ui.viewmodel.WifiIconViewModel";
    private static final String BATTERY_CONTROLLER_CLASS = "com.android.systemui.statusbar.policy.BatteryControllerImpl";
    private static final String MODERN_SB_VIEW_CLASS = "com.android.systemui.statusbar.pipeline.shared.ui.view.ModernStatusBarView";
    private static final String DARK_ICON_DISPATCHER_CLASS = "com.android.systemui.plugins.DarkIconDispatcher";
    private static final String ORDERED_SLOTS_REPO_CLASS = "com.android.systemui.statusbar.systemstatusicons.data.repository.OrderedIconSlotNamesRepository";
    private static final String ICON_MANAGER_CLASS = "com.android.systemui.statusbar.phone.ui.IconManager";
    private static final String TINTED_ICON_MANAGER_CLASS = "com.android.systemui.statusbar.phone.ui.TintedIconManager";

    private static final String TAG_HOME_BATTERY = "transios_sb_battery_holder";
    private static final String TAG_KEYGUARD_BATTERY = "transios_kg_battery_holder";

    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    @SuppressWarnings("FieldCanBeLocal")
    private static SharedPreferences.OnSharedPreferenceChangeListener prefChangeListener;

    private static final Set<TextView> trackedClocks =
            Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    private static final Set<View> trackedBarContainers =
            Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    private static final Set<Drawable> trackedSignalDrawables =
            Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    private static final Set<IosStatusBarIcons.IosWifiDrawable> trackedWifiDrawables =
            Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    private static final Map<ImageView, Integer> trackedWifiImageViews =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static final Set<IosBatteryHolder> trackedBatteryHolders =
            Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    private static final Set<View> trackedStatusBarRoots =
            Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    private static final Map<View, View.OnLayoutChangeListener> composeMarginListeners =
            Collections.synchronizedMap(new WeakHashMap<>());

    private static final ConcurrentHashMap<Integer, Integer> wifiResLevelMap = new ConcurrentHashMap<>();
    private static final ThreadLocal<Integer> composeMaxSignalBars = new ThreadLocal<>();
    private static final ThreadLocal<Integer> composeStatusIconsDepth = ThreadLocal.withInitial(() -> 0);

    private static volatile WeakReference<Object> orderedSlotsRepoRef = new WeakReference<>(null);
    private static volatile boolean batteryReceiverRegistered = false;
    private static volatile int batteryLevel = 84;
    private static volatile boolean batteryCharging = false;
    private static volatile boolean batteryPowerSave = false;
    private static volatile int homeStatusBarTint = Color.WHITE;
    private static volatile int lastClockNaturalTint = Color.WHITE;

    private static volatile Field signalFgPaintField;
    private static volatile Method darkDispatcherGetTintMethod;
    private static volatile Method colorKtToArgbMethod;
    private static volatile Method androidCanvasGetterMethod;
    private static volatile Field androidCanvasInternalField;
    private static volatile Object composeModifierCompanion;
    private static volatile Method composeSizeZeroMethod;
    private static volatile Method composeClipMethod;
    private static volatile Method composeAlphaMethod;
    private static volatile Method composeModifierThenMethod;
    private static volatile boolean composeModifierResolved = false;

    private StatusBarHook() {}

    public static void install(XposedModule module, ClassLoader classLoader, SharedPreferences prefs) {
        registerLivePreferenceSync(prefs);
        hookIconSlotOrdering(module, classLoader, prefs);
        hookClock(module, classLoader, prefs);
        hookStatusBarContainer(module, classLoader, prefs);
        hookMobileSignal(module, classLoader, prefs);
        hookWifiIcon(module, classLoader, prefs);
        hookBattery(module, classLoader, prefs);
    }

    private static boolean isActive(SharedPreferences prefs) {
        return prefs.getBoolean(TransiOSPrefs.KEY_MASTER_ENABLED, true)
                && prefs.getBoolean(TransiOSPrefs.KEY_SB_ENABLED, true);
    }

    private static String currentEra(SharedPreferences prefs) {
        return prefs.getString(TransiOSPrefs.KEY_SB_ERA, "ios26");
    }

    private static String currentBatteryPercentMode(SharedPreferences prefs) {
        return prefs.getString(TransiOSPrefs.KEY_SB_BATTERY_PERCENT, "inside");
    }

    private static void registerLivePreferenceSync(SharedPreferences prefs) {
        prefChangeListener = (sharedPreferences, key) ->
                MAIN_HANDLER.post(() -> refreshAllViews(sharedPreferences));
        try {
            prefs.registerOnSharedPreferenceChangeListener(prefChangeListener);
        } catch (Throwable ignored) {}
    }

    private static void refreshAllViews(SharedPreferences prefs) {
        boolean active = isActive(prefs);
        String era = currentEra(prefs);

        synchronized (trackedClocks) {
            for (TextView tv : trackedClocks) {
                if (tv != null && active) {
                    applyClockStyle(tv, prefs);
                }
            }
        }
        synchronized (trackedBarContainers) {
            for (View bar : trackedBarContainers) {
                if (bar != null && active) {
                    applyBarInsets(bar, prefs);
                }
            }
        }
        synchronized (trackedSignalDrawables) {
            for (Drawable d : trackedSignalDrawables) {
                if (d != null) d.invalidateSelf();
            }
        }
        synchronized (trackedWifiDrawables) {
            for (IosStatusBarIcons.IosWifiDrawable wd : trackedWifiDrawables) {
                if (wd != null) {
                    wd.updateState(era, wd.getWifiLevel());
                }
            }
        }
        synchronized (trackedWifiImageViews) {
            for (Map.Entry<ImageView, Integer> entry : trackedWifiImageViews.entrySet()) {
                ImageView iv = entry.getKey();
                Integer resId = entry.getValue();
                if (iv == null || resId == null || resId == 0) continue;
                if (active) {
                    applyWifiDrawableToImageView(iv, resId, era);
                } else {
                    iv.setImageResource(resId);
                }
            }
        }
        synchronized (trackedStatusBarRoots) {
            for (View root : trackedStatusBarRoots) {
                if (root != null) {
                    updateStockBatteryVisibility(root, active);
                }
            }
        }
        refreshBatteryHolders(prefs);
        applyOrderedSlotsRepo(prefs);
    }

    private static void hookIconSlotOrdering(XposedModule module, ClassLoader classLoader, SharedPreferences prefs) {
        try {
            int configIconsId = Resources.getSystem().getIdentifier("config_statusBarIcons", "array", "android");
            if (configIconsId != 0) {
                Method getStringArray = Resources.class.getDeclaredMethod("getStringArray", int.class);
                module.hook(getStringArray).intercept(chain -> {
                    Object res = chain.proceed();
                    try {
                        Object[] args = chain.getArgs().toArray();
                        if (args.length > 0
                                && args[0] instanceof Integer id
                                && id == configIconsId
                                && isActive(prefs)
                                && res instanceof String[] arr) {
                            return reorderMobileBeforeWifiArray(arr);
                        }
                    } catch (Throwable ignored) {}
                    return res;
                });
            }
        } catch (Throwable t) {
            module.log(Log.WARN, TAG, "Resources icon order hook skipped: " + t.getMessage());
        }

        try {
            Class<?> repoClass = Class.forName(ORDERED_SLOTS_REPO_CLASS, false, classLoader);
            for (Constructor<?> ctor : repoClass.getDeclaredConstructors()) {
                module.hook(ctor).intercept(chain -> {
                    Object res = chain.proceed();
                    try {
                        Object repo = chain.getThisObject();
                        if (repo != null) {
                            orderedSlotsRepoRef = new WeakReference<>(repo);
                            applyOrderedSlotsRepo(prefs);
                        }
                    } catch (Throwable ignored) {}
                    return res;
                });
            }
        } catch (Throwable ignored) {}

        try {
            Class<?> iconMgrClass = null;
            try {
                iconMgrClass = Class.forName(ICON_MANAGER_CLASS, false, classLoader);
            } catch (ClassNotFoundException ignored) {
                iconMgrClass = Class.forName(TINTED_ICON_MANAGER_CLASS, false, classLoader);
            }
            if (iconMgrClass != null) {
                for (Method m : iconMgrClass.getDeclaredMethods()) {
                    String n = m.getName();
                    if ("addNewWifiIcon".equals(n) || "addNewMobileIcon".equals(n)
                            || "addHolder".equals(n) || "onIconAdded".equals(n)) {
                        module.hook(m).intercept(chain -> {
                            Object res = chain.proceed();
                            try {
                                if (isActive(prefs)) {
                                    reorderViewIconGroup(chain.getThisObject());
                                }
                            } catch (Throwable ignored) {}
                            return res;
                        });
                    }
                }
            }
        } catch (Throwable ignored) {}
    }

    private static String[] reorderMobileBeforeWifiArray(String[] arr) {
        int wifiIdx = -1;
        int mobileIdx = -1;
        for (int i = 0; i < arr.length; i++) {
            if ("wifi".equals(arr[i])) wifiIdx = i;
            else if ("mobile".equals(arr[i])) mobileIdx = i;
        }
        if (wifiIdx >= 0 && mobileIdx >= 0 && wifiIdx < mobileIdx) {
            List<String> list = new ArrayList<>(Arrays.asList(arr));
            list.remove(wifiIdx);
            int newMobileIdx = list.indexOf("mobile");
            list.add(newMobileIdx + 1, "wifi");
            return list.toArray(new String[0]);
        }
        return arr;
    }

    @SuppressWarnings("unchecked")
    private static void applyOrderedSlotsRepo(SharedPreferences prefs) {
        try {
            Object repo = orderedSlotsRepoRef.get();
            if (repo == null) return;
            Field flowField = findFieldRecursive(repo.getClass(), "_orderedIconSlotNames");
            if (flowField == null) return;
            Object stateFlow = flowField.get(repo);
            if (stateFlow == null) return;

            Method getValue = stateFlow.getClass().getMethod("getValue");
            Method setValue = stateFlow.getClass().getMethod("setValue", Object.class);
            Object currentObj = getValue.invoke(stateFlow);
            if (!(currentObj instanceof List<?> rawList)) return;

            List<String> list = new ArrayList<>();
            for (Object item : rawList) {
                if (item instanceof String s) list.add(s);
            }

            int wifiIdx = list.indexOf("wifi");
            int mobileIdx = list.indexOf("mobile");
            if (wifiIdx < 0 || mobileIdx < 0) return;

            boolean wantMobileFirst = isActive(prefs);
            if (wantMobileFirst && wifiIdx < mobileIdx) {
                list.remove(wifiIdx);
                int mIdx = list.indexOf("mobile");
                list.add(mIdx + 1, "wifi");
                setValue.invoke(stateFlow, list);
            } else if (!wantMobileFirst && mobileIdx < wifiIdx) {
                list.remove(wifiIdx);
                int mIdx = list.indexOf("mobile");
                list.add(Math.max(0, mIdx), "wifi");
                setValue.invoke(stateFlow, list);
            }
        } catch (Throwable ignored) {}
    }

    private static void reorderViewIconGroup(Object iconManager) {
        if (iconManager == null) return;
        Field groupField = findFieldRecursive(iconManager.getClass(), "mGroup");
        if (groupField == null) return;
        try {
            Object g = groupField.get(iconManager);
            if (!(g instanceof ViewGroup parent)) return;
            Resources res = parent.getResources();
            int wifiId = res.getIdentifier("wifi_combo", "id", SYSTEMUI_PKG);
            int mobileId = res.getIdentifier("mobile_combo", "id", SYSTEMUI_PKG);
            if (wifiId == 0 || mobileId == 0) return;

            int wifiIndex = -1;
            int lastMobileIndex = -1;
            View wifiView = null;
            for (int i = 0; i < parent.getChildCount(); i++) {
                View child = parent.getChildAt(i);
                if (child.getId() == wifiId) {
                    wifiIndex = i;
                    wifiView = child;
                } else if (child.getId() == mobileId) {
                    lastMobileIndex = i;
                }
            }
            if (wifiView != null && wifiIndex >= 0 && lastMobileIndex > wifiIndex) {
                parent.removeView(wifiView);
                parent.addView(wifiView, lastMobileIndex);
            }
        } catch (Throwable ignored) {}
    }

    private static void hookClock(XposedModule module, ClassLoader classLoader, SharedPreferences prefs) {
        try {
            Class<?> clockClass = Class.forName(CLOCK_CLASS, false, classLoader);
            for (Method method : clockClass.getDeclaredMethods()) {
                String name = method.getName();
                if ("updateClock".equals(name)) {
                    try {
                        module.deoptimize(method);
                    } catch (Throwable ignored) {}

                    module.hook(method).intercept(chain -> {
                        Object result = chain.proceed();
                        try {
                            Object target = chain.getThisObject();
                            if (target instanceof TextView tv) {
                                trackedClocks.add(tv);
                                ensureBatteryReceiverRegistered(tv.getContext());
                                if (isActive(prefs)) {
                                    applyClockStyle(tv, prefs);
                                }
                            }
                        } catch (Throwable t) {
                            module.log(Log.WARN, TAG, "Clock styling error: " + t.getMessage());
                        }
                        return result;
                    });
                } else if ("onDarkChanged".equals(name)) {
                    module.hook(method).intercept(chain -> {
                        Object result = chain.proceed();
                        try {
                            Object target = chain.getThisObject();
                            Object[] args = chain.getArgs().toArray();
                            if (args.length >= 3 && args[2] instanceof Integer rawTint) {
                                if (target instanceof TextView tv && !prefs.getBoolean(TransiOSPrefs.KEY_SB_CLOCK_PILL, false)) {
                                    lastClockNaturalTint = tv.getCurrentTextColor();
                                } else {
                                    lastClockNaturalTint = rawTint;
                                }
                                updateHomeBatteryTintFromDarkEvent(classLoader, args[0], rawTint);
                            }
                        } catch (Throwable ignored) {}
                        return result;
                    });
                }
            }
        } catch (Throwable t) {
            module.log(Log.ERROR, TAG, "Failed to hook Clock: " + t.getMessage());
        }
    }

    private static void hookStatusBarContainer(XposedModule module, ClassLoader classLoader, SharedPreferences prefs) {
        try {
            Class<?> barClass = Class.forName(STATUS_BAR_VIEW_CLASS, false, classLoader);
            Method onAttached = barClass.getDeclaredMethod("onAttachedToWindow");
            module.hook(onAttached).intercept(chain -> {
                Object result = chain.proceed();
                try {
                    Object target = chain.getThisObject();
                    if (target instanceof View view) {
                        trackedBarContainers.add(view);
                        ensureBatteryReceiverRegistered(view.getContext());
                        if (isActive(prefs)) {
                            applyBarInsets(view, prefs);
                        }
                        attachOrUpdateBatteryOnRoot(view, TAG_HOME_BATTERY, true, prefs);
                    }
                } catch (Throwable t) {
                    module.log(Log.WARN, TAG, "PhoneStatusBarView styling error: " + t.getMessage());
                }
                return result;
            });
        } catch (Throwable t) {
            module.log(Log.WARN, TAG, "PhoneStatusBarView hook skipped: " + t.getMessage());
        }
    }

    private static void applyClockStyle(TextView tv, SharedPreferences prefs) {
        float density = tv.getResources().getDisplayMetrics().density;
        float sizeSp = prefs.getFloat(TransiOSPrefs.KEY_SB_CLOCK_SIZE, 15f);
        boolean bold = prefs.getBoolean(TransiOSPrefs.KEY_SB_CLOCK_BOLD, true);
        boolean bluePill = prefs.getBoolean(TransiOSPrefs.KEY_SB_CLOCK_PILL, false);
        boolean showSeconds = prefs.getBoolean(TransiOSPrefs.KEY_SB_CLOCK_SECONDS, false);
        String era = currentEra(prefs);
        String clockPos = prefs.getString(TransiOSPrefs.KEY_SB_CLOCK_POS, "left");
        int cutoutMarginPx = Math.round(prefs.getInt(TransiOSPrefs.KEY_SB_CUTOUT_MARGIN, 8) * density);

        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        Typeface tf = bold
                ? Typeface.create(Typeface.SANS_SERIF, 600, false)
                : Typeface.create(Typeface.SANS_SERIF, 400, false);
        tv.setTypeface(tf);
        tv.setLetterSpacing(-0.02f);

        boolean use24h = DateFormat.is24HourFormat(tv.getContext());
        String timeBase = use24h
                ? (showSeconds ? "HH:mm:ss" : "HH:mm")
                : (showSeconds ? "h:mm:ss" : "h:mm");

        if ("ipados".equals(era)) {
            String pattern = timeBase + "  EEE, MMM d";
            tv.setText(new SimpleDateFormat(pattern, Locale.getDefault()).format(new Date()));
        } else if (showSeconds) {
            tv.setText(new SimpleDateFormat(timeBase, Locale.getDefault()).format(new Date()));
        }

        if (bluePill) {
            GradientDrawable pill = new GradientDrawable();
            pill.setColor(Color.parseColor("#0A84FF"));
            pill.setCornerRadius(999f);
            tv.setBackground(pill);
            tv.setTextColor(Color.WHITE);
            int padH = Math.round(8f * density);
            int padV = Math.round(2f * density);
            tv.setPaddingRelative(padH, padV, padH, padV);
        } else if (tv.getBackground() instanceof GradientDrawable) {
            tv.setBackground(null);
            tv.setPaddingRelative(0, 0, 0, 0);
            tv.setTextColor(lastClockNaturalTint);
        }

        if (tv.getLayoutParams() instanceof LinearLayout.LayoutParams lp) {
            if ("center".equals(clockPos)) {
                lp.gravity = Gravity.CENTER;
            } else if ("right".equals(clockPos)) {
                lp.gravity = Gravity.END | Gravity.CENTER_VERTICAL;
            } else {
                lp.gravity = Gravity.START | Gravity.CENTER_VERTICAL;
            }
            lp.setMarginEnd(cutoutMarginPx);
            tv.setLayoutParams(lp);
        }
    }

    private static void applyBarInsets(View view, SharedPreferences prefs) {
        float density = view.getResources().getDisplayMetrics().density;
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
            WindowInsets insets = view.getRootWindowInsets();
            if (insets != null && insets.getDisplayCutout() != null) {
                DisplayCutout cutout = insets.getDisplayCutout();
                if (cutout.getSafeInsetLeft() > 0) extraStart = safeMargin;
                if (cutout.getSafeInsetRight() > 0) extraEnd = safeMargin;
            }
        }

        view.setPaddingRelative(
                padStart + extraStart,
                view.getPaddingTop(),
                padEnd + extraEnd,
                view.getPaddingBottom()
        );
    }

    private static void hookMobileSignal(XposedModule module, ClassLoader classLoader, SharedPreferences prefs) {
        try {
            Class<?> sigClass = Class.forName(SIGNAL_DRAWABLE_CLASS, false, classLoader);
            Method drawMethod = sigClass.getDeclaredMethod("draw", Canvas.class);
            module.hook(drawMethod).intercept(chain -> {
                Object self = chain.getThisObject();
                if (self instanceof Drawable drawable) {
                    trackedSignalDrawables.add(drawable);
                }
                if (!isActive(prefs)) {
                    return chain.proceed();
                }
                try {
                    Drawable drawable = (Drawable) self;
                    Object[] args = chain.getArgs().toArray();
                    if (drawable == null || args.length == 0 || !(args[0] instanceof Canvas canvas)) {
                        return chain.proceed();
                    }

                    int packed = drawable.getLevel();
                    int rawState = (packed & 0xff0000) >> 16;
                    int baseState = rawState & 0x0f;
                    int numLevels = (packed & 0xff00) >> 8;
                    int actualLevel = packed & 0xff;
                    boolean disconnected = (baseState == 3);
                    int maxBars = Math.max(1, (numLevels > 1 ? numLevels - 1 : 4));

                    int fgColor = homeStatusBarTint;
                    Paint fgPaint = getSignalForegroundPaint(sigClass, drawable);
                    if (fgPaint != null) {
                        fgColor = fgPaint.getColor();
                    }

                    android.graphics.Rect b = drawable.getBounds();
                    float density = Math.max(1f, b.height() / 17f);
                    try {
                        density = Resources.getSystem().getDisplayMetrics().density;
                    } catch (Throwable ignored) {}

                    float w = b.width();
                    float h = b.height();
                    float insetX = w * 0.06f;
                    float targetH = Math.min(h, 11.5f * density);
                    float top = b.top + (h - targetH) / 2f;

                    IosStatusBarIcons.drawSignal(
                            canvas,
                            b.left + insetX,
                            top,
                            Math.max(1f, w - insetX * 2f),
                            targetH,
                            density,
                            currentEra(prefs),
                            actualLevel,
                            maxBars,
                            disconnected,
                            fgColor
                    );
                    return null;
                } catch (Throwable t) {
                    module.log(Log.WARN, TAG, "SignalDrawable draw fallback: " + t.getMessage());
                    return chain.proceed();
                }
            });
        } catch (Throwable t) {
            module.log(Log.INFO, TAG, "SignalDrawable hook skipped: " + t.getMessage());
        }

        try {
            Class<?> mobileKt = Class.forName(COMPOSE_MOBILE_ICON_KT, false, classLoader);
            for (Method method : mobileKt.getDeclaredMethods()) {
                String mName = method.getName();
                if (mName.startsWith("MobileSignalIcon")) {
                    module.hook(method).intercept(chain -> {
                        Integer prev = composeMaxSignalBars.get();
                        try {
                            for (Object arg : chain.getArgs()) {
                                if (arg != null && arg.getClass().getName().contains("CellularTypeIconModel")) {
                                    Method getNumLevels = arg.getClass().getMethod("getNumberOfLevels");
                                    Object nl = getNumLevels.invoke(arg);
                                    if (nl instanceof Integer n) {
                                        composeMaxSignalBars.set(Math.max(1, n - 1));
                                    }
                                    break;
                                }
                            }
                            return chain.proceed();
                        } finally {
                            if (prev == null) composeMaxSignalBars.remove();
                            else composeMaxSignalBars.set(prev);
                        }
                    });
                } else if (mName.startsWith("drawMobileSignalBar")) {
                    module.hook(method).intercept(chain -> {
                        if (!isActive(prefs)) {
                            return chain.proceed();
                        }
                        try {
                            Object[] args = chain.getArgs().toArray();
                            if (args.length < 6
                                    || !(args[1] instanceof Integer level)
                                    || !(args[2] instanceof Integer bar)) {
                                return chain.proceed();
                            }
                            if (bar > 1) {
                                return null;
                            }

                            Object drawScope = args[0];
                            Canvas nativeCanvas = extractNativeCanvasFromDrawScope(classLoader, drawScope);
                            if (nativeCanvas == null) {
                                return chain.proceed();
                            }

                            float[] size = extractSizeFromDrawScope(drawScope, nativeCanvas);
                            float density = extractDensityFromDrawScope(drawScope);
                            int tintColor = homeStatusBarTint;
                            if (args[5] instanceof Long composeColorLong) {
                                tintColor = composeColorLongToArgb(classLoader, composeColorLong);
                            }

                            Integer maxBarsObj = composeMaxSignalBars.get();
                            int maxBars = maxBarsObj != null ? maxBarsObj : 4;

                            IosStatusBarIcons.drawSignal(
                                    nativeCanvas,
                                    0f,
                                    0f,
                                    size[0],
                                    size[1],
                                    density,
                                    currentEra(prefs),
                                    level,
                                    maxBars,
                                    false,
                                    tintColor
                            );
                            return null;
                        } catch (Throwable t) {
                            module.log(Log.WARN, TAG, "Compose signal draw fallback: " + t.getMessage());
                            return chain.proceed();
                        }
                    });
                } else if (mName.startsWith("drawSignalExclamationCutout")) {
                    module.hook(method).intercept(chain -> {
                        if (isActive(prefs)) {
                            return null;
                        }
                        return chain.proceed();
                    });
                }
            }
        } catch (Throwable ignored) {}
    }

    private static Paint getSignalForegroundPaint(Class<?> sigClass, Drawable drawable) {
        try {
            if (signalFgPaintField == null) {
                Field f = sigClass.getDeclaredField("mForegroundPaint");
                f.setAccessible(true);
                signalFgPaintField = f;
            }
            Object p = signalFgPaintField.get(drawable);
            if (p instanceof Paint paint) return paint;
        } catch (Throwable ignored) {}
        return null;
    }

    private static void hookWifiIcon(XposedModule module, ClassLoader classLoader, SharedPreferences prefs) {
        try {
            Class<?> companionClass = Class.forName(WIFI_ICON_COMPANION_CLASS, false, classLoader);
            for (Method m : companionClass.getDeclaredMethods()) {
                if (!"fromModel".equals(m.getName())) continue;
                module.hook(m).intercept(chain -> {
                    Object wifiIconResult = chain.proceed();
                    try {
                        Object[] args = chain.getArgs().toArray();
                        if (args.length > 0 && args[0] != null && wifiIconResult != null) {
                            recordWifiModelMapping(args[0], wifiIconResult);
                        }
                    } catch (Throwable ignored) {}
                    return wifiIconResult;
                });
            }
        } catch (Throwable ignored) {}

        try {
            Class<?> wifiVmClass = Class.forName(COMPOSE_WIFI_VM_CLASS, false, classLoader);
            Method getIcon = wifiVmClass.getDeclaredMethod("getIcon");
            module.hook(getIcon).intercept(chain -> {
                Object stockIcon = chain.proceed();
                if (!isActive(prefs) || stockIcon == null) {
                    return stockIcon;
                }
                try {
                    if (!stockIcon.getClass().getName().endsWith("Icon$Resource")) {
                        return stockIcon;
                    }
                    int resId = extractIconResId(stockIcon);
                    if (resId == 0) return stockIcon;

                    Context ctx = extractContextField(chain.getThisObject());
                    Resources res = ctx != null ? ctx.getResources() : Resources.getSystem();
                    Integer level = resolveWifiLevel(res, resId);
                    if (level == null) {
                        return stockIcon;
                    }

                    float density = res.getDisplayMetrics().density;
                    IosStatusBarIcons.IosWifiDrawable iosWifi =
                            new IosStatusBarIcons.IosWifiDrawable(density, currentEra(prefs), level);
                    trackedWifiDrawables.add(iosWifi);

                    Object contentDesc = stockIcon.getClass().getMethod("getContentDescription").invoke(stockIcon);
                    Object loadedIcon = createComposeLoadedIcon(classLoader, iosWifi, contentDesc);
                    return loadedIcon != null ? loadedIcon : stockIcon;
                } catch (Throwable t) {
                    module.log(Log.WARN, TAG, "Compose WifiIcon fallback: " + t.getMessage());
                    return stockIcon;
                }
            });
        } catch (Throwable ignored) {}

        try {
            Class<?> sbIconKt = Class.forName(
                    "com.android.systemui.statusbar.shared.ui.compose.StatusBarIconKt",
                    false,
                    classLoader
            );
            for (Method m : sbIconKt.getDeclaredMethods()) {
                if (!m.getName().startsWith("StatusBarIcon")) continue;
                module.hook(m).intercept(chain -> {
                    if (isActive(prefs)) {
                        try {
                            Object[] args = chain.getArgs().toArray();
                            if (args.length > 0 && args[0] != null
                                    && args[0].getClass().getName().endsWith("Icon$Resource")) {
                                int resId = extractIconResId(args[0]);
                                Integer level = (resId != 0) ? wifiResLevelMap.get(resId) : null;
                                if (level != null) {
                                    float density = Resources.getSystem().getDisplayMetrics().density;
                                    IosStatusBarIcons.IosWifiDrawable iosWifi =
                                            new IosStatusBarIcons.IosWifiDrawable(density, currentEra(prefs), level);
                                    trackedWifiDrawables.add(iosWifi);
                                    Object desc = args[0].getClass().getMethod("getContentDescription").invoke(args[0]);
                                    Object loaded = createComposeLoadedIcon(classLoader, iosWifi, desc);
                                    if (loaded != null) {
                                        args[0] = loaded;
                                        return chain.proceed(args);
                                    }
                                }
                            }
                        } catch (Throwable ignored) {}
                    }
                    return chain.proceed();
                });
            }
        } catch (Throwable ignored) {}

        try {
            Class<?> ivBinder = Class.forName(
                    "com.android.systemui.common.ui.binder.IconViewBinder",
                    false,
                    classLoader
            );
            for (Method m : ivBinder.getDeclaredMethods()) {
                if (!"bind".equals(m.getName())) continue;
                module.hook(m).intercept(chain -> {
                    Object res = chain.proceed();
                    try {
                        Object[] args = chain.getArgs().toArray();
                        if (args.length >= 2
                                && args[0] != null
                                && args[1] instanceof ImageView iv
                                && isWifiSignalImageView(iv)
                                && args[0].getClass().getName().endsWith("Icon$Resource")) {
                            int resId = extractIconResId(args[0]);
                            if (resId != 0) {
                                trackedWifiImageViews.put(iv, resId);
                                if (isActive(prefs)) {
                                    applyWifiDrawableToImageView(iv, resId, currentEra(prefs));
                                }
                            }
                        }
                    } catch (Throwable ignored) {}
                    return res;
                });
            }
        } catch (Throwable ignored) {}

        try {
            Method setImgRes = ImageView.class.getDeclaredMethod("setImageResource", int.class);
            module.hook(setImgRes).intercept(chain -> {
                Object self = chain.getThisObject();
                Object[] args = chain.getArgs().toArray();
                if (!(self instanceof ImageView iv) || args.length == 0 || !(args[0] instanceof Integer resId) || resId == 0) {
                    return chain.proceed();
                }
                if (!isWifiSignalImageView(iv)) {
                    return chain.proceed();
                }
                trackedWifiImageViews.put(iv, resId);
                if (!isActive(prefs)) {
                    return chain.proceed();
                }
                if (applyWifiDrawableToImageView(iv, resId, currentEra(prefs))) {
                    return null;
                }
                return chain.proceed();
            });
        } catch (Throwable t) {
            module.log(Log.WARN, TAG, "ImageView Wi-Fi hook skipped: " + t.getMessage());
        }
    }

    private static void recordWifiModelMapping(Object wifiNetworkModel, Object wifiIconResult) {
        String modelName = wifiNetworkModel.getClass().getName();
        String resultName = wifiIconResult.getClass().getName();
        if (!resultName.endsWith("Visible")) return;

        int resId = extractVisibleWifiResId(wifiIconResult);
        if (resId == 0) return;

        if (modelName.endsWith("$Inactive")) {
            wifiResLevelMap.put(resId, 0);
        } else if (modelName.endsWith("$Active")) {
            try {
                Method getHotspot = wifiNetworkModel.getClass().getMethod("getHotspotDeviceType");
                Object hs = getHotspot.invoke(wifiNetworkModel);
                if (hs != null && !"NONE".equals(String.valueOf(hs))) {
                    return;
                }
            } catch (Throwable ignored) {}

            try {
                Method getLevel = wifiNetworkModel.getClass().getMethod("getLevel");
                Object lvl = getLevel.invoke(wifiNetworkModel);
                if (lvl instanceof Integer l) {
                    wifiResLevelMap.put(resId, Math.max(0, Math.min(4, l)));
                }
            } catch (Throwable ignored) {}
        }
    }

    private static boolean applyWifiDrawableToImageView(ImageView iv, int resId, String era) {
        try {
            Resources res = iv.getResources();
            Integer level = resolveWifiLevel(res, resId);
            if (level == null) return false;

            float density = res.getDisplayMetrics().density;
            IosStatusBarIcons.IosWifiDrawable drawable;
            if (iv.getDrawable() instanceof IosStatusBarIcons.IosWifiDrawable existing) {
                drawable = existing;
                drawable.updateState(era, level);
            } else {
                drawable = new IosStatusBarIcons.IosWifiDrawable(density, era, level);
                trackedWifiDrawables.add(drawable);
            }

            ColorStateList tintList = iv.getImageTintList();
            if (tintList != null) {
                drawable.setTintList(tintList);
            } else {
                drawable.setTint(homeStatusBarTint);
            }
            iv.setImageDrawable(drawable);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static boolean isWifiSignalImageView(ImageView iv) {
        ViewGroup p = (iv.getParent() instanceof ViewGroup vg) ? vg : null;
        for (int depth = 0; depth < 3 && p != null; depth++) {
            String cn = p.getClass().getName();
            if (cn.endsWith("ModernStatusBarWifiView") || cn.endsWith("StatusBarWifiView")) {
                try {
                    int wifiSigId = iv.getResources().getIdentifier("wifi_signal", "id", SYSTEMUI_PKG);
                    return wifiSigId == 0 || iv.getId() == wifiSigId;
                } catch (Throwable ignored) {
                    return true;
                }
            }
            p = (p.getParent() instanceof ViewGroup next) ? next : null;
        }
        return false;
    }

    private static Integer resolveWifiLevel(Resources res, int resId) {
        Integer cached = wifiResLevelMap.get(resId);
        if (cached != null) return cached;
        if (res == null) return null;
        try {
            String entry = res.getResourceEntryName(resId).toLowerCase(Locale.US);
            if (entry.contains("hotspot")) return null;
            if (!entry.contains("wifi")) return null;
            if (entry.contains("no_network") || entry.endsWith("_0") || entry.contains("_0_")) {
                wifiResLevelMap.put(resId, 0);
                return 0;
            }
            if (entry.endsWith("_1") || entry.contains("_1_")) {
                wifiResLevelMap.put(resId, 1);
                return 1;
            }
            if (entry.endsWith("_2") || entry.contains("_2_")) {
                wifiResLevelMap.put(resId, 2);
                return 2;
            }
            if (entry.endsWith("_3") || entry.contains("_3_")) {
                wifiResLevelMap.put(resId, 3);
                return 3;
            }
            if (entry.endsWith("_4") || entry.contains("_4_") || entry.contains("full")) {
                wifiResLevelMap.put(resId, 4);
                return 4;
            }
        } catch (Throwable ignored) {}
        return null;
    }

    private static int extractVisibleWifiResId(Object wifiIconVisible) {
        try {
            Method getRes = wifiIconVisible.getClass().getMethod("getRes");
            Object r = getRes.invoke(wifiIconVisible);
            if (r instanceof Integer i) return i;
        } catch (Throwable ignored) {}
        try {
            Method getIcon = wifiIconVisible.getClass().getMethod("getIcon");
            Object icon = getIcon.invoke(wifiIconVisible);
            if (icon != null) return extractIconResId(icon);
        } catch (Throwable ignored) {}
        return 0;
    }

    private static int extractIconResId(Object iconResource) {
        for (String getter : new String[]{"getResId", "getRes"}) {
            try {
                Method m = iconResource.getClass().getMethod(getter);
                Object r = m.invoke(iconResource);
                if (r instanceof Integer i) return i;
            } catch (Throwable ignored) {}
        }
        Field f = findFieldRecursive(iconResource.getClass(), "resId");
        if (f == null) f = findFieldRecursive(iconResource.getClass(), "res");
        if (f != null) {
            try {
                Object r = f.get(iconResource);
                if (r instanceof Integer i) return i;
            } catch (Throwable ignored) {}
        }
        return 0;
    }

    private static Object createComposeLoadedIcon(ClassLoader cl, Drawable drawable, Object contentDesc) {
        try {
            Class<?> loadedClass = Class.forName("com.android.systemui.common.shared.model.Icon$Loaded", false, cl);
            for (Constructor<?> ctor : loadedClass.getDeclaredConstructors()) {
                ctor.setAccessible(true);
                Class<?>[] pTypes = ctor.getParameterTypes();
                if (pTypes.length == 2 && Drawable.class.isAssignableFrom(pTypes[0])) {
                    return ctor.newInstance(drawable, contentDesc);
                } else if (pTypes.length == 3 && Drawable.class.isAssignableFrom(pTypes[0])
                        && pTypes[2] == Integer.class) {
                    return ctor.newInstance(drawable, contentDesc, null);
                } else if (pTypes.length == 4 && Drawable.class.isAssignableFrom(pTypes[0])
                        && pTypes[2] == Integer.class) {
                    return ctor.newInstance(drawable, contentDesc, null, 4);
                }
            }
        } catch (Throwable ignored) {}
        return null;
    }

    private static void hookBattery(XposedModule module, ClassLoader classLoader, SharedPreferences prefs) {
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

        hookViewControllerAttach(module, classLoader, PHONE_SB_CONTROLLER_CLASS, TAG_HOME_BATTERY, true, prefs);

        hookViewControllerAttach(module, classLoader, KEYGUARD_SB_CONTROLLER_CLASS, TAG_KEYGUARD_BATTERY, false, prefs);
        try {
            Class<?> kgViewClass = Class.forName(KEYGUARD_SB_VIEW_CLASS, false, classLoader);
            for (Method m : kgViewClass.getDeclaredMethods()) {
                String n = m.getName();
                if ("onAttachedToWindow".equals(n)) {
                    module.hook(m).intercept(chain -> {
                        Object res = chain.proceed();
                        try {
                            if (chain.getThisObject() instanceof View kgRoot) {
                                ensureBatteryReceiverRegistered(kgRoot.getContext());
                                attachOrUpdateBatteryOnRoot(kgRoot, TAG_KEYGUARD_BATTERY, false, prefs);
                                syncKeyguardBatteryTint(kgRoot);
                            }
                        } catch (Throwable ignored) {}
                        return res;
                    });
                } else if ("onThemeChanged".equals(n) || "updateIconsAndTextColors".equals(n)) {
                    module.hook(m).intercept(chain -> {
                        Object res = chain.proceed();
                        try {
                            if (chain.getThisObject() instanceof View kgRoot) {
                                syncKeyguardBatteryTint(kgRoot);
                            }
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
                                updateHomeBatteryTintFromDarkEvent(classLoader, args[0], rawTint);
                            }
                        } catch (Throwable ignored) {}
                        return res;
                    });
                }
            }
        } catch (Throwable ignored) {}

        hookComposeStockBatteryHiding(module, classLoader, prefs);
    }

    private static void hookViewControllerAttach(
            XposedModule module,
            ClassLoader classLoader,
            String controllerClassName,
            String holderTag,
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
                                ensureBatteryReceiverRegistered(root.getContext());
                                attachOrUpdateBatteryOnRoot(root, holderTag, isHome, prefs);
                                if (!isHome) {
                                    syncKeyguardBatteryTint(root);
                                }
                            }
                        } catch (Throwable ignored) {}
                        return res;
                    });
                }
            }
        } catch (Throwable ignored) {}
    }

    private static void hookComposeStockBatteryHiding(
            XposedModule module,
            ClassLoader classLoader,
            SharedPreferences prefs
    ) {
        for (String containerClass : new String[]{
                "com.android.systemui.statusbar.pipeline.shared.ui.composable.StatusBarRootKt",
                "com.android.systemui.keyguard.ui.composable.elements.StatusBarElementProviderKt"
        }) {
            try {
                Class<?> cls = Class.forName(containerClass, false, classLoader);
                for (Method m : cls.getDeclaredMethods()) {
                    if ("SystemStatusIconsContainer".equals(m.getName())) {
                        module.hook(m).intercept(chain -> {
                            composeStatusIconsDepth.set(composeStatusIconsDepth.get() + 1);
                            try {
                                return chain.proceed();
                            } finally {
                                composeStatusIconsDepth.set(Math.max(0, composeStatusIconsDepth.get() - 1));
                            }
                        });
                    }
                }
            } catch (Throwable ignored) {}
        }

        try {
            Class<?> bweKt = Class.forName(
                    "com.android.systemui.statusbar.pipeline.battery.ui.composable.BatteryWithEstimateKt",
                    false,
                    classLoader
            );
            for (Method m : bweKt.getDeclaredMethods()) {
                if (!m.getName().startsWith("BatteryWithEstimate")) continue;
                module.hook(m).intercept(chain -> {
                    if (isActive(prefs)) {
                        try {
                            Class<?>[] pTypes = m.getParameterTypes();
                            int modIdx = findParameterIndex(pTypes, "androidx.compose.ui.Modifier");
                            int firstBoolIdx = findNthBooleanIndex(pTypes, 0);
                            boolean showEstimate = firstBoolIdx >= 0
                                    && chain.getArgs().get(firstBoolIdx) instanceof Boolean b && b;
                            if (!showEstimate && modIdx >= 0) {
                                Object hidden = buildZeroComposeModifier(classLoader, chain.getArgs().get(modIdx));
                                if (hidden != null) {
                                    Object[] newArgs = chain.getArgs().toArray();
                                    boolean wasNull = (newArgs[modIdx] == null);
                                    newArgs[modIdx] = hidden;
                                    if (wasNull) clearComposeDefaultBit(pTypes, newArgs, modIdx);
                                    return chain.proceed(newArgs);
                                }
                            }
                        } catch (Throwable ignored) {}
                    }
                    return chain.proceed();
                });
            }
        } catch (Throwable ignored) {}

        try {
            Class<?> bwpKt = Class.forName(
                    "com.android.systemui.statusbar.pipeline.battery.ui.composable.BatteryWithPercentKt",
                    false,
                    classLoader
            );
            for (Method m : bwpKt.getDeclaredMethods()) {
                if (!m.getName().startsWith("BatteryWithPercent")) continue;
                module.hook(m).intercept(chain -> {
                    if (isActive(prefs)) {
                        try {
                            Class<?>[] pTypes = m.getParameterTypes();
                            int modIdx = findParameterIndex(pTypes, "androidx.compose.ui.Modifier");
                            int showPercentIdx = findNthBooleanIndex(pTypes, 0);
                            int showEstimateIdx = findNthBooleanIndex(pTypes, 1);
                            boolean showEstimate = showEstimateIdx >= 0
                                    && chain.getArgs().get(showEstimateIdx) instanceof Boolean b && b;
                            if (!showEstimate && modIdx >= 0) {
                                Object hidden = buildZeroComposeModifier(classLoader, chain.getArgs().get(modIdx));
                                if (hidden != null) {
                                    Object[] newArgs = chain.getArgs().toArray();
                                    boolean wasNull = (newArgs[modIdx] == null);
                                    newArgs[modIdx] = hidden;
                                    if (wasNull) clearComposeDefaultBit(pTypes, newArgs, modIdx);
                                    if (showPercentIdx >= 0) {
                                        newArgs[showPercentIdx] = Boolean.FALSE;
                                        clearComposeDefaultBit(pTypes, newArgs, showPercentIdx);
                                    }
                                    return chain.proceed(newArgs);
                                }
                            }
                        } catch (Throwable ignored) {}
                    }
                    return chain.proceed();
                });
            }
        } catch (Throwable ignored) {}

        try {
            Class<?> ubKt = Class.forName(
                    "com.android.systemui.statusbar.pipeline.battery.ui.composable.UnifiedBatteryKt",
                    false,
                    classLoader
            );
            for (Method m : ubKt.getDeclaredMethods()) {
                if (!m.getName().startsWith("UnifiedBattery")) continue;
                module.hook(m).intercept(chain -> {
                    if (isActive(prefs) && composeStatusIconsDepth.get() > 0) {
                        try {
                            Class<?>[] pTypes = m.getParameterTypes();
                            int modIdx = findParameterIndex(pTypes, "androidx.compose.ui.Modifier");
                            if (modIdx >= 0) {
                                Object hidden = buildZeroComposeModifier(classLoader, chain.getArgs().get(modIdx));
                                if (hidden != null) {
                                    Object[] newArgs = chain.getArgs().toArray();
                                    boolean wasNull = (newArgs[modIdx] == null);
                                    newArgs[modIdx] = hidden;
                                    if (wasNull) clearComposeDefaultBit(pTypes, newArgs, modIdx);
                                    return chain.proceed(newArgs);
                                }
                            }
                        } catch (Throwable ignored) {}
                    }
                    return chain.proceed();
                });
            }
        } catch (Throwable ignored) {}
    }

    private static void attachOrUpdateBatteryOnRoot(
            View root,
            String holderTag,
            boolean isHome,
            SharedPreferences prefs
    ) {
        if (root == null) return;
        trackedStatusBarRoots.add(root);
        Context ctx = root.getContext();
        Resources res = ctx.getResources();

        IosBatteryHolder holder = root.findViewWithTag(holderTag);
        if (holder == null) {
            holder = new IosBatteryHolder(ctx, holderTag, isHome);
            trackedBatteryHolders.add(holder);
        }

        String composeHostIdName = isHome ? "status_bar_end_side_content" : "system_icons_container";
        int composeHostId = res.getIdentifier(composeHostIdName, "id", SYSTEMUI_PKG);
        ViewGroup composeHost = composeHostId != 0 ? root.findViewById(composeHostId) : null;
        View directComposeChild = findDirectComposeChild(composeHost);

        if (composeHost != null && directComposeChild != null) {
            placeHolderAlongsideCompose(composeHost, directComposeChild, holder);
        } else {
            int sysIconsId = res.getIdentifier("system_icons", "id", SYSTEMUI_PKG);
            ViewGroup sysIcons = sysIconsId != 0 ? root.findViewById(sysIconsId) : null;
            if (sysIcons != null && holder.getParent() != sysIcons) {
                removeFromParent(holder);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );
                lp.gravity = Gravity.CENTER_VERTICAL;
                lp.setMarginStart(Math.round(4f * res.getDisplayMetrics().density));
                sysIcons.addView(holder, lp);
            }
            IosBatteryHolder finalHolder = holder;
            root.post(() -> {
                ViewGroup ch = composeHostId != 0 ? root.findViewById(composeHostId) : null;
                View cc = findDirectComposeChild(ch);
                if (ch != null && cc != null) {
                    placeHolderAlongsideCompose(ch, cc, finalHolder);
                }
                updateStockBatteryVisibility(root, isActive(prefs));
            });
        }

        updateStockBatteryVisibility(root, isActive(prefs));
        holder.refresh(prefs);
    }

    private static void placeHolderAlongsideCompose(
            ViewGroup composeHost,
            View composeChild,
            IosBatteryHolder holder
    ) {
        float density = composeHost.getResources().getDisplayMetrics().density;
        int gapPx = Math.round(3.5f * density);

        if (composeHost instanceof LinearLayout) {
            int composeIdx = composeHost.indexOfChild(composeChild);
            if (holder.getParent() != composeHost || composeHost.indexOfChild(holder) != composeIdx + 1) {
                removeFromParent(holder);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );
                lp.gravity = Gravity.CENTER_VERTICAL;
                lp.setMarginStart(gapPx);
                composeHost.addView(holder, Math.min(composeHost.getChildCount(), composeIdx + 1), lp);
            }
            return;
        }

        if (composeHost instanceof FrameLayout) {
            if (holder.getParent() != composeHost) {
                removeFromParent(holder);
                FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        Gravity.END | Gravity.CENTER_VERTICAL
                );
                composeHost.addView(holder, lp);
            }
            View.OnLayoutChangeListener old = composeMarginListeners.remove(holder);
            if (old != null) holder.removeOnLayoutChangeListener(old);
            View.OnLayoutChangeListener listener = (v, l, t, r, b, ol, ot, or, ob) -> {
                if (composeChild.getLayoutParams() instanceof ViewGroup.MarginLayoutParams mlp) {
                    int needed = (v.getVisibility() == View.VISIBLE) ? (v.getWidth() + gapPx) : 0;
                    if (mlp.getMarginEnd() != needed) {
                        mlp.setMarginEnd(needed);
                        composeChild.setLayoutParams(mlp);
                    }
                }
            };
            composeMarginListeners.put(holder, listener);
            holder.addOnLayoutChangeListener(listener);
        }
    }

    private static View findDirectComposeChild(ViewGroup group) {
        if (group == null) return null;
        for (int i = group.getChildCount() - 1; i >= 0; i--) {
            View child = group.getChildAt(i);
            if (child != null && "ComposeView".equals(child.getClass().getSimpleName())) {
                return child;
            }
        }
        return null;
    }

    private static void updateStockBatteryVisibility(View root, boolean hideStock) {
        try {
            Resources res = root.getResources();
            int vis = hideStock ? View.GONE : View.VISIBLE;

            int batId = res.getIdentifier("battery", "id", SYSTEMUI_PKG);
            if (batId != 0) {
                View bat = root.findViewById(batId);
                if (bat != null) bat.setVisibility(vis);
            }

            int batCompId = res.getIdentifier("battery_composable_view", "id", SYSTEMUI_PKG);
            if (batCompId != 0) {
                View batComp = root.findViewById(batCompId);
                if (batComp != null) batComp.setVisibility(vis);
            }

            int sysIconsId = res.getIdentifier("system_icons", "id", SYSTEMUI_PKG);
            ViewGroup sysIcons = sysIconsId != 0 ? root.findViewById(sysIconsId) : null;
            if (sysIcons != null) {
                for (int i = sysIcons.getChildCount() - 1; i >= 0; i--) {
                    View c = sysIcons.getChildAt(i);
                    if (c != null && "ComposeView".equals(c.getClass().getSimpleName())) {
                        c.setVisibility(vis);
                        break;
                    }
                }
            }
        } catch (Throwable ignored) {}
    }

    private static void ensureBatteryReceiverRegistered(Context context) {
        if (batteryReceiverRegistered || context == null) return;
        synchronized (StatusBarHook.class) {
            if (batteryReceiverRegistered) return;
            try {
                Context appCtx = context.getApplicationContext();
                if (appCtx == null) appCtx = context;

                PowerManager pm = (PowerManager) appCtx.getSystemService(Context.POWER_SERVICE);
                if (pm != null) {
                    batteryPowerSave = pm.isPowerSaveMode();
                }

                IntentFilter filter = new IntentFilter();
                filter.addAction(Intent.ACTION_BATTERY_CHANGED);
                filter.addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED);

                Context finalAppCtx = appCtx;
                BroadcastReceiver receiver = new BroadcastReceiver() {
                    @Override
                    public void onReceive(Context ctx, Intent intent) {
                        if (intent == null) return;
                        String act = intent.getAction();
                        if (Intent.ACTION_BATTERY_CHANGED.equals(act)) {
                            readBatteryIntent(intent);
                        } else if (PowerManager.ACTION_POWER_SAVE_MODE_CHANGED.equals(act)) {
                            PowerManager p = (PowerManager) finalAppCtx.getSystemService(Context.POWER_SERVICE);
                            if (p != null) batteryPowerSave = p.isPowerSaveMode();
                        }
                        MAIN_HANDLER.post(StatusBarHook::notifyBatteryStateChanged);
                    }
                };
                Intent sticky = appCtx.registerReceiver(receiver, filter);
                if (sticky != null) {
                    readBatteryIntent(sticky);
                }
                batteryReceiverRegistered = true;
            } catch (Throwable ignored) {}
        }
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
        MAIN_HANDLER.post(() -> refreshBatteryHolders(prefs));
    }

    private static void notifyBatteryStateChanged() {
        synchronized (trackedBatteryHolders) {
            for (IosBatteryHolder holder : trackedBatteryHolders) {
                if (holder != null) {
                    holder.updateBatteryValues();
                }
            }
        }
    }

    private static void refreshBatteryHolders(SharedPreferences prefs) {
        synchronized (trackedBatteryHolders) {
            for (IosBatteryHolder holder : trackedBatteryHolders) {
                if (holder != null) {
                    holder.refresh(prefs);
                }
            }
        }
    }

    private static void updateHomeBatteryTintFromDarkEvent(ClassLoader cl, Object tintAreas, int fallbackTint) {
        homeStatusBarTint = fallbackTint;
        synchronized (trackedBatteryHolders) {
            for (IosBatteryHolder holder : trackedBatteryHolders) {
                if (holder != null && holder.isHome) {
                    int resolved = computeDarkDispatcherTint(cl, tintAreas, holder, fallbackTint);
                    holder.setTintColor(resolved);
                }
            }
        }
    }

    private static int computeDarkDispatcherTint(ClassLoader cl, Object areas, View target, int fallbackTint) {
        try {
            if (darkDispatcherGetTintMethod == null) {
                Class<?> disp = Class.forName(DARK_ICON_DISPATCHER_CLASS, false, cl);
                for (Method m : disp.getDeclaredMethods()) {
                    if ("getTint".equals(m.getName()) && m.getParameterCount() == 3) {
                        m.setAccessible(true);
                        darkDispatcherGetTintMethod = m;
                        break;
                    }
                }
            }
            if (darkDispatcherGetTintMethod != null && areas != null) {
                Object r = darkDispatcherGetTintMethod.invoke(null, areas, target, fallbackTint);
                if (r instanceof Integer tint) return tint;
            }
        } catch (Throwable ignored) {}
        return fallbackTint;
    }

    private static void syncKeyguardBatteryTint(View kgRoot) {
        if (kgRoot == null) return;
        int resolvedTint = Color.WHITE;
        try {
            Resources res = kgRoot.getResources();
            int carrierId = res.getIdentifier("keyguard_carrier_text", "id", SYSTEMUI_PKG);
            if (carrierId != 0 && kgRoot.findViewById(carrierId) instanceof TextView tv) {
                resolvedTint = tv.getCurrentTextColor();
            }
        } catch (Throwable ignored) {}

        synchronized (trackedBatteryHolders) {
            for (IosBatteryHolder holder : trackedBatteryHolders) {
                if (holder != null && !holder.isHome) {
                    holder.setTintColor(resolvedTint);
                }
            }
        }
    }

    private static final class IosBatteryHolder extends LinearLayout {
        final boolean isHome;
        private final TextView percentText;
        private final ImageView iconView;
        private final IosStatusBarIcons.IosBatteryDrawable drawable;
        private String lastEra = "ios26";
        private String lastPercentMode = "inside";
        private int currentTint;

        IosBatteryHolder(Context context, String tag, boolean isHome) {
            super(context);
            this.isHome = isHome;
            this.currentTint = isHome ? homeStatusBarTint : Color.WHITE;
            setTag(tag);
            setOrientation(HORIZONTAL);
            setGravity(Gravity.CENTER_VERTICAL);

            float density = context.getResources().getDisplayMetrics().density;

            percentText = new TextView(context);
            percentText.setSingleLine(true);
            percentText.setIncludeFontPadding(false);
            percentText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
            percentText.setTypeface(Typeface.create(Typeface.SANS_SERIF, 600, false));
            percentText.setLetterSpacing(-0.02f);
            percentText.setTextColor(currentTint);
            LayoutParams textLp = new LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            textLp.gravity = Gravity.CENTER_VERTICAL;
            textLp.setMarginEnd(Math.round(3.5f * density));
            addView(percentText, textLp);

            drawable = new IosStatusBarIcons.IosBatteryDrawable(density);
            iconView = new ImageView(context);
            iconView.setScaleType(ImageView.ScaleType.FIT_CENTER);
            iconView.setImageDrawable(drawable);
            LayoutParams iconLp = new LayoutParams(
                    drawable.getIntrinsicWidth(),
                    drawable.getIntrinsicHeight()
            );
            iconLp.gravity = Gravity.CENTER_VERTICAL;
            addView(iconView, iconLp);
        }

        void refresh(SharedPreferences prefs) {
            boolean active = isActive(prefs);
            setVisibility(active ? View.VISIBLE : View.GONE);
            if (!active) return;

            lastEra = currentEra(prefs);
            lastPercentMode = currentBatteryPercentMode(prefs);
            updateBatteryValues();
        }

        void updateBatteryValues() {
            boolean beside = "beside".equals(lastPercentMode);
            percentText.setVisibility(beside ? View.VISIBLE : View.GONE);
            if (beside) {
                percentText.setText(batteryLevel + "%");
                percentText.setTextColor(currentTint);
            }

            drawable.updateState(
                    lastEra,
                    lastPercentMode,
                    batteryLevel,
                    batteryCharging,
                    batteryPowerSave,
                    currentTint
            );

            ViewGroup.LayoutParams lp = iconView.getLayoutParams();
            int targetW = drawable.getIntrinsicWidth();
            int targetH = drawable.getIntrinsicHeight();
            if (lp != null && (lp.width != targetW || lp.height != targetH)) {
                lp.width = targetW;
                lp.height = targetH;
                iconView.setLayoutParams(lp);
            }
        }

        void setTintColor(int tint) {
            if (this.currentTint != tint) {
                this.currentTint = tint;
                percentText.setTextColor(tint);
                drawable.setTintColor(tint);
            }
        }
    }

    private static Canvas extractNativeCanvasFromDrawScope(ClassLoader cl, Object drawScope) {
        if (drawScope == null) return null;
        try {
            Object drawContext = drawScope.getClass().getMethod("getDrawContext").invoke(drawScope);
            if (drawContext == null) return null;
            Object composeCanvas = drawContext.getClass().getMethod("getCanvas").invoke(drawContext);
            if (composeCanvas == null) return null;

            if (androidCanvasGetterMethod == null && androidCanvasInternalField == null) {
                try {
                    Class<?> acKt = Class.forName("androidx.compose.ui.graphics.AndroidCanvas_androidKt", false, cl);
                    for (Method m : acKt.getDeclaredMethods()) {
                        if ("getNativeCanvas".equals(m.getName()) && m.getParameterCount() == 1) {
                            m.setAccessible(true);
                            androidCanvasGetterMethod = m;
                            break;
                        }
                    }
                } catch (Throwable ignored) {}
                if (androidCanvasGetterMethod == null) {
                    Field f = findFieldRecursive(composeCanvas.getClass(), "internalCanvas");
                    if (f != null) androidCanvasInternalField = f;
                }
            }

            if (androidCanvasGetterMethod != null) {
                Object nc = androidCanvasGetterMethod.invoke(null, composeCanvas);
                if (nc instanceof Canvas c) return c;
            }
            if (androidCanvasInternalField != null) {
                Object nc = androidCanvasInternalField.get(composeCanvas);
                if (nc instanceof Canvas c) return c;
            }
        } catch (Throwable ignored) {}
        return null;
    }

    private static float[] extractSizeFromDrawScope(Object drawScope, Canvas fallbackCanvas) {
        try {
            Object drawContext = drawScope.getClass().getMethod("getDrawContext").invoke(drawScope);
            if (drawContext != null) {
                for (Method m : drawContext.getClass().getMethods()) {
                    if (m.getName().startsWith("getSize") && m.getParameterCount() == 0
                            && m.getReturnType() == long.class) {
                        Object packedObj = m.invoke(drawContext);
                        if (packedObj instanceof Long packed) {
                            float w = Float.intBitsToFloat((int) (packed >>> 32));
                            float h = Float.intBitsToFloat((int) (long) packed);
                            if (w > 0f && h > 0f) return new float[]{w, h};
                        }
                    }
                }
            }
        } catch (Throwable ignored) {}
        android.graphics.Rect clip = fallbackCanvas.getClipBounds();
        return new float[]{Math.max(1f, clip.width()), Math.max(1f, clip.height())};
    }

    private static float extractDensityFromDrawScope(Object drawScope) {
        try {
            Object d = drawScope.getClass().getMethod("getDensity").invoke(drawScope);
            if (d instanceof Float f && f > 0f) return f;
        } catch (Throwable ignored) {}
        try {
            return Resources.getSystem().getDisplayMetrics().density;
        } catch (Throwable ignored) {
            return 2.75f;
        }
    }

    private static int composeColorLongToArgb(ClassLoader cl, long composeColor) {
        try {
            if (colorKtToArgbMethod == null) {
                Class<?> colorKt = Class.forName("androidx.compose.ui.graphics.ColorKt", false, cl);
                for (Method m : colorKt.getDeclaredMethods()) {
                    if (m.getName().startsWith("toArgb")
                            && m.getParameterCount() == 1
                            && m.getParameterTypes()[0] == long.class) {
                        m.setAccessible(true);
                        colorKtToArgbMethod = m;
                        break;
                    }
                }
            }
            if (colorKtToArgbMethod != null) {
                Object res = colorKtToArgbMethod.invoke(null, composeColor);
                if (res instanceof Integer argb) return argb;
            }
        } catch (Throwable ignored) {}
        if ((composeColor & 63L) == 0L) {
            return (int) (composeColor >>> 32);
        }
        return homeStatusBarTint;
    }

    private static Object buildZeroComposeModifier(ClassLoader cl, Object originalModifier) {
        try {
            if (!composeModifierResolved) {
                composeModifierResolved = true;
                Class<?> modClass = Class.forName("androidx.compose.ui.Modifier", false, cl);
                Class<?> compClass = Class.forName("androidx.compose.ui.Modifier$Companion", false, cl);
                Field inst = compClass.getDeclaredField("$$INSTANCE");
                inst.setAccessible(true);
                composeModifierCompanion = inst.get(null);
                composeModifierThenMethod = modClass.getMethod("then", modClass);

                Class<?> sizeKt = Class.forName("androidx.compose.foundation.layout.SizeKt", false, cl);
                for (Method m : sizeKt.getDeclaredMethods()) {
                    if (m.getName().startsWith("size-")
                            && m.getParameterCount() == 2
                            && m.getParameterTypes()[0] == modClass
                            && m.getParameterTypes()[1] == float.class) {
                        m.setAccessible(true);
                        composeSizeZeroMethod = m;
                        break;
                    }
                }
                try {
                    Class<?> clipKt = Class.forName("androidx.compose.ui.draw.ClipKt", false, cl);
                    composeClipMethod = clipKt.getDeclaredMethod("clipToBounds", modClass);
                    composeClipMethod.setAccessible(true);
                } catch (Throwable ignored) {}
                try {
                    Class<?> alphaKt = Class.forName("androidx.compose.ui.draw.AlphaKt", false, cl);
                    composeAlphaMethod = alphaKt.getDeclaredMethod("alpha", modClass, float.class);
                    composeAlphaMethod.setAccessible(true);
                } catch (Throwable ignored) {}
            }

            if (composeModifierCompanion == null || composeSizeZeroMethod == null) {
                return null;
            }
            Object mod = composeSizeZeroMethod.invoke(null, composeModifierCompanion, 0f);
            if (composeClipMethod != null && mod != null) {
                mod = composeClipMethod.invoke(null, mod);
            }
            if (composeAlphaMethod != null && mod != null) {
                mod = composeAlphaMethod.invoke(null, mod, 0f);
            }
            if (originalModifier != null && composeModifierThenMethod != null && mod != null) {
                mod = composeModifierThenMethod.invoke(mod, originalModifier);
            }
            return mod;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static int findParameterIndex(Class<?>[] paramTypes, String targetClassName) {
        for (int i = 0; i < paramTypes.length; i++) {
            if (targetClassName.equals(paramTypes[i].getName())) return i;
        }
        return -1;
    }

    private static int findNthBooleanIndex(Class<?>[] paramTypes, int n) {
        int seen = 0;
        for (int i = 0; i < paramTypes.length; i++) {
            if (paramTypes[i] == boolean.class || paramTypes[i] == Boolean.class) {
                if (seen == n) return i;
                seen++;
            }
        }
        return -1;
    }

    private static void clearComposeDefaultBit(Class<?>[] paramTypes, Object[] args, int paramIndex) {
        int composerIdx = -1;
        for (int i = 0; i < paramTypes.length; i++) {
            if ("androidx.compose.runtime.Composer".equals(paramTypes[i].getName())) {
                composerIdx = i;
                break;
            }
        }
        if (composerIdx < 0) return;
        int changedSlots = (composerIdx == 0) ? 1 : ((composerIdx + 9) / 10);
        int defaultSlot = composerIdx + 1 + changedSlots + (paramIndex / 32);
        if (defaultSlot < args.length && args[defaultSlot] instanceof Integer mask) {
            args[defaultSlot] = mask & ~(1 << (paramIndex % 32));
        }
    }

    private static Context extractContextField(Object obj) {
        if (obj == null) return null;
        Field f = findFieldRecursive(obj.getClass(), "context");
        if (f == null) f = findFieldRecursive(obj.getClass(), "mContext");
        if (f != null) {
            try {
                Object c = f.get(obj);
                if (c instanceof Context ctx) return ctx;
            } catch (Throwable ignored) {}
        }
        return null;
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
