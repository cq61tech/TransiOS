package io.github.cq61tech.transios.hook;

import android.annotation.SuppressLint;
import android.app.ActivityOptions;
import android.app.PendingIntent;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Region;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.media.session.MediaController;
import android.media.session.PlaybackState;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.Choreographer;
import android.view.GestureDetector;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewTreeObserver;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Locale;

import io.github.cq61tech.transios.data.TransiOSPrefs;

@SuppressLint("ViewConstructor")
public final class DynamicIslandOverlayView extends View implements Choreographer.FrameCallback {

    public static final int EVENT_NONE = 0;
    public static final int EVENT_CHARGING = 1;
    public static final int EVENT_LOW_BATTERY = 2;
    public static final int EVENT_RINGER_SILENT = 3;
    public static final int EVENT_RINGER_VIBRATE = 4;
    public static final int EVENT_RINGER_NORMAL = 5;
    public static final int EVENT_DND_ON = 6;
    public static final int EVENT_DND_OFF = 7;
    public static final int EVENT_BLUETOOTH = 8;

    private static final int MODE_HIDDEN = 0;
    private static final int MODE_IDLE = 1;
    private static final int MODE_COMPACT_MEDIA = 2;
    private static final int MODE_COMPACT_NOTIF = 3;
    private static final int MODE_SYSTEM_EVENT = 4;
    private static final int MODE_EXPANDED_MEDIA = 5;
    private static final int MODE_EXPANDED_NOTIF = 6;
    private static final int MODE_EXPANDED_RECORD = 7;

    public interface OnExpandedStateListener {
        void onExpandedChanged(boolean expanded);
    }

    public static final class NotificationPayload {
        public String key;
        public String packageName;
        public String appLabel;
        public String title;
        public String text;
        public Bitmap avatar;
        public Drawable smallIcon;
        public PendingIntent contentIntent;
        public String action1Title;
        public PendingIntent action1Intent;
        public String action2Title;
        public PendingIntent action2Intent;
        public boolean isCall;
        public long postedAtElapsed;
    }

    public static final class MediaPayload {
        public String packageName;
        public String title;
        public String artist;
        public Bitmap artwork;
        public int accentColor = 0xFF32D74B;
        public boolean playing;
        public long durationMs;
        public long positionMs;
        public long positionUpdateElapsedMs;
        public float playbackSpeed = 1f;
        public PendingIntent sessionActivity;
        public MediaController controller;
    }

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final float density;
    private final float scaledDensity;
    private final GestureDetector gestureDetector;
    private final OnExpandedStateListener expandedListener;

