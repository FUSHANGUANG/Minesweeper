package com.example.minesweeper;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Menu;
import android.view.MenuItem;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/* =====================================================================
 * MainActivity.java —— 应用入口（整个游戏只有这一个界面）
 *   1. 把布局文件画到屏幕上（setContentView）
 *   2. 把 游戏逻辑 / 棋盘 / 笑脸 / 两个LED计数器 接到一起
 *   3. 管秒表计时（每秒 +1）
 *   4. 管右上角菜单（难度、问号开关、最佳成绩、玩法说明、关于）
 *   5. 管对话框（赢了的提示、最佳成绩表）
 * 它实现了 MinesweeperGame.Callback：游戏一有变化（onStateChanged）
 * 或分出胜负（onFinished），就会自动回调这里的方法来刷新界面。
 * ===================================================================== */
public class MainActivity extends AppCompatActivity implements MinesweeperGame.Callback {

    /** SharedPreferences,数据存在应用私有目录里 */
    private static final String PREFS = "minesweeper";
    private static final String KEY_DIFF = "diff";     // 记住上次选的难度
    private static final String KEY_MARKS = "marks";   // 记住“问号”开关
    private static final String KEY_BEST = "best.";    // 最佳成绩（后面拼难度下标）

    private final MinesweeperGame game = new MinesweeperGame();   // 游戏逻辑
    private BoardView boardView;       // 雷区
    private FaceView faceView;         // 笑脸按钮
    private LedView ledMines;          // 左边 LED：剩余雷数
    private LedView ledTimer;          // 右边 LED：用时
    private SharedPreferences prefs;
    private boolean marksOn = true;    // “问号”标记开关（菜单里可切换）

