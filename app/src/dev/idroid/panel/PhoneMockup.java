// SPDX-License-Identifier: GPL-3.0-or-later

package dev.idroid.panel;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Region;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.view.ViewGroup;
import android.widget.FrameLayout;

/**
 * A tablet presentation for the PHONE guest: a restrained iPhone-style hardware frame
 * around the real guest surface. The guest keeps its native phone aspect ratio and touch
 * mapping; side controls are live HID controls sent to the iOS guest.
 */
final class PhoneMockup extends FrameLayout {
    private static final float SIDE_MARGIN_DP = 8f;
    private static final float STAGE_MARGIN_X_DP = 56f;
    private static final float STAGE_MARGIN_Y_DP = 64f;
    private static final float BUTTON_HIT_EXTENT_DP = 30f;
    private static final int CONTROL_NONE = 0;
    private static final int CONTROL_RING_SWITCH = -1;

    private final PanelView panel;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint detail = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF body = new RectF();
    private final RectF screen = new RectF();

    private int bodyWidth, bodyHeight, inset;
    private int activePointer = -1;
    private int activeUsage;
    private float screenCornerRadius;
    private boolean silent;

    PhoneMockup(Context context, PanelView panel) {
        super(context);
        this.panel = panel;
        setWillNotDraw(false);
        setBackgroundColor(Color.rgb(8, 10, 15));
        addView(panel, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        fill.setStyle(Paint.Style.FILL);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(dp(1.1f));
        detail.setStyle(Paint.Style.FILL);

        // Keep the actual SurfaceView inside the same rounded glass outline as the chassis.
        panel.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), screenCornerRadius);
            }
        });
        panel.setClipToOutline(true);
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = resolveSize(MeasureSpec.getSize(widthMeasureSpec), widthMeasureSpec);
        int height = resolveSize(MeasureSpec.getSize(heightMeasureSpec), heightMeasureSpec);
        setMeasuredDimension(width, height);

        inset = dp(SIDE_MARGIN_DP);
        int maxPanelWidth = Math.max(1, width - dp(STAGE_MARGIN_X_DP) - inset * 2);
        int maxPanelHeight = Math.max(1, height - dp(STAGE_MARGIN_Y_DP) - inset * 2);
        float aspect = Device.current(getContext()).aspect;

        // Fit the unscaled guest panel without stretching it. The frame grows around it.
        if (maxPanelWidth / aspect <= maxPanelHeight) {
            int panelWidth = maxPanelWidth;
            int panelHeight = Math.max(1, Math.round(panelWidth / aspect));
            bodyWidth = panelWidth + inset * 2;
            bodyHeight = panelHeight + inset * 2;
        } else {
            int panelHeight = maxPanelHeight;
            int panelWidth = Math.max(1, Math.round(panelHeight * aspect));
            bodyWidth = panelWidth + inset * 2;
            bodyHeight = panelHeight + inset * 2;
        }

        int panelWidth = Math.max(1, bodyWidth - inset * 2);
        int panelHeight = Math.max(1, bodyHeight - inset * 2);
        panel.measure(MeasureSpec.makeMeasureSpec(panelWidth, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(panelHeight, MeasureSpec.EXACTLY));
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        int x = (right - left - bodyWidth) / 2;
        int y = (bottom - top - bodyHeight) / 2;
        body.set(x, y, x + bodyWidth, y + bodyHeight);
        screen.set(x + inset, y + inset, x + bodyWidth - inset, y + bodyHeight - inset);
        screenCornerRadius = Math.max(dp(4), Math.min(body.width(), body.height()) * 0.085f - inset);
        panel.invalidateOutline();
        panel.layout(Math.round(screen.left), Math.round(screen.top),
                Math.round(screen.right), Math.round(screen.bottom));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        fill.setShader(new android.graphics.LinearGradient(0, 0, getWidth(), getHeight(),
                new int[] {0xff080a10, 0xff111722, 0xff080a10},
                null, android.graphics.Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, getWidth(), getHeight(), fill);
        fill.setShader(null);

        float radius = Math.min(body.width(), body.height()) * 0.085f;
        fill.setColor(0xff151922);
        canvas.drawRoundRect(body, radius, radius, fill);
        stroke.setStrokeWidth(dp(1.1f));
        stroke.setColor(0xff737d8b);
        canvas.drawRoundRect(body, radius, radius, stroke);

        RectF inner = new RectF(body);
        inner.inset(dp(2), dp(2));
        stroke.setStrokeWidth(dp(0.8f));
        stroke.setColor(0xff333b48);
        canvas.drawRoundRect(inner, Math.max(0, radius - dp(2)), Math.max(0, radius - dp(2)), stroke);

        // Hardware controls sit on the side rails and have larger invisible touch targets.
        float buttonW = dp(3.4f);
        float buttonR = buttonW / 2f;
        float left = body.left - buttonW * 0.30f;
        float right = body.right - buttonW * 0.70f;
        fill.setColor(silent ? 0xffff5b61 : 0xff68717e);
        canvas.drawRoundRect(left, body.top + body.height() * 0.19f, left + buttonW,
                body.top + body.height() * 0.225f, buttonR, buttonR, fill);
        fill.setColor(0xff68717e);
        canvas.drawRoundRect(left, body.top + body.height() * 0.255f, left + buttonW,
                body.top + body.height() * 0.305f, buttonR, buttonR, fill);
        canvas.drawRoundRect(left, body.top + body.height() * 0.325f, left + buttonW,
                body.top + body.height() * 0.375f, buttonR, buttonR, fill);
        canvas.drawRoundRect(right, body.top + body.height() * 0.27f, right + buttonW,
                body.top + body.height() * 0.35f, buttonR, buttonR, fill);
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        super.dispatchDraw(canvas);

        // Mask the SurfaceView corners to the glass shape; keep all four edges clean.
        int save = canvas.save();
        canvas.clipRect(screen);
        Path glass = new Path();
        glass.addRoundRect(screen, screenCornerRadius, screenCornerRadius, Path.Direction.CW);
        canvas.clipPath(glass, Region.Op.DIFFERENCE);
        fill.setColor(0xff151922);
        canvas.drawRect(screen, fill);
        canvas.restoreToCount(save);

        // This firmware is the regular iPhone 14 profile: it has a notch, not a Pro Dynamic Island.
        float notchWidth = screen.width() * 0.34f;
        float notchHeight = dp(23f);
        float top = screen.top + dp(4f);
        RectF notch = new RectF(screen.centerX() - notchWidth / 2f, top,
                screen.centerX() + notchWidth / 2f, top + notchHeight);
        fill.setColor(Color.BLACK);
        canvas.drawRoundRect(notch, notchHeight / 2f, notchHeight / 2f, fill);

        fill.setColor(0xff11141b);
        float slotW = notchWidth * 0.34f;
        float slotH = dp(2f);
        canvas.drawRoundRect(screen.centerX() - slotW / 2f,
                notch.centerY() - slotH / 2f, screen.centerX() + slotW / 2f,
                notch.centerY() + slotH / 2f, slotH, slotH, fill);
        fill.setColor(0xff080d18);
        float lens = dp(5f);
        float lensX = notch.right - dp(14f);
        canvas.drawCircle(lensX, notch.centerY(), lens / 2f, fill);
        detail.setColor(0x664b607b);
        detail.setStyle(Paint.Style.STROKE);
        detail.setStrokeWidth(dp(0.7f));
        canvas.drawCircle(lensX, notch.centerY(), lens / 2f, detail);
        detail.setStyle(Paint.Style.FILL);
    }

    /** The rails are outside the guest's touch surface, so side-key presses do not steal screen taps. */
    private int controlAt(float x, float y) {
        if (body.isEmpty() || y < body.top || y > body.bottom) return CONTROL_NONE;
        float fraction = (y - body.top) / body.height();
        boolean leftRail = x >= body.left - dp(BUTTON_HIT_EXTENT_DP) && x <= screen.left;
        boolean rightRail = x >= screen.right && x <= body.right + dp(BUTTON_HIT_EXTENT_DP);

        if (leftRail) {
            if (fraction >= 0.175f && fraction <= 0.235f) return CONTROL_RING_SWITCH;
            if (fraction >= 0.245f && fraction <= 0.315f) return PanelLink.USAGE_VOLUME_UP;
            if (fraction >= 0.315f && fraction <= 0.390f) return PanelLink.USAGE_VOLUME_DOWN;
        }
        if (rightRail && fraction >= 0.245f && fraction <= 0.375f)
            return PanelLink.USAGE_POWER;
        return CONTROL_NONE;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            int control = controlAt(event.getX(), event.getY());
            if (control == CONTROL_NONE) return false;
            activePointer = event.getPointerId(event.getActionIndex());
            activeUsage = control;
            if (control == CONTROL_RING_SWITCH) {
                silent = !panel.toggleRinger();
                performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP);
                invalidate();
                return true;
            }
            panel.hardwareKey(activeUsage, true);
            performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP);
            return true;
        }

        if (activePointer < 0) return false;
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL
                || (action == MotionEvent.ACTION_POINTER_UP
                    && event.getPointerId(event.getActionIndex()) == activePointer)) {
            if (activeUsage != CONTROL_RING_SWITCH) panel.hardwareKey(activeUsage, false);
            activePointer = -1;
            activeUsage = 0;
            return true;
        }
        return action == MotionEvent.ACTION_MOVE || action == MotionEvent.ACTION_POINTER_DOWN
                || action == MotionEvent.ACTION_POINTER_UP;
    }

    @Override
    protected void onDetachedFromWindow() {
        if (activePointer >= 0) {
            if (activeUsage != CONTROL_RING_SWITCH) panel.hardwareKey(activeUsage, false);
            activePointer = -1;
            activeUsage = 0;
        }
        super.onDetachedFromWindow();
    }
}
