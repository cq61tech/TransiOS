package io.github.cq61tech.transios.hook;

import android.annotation.SuppressLint;
import android.app.AppOpsManager;
import android.app.KeyguardManager;
import android.app.Notification;
import android.app.NotificationManager;
import android.bluetooth.BluetoothDevice;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.Icon;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.BatteryManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.os.UserHandle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.text.TextUtils;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import io.github.cq61tech.transios.data.TransiOSPrefs;
import io.github.libxposed.api.XposedModule;

@SuppressLint({"MissingPermission", "DiscouragedApi"})
public final class DynamicIslandHook {
    private static final String TAG = "TransiOS-Island";
    private static final String STATUS_BAR_VIEW_CLASS = "com.android.systemui.statusbar.phone.PhoneStatusBarView";
    private static final String CLOCK_CLASS = "com.android.systemui.statusbar.policy.Clock";
    private static final String NOTIF_LISTENER_CLASS = "com.android.systemui.statusbar.NotificationListener";
    private static final String RECORDING_CONTROLLER_CLASS = "com.android.systemui.screenrecord.RecordingController";
    private static final String RECORDING_SERVICE_CLASS = "com.android.systemui.screenrecord.RecordingService";
    private static final String OP_PROJECT_MEDIA = "android:project_media";

    private static final int TYPE_NAVIGATION_BAR_PANEL = 2024;
    private static final int TYPE_VOLUME_OVERLAY = 2020;

    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    private static volatile XposedModule xposedModule;
    private static volatile SharedPreferences activePrefs;
    private static volatile Context hostContext;
    private static volatile WindowManager windowManager;
    private static volatile WindowManager.LayoutParams overlayLp;
    private static volatile DynamicIslandOverlayView overlayView;

    @SuppressWarnings("FieldCanBeLocal")
    private static SharedPreferences.OnSharedPreferenceChangeListener prefListener;

    private static volatile boolean overlayAttached = false;
    private static volatile boolean monitorsStarted = false;
    private static volatile long lastPreviewToken = 0L;

    private static final Set<String> activeScreenProjections =
            Collections.newSetFromMap(new ConcurrentHashMap<>());
    private static final Set<String> activeRecordNotifKeys =
            Collections.newSetFromMap(new ConcurrentHashMap<>());
    private static volatile boolean controllerRecordingActive = false;
    private static volatile boolean serviceRecordingActive = false;
    private static volatile boolean mergedRecordingActive = false;
    private static volatile long screenRecordStartElapsed = 0L;

    private static final Set<String> activeCameraOps =
            Collections.newSetFromMap(new ConcurrentHashMap<>());
    private static final Set<String> activeMicOps =
            Collections.newSetFromMap(new ConcurrentHashMap<>());

    private static final Map<String, Bitmap> appIconCache = new ConcurrentHashMap<>();

    private static final Map<MediaController, MediaController.Callback> trackedControllers = new HashMap<>();
    private static volatile boolean initialBatterySeen = false;
    private static volatile boolean wasCharging = false;
    private static volatile int lastBatteryLevel = 100;
    private static volatile int lastRingerMode = -1;
    private static volatile int lastDndFilter = -1;

    private static volatile String lastNotifDedupSig = "";
    private static volatile long lastNotifTimeElapsed = 0L;

    private DynamicIslandHook() {}

    public static void install(XposedModule module, ClassLoader classLoader, SharedPreferences prefs) {
        xposedModule = module;
        activePrefs = prefs;
        lastPreviewToken = prefs.getLong(TransiOSPrefs.KEY_DI_PREVIEW_TRIGGER, 0L);

        prefListener = (sp, key) -> MAIN_HANDLER.post(() -> {
            try {
                activePrefs = sp;
                DynamicIslandOverlayView view = overlayView;
                if (view != null) {
                    view.updatePreferences(sp);
                    long token = sp.getLong(TransiOSPrefs.KEY_DI_PREVIEW_TRIGGER, 0L);
                    if (token != 0L && token != lastPreviewToken) {
                        lastPreviewToken = token;
                        view.triggerPreviewDemo("TransiOS", "94%");
                    }
                }
            } catch (Throwable ignored) {}
        });
        try {
            prefs.registerOnSharedPreferenceChangeListener(prefListener);
        } catch (Throwable ignored) {}

        hookBootstrapViews(module, classLoader);
        hookNotificationListener(module, classLoader);
        hookScreenRecordingSources(module, classLoader);
    }

    private static void logInfo(String msg) {
        XposedModule m = xposedModule;
        if (m != null) m.log(Log.INFO, TAG, msg);
    }

    private static void logWarn(String msg) {
        XposedModule m = xposedModule;
        if (m != null) m.log(Log.WARN, TAG, msg);
    }