    /* ---------- 秒表：Handler 每隔 1000 毫秒执行一次 tick ----------*/
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (game.started && !game.gameOver && game.time < 999) {
                game.time++;
                ledTimer.setNumber(game.time);
            }
            handler.postDelayed(this, 1000);   // 排下一次（不管是否在玩，循环不停）
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);   // 内容延伸到状态栏下面
        setContentView(R.layout.activity_main);



        ActionBar bar = getSupportActionBar();
        if (bar != null) {
            bar.setDisplayShowTitleEnabled(false);   // 不显示“扫雷”标题
            bar.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT)); // 栏透明
            bar.setElevation(0);
        }

        // 让根布局避开系统栏（状态栏/导航栏）的高度，防止内容被遮住
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.root), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // 找到布局里的各个控件（findViewById = 按 id 领东西）
        boardView = findViewById(R.id.board);
        faceView = findViewById(R.id.face);
        ledMines = findViewById(R.id.led_mines);
        ledTimer = findViewById(R.id.led_timer);

        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);   //私有，仅创建SharedPreferences的程序有权限对其进行读取或写入
        game.setCallback(this);          // 游戏变化时回调本类的两个方法
        boardView.setup(game, faceView); // 棋盘接上逻辑和笑脸

        // 点笑脸 = 重开一局（对应网页版 faceBtn 的 click 事件）
        faceView.setOnClickListener(v -> newGame(game.diffIndex));

        // 读出上次的难度和问号开关，然后开新局
        // 注意顺序：必须先 boardView.setup(...) 再 newGame，棋盘才知道画什么
        int diff = prefs.getInt(KEY_DIFF, 0);
        if (diff < 0 || diff >= MinesweeperGame.DIFFS.length) diff = 0;
        marksOn = prefs.getBoolean(KEY_MARKS, true);
        boardView.setMarksOn(marksOn);
        newGame(diff);

        handler.post(tick);//秒表开始计时
    }

    /** 开一局指定难度的新局（并记住选择） */
    private void newGame(int diff) {
        faceView.setKind(FaceView.NORMAL);
        prefs.edit().putInt(KEY_DIFF, diff).apply();   // 记住难度
        game.newGame(diff);
        // ★ 关键：切换难度后棋盘行列数变了，必须 requestLayout() 让系统
        //   重新调用 BoardView.onMeasure() 算新的格子大小和棋盘尺寸。
        //   invalidate() 只会重画、不会重新测量——这就是“格子数不变”bug 的原因。
        boardView.requestLayout();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(tick);//防止退出界面后 Handler 还一直循环
    }

    /* ==================== 游戏回调：逻辑层喊话，这里刷新界面 ==================== */

    @Override
    public void onStateChanged() {
        // 剩余雷数 = 总雷数 - 已插旗数（旗子插多了会显示负数，经典规则）
        ledMines.setNumber(game.mineCount - game.flags);
        ledTimer.setNumber(game.time);
        boardView.invalidate();          // 请求重画棋盘
    }

    @Override
    public void onFinished(boolean win) {
        faceView.setKind(win ? FaceView.COOL : FaceView.DEAD);   // 墨镜 / 死亡表情
        ledTimer.setNumber(game.time);
        if (win) saveBestAndCongratulate();              // 记最佳成绩 + 弹祝贺框
    }

    /* ==================== 最佳成绩 ==================== */

    private void saveBestAndCongratulate() {
        String key = KEY_BEST + game.diffIndex;
        int prev = prefs.getInt(key, -1);                // -1 表示该难度还没有记录
        MinesweeperGame.Diff d = MinesweeperGame.DIFFS[game.diffIndex];

        StringBuilder msg = new StringBuilder("🎉 恭喜！你以 " + game.time + " 秒完成了「" + d.name + "」扫雷！");
        if (prev < 0) {
            prefs.edit().putInt(key, game.time).apply();
            msg.append("\n这是你在该难度的第一个最佳成绩！");
        } else if (game.time < prev) {
            prefs.edit().putInt(key, game.time).apply();
            msg.append("\n🏆 新纪录！原最佳成绩：").append(prev).append(" 秒");
        } else {
            msg.append("\n当前最佳成绩：").append(prev).append(" 秒，再快一点就能打破啦。");
        }

        new AlertDialog.Builder(this)
                .setTitle("扫雷")
                .setMessage(msg.toString())
                .setPositiveButton("确定", null)
                .show();
    }

    /** 读某个难度的最佳成绩文本（"35 秒" 或 "暂无记录"） */
    private String bestText(int diffIndex) {
        int t = prefs.getInt(KEY_BEST + diffIndex, -1);
        return t < 0 ? "暂无记录" : t + " 秒";
    }

    /* ==================== 右上角菜单 ==================== */

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);   // 从 XML 读入菜单
        syncMenuChecks(menu);
        return true;
    }

    /** 把当前设置同步到菜单的勾选状态（✓） */
    private void syncMenuChecks(Menu menu) {
        menu.findItem(R.id.action_marks).setChecked(marksOn);
        int id;
        if (game.diffIndex == 0) id = R.id.action_diff_beginner;
        else if (game.diffIndex == 1) id = R.id.action_diff_intermediate;
        else id = R.id.action_diff_expert;
        menu.findItem(id).setChecked(true);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_new) {
            newGame(game.diffIndex);
        } else if (id == R.id.action_diff_beginner) {
            newGame(0);
            item.setChecked(true);
        } else if (id == R.id.action_diff_intermediate) {
            newGame(1);
            item.setChecked(true);
        } else if (id == R.id.action_diff_expert) {
            newGame(2);
            item.setChecked(true);
        } else if (id == R.id.action_marks) {
            marksOn = !marksOn;                          // 切换“问号”开关
            prefs.edit().putBoolean(KEY_MARKS, marksOn).apply();
            boardView.setMarksOn(marksOn);
            item.setChecked(marksOn);
        } else if (id == R.id.action_best) {
            showBest();
        } else if (id == R.id.action_rules) {
            showRules();
        } else if (id == R.id.action_about) {
            showAbout();
        } else if (id == R.id.action_address){
            //Intent隐式启动
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/FUSHANGUANG/EmptyViewsActivity"));
            startActivity(intent);
        } else {
            return super.onOptionsItemSelected(item);
        }
        return true;
    }

    /** 最佳成绩对话框 */
    private void showBest() {
        String msg = "初级（9×9 · 10 雷）：" + bestText(0)
                + "\n中级（16×16 · 40 雷）：" + bestText(1)
                + "\n高级（16×30 · 99 雷）：" + bestText(2);
        new AlertDialog.Builder(this)
                .setTitle("最佳成绩")
                .setMessage(msg)
                .setNeutralButton("清除记录", (d, w) -> {          // 清空三个难度的成绩
                    SharedPreferences.Editor e = prefs.edit();
                    for (int i = 0; i < MinesweeperGame.DIFFS.length; i++) e.remove(KEY_BEST + i);
                    e.apply();
                    showBest();   // 刷新对话框
                })
                .setPositiveButton("关闭", null)
                .show();
    }

    /** 玩法说明对话框 */
    private void showRules() {
        new AlertDialog.Builder(this)
                .setTitle("玩法说明")
                .setMessage(getString(R.string.rules_text))
                .setPositiveButton("确定", null)
                .show();
    }

    /** 关于对话框 */
    private void showAbout() {
        new AlertDialog.Builder(this)
                .setTitle("关于扫雷")
                .setMessage(getString(R.string.about_text))
                .setPositiveButton("确定", null)
                .show();
    }
}