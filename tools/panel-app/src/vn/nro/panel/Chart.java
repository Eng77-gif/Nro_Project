package vn.nro.panel;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.view.View;

/** Biểu đồ đường nhỏ (sparkline) có tô nền mờ; dữ liệu là các mẫu app tự đo khi đang mở. */
final class Chart extends View {
    float[] data = new float[0];
    final int color;
    final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG), fill = new Paint(Paint.ANTI_ALIAS_FLAG);

    Chart(int color) {
        super(Ui.a);
        this.color = color;
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeWidth(Ui.dp(2));
        line.setStrokeJoin(Paint.Join.ROUND);
        line.setStrokeCap(Paint.Cap.ROUND);
        line.setColor(color);
    }

    void set(float[] d) {
        data = d;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas c) {
        int w = getWidth(), h = getHeight();
        if (data.length < 2 || w == 0) {
            return;
        }
        float min = Float.MAX_VALUE, max = -Float.MAX_VALUE;
        for (float v : data) {
            min = Math.min(min, v);
            max = Math.max(max, v);
        }
        if (max - min < 1e-6f) { // đường phẳng: đặt giữa
            max += 1;
            min -= 1;
        }
        float pad = Ui.dp(2);
        Path p = new Path();
        for (int i = 0; i < data.length; i++) {
            float x = i * (w - 1f) / (data.length - 1);
            float y = pad + (h - 2 * pad) * (1 - (data[i] - min) / (max - min));
            if (i == 0) {
                p.moveTo(x, y);
            } else {
                p.lineTo(x, y);
            }
        }
        Path f = new Path(p);
        f.lineTo(w - 1, h);
        f.lineTo(0, h);
        f.close();
        fill.setShader(new LinearGradient(0, 0, 0, h, (color & 0x00ffffff) | 0x40000000, color & 0x00ffffff, Shader.TileMode.CLAMP));
        c.drawPath(f, fill);
        c.drawPath(p, line);
    }

    /** Mẫu đo trực tiếp (người online, % RAM, tải CPU), giữ 120 mẫu gần nhất trong phiên mở app. */
    static final class Live {
        static final int N = 120;
        static final float[][] buf = new float[3][N];
        static int n;

        static void add(float online, float ram, float cpu) {
            if (n == N) {
                for (float[] b : buf) {
                    System.arraycopy(b, 1, b, 0, N - 1);
                }
                n--;
            }
            buf[0][n] = online;
            buf[1][n] = ram;
            buf[2][n] = cpu;
            n++;
        }

        static float[] get(int k) {
            float[] r = new float[n];
            System.arraycopy(buf[k], 0, r, 0, n);
            return r;
        }
    }
}
