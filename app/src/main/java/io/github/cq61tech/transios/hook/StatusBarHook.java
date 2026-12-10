package io.github.cq61tech.transios.hook;

import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.Log;
import android.util.TypedValue;
import android.view.DisplayCutout;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.lang.reflect.Method;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import io.github.cq61tech.transios.data.TransiOSPrefs;
import io.github.libxposed.api.XposedInterface;
import io.github.libxposed.api.XposedModule;

public final class StatusBarHook {
    private static final String TAG = "TransiOS-StatusBar";
    private static final String CLOCK_CLASS = "com.android.systemui.statusbar.policy.Clock";
    private static final String STATUS_BAR_VIEW_CLASS = "com.android.systemui.statusbar.phone.PhoneStatusBarView";

    private StatusBarHook() {}

    public static void install(XposedModule module, ClassLoader classLoader, SharedPreferences prefs) {
        hookClock(module, classLoader, prefs);
        hookStatusBarContainer(module, classLoader, prefs);
    }

    private static void hookClock(XposedModule module, ClassLoader classLoader, SharedPreferences prefs) {
        try {
            Class<?> clockClass = Class.forName(CLOCK_CLASS, false, classLoader);
            for (Method method : clockClass.getDeclaredMethods()) {
                if (!"updateClock".equals(method.getName())) continue;
                try {
                    module.deoptimize(method);
                } catch (Throwable ignored) {}

                module.hook(method).intercept(chain -> {
                    Object result = chain.proceed();
                    try {
                        if (!prefs.getBoolean(TransiOSPrefs.KEY_MASTER_ENABLED, true)) return result;
                        if (!prefs.getBoolean(TransiOSPrefs.KEY_SB_ENABLED, true)) return result;

                        Object target = chain.getThisObject();
                        if (target instanceof TextView tv) {
                            applyClockStyle(tv, prefs);
                        }
                    } catch (Throwable t) {
                        module.log(Log.WARN, TAG, "Clock styling error: " + t.getMessage());
                    }
                    return result;
                });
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
                    if (!prefs.getBoolean(TransiOSPrefs.KEY_MASTER_ENABLED, true)) return result;
                    if (!prefs.getBoolean(TransiOSPrefs.KEY_SB_ENABLED, true)) return result;

                    Object target = chain.getThisObject();
                    if (target instanceof View view) {
                        applyBarInsets(view, prefs);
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
        String era = prefs.getString(TransiOSPrefs.KEY_SB_ERA, "ios26");
        String clockPos = prefs.getString(TransiOSPrefs.KEY_SB_CLOCK_POS, "left");
        int cutoutMarginPx = Math.round(prefs.getInt(TransiOSPrefs.KEY_SB_CUTOUT_MARGIN, 8) * density);

        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        Typeface tf = bold
                ? Typeface.create(Typeface.SANS_SERIF, 600, false)
                : Typeface.create(Typeface.SANS_SERIF, 400, false);
        tv.setTypeface(tf);
        tv.setLetterSpacing(-0.02f);

        if ("ipados".equals(era)) {
            String pattern = showSeconds ? "HH:mm:ss  EEE, MMM d" : "HH:mm  EEE, MMM d";
            tv.setText(new SimpleDateFormat(pattern, Locale.getDefault()).format(new Date()));
        } else if (showSeconds) {
            tv.setText(new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new Date()));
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
        } else {
            if (tv.getBackground() instanceof GradientDrawable) {
                tv.setBackground(null);
                tv.setPaddingRelative(0, 0, 0, 0);
            }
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
}
