package io.github.cq61tech.transios.hook;

import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.DrawableWrapper;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.view.ViewParent;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import io.github.cq61tech.transios.data.TransiOSPrefs;
import io.github.libxposed.api.XposedModule;

public final class LiquidGlassNotifHook {
    private static final String TAG = "TransiOS-LiquidGlass";
    private static final String NBV_CLASS = "com.android.systemui.statusbar.notification.row.NotificationBackgroundView";
    private static final String ENR_CLASS = "com.android.systemui.statusbar.notification.row.ExpandableNotificationRow";

    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    private static final int DARK_SHADE_SURFACE = 0x5E141418;
    private static final int DARK_HEADSUP_SURFACE = 0x7618181F;
    private static final int LIGHT_FROST_SURFACE = 0xA8F2F2F7;

    private static final int FALLBACK_DARK_SURFACE = 0xB818181E;
    private static final int FALLBACK_LIGHT_SURFACE = 0xC8F2F2F7;

    private static volatile XposedModule xposedModule;
    private static volatile SharedPreferences activePrefs;

    @SuppressWarnings("FieldCanBeLocal")
    private static SharedPreferences.OnSharedPreferenceChangeListener prefListener;

    private static final Map<View, BlurHolder> trackedViews =
            Collections.synchronizedMap(new WeakHashMap<>());

    private static volatile boolean fieldsResolved = false;
    private static volatile Field[] drawableFields = new Field[0];
    private static volatile Field cornerRadiiField;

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
        final LiquidGlassProxyDrawable proxyDrawable = new LiquidGlassProxyDrawable();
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
        final Rect clipBounds = new Rect();
        final RectF cardRect = new RectF();
        final RectF strokeRect = new RectF();
        final Path cardPath = new Path();
        final Path rimPath = new Path();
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

    private static final class LiquidGlassProxyDrawable extends Drawable {
        View targetView;
        BlurHolder holder;
        Drawable origDrawable;
        SharedPreferences prefs;
        boolean drawnThisPass;
        int proxyAlpha = 255;

        void beginPass(View view, BlurHolder h, Drawable orig, SharedPreferences sp) {
            this.targetView = view;
            this.holder = h;
            this.origDrawable = orig;
            this.prefs = sp;
            this.drawnThisPass = false;
            this.proxyAlpha = orig != null ? orig.getAlpha() : 255;
        }

        void endPass() {
            this.targetView = null;
            this.holder = null;
            this.origDrawable = null;
            this.prefs = null;
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            drawnThisPass = true;
            View v = targetView;
            BlurHolder h = holder;
            Drawable orig = origDrawable;
            SharedPreferences sp = prefs;
            if (v == null || h == null || orig == null || sp == null) return;
            boolean handled = drawLiquidGlassInBounds(v, canvas, getBounds(), orig, proxyAlpha, h, sp);
            if (!handled) {
                releaseBlur(h);
                orig.setBounds(getBounds());
                orig.draw(canvas);
            }
        }

        @Override
        public void setAlpha(int alpha) {
            this.proxyAlpha = alpha;
        }

        @Override
        public int getAlpha() {
            return proxyAlpha;
        }

        @Override
        public void setColorFilter(@Nullable ColorFilter colorFilter) {}

        @Override
        @SuppressWarnings("deprecation")
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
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
                if (!(self instanceof View view)) {
                    return chain.proceed();
                }
                Field bgField = findActiveDrawableField(view);
                if (bgField == null) {
                    return chain.proceed();
                }
                Drawable orig;
                try {
                    Object raw = bgField.get(view);
                    if (!(raw instanceof Drawable d) || d instanceof LiquidGlassProxyDrawable) {
                        return chain.proceed();
                    }
                    orig = d;
                } catch (Throwable ignored) {
                    return chain.proceed();
                }

