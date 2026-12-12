package io.github.cq61tech.transios.hook;

import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.view.ViewParent;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

import io.github.cq61tech.transios.data.TransiOSPrefs;
import io.github.libxposed.api.XposedModule;

public final class LiquidGlassNotifHook {
    private static final String TAG = "TransiOS-LiquidGlass";
    private static final String NBV_CLASS = "com.android.systemui.statusbar.notification.row.NotificationBackgroundView";
    private static final String ENR_CLASS = "com.android.systemui.statusbar.notification.row.ExpandableNotificationRow";

    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    private static final int DARK_SHADE_SURFACE = 0x64141418;
    private static final int DARK_HEADSUP_SURFACE = 0x7A18181F;
    private static final int LIGHT_FROST_SURFACE = 0xB0F2F2F7;

    private static final int FALLBACK_DARK_SURFACE = 0xBA18181E;
    private static final int FALLBACK_LIGHT_SURFACE = 0xCCF2F2F7;

    private static volatile XposedModule xposedModule;
    private static volatile SharedPreferences activePrefs;

    @SuppressWarnings("FieldCanBeLocal")
    private static SharedPreferences.OnSharedPreferenceChangeListener prefListener;

    private static final Map<View, BlurHolder> trackedViews =
            Collections.synchronizedMap(new WeakHashMap<>());

    private static volatile boolean fieldsResolved = false;
    private static volatile Field cornerRadiiField;
    private static volatile Field clipTopField;
    private static volatile Field clipBottomField;
    private static volatile Field actualHeightField;
    private static volatile Field actualWidthField;
    private static volatile Field bottomIsRoundedField;
    private static volatile Field bottomClipsField;
    private static volatile Field expandAnimField;
    private static volatile Field tintColorField;
    private static volatile Field normalColorField;
    private static volatile Field drawableAlphaField;

    private static volatile Method getViewRootImplMethod;
    private static volatile Method createBlurDrawableMethod;
    private static volatile Method blurSetRadiusMethod;
    private static volatile Method blurSetCornersMethod;
    private static volatile Method blurSetColorMethod;
    private static volatile Method blurSetAlphaMethod;
    private static volatile boolean blurApiResolved = false;

    private static final class BlurHolder {
        Object boundViewRoot;
        Drawable blurDrawable;
        boolean listenerAttached;
        int lastBlurPx = -1;
        int lastSurfaceColor = 0;
        int lastAlpha = -1;
        float lastTL = -1f;
        float lastTR = -1f;
        float lastBL = -1f;
        float lastBR = -1f;
        int lastL = -1;
        int lastT = -1;
        int lastR = -1;
        int lastB = -1;
        final float[] tmpRadii = new float[8];
        final float[] insetRadii = new float[8];
        final RectF cardRect = new RectF();
        final RectF strokeRect = new RectF();
        final Path cardPath = new Path();
        final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint darkEdgePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        BlurHolder() {
            fillPaint.setStyle(Paint.Style.FILL);
            glowPaint.setStyle(Paint.Style.STROKE);
            darkEdgePaint.setStyle(Paint.Style.STROKE);
            rimPaint.setStyle(Paint.Style.STROKE);
        }

        void resetCachedBlur() {
            lastBlurPx = -1;
            lastSurfaceColor = 0;
            lastAlpha = -1;
            lastTL = -1f;
            lastTR = -1f;
            lastBL = -1f;
            lastBR = -1f;
            lastL = -1;
            lastT = -1;
            lastR = -1;
            lastB = -1;
        }
    }

    private LiquidGlassNotifHook() {}

