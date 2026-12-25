package com.example.minesweeper;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Random;

/* =====================================================================
 * MinesweeperGame.java —— 扫雷游戏核心逻辑
 *   用一维数组保存整个棋盘：第 r 行第 c 列的格子下标 i = r * cols + c。
 *   四个数组各管一件事：
 *     mine[i]  —— 这格是不是雷
 *     open[i]  —— 这格翻开了没有
 *     num[i]   —— 周围 8 格里有几颗雷（0~8）
 *     mark[i]  —— 玩家的标记：0=没标 1=旗子 2=问号
 * ===================================================================== */
public class MinesweeperGame {

    /* ==================== 配置 ==================== */

    /** 三种难度：名字、行数、列数、雷数（想加自定义难度，照抄一行即可） */
    public static final Diff[] DIFFS = {
            new Diff("初级", 9, 9, 10),
            new Diff("中级", 16, 16, 40),
            new Diff("高级", 16, 30, 99),
    };

    /** 玩家标记的三个取值 */
    public static final int MARK_NONE = 0;      // 空
    public static final int MARK_FLAG = 1;      // 旗子 🚩
    public static final int MARK_QUESTION = 2;  // 问号 ？

    public static class Diff {
        public final String name;
        public final int rows, cols, mines;//行、列、雷数

        Diff(String name, int rows, int cols, int mines) {
            this.name = name;
            this.rows = rows;
            this.cols = cols;
            this.mines = mines;
        }
    }

    /* ==================== 状态回调 ==================== */

    /**
     * 游戏状态一变，就通过这个接口通知界面层（MainActivity）去刷新。
     */
    public interface Callback {
        /** 某个格子或计数变了：重画棋盘 + 刷新 LED 计数器 */
        void onStateChanged();

        /** 游戏结束。win=true 是赢了，false 是踩雷了 */
        void onFinished(boolean win);
    }

    /* ==================== 棋盘数据（长度都是 rows*cols） ==================== */

    public int rows, cols, mineCount;
    public boolean[] mine;
    public boolean[] open;
    public int[] num;
    public int[] mark;

    /* ==================== 全局状态 ==================== */

    public int diffIndex = 0;   // 当前难度（DIFFS 数组的下标）
    public boolean started;     // 是否已落下第一子（第一子才布雷，保证绝不踩雷）
    public boolean gameOver;    // 一局结束后=true，此时点格子不再有任何效果
    public int flags;           // 已插旗数
    public int opened;          // 已翻开的格子数
    public int hitIndex = -1;   // 输掉时踩中的那颗雷（界面要把它画成红底）
    public int time;            // 用时（秒）。计时由 MainActivity 的定时器累加

    private final Random random = new Random();   // 随机数发生器，用来布雷
    private Callback callback;                    // 界面层留在这里的“联系电话”

    /** 界面层在游戏开始前调用：把回调对象交过来 */
    public void setCallback(Callback c) {
        callback = c;
    }

    /** 状态变了就喊一嗓子，让界面刷新（没有回调对象就安静跳过） */
    private void changed() {
        if (callback != null) callback.onStateChanged();
    }

    /* ==================== 开局 ==================== */

    /**
     * 开新局：复位所有状态。
     * 棋盘数据用 new 建出来，Java 数组默认值正好是“false / 0”，无需逐格清零。
     */
    public void newGame(int diffIndex) {
        Diff d = DIFFS[diffIndex];
        this.diffIndex = diffIndex;
        rows = d.rows;
        cols = d.cols;
        mineCount = d.mines;
        int total = rows * cols;
        mine = new boolean[total];
        open = new boolean[total];
        num = new int[total];
        mark = new int[total];
        started = false;
        gameOver = false;
        flags = 0;
        opened = 0;
        hitIndex = -1;
        time = 0;
        changed();
    }

    /* ==================== 布雷（只在第一次点击时发生） ==================== */

    /**
     * 第一次点击时才布雷。
     */
    private void firstClick(int safe) {
        int total = rows * cols;

        // 1. 把第一格和它的邻居都列进“禁放名单”
        boolean[] exclude = new boolean[total];
        exclude[safe] = true;
        for (int nb : neighborsOf(safe)) exclude[nb] = true;

        // 2. 剩下的格子收进候选池
        int[] pool = new int[total];
        int n = 0;
        for (int i = 0; i < total; i++) if (!exclude[i]) pool[n++] = i;
        if (n < mineCount) {           // 棋盘太小放不下时，退化为只保证第一格安全
            n = 0;
            for (int i = 0; i < total; i++) if (i != safe) pool[n++] = i;
        }

        // 3. 洗牌算法（Fisher–Yates）：从 pool 里随机抽 mineCount 个位置放雷
        for (int k = 0; k < mineCount; k++) {
            int j = k + random.nextInt(n - k);
            int t = pool[k];
            pool[k] = pool[j];
            pool[j] = t;
            mine[pool[k]] = true;
        }

        // 4. 计算每个非雷格子的数字（周围 8 格里有几颗雷）
        for (int i = 0; i < total; i++) {
            if (!mine[i]) {
                for (int nb : neighborsOf(i)) if (mine[nb]) num[i]++;
            }
        }
        started = true;   // 从现在起：计时开始、可以踩雷了
    }