    private static void hookBootstrapViews(XposedModule module, ClassLoader classLoader) {
        try {
            Class<?> barClass = Class.forName(STATUS_BAR_VIEW_CLASS, false, classLoader);
            for (Method m : barClass.getDeclaredMethods()) {
                if ("onAttachedToWindow".equals(m.getName())) {
                    module.hook(m).intercept(chain -> {
                        Object res = chain.proceed();
                        if (chain.getThisObject() instanceof View v) {
                            Context ctx = v.getContext();
                            MAIN_HANDLER.postDelayed(() -> ensureInitialized(ctx), 350L);
                        }
                        return res;
                    });
                }
            }
        } catch (Throwable t) {
            logWarn("Bootstrap PhoneStatusBarView hook warning: " + t.getMessage());
        }

        try {
            Class<?> clockClass = Class.forName(CLOCK_CLASS, false, classLoader);
            for (Method m : clockClass.getDeclaredMethods()) {
                if ("updateClock".equals(m.getName()) && m.getParameterCount() == 0) {
                    module.hook(m).intercept(chain -> {
                        Object res = chain.proceed();
                        if (!overlayAttached && chain.getThisObject() instanceof View v) {
                            Context ctx = v.getContext();
                            MAIN_HANDLER.postDelayed(() -> ensureInitialized(ctx), 350L);
                        }
                        return res;
                    });
                }
            }
        } catch (Throwable ignored) {}
    }

    private static void ensureInitialized(Context uiContext) {
        try {
            if (uiContext == null) return;
            hostContext = uiContext;
            if (!overlayAttached) {
                attachOverlayWindow(uiContext);
            }
            if (!monitorsStarted) {
                monitorsStarted = true;
                Context appCtx = uiContext.getApplicationContext() != null ? uiContext.getApplicationContext() : uiContext;
                startAppOpsMonitors(appCtx);
                startMediaMonitors(appCtx);
                startSystemEventBroadcasts(appCtx);
            }
        } catch (Throwable t) {
            logWarn("ensureInitialized warning: " + t.getMessage());
        }
    }

    private static void hookScreenRecordingSources(XposedModule module, ClassLoader classLoader) {
        try {
            Class<?> ctrlClass = Class.forName(RECORDING_CONTROLLER_CLASS, false, classLoader);
            int hooked = 0;
            for (Method m : ctrlClass.getDeclaredMethods()) {
                String name = m.getName();
                Class<?>[] params = m.getParameterTypes();
                if ("updateState".equals(name) && params.length == 1 && params[0] == boolean.class) {
                    module.hook(m).intercept(chain -> {
                        Object res = chain.proceed();
                        try {
                            Object[] args = chain.getArgs().toArray();
                            if (args.length == 1 && args[0] instanceof Boolean active) {
                                controllerRecordingActive = active;
                                syncScreenRecordingState();
                            }
                        } catch (Throwable ignored) {}
                        return res;
                    });
                    hooked++;
                } else if ("stopRecording".equals(name)) {
                    module.hook(m).intercept(chain -> {
                        Object res = chain.proceed();
                        try {
                            controllerRecordingActive = false;
                            serviceRecordingActive = false;
                            syncScreenRecordingState();
                        } catch (Throwable ignored) {}
                        return res;
                    });
                    hooked++;
                }
            }
            if (hooked > 0) {
                logInfo("Hooked RecordingController methods: " + hooked);
            }
        } catch (Throwable ignored) {}

        try {
            Class<?> svcClass = Class.forName(RECORDING_SERVICE_CLASS, false, classLoader);
            int hooked = 0;
            for (Method m : svcClass.getDeclaredMethods()) {
                String name = m.getName();
                if ("onStartCommand".equals(name) && m.getParameterCount() == 3) {
                    module.hook(m).intercept(chain -> {
                        Object res = chain.proceed();
                        try {
                            Object[] args = chain.getArgs().toArray();
                            if (args.length >= 1 && args[0] instanceof Intent intent) {
                                String action = intent.getAction();
                                if (action != null) {
                                    String upper = action.toUpperCase(Locale.ROOT);
                                    if (upper.contains("STOP")) {
                                        serviceRecordingActive = false;
                                        controllerRecordingActive = false;
                                        syncScreenRecordingState();
                                    } else if (upper.contains("START")) {
                                        serviceRecordingActive = true;
                                        syncScreenRecordingState();
                                    }
                                }
                            }
                        } catch (Throwable ignored) {}
                        return res;
                    });
                    hooked++;
                } else if ("onDestroy".equals(name) && m.getParameterCount() == 0) {
                    module.hook(m).intercept(chain -> {
                        Object res = chain.proceed();
                        try {
                            serviceRecordingActive = false;
                            controllerRecordingActive = false;
                            syncScreenRecordingState();
                        } catch (Throwable ignored) {}
                        return res;
                    });
                    hooked++;
                }
            }
            if (hooked > 0) {
                logInfo("Hooked RecordingService methods: " + hooked);
            }
        } catch (Throwable ignored) {}
    }

    private static void syncScreenRecordingState() {
        boolean nowRecording = !activeScreenProjections.isEmpty()
                || !activeRecordNotifKeys.isEmpty()
                || controllerRecordingActive
                || serviceRecordingActive;
        if (nowRecording && !mergedRecordingActive) {
            screenRecordStartElapsed = SystemClock.elapsedRealtime();
        }
        mergedRecordingActive = nowRecording;
        long startTs = screenRecordStartElapsed;
        MAIN_HANDLER.post(() -> {
            try {
                DynamicIslandOverlayView v = overlayView;
                if (v != null) {
                    v.setScreenRecordingState(nowRecording, startTs);
                }
            } catch (Throwable ignored) {}
        });
    }