                BlurHolder holder = getOrCreateHolder(view);
                LiquidGlassProxyDrawable proxy = holder.proxyDrawable;
                proxy.beginPass(view, holder, orig, sp);
                try {
                    bgField.set(view, proxy);
                    return chain.proceed();
                } finally {
                    try {
                        bgField.set(view, orig);
                    } catch (Throwable ignored) {}
                    if (!proxy.drawnThisPass) {
                        releaseBlur(holder);
                    }
                    proxy.endPass();
                }
            });

            module.log(Log.INFO, TAG, "Hooked NotificationBackgroundView#onDraw (drawableFields=" + drawableFields.length + ")");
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

        List<Field> found = new ArrayList<>();
        Field preferred = findField(nbvClass, "mBackground");
        if (preferred != null && Drawable.class.isAssignableFrom(preferred.getType())) {
            found.add(preferred);
        }
        for (Field f : nbvClass.getDeclaredFields()) {
            if (Modifier.isStatic(f.getModifiers())) continue;
            if (Drawable.class.isAssignableFrom(f.getType())) {
                f.setAccessible(true);
                if (!found.contains(f)) {
                    found.add(f);
                }
            }
        }
        drawableFields = found.toArray(new Field[0]);

        cornerRadiiField = findField(nbvClass, "mCornerRadii");
        if (cornerRadiiField == null) {
            for (Field f : nbvClass.getDeclaredFields()) {
                if (!Modifier.isStatic(f.getModifiers()) && f.getType() == float[].class) {
                    f.setAccessible(true);
                    cornerRadiiField = f;
                    break;
                }
            }
        }
    }

    @Nullable
    private static Field findActiveDrawableField(View view) {
        for (Field f : drawableFields) {
            try {
                Object val = f.get(view);
                if (val instanceof Drawable && !(val instanceof LiquidGlassProxyDrawable)) {
                    return f;
                }
            } catch (Throwable ignored) {}
        }
        return null;
    }

    private static BlurHolder getOrCreateHolder(View view) {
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
        return holder;
    }

    private static boolean drawLiquidGlassInBounds(
            View view,
            Canvas canvas,
            Rect bounds,
            Drawable orig,
            int proxyAlpha,
            BlurHolder holder,
            SharedPreferences prefs
    ) {
        try {
            if (bounds == null || bounds.width() <= 2 || bounds.height() <= 2) {
                releaseBlur(holder);
                return true;
            }

            if (isSaturatedColorizedDrawable(orig)) {
                return false;
            }

            int effectiveAlpha = Math.max(0, Math.min(255, Math.min(orig.getAlpha(), proxyAlpha)));
            float viewAlpha = view.getAlpha();
            if (effectiveAlpha <= 2 || viewAlpha <= 0.02f) {
                releaseBlur(holder);
                return true;
            }

            int visL = bounds.left;
            int visT = bounds.top;
            int visR = bounds.right;
            int visB = bounds.bottom;
            if (canvas.getClipBounds(holder.clipBounds)) {
                visL = Math.max(bounds.left, holder.clipBounds.left);
                visT = Math.max(bounds.top, holder.clipBounds.top);
                visR = Math.min(bounds.right, holder.clipBounds.right);
                visB = Math.min(bounds.bottom, holder.clipBounds.bottom);
            }
            int visW = visR - visL;
            int visH = visB - visT;
            if (visW <= 2 || visH <= 2) {
                releaseBlur(holder);
                return true;
            }

            float density = view.getResources().getDisplayMetrics().density;
            float[] radii = holder.tmpRadii;
            boolean gotRadii = extractCornerRadii(orig, radii);
            if (!gotRadii && cornerRadiiField != null) {
                try {
                    Object raw = cornerRadiiField.get(view);
                    if (raw instanceof float[] src && src.length >= 8) {
                        System.arraycopy(src, 0, radii, 0, 8);
                        for (float v : radii) {
                            if (v > 0.5f && v < 300f) {
                                gotRadii = true;
                                break;
                            }
                        }
                    }
                } catch (Throwable ignored) {}
            }
            if (!gotRadii) {
                Arrays.fill(radii, 22f * density);
            }

            float maxR = Math.min(bounds.width(), bounds.height()) / 2f;
            for (int i = 0; i < 8; i++) {
                if (Float.isNaN(radii[i]) || Float.isInfinite(radii[i]) || radii[i] < 0f) {
                    radii[i] = 0f;
                } else if (radii[i] > maxR) {
                    radii[i] = maxR;
                }
            }

            float alphaFactor = Math.max(0f, Math.min(1f, effectiveAlpha / 255f));
            float surfaceScale = Math.max(0.45f, Math.min(1.5f,
                    prefs.getInt(TransiOSPrefs.KEY_LG_SURFACE_OPACITY, 100) / 100f));

            boolean isNight = (view.getResources().getConfiguration().uiMode
                    & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
            boolean headsUp = isPinnedHeadsUpRow(view);

            int blurDp = prefs.getInt(TransiOSPrefs.KEY_LG_BLUR_DP, 34);
            int effectiveBlurPx = Math.round((headsUp ? Math.max(12f, blurDp * 0.48f) : blurDp) * density);
            int baseSurface = isNight
                    ? (headsUp ? DARK_HEADSUP_SURFACE : DARK_SHADE_SURFACE)
                    : LIGHT_FROST_SURFACE;
            int glassSurface = scaleColorAlpha(baseSurface, alphaFactor * surfaceScale);

            holder.cardRect.set(bounds.left, bounds.top, bounds.right, bounds.bottom);
            holder.cardPath.reset();
            holder.cardPath.addRoundRect(holder.cardRect, radii, Path.Direction.CW);

            boolean allowRealBlur = canvas.isHardwareAccelerated()
                    && visH >= Math.round(14f * density)
                    && viewAlpha >= 0.08f;

            Drawable blur = null;
            if (allowRealBlur) {
                float maxVisR = Math.min(visW, visH) / 2f;
                boolean topClipped = visT > bounds.top + 2;
                boolean botClipped = visB < bounds.bottom - 2;
                float tl = topClipped ? 0f : Math.min(radii[0], maxVisR);
                float tr = topClipped ? 0f : Math.min(radii[2], maxVisR);
                float br = botClipped ? 0f : Math.min(radii[4], maxVisR);
                float bl = botClipped ? 0f : Math.min(radii[6], maxVisR);

                blur = obtainOrUpdateBlurDrawable(
                        view,
                        holder,
                        effectiveBlurPx,
                        glassSurface,
                        effectiveAlpha,
                        tl, tr, bl, br
                );
            } else {
                releaseBlur(holder);
            }

            if (blur != null) {
                if (holder.lastL != visL || holder.lastT != visT
                        || holder.lastR != visR || holder.lastB != visB) {
                    holder.lastL = visL;
                    holder.lastT = visT;
                    holder.lastR = visR;
                    holder.lastB = visB;
                    blur.setBounds(visL, visT, visR, visB);
                }
                blur.draw(canvas);
            } else {
                int fallbackFill = scaleColorAlpha(
                        isNight ? FALLBACK_DARK_SURFACE : FALLBACK_LIGHT_SURFACE,
                        alphaFactor * surfaceScale
                );
                holder.fillPaint.setColor(fallbackFill);
                canvas.drawPath(holder.cardPath, holder.fillPaint);
            }

            if (view.isPressed()) {
                holder.fillPaint.setColor(isNight ? 0x1EFFFFFF : 0x16000000);
                canvas.drawPath(holder.cardPath, holder.fillPaint);
            }

            float rimStrength = (prefs.getInt(TransiOSPrefs.KEY_LG_RIM_STRENGTH, 85) / 100f) * alphaFactor;
            if (rimStrength > 0.02f && visH >= Math.round(8f * density)) {
                drawEvolutionLiquidRim(canvas, holder, density, rimStrength);
            }
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static boolean extractCornerRadii(@Nullable Drawable d, float[] out) {
        if (d == null) return false;
        try {
            if (d instanceof GradientDrawable gd) {
                float[] r = gd.getCornerRadii();
                if (r != null && r.length >= 8) {
                    System.arraycopy(r, 0, out, 0, 8);
                    return true;
                }
                float cr = gd.getCornerRadius();
                if (cr > 0.1f) {
                    Arrays.fill(out, cr);
                    return true;
                }
                return false;
            }
            if (d instanceof LayerDrawable ld) {
                int count = ld.getNumberOfLayers();
                for (int i = 0; i < count; i++) {
                    if (extractCornerRadii(ld.getDrawable(i), out)) {
                        return true;
                    }
                }
                return false;
            }
            if (d instanceof DrawableWrapper dw) {
                return extractCornerRadii(dw.getDrawable(), out);
            }
        } catch (Throwable ignored) {}
        return false;
    }

    private static boolean isSaturatedColorizedDrawable(@Nullable Drawable d) {
        if (d == null) return false;
        try {
            if (d instanceof GradientDrawable gd) {
                ColorStateList csl = gd.getColor();
                if (csl != null) {
                    int color = csl.getDefaultColor();
                    if (Color.alpha(color) > 120) {
                        float[] hsv = new float[3];
                        Color.colorToHSV(color, hsv);
                        if (hsv[1] > 0.38f && hsv[2] > 0.25f) {
                            return true;
                        }
                    }
                }
                return false;
            }
            if (d instanceof LayerDrawable ld) {
                int count = ld.getNumberOfLayers();
                for (int i = 0; i < count; i++) {
                    if (isSaturatedColorizedDrawable(ld.getDrawable(i))) {
                        return true;
                    }
                }
                return false;
            }
            if (d instanceof DrawableWrapper dw) {
                return isSaturatedColorizedDrawable(dw.getDrawable());
            }
        } catch (Throwable ignored) {}
        return false;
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
        float glowW = 5.0f * density;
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
        h.rimPath.reset();
        h.rimPath.addRoundRect(h.strokeRect, h.insetRadii, Path.Direction.CW);
        h.darkEdgePaint.setStrokeWidth(darkHair);
        h.darkEdgePaint.setColor(Color.argb(Math.round(78f * strength), 0, 0, 0));
        canvas.drawPath(h.rimPath, h.darkEdgePaint);

        float rimW = 1.0f * density;
        float rimInset = darkHair + rimW / 2f;
        h.strokeRect.set(r);
        h.strokeRect.inset(rimInset, rimInset);
        if (!h.strokeRect.isEmpty()) {
            insetRadii(h.tmpRadii, h.insetRadii, rimInset);
            h.rimPath.reset();
            h.rimPath.addRoundRect(h.strokeRect, h.insetRadii, Path.Direction.CW);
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
            canvas.drawPath(h.rimPath, h.rimPaint);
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
            float tl,
            float tr,
            float bl,
            float br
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
                try {
                    Method isPinnedM = pv.getClass().getMethod("isPinned");
                    Object r = isPinnedM.invoke(pv);
                    if (r instanceof Boolean b) return b;
                } catch (Throwable ignored) {}
                Field pinnedF = findField(pv.getClass(), "mIsPinned");
                if (pinnedF != null) {
                    try {
                        return pinnedF.getBoolean(pv);
                    } catch (Throwable ignored) {}
                }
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
}