    public static void install(XposedModule module, ClassLoader classLoader, SharedPreferences prefs) {
        xposedModule = module;
        activePrefs = prefs;

        prefListener = (sp, key) -> MAIN_HANDLER.post(() -> {
            try {
                activePrefs = sp;
                boolean enabled = isActive(sp);
                synchronized (trackedViews) {
                    for (Map.Entry<View, BlurHolder> entry : trackedViews.entrySet()) {
                        View v = entry.getKey();
                        BlurHolder h = entry.getValue();
                        if (!enabled && h != null) {
                            releaseBlur(h);
                        }
                        if (v != null) {
                            v.invalidate();
                        }
                    }
                }
            } catch (Throwable ignored) {}
        });
        try {
            prefs.registerOnSharedPreferenceChangeListener(prefListener);
        } catch (Throwable ignored) {}

        try {
            Class<?> nbvClass = Class.forName(NBV_CLASS, false, classLoader);
            resolveNbvFields(nbvClass);
            Method onDraw = nbvClass.getDeclaredMethod("onDraw", Canvas.class);
            module.hook(onDraw).intercept(chain -> {
                SharedPreferences sp = activePrefs;
                if (!isActive(sp)) {
                    return chain.proceed();
                }
                Object self = chain.getThisObject();
                Object[] args = chain.getArgs().toArray();
                if (self instanceof View view && args.length == 1 && args[0] instanceof Canvas canvas) {
                    if (drawLiquidGlassCard(view, canvas, sp)) {
                        return null;
                    }
                }
                return chain.proceed();
            });
            module.log(Log.INFO, TAG, "Hooked NotificationBackgroundView#onDraw for Liquid Glass");
        } catch (Throwable t) {
            module.log(Log.WARN, TAG, "NotificationBackgroundView hook skipped: " + t.getMessage());
        }
    }

    private static boolean isActive(SharedPreferences prefs) {
        return prefs != null
                && prefs.getBoolean(TransiOSPrefs.KEY_MASTER_ENABLED, true)
                && prefs.getBoolean(TransiOSPrefs.KEY_LG_NOTIF_ENABLED, true);
    }

    private static void resolveNbvFields(Class<?> nbvClass) {
        if (fieldsResolved) return;
        fieldsResolved = true;
        cornerRadiiField = findField(nbvClass, "mCornerRadii");
        if (cornerRadiiField == null) {
            for (Field f : nbvClass.getDeclaredFields()) {
                if (f.getType() == float[].class) {
                    f.setAccessible(true);
                    cornerRadiiField = f;
                    break;
                }
            }
        }
        clipTopField = findField(nbvClass, "mClipTopAmount");
        clipBottomField = findField(nbvClass, "mClipBottomAmount");
        actualHeightField = findField(nbvClass, "mActualHeight");
        actualWidthField = findField(nbvClass, "mActualWidth");
        bottomIsRoundedField = findField(nbvClass, "mBottomIsRounded");
        bottomClipsField = findField(nbvClass, "mBottomAmountClips");
        expandAnimField = findField(nbvClass, "mExpandAnimationRunning");
        tintColorField = findField(nbvClass, "mTintColor");
        normalColorField = findField(nbvClass, "mNormalColor");
        drawableAlphaField = findField(nbvClass, "mDrawableAlpha");
    }

    private static boolean drawLiquidGlassCard(View view, Canvas canvas, SharedPreferences prefs) {
        try {
            int viewW = view.getWidth();
            int viewH = view.getHeight();
            int actualH = getIntField(actualHeightField, view, viewH);
            if (actualH <= 0) actualH = viewH;
            int actualW = getIntField(actualWidthField, view, viewW);
            if (actualW <= 0) actualW = viewW;

            int clipTop = Math.max(0, getIntField(clipTopField, view, 0));
            int clipBottom = Math.max(0, getIntField(clipBottomField, view, 0));
            boolean expandRunning = getBoolField(expandAnimField, view, false);
            if (clipTop + clipBottom >= actualH && !expandRunning) {
                return true;
            }

            boolean bottomRounded = getBoolField(bottomIsRoundedField, view, true);
            boolean bottomClips = getBoolField(bottomClipsField, view, true);
            int top = 0;
            int bottom = actualH;
            if (bottomRounded && bottomClips && !expandRunning) {
                bottom -= clipBottom;
            }

            boolean isRtl = view.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;
            int left = isRtl ? (viewW - actualW) : 0;
            int right = isRtl ? viewW : actualW;
            if (expandRunning) {
                left = Math.round((viewW - actualW) / 2f);
                right = left + actualW;
            }

            int visibleTop = expandRunning ? top : Math.max(top, clipTop);
            int visibleBottom = expandRunning ? bottom : Math.min(bottom, actualH - clipBottom);
            if (right <= left || visibleBottom <= visibleTop) {
                return true;
            }

            int tintColor = getIntField(tintColorField, view, 0);
            int normalColor = getIntField(normalColorField, view, 0);
            if (tintColor != 0 && normalColor != 0 && tintColor != normalColor) {
                return false;
            }

            BlurHolder holder;
            synchronized (trackedViews) {
                holder = trackedViews.get(view);
                if (holder == null) {
                    holder = new BlurHolder();
                    trackedViews.put(view, holder);
                }
            }
            if (!holder.listenerAttached) {
                holder.listenerAttached = true;
                BlurHolder ref = holder;
                view.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                    @Override
                    public void onViewAttachedToWindow(View v) {}

                    @Override
                    public void onViewDetachedFromWindow(View v) {
                        releaseBlur(ref);
                    }
                });
            }

