// SPDX-License-Identifier: GPL-3.0-or-later

package dev.idroid.panel;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Region;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

/**
 * A tablet presentation for the PHONE guest: a restrained iPhone-style hardware frame
 * around the real guest surface. The guest keeps its own phone resolution and touch mapping;
 * only the host-side viewport is reduced to a centered device mockup.
 */
final class PhoneMockup extends FrameLayout {
    // The visible phone screen is 1170:2532 (about 0.462). The body is slightly wider
    // to account for the bezel around that screen.
    private static final float BODY_ASPECT = 0.470f;
    private static final float SIDE_MARGIN_DP = 8f;
    private static final float TOP_MARGIN_DP = 8f;

    private final PanelView panel;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint detail = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF body = new RectF();
    private final RectF screen = new RectF();
    private int bodyWidth, bodyHeight, inset;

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
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int height = MeasureSpec.getSize(heightMeasureSpec);
        setMeasuredDimension(width, height);

        int horizontalRoom = Math.max(1, width - dp(40));
        int verticalRoom = Math.max(1, height - dp(48));
        bodyHeight = Math.min(verticalRoom, Math.round(horizontalRoom / BODY_ASPECT));
        bodyWidth = Math.round(bodyHeight * BODY_ASPECT);
        if (bodyWidth > horizontalRoom) {
            bodyWidth = horizontalRoom;
            bodyHeight = Math.round(bodyWidth / BODY_ASPECT);
        }

        inset = dp(SIDE_MARGIN_DP);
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
        panel.layout(Math.round(screen.left), Math.round(screen.top),
                Math.round(screen.right), Math.round(screen.bottom));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        // Quiet charcoal stage, with a soft center lift so the device frame reads clearly.
        fill.setShader(new android.graphics.LinearGradient(0, 0, getWidth(), getHeight(),
                new int[] {0xff080a10, 0xff111722, 0xff080a10},
                null, android.graphics.Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, getWidth(), getHeight(), fill);
        fill.setShader(null);

        float radius = Math.min(body.width(), body.height()) * 0.085f;
        fill.setColor(0xff151922);
        canvas.drawRoundRect(body, radius, radius, fill);
        stroke.setColor(0xff737d8b);
        canvas.drawRoundRect(body, radius, radius, stroke);
        RectF inner = new RectF(body);
        inner.inset(dp(2), dp(2));
        stroke.setStrokeWidth(dp(0.8f));
        stroke.setColor(0xff333b48);
        canvas.drawRoundRect(inner, radius - dp(2), radius - dp(2), stroke);

        // The tiny edge controls are visual details of the mockup, not touch targets.
        float buttonW = dp(3.2f);
        float buttonR = buttonW / 2f;
        float left = body.left - buttonW * 0.35f;
        float right = body.right - buttonW * 0.65f;
        fill.setColor(0xff68717e);
        canvas.drawRoundRect(left, body.top + body.height() * 0.19f, left + buttonW,
                body.top + body.height() * 0.225f, buttonR, buttonR, fill);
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
        // Mask the SurfaceView's square corners to the glass shape inside the chassis.
        int save = canvas.save();
        canvas.clipRect(screen);
        Path glass = new Path();
        float glassRadius = Math.max(dp(4), Math.min(body.width(), body.height()) * 0.085f - inset);
        glass.addRoundRect(screen, glassRadius, glassRadius, Path.Direction.CW);
        canvas.clipPath(glass, Region.Op.DIFFERENCE);
        fill.setColor(0xff151922);
        canvas.drawRect(screen, fill);
        canvas.restoreToCount(save);

        // iPhone 14-style top sensor island/notch. It sits over the guest's status-bar area.
        float notchWidth = screen.width() * 0.34f;
        float notchHeight = dp(23f);
        float top = screen.top + dp(TOP_MARGIN_DP);
        RectF notch = new RectF(screen.centerX() - notchWidth / 2f, top,
                screen.centerX() + notchWidth / 2f, top + notchHeight);
        fill.setColor(Color.BLACK);
        canvas.drawRoundRect(notch, notchHeight / 2f, notchHeight / 2f, fill);
        // Receiver slot and front camera glass give the notch a subtle hardware finish.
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
}
