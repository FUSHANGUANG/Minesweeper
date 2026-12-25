package com.example.minesweeper;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

/* =====================================================================
 * BoardView.java —— 雷区（自定义 View）
 *
 * 自定义 View ：
 *   1. onMeasure()：量一下自己该多大（格子大小 = 宽度 ÷ 列数，太大会自动缩小）
 *   2. onDraw()：   用 Canvas 一格一格画出来
 *   3. onTouchEvent()：接住手指按下/抬起
 *
 * 触屏操作方式：
 *   · 轻点未翻开的格子     → 翻开
 *   · 轻点已翻开的数字格子 → 快速翻开（相当于电脑版的中键快开）
 *   · 长按未翻开的格子     → 插旗 / 问号（会震动一下作反馈）
 * ===================================================================== */
public class BoardView extends View {

    /* ---------- 经典配色 ---------- */
    private static final int COLOR_FACE = 0xFFC0C0C0;   // 经典扫雷的窗口灰
    private static final int COLOR_LIGHT = 0xFFFFFFFF;  // 受光面（白）
    private static final int COLOR_DARK = 0xFF7B7B7B;   // 背光面（灰）
    private static final int COLOR_LINE = 0xFF9B9B9B;   // 翻开后格子的细线
    private static final int COLOR_HIT = 0xFFFF0000;    // 踩中的那颗：红底
    // 数字 1~8 的经典配色
    private static final int[] NUM_COLORS = {
            0, 0xFF0000FF, 0xFF008000, 0xFFFF0000, 0xFF000080,
            0xFF800000, 0xFF008080, 0xFF000000, 0xFF808080
    };

    private MinesweeperGame game;    // 游戏逻辑（数据都从这里读）
    private FaceView face;           // 顶部的笑脸按钮（按下时变惊讶表情）
    private boolean marksOn = true;  // 是否允许“问号”标记（菜单里可开关）

    private float cell = 24;         // 当前每个格子的边长（像素），onMeasure 里算
    private int pressedIndex = -1;   // 手指正按着的格子（画按压效果用）
    private boolean longFired;       // 本次触摸是否已经触发过长按插旗

    // 画笔：Android 画图的“笔”，初始化一次反复用（在 init() 里创建）
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mineStroke = new Paint(Paint.ANTI_ALIAS_FLAG);

    /** 长按任务：手指按住 0.35 秒后触发插旗 */
    private final Runnable longPress = new Runnable() {
        @Override
        public void run() {
            longFired = true;
            if (game != null && !game.gameOver && pressedIndex >= 0 && !game.open[pressedIndex]) {
                game.toggleMark(pressedIndex, marksOn);
            }
        }
    };

    /* ---------- 三个构造方法：布局 XML 创建控件时会用到第三个 ---------- */
    public BoardView(Context context) {
        super(context);
        init();
    }

