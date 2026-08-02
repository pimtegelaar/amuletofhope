package com.amuletofhope.app;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.graphics.RectF;
import android.media.MediaPlayer;
import android.view.HapticFeedbackConstants;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.animation.CycleInterpolator;

public final class AmuletView extends View {
    private static final float DEGREES_PER_SCROLL_UNIT = 18f;
    private static final float HAPTIC_INTERVAL_DEGREES = 30f;
    private static final long DEFAULT_SHAKE_DURATION_MS = 400L;
    private static final float SHAKE_CYCLES_PER_SECOND = 6f;

    // The amulet's unrotated artwork is blue (~222 degrees of hue). A rotation of
    // ~138 degrees lands it on red (hue 0/360), so hue rotations near that amount
    // are treated as "the amulet is red".
    private static final float RED_HUE_ROTATION_DEGREES = 138f;
    private static final float RED_HUE_TOLERANCE_DEGREES = 20f;

    private final Bitmap amuletBitmap;
    private final Paint imagePaint = new Paint(
            Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG
    );
    private final RectF destination = new RectF();
    private final int touchSlopSquared;

    private float hueDegrees;
    private int lastHapticStep;
    private float downX;
    private float downY;
    private boolean isTap;
    private MediaPlayer mediaPlayer;

    public AmuletView(Context context, float initialHueDegrees) {
        super(context);

        amuletBitmap = BitmapFactory.decodeResource(getResources(), R.drawable.amulet);
        if (amuletBitmap == null) {
            throw new IllegalStateException("Unable to load the amulet image resource.");
        }

        int touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        touchSlopSquared = touchSlop * touchSlop;

        hueDegrees = wrapDegrees(initialHueDegrees);
        lastHapticStep = hapticStepFor(hueDegrees);

        setBackgroundColor(Color.BLACK);
        setFocusable(true);
        setFocusableInTouchMode(true);
        setDefaultFocusHighlightEnabled(false);
        setHapticFeedbackEnabled(true);
        setContentDescription(getResources().getString(R.string.amulet_description));

        updateColorFilter();
    }

    public float getHueDegrees() {
        return hueDegrees;
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        post(this::requestFocus);
    }

    @Override
    protected void onDetachedFromWindow() {
        releaseMediaPlayer();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);

        float side = Math.min(width, height) * 0.98f;
        float left = (width - side) / 2f;
        float top = (height - side) / 2f;
        destination.set(left, top, left + side, top + side);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(Color.BLACK);
        canvas.drawBitmap(amuletBitmap, null, destination, imagePaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                requestFocus();
                downX = event.getX();
                downY = event.getY();
                isTap = true;
                return true;

            case MotionEvent.ACTION_MOVE:
                if (isTap) {
                    float dx = event.getX() - downX;
                    float dy = event.getY() - downY;
                    if (dx * dx + dy * dy > touchSlopSquared) {
                        isTap = false;
                    }
                }
                return true;

            case MotionEvent.ACTION_UP:
                if (isTap) {
                    performClick();
                }
                return true;

            default:
                return super.onTouchEvent(event);
        }
    }

    @Override
    public boolean performClick() {
        super.performClick();
        long durationMs = playChime();
        startShakeAnimation(durationMs > 0 ? durationMs : DEFAULT_SHAKE_DURATION_MS);
        return true;
    }

    private long playChime() {
        releaseMediaPlayer();
        int trackResId = isRed() ? R.raw.doom_of_gunmar : R.raw.for_the_glory_of_merlin;
        mediaPlayer = MediaPlayer.create(getContext(), trackResId);
        if (mediaPlayer == null) {
            return 0L;
        }
        mediaPlayer.setOnCompletionListener(mp -> releaseMediaPlayer());
        mediaPlayer.start();
        return mediaPlayer.getDuration();
    }

    private boolean isRed() {
        float delta = Math.abs(wrapDegrees(hueDegrees - RED_HUE_ROTATION_DEGREES));
        float circularDelta = Math.min(delta, 360f - delta);
        return circularDelta <= RED_HUE_TOLERANCE_DEGREES;
    }

    private void releaseMediaPlayer() {
        if (mediaPlayer != null) {
            mediaPlayer.release();
            mediaPlayer = null;
        }
    }

    private void startShakeAnimation(long durationMs) {
        ValueAnimator animator = ValueAnimator.ofFloat(-1f, 1f);
        animator.setDuration(durationMs);
        float cycles = (durationMs / 1000f) * SHAKE_CYCLES_PER_SECOND;
        animator.setInterpolator(new CycleInterpolator(cycles));
        float maxOffset = destination.width() * 0.015f;
        animator.addUpdateListener(animation ->
                setTranslationX((float) animation.getAnimatedValue() * maxOffset));
        animator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                setTranslationX(0f);
            }
        });
        animator.start();
    }

    @Override
    public boolean onGenericMotionEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_SCROLL
                && event.isFromSource(InputDevice.SOURCE_ROTARY_ENCODER)) {

            float scroll = event.getAxisValue(MotionEvent.AXIS_SCROLL);
            if (scroll == 0f) {
                scroll = event.getAxisValue(MotionEvent.AXIS_VSCROLL);
            }

            if (scroll != 0f) {
                float boundedScroll = Math.max(-5f, Math.min(5f, scroll));
                hueDegrees = wrapDegrees(
                        hueDegrees - boundedScroll * DEGREES_PER_SCROLL_UNIT
                );
                updateColorFilter();
                maybePerformHapticFeedback();
                invalidate();
                return true;
            }
        }

        return super.onGenericMotionEvent(event);
    }

    private void updateColorFilter() {
        imagePaint.setColorFilter(new ColorMatrixColorFilter(createHueMatrix(hueDegrees)));
    }

    private void maybePerformHapticFeedback() {
        int currentStep = hapticStepFor(hueDegrees);
        if (currentStep != lastHapticStep) {
            performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            lastHapticStep = currentStep;
        }
    }

    private static int hapticStepFor(float degrees) {
        return Math.round(degrees / HAPTIC_INTERVAL_DEGREES) % 12;
    }

    private static float wrapDegrees(float degrees) {
        float wrapped = degrees % 360f;
        return wrapped < 0f ? wrapped + 360f : wrapped;
    }

    /**
     * Creates a luminance-preserving hue rotation matrix. Neutral gray metal stays
     * largely neutral while saturated colors move around the hue wheel.
     */
    private static ColorMatrix createHueMatrix(float degrees) {
        double radians = Math.toRadians(degrees);
        float cosine = (float) Math.cos(radians);
        float sine = (float) Math.sin(radians);

        final float lumR = 0.213f;
        final float lumG = 0.715f;
        final float lumB = 0.072f;

        float[] values = {
                lumR + cosine * (1f - lumR) + sine * (-lumR),
                lumG + cosine * (-lumG) + sine * (-lumG),
                lumB + cosine * (-lumB) + sine * (1f - lumB),
                0f,
                0f,

                lumR + cosine * (-lumR) + sine * 0.143f,
                lumG + cosine * (1f - lumG) + sine * 0.140f,
                lumB + cosine * (-lumB) + sine * -0.283f,
                0f,
                0f,

                lumR + cosine * (-lumR) + sine * (-(1f - lumR)),
                lumG + cosine * (-lumG) + sine * lumG,
                lumB + cosine * (1f - lumB) + sine * lumB,
                0f,
                0f,

                0f,
                0f,
                0f,
                1f,
                0f
        };

        return new ColorMatrix(values);
    }
}
