package com.appholic.app.ui.clinic;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.appholic.app.R;

public class ClinicBarChartView extends View {

    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mutedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private int[] values = new int[]{2, 4, 3, 5, 4, 6, 3};

    public ClinicBarChartView(Context context) {
        super(context);
        init();
    }

    public ClinicBarChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public ClinicBarChartView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        barPaint.setStyle(Paint.Style.FILL);
        barPaint.setColor(ContextCompat.getColor(getContext(), R.color.brand_teal));
        mutedPaint.setStyle(Paint.Style.FILL);
        mutedPaint.setColor(ContextCompat.getColor(getContext(), R.color.brand_teal_stroke));
    }

    public void setValues(int[] newValues) {
        if (newValues != null && newValues.length > 0) {
            this.values = newValues;
            invalidate();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0 || values == null || values.length == 0) {
            return;
        }

        int count = values.length;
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

        float density = getResources().getDisplayMetrics().density;
        float gap = 5f * density;
        float barWidth = (w - gap * (count - 1)) / count;
        float radius = Math.min(barWidth / 2f, 4f * density);
        float minBarHeight = 10f * density;

        // Subtle baseline pattern when all counts are zero so the card still looks crisp
        float[] baselineFractions = {0.35f, 0.55f, 0.42f, 0.68f, 0.50f, 0.78f, 0.46f};

        for (int i = 0; i < count; i++) {
            float fraction = allZero
                    ? baselineFractions[i % baselineFractions.length]
                    : Math.max(0.18f, (float) values[i] / (float) max);
            float barHeight = Math.max(minBarHeight, fraction * (h - 4f * density));
            float left = i * (barWidth + gap);
            float top = h - barHeight;
            rect.set(left, top, left + barWidth, h);

            Paint paint = (allZero || values[i] == 0) ? mutedPaint : barPaint;
            canvas.drawRoundRect(rect, radius, radius, paint);
        }
    }
}