    public BoardView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public BoardView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        text.setTextAlign(Paint.Align.CENTER);           // 数字画在格子正中间
        text.setTypeface(Typeface.DEFAULT_BOLD);   // 加粗
        mineStroke.setColor(Color.BLACK);
        mineStroke.setStrokeCap(Paint.Cap.ROUND);        // 雷的引线端点圆滑
    }

    /* ==================== 接线 ==================== */

    /** MainActivity 在 onCreate 里调用：把逻辑和笑脸都接进来 */
    public void setup(MinesweeperGame game, FaceView face) {
        this.game = game;
        this.face = face;
    }

    /** 菜单里开关“问号”标记时调用 */
    public void setMarksOn(boolean on) {
        marksOn = on;
    }

    /* ==================== 第 1 步：测量 ==================== */

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        float dp = getResources().getDisplayMetrics().density;   // dp → 像素的换算

        if (isInEditMode() || game == null) {   // 预览模式没有 game，给占位尺寸
            int side = Math.round(216 * dp);    // 9×9 棋盘大概大小
            setMeasuredDimension(side + getPaddingLeft() + getPaddingRight(),
                    side + getPaddingTop() + getPaddingBottom());
            return;
        }

        // 可用宽高 = 父容器给的尺寸 - 自己四周的 padding（padding 是凹陷边框的厚度）
        int availW = MeasureSpec.getSize(widthSpec) - getPaddingLeft() - getPaddingRight();
        // 高度可能是“不限”（UNSPECIFIED，比如外面套 ScrollView 时），那就不按高度约束
        int availH = MeasureSpec.getMode(heightSpec) == MeasureSpec.UNSPECIFIED
                ? Integer.MAX_VALUE
                : MeasureSpec.getSize(heightSpec) - getPaddingTop() - getPaddingBottom();
        // 格子大小：同时受宽度和高度约束——上限 44dp，下限 6dp 保证一定塞得下。
        // 横屏时 16×30 的高级棋盘也能完整摆进屏幕（对应网页版 @media 自动缩小格子）
        cell = Math.max(6 * dp, Math.min(44 * dp,
                Math.min((float) availW / game.cols, (float) availH / game.rows)));
        int w = Math.round(cell * game.cols) + getPaddingLeft() + getPaddingRight();
        int h = Math.round(cell * game.rows) + getPaddingTop() + getPaddingBottom();
        setMeasuredDimension(w, h);
    }

    /* ==================== 第 2 步：绘制 ==================== */

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);   // 先画背景（XML 里设置的凹陷边框）

        if (isInEditMode() || game == null) return;   // 预览模式只画背景

        // 把画布平移到棋盘内容区左上角，之后所有格子从 (0,0) 开始画
        canvas.save();
        canvas.translate(getPaddingLeft(), getPaddingTop());

        for (int r = 0; r < game.rows; r++) {
            for (int c = 0; c < game.cols; c++) {
                drawCell(canvas, r * game.cols + c, c * cell, r * cell);
            }
        }
        canvas.restore();
    }

    /**
     * 画一个格子。逻辑和网页版 game.js 的 paintCell() 一一对应：
     * 先看翻开没有，再看是不是雷、有没有数字、有没有标记。
     */
    private void drawCell(Canvas canvas, int i, float x, float y) {
        fill.setColor(COLOR_FACE);
        canvas.drawRect(x, y, x + cell, y + cell, fill);   // 格子底色

        if (game.open[i]) {
            /* ---------- 已翻开：平的，只剩一圈细灰线 ---------- */
            line.setStyle(Paint.Style.STROKE);
            line.setStrokeWidth(1);
            line.setColor(COLOR_LINE);
            canvas.drawRect(x + 0.5f, y + 0.5f, x + cell - 0.5f, y + cell - 0.5f, line);

            if (game.mine[i]) {
                if (i == game.hitIndex) {                   // 踩中的那颗：红底
                    fill.setColor(COLOR_HIT);
                    canvas.drawRect(x, y, x + cell, y + cell, fill);
                }
                drawMine(canvas, x, y);
            } else if (game.num[i] > 0) {
                drawNumber(canvas, x, y, game.num[i]);
            }
        } else {
            /* ---------- 未翻开：凸起的立体感 ---------- */
            // 经典扫雷的“凸起/凹陷”立体感技巧：四条边用不同亮暗的颜色——
            // 上/左亮白、下/右暗灰（光从左上来）。手指按着时压平，模拟按下。
            if (i == pressedIndex && !game.gameOver) {
                line.setStyle(Paint.Style.STROKE);
                line.setStrokeWidth(1);
                line.setColor(COLOR_DARK);
                canvas.drawRect(x + 0.5f, y + 0.5f, x + cell - 0.5f, y + cell - 0.5f, line);
            } else {
                bevel(canvas, x, y, cell, 2, true);
            }

            if (game.gameOver && game.mark[i] == MinesweeperGame.MARK_FLAG && !game.mine[i]) {
                drawMine(canvas, x, y);     // 插错的旗：亮雷 + 盖红叉
                drawCross(canvas, x, y);
            } else if (game.mark[i] == MinesweeperGame.MARK_FLAG) {
                drawFlag(canvas, x, y);     // 正常的旗子
            } else if (game.gameOver && game.mine[i]) {
                drawMine(canvas, x, y);     // 输了亮出所有的雷
            } else if (game.mark[i] == MinesweeperGame.MARK_QUESTION) {
                drawNumber(canvas, x, y, '?');   // 问号（黑色）
            }
        }
    }

    /** 画凸起/凹陷的立体边框：raised=true 凸起（上左亮），false 凹陷（上左暗） */
    private void bevel(Canvas canvas, float x, float y, float size, float t, boolean raised) {
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeWidth(t);
        // 上、左两条边：凸起时亮白，凹陷时暗灰
        line.setColor(raised ? COLOR_LIGHT : COLOR_DARK);
        canvas.drawLine(x + t / 2, y + t / 2, x + size, y + t / 2, line);            // 上
        canvas.drawLine(x + t / 2, y + t / 2, x + t / 2, y + size, line);            // 左
        // 下、右两条边：颜色相反
        line.setColor(raised ? COLOR_DARK : COLOR_LIGHT);
        canvas.drawLine(x + t / 2, y + size - t / 2, x + size - t / 2, y + size - t / 2, line);  // 下
        canvas.drawLine(x + size - t / 2, y + t / 2, x + size - t / 2, y + size - t / 2, line);  // 右
    }

    /** 画数字（1~8 带经典颜色；传入 '?' 就画黑色问号） */
    private void drawNumber(Canvas canvas, float x, float y, int n) {
        text.setStyle(Paint.Style.FILL);
        text.setColor(n == '?' ? Color.BLACK : NUM_COLORS[n]);
        text.setTextSize(cell * 0.68f);                    // 字号 ≈ 格子的 68%，同网页版
        float cx = x + cell / 2;
        float cy = y + cell / 2 - (text.ascent() + text.descent()) / 2;   // 垂直居中
        // 把 int 数字 1~8 变成字符 '1'~'8' 再画。
        // 注意：不能直接 (char) n —— 那样 1~8 会变成不可见的控制字符！
        String s = (n == '?') ? "?" : String.valueOf(n);
        canvas.drawText(s, cx, cy, text);
    }

    /* ---------- 下面三个图形都用“先缩放画布、再按 16×16 坐标画”的技巧， ----------
       直接照抄网页版 game.js 里 SVG 图标的坐标，不用自己换算 ---------- */

    /** 画雷（黑色圆 + 8 根引线 + 白色高光，坐标照抄网页版 MINE_SVG） */
    private void drawMine(Canvas canvas, float x, float y) {
        float icon = cell * 0.68f;                         // 图标占格子的 68%，同网页版
        canvas.save();
        canvas.translate(x + (cell - icon) / 2, y + (cell - icon) / 2);   // 居中
        canvas.scale(icon / 16f, icon / 16f);              // 之后按 16×16 坐标画

        mineStroke.setStyle(Paint.Style.STROKE);
        mineStroke.setStrokeWidth(1.5f);
        canvas.drawLine(8, 1.2f, 8, 14.8f, mineStroke);    // 竖引线
        canvas.drawLine(1.2f, 8, 14.8f, 8, mineStroke);    // 横引线
        canvas.drawLine(3.4f, 3.4f, 12.6f, 12.6f, mineStroke);   // 斜引线 ×2
        canvas.drawLine(12.6f, 3.4f, 3.4f, 12.6f, mineStroke);

        mineStroke.setStyle(Paint.Style.FILL);
        canvas.drawCircle(8, 8, 4.9f, mineStroke);         // 雷体
        fill.setColor(Color.WHITE);
        canvas.drawRect(5.4f, 5.4f, 7.4f, 7.4f, fill);     // 白色高光方块
        canvas.restore();
    }

    /** 画旗子（红三角 + 黑旗杆 + 黑底座，坐标照抄网页版 FLAG_SVG） */
    private void drawFlag(Canvas canvas, float x, float y) {
        float icon = cell * 0.68f;
        canvas.save();
        canvas.translate(x + (cell - icon) / 2, y + (cell - icon) / 2);
        canvas.scale(icon / 16f, icon / 16f);

        fill.setStyle(Paint.Style.FILL);
        fill.setColor(0xFFE00000);                          // 旗面：红色三角
        Path p = new Path();
        p.moveTo(8.6f, 1.8f);
        p.lineTo(13.8f, 4.6f);
        p.lineTo(8.6f, 7.4f);
        p.close();
        canvas.drawPath(p, fill);
        fill.setColor(Color.BLACK);                         // 旗杆和底座：黑色
        canvas.drawRect(7.1f, 1.8f, 8.6f, 11.6f, fill);     // 杆
        canvas.drawRect(4f, 11.9f, 12f, 13.5f, fill);       // 底座下
        canvas.drawRect(5.4f, 13.7f, 10.6f, 15f, fill);     // 底座上
        canvas.restore();
    }

    /** 输了以后，插错的旗上盖一个红叉（对应网页版 .cell.wrong::after） */
    private void drawCross(Canvas canvas, float x, float y) {
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeWidth(2);
        line.setColor(COLOR_HIT);
        canvas.drawLine(x + 1, y + 1, x + cell - 1, y + cell - 1, line);
        canvas.drawLine(x + cell - 1, y + 1, x + 1, y + cell - 1, line);
    }

    /* ==================== 第 3 步：触摸 ==================== */

    /** 手指按下的位置 → 格子下标；不在棋盘内返回 -1 */
    private int cellAt(MotionEvent e) {
        int c = (int) ((e.getX() - getPaddingLeft()) / cell);
        int r = (int) ((e.getY() - getPaddingTop()) / cell);
        if (c < 0 || c >= game.cols || r < 0 || r >= game.rows) return -1;
        return r * game.cols + c;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:            // 手指按下
                int i = cellAt(event);
                if (i < 0 || game.gameOver) return false;
                pressedIndex = i;
                longFired = false;
                face.setKind(FaceView.SURPRISED);    // 笑脸变惊讶（经典彩蛋）
                postDelayed(longPress, 350);         // 0.35 秒后若还按着 → 插旗
                return true;

            case MotionEvent.ACTION_UP:              // 手指抬起
                removeCallbacks(longPress);
                if (!game.gameOver) face.setKind(FaceView.NORMAL);
                if (!longFired && !game.gameOver) {
                    int j = cellAt(event);
                    if (j >= 0) {
                        if (game.open[j] && game.num[j] > 0) {
                            game.chord(j);           // 点已翻开的数字 → 快速翻开
                        } else {
                            game.reveal(j);          // 点未翻开的格子 → 翻开
                        }
                    }
                }
                pressedIndex = -1;
                invalidate();                        // 请求重画（清除按压效果）
                return true;

            case MotionEvent.ACTION_CANCEL:          // 触摸被打断（如来电）
                removeCallbacks(longPress);
                if (!game.gameOver) face.setKind(FaceView.NORMAL);
                pressedIndex = -1;
                invalidate();
                return true;
        }
        return false;
    }
}


