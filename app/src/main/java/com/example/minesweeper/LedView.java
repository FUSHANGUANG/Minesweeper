package com.example.minesweeper;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

/* =====================================================================
 * LedView.java —— 七段数码管 LED 计数器（自定义 View）
 *
 * 经典扫雷顶部的红色数字显示屏：左边显示“剩余雷数”，右边显示“用时”。
 * 对应网页版 game.js 的 setLED() / digitSVG()：每个数字由 7 段（a~g）组成，
 * SEGMENTS 记录“显示某个字符需要点亮哪几段”。
 * ===================================================================== */
public class LedView extends View {

    private static final int COLOR_LIT = 0xFFFF0000;    // 点亮的段：红色
    private static final int COLOR_OFF = 0xFF2C0808;    // 未点亮的段：暗红残影

    /** 显示某个字符需要点亮哪几段（a=顶 b=右上 c=右下 d=底 e=左下 f=左上 g=中） */
    private static final String[] SEGMENTS = {
            /* '0' */ "abcdef", /* '1' */ "bc",    /* '2' */ "abged", /* '3' */ "abgcd",
            /* '4' */ "fgbc",   /* '5' */ "afgcd", /* '6' */ "afgedc",/* '7' */ "abc",
            /* '8' */ "abcdefg",/* '9' */ "abcdfg",/* '-' */ "g",     /* ' ' */ ""
    };

    private String chars = "000";    // 当前显示的 3 个字符
    private int number = 0;          // 当前数值

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();

    public LedView(Context context) {
        super(context);
    }

    public LedView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public LedView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs);
    }

    /** 显示一个数值：0~999 显示成 3 位（不足补 0），负数显示成 -XX */
    public void setNumber(int v) {
        v = Math.max(-99, Math.min(999, v));
        number = v;
        if (v < 0) {
            chars = "-" + String.format("%02d", -v);      // 负数：- + 两位数字
        } else {
            chars = String.format("%03d", v);             // 正数：补足 3 位
        }
        invalidate();                                     // 请求重画
    }

    public int getNumber() {
        return number;
    }

    /* ---------- 七段数码管的几何：每个数字画在 20×36 的坐标格子里 ----------
       这里照抄网页版 digitSVG() 的六边形坐标，横段用 hSeg()，竖段用 vSeg() */
    private static float[] hSeg(float x1, float x2, float yc) {
        return new float[]{x1, yc, x1 + 2, yc - 2, x2 - 2, yc - 2, x2, yc, x2 - 2, yc + 2, x1 + 2, yc + 2};
    }

    private static float[] vSeg(float x, float y1, float y2) {
        return new float[]{x, y1, x + 2, y1 + 2, x + 2, y2 - 2, x, y2, x - 2, y2 - 2, x - 2, y1 + 2};
    }

    // 7 段的坐标（a 顶、b 右上、c 右下、d 底、e 左下、f 左上、g 中）
    private static final float[][] PTS = {
            hSeg(3, 17, 3),    // a
            vSeg(17, 5, 16),   // b
            vSeg(17, 20, 31),  // c
            hSeg(3, 17, 33),   // d
            vSeg(3, 20, 31),   // e
            vSeg(3, 5, 16),    // f
            hSeg(3, 17, 18),   // g
    };

    /** 根据布局给的高度，算出 3 位数码管需要的宽度 */
    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        float dp = getResources().getDisplayMetrics().density;
        int h = Math.max(resolveSize(Math.round(28 * dp), heightSpec), Math.round(16 * dp));
        float scale = (h - 4) / 36f;                       // 数码管设计高 36，上下各留 2px
        int w = Math.round(3 * 20 * scale + 2 * scale * 2) + 4;   // 3 位 + 2 个间隙 + 边距
        setMeasuredDimension(resolveSize(w, widthSpec), resolveSize(h, heightSpec));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(0xFF000000);                     // 黑色显示屏底

        float h = getHeight() - 4;                        // 上下各留 2px 黑边
        float scale = h / 36f;                            // 36 是数码管的设计高度
        float digitW = 20 * scale;                        // 20 是设计宽度
        float totalW = digitW * chars.length() + 2 * scale * (chars.length() - 1);
        float startX = (getWidth() - totalW) / 2f;        // 屏幕里水平居中

        paint.setStyle(Paint.Style.FILL);
        for (int k = 0; k < chars.length(); k++) {
            String lit = SEGMENTS[charAt(chars.charAt(k))];   // 这个数字要点亮哪些段
            float dx = startX + k * (digitW + 2 * scale);     // 第 k 位数字的左边界
            for (int s = 0; s < 7; s++) {
                // 'abcdefg'.charAt(s) —— 第 s 段的名字，去 lit 里查在不在
                boolean on = lit.indexOf("abcdefg".charAt(s)) >= 0;
                paint.setColor(on ? COLOR_LIT : COLOR_OFF);
                float[] p = PTS[s];
                path.reset();
                path.moveTo(dx + p[0] * scale, p[1] * scale);
                for (int v = 2; v < p.length; v += 2) {
                    path.lineTo(dx + p[v] * scale, p[v + 1] * scale);
                }
                path.close();
                canvas.drawPath(path, paint);
            }
        }
    }

    /** 字符 → SEGMENTS 数组下标 */
    private static int charAt(char c) {
        switch (c) {
            case '0': return 0;
            case '1': return 1;
            case '2': return 2;
            case '3': return 3;
            case '4': return 4;
            case '5': return 5;
            case '6': return 6;
            case '7': return 7;
            case '8': return 8;
            case '9': return 9;
            case '-': return 10;
            default: return 11;   // ' '
        }
    }
}
