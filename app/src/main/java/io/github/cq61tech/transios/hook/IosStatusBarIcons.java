package io.github.cq61tech.transios.hook;

import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.CornerPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public final class IosStatusBarIcons {
    public static final int IOS_GREEN = 0xFF34C759;
    public static final int IOS_YELLOW_DARK = 0xFFFFD60A;
    public static final int IOS_YELLOW_LIGHT = 0xFFF5B800;
    public static final int IOS_RED = 0xFFFF3B30;

    private static final float INACTIVE_ALPHA = 0.28f;

    private IosStatusBarIcons() {}

    public static boolean isLightColor(int color) {
        int r = Color.red(color);
        int g = Color.green(color);
        int b = Color.blue(color);
        double lum = 0.2126 * r + 0.7152 * g + 0.0722 * b;
        return lum > 140.0;
    }

    public static int multiplyAlpha(int color, float factor) {
        int baseAlpha = Color.alpha(color);
        int outAlpha = Math.max(0, Math.min(255, Math.round(baseAlpha * factor)));
        return (color & 0x00FFFFFF) | (outAlpha << 24);
    }

    public static void drawSignal(
            @NonNull Canvas canvas,
            float left,
            float top,
            float width,
            float height,
            float density,
            @NonNull String era,
            int level,
            int maxLevel,
            boolean disconnected,
            int tintColor
    ) {
        if (width <= 0f || height <= 0f) return;

        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        int safeMax = Math.max(1, maxLevel);
        int clampedLevel = disconnected ? 0 : Math.max(0, Math.min(level, safeMax));

        if ("ios10".equals(era)) {
            int count = 5;
            int filled = scaleSignalBars(clampedLevel, safeMax, count);
            float gap = 1.05f * density;
            float maxDiameter = (width - gap * (count - 1)) / count;
            float diameter = Math.min(height * 0.56f, Math.max(1f, maxDiameter));
            float totalW = diameter * count + gap * (count - 1);
            float startX = left + (width - totalW) / 2f;
            float cy = top + height / 2f;
            float radius = diameter / 2f;
            float strokeW = Math.max(1f, 0.85f * density);

            for (int i = 0; i < count; i++) {
                float cx = startX + i * (diameter + gap) + radius;
                if (i < filled) {
                    paint.setStyle(Paint.Style.FILL);
                    paint.setColor(tintColor);
                    canvas.drawCircle(cx, cy, radius, paint);
                } else {
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(strokeW);
                    paint.setColor(multiplyAlpha(tintColor, 0.80f));
                    canvas.drawCircle(cx, cy, Math.max(0.5f, radius - strokeW / 2f), paint);
                }
            }
            return;
        }

        if ("ios6".equals(era)) {
            float[] ratios = {0.28f, 0.45f, 0.63f, 0.81f, 1.00f};
            int count = ratios.length;
            int filled = scaleSignalBars(clampedLevel, safeMax, count);
            float gap = 1.20f * density;
            float barW = Math.max(1f, (width - gap * (count - 1)) / count);
            float radius = 0.25f * density;
            RectF rect = new RectF();
            paint.setStyle(Paint.Style.FILL);

            for (int i = 0; i < count; i++) {
                float barH = height * ratios[i];
                float x = left + i * (barW + gap);
                float y = top + height - barH;
                rect.set(x, y, x + barW, top + height);
                paint.setColor(i < filled ? tintColor : multiplyAlpha(tintColor, INACTIVE_ALPHA));
                canvas.drawRoundRect(rect, radius, radius, paint);
            }
            return;
        }

        float[] ratios = {0.36f, 0.55f, 0.77f, 1.00f};
        int count = ratios.length;
        int filled = scaleSignalBars(clampedLevel, safeMax, count);
        float gap = Math.min(1.65f * density, width * 0.11f);
        float barW = Math.max(1f, (width - gap * (count - 1)) / count);
        float radius = "ios27".equals(era) ? (barW / 2f) : Math.min(barW / 2f, 0.95f * density);
        RectF rect = new RectF();
        paint.setStyle(Paint.Style.FILL);

        for (int i = 0; i < count; i++) {
            float barH = height * ratios[i];
            float x = left + i * (barW + gap);
            float y = top + height - barH;
            rect.set(x, y, x + barW, top + height);
            paint.setColor(i < filled ? tintColor : multiplyAlpha(tintColor, INACTIVE_ALPHA));
            canvas.drawRoundRect(rect, radius, radius, paint);
        }
    }

    private static int scaleSignalBars(int level, int maxLevel, int targetBars) {
        if (level <= 0) return 0;
        if (level >= maxLevel) return targetBars;
        int mapped = Math.round((level / (float) maxLevel) * targetBars);
        return Math.max(1, Math.min(targetBars, mapped));
    }

    public static void drawWifi(
            @NonNull Canvas canvas,
            float left,
            float top,
            float width,
            float height,
            float density,
            @NonNull String era,
            int level,
            int tintColor,
            @Nullable ColorFilter colorFilter
    ) {
        if (width <= 0f || height <= 0f) return;

        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        if (colorFilter != null) {
            paint.setColorFilter(colorFilter);
        }

        float cx = left + width / 2f;
        float apexY = top + height * 0.91f;

        if ("ios27".equals(era)) {
            float stroke = Math.min(height * 0.18f, 1.92f * density);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeWidth(stroke);

            float outerR = height * 0.80f;
            RectF outerOval = new RectF(cx - outerR, apexY - outerR, cx + outerR, apexY + outerR);
            paint.setColor(level >= 3 ? tintColor : multiplyAlpha(tintColor, INACTIVE_ALPHA));
            canvas.drawArc(outerOval, 229f, 82f, false, paint);

            float midR = height * 0.50f;
            RectF midOval = new RectF(cx - midR, apexY - midR, cx + midR, apexY + midR);
            paint.setColor(level >= 2 ? tintColor : multiplyAlpha(tintColor, INACTIVE_ALPHA));
            canvas.drawArc(midOval, 231f, 78f, false, paint);

            paint.setStyle(Paint.Style.FILL);
            float dotR = Math.min(height * 0.145f, 1.52f * density);
            paint.setColor(level >= 1 ? tintColor : multiplyAlpha(tintColor, INACTIVE_ALPHA));
            canvas.drawCircle(cx, apexY - dotR * 0.85f, dotR, paint);
            return;
        }

        paint.setStyle(Paint.Style.FILL);
        boolean ios6 = "ios6".equals(era);
        boolean ios10 = "ios10".equals(era);

        float thickness;
        float startDeg;
        float sweepDeg;
        float cornerDp;
        if (ios6) {
            thickness = Math.min(height * 0.19f, 1.85f * density);
            startDeg = 222f;
            sweepDeg = 96f;
            cornerDp = 0.08f;
        } else if (ios10) {
            thickness = Math.min(height * 0.125f, 1.22f * density);
            startDeg = 228f;
            sweepDeg = 84f;
            cornerDp = 0.20f;
        } else {
            thickness = Math.min(height * 0.165f, 1.60f * density);
            startDeg = 226f;
            sweepDeg = 88f;
            cornerDp = 0.35f;
        }

        paint.setPathEffect(new CornerPathEffect(cornerDp * density));

        float outerR = height * (ios10 ? 0.91f : 0.89f);
        Path outerBand = buildAnnularSector(cx, apexY, outerR, Math.max(0.5f, outerR - thickness), startDeg, sweepDeg);
        paint.setColor(level >= 3 ? tintColor : multiplyAlpha(tintColor, INACTIVE_ALPHA));
        canvas.drawPath(outerBand, paint);

        float midR = height * (ios10 ? 0.61f : 0.59f);
        Path midBand = buildAnnularSector(cx, apexY, midR, Math.max(0.5f, midR - thickness), startDeg, sweepDeg);
        paint.setColor(level >= 2 ? tintColor : multiplyAlpha(tintColor, INACTIVE_ALPHA));
        canvas.drawPath(midBand, paint);

        paint.setPathEffect(null);
        float dotR = Math.min(height * (ios10 ? 0.105f : 0.128f), (ios10 ? 1.15f : 1.40f) * density);
        paint.setColor(level >= 1 ? tintColor : multiplyAlpha(tintColor, INACTIVE_ALPHA));
        canvas.drawCircle(cx, apexY - dotR * 0.96f, dotR, paint);
    }

    public static void drawAirplane(
            @NonNull Canvas canvas,
            float left,
            float top,
            float width,
            float height,
            float density,
            int tintColor
    ) {
        if (width <= 0f || height <= 0f) return;

        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(tintColor);
        paint.setPathEffect(new CornerPathEffect(0.45f * density));

        float cy = top + height / 2f;
        float fuseHalf = height * 0.085f;

        Path p = new Path();
        p.moveTo(left + width * 0.95f, cy);
        p.lineTo(left + width * 0.84f, cy - fuseHalf);
        p.lineTo(left + width * 0.60f, cy - fuseHalf);
        p.lineTo(left + width * 0.36f, top + height * 0.04f);
        p.lineTo(left + width * 0.25f, top + height * 0.04f);
        p.lineTo(left + width * 0.40f, cy - fuseHalf);
        p.lineTo(left + width * 0.21f, cy - fuseHalf);
        p.lineTo(left + width * 0.08f, top + height * 0.23f);
        p.lineTo(left + width * 0.02f, top + height * 0.23f);
        p.lineTo(left + width * 0.10f, cy);
        p.lineTo(left + width * 0.02f, top + height * 0.77f);
        p.lineTo(left + width * 0.08f, top + height * 0.77f);
        p.lineTo(left + width * 0.21f, cy + fuseHalf);
        p.lineTo(left + width * 0.40f, cy + fuseHalf);
        p.lineTo(left + width * 0.25f, top + height * 0.96f);
        p.lineTo(left + width * 0.36f, top + height * 0.96f);
        p.lineTo(left + width * 0.60f, cy + fuseHalf);
        p.lineTo(left + width * 0.84f, cy + fuseHalf);
        p.close();

        canvas.drawPath(p, paint);
    }

    public static void drawCrescentMoon(
            @NonNull Canvas canvas,
            float left,
            float top,
            float width,
            float height,
            int tintColor
    ) {
        if (width <= 0f || height <= 0f) return;

        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(tintColor);

        float size = Math.min(width, height);
        float cx = left + width / 2f;
        float cy = top + height / 2f;
        float outerR = size * 0.44f;

        Path moon = new Path();
        moon.addCircle(cx - outerR * 0.06f, cy + outerR * 0.04f, outerR, Path.Direction.CW);

        Path cutout = new Path();
        cutout.addCircle(cx + outerR * 0.40f, cy - outerR * 0.36f, outerR * 0.80f, Path.Direction.CW);

        moon.op(cutout, Path.Op.DIFFERENCE);
        canvas.drawPath(moon, paint);
    }

    private static Path buildAnnularSector(
            float cx,
            float cy,
            float outerR,
            float innerR,
            float startDeg,
            float sweepDeg
    ) {
        Path path = new Path();
        RectF outerRect = new RectF(cx - outerR, cy - outerR, cx + outerR, cy + outerR);
        RectF innerRect = new RectF(cx - innerR, cy - innerR, cx + innerR, cy + innerR);
        path.arcTo(outerRect, startDeg, sweepDeg, true);
        path.arcTo(innerRect, startDeg + sweepDeg, -sweepDeg, false);
        path.close();
        return path;
    }

    public static final class IosSignalDrawable extends Drawable {
        private final float density;
        private String era;
        private int signalLevel;
        private int maxLevel;
        private boolean disconnected;
        private boolean airplaneMode;
        private int tintColor = Color.WHITE;
        private int alpha = 255;
        private ColorFilter colorFilter;

        public IosSignalDrawable(float density, @NonNull String era, int signalLevel, int maxLevel) {
            this.density = density;
            this.era = era;
            this.signalLevel = signalLevel;
            this.maxLevel = Math.max(1, maxLevel);
        }

        public void updateState(@NonNull String era, int signalLevel, int maxLevel, boolean disconnected) {
            updateState(era, signalLevel, maxLevel, disconnected, this.airplaneMode);
        }

        public void updateState(
                @NonNull String era,
                int signalLevel,
                int maxLevel,
                boolean disconnected,
                boolean airplaneMode
        ) {
            this.era = era;
            this.signalLevel = signalLevel;
            this.maxLevel = Math.max(1, maxLevel);
            this.disconnected = disconnected;
            this.airplaneMode = airplaneMode;
            invalidateSelf();
        }

        @Override
        public int getIntrinsicWidth() {
            if (airplaneMode) {
                return Math.round(14.5f * density);
            }
            float dp = "ios10".equals(era) ? 20.5f : ("ios6".equals(era) ? 17.5f : 17.0f);
            return Math.round(dp * density);
        }

        @Override
        public int getIntrinsicHeight() {
            return Math.round((airplaneMode ? 12.0f : 11.5f) * density);
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            Rect b = getBounds();
            int effectiveColor = multiplyAlpha(tintColor, alpha / 255f);
            if (airplaneMode) {
                drawAirplane(canvas, b.left, b.top, b.width(), b.height(), density, effectiveColor);
                return;
            }
            drawSignal(
                    canvas,
                    b.left,
                    b.top,
                    b.width(),
                    b.height(),
                    density,
                    era,
                    signalLevel,
                    maxLevel,
                    disconnected,
                    effectiveColor
            );
        }

        @Override
        public void setAlpha(int alpha) {
            this.alpha = alpha;
            invalidateSelf();
        }

        @Override
        public void setColorFilter(@Nullable ColorFilter colorFilter) {
            this.colorFilter = colorFilter;
            invalidateSelf();
        }

        @Override
        public void setTint(int tintColor) {
            this.tintColor = tintColor;
            invalidateSelf();
        }

        @Override
        public void setTintList(@Nullable ColorStateList tint) {
            if (tint != null) {
                this.tintColor = tint.getDefaultColor();
                invalidateSelf();
            }
        }

        @Nullable
        @Override
        public ColorFilter getColorFilter() {
            return colorFilter;
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    public static final class IosMoonDrawable extends Drawable {
        private final float density;
        private int tintColor = Color.WHITE;
        private int alpha = 255;

        public IosMoonDrawable(float density) {
            this.density = density;
        }

        @Override
        public int getIntrinsicWidth() {
            return Math.round(12.0f * density);
        }

        @Override
        public int getIntrinsicHeight() {
            return Math.round(12.0f * density);
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            Rect b = getBounds();
            int effectiveColor = multiplyAlpha(tintColor, alpha / 255f);
            drawCrescentMoon(canvas, b.left, b.top, b.width(), b.height(), effectiveColor);
        }

        @Override
        public void setTint(int tintColor) {
            if (this.tintColor != tintColor) {
                this.tintColor = tintColor;
                invalidateSelf();
            }
        }

        @Override
        public void setAlpha(int alpha) {
            this.alpha = alpha;
            invalidateSelf();
        }

        @Override
        public void setColorFilter(@Nullable ColorFilter colorFilter) {}

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    public static final class IosWifiDrawable extends Drawable {
        private final float density;
        private String era;
        private int wifiLevel;
        private int tintColor = Color.WHITE;
        private int alpha = 255;
        private ColorFilter colorFilter;

        public IosWifiDrawable(float density, @NonNull String era, int wifiLevel) {
            this.density = density;
            this.era = era;
            this.wifiLevel = wifiLevel;
        }

        public void updateState(@NonNull String era, int wifiLevel) {
            if (!era.equals(this.era) || this.wifiLevel != wifiLevel) {
                this.era = era;
                this.wifiLevel = wifiLevel;
                invalidateSelf();
            }
        }

        public int getWifiLevel() {
            return wifiLevel;
        }

        @Override
        public int getIntrinsicWidth() {
            return Math.round(15.5f * density);
        }

        @Override
        public int getIntrinsicHeight() {
            return Math.round(11.5f * density);
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            Rect b = getBounds();
            int effectiveColor = multiplyAlpha(tintColor, alpha / 255f);
            drawWifi(
                    canvas,
                    b.left,
                    b.top,
                    b.width(),
                    b.height(),
                    density,
                    era,
                    wifiLevel,
                    effectiveColor,
                    colorFilter
            );
        }

        @Override
        public void setAlpha(int alpha) {
            this.alpha = alpha;
            invalidateSelf();
        }

        @Override
        public void setColorFilter(@Nullable ColorFilter colorFilter) {
            this.colorFilter = colorFilter;
            invalidateSelf();
        }

        @Override
        public void setTint(int tintColor) {
            this.tintColor = tintColor;
            invalidateSelf();
        }

        @Override
        public void setTintList(@Nullable ColorStateList tint) {
            if (tint != null) {
                this.tintColor = tint.getDefaultColor();
                invalidateSelf();
            }
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    public static final class IosBatteryDrawable extends Drawable {
        private final float density;
        private final Paint shapePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        private final Typeface boldTypeface = Typeface.create(Typeface.SANS_SERIF, 700, false);
        private final Typeface condensedBoldTypeface = Typeface.create("sans-serif-condensed", Typeface.BOLD);

        private String era = "ios26";
        private String percentMode = "inside";
        private int level = 84;
        private boolean charging = false;
        private boolean powerSave = false;
        private int tintColor = Color.WHITE;
        private int alpha = 255;

        public IosBatteryDrawable(float density) {
            this.density = density;
            textPaint.setTextAlign(Paint.Align.LEFT);
        }

        public void updateState(
                @NonNull String era,
                @NonNull String percentMode,
                int level,
                boolean charging,
                boolean powerSave,
                int tintColor
        ) {
            this.era = era;
            this.percentMode = percentMode;
            this.level = Math.max(0, Math.min(100, level));
            this.charging = charging;
            this.powerSave = powerSave;
            this.tintColor = tintColor;
            invalidateSelf();
        }

        public void setTintColor(int tintColor) {
            if (this.tintColor != tintColor) {
                this.tintColor = tintColor;
                invalidateSelf();
            }
        }

        @Override
        public int getIntrinsicWidth() {
            if ("ios10".equals(era)) {
                return Math.round(26.5f * density);
            }
            float dp = "inside".equals(percentMode) ? 25.5f : 24.5f;
            return Math.round(dp * density);
        }

        @Override
        public int getIntrinsicHeight() {
            if ("ios10".equals(era)) {
                return Math.round(11.0f * density);
            }
            return Math.round(12.0f * density);
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            Rect b = getBounds();
            if (b.width() <= 0 || b.height() <= 0) return;

            float left = b.left;
            float top = b.top;
            float width = b.width();
            float height = b.height();

            int baseTint = multiplyAlpha(tintColor, alpha / 255f);
            boolean lightFg = isLightColor(baseTint);

            int fillColor;
            if (charging) {
                fillColor = multiplyAlpha(IOS_GREEN, alpha / 255f);
            } else if (powerSave) {
                fillColor = multiplyAlpha(lightFg ? IOS_YELLOW_DARK : IOS_YELLOW_LIGHT, alpha / 255f);
            } else if (level <= 20) {
                fillColor = multiplyAlpha(IOS_RED, alpha / 255f);
            } else {
                fillColor = baseTint;
            }

            boolean ios6 = "ios6".equals(era);
            boolean ios10 = "ios10".equals(era);
            boolean pillEra = "ios27".equals(era);
            boolean insideMode = "inside".equals(percentMode);

            float capW = (ios6 ? 1.60f : (pillEra ? 1.50f : 1.35f)) * density;
            float capGap = (ios6 ? 0.65f : 0.95f) * density;
            float bodyW = Math.max(4f, width - capW - capGap);
            float bodyH = height;

            float corner;
            if (ios6) {
                corner = 1.5f * density;
            } else if (pillEra) {
                corner = bodyH / 2f;
            } else if (ios10) {
                corner = 2.0f * density;
            } else if (insideMode) {
                corner = 3.8f * density;
            } else {
                corner = 3.4f * density;
            }

            float capH = bodyH * (ios6 ? 0.44f : (pillEra ? 0.32f : 0.36f));
            float capTop = top + (bodyH - capH) / 2f;
            float capLeft = left + bodyW + capGap;
            Path capPath = new Path();
            float leftCapR = pillEra ? (capW / 2f) : (0.3f * density);
            float[] capRadii = {
                    leftCapR, leftCapR,
                    capW, capW,
                    capW, capW,
                    leftCapR, leftCapR
            };
            capPath.addRoundRect(
                    new RectF(capLeft, capTop, capLeft + capW, capTop + capH),
                    capRadii,
                    Path.Direction.CW
            );
            shapePaint.setStyle(Paint.Style.FILL);
            boolean fullPill = (insideMode || pillEra) && level >= 99;
            shapePaint.setColor(fullPill ? fillColor : multiplyAlpha(baseTint, 0.42f));
            canvas.drawPath(capPath, shapePaint);

            if ((insideMode && !ios10) || pillEra) {
                RectF bodyRect = new RectF(left, top, left + bodyW, top + bodyH);
                Path bodyPath = new Path();
                bodyPath.addRoundRect(bodyRect, corner, corner, Path.Direction.CW);

                shapePaint.setStyle(Paint.Style.FILL);
                shapePaint.setColor(multiplyAlpha(baseTint, 0.36f));
                canvas.drawPath(bodyPath, shapePaint);

                float fillW = bodyW * (level / 100f);
                if (level > 0 && fillW < 2.0f * density) {
                    fillW = 2.0f * density;
                }
                if (fillW > 0f) {
                    int save = canvas.save();
                    canvas.clipPath(bodyPath);
                    shapePaint.setColor(fillColor);
                    canvas.drawRect(left, top, left + fillW, top + bodyH, shapePaint);
                    if (ios6) {
                        shapePaint.setColor(0x28FFFFFF);
                        canvas.drawRect(left, top, left + fillW, top + bodyH * 0.46f, shapePaint);
                    }
                    canvas.restoreToCount(save);
                }

                if (ios6) {
                    float strokeW = Math.max(1f, 0.95f * density);
                    float half = strokeW / 2f;
                    shapePaint.setStyle(Paint.Style.STROKE);
                    shapePaint.setStrokeWidth(strokeW);
                    shapePaint.setColor(multiplyAlpha(baseTint, 0.55f));
                    canvas.drawRoundRect(
                            new RectF(left + half, top + half, left + bodyW - half, top + bodyH - half),
                            corner,
                            corner,
                            shapePaint
                    );
                }

                if (insideMode) {
                    drawInsidePercentageAndBolt(
                            canvas,
                            left,
                            top,
                            bodyW,
                            bodyH,
                            left + fillW,
                            baseTint,
                            lightFg
                    );
                } else if (charging) {
                    drawCenteredBolt(canvas, left + bodyW / 2f, top + bodyH / 2f, bodyH * 0.62f, Color.WHITE, 0);
                }
            } else {
                float strokeW = Math.max(1f, (ios10 ? 0.90f : (ios6 ? 1.20f : 1.10f)) * density);
                float half = strokeW / 2f;
                RectF frameRect = new RectF(
                        left + half,
                        top + half,
                        left + bodyW - half,
                        top + bodyH - half
                );
                shapePaint.setStyle(Paint.Style.STROKE);
                shapePaint.setStrokeWidth(strokeW);
                shapePaint.setColor(multiplyAlpha(baseTint, ios10 ? 0.52f : 0.42f));
                canvas.drawRoundRect(frameRect, corner, corner, shapePaint);

                float pad = (ios10 ? 1.55f : 1.85f) * density;
                float maxInnerW = Math.max(0f, bodyW - pad * 2f);
                float fillW = maxInnerW * (level / 100f);
                if (level > 0 && fillW < 1.5f * density) {
                    fillW = Math.min(maxInnerW, 1.5f * density);
                }
                if (fillW > 0f) {
                    float innerCorner = Math.max(0.8f * density, corner - pad * 0.55f);
                    RectF innerRect = new RectF(
                            left + pad,
                            top + pad,
                            left + pad + fillW,
                            top + bodyH - pad
                    );
                    shapePaint.setStyle(Paint.Style.FILL);
                    shapePaint.setColor(fillColor);
                    canvas.drawRoundRect(innerRect, innerCorner, innerCorner, shapePaint);
                    if (ios6) {
                        int save = canvas.save();
                        Path p = new Path();
                        p.addRoundRect(innerRect, innerCorner, innerCorner, Path.Direction.CW);
                        canvas.clipPath(p);
                        shapePaint.setColor(0x28FFFFFF);
                        canvas.drawRect(innerRect.left, innerRect.top, innerRect.right, innerRect.top + innerRect.height() * 0.48f, shapePaint);
                        canvas.restoreToCount(save);
                    }
                }

                if (insideMode) {
                    drawInsidePercentageAndBolt(
                            canvas,
                            left,
                            top,
                            bodyW,
                            bodyH,
                            left + pad + fillW,
                            baseTint,
                            lightFg
                    );
                } else if (charging) {
                    int haloColor = lightFg ? Color.BLACK : Color.WHITE;
                    drawCenteredBolt(
                            canvas,
                            left + bodyW / 2f,
                            top + bodyH / 2f,
                            bodyH * 0.74f,
                            baseTint,
                            haloColor
                    );
                }
            }
        }

        private void drawInsidePercentageAndBolt(
                @NonNull Canvas canvas,
                float left,
                float top,
                float bodyW,
                float bodyH,
                float fillRightX,
                int baseTint,
                boolean lightFg
        ) {
            String digits = String.valueOf(level);
            boolean threeDigits = level >= 100;
            textPaint.setTypeface(threeDigits ? condensedBoldTypeface : boldTypeface);
            float textSize = bodyH * (threeDigits ? 0.68f : 0.74f);
            if (charging && threeDigits) {
                textSize *= 0.88f;
            }
            textPaint.setTextSize(textSize);
            textPaint.setLetterSpacing(threeDigits ? -0.05f : -0.03f);

            float textW = textPaint.measureText(digits);
            Paint.FontMetrics fm = textPaint.getFontMetrics();
            float baselineY = top + (bodyH - (fm.ascent + fm.descent)) / 2f;

            float boltH = bodyH * 0.56f;
            float boltW = boltH * 0.54f;
            float boltGap = charging ? (0.8f * density) : 0f;
            float totalW = charging ? (textW + boltGap + boltW) : textW;
            float startX = left + (bodyW - totalW) / 2f;
            float boltCenterX = startX + textW + boltGap + boltW / 2f;
            float boltCenterY = top + bodyH / 2f;

            int onFilledColor;
            if (charging || (!powerSave && level <= 20)) {
                onFilledColor = multiplyAlpha(Color.WHITE, alpha / 255f);
            } else if (powerSave) {
                onFilledColor = multiplyAlpha(Color.BLACK, alpha / 255f);
            } else {
                onFilledColor = multiplyAlpha(lightFg ? Color.BLACK : Color.WHITE, alpha / 255f);
            }
            int onUnfilledColor = baseTint;

            if (fillRightX > left) {
                int s1 = canvas.save();
                canvas.clipRect(left, top, Math.min(left + bodyW, fillRightX), top + bodyH);
                textPaint.setColor(onFilledColor);
                canvas.drawText(digits, startX, baselineY, textPaint);
                if (charging) {
                    drawCenteredBolt(canvas, boltCenterX, boltCenterY, boltH, onFilledColor, 0);
                }
                canvas.restoreToCount(s1);
            }

            if (fillRightX < left + bodyW) {
                int s2 = canvas.save();
                canvas.clipRect(Math.max(left, fillRightX), top, left + bodyW, top + bodyH);
                textPaint.setColor(onUnfilledColor);
                canvas.drawText(digits, startX, baselineY, textPaint);
                if (charging) {
                    drawCenteredBolt(canvas, boltCenterX, boltCenterY, boltH, onUnfilledColor, 0);
                }
                canvas.restoreToCount(s2);
            }
        }

        private void drawCenteredBolt(
                @NonNull Canvas canvas,
                float cx,
                float cy,
                float boltHeight,
                int boltColor,
                int haloColor
        ) {
            float h = boltHeight;
            float w = h * 0.56f;
            float x0 = cx - w / 2f;
            float y0 = cy - h / 2f;

            Path bolt = new Path();
            bolt.moveTo(x0 + w * 0.60f, y0);
            bolt.lineTo(x0 + w * 0.06f, y0 + h * 0.54f);
            bolt.lineTo(x0 + w * 0.46f, y0 + h * 0.54f);
            bolt.lineTo(x0 + w * 0.38f, y0 + h);
            bolt.lineTo(x0 + w * 0.94f, y0 + h * 0.44f);
            bolt.lineTo(x0 + w * 0.54f, y0 + h * 0.44f);
            bolt.close();

            if (haloColor != 0) {
                shapePaint.setStyle(Paint.Style.STROKE);
                shapePaint.setStrokeJoin(Paint.Join.ROUND);
                shapePaint.setStrokeWidth(1.1f * density);
                shapePaint.setColor(multiplyAlpha(haloColor, 0.85f));
                canvas.drawPath(bolt, shapePaint);
            }

            shapePaint.setStyle(Paint.Style.FILL);
            shapePaint.setColor(boltColor);
            canvas.drawPath(bolt, shapePaint);
        }

        @Override
        public void setAlpha(int alpha) {
            this.alpha = alpha;
            invalidateSelf();
        }

        @Override
        public void setColorFilter(@Nullable ColorFilter colorFilter) {
            shapePaint.setColorFilter(colorFilter);
            textPaint.setColorFilter(colorFilter);
            invalidateSelf();
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}
