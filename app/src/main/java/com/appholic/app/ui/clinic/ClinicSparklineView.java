package com.appholic.app.ui.clinic;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.appholic.app.R;

public class ClinicSparklineView extends View {

    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotOuterPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotInnerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path linePath = new Path();
    private final Path fillPath = new Path();

    private int[] values = new int[]{1, 3, 2, 4, 3, 5, 4};

    public ClinicSparklineView(Context context) {
        super(context);
        init();
    }

    public ClinicSparklineView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public ClinicSparklineView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        float density = getResources().getDisplayMetrics().density;
        int teal = ContextCompat.getColor(getContext(), R.color.brand_teal);

        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(2.4f * density);
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setStrokeJoin(Paint.Join.ROUND);
        linePaint.setColor(teal);

        fillPaint.setStyle(Paint.Style.FILL);

        dotOuterPaint.setStyle(Paint.Style.FILL);
        dotOuterPaint.setColor(teal);

        dotInnerPaint.setStyle(Paint.Style.FILL);
        dotInnerPaint.setColor(Color.WHITE);
    }

    public void setValues(int[] newValues) {
        if (newValues != null && newValues.length >= 2) {
            this.values = newValues;
            invalidate();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0 || values == null || values.length < 2) {
            return;
        }

        float density = getResources().getDisplayMetrics().density;
        float padTop = 8f * density;
        float padBottom = 4f * density;
        float padX = 4f * density;
        float usableW = w - padX * 2f;
        float usableH = h - padTop - padBottom;

        int max = 1;
        boolean allZero = true;
        for (int v : values) {
            if (v > max) {
                max = v;
            }
            if (v > 0) {
                allZero = false;
            }
        }

        float[] baseline = {0.25f, 0.58f, 0.44f, 0.62f, 0.48f, 0.72f, 0.52f};
        int count = values.length;
        float[] xs = new float[count];
        float[] ys = new float[count];

        for (int i = 0; i < count; i++) {
            float norm = allZero
                    ? baseline[i % baseline.length]
                    : (float) values[i] / (float) max;
            xs[i] = padX + (usableW * i) / (count - 1);
            ys[i] = padTop + usableH * (1f - (0.15f + norm * 0.75f));
        }

        linePath.reset();
        linePath.moveTo(xs[0], ys[0]);
        for (int i = 1; i < count; i++) {
            float midX = (xs[i - 1] + xs[i]) / 2f;
            linePath.cubicTo(midX, ys[i - 1], midX, ys[i], xs[i], ys[i]);
        }

        fillPath.reset();
        fillPath.addPath(linePath);
        fillPath.lineTo(xs[count - 1], h);
        fillPath.lineTo(xs[0], h);
        fillPath.close();

        int teal = ContextCompat.getColor(getContext(), R.color.brand_teal);
        int startAlpha = Color.argb(65, Color.red(teal), Color.green(teal), Color.blue(teal));
        int endAlpha = Color.argb(4, Color.red(teal), Color.green(teal), Color.blue(teal));
        fillPaint.setShader(new LinearGradient(0, padTop, 0, h, startAlpha, endAlpha, Shader.TileMode.CLAMP));

        canvas.drawPath(fillPath, fillPaint);
        canvas.drawPath(linePath, linePaint);

        // Highlight dot at the 2nd-to-last or peak point (like reference)
        int dotIndex = Math.max(0, count - 2);
        canvas.drawCircle(xs[dotIndex], ys[dotIndex], 4.2f * density, dotOuterPaint);
        canvas.drawCircle(xs[dotIndex], ys[dotIndex], 2.0f * density, dotInnerPaint);
    }
}