            float density = view.getResources().getDisplayMetrics().density;
            float defaultR = 22f * density;
            float[] radii = holder.tmpRadii;
            boolean gotRadii = false;
            if (cornerRadiiField != null && cornerRadiiField.get(view) instanceof float[] src && src.length >= 8) {
                System.arraycopy(src, 0, radii, 0, 8);
                for (float v : radii) {
                    if (v > 0.5f) {
                        gotRadii = true;
                        break;
                    }
                }
            }
            if (!gotRadii) {
                Arrays.fill(radii, defaultR);
            }

            int drawAlpha = getIntField(drawableAlphaField, view, 255);
            if (drawAlpha <= 2) {
                releaseBlur(holder);
                return true;
            }
            float alphaFactor = Math.max(0f, Math.min(1f, drawAlpha / 255f));

            boolean isNight = (view.getResources().getConfiguration().uiMode
                    & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
            boolean headsUp = isPinnedHeadsUpRow(view);

            int blurDp = prefs.getInt(TransiOSPrefs.KEY_LG_BLUR_DP, 34);
            int effectiveBlurPx = Math.round((headsUp ? Math.max(12f, blurDp * 0.48f) : blurDp) * density);
            int glassSurface = isNight
                    ? (headsUp ? DARK_HEADSUP_SURFACE : DARK_SHADE_SURFACE)
                    : LIGHT_FROST_SURFACE;
            glassSurface = scaleColorAlpha(glassSurface, alphaFactor);

            int save = canvas.save();
            if (!expandRunning) {
                canvas.clipRect(0, clipTop, viewW, actualH - clipBottom);
            }

            holder.cardRect.set(left, top, right, bottom);
            holder.cardPath.reset();
            holder.cardPath.addRoundRect(holder.cardRect, radii, Path.Direction.CW);

            Drawable blur = canvas.isHardwareAccelerated()
                    ? obtainOrUpdateBlurDrawable(
                    view,
                    holder,
                    effectiveBlurPx,
                    glassSurface,
                    drawAlpha,
                    radii
            )
                    : null;

            if (blur != null) {
                if (holder.lastL != left || holder.lastT != visibleTop
                        || holder.lastR != right || holder.lastB != visibleBottom) {
                    holder.lastL = left;
                    holder.lastT = visibleTop;
                    holder.lastR = right;
                    holder.lastB = visibleBottom;
                    blur.setBounds(left, visibleTop, right, visibleBottom);
                }
                blur.draw(canvas);
            } else {
                int fallbackFill = scaleColorAlpha(
                        isNight ? FALLBACK_DARK_SURFACE : FALLBACK_LIGHT_SURFACE,
                        alphaFactor
                );
                holder.fillPaint.setColor(fallbackFill);
                canvas.drawPath(holder.cardPath, holder.fillPaint);
            }

            if (view.isPressed()) {
                holder.fillPaint.setColor(isNight ? 0x1EFFFFFF : 0x16000000);
                canvas.drawPath(holder.cardPath, holder.fillPaint);
            }

            float rimStrength = (prefs.getInt(TransiOSPrefs.KEY_LG_RIM_STRENGTH, 85) / 100f) * alphaFactor;
            if (rimStrength > 0.02f) {
                drawEvolutionLiquidRim(canvas, holder, density, rimStrength);
            }

            canvas.restoreToCount(save);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static void drawEvolutionLiquidRim(
            Canvas canvas,
            BlurHolder h,
            float density,
            float strength
    ) {
        RectF r = h.cardRect;
        if (r.width() <= 2f || r.height() <= 2f) return;

        int glowSave = canvas.save();
        canvas.clipPath(h.cardPath);
        float glowW = 5.5f * density;
        h.glowPaint.setStrokeWidth(glowW);
        h.glowPaint.setShader(new LinearGradient(
                r.left,
                r.top,
                r.right,
                r.bottom,
                new int[]{
                        whiteAlpha(0.14f * strength),
                        whiteAlpha(0.02f * strength),
                        0x00FFFFFF,
                        whiteAlpha(0.02f * strength),
                        whiteAlpha(0.09f * strength)
                },
                new float[]{0f, 0.25f, 0.5f, 0.75f, 1f},
                Shader.TileMode.CLAMP
        ));
        canvas.drawPath(h.cardPath, h.glowPaint);
        h.glowPaint.setShader(null);
        canvas.restoreToCount(glowSave);

        float darkHair = 0.75f * density;
        h.strokeRect.set(r);
        h.strokeRect.inset(darkHair / 2f, darkHair / 2f);
        insetRadii(h.tmpRadii, h.insetRadii, darkHair / 2f);
        Path outerPath = new Path();
        outerPath.addRoundRect(h.strokeRect, h.insetRadii, Path.Direction.CW);
        h.darkEdgePaint.setStrokeWidth(darkHair);
        h.darkEdgePaint.setColor(Color.argb(Math.round(78f * strength), 0, 0, 0));
        canvas.drawPath(outerPath, h.darkEdgePaint);

        float rimW = 1.0f * density;
        float rimInset = darkHair + rimW / 2f;
        h.strokeRect.set(r);
        h.strokeRect.inset(rimInset, rimInset);
        if (!h.strokeRect.isEmpty()) {
            insetRadii(h.tmpRadii, h.insetRadii, rimInset);
            Path rimPath = new Path();
            rimPath.addRoundRect(h.strokeRect, h.insetRadii, Path.Direction.CW);
            h.rimPaint.setStrokeWidth(rimW);
            h.rimPaint.setShader(new LinearGradient(
                    r.left,
                    r.top,
                    r.right,
                    r.bottom,
                    new int[]{
                            whiteAlpha(0.76f * strength),
                            whiteAlpha(0.11f * strength),
                            whiteAlpha(0.03f * strength),
                            whiteAlpha(0.08f * strength),
                            whiteAlpha(0.38f * strength)
                    },
                    new float[]{0f, 0.18f, 0.50f, 0.82f, 1f},
                    Shader.TileMode.CLAMP
            ));
            canvas.drawPath(rimPath, h.rimPaint);
            h.rimPaint.setShader(null);
        }
    }

    private static void insetRadii(float[] src, float[] dst, float inset) {
        for (int i = 0; i < 8; i++) {
            dst[i] = Math.max(0f, src[i] - inset);
        }
    }

    private static int whiteAlpha(float a) {
        int alpha = Math.max(0, Math.min(255, Math.round(a * 255f)));
        return (alpha << 24) | 0x00FFFFFF;
    }

    private static int scaleColorAlpha(int color, float factor) {
        int a = Math.max(0, Math.min(255, Math.round(Color.alpha(color) * factor)));
        return (color & 0x00FFFFFF) | (a << 24);
    }

    private static Drawable obtainOrUpdateBlurDrawable(
            View view,
            BlurHolder holder,
            int blurRadiusPx,
            int surfaceColor,
            int alpha,
            float[] radii
    ) {
        if (!view.isAttachedToWindow()) {
            releaseBlur(holder);
            return null;
        }
        try {
            resolveBlurMethods();
            if (getViewRootImplMethod == null) return null;
            Object vri = getViewRootImplMethod.invoke(view);
            if (vri == null) {
                releaseBlur(holder);
                return null;
            }
            if (createBlurDrawableMethod == null) {
                createBlurDrawableMethod = vri.getClass().getDeclaredMethod("createBackgroundBlurDrawable");
                createBlurDrawableMethod.setAccessible(true);
            }
            if (holder.blurDrawable == null || holder.boundViewRoot != vri) {
                releaseBlur(holder);
                Object created = createBlurDrawableMethod.invoke(vri);
                if (!(created instanceof Drawable d)) return null;
                holder.blurDrawable = d;
                holder.boundViewRoot = vri;
                holder.resetCachedBlur();
                resolveBlurDrawableSetters(d.getClass());
                d.setVisible(true, false);
            }

            Drawable bbd = holder.blurDrawable;
            if (blurSetRadiusMethod != null && holder.lastBlurPx != blurRadiusPx) {
                holder.lastBlurPx = blurRadiusPx;
                blurSetRadiusMethod.invoke(bbd, blurRadiusPx);
            }
            float tl = radii[0];
            float tr = radii[2];
            float bl = radii[6];
            float br = radii[4];
            if (blurSetCornersMethod != null
                    && (holder.lastTL != tl || holder.lastTR != tr || holder.lastBL != bl || holder.lastBR != br)) {
                holder.lastTL = tl;
                holder.lastTR = tr;
                holder.lastBL = bl;
                holder.lastBR = br;
                blurSetCornersMethod.invoke(bbd, tl, tr, bl, br);
            }
            if (blurSetColorMethod != null && holder.lastSurfaceColor != surfaceColor) {
                holder.lastSurfaceColor = surfaceColor;
                blurSetColorMethod.invoke(bbd, surfaceColor);
            }
            if (holder.lastAlpha != alpha) {
                holder.lastAlpha = alpha;
                if (blurSetAlphaMethod != null) {
                    blurSetAlphaMethod.invoke(bbd, alpha);
                } else {
                    bbd.setAlpha(alpha);
                }
            }
            return bbd;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static void resolveBlurMethods() {
        if (blurApiResolved) return;
        blurApiResolved = true;
        try {
            getViewRootImplMethod = View.class.getMethod("getViewRootImpl");
            getViewRootImplMethod.setAccessible(true);
        } catch (Throwable ignored) {}
    }

    private static void resolveBlurDrawableSetters(Class<?> bbdClass) {
        if (blurSetRadiusMethod != null) return;
        try {
            blurSetRadiusMethod = bbdClass.getMethod("setBlurRadius", int.class);
            blurSetCornersMethod = bbdClass.getMethod(
                    "setCornerRadius",
                    float.class,
                    float.class,
                    float.class,
                    float.class
            );
            blurSetColorMethod = bbdClass.getMethod("setColor", int.class);
            blurSetAlphaMethod = bbdClass.getMethod("setAlpha", int.class);
        } catch (Throwable ignored) {}
    }

    private static void releaseBlur(BlurHolder holder) {
        if (holder == null) return;
        holder.resetCachedBlur();
        if (holder.blurDrawable == null) return;
        try {
            Drawable d = holder.blurDrawable;
            if (blurSetRadiusMethod != null) {
                blurSetRadiusMethod.invoke(d, 0);
            }
            d.setAlpha(0);
            d.setVisible(false, false);
        } catch (Throwable ignored) {}
        holder.blurDrawable = null;
        holder.boundViewRoot = null;
    }

    private static boolean isPinnedHeadsUpRow(View nbv) {
        ViewParent p = nbv.getParent();
        while (p instanceof View pv) {
            if (ENR_CLASS.equals(pv.getClass().getName())) {
                Field pinnedF = findField(pv.getClass(), "mIsPinned");
                if (pinnedF != null) {
                    return getBoolField(pinnedF, pv, false);
                }
                try {
                    Method isPinnedM = pv.getClass().getMethod("isPinned");
                    Object r = isPinnedM.invoke(pv);
                    if (r instanceof Boolean b) return b;
                } catch (Throwable ignored) {}
                break;
            }
            p = pv.getParent();
        }
        return false;
    }

    private static Field findField(Class<?> cls, String name) {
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

    private static int getIntField(Field f, Object target, int fallback) {
        if (f == null) return fallback;
        try {
            return f.getInt(target);
        } catch (Throwable ignored) {
            return fallback;
        }
    }

    private static boolean getBoolField(Field f, Object target, boolean fallback) {
        if (f == null) return fallback;
        try {
            return f.getBoolean(target);
        } catch (Throwable ignored) {
            return fallback;
        }
    }
}
