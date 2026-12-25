package com.example.minesweeper;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

/* =====================================================================
 * FaceView.java —— 笑脸按钮（自定义 View）
 *
 * 经典扫雷中间的那个表情按钮：点它就重开一局。表情会随局势变化：
 *   NORMAL    平常的笑脸
 *   SURPRISED 手指按在雷区上时（对应网页版 setFace('surprised')）
 *   DEAD      踩雷输掉
 *   COOL      获胜
 * 五官全部用 Canvas 画出来，坐标照抄网页版 FACE_SVGS 里的 SVG（32×32 格子）。
 * 按钮的凸起/凹陷立体边框由 XML 的 bg_face.xml 负责，这里只画表情。
 * ===================================================================== */
public class FaceView extends View {

    public static final int NORMAL = 0;
    public static final int SURPRISED = 1;
    public static final int DEAD = 2;
    public static final int COOL = 3;

    private int kind = NORMAL;              // 当前表情

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();

    public FaceView(Context context) {
        super(context);
    }

    public FaceView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public FaceView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs);
    }

    /** 切换表情（MainActivity 和 BoardView 会调用） */
    public void setKind(int k) {
        if (kind != k) {
            kind = k;
            invalidate();                   // 请求重画
        }
    }

    public int getKind() {
        return kind;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        // 小技巧：所有五官坐标都照抄网页版 SVG（32×32 的格子），
        // 先把画布缩放到控件大小，就不用自己换算坐标了
        float s = Math.min(getWidth(), getHeight()) / 32f;
        canvas.save();
        canvas.scale(s, s);

        fill.setStyle(Paint.Style.FILL);
        fill.setColor(0xFFFFD93B);                          // 脸：黄色
        canvas.drawCircle(16, 16, 13.5f, fill);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(1);
        stroke.setColor(0xFF7A6A00);                        // 脸的轮廓：深黄
        canvas.drawCircle(16, 16, 13.5f, stroke);
        stroke.setColor(0xFF000000);                        // 五官：黑色
        stroke.setStrokeCap(Paint.Cap.ROUND);               // 线条端点圆滑

        switch (kind) {
            case NORMAL:
                eye(canvas, 11, 12.5f, 1.8f);               // 两只眼睛
                eye(canvas, 21, 12.5f, 1.8f);
                curve(canvas, 9.5f, 20.5f, 16, 26.5f, 22.5f, 20.5f, 2);   // 微笑
                break;
            case SURPRISED:
                curve(canvas, 7.5f, 8.6f, 10.5f, 6.8f, 13.5f, 8.6f, 1.6f);   // 挑起的眉毛
                curve(canvas, 18.5f, 8.6f, 21.5f, 6.8f, 24.5f, 8.6f, 1.6f);
                eye(canvas, 11, 12.8f, 1.9f);
                eye(canvas, 21, 12.8f, 1.9f);
                canvas.drawCircle(16, 22, 3.2f, fill);      // 张圆的嘴
                break;
            case DEAD:
                cross(canvas, 9, 10.2f, 14, 15.2f);         // 左眼变 ✕
                cross(canvas, 18, 10.2f, 23, 15.2f);        // 右眼变 ✕
                curve(canvas, 9.5f, 24, 16, 19, 22.5f, 24, 2);   // 嘴巴撇下来
                break;
            case COOL:
                stroke.setStrokeWidth(1.6f);
                canvas.drawLine(4.5f, 10.5f, 7.5f, 11.5f, stroke);   // 镜腿
                canvas.drawLine(27.5f, 10.5f, 24.5f, 11.5f, stroke);
                fill.setStyle(Paint.Style.FILL);
                fill.setColor(0xFF000000);
                canvas.drawRoundRect(7f, 9.6f, 15.6f, 16f, 2, 2, fill);   // 左镜片
                canvas.drawRoundRect(16.4f, 9.6f, 25f, 16f, 2, 2, fill);  // 右镜片
                canvas.drawRect(15f, 11.2f, 17f, 13f, fill);              // 鼻梁
                curve(canvas, 10.5f, 22.5f, 16, 27f, 21.5f, 22.5f, 2);
                break;
        }
        canvas.restore();
    }

    /* ---------- 几个小工具：把网页版 SVG 的画法翻成 Canvas ---------- */

    /** 眼睛：黑色实心圆 */
    private void eye(Canvas canvas, float cx, float cy, float r) {
        fill.setStyle(Paint.Style.FILL);
        fill.setColor(0xFF000000);
        canvas.drawCircle(cx, cy, r, fill);
    }

    /** 弧线（眉毛/嘴巴）：从 (x1,y1) 经控制点 (cx,cy) 弯到 (x2,y2) 的贝塞尔曲线 */
    private void curve(Canvas canvas, float x1, float y1, float cx, float cy,
                       float x2, float y2, float width) {
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(width);
        stroke.setColor(0xFF000000);
        path.reset();
        path.moveTo(x1, y1);
        path.quadTo(cx, cy, x2, y2);
        canvas.drawPath(path, stroke);
    }

    /** ✕ 形（阵亡的 X 眼） */
    private void cross(Canvas canvas, float x1, float y1, float x2, float y2) {
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(2);
        stroke.setColor(0xFF000000);
        canvas.drawLine(x1, y1, x2, y2, stroke);
        canvas.drawLine(x2, y1, x1, y2, stroke);
    }
}