    private static void attachOverlayWindow(Context uiContext) {
        try {
            WindowManager wm = uiContext.getSystemService(WindowManager.class);
            if (wm == null) return;

            float density = uiContext.getResources().getDisplayMetrics().density;
            int winHeight = Math.round(280f * density);

            DynamicIslandOverlayView view = new DynamicIslandOverlayView(
                    uiContext,
                    activePrefs,
                    DynamicIslandHook::updateOutsideTouchFlag
            );

            int baseFlags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                    | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                    | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                    | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                    | WindowManager.LayoutParams.FLAG_SPLIT_TOUCH
                    | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED;

            int[] candidateTypes = {
                    TYPE_NAVIGATION_BAR_PANEL,
                    TYPE_VOLUME_OVERLAY,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            };

            for (int winType : candidateTypes) {
                try {
                    WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                            WindowManager.LayoutParams.MATCH_PARENT,
                            winHeight,
                            winType,
                            baseFlags,
                            PixelFormat.TRANSLUCENT
                    );
                    lp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
                    lp.x = 0;
                    lp.y = 0;
                    lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
                    lp.setFitInsetsTypes(0);
                    lp.setTitle("TransiOSDynamicIsland");
                    applySystemPrivateFlags(lp);

                    wm.addView(view, lp);
                    windowManager = wm;
                    overlayLp = lp;
                    overlayView = view;
                    overlayAttached = true;
                    KeyguardManager km = uiContext.getSystemService(KeyguardManager.class);
                    if (km != null) {
                        view.setKeyguardLocked(km.isKeyguardLocked());
                    }
                    if (mergedRecordingActive) {
                        view.setScreenRecordingState(true, screenRecordStartElapsed);
                    }
                    logInfo("Dynamic Island overlay attached with windowType=" + winType);
                    return;
                } catch (Throwable ignored) {}
            }
            logWarn("Could not attach Dynamic Island overlay window with any candidate type");
        } catch (Throwable t) {
            logWarn("Overlay attach error: " + t.getMessage());
        }
    }

    private static void applySystemPrivateFlags(WindowManager.LayoutParams lp) {
        try {
            Field pf = WindowManager.LayoutParams.class.getDeclaredField("privateFlags");
            pf.setAccessible(true);
            int cur = pf.getInt(lp);
            pf.setInt(lp, cur | 0x00000010 | 0x00000040);
        } catch (Throwable ignored) {}
    }

    private static void updateOutsideTouchFlag(boolean expanded) {
        WindowManager wm = windowManager;
        WindowManager.LayoutParams lp = overlayLp;
        DynamicIslandOverlayView view = overlayView;
        if (wm == null || lp == null || view == null || !view.isAttachedToWindow()) return;
        try {
            if (expanded) {
                lp.flags |= WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH;
            } else {
                lp.flags &= ~WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH;
            }
            wm.updateViewLayout(view, lp);
        } catch (Throwable ignored) {}
    }

    private static void startAppOpsMonitors(Context appCtx) {
        try {
            AppOpsManager aom = appCtx.getSystemService(AppOpsManager.class);
            if (aom == null) return;
            String[] ops = {
                    OP_PROJECT_MEDIA,
                    AppOpsManager.OPSTR_CAMERA,
                    AppOpsManager.OPSTR_RECORD_AUDIO
            };
            aom.startWatchingActive(ops, appCtx.getMainExecutor(), (op, uid, packageName, active) -> {
                try {
                    String token = uid + ":" + packageName;
                    if (OP_PROJECT_MEDIA.equals(op)) {
                        if (active) activeScreenProjections.add(token);
                        else activeScreenProjections.remove(token);
                        syncScreenRecordingState();
                    } else if (AppOpsManager.OPSTR_CAMERA.equals(op)) {
                        if (active) activeCameraOps.add(token);
                        else activeCameraOps.remove(token);
                        syncPrivacyDots();
                    } else if (AppOpsManager.OPSTR_RECORD_AUDIO.equals(op)) {
                        if (active) activeMicOps.add(token);
                        else activeMicOps.remove(token);
                        syncPrivacyDots();
                    }
                } catch (Throwable ignored) {}
            });
            logInfo("AppOps screen recording & privacy watcher active");
        } catch (Throwable t) {
            logWarn("AppOps watcher warning: " + t.getMessage());
        }
    }

    private static void syncPrivacyDots() {
        DynamicIslandOverlayView v = overlayView;
        if (v != null) {
            v.setPrivacyIndicators(!activeCameraOps.isEmpty(), !activeMicOps.isEmpty());
        }
    }

    private static void startMediaMonitors(Context appCtx) {
        try {
            MediaSessionManager msm = appCtx.getSystemService(MediaSessionManager.class);
            if (msm == null) return;

            MediaSessionManager.OnActiveSessionsChangedListener sessionListener =
                    DynamicIslandHook::rebuildMediaControllers;
            msm.addOnActiveSessionsChangedListener(sessionListener, null, MAIN_HANDLER);
            rebuildMediaControllers(msm.getActiveSessions(null));
            logInfo("MediaSessionManager listener active");
        } catch (Throwable t) {
            logWarn("MediaSession monitor warning: " + t.getMessage());
        }
    }

    private static void rebuildMediaControllers(@Nullable List<MediaController> controllers) {
        try {
            for (Map.Entry<MediaController, MediaController.Callback> e : trackedControllers.entrySet()) {
                try {
                    e.getKey().unregisterCallback(e.getValue());
                } catch (Throwable ignored) {}
            }
            trackedControllers.clear();

            if (controllers != null) {
                for (MediaController ctrl : controllers) {
                    if (ctrl == null) continue;
                    MediaController.Callback cb = new MediaController.Callback() {
                        @Override
                        public void onPlaybackStateChanged(@Nullable PlaybackState state) {
                            evaluateActiveMedia();
                        }

                        @Override
                        public void onMetadataChanged(@Nullable MediaMetadata metadata) {
                            evaluateActiveMedia();
                        }

                        @Override
                        public void onSessionDestroyed() {
                            evaluateActiveMedia();
                        }
                    };
                    try {
                        ctrl.registerCallback(cb, MAIN_HANDLER);
                        trackedControllers.put(ctrl, cb);
                    } catch (Throwable ignored) {}
                }
            }
            evaluateActiveMedia();
        } catch (Throwable t) {
            logWarn("rebuildMediaControllers warning: " + t.getMessage());
        }
    }

    private static void evaluateActiveMedia() {
        try {
            DynamicIslandOverlayView view = overlayView;
            if (view == null) return;

            MediaController best = null;
            for (MediaController c : trackedControllers.keySet()) {
                PlaybackState ps = c.getPlaybackState();
                if (ps != null && ps.getState() == PlaybackState.STATE_PLAYING) {
                    best = c;
                    break;
                }
                if (best == null && c.getMetadata() != null && ps != null
                        && ps.getState() == PlaybackState.STATE_PAUSED) {
                    best = c;
                }
            }

            if (best == null) {
                view.setMediaState(null);
                return;
            }

            MediaMetadata meta = best.getMetadata();
            PlaybackState ps = best.getPlaybackState();
            if (meta == null) {
                view.setMediaState(null);
                return;
            }

            DynamicIslandOverlayView.MediaPayload payload = new DynamicIslandOverlayView.MediaPayload();
            payload.controller = best;
            payload.packageName = best.getPackageName();
            payload.sessionActivity = best.getSessionActivity();
            CharSequence t = meta.getText(MediaMetadata.METADATA_KEY_TITLE);
            if (TextUtils.isEmpty(t)) t = meta.getText(MediaMetadata.METADATA_KEY_DISPLAY_TITLE);
            CharSequence a = meta.getText(MediaMetadata.METADATA_KEY_ARTIST);
            if (TextUtils.isEmpty(a)) a = meta.getText(MediaMetadata.METADATA_KEY_ALBUM);
            payload.title = t != null ? t.toString() : "";
            payload.artist = a != null ? a.toString() : "";
            payload.durationMs = meta.getLong(MediaMetadata.METADATA_KEY_DURATION);

            if (ps != null) {
                payload.playing = (ps.getState() == PlaybackState.STATE_PLAYING
                        || ps.getState() == PlaybackState.STATE_BUFFERING);
                payload.positionMs = Math.max(0L, ps.getPosition());
                payload.positionUpdateElapsedMs = ps.getLastPositionUpdateTime();
                payload.playbackSpeed = ps.getPlaybackSpeed() > 0f ? ps.getPlaybackSpeed() : 1f;
            }

            Bitmap rawArt = meta.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
            if (rawArt == null) rawArt = meta.getBitmap(MediaMetadata.METADATA_KEY_ART);
            if (rawArt == null) rawArt = meta.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON);

            if (rawArt != null && !rawArt.isRecycled() && rawArt.getWidth() > 0 && rawArt.getHeight() > 0) {
                payload.artwork = scaleDownBitmap(rawArt, 128);
                payload.accentColor = extractVibrantColor(payload.artwork);
            } else {
                payload.accentColor = 0xFF32D74B;
            }
            if (hostContext != null && !TextUtils.isEmpty(payload.packageName)) {
                payload.appIcon = loadAppIconBitmap(hostContext, payload.packageName, null, 64);
                if (payload.artwork == null && payload.appIcon != null) {
                    payload.accentColor = extractVibrantColor(payload.appIcon);
                }
            }

            view.setMediaState(payload);
        } catch (Throwable t) {
            logWarn("evaluateActiveMedia warning: " + t.getMessage());
        }
    }

    @Nullable
    private static Bitmap scaleDownBitmap(@Nullable Bitmap src, int maxPx) {
        if (src == null || src.isRecycled()) return null;
        try {
            Bitmap sw = (src.getConfig() == Bitmap.Config.HARDWARE)
                    ? src.copy(Bitmap.Config.ARGB_8888, false)
                    : src;
            if (sw == null || sw.isRecycled()) return null;
            int w = sw.getWidth();
            int h = sw.getHeight();
            if (w <= maxPx && h <= maxPx) {
                return sw;
            }
            float ratio = Math.min(maxPx / (float) w, maxPx / (float) h);
            int nw = Math.max(1, Math.round(w * ratio));
            int nh = Math.max(1, Math.round(h * ratio));
            return Bitmap.createScaledBitmap(sw, nw, nh, true);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static int extractVibrantColor(@Nullable Bitmap bmp) {
        if (bmp == null || bmp.isRecycled() || bmp.getConfig() == Bitmap.Config.HARDWARE) {
            return 0xFF32D74B;
        }
        try {
            int w = bmp.getWidth();
            int h = bmp.getHeight();
            float bestScore = -1f;
            int bestColor = 0xFF32D74B;
            float[] hsv = new float[3];

            int stepX = Math.max(1, w / 6);
            int stepY = Math.max(1, h / 6);
            for (int y = stepY / 2; y < h; y += stepY) {
                for (int x = stepX / 2; x < w; x += stepX) {
                    int c = bmp.getPixel(x, y);
                    if (Color.alpha(c) < 180) continue;
                    Color.colorToHSV(c, hsv);
                    float score = hsv[1] * 1.4f + hsv[2] * 0.6f;
                    if (hsv[2] > 0.25f && score > bestScore) {
                        bestScore = score;
                        bestColor = c;
                    }
                }
            }
            Color.colorToHSV(bestColor, hsv);
            hsv[1] = Math.max(0.55f, Math.min(0.95f, hsv[1]));
            hsv[2] = Math.max(0.82f, hsv[2]);
            return Color.HSVToColor(hsv);
        } catch (Throwable ignored) {
            return 0xFF32D74B;
        }
    }

    private static void hookNotificationListener(XposedModule module, ClassLoader classLoader) {
        try {
            Class<?> nlClass = Class.forName(NOTIF_LISTENER_CLASS, false, classLoader);
            int hooked = 0;
            for (Method m : nlClass.getDeclaredMethods()) {
                String n = m.getName();
                if ("onNotificationPosted".equals(n) && m.getParameterCount() == 2) {
                    module.hook(m).intercept(chain -> {
                        Object res = chain.proceed();
                        try {
                            Object[] args = chain.getArgs().toArray();
                            if (args[0] instanceof StatusBarNotification sbn) {
                                NotificationListenerService.RankingMap map =
                                        (args[1] instanceof NotificationListenerService.RankingMap rm) ? rm : null;
                                handleNotificationPosted(sbn, map);
                            }
                        } catch (Throwable ignored) {}
                        return res;
                    });
                    hooked++;
                } else if ("onNotificationRemoved".equals(n) && m.getParameterCount() == 3) {
                    module.hook(m).intercept(chain -> {
                        Object res = chain.proceed();
                        try {
                            Object[] args = chain.getArgs().toArray();
                            if (args[0] instanceof StatusBarNotification sbn) {
                                String key = sbn.getKey();
                                if (key != null && activeRecordNotifKeys.remove(key)) {
                                    syncScreenRecordingState();
                                }
                                MAIN_HANDLER.post(() -> {
                                    DynamicIslandOverlayView v = overlayView;
                                    if (v != null) v.removeNotification(key);
                                });
                            }
                        } catch (Throwable ignored) {}
                        return res;
                    });
                    hooked++;
                }
            }
            logInfo("Hooked NotificationListener methods: " + hooked);
        } catch (Throwable t) {
            logWarn("NotificationListener hook warning: " + t.getMessage());
        }
    }

    private static boolean isActiveScreenRecordNotification(StatusBarNotification sbn) {
        try {
            Notification n = sbn.getNotification();
            if (n == null) return false;
            boolean ongoing = !sbn.isClearable()
                    || (n.flags & Notification.FLAG_ONGOING_EVENT) != 0
                    || (n.flags & Notification.FLAG_FOREGROUND_SERVICE) != 0;
            if (!ongoing) return false;
            if (Notification.CATEGORY_CALL.equals(n.category)) return false;

            Bundle extras = n.extras;
            boolean indeterminate = extras != null
                    && extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE, false);
            if (indeterminate) return false;

            String pkg = sbn.getPackageName();
            String ch = n.getChannelId() != null ? n.getChannelId().toLowerCase(Locale.ROOT) : "";
            boolean isRecChannel = (ch.contains("screen_record") || ch.contains("screenrecord"))
                    && !ch.contains("saved");
            boolean hasChrono = extras != null
                    && extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false);

            if ("com.android.systemui".equals(pkg)) {
                if (isRecChannel || hasChrono) {
                    return true;
                }
                String tag = sbn.getTag() != null ? sbn.getTag().toLowerCase(Locale.ROOT) : "";
                if (tag.contains("screen_record") || tag.contains("screenrecord")) {
                    return true;
                }
            }
            return isRecChannel;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static boolean isPackageBlocked(SharedPreferences prefs, String pkg) {
        if (TextUtils.isEmpty(pkg)) return false;
        String raw = prefs.getString(TransiOSPrefs.KEY_DI_NOTIF_BLOCKED_PKGS, "");
        if (TextUtils.isEmpty(raw)) return false;
        String[] parts = raw.split(",");
        for (String p : parts) {
            if (pkg.equals(p.trim())) {
                return true;
            }
        }
        return false;
    }

    private static void handleNotificationPosted(
            StatusBarNotification sbn,
            @Nullable NotificationListenerService.RankingMap rankingMap
    ) {
        Notification n = sbn.getNotification();
        if (n == null) return;

        String sbnKey = sbn.getKey();
        if (isActiveScreenRecordNotification(sbn)) {
            if (sbnKey != null) {
                activeRecordNotifKeys.add(sbnKey);
                syncScreenRecordingState();
            }
            return;
        } else if (sbnKey != null && activeRecordNotifKeys.remove(sbnKey)) {
            syncScreenRecordingState();
        }

        SharedPreferences prefs = activePrefs;
        Context ctx = hostContext;
        if (prefs == null || ctx == null) return;
        if (!prefs.getBoolean(TransiOSPrefs.KEY_MASTER_ENABLED, true)
                || !prefs.getBoolean(TransiOSPrefs.KEY_DI_ENABLED, true)
                || !prefs.getBoolean(TransiOSPrefs.KEY_DI_NOTIFICATIONS, true)) {
            return;
        }

        if ((n.flags & Notification.FLAG_GROUP_SUMMARY) != 0) return;

        String pkg = sbn.getPackageName();
        if (isPackageBlocked(prefs, pkg)) return;

        Bundle extras = n.extras;
        if (extras != null && extras.containsKey(Notification.EXTRA_MEDIA_SESSION)) {
            return;
        }

        boolean isCall = Notification.CATEGORY_CALL.equals(n.category) || n.fullScreenIntent != null;
        if (!sbn.isClearable() && !isCall) {
            return;
        }
        if ("com.android.systemui".equals(pkg) && !isCall) {
            String ch = n.getChannelId();
            if (ch != null && (ch.contains("screen_record") || ch.contains("Alert"))) {
                return;
            }
        }

        int importance = NotificationManager.IMPORTANCE_DEFAULT;
        if (rankingMap != null) {
            NotificationListenerService.Ranking ranking = new NotificationListenerService.Ranking();
            if (rankingMap.getRanking(sbnKey, ranking)) {
                importance = ranking.getImportance();
                if (ranking.isSuspended()) return;
            }
        }

        boolean highOnly = prefs.getBoolean(TransiOSPrefs.KEY_DI_NOTIF_HIGH_ONLY, true);
        boolean passesImportance = isCall
                || importance >= NotificationManager.IMPORTANCE_HIGH
                || Notification.CATEGORY_MESSAGE.equals(n.category)
                || Notification.CATEGORY_ALARM.equals(n.category)
                || (!highOnly && importance >= NotificationManager.IMPORTANCE_DEFAULT);
        if (!passesImportance) return;

        CharSequence rawTitle = extras != null ? extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE) : null;
        if (TextUtils.isEmpty(rawTitle) && extras != null) {
            rawTitle = extras.getCharSequence(Notification.EXTRA_TITLE);
        }
        CharSequence rawText = extras != null ? extras.getCharSequence(Notification.EXTRA_TEXT) : null;
        if (TextUtils.isEmpty(rawText) && extras != null) {
            rawText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT);
        }

        String titleStr = rawTitle != null ? rawTitle.toString().trim() : "";
        String textStr = rawText != null ? rawText.toString().trim() : "";
        if (titleStr.isEmpty() && textStr.isEmpty()) return;

        long nowElapsed = SystemClock.elapsedRealtime();
        String sig = pkg + "|" + titleStr + "|" + textStr;
        if (sig.equals(lastNotifDedupSig) && (nowElapsed - lastNotifTimeElapsed) < 2500L) {
            return;
        }
        lastNotifDedupSig = sig;
        lastNotifTimeElapsed = nowElapsed;

        DynamicIslandOverlayView.NotificationPayload payload = new DynamicIslandOverlayView.NotificationPayload();
        payload.key = sbnKey;
        payload.packageName = pkg;
        payload.title = titleStr;
        payload.text = textStr;
        payload.isCall = isCall;
        payload.contentIntent = n.contentIntent != null ? n.contentIntent : n.fullScreenIntent;

        try {
            PackageManager pm = ctx.getPackageManager();
            ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
            CharSequence lbl = pm.getApplicationLabel(ai);
            payload.appLabel = lbl != null ? lbl.toString() : pkg;
        } catch (Throwable ignored) {
            payload.appLabel = pkg;
        }

        payload.appIcon = loadAppIconBitmap(ctx, pkg, sbn.getUser(), 96);
        if (payload.appIcon != null) {
            payload.accentColor = extractVibrantColor(payload.appIcon);
        }

        Context pkgCtx = null;
        try {
            pkgCtx = ctx.createPackageContext(pkg, 0);
        } catch (Throwable ignored) {}

        try {
            Icon large = n.getLargeIcon();
            if (large != null) {
                Drawable ld = loadIconDrawable(large, ctx, pkgCtx);
                payload.avatar = drawableToBitmap(ld, 96);
            }
        } catch (Throwable ignored) {}

        try {
            Icon small = n.getSmallIcon();
            if (small != null) {
                Drawable sd = loadIconDrawable(small, ctx, pkgCtx);
                if (sd != null) payload.smallIcon = sd.mutate();
            }
        } catch (Throwable ignored) {}

        if (n.actions != null && n.actions.length > 0) {
            Notification.Action a1 = n.actions[0];
            if (a1 != null && !TextUtils.isEmpty(a1.title) && a1.actionIntent != null) {
                payload.action1Title = a1.title.toString();
                payload.action1Intent = a1.actionIntent;
            }
            if (n.actions.length > 1) {
                Notification.Action a2 = n.actions[1];
                if (a2 != null && !TextUtils.isEmpty(a2.title) && a2.actionIntent != null) {
                    payload.action2Title = a2.title.toString();
                    payload.action2Intent = a2.actionIntent;
                }
            }
        }

        MAIN_HANDLER.post(() -> {
            DynamicIslandOverlayView v = overlayView;
            if (v != null) {
                v.postNotification(payload);
            }
        });
    }

    @Nullable
    private static Drawable loadIconDrawable(@NonNull Icon icon, @NonNull Context sysCtx, @Nullable Context pkgCtx) {
        try {
            Drawable d = icon.loadDrawable(sysCtx);
            if (d != null) return d;
        } catch (Throwable ignored) {}
        if (pkgCtx != null) {
            try {
                return icon.loadDrawable(pkgCtx);
            } catch (Throwable ignored) {}
        }
        return null;
    }

    @Nullable
    private static Bitmap loadAppIconBitmap(
            @NonNull Context ctx,
            @NonNull String pkg,
            @Nullable UserHandle user,
            int maxPx
    ) {
        try {
            String cacheKey = pkg + ":" + (user != null ? user.hashCode() : 0) + ":" + maxPx;
            Bitmap cached = appIconCache.get(cacheKey);
            if (cached != null && !cached.isRecycled()) {
                return cached;
            }
            PackageManager pm = ctx.getPackageManager();
            Drawable d = null;
            try {
                d = pm.getApplicationIcon(pkg);
            } catch (Throwable ignored) {}
            if (d == null) {
                try {
                    ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
                    d = ai.loadIcon(pm);
                } catch (Throwable ignored) {}
            }
            if (d == null) return null;
            if (user != null) {
                try {
                    Drawable badged = pm.getUserBadgedIcon(d, user);
                    if (badged != null) d = badged;
                } catch (Throwable ignored) {}
            }
            Bitmap bmp = drawableToBitmap(d, maxPx);
            if (bmp != null) {
                if (appIconCache.size() > 64) {
                    appIconCache.clear();
                }
                appIconCache.put(cacheKey, bmp);
            }
            return bmp;
        } catch (Throwable ignored) {
            return null;
        }
    }

    @Nullable
    private static Bitmap drawableToBitmap(@Nullable Drawable d, int maxPx) {
        if (d == null) return null;
        try {
            if (d instanceof BitmapDrawable bd && bd.getBitmap() != null && !bd.getBitmap().isRecycled()) {
                return scaleDownBitmap(bd.getBitmap(), maxPx);
            }
            int w;
            int h;
            if (d instanceof AdaptiveIconDrawable) {
                w = maxPx;
                h = maxPx;
            } else {
                int iw = d.getIntrinsicWidth();
                int ih = d.getIntrinsicHeight();
                if (iw > 0 && ih > 0) {
                    float scale = Math.min(maxPx / (float) iw, maxPx / (float) ih);
                    w = Math.max(1, Math.round(iw * scale));
                    h = Math.max(1, Math.round(ih * scale));
                } else {
                    w = maxPx;
                    h = maxPx;
                }
            }
            Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(bmp);
            d.setBounds(0, 0, w, h);
            d.draw(c);
            return bmp;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static void startSystemEventBroadcasts(Context appCtx) {
        try {
            AudioManager am = appCtx.getSystemService(AudioManager.class);
            if (am != null) {
                lastRingerMode = am.getRingerMode();
            }
            NotificationManager nm = appCtx.getSystemService(NotificationManager.class);
            if (nm != null) {
                lastDndFilter = nm.getCurrentInterruptionFilter();
            }

            IntentFilter filter = new IntentFilter();
            filter.addAction(Intent.ACTION_BATTERY_CHANGED);
            filter.addAction(AudioManager.RINGER_MODE_CHANGED_ACTION);
            filter.addAction(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED);
            filter.addAction(BluetoothDevice.ACTION_ACL_CONNECTED);
            filter.addAction(Intent.ACTION_SCREEN_OFF);
            filter.addAction(Intent.ACTION_SCREEN_ON);
            filter.addAction(Intent.ACTION_USER_PRESENT);

            BroadcastReceiver receiver = new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {
                    try {
                        if (intent == null || intent.getAction() == null) return;
                        DynamicIslandOverlayView view = overlayView;
                        if (view == null) return;
                        SharedPreferences sp = activePrefs;
                        String lang = Locale.getDefault().getLanguage();

                        switch (intent.getAction()) {
                            case Intent.ACTION_SCREEN_OFF -> view.setKeyguardLocked(true);
                            case Intent.ACTION_USER_PRESENT -> view.setKeyguardLocked(false);
                            case Intent.ACTION_SCREEN_ON -> {
                                KeyguardManager km = appCtx.getSystemService(KeyguardManager.class);
                                view.setKeyguardLocked(km != null && km.isKeyguardLocked());
                            }
                            case Intent.ACTION_BATTERY_CHANGED -> {
                                int lvl = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                                int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                                int pct = (lvl >= 0 && scale > 0)
                                        ? Math.max(0, Math.min(100, Math.round((lvl * 100f) / scale)))
                                        : lastBatteryLevel;
                                int plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0);
                                int status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
                                boolean chargingNow = plugged != 0 || status == BatteryManager.BATTERY_STATUS_CHARGING;

                                if (!initialBatterySeen) {
                                    initialBatterySeen = true;
                                    wasCharging = chargingNow;
                                    lastBatteryLevel = pct;
                                    return;
                                }
                                boolean allowCharging = sp == null || sp.getBoolean(TransiOSPrefs.KEY_DI_EVENT_CHARGING, true);
                                boolean allowLowBat = sp == null || sp.getBoolean(TransiOSPrefs.KEY_DI_EVENT_LOW_BAT, true);
                                int lowThresh = sp != null ? sp.getInt(TransiOSPrefs.KEY_DI_EVENT_LOW_BAT_PCT, 20) : 20;

                                if (chargingNow && !wasCharging && allowCharging) {
                                    String label = switch (lang) {
                                        case "tr" -> "Şarj Oluyor";
                                        case "ru" -> "Зарядка";
                                        default -> "Charging";
                                    };
                                    view.triggerSystemEvent(DynamicIslandOverlayView.EVENT_CHARGING, label, pct + "%", pct);
                                } else if (!chargingNow && allowLowBat && pct <= lowThresh && lastBatteryLevel > lowThresh) {
                                    String label = switch (lang) {
                                        case "tr" -> "Düşük Pil";
                                        case "ru" -> "Низкий заряд";
                                        default -> "Low Battery";
                                    };
                                    view.triggerSystemEvent(DynamicIslandOverlayView.EVENT_LOW_BATTERY, label, pct + "%", pct);
                                }
                                wasCharging = chargingNow;
                                lastBatteryLevel = pct;
                            }
                            case AudioManager.RINGER_MODE_CHANGED_ACTION -> {
                                if (sp != null && !sp.getBoolean(TransiOSPrefs.KEY_DI_EVENT_RINGER, true)) return;
                                int mode = intent.getIntExtra(AudioManager.EXTRA_RINGER_MODE, -1);
                                if (mode == -1 || mode == lastRingerMode) return;
                                lastRingerMode = mode;
                                if (mode == AudioManager.RINGER_MODE_SILENT) {
                                    String s = "tr".equals(lang) ? "Sessiz" : ("ru".equals(lang) ? "Без звука" : "Silent");
                                    view.triggerSystemEvent(DynamicIslandOverlayView.EVENT_RINGER_SILENT, s, s, lastBatteryLevel);
                                } else if (mode == AudioManager.RINGER_MODE_VIBRATE) {
                                    String s = "tr".equals(lang) ? "Titreşim" : ("ru".equals(lang) ? "Вибрация" : "Vibrate");
                                    view.triggerSystemEvent(DynamicIslandOverlayView.EVENT_RINGER_VIBRATE, s, s, lastBatteryLevel);
                                } else if (mode == AudioManager.RINGER_MODE_NORMAL) {
                                    String s = "tr".equals(lang) ? "Zil" : ("ru".equals(lang) ? "Звонок" : "Ring");
                                    view.triggerSystemEvent(DynamicIslandOverlayView.EVENT_RINGER_NORMAL, s, s, lastBatteryLevel);
                                }
                            }
                            case NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED -> {
                                if (sp != null && !sp.getBoolean(TransiOSPrefs.KEY_DI_EVENT_DND, true)) return;
                                NotificationManager n = appCtx.getSystemService(NotificationManager.class);
                                if (n == null) return;
                                int f = n.getCurrentInterruptionFilter();
                                if (f == lastDndFilter) return;
                                lastDndFilter = f;
                                boolean on = f != NotificationManager.INTERRUPTION_FILTER_ALL
                                        && f != NotificationManager.INTERRUPTION_FILTER_UNKNOWN;
                                if (on) {
                                    String s = "tr".equals(lang) ? "Rahatsız Etmeyin" : ("ru".equals(lang) ? "Не беспокоить" : "Do Not Disturb");
                                    view.triggerSystemEvent(DynamicIslandOverlayView.EVENT_DND_ON, s, s, lastBatteryLevel);
                                } else {
                                    String s = "tr".equals(lang) ? "Odak Kapalı" : ("ru".equals(lang) ? "Фокус выкл." : "Focus Off");
                                    view.triggerSystemEvent(DynamicIslandOverlayView.EVENT_DND_OFF, s, s, lastBatteryLevel);
                                }
                            }
                            case BluetoothDevice.ACTION_ACL_CONNECTED -> {
                                if (sp != null && !sp.getBoolean(TransiOSPrefs.KEY_DI_EVENT_BLUETOOTH, true)) return;
                                BluetoothDevice dev = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice.class);
                                String name = "Bluetooth";
                                if (dev != null) {
                                    try {
                                        String alias = dev.getAlias();
                                        if (!TextUtils.isEmpty(alias)) name = alias;
                                        else if (!TextUtils.isEmpty(dev.getName())) name = dev.getName();
                                    } catch (Throwable ignored) {}
                                }
                                view.triggerSystemEvent(DynamicIslandOverlayView.EVENT_BLUETOOTH, name, name, lastBatteryLevel);
                            }
                        }
                    } catch (Throwable ignored) {}
                }
            };
            appCtx.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED);
        } catch (Throwable t) {
            logWarn("System event broadcasts warning: " + t.getMessage());
        }
    }
}