    private final Paint capsulePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint accentPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint artPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final TextPaint titlePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final TextPaint subPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final TextPaint monoPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);

    private final Typeface semiboldTf = Typeface.create(Typeface.SANS_SERIF, 600, false);
    private final Typeface boldTf = Typeface.create(Typeface.SANS_SERIF, 700, false);
    private final Typeface regularTf = Typeface.create(Typeface.SANS_SERIF, 400, false);

    private final RectF mainRect = new RectF();
    private final RectF detachedRect = new RectF();
    private final RectF artRect = new RectF();
    private final RectF prevBtnRect = new RectF();
    private final RectF playBtnRect = new RectF();
    private final RectF nextBtnRect = new RectF();
    private final RectF action1Rect = new RectF();
    private final RectF action2Rect = new RectF();
    private final RectF headerHitRect = new RectF();
    private final Rect touchRegionBounds = new Rect();
    private final Rect detachedTouchBounds = new Rect();
    private final Matrix shaderMatrix = new Matrix();

    private SharedPreferences prefs;

    private boolean isLandscape = false;
    private boolean expanded = false;
    private int expandedTargetMode = MODE_IDLE;

    private boolean recordingActive = false;
    private boolean demoRecordingActive = false;
    private long recordingStartElapsed = 0L;
    private boolean cameraActive = false;
    private boolean micActive = false;

    private MediaPayload currentMedia;
    private NotificationPayload currentNotif;

    private int systemEventType = EVENT_NONE;
    private String systemEventTitle = "";
    private String systemEventValue = "";
    private int systemEventBatteryLevel = 85;
    private long systemEventExpiresElapsed = 0L;

    private float animW;
    private float animH;
    private float animCorner;
    private float animScale = 1f;
    private float animAlpha = 1f;
    private float animDetachedScale = 0f;

    private float velW = 0f;
    private float velH = 0f;
    private float velCorner = 0f;
    private float velScale = 0f;
    private float velDetached = 0f;

    private float targetW;
    private float targetH;
    private float targetCorner;
    private float targetScale = 1f;
    private float targetAlpha = 1f;
    private float targetDetachedScale = 0f;

    private boolean frameScheduled = false;
    private long lastFrameNanos = 0L;
    private float touchDownX;
    private float touchDownY;

    private Object internalInsetsListenerProxy;

    private final Runnable autoCollapseRunnable = () -> {
        long now = SystemClock.elapsedRealtime();
        if (systemEventType != EVENT_NONE && now >= systemEventExpiresElapsed) {
            systemEventType = EVENT_NONE;
        }
        if (currentNotif != null && !currentNotif.isCall && !expanded
                && now - currentNotif.postedAtElapsed >= 4700L) {
            currentNotif = null;
        }
        recomputeTargets();
    };

    public DynamicIslandOverlayView(
            Context context,
            SharedPreferences prefs,
            OnExpandedStateListener expandedListener
    ) {
        super(context);
        this.prefs = prefs;
        this.expandedListener = expandedListener;
        this.density = context.getResources().getDisplayMetrics().density;
        this.scaledDensity = context.getResources().getDisplayMetrics().scaledDensity;
        this.isLandscape = context.getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;

        capsulePaint.setStyle(Paint.Style.FILL);
        capsulePaint.setColor(Color.BLACK);

        rimPaint.setStyle(Paint.Style.STROKE);

        animW = dp(prefs.getInt(TransiOSPrefs.KEY_DI_WIDTH, 122));
        animH = dp(prefs.getInt(TransiOSPrefs.KEY_DI_HEIGHT, 35));
        animCorner = animH / 2f;
        targetW = animW;
        targetH = animH;
        targetCorner = animCorner;

        gestureDetector = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDown(@NonNull MotionEvent e) {
                return isPointInsideInteractiveArea(e.getX(), e.getY());
            }

            @Override
            public boolean onSingleTapUp(@NonNull MotionEvent e) {
                handleTap(e.getX(), e.getY());
                return true;
            }

            @Override
            public void onLongPress(@NonNull MotionEvent e) {
                if (isPointInsideInteractiveArea(e.getX(), e.getY())) {
                    handleLongPress(e.getX(), e.getY());
                }
            }

            @Override
            public boolean onFling(
                    @Nullable MotionEvent e1,
                    @NonNull MotionEvent e2,
                    float velocityX,
                    float velocityY
            ) {
                if (e1 == null) return false;
                float dx = e2.getX() - e1.getX();
                float dy = e2.getY() - e1.getY();
                if (Math.abs(dx) > dp(28) || dy < -dp(22)) {
                    dismissOrCollapseCurrent();
                    return true;
                }
                return false;
            }
        });

        recomputeTargets();
    }

    private float dp(float v) {
        return v * density;
    }

    private float sp(float v) {
        return v * scaledDensity;
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        try {
            attachTouchableRegionListener();
            scheduleFrame();
        } catch (Throwable ignored) {}
    }

    @Override
    protected void onDetachedFromWindow() {
        try {
            detachTouchableRegionListener();
            unscheduleFrame();
            mainHandler.removeCallbacks(autoCollapseRunnable);
        } catch (Throwable ignored) {}
        super.onDetachedFromWindow();
    }

    @Override
    protected void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        try {
            boolean nextLandscape = newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE;
            if (nextLandscape != isLandscape) {
                isLandscape = nextLandscape;
                if (isLandscape && expanded) {
                    setExpandedInternal(false, MODE_IDLE);
                }
                recomputeTargets();
            }
        } catch (Throwable ignored) {}
    }

    private void attachTouchableRegionListener() {
        if (internalInsetsListenerProxy != null) return;
        try {
            Class<?> listenerCls = Class.forName("android.view.ViewTreeObserver$OnComputeInternalInsetsListener");
            Field regionConstField = Class.forName("android.view.ViewTreeObserver$InternalInsetsInfo")
                    .getDeclaredField("TOUCHABLE_INSETS_REGION");
            regionConstField.setAccessible(true);
            int regionMode = regionConstField.getInt(null);
            Method setTouchableInsets = Class.forName("android.view.ViewTreeObserver$InternalInsetsInfo")
                    .getDeclaredMethod("setTouchableInsets", int.class);
            setTouchableInsets.setAccessible(true);
            Field touchableRegionField = Class.forName("android.view.ViewTreeObserver$InternalInsetsInfo")
                    .getDeclaredField("touchableRegion");
            touchableRegionField.setAccessible(true);

            InvocationHandler handler = (proxy, method, args) -> {
                String mName = method.getName();
                if ("equals".equals(mName)) {
                    return args != null && args.length == 1 && proxy == args[0];
                }
                if ("hashCode".equals(mName)) {
                    return System.identityHashCode(proxy);
                }
                if ("toString".equals(mName)) {
                    return "TransiOSDynamicIslandInsetsListener";
                }
                try {
                    if ("onComputeInternalInsets".equals(mName) && args != null && args.length == 1) {
                        Object info = args[0];
                        setTouchableInsets.invoke(info, regionMode);
                        Region region = (Region) touchableRegionField.get(info);
                        if (region != null) {
                            populateTouchableRegion(region);
                        }
                    }
                } catch (Throwable ignored) {}
                Class<?> rt = method.getReturnType();
                if (rt == boolean.class) return false;
                if (rt == int.class) return 0;
                if (rt == long.class) return 0L;
                if (rt == float.class) return 0f;
                if (rt == double.class) return 0.0;
                return null;
            };
            internalInsetsListenerProxy = Proxy.newProxyInstance(
                    listenerCls.getClassLoader(),
                    new Class<?>[]{listenerCls},
                    handler
            );
            Method addMethod = ViewTreeObserver.class.getDeclaredMethod("addOnComputeInternalInsetsListener", listenerCls);
            addMethod.setAccessible(true);
            addMethod.invoke(getViewTreeObserver(), internalInsetsListenerProxy);
        } catch (Throwable ignored) {
            internalInsetsListenerProxy = null;
        }
    }

    private void detachTouchableRegionListener() {
        if (internalInsetsListenerProxy == null) return;
        try {
            Class<?> listenerCls = Class.forName("android.view.ViewTreeObserver$OnComputeInternalInsetsListener");
            Method removeMethod = ViewTreeObserver.class.getDeclaredMethod("removeOnComputeInternalInsetsListener", listenerCls);
            removeMethod.setAccessible(true);
            removeMethod.invoke(getViewTreeObserver(), internalInsetsListenerProxy);
        } catch (Throwable ignored) {}
        internalInsetsListenerProxy = null;
    }

    private void populateTouchableRegion(Region region) {
        region.setEmpty();
        if (animAlpha <= 0.04f && animDetachedScale <= 0.04f) {
            return;
        }
        updateGeometryRects();
        if (animAlpha > 0.04f && animScale > 0.05f) {
            int pad = Math.round(dp(3));
            touchRegionBounds.set(
                    Math.max(0, Math.round(mainRect.left) - pad),
                    Math.max(0, Math.round(mainRect.top) - pad),
                    Math.round(mainRect.right) + pad,
                    Math.round(mainRect.bottom) + pad
            );
            region.op(touchRegionBounds, Region.Op.UNION);
        }
        if (animDetachedScale > 0.08f && !detachedRect.isEmpty()) {
            int pad = Math.round(dp(4));
            detachedTouchBounds.set(
                    Math.round(detachedRect.left) - pad,
                    Math.round(detachedRect.top) - pad,
                    Math.round(detachedRect.right) + pad,
                    Math.round(detachedRect.bottom) + pad
            );
            region.op(detachedTouchBounds, Region.Op.UNION);
        }
    }

    public void updatePreferences(SharedPreferences prefs) {
        this.prefs = prefs;
        recomputeTargets();
    }

    public void setScreenRecordingState(boolean active, long startElapsedMs) {
        if (this.recordingActive != active) {
            this.recordingActive = active;
            if (active) {
                this.recordingStartElapsed = startElapsedMs > 0L ? startElapsedMs : SystemClock.elapsedRealtime();
            } else if (expanded && expandedTargetMode == MODE_EXPANDED_RECORD) {
                setExpandedInternal(false, MODE_IDLE);
            }
            recomputeTargets();
        }
    }

    public void setPrivacyIndicators(boolean cam, boolean mic) {
        if (this.cameraActive != cam || this.micActive != mic) {
            this.cameraActive = cam;
            this.micActive = mic;
            invalidate();
        }
    }

    public void setMediaState(@Nullable MediaPayload payload) {
        this.currentMedia = payload;
        if ((payload == null || !isMediaAllowed()) && expanded && expandedTargetMode == MODE_EXPANDED_MEDIA) {
            setExpandedInternal(false, MODE_IDLE);
        }
        recomputeTargets();
    }

    public void postNotification(@NonNull NotificationPayload notif) {
        if (!isNotificationsAllowed()) return;
        this.currentNotif = notif;
        this.currentNotif.postedAtElapsed = SystemClock.elapsedRealtime();
        velW += dp(90);
        recomputeTargets();
        mainHandler.removeCallbacks(autoCollapseRunnable);
        if (!notif.isCall) {
            mainHandler.postDelayed(autoCollapseRunnable, 4800L);
        }
    }

    public void removeNotification(String key) {
        if (currentNotif != null && key != null && key.equals(currentNotif.key)) {
            currentNotif = null;
            if (expanded && expandedTargetMode == MODE_EXPANDED_NOTIF) {
                setExpandedInternal(false, MODE_IDLE);
            }
            recomputeTargets();
        }
    }

    public void triggerSystemEvent(int type, String title, String value, int batteryLevel) {
        if (!isSystemEventsAllowed()) return;
        this.systemEventType = type;
        this.systemEventTitle = title != null ? title : "";
        this.systemEventValue = value != null ? value : "";
        this.systemEventBatteryLevel = batteryLevel;
        this.systemEventExpiresElapsed = SystemClock.elapsedRealtime() + 3200L;
        velW += dp(110);
        recomputeTargets();
        mainHandler.removeCallbacks(autoCollapseRunnable);
        mainHandler.postDelayed(autoCollapseRunnable, 3300L);
    }

    public void triggerPreviewDemo(String demoTitle, String demoSub) {
        demoRecordingActive = true;
        if (!recordingActive) {
            recordingStartElapsed = SystemClock.elapsedRealtime();
        }
        this.systemEventType = EVENT_CHARGING;
        this.systemEventTitle = demoTitle;
        this.systemEventValue = demoSub;
        this.systemEventBatteryLevel = 94;
        this.systemEventExpiresElapsed = SystemClock.elapsedRealtime() + 4200L;
        velW += dp(130);
        recomputeTargets();
        mainHandler.removeCallbacks(autoCollapseRunnable);
        mainHandler.postDelayed(() -> {
            demoRecordingActive = false;
            if (SystemClock.elapsedRealtime() >= systemEventExpiresElapsed) {
                systemEventType = EVENT_NONE;
            }
            recomputeTargets();
        }, 4300L);
    }

    private boolean isMasterAndIslandEnabled() {
        return prefs != null
                && prefs.getBoolean(TransiOSPrefs.KEY_MASTER_ENABLED, true)
                && prefs.getBoolean(TransiOSPrefs.KEY_DI_ENABLED, true);
    }

    private boolean isMediaAllowed() {
        return prefs != null && prefs.getBoolean(TransiOSPrefs.KEY_DI_MEDIA, true);
    }

    private boolean isNotificationsAllowed() {
        return prefs != null && prefs.getBoolean(TransiOSPrefs.KEY_DI_NOTIFICATIONS, true);
    }

    private boolean isScreenRecordAllowed() {
        return prefs != null && prefs.getBoolean(TransiOSPrefs.KEY_DI_SCREEN_RECORD, true);
    }

    private boolean isSystemEventsAllowed() {
        return prefs != null && prefs.getBoolean(TransiOSPrefs.KEY_DI_SYSTEM_EVENTS, true);
    }

    private boolean isRecordingCircleVisible() {
        return isMasterAndIslandEnabled()
                && ((recordingActive && isScreenRecordAllowed()) || demoRecordingActive);
    }

    private int resolveActiveMode() {
        if (!isMasterAndIslandEnabled()) {
            return MODE_HIDDEN;
        }
        if (expanded) {
            if (expandedTargetMode == MODE_EXPANDED_NOTIF && currentNotif != null) {
                return MODE_EXPANDED_NOTIF;
            }
            if (expandedTargetMode == MODE_EXPANDED_MEDIA && currentMedia != null) {
                return MODE_EXPANDED_MEDIA;
            }
            if (expandedTargetMode == MODE_EXPANDED_RECORD && isRecordingCircleVisible()) {
                return MODE_EXPANDED_RECORD;
            }
            expanded = false;
        }
        long now = SystemClock.elapsedRealtime();
        if (systemEventType != EVENT_NONE && now < systemEventExpiresElapsed) {
            return MODE_SYSTEM_EVENT;
        }
        if (currentNotif != null && isNotificationsAllowed()) {
            return MODE_COMPACT_NOTIF;
        }
        if (currentMedia != null && currentMedia.playing && isMediaAllowed()) {
            return MODE_COMPACT_MEDIA;
        }
        boolean alwaysOn = prefs.getBoolean(TransiOSPrefs.KEY_DI_ALWAYS_ON, true);
        if (alwaysOn && !isLandscape) {
            return MODE_IDLE;
        }
        if (isSystemEventsAllowed() && (cameraActive || micActive) && !isLandscape) {
            return MODE_IDLE;
        }
        return MODE_HIDDEN;
    }

    private void recomputeTargets() {
        int mode = resolveActiveMode();
        float idleW = dp(prefs != null ? prefs.getInt(TransiOSPrefs.KEY_DI_WIDTH, 122) : 122);
        float idleH = dp(prefs != null ? prefs.getInt(TransiOSPrefs.KEY_DI_HEIGHT, 35) : 35);
        int maxCardW = getWidth() > 0 ? Math.min(Math.round(dp(354)), getWidth() - Math.round(dp(24))) : Math.round(dp(354));

        switch (mode) {
            case MODE_HIDDEN -> {
                targetW = idleW * 0.72f;
                targetH = idleH * 0.72f;
                targetCorner = targetH / 2f;
                targetScale = 0f;
                targetAlpha = 0f;
            }
            case MODE_IDLE -> {
                boolean hasPrivacy = isSystemEventsAllowed() && (cameraActive || micActive);
                targetW = hasPrivacy ? Math.max(idleW, idleW + dp(16)) : idleW;
                targetH = idleH;
                targetCorner = targetH / 2f;
                targetScale = 1f;
                targetAlpha = 1f;
            }
            case MODE_COMPACT_MEDIA -> {
                targetW = Math.max(idleW + dp(74), dp(196));
                targetH = Math.max(idleH, dp(36));
                targetCorner = targetH / 2f;
                targetScale = 1f;
                targetAlpha = 1f;
            }
            case MODE_COMPACT_NOTIF -> {
                targetW = Math.min(maxCardW, Math.max(idleW + dp(122), dp(248)));
                targetH = Math.max(idleH + dp(3), dp(38));
                targetCorner = targetH / 2f;
                targetScale = 1f;
                targetAlpha = 1f;
            }
            case MODE_SYSTEM_EVENT -> {
                targetW = Math.min(maxCardW, Math.max(idleW + dp(104), dp(228)));
                targetH = Math.max(idleH + dp(2), dp(37));
                targetCorner = targetH / 2f;
                targetScale = 1f;
                targetAlpha = 1f;
            }
            case MODE_EXPANDED_MEDIA -> {
                targetW = maxCardW;
                targetH = dp(168);
                targetCorner = dp(38);
                targetScale = 1f;
                targetAlpha = 1f;
            }
            case MODE_EXPANDED_NOTIF -> {
                boolean hasActions = currentNotif != null
                        && (!TextUtils.isEmpty(currentNotif.action1Title) || !TextUtils.isEmpty(currentNotif.action2Title));
                targetW = maxCardW;
                targetH = dp(hasActions ? 152 : 114);
                targetCorner = dp(36);
                targetScale = 1f;
                targetAlpha = 1f;
            }
            case MODE_EXPANDED_RECORD -> {
                targetW = Math.min(maxCardW, dp(312));
                targetH = dp(90);
                targetCorner = dp(32);
                targetScale = 1f;
                targetAlpha = 1f;
            }
        }

        boolean showDetached = isRecordingCircleVisible() && mode != MODE_EXPANDED_RECORD && !expanded;
        targetDetachedScale = showDetached ? 1f : 0f;

        scheduleFrame();
    }

    private void setExpandedInternal(boolean nextExpanded, int targetMode) {
        boolean changed = (this.expanded != nextExpanded);
        this.expanded = nextExpanded;
        this.expandedTargetMode = nextExpanded ? targetMode : MODE_IDLE;
        if (changed && expandedListener != null) {
            expandedListener.onExpandedChanged(nextExpanded);
        }
        recomputeTargets();
    }

    private void scheduleFrame() {
        if (!frameScheduled && isAttachedToWindow()) {
            frameScheduled = true;
            lastFrameNanos = 0L;
            Choreographer.getInstance().postFrameCallback(this);
        } else {
            invalidate();
        }
    }

    private void unscheduleFrame() {
        if (frameScheduled) {
            frameScheduled = false;
            Choreographer.getInstance().removeFrameCallback(this);
        }
    }

    @Override
    public void doFrame(long frameTimeNanos) {
        frameScheduled = false;
        try {
            float dt = (lastFrameNanos == 0L)
                    ? (1f / 60f)
                    : Math.min(0.032f, Math.max(0.001f, (frameTimeNanos - lastFrameNanos) / 1_000_000_000f));
            lastFrameNanos = frameTimeNanos;

            float stiffness = expanded ? 340f : 390f;
            float damping = 2f * 0.76f * (float) Math.sqrt(stiffness);

            float[] wStep = stepSpring(animW, velW, targetW, stiffness, damping, dt);
            animW = Math.max(dp(18), wStep[0]);
            velW = wStep[1];

            float[] hStep = stepSpring(animH, velH, targetH, stiffness, damping, dt);
            animH = Math.max(dp(14), hStep[0]);
            velH = hStep[1];

            float[] cStep = stepSpring(animCorner, velCorner, targetCorner, stiffness, damping, dt);
            animCorner = Math.max(dp(7), cStep[0]);
            velCorner = cStep[1];

            float[] sStep = stepSpring(animScale, velScale, targetScale, 420f, 2f * 0.80f * (float) Math.sqrt(420f), dt);
            animScale = Math.max(0f, sStep[0]);
            velScale = sStep[1];

            float[] dStep = stepSpring(animDetachedScale, velDetached, targetDetachedScale, 360f, 2f * 0.68f * (float) Math.sqrt(360f), dt);
            animDetachedScale = Math.max(0f, dStep[0]);
            velDetached = dStep[1];

            animAlpha += (targetAlpha - animAlpha) * Math.min(1f, dt * 18f);
            if (Math.abs(targetAlpha - animAlpha) < 0.005f) {
                animAlpha = targetAlpha;
            }

            invalidate();

            int mode = resolveActiveMode();
            boolean springSettled = Math.abs(targetW - animW) < 0.35f && Math.abs(velW) < 2f
                    && Math.abs(targetH - animH) < 0.35f && Math.abs(velH) < 2f
                    && Math.abs(targetScale - animScale) < 0.008f && Math.abs(velScale) < 0.05f
                    && Math.abs(targetDetachedScale - animDetachedScale) < 0.008f && Math.abs(velDetached) < 0.05f
                    && Math.abs(targetAlpha - animAlpha) < 0.01f;

            boolean continuousAnim = isRecordingCircleVisible()
                    || mode == MODE_EXPANDED_RECORD
                    || ((mode == MODE_COMPACT_MEDIA || mode == MODE_EXPANDED_MEDIA)
                    && currentMedia != null && currentMedia.playing);

            if (!springSettled || continuousAnim) {
                frameScheduled = true;
                Choreographer.getInstance().postFrameCallback(this);
            } else {
                animW = targetW;
                animH = targetH;
                animCorner = targetCorner;
                animScale = targetScale;
                animDetachedScale = targetDetachedScale;
                lastFrameNanos = 0L;
            }
        } catch (Throwable ignored) {}
    }

    private static float[] stepSpring(
            float value,
            float velocity,
            float target,
            float stiffness,
            float damping,
            float dt
    ) {
        float force = (target - value) * stiffness;
        float accel = force - velocity * damping;
        float nextVel = velocity + accel * dt;
        float nextVal = value + nextVel * dt;
        return new float[]{nextVal, nextVel};
    }

    private void updateGeometryRects() {
        int viewW = getWidth() > 0 ? getWidth() : getResources().getDisplayMetrics().widthPixels;
        float offsetX = dp(prefs != null ? prefs.getInt(TransiOSPrefs.KEY_DI_OFFSET_X, 0) : 0);
        float offsetY = dp(prefs != null ? prefs.getInt(TransiOSPrefs.KEY_DI_OFFSET_Y, 6) : 6);

        float cx = (viewW / 2f) + offsetX;
        float drawW = animW * Math.max(0.4f, animScale);
        float drawH = animH * Math.max(0.4f, animScale);

        float left = cx - drawW / 2f;
        float right = cx + drawW / 2f;
        float margin = dp(10);
        if (left < margin) {
            right += (margin - left);
            left = margin;
        } else if (right > viewW - margin) {
            left -= (right - (viewW - margin));
            right = viewW - margin;
        }
        mainRect.set(left, offsetY, right, offsetY + drawH);

        if (animDetachedScale > 0.02f) {
            float idleH = dp(prefs != null ? prefs.getInt(TransiOSPrefs.KEY_DI_HEIGHT, 35) : 35);
            float baseDia = Math.min(dp(36), Math.max(dp(26), idleH));
            float dia = baseDia * animDetachedScale;
            float gap = dp(6.5f);
            float anchorRight = (animAlpha > 0.05f) ? mainRect.right : (cx + dp(61));
            float dCx = Math.min(viewW - margin - baseDia / 2f, anchorRight + gap + baseDia / 2f);
            float dCy = offsetY + (animAlpha > 0.05f ? Math.min(drawH, idleH) : idleH) / 2f;
            detachedRect.set(dCx - dia / 2f, dCy - dia / 2f, dCx + dia / 2f, dCy + dia / 2f);
        } else {
            detachedRect.setEmpty();
        }
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        try {
            if (!isMasterAndIslandEnabled()) return;

            updateGeometryRects();
            int mode = resolveActiveMode();

            if (animAlpha > 0.02f && mode != MODE_HIDDEN) {
                int save = canvas.save();
                int alphaInt = Math.max(0, Math.min(255, Math.round(animAlpha * 255f)));

                capsulePaint.setColor(Color.argb(alphaInt, 0, 0, 0));
                float r = Math.min(animCorner, Math.min(mainRect.width(), mainRect.height()) / 2f);
                canvas.drawRoundRect(mainRect, r, r, capsulePaint);

                rimPaint.setStrokeWidth(dp(expanded ? 0.95f : 0.65f));
                rimPaint.setShader(new LinearGradient(
                        mainRect.left,
                        mainRect.top,
                        mainRect.right,
                        mainRect.bottom,
                        new int[]{
                                Color.argb(Math.round(alphaInt * (expanded ? 0.30f : 0.14f)), 255, 255, 255),
                                Color.argb(Math.round(alphaInt * 0.05f), 255, 255, 255),
                                Color.argb(Math.round(alphaInt * (expanded ? 0.18f : 0.09f)), 255, 255, 255)
                        },
                        new float[]{0f, 0.5f, 1f},
                        Shader.TileMode.CLAMP
                ));
                RectF strokeRect = new RectF(mainRect);
                strokeRect.inset(dp(0.4f), dp(0.4f));
                canvas.drawRoundRect(strokeRect, r, r, rimPaint);
                rimPaint.setShader(null);

                Path clip = new Path();
                clip.addRoundRect(mainRect, r, r, Path.Direction.CW);
                canvas.clipPath(clip);

                switch (mode) {
                    case MODE_IDLE -> drawIdleContent(canvas);
                    case MODE_COMPACT_MEDIA -> drawCompactMedia(canvas);
                    case MODE_COMPACT_NOTIF -> drawCompactNotif(canvas);
                    case MODE_SYSTEM_EVENT -> drawSystemEvent(canvas);
                    case MODE_EXPANDED_MEDIA -> drawExpandedMedia(canvas);
                    case MODE_EXPANDED_NOTIF -> drawExpandedNotif(canvas);
                    case MODE_EXPANDED_RECORD -> drawExpandedRecording(canvas);
                }
                canvas.restoreToCount(save);
            }

            if (animDetachedScale > 0.03f && !detachedRect.isEmpty()) {
                drawDetachedRecordingCircle(canvas);
            }
        } catch (Throwable ignored) {}
    }

    private void drawDetachedRecordingCircle(Canvas canvas) {
        float cx = detachedRect.centerX();
        float cy = detachedRect.centerY();
        float outerR = detachedRect.width() / 2f;

        capsulePaint.setColor(Color.BLACK);
        canvas.drawCircle(cx, cy, outerR, capsulePaint);

        rimPaint.setStrokeWidth(dp(0.7f));
        rimPaint.setColor(0x24FFFFFF);
        canvas.drawCircle(cx, cy, Math.max(1f, outerR - dp(0.35f)), rimPaint);

        double phase = (SystemClock.uptimeMillis() % 1300L) / 1300.0 * Math.PI * 2.0;
        float pulse = (float) ((Math.sin(phase) + 1.0) * 0.5);

        float haloR = outerR * (0.50f + 0.18f * pulse);
        accentPaint.setStyle(Paint.Style.FILL);
        accentPaint.setColor(Color.argb(Math.round(35 + 55 * pulse), 255, 59, 48));
        canvas.drawCircle(cx, cy, haloR, accentPaint);

        float dotR = outerR * (0.31f + 0.07f * pulse);
        int dotAlpha = Math.round(85 + 170 * pulse);
        accentPaint.setColor(Color.argb(dotAlpha, 255, 59, 48));
        canvas.drawCircle(cx, cy, dotR, accentPaint);
    }

    private void drawIdleContent(Canvas canvas) {
        if (!isSystemEventsAllowed() || (!cameraActive && !micActive)) return;
        float dotR = dp(3.3f);
        float cy = mainRect.centerY();
        float rightX = mainRect.right - dp(12f);
        accentPaint.setStyle(Paint.Style.FILL);
        if (cameraActive) {
            accentPaint.setColor(0xFF30D158);
            canvas.drawCircle(rightX, cy, dotR, accentPaint);
            if (micActive) {
                accentPaint.setColor(0xFFFF9F0A);
                canvas.drawCircle(rightX - dp(9.5f), cy, dotR, accentPaint);
            }
        } else {
            accentPaint.setColor(0xFFFF9F0A);
            canvas.drawCircle(rightX, cy, dotR, accentPaint);
        }
    }

    private void drawCompactMedia(Canvas canvas) {
        if (currentMedia == null) return;
        float pad = dp(7f);
        float artSize = Math.min(dp(24f), mainRect.height() - pad * 2f);
        if (artSize <= dp(8f)) return;
        artRect.set(
                mainRect.left + pad + dp(2f),
                mainRect.centerY() - artSize / 2f,
                mainRect.left + pad + dp(2f) + artSize,
                mainRect.centerY() + artSize / 2f
        );
        drawRoundedBitmapOrFallback(canvas, currentMedia.artwork, artRect, dp(6f), currentMedia.accentColor, true);

        float waveW = dp(23f);
        float waveH = dp(15f);
        float waveLeft = mainRect.right - pad - dp(4f) - waveW;
        drawEqualizerBars(
                canvas,
                waveLeft,
                mainRect.centerY() - waveH / 2f,
                waveW,
                waveH,
                currentMedia.accentColor,
                currentMedia.playing
        );
    }

    private void drawCompactNotif(Canvas canvas) {
        if (currentNotif == null) return;
        float pad = dp(8f);
        float iconSize = Math.min(dp(24f), mainRect.height() - dp(12f));
        if (iconSize <= dp(8f)) return;

        RectF iconBox = new RectF(
                mainRect.left + pad + dp(1f),
                mainRect.centerY() - iconSize / 2f,
                mainRect.left + pad + dp(1f) + iconSize,
                mainRect.centerY() + iconSize / 2f
        );
        if (currentNotif.avatar != null) {
            drawRoundedBitmapOrFallback(canvas, currentNotif.avatar, iconBox, iconSize / 2f, 0xFF0A84FF, false);
        } else if (currentNotif.smallIcon != null) {
            accentPaint.setStyle(Paint.Style.FILL);
            accentPaint.setColor(currentNotif.isCall ? 0xFF30D158 : 0xFF0A84FF);
            canvas.drawCircle(iconBox.centerX(), iconBox.centerY(), iconSize / 2f, accentPaint);
            int in = Math.round(dp(4.5f));
            currentNotif.smallIcon.setTint(Color.WHITE);
            currentNotif.smallIcon.setBounds(
                    Math.round(iconBox.left) + in,
                    Math.round(iconBox.top) + in,
                    Math.round(iconBox.right) - in,
                    Math.round(iconBox.bottom) - in
            );
            currentNotif.smallIcon.draw(canvas);
        }

        float cutoutClear = dp(38f);
        float textLeft = Math.max(iconBox.right + dp(8f), mainRect.centerX() + cutoutClear / 2f);
        float availW = mainRect.right - dp(12f) - textLeft;
        if (availW > dp(24f)) {
            titlePaint.setTypeface(semiboldTf);
            titlePaint.setTextSize(sp(12.2f));
            titlePaint.setColor(currentNotif.isCall ? 0xFF30D158 : Color.WHITE);
            String label = !TextUtils.isEmpty(currentNotif.title) ? currentNotif.title : currentNotif.appLabel;
            CharSequence clipped = TextUtils.ellipsize(label != null ? label : "", titlePaint, availW, TextUtils.TruncateAt.END);
            Paint.FontMetrics fm = titlePaint.getFontMetrics();
            float baseY = mainRect.centerY() - (fm.ascent + fm.descent) / 2f;
            canvas.drawText(clipped, 0, clipped.length(), textLeft, baseY, titlePaint);
        }
    }

    private void drawSystemEvent(Canvas canvas) {
        float pad = dp(11f);
        float cy = mainRect.centerY();

        int badgeColor = switch (systemEventType) {
            case EVENT_CHARGING, EVENT_RINGER_NORMAL, EVENT_BLUETOOTH -> 0xFF30D158;
            case EVENT_LOW_BATTERY, EVENT_RINGER_SILENT -> 0xFFFF3B30;
            case EVENT_RINGER_VIBRATE -> 0xFFFF9F0A;
            case EVENT_DND_ON, EVENT_DND_OFF -> 0xFF5E5CE6;
            default -> 0xFF0A84FF;
        };

        if (systemEventType == EVENT_RINGER_SILENT) {
            RectF pill = new RectF(mainRect.left + pad, cy - dp(10.5f), mainRect.left + pad + dp(34f), cy + dp(10.5f));
            accentPaint.setStyle(Paint.Style.FILL);
            accentPaint.setColor(0xFFFF3B30);
            canvas.drawRoundRect(pill, dp(11f), dp(11f), accentPaint);
            drawBellGlyph(canvas, pill.centerX(), cy, dp(11f), Color.WHITE, true);
        } else if (systemEventType == EVENT_RINGER_VIBRATE || systemEventType == EVENT_RINGER_NORMAL) {
            drawBellGlyph(canvas, mainRect.left + pad + dp(10f), cy, dp(13f), badgeColor, false);
        } else if (systemEventType == EVENT_DND_ON || systemEventType == EVENT_DND_OFF) {
            IosStatusBarIcons.drawCrescentMoon(
                    canvas,
                    mainRect.left + pad,
                    cy - dp(7.5f),
                    dp(15f),
                    dp(15f),
                    badgeColor
            );
        } else if (systemEventType == EVENT_BLUETOOTH) {
            accentPaint.setStyle(Paint.Style.STROKE);
            accentPaint.setStrokeWidth(dp(2f));
            accentPaint.setColor(0xFF30D158);
            canvas.drawCircle(mainRect.left + pad + dp(9f), cy, dp(8.5f), accentPaint);
            accentPaint.setStyle(Paint.Style.FILL);
            accentPaint.setColor(Color.WHITE);
            canvas.drawCircle(mainRect.left + pad + dp(9f), cy, dp(3.5f), accentPaint);
        } else {
            titlePaint.setTypeface(semiboldTf);
            titlePaint.setTextSize(sp(12.2f));
            titlePaint.setColor(Color.WHITE);
            float maxLeftW = Math.max(dp(30f), mainRect.width() * 0.36f);
            CharSequence leftClip = TextUtils.ellipsize(systemEventTitle, titlePaint, maxLeftW, TextUtils.TruncateAt.END);
            Paint.FontMetrics fm = titlePaint.getFontMetrics();
            canvas.drawText(leftClip, 0, leftClip.length(), mainRect.left + pad + dp(2f), cy - (fm.ascent + fm.descent) / 2f, titlePaint);
        }

        titlePaint.setTypeface(semiboldTf);
        titlePaint.setTextSize(sp(12.5f));
        titlePaint.setColor(badgeColor);

        String rightText = !TextUtils.isEmpty(systemEventValue) ? systemEventValue : systemEventTitle;
        float textW = titlePaint.measureText(rightText);
        float rightEdge = mainRect.right - pad - dp(2f);

        if (systemEventType == EVENT_CHARGING || systemEventType == EVENT_LOW_BATTERY) {
            IosStatusBarIcons.IosBatteryDrawable bat = new IosStatusBarIcons.IosBatteryDrawable(density);
            bat.updateState("ios26", "hidden", systemEventBatteryLevel, systemEventType == EVENT_CHARGING, false, badgeColor);
            int bw = bat.getIntrinsicWidth();
            int bh = bat.getIntrinsicHeight();
            int bx = Math.round(rightEdge - bw);
            int by = Math.round(cy - bh / 2f);
            bat.setBounds(bx, by, bx + bw, by + bh);
            bat.draw(canvas);
            rightEdge = bx - dp(5f);
        }

        Paint.FontMetrics fm = titlePaint.getFontMetrics();
        float drawX = Math.max(mainRect.centerX() + dp(14f), rightEdge - textW);
        float avail = Math.max(dp(20f), rightEdge - drawX + dp(4f));
        CharSequence rightClip = TextUtils.ellipsize(rightText, titlePaint, avail, TextUtils.TruncateAt.END);
        canvas.drawText(rightClip, 0, rightClip.length(), drawX, cy - (fm.ascent + fm.descent) / 2f, titlePaint);
    }

    private void drawExpandedMedia(Canvas canvas) {
        if (currentMedia == null || mainRect.height() < dp(95f)) return;

        float pad = dp(18f);
        float topY = mainRect.top + dp(18f);
        float artSize = dp(54f);
        artRect.set(mainRect.left + pad, topY, mainRect.left + pad + artSize, topY + artSize);
        drawRoundedBitmapOrFallback(canvas, currentMedia.artwork, artRect, dp(13f), currentMedia.accentColor, true);

        float waveW = dp(24f);
        float waveH = dp(18f);
        float waveLeft = mainRect.right - pad - waveW;
        drawEqualizerBars(canvas, waveLeft, artRect.centerY() - waveH / 2f, waveW, waveH, currentMedia.accentColor, currentMedia.playing);

        float textLeft = artRect.right + dp(13f);
        float textMaxW = Math.max(dp(40f), waveLeft - dp(10f) - textLeft);

        titlePaint.setTypeface(boldTf);
        titlePaint.setTextSize(sp(15.5f));
        titlePaint.setColor(Color.WHITE);
        String track = !TextUtils.isEmpty(currentMedia.title) ? currentMedia.title : "Music";
        CharSequence trackClip = TextUtils.ellipsize(track, titlePaint, textMaxW, TextUtils.TruncateAt.END);
        canvas.drawText(trackClip, 0, trackClip.length(), textLeft, topY + dp(22f), titlePaint);

        subPaint.setTypeface(regularTf);
        subPaint.setTextSize(sp(13f));
        subPaint.setColor(0xFF98989F);
        String artist = !TextUtils.isEmpty(currentMedia.artist) ? currentMedia.artist : "";
        CharSequence artistClip = TextUtils.ellipsize(artist, subPaint, textMaxW, TextUtils.TruncateAt.END);
        canvas.drawText(artistClip, 0, artistClip.length(), textLeft, topY + dp(42f), subPaint);

        headerHitRect.set(mainRect.left + pad, topY, mainRect.right - pad, artRect.bottom);

        long dur = Math.max(0L, currentMedia.durationMs);
        long pos = currentMedia.positionMs;
        if (currentMedia.playing && currentMedia.positionUpdateElapsedMs > 0L) {
            long delta = SystemClock.elapsedRealtime() - currentMedia.positionUpdateElapsedMs;
            pos += Math.round(delta * Math.max(0.5f, currentMedia.playbackSpeed));
        }
        if (dur > 0L) pos = Math.max(0L, Math.min(dur, pos));
        float progress = (dur > 0L) ? (pos / (float) dur) : 0f;

        float barY = artRect.bottom + dp(20f);
        monoPaint.setTypeface(semiboldTf);
        monoPaint.setTextSize(sp(11f));
        monoPaint.setColor(0xFF8E8E93);
        String leftTime = formatDurationMs(pos);
        String rightTime = dur > 0L ? ("-" + formatDurationMs(Math.max(0L, dur - pos))) : "--:--";
        canvas.drawText(leftTime, mainRect.left + pad, barY + dp(4f), monoPaint);
        float rightTimeW = monoPaint.measureText(rightTime);
        canvas.drawText(rightTime, mainRect.right - pad - rightTimeW, barY + dp(4f), monoPaint);

        float trackLeft = mainRect.left + pad + monoPaint.measureText(leftTime) + dp(10f);
        float trackRight = mainRect.right - pad - rightTimeW - dp(10f);
        if (trackRight > trackLeft + dp(20f)) {
            float trackH = dp(5.5f);
            RectF trackRect = new RectF(trackLeft, barY - trackH / 2f, trackRight, barY + trackH / 2f);
            accentPaint.setStyle(Paint.Style.FILL);
            accentPaint.setColor(0x38FFFFFF);
            canvas.drawRoundRect(trackRect, trackH / 2f, trackH / 2f, accentPaint);

            float fillW = Math.max(trackH, trackRect.width() * progress);
            RectF fillRect = new RectF(trackLeft, trackRect.top, trackLeft + fillW, trackRect.bottom);
            accentPaint.setColor(Color.WHITE);
            canvas.drawRoundRect(fillRect, trackH / 2f, trackH / 2f, accentPaint);
        }

        float controlsCy = mainRect.bottom - dp(29f);
        float centerX = mainRect.centerX();
        float btnSpacing = dp(64f);
        float hitR = dp(24f);

        prevBtnRect.set(centerX - btnSpacing - hitR, controlsCy - hitR, centerX - btnSpacing + hitR, controlsCy + hitR);
        playBtnRect.set(centerX - hitR, controlsCy - hitR, centerX + hitR, controlsCy + hitR);
        nextBtnRect.set(centerX + btnSpacing - hitR, controlsCy - hitR, centerX + btnSpacing + hitR, controlsCy + hitR);

        drawSkipGlyph(canvas, prevBtnRect.centerX(), controlsCy, dp(16f), false);
        drawPlayPauseGlyph(canvas, playBtnRect.centerX(), controlsCy, dp(21f), currentMedia.playing);
        drawSkipGlyph(canvas, nextBtnRect.centerX(), controlsCy, dp(16f), true);
    }

    private void drawExpandedNotif(Canvas canvas) {
        if (currentNotif == null || mainRect.height() < dp(80f)) return;

        float pad = dp(18f);
        float topY = mainRect.top + dp(16f);
        float avatarSize = dp(44f);
        RectF avRect = new RectF(mainRect.left + pad, topY, mainRect.left + pad + avatarSize, topY + avatarSize);

        if (currentNotif.avatar != null) {
            drawRoundedBitmapOrFallback(canvas, currentNotif.avatar, avRect, avatarSize / 2f, 0xFF0A84FF, false);
        } else {
            accentPaint.setStyle(Paint.Style.FILL);
            accentPaint.setColor(currentNotif.isCall ? 0xFF30D158 : 0xFF0A84FF);
            canvas.drawCircle(avRect.centerX(), avRect.centerY(), avatarSize / 2f, accentPaint);
            if (currentNotif.smallIcon != null) {
                int in = Math.round(dp(10f));
                currentNotif.smallIcon.setTint(Color.WHITE);
                currentNotif.smallIcon.setBounds(
                        Math.round(avRect.left) + in,
                        Math.round(avRect.top) + in,
                        Math.round(avRect.right) - in,
                        Math.round(avRect.bottom) - in
                );
                currentNotif.smallIcon.draw(canvas);
            }
        }

        float textLeft = avRect.right + dp(12f);
        float textMaxW = Math.max(dp(40f), mainRect.right - pad - textLeft);

        if (!TextUtils.isEmpty(currentNotif.appLabel)) {
            subPaint.setTypeface(semiboldTf);
            subPaint.setTextSize(sp(11f));
            subPaint.setColor(0xFF8E8E93);
            CharSequence appClip = TextUtils.ellipsize(currentNotif.appLabel, subPaint, textMaxW, TextUtils.TruncateAt.END);
            canvas.drawText(appClip, 0, appClip.length(), textLeft, topY + dp(12f), subPaint);
        }

        titlePaint.setTypeface(boldTf);
        titlePaint.setTextSize(sp(15f));
        titlePaint.setColor(Color.WHITE);
        String t = !TextUtils.isEmpty(currentNotif.title) ? currentNotif.title : (currentNotif.appLabel != null ? currentNotif.appLabel : "");
        CharSequence tClip = TextUtils.ellipsize(t, titlePaint, textMaxW, TextUtils.TruncateAt.END);
        canvas.drawText(tClip, 0, tClip.length(), textLeft, topY + dp(30f), titlePaint);

        if (!TextUtils.isEmpty(currentNotif.text)) {
            subPaint.setTypeface(regularTf);
            subPaint.setTextSize(sp(13f));
            subPaint.setColor(0xFFD1D1D6);
            CharSequence bodyClip = TextUtils.ellipsize(currentNotif.text.replace('\n', ' '), subPaint, textMaxW, TextUtils.TruncateAt.END);
            canvas.drawText(bodyClip, 0, bodyClip.length(), textLeft, topY + dp(48f), subPaint);
        }

        headerHitRect.set(mainRect.left, mainRect.top, mainRect.right, topY + dp(62f));
        action1Rect.setEmpty();
        action2Rect.setEmpty();

        boolean has1 = !TextUtils.isEmpty(currentNotif.action1Title) && currentNotif.action1Intent != null;
        boolean has2 = !TextUtils.isEmpty(currentNotif.action2Title) && currentNotif.action2Intent != null;
        if ((has1 || has2) && mainRect.height() >= dp(130f)) {
            float btnTop = mainRect.bottom - dp(48f);
            float btnBottom = mainRect.bottom - dp(14f);
            if (has1 && has2) {
                float gap = dp(10f);
                float halfW = (mainRect.width() - pad * 2f - gap) / 2f;
                action1Rect.set(mainRect.left + pad, btnTop, mainRect.left + pad + halfW, btnBottom);
                action2Rect.set(action1Rect.right + gap, btnTop, mainRect.right - pad, btnBottom);
                drawActionPill(canvas, action1Rect, currentNotif.action1Title,
                        currentNotif.isCall ? 0xFF3A1516 : 0xFF232327,
                        currentNotif.isCall ? 0xFFFF453A : Color.WHITE);
                drawActionPill(canvas, action2Rect, currentNotif.action2Title,
                        currentNotif.isCall ? 0xFF13381E : 0xFF152942,
                        currentNotif.isCall ? 0xFF30D158 : 0xFF0A84FF);
            } else if (has1) {
                action1Rect.set(mainRect.left + pad, btnTop, mainRect.right - pad, btnBottom);
                drawActionPill(canvas, action1Rect, currentNotif.action1Title, 0xFF152942, 0xFF0A84FF);
            }
        }
    }

    private void drawActionPill(Canvas canvas, RectF rect, String label, int bgColor, int textColor) {
        accentPaint.setStyle(Paint.Style.FILL);
        accentPaint.setColor(bgColor);
        float r = rect.height() / 2f;
        canvas.drawRoundRect(rect, r, r, accentPaint);

        titlePaint.setTypeface(semiboldTf);
        titlePaint.setTextSize(sp(13f));
        titlePaint.setColor(textColor);
        CharSequence clip = TextUtils.ellipsize(label, titlePaint, rect.width() - dp(16f), TextUtils.TruncateAt.END);
        float tw = titlePaint.measureText(clip, 0, clip.length());
        Paint.FontMetrics fm = titlePaint.getFontMetrics();
        canvas.drawText(clip, 0, clip.length(), rect.centerX() - tw / 2f, rect.centerY() - (fm.ascent + fm.descent) / 2f, titlePaint);
    }

    private void drawExpandedRecording(Canvas canvas) {
        if (mainRect.height() < dp(64f)) return;
        float pad = dp(20f);
        float cy = mainRect.centerY();

        double phase = (SystemClock.uptimeMillis() % 1200L) / 1200.0 * Math.PI * 2.0;
        float pulse = (float) ((Math.sin(phase) + 1.0) * 0.5);

        float badgeCx = mainRect.left + pad + dp(14f);
        accentPaint.setStyle(Paint.Style.FILL);
        accentPaint.setColor(Color.argb(Math.round(45 + 60 * pulse), 255, 59, 48));
        canvas.drawCircle(badgeCx, cy, dp(14f), accentPaint);
        accentPaint.setColor(Color.argb(Math.round(130 + 125 * pulse), 255, 59, 48));
        canvas.drawCircle(badgeCx, cy, dp(7f), accentPaint);

        String lang = Locale.getDefault().getLanguage();
        String recLabel = switch (lang) {
            case "tr" -> "Ekran Kaydı";
            case "ru" -> "Запись экрана";
            default -> "Screen Recording";
        };

        titlePaint.setTypeface(boldTf);
        titlePaint.setTextSize(sp(15f));
        titlePaint.setColor(Color.WHITE);
        Paint.FontMetrics fm = titlePaint.getFontMetrics();
        canvas.drawText(recLabel, badgeCx + dp(22f), cy - (fm.ascent + fm.descent) / 2f, titlePaint);

        long elapsedSec = Math.max(0L, (SystemClock.elapsedRealtime() - recordingStartElapsed) / 1000L);
        String timerStr = String.format(Locale.US, "%02d:%02d", elapsedSec / 60L, elapsedSec % 60L);
        monoPaint.setTypeface(boldTf);
        monoPaint.setTextSize(sp(17f));
        monoPaint.setColor(0xFFFF453A);
        float tw = monoPaint.measureText(timerStr);
        Paint.FontMetrics mfm = monoPaint.getFontMetrics();
        canvas.drawText(timerStr, mainRect.right - pad - tw, cy - (mfm.ascent + mfm.descent) / 2f, monoPaint);
    }

    private void drawRoundedBitmapOrFallback(
            Canvas canvas,
            @Nullable Bitmap bmp,
            RectF dst,
            float corner,
            int fallbackColor,
            boolean musicNoteFallback
    ) {
        if (bmp != null && !bmp.isRecycled() && bmp.getWidth() > 0 && bmp.getHeight() > 0) {
            BitmapShader shader = new BitmapShader(bmp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            float scale = Math.max(dst.width() / bmp.getWidth(), dst.height() / bmp.getHeight());
            float dx = dst.left + (dst.width() - bmp.getWidth() * scale) * 0.5f;
            float dy = dst.top + (dst.height() - bmp.getHeight() * scale) * 0.5f;
            shaderMatrix.reset();
            shaderMatrix.setScale(scale, scale);
            shaderMatrix.postTranslate(dx, dy);
            shader.setLocalMatrix(shaderMatrix);
            artPaint.setShader(shader);
            canvas.drawRoundRect(dst, corner, corner, artPaint);
            artPaint.setShader(null);
            return;
        }
        accentPaint.setStyle(Paint.Style.FILL);
        accentPaint.setColor(fallbackColor);
        canvas.drawRoundRect(dst, corner, corner, accentPaint);
        if (musicNoteFallback) {
            accentPaint.setColor(Color.WHITE);
            float r = dst.width() * 0.12f;
            canvas.drawCircle(dst.centerX() - r * 0.8f, dst.centerY() + r * 1.1f, r, accentPaint);
            canvas.drawRect(dst.centerX() - r * 0.1f, dst.centerY() - r * 1.6f, dst.centerX() + r * 0.45f, dst.centerY() + r * 1.1f, accentPaint);
        }
    }

    private void drawEqualizerBars(
            Canvas canvas,
            float left,
            float top,
            float width,
            float height,
            int color,
            boolean animating
    ) {
        int bars = 5;
        float gap = dp(1.8f);
        float barW = Math.max(dp(1.8f), (width - gap * (bars - 1)) / bars);
        accentPaint.setStyle(Paint.Style.FILL);
        accentPaint.setColor(color);

        long t = SystemClock.uptimeMillis();
        double[] speeds = {0.0085, 0.0115, 0.0096, 0.0128, 0.0078};
        double[] offsets = {0.0, 1.4, 2.7, 0.8, 3.6};

        RectF r = new RectF();
        for (int i = 0; i < bars; i++) {
            float ratio;
            if (animating) {
                float wave = (float) ((Math.sin(t * speeds[i] + offsets[i]) + 1.0) * 0.5);
                float centerBoost = (i == 1 || i == 2 || i == 3) ? 0.24f : 0.06f;
                ratio = Math.min(1f, 0.22f + wave * 0.58f + centerBoost);
            } else {
                ratio = 0.22f;
            }
            float bh = Math.max(barW, height * ratio);
            float x = left + i * (barW + gap);
            float cy = top + height / 2f;
            r.set(x, cy - bh / 2f, x + barW, cy + bh / 2f);
            canvas.drawRoundRect(r, barW / 2f, barW / 2f, accentPaint);
        }
    }

    private void drawPlayPauseGlyph(Canvas canvas, float cx, float cy, float size, boolean playing) {
        accentPaint.setStyle(Paint.Style.FILL);
        accentPaint.setColor(Color.WHITE);
        if (playing) {
            float barW = size * 0.24f;
            float barH = size * 0.92f;
            float gap = size * 0.22f;
            canvas.drawRoundRect(new RectF(cx - gap / 2f - barW, cy - barH / 2f, cx - gap / 2f, cy + barH / 2f), dp(2f), dp(2f), accentPaint);
            canvas.drawRoundRect(new RectF(cx + gap / 2f, cy - barH / 2f, cx + gap / 2f + barW, cy + barH / 2f), dp(2f), dp(2f), accentPaint);
        } else {
            Path p = new Path();
            float h = size * 0.96f;
            float w = size * 0.84f;
            p.moveTo(cx - w * 0.36f, cy - h / 2f);
            p.lineTo(cx + w * 0.54f, cy);
            p.lineTo(cx - w * 0.36f, cy + h / 2f);
            p.close();
            canvas.drawPath(p, accentPaint);
        }
    }

    private void drawSkipGlyph(Canvas canvas, float cx, float cy, float size, boolean forward) {
        accentPaint.setStyle(Paint.Style.FILL);
        accentPaint.setColor(Color.WHITE);
        float dir = forward ? 1f : -1f;
        float h = size * 0.78f;
        float triW = size * 0.48f;

        Path p1 = new Path();
        p1.moveTo(cx - dir * triW * 0.95f, cy - h / 2f);
        p1.lineTo(cx, cy);
        p1.lineTo(cx - dir * triW * 0.95f, cy + h / 2f);
        p1.close();
        canvas.drawPath(p1, accentPaint);

        Path p2 = new Path();
        p2.moveTo(cx, cy - h / 2f);
        p2.lineTo(cx + dir * triW * 0.95f, cy);
        p2.lineTo(cx, cy + h / 2f);
        p2.close();
        canvas.drawPath(p2, accentPaint);
    }

    private void drawBellGlyph(Canvas canvas, float cx, float cy, float size, int color, boolean slashed) {
        accentPaint.setStyle(Paint.Style.FILL);
        accentPaint.setColor(color);
        float r = size * 0.36f;
        canvas.drawCircle(cx, cy - size * 0.08f, r, accentPaint);
        canvas.drawRoundRect(new RectF(cx - size * 0.46f, cy + size * 0.08f, cx + size * 0.46f, cy + size * 0.28f), dp(2f), dp(2f), accentPaint);
        if (slashed) {
            rimPaint.setStrokeWidth(dp(1.6f));
            rimPaint.setColor(color);
            canvas.drawLine(cx - size * 0.45f, cy - size * 0.42f, cx + size * 0.45f, cy + size * 0.42f, rimPaint);
        }
    }

    private static String formatDurationMs(long ms) {
        long totalSec = Math.max(0L, ms / 1000L);
        long min = totalSec / 60L;
        long sec = totalSec % 60L;
        return String.format(Locale.US, "%d:%02d", min, sec);
    }

    private boolean isPointInsideInteractiveArea(float x, float y) {
        updateGeometryRects();
        float slop = dp(6f);
        if (animAlpha > 0.05f && mainRect.left - slop <= x && x <= mainRect.right + slop
                && mainRect.top - slop <= y && y <= mainRect.bottom + slop) {
            return true;
        }
        return animDetachedScale > 0.08f && !detachedRect.isEmpty()
                && detachedRect.left - slop <= x && x <= detachedRect.right + slop
                && detachedRect.top - slop <= y && y <= detachedRect.bottom + slop;
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        try {
            if (event.getActionMasked() == MotionEvent.ACTION_OUTSIDE) {
                if (expanded) {
                    setExpandedInternal(false, MODE_IDLE);
                }
                return false;
            }
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                touchDownX = event.getX();
                touchDownY = event.getY();
                if (!isPointInsideInteractiveArea(touchDownX, touchDownY)) {
                    if (expanded) {
                        setExpandedInternal(false, MODE_IDLE);
                    }
                    return false;
                }
            }
            return gestureDetector.onTouchEvent(event) || super.onTouchEvent(event);
        } catch (Throwable ignored) {
            return false;
        }
    }

    private void handleTap(float x, float y) {
        updateGeometryRects();
        float slop = dp(6f);

        if (animDetachedScale > 0.08f && !detachedRect.isEmpty()
                && x >= detachedRect.left - slop && x <= detachedRect.right + slop
                && y >= detachedRect.top - slop && y <= detachedRect.bottom + slop) {
            performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            setExpandedInternal(true, MODE_EXPANDED_RECORD);
            return;
        }

        int mode = resolveActiveMode();
        if (mode == MODE_EXPANDED_MEDIA && currentMedia != null) {
            MediaController ctrl = currentMedia.controller;
            if (playBtnRect.contains(x, y)) {
                performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                if (ctrl != null) {
                    if (currentMedia.playing) ctrl.getTransportControls().pause();
                    else ctrl.getTransportControls().play();
                }
                return;
            }
            if (prevBtnRect.contains(x, y)) {
                performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                if (ctrl != null) ctrl.getTransportControls().skipToPrevious();
                return;
            }
            if (nextBtnRect.contains(x, y)) {
                performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                if (ctrl != null) ctrl.getTransportControls().skipToNext();
                return;
            }
            if (headerHitRect.contains(x, y) && currentMedia.sessionActivity != null) {
                sendPendingIntentAllowBg(currentMedia.sessionActivity);
                setExpandedInternal(false, MODE_IDLE);
                return;
            }
            setExpandedInternal(false, MODE_IDLE);
            return;
        }

        if (mode == MODE_EXPANDED_NOTIF && currentNotif != null) {
            if (!action1Rect.isEmpty() && action1Rect.contains(x, y) && currentNotif.action1Intent != null) {
                performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                sendPendingIntentAllowBg(currentNotif.action1Intent);
                currentNotif = null;
                setExpandedInternal(false, MODE_IDLE);
                return;
            }
            if (!action2Rect.isEmpty() && action2Rect.contains(x, y) && currentNotif.action2Intent != null) {
                performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                sendPendingIntentAllowBg(currentNotif.action2Intent);
                currentNotif = null;
                setExpandedInternal(false, MODE_IDLE);
                return;
            }
            if (currentNotif.contentIntent != null) {
                sendPendingIntentAllowBg(currentNotif.contentIntent);
            }
            currentNotif = null;
            setExpandedInternal(false, MODE_IDLE);
            return;
        }

        if (mode == MODE_EXPANDED_RECORD) {
            setExpandedInternal(false, MODE_IDLE);
            return;
        }

        String tapPref = prefs != null ? prefs.getString(TransiOSPrefs.KEY_DI_TAP_ACTION, "expand") : "expand";
        boolean preferExpand = !"open_app".equals(tapPref);

        if (mode == MODE_COMPACT_MEDIA && currentMedia != null) {
            performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            if (preferExpand || currentMedia.sessionActivity == null) {
                setExpandedInternal(true, MODE_EXPANDED_MEDIA);
            } else {
                sendPendingIntentAllowBg(currentMedia.sessionActivity);
            }
            return;
        }

        if (mode == MODE_COMPACT_NOTIF && currentNotif != null) {
            performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            if (preferExpand) {
                mainHandler.removeCallbacks(autoCollapseRunnable);
                setExpandedInternal(true, MODE_EXPANDED_NOTIF);
            } else {
                if (currentNotif.contentIntent != null) {
                    sendPendingIntentAllowBg(currentNotif.contentIntent);
                }
                currentNotif = null;
                recomputeTargets();
            }
            return;
        }

        if (mode == MODE_IDLE || mode == MODE_SYSTEM_EVENT) {
            if (currentMedia != null && isMediaAllowed()) {
                performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                setExpandedInternal(true, MODE_EXPANDED_MEDIA);
            } else {
                velW += dp(95f);
                velH += dp(18f);
                scheduleFrame();
            }
        }
    }

    private void handleLongPress(float x, float y) {
        updateGeometryRects();
        if (!detachedRect.isEmpty() && detachedRect.contains(x, y)) {
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            setExpandedInternal(true, MODE_EXPANDED_RECORD);
            return;
        }
        int mode = resolveActiveMode();
        String tapPref = prefs != null ? prefs.getString(TransiOSPrefs.KEY_DI_TAP_ACTION, "expand") : "expand";
        boolean preferExpand = !"open_app".equals(tapPref);

        if (mode == MODE_COMPACT_MEDIA && currentMedia != null) {
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            if (preferExpand && currentMedia.sessionActivity != null) {
                sendPendingIntentAllowBg(currentMedia.sessionActivity);
            } else {
                setExpandedInternal(true, MODE_EXPANDED_MEDIA);
            }
        } else if (mode == MODE_COMPACT_NOTIF && currentNotif != null) {
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            if (preferExpand && currentNotif.contentIntent != null) {
                sendPendingIntentAllowBg(currentNotif.contentIntent);
                currentNotif = null;
                recomputeTargets();
            } else {
                mainHandler.removeCallbacks(autoCollapseRunnable);
                setExpandedInternal(true, MODE_EXPANDED_NOTIF);
            }
        } else if (mode == MODE_IDLE && currentMedia != null && isMediaAllowed()) {
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            setExpandedInternal(true, MODE_EXPANDED_MEDIA);
        }
    }

    private void dismissOrCollapseCurrent() {
        if (expanded) {
            setExpandedInternal(false, MODE_IDLE);
            return;
        }
        if (systemEventType != EVENT_NONE) {
            systemEventType = EVENT_NONE;
            recomputeTargets();
            return;
        }
        if (currentNotif != null) {
            currentNotif = null;
            recomputeTargets();
        }
    }

    private static void sendPendingIntentAllowBg(@NonNull PendingIntent pi) {
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                ActivityOptions opts = ActivityOptions.makeBasic();
                opts.setPendingIntentBackgroundActivityStartMode(
                        ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                );
                Bundle b = opts.toBundle();
                pi.send(null, 0, null, null, null, null, b);
            } else {
                pi.send();
            }
        } catch (Throwable ignored) {
            try {
                pi.send();
            } catch (Throwable ignored2) {}
        }
    }
}