    /* ==================== 求邻居 ==================== */

    /**
     * 求“格子 i 周围 8 格”的下标列表。
     * 越过棋盘边界的格子自动跳过（角落只有 3 个邻居，边上只有 5 个）。
     */
    public int[] neighborsOf(int i) {
        int r = i / cols, c = i % cols;
        int[] tmp = new int[8];
        int n = 0;
        for (int dr = -1; dr <= 1; dr++) {
            for (int dc = -1; dc <= 1; dc++) {
                if (dr == 0 && dc == 0) continue;   // 跳过自己
                int nr = r + dr, nc = c + dc;
                if (nr >= 0 && nr < rows && nc >= 0 && nc < cols) tmp[n++] = nr * cols + nc;
            }
        }
        return Arrays.copyOf(tmp, n);   // 截取有效长度返回
    }

    /* ==================== 翻开 ==================== */

    /**
     * 轻点翻开。点到 0 格时用“洪水填充”把相连的一片全部翻开。
     */
    public void reveal(int i) {
        if (gameOver || open[i] || mark[i] == MARK_FLAG) return;   // 旗子挡住轻点
        if (!started) firstClick(i);                               // 第一子：先布雷
        if (mine[i]) { lose(i); return; }                          // 踩雷 → 输

        // 洪水填充：用 ArrayDeque 当栈，把数字为 0 的格子周围全都翻出来
        ArrayDeque<Integer> stack = new ArrayDeque<>();
        stack.push(i);
        while (!stack.isEmpty()) {
            int j = stack.pop();
            if (open[j] || mark[j] == MARK_FLAG) continue;         // 洪水填充不越过旗子
            open[j] = true;
            opened++;
            if (num[j] == 0) {                                     // 数字为 0 → 邻居也进栈
                for (int nb : neighborsOf(j)) if (!open[nb]) stack.push(nb);
            }
        }
        changed();
        checkWin();
    }

    /* ==================== 快速翻开 ==================== */

    /**
     * 快速翻开：在已翻开的数字格上再点一下，若周围旗数正好等于数字，
     * 就把其余邻居全部翻开（旗插错了会输）。
     */
    public void chord(int i) {
        if (gameOver || !open[i] || num[i] == 0) return;
        int flagCount = 0;
        for (int nb : neighborsOf(i)) if (mark[nb] == MARK_FLAG) flagCount++;
        if (flagCount != num[i]) return;          // 对不上就不动

        for (int nb : neighborsOf(i)) {
            if (open[nb] || mark[nb] == MARK_FLAG) continue;
            if (mine[nb]) { lose(nb); return; }   // 旗插错了 → 输
            reveal(nb);                           // 注意：reveal 内部可能触发胜利
            if (gameOver) return;
        }
        checkWin();
    }

    /* ==================== 插旗 / 问号 ==================== */

    /**
     * 切换标记：空 → 旗 → 问号 → 空（问号可在菜单里关闭）。
     * @param marksOn 是否允许“问号”标记（由菜单开关控制）
     */
    public void toggleMark(int i, boolean marksOn) {
        if (gameOver || open[i]) return;
        if (mark[i] == MARK_NONE) {
            mark[i] = MARK_FLAG;
            flags++;
        } else if (mark[i] == MARK_FLAG) {
            mark[i] = marksOn ? MARK_QUESTION : MARK_NONE;   // 旗子被移除，计数器回退
            flags--;
        } else {
            mark[i] = MARK_NONE;
        }
        changed();
    }

    /* ==================== 胜负判定 ==================== */

    /** 输了：亮出所有雷，插错的旗盖红叉，踩中的那颗红底 */
    private void lose(int hit) {
        gameOver = true;
        hitIndex = hit;
        open[hit] = true;
        changed();
        if (callback != null) callback.onFinished(false);
    }

    /** 赢了：剩下的雷自动插旗 */
    private void win() {
        gameOver = true;
        for (int i = 0; i < mine.length; i++) {
            if (mine[i] && mark[i] != MARK_FLAG) mark[i] = MARK_FLAG;
        }
        flags = mineCount;
        changed();
        if (callback != null) callback.onFinished(true);
    }

    /** 剩下的格子刚好全是雷 → 胜利 */
    private void checkWin() {
        if (!gameOver && opened == rows * cols - mineCount) win();
    }
}
