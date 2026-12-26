# Minesweeper（扫雷 · Android 纯 Java 版）

一款使用 **纯 Java + Android 原生自定义 View（Canvas 自绘）** 实现的经典扫雷小游戏，复刻经典 Windows 扫雷的立体灰白面板、七段红色数码管计数器、表情按钮与旗帜/问号/地雷视觉反馈，并扩展了**问号开关、分难度最佳成绩记录、玩法说明弹窗、启动页广播提示与 GitHub 项目跳转**等功能。

- **GitHub 仓库**：<https://github.com/FUSHANGUANG/Minesweeper>
- **应用包名 / applicationId**：`com.example.minesweeper`
- **版本信息**：`versionName = "1.0"`，`versionCode = 1`
- **开发语言**：Java（业务与界面源码 100% Java，Gradle 构建脚本采用 Kotlin DSL `.kts`）
- **系统要求**：`minSdk = 31`（Android 12 及以上），`targetSdk = 36`，`compileSdk = 36`
- **屏幕方向**：启动页与游戏页均强制**横屏**（`android:screenOrientation="landscape"`）

> 本 README 中的全部界面截图均取自真机/设备实机运行画面（分辨率 1600 × 900），与当前源码的实际界面、文案、颜色和规则逻辑一致。

---

## 目录

- [1. 核心特性](#sec-1)
- [2. 界面结构标注总览](#sec-2)
- [3. 实测截图与功能详解](#sec-3)
  - [3.1 启动页界面](#sec-3-1)
  - [3.2 点击开始进入游戏与广播 Toast](#sec-3-2)
  - [3.3 初级初始棋盘与游戏窗口](#sec-3-3)
  - [3.4 右上角菜单与难度选择](#sec-3-4)
  - [3.5 玩法说明对话框](#sec-3-5)
  - [3.6 最佳成绩对话框与记录管理](#sec-3-6)
  - [3.7 关于扫雷对话框](#sec-3-7)
  - [3.8 按住格子的按压反馈与惊讶表情](#sec-3-8)
  - [3.9 插旗、问号标记与经典数字配色](#sec-3-9)
  - [3.10 中级难度实战（16×16 · 40 雷）](#sec-3-10)
  - [3.11 高级难度与横屏自适应棋盘（16 行 × 30 列 · 99 雷）](#sec-3-11)
  - [3.12 踩雷失败与终局画面绘制规则](#sec-3-12)
  - [3.13 胜利祝贺弹窗与最佳成绩判定](#sec-3-13)
  - [3.14 胜利棋盘、自动插旗与墨镜表情](#sec-3-14)
  - [3.15 隐式 Intent：点击“项目地址”跳转外部浏览器](#sec-3-15)
- [4. 操作方式与游戏规则](#sec-4)
- [5. 难度规格与成绩存储](#sec-5)
- [6. 项目架构与核心实现](#sec-6)
- [7. 目录结构说明](#sec-7)
- [8. 环境要求、安装与构建](#sec-8)
- [9. 测试说明](#sec-9)

---

<a id="sec-1"></a>
## 1. 核心特性

- **两个 Activity + 一个广播接收器**：
  - 启动页 `start`：展示黑金艺术字背景与“开始游戏”按钮；点击后通过**显式 Intent** 启动 `MainActivity`，同时发送**应用内广播**触发 Toast“游戏开始！”。
  - 游戏主界面 `MainActivity`：负责组装游戏逻辑、棋盘、笑脸与两块数码管 LED，管理秒表计时、菜单、对话框和本地持久化。
  - 广播接收器 `StartGameReceiver`：接收 `com.example.minesweeper.START_GAME` 广播并弹出 Toast。
- **三种经典难度与互斥单选菜单**：
  - 初级（9 行 × 9 列，10 雷）、中级（16 行 × 16 列，40 雷）、高级（16 行 × 30 列，99 雷）。
  - 菜单中三个难度通过 `checkableBehavior="single"` 实现互斥单选；切换后自动保存难度并开启新局。
  - 右上角 ActionBar 同时常驻一个“新的一局”图标按钮（`showAsAction="ifRoom"`）与溢出菜单 `⋮`。
- **完整扫雷核心规则**：
  - **首点安全增强**：首次轻点才执行随机布雷，且**首点格子及其周围 8 个相邻格子全部排除地雷**，保证首次轻点翻开的是 `0` 数字格并触发连片展开。
  - **Fisher–Yates 洗牌抽样**：在候选格池上前 `mineCount` 次交换抽取雷位，均匀随机布雷。
  - **洪水填充展开（Flood Fill）**：基于 `ArrayDeque` 作为栈，将 `0` 数字格相连的整片区域一次性翻开，遇到旗帜格自动停下。
  - **长按三态标记**：未翻开格长按 `350 ms` 依次切换 `空白 → 旗子 🚩 → 问号 ? → 空白`；可在菜单关闭问号后变为 `空白 ↔ 旗子` 两态切换。
  - **快速翻开（Chord / 中键快开等价操作）**：轻点已翻开的数字格，若其周围旗数恰好等于该数字，则自动翻开其余未插旗的相邻格子（若旗插错导致翻到雷会直接判负）。
  - **胜负判定与终局反馈**：翻开全部非雷格子即胜利（剩余雷自动插旗，弹出成绩结算框）；踩雷立即判负并定格画面（无弹窗遮挡棋盘，便于复盘雷位）。
- **纯 Canvas 自绘的经典视觉体系**：
  - 三个自定义 View：`BoardView`（雷区棋盘）、`FaceView`（4 种状态表情按钮）、`LedView`（七段数码管 LED，支持负数 `-XX` 显示与暗红未点亮残影）。
  - XML `layer-list` 三层偏移绘制凸起（`bg_raised`）/ 凹陷（`bg_sunken`）立体边框，配合 `Canvas` 的受光面/背光面亮暗线还原经典手感。
- **分难度最佳成绩持久化**：基于 `SharedPreferences`（存储文件名 `"minesweeper"`）记录上次难度、问号开关状态，以及三个难度各自的最佳用时。

---

<a id="sec-2"></a>
## 2. 界面结构标注总览

下图在游戏主界面实机截图的基础上标注了 6 个核心界面区域（虚线框与编号圆点仅为说明标注，非应用运行内容）：

![主界面结构编号标注图](screenshots/00-ui-annotated.png)

| 编号 | 界面区域 | 对应控件 / 实现类 | 功能与实现说明 |
| :--- | :--- | :--- | :--- |
| **1** | 剩余雷数 LED（左显示屏） | `LedView`（`R.id.led_mines`） | 显示 `mineCount - flags`（总雷数 − 当前旗子数）；3 位数码管，非负数补零成 `010` 格式，旗子插多导致为负时显示 `-01` 形式（范围钳制在 `-99` ~ `999`）。 |
| **2** | 笑脸重开按钮 | `FaceView`（`R.id.face`） | 经典扫雷中央表情按钮；点击立即以当前难度重开一局。表情随状态切换：平时微笑、按住雷区变惊讶、失败变阵亡、胜利变墨镜。背景 `bg_face.xml` 在按下时切换为凹陷边框。 |
| **3** | 计时器 LED（右显示屏） | `LedView`（`R.id.led_timer`） | 显示本局用时 `game.time`（秒），初始 `000`；首次翻开格子（`started = true`）后由 `Handler` 每秒 `+1`，游戏结束停止累加，上限 `999` 秒。 |
| **4** | “新的一局”图标按钮 | 菜单项 `R.id.action_new` | 在 `res/menu/main_menu.xml` 中配置 `app:showAsAction="ifRoom"`，因此不作为文字出现在弹出菜单内，而是直接显示在右上角 ActionBar 上；点击调用 `newGame(game.diffIndex)`。 |
| **5** | 溢出菜单入口 `⋮` | ActionBar Overflow Menu | 点击展开 `main_menu.xml` 其余菜单项：难度单选（初级/中级/高级）、显示问号 `(?)` 开关、最佳成绩、玩法说明、关于扫雷、项目地址。 |
| **6** | 雷区棋盘 | `BoardView`（`R.id.board`） | 自定义 `View`，在 `onMeasure()` 中根据父容器可用宽高计算格子边长 `cell`，在 `onDraw()` 中逐格绘制立体边框/数字/旗/雷，在 `onTouchEvent()` 中处理轻点与长按手势。 |

---

<a id="sec-3"></a>
## 3. 实测截图与功能详解

### 截图一览

<details>
<summary>点击展开 / 收起全部截图文件索引（共 17 张）</summary>

| 文件名 | 对应内容 | 相对路径 |
| :--- | :--- | :--- |
| `00-ui-annotated.png` | 主界面结构编号标注图 | `screenshots/00-ui-annotated.png` |
| `01-start-page.png` | 启动页（“开始游戏”按钮） | `screenshots/01-start-page.png` |
| `02-start-toast.png` | 进入游戏并弹出“游戏开始！”Toast | `screenshots/02-start-toast.png` |
| `03-beginner-initial.png` | 初级初始棋盘（无遮挡） | `screenshots/03-beginner-initial.png` |
| `04-main-menu.png` | 溢出菜单展开（单选与勾选状态） | `screenshots/04-main-menu.png` |
| `05-rules-dialog.png` | 玩法说明对话框 | `screenshots/05-rules-dialog.png` |
| `06-best-scores.png` | 最佳成绩对话框 | `screenshots/06-best-scores.png` |
| `07-about-dialog.png` | 关于扫雷对话框 | `screenshots/07-about-dialog.png` |
| `08-press-surprised.png` | 按住雷区：惊讶表情与长按插旗 | `screenshots/08-press-surprised.png` |
| `09-marks-question.png` | 旗子、问号与多色数字实战 | `screenshots/09-marks-question.png` |
| `10-intermediate.png` | 中级 16×16 棋盘实战 | `screenshots/10-intermediate.png` |
| `11-expert.png` | 高级 16×30 棋盘实战与自适应缩放 | `screenshots/11-expert.png` |
| `12-game-over.png` | 踩雷失败终局（红底雷/错旗红叉/亮雷） | `screenshots/12-game-over.png` |
| `13-win-dialog.png` | 胜利祝贺与新纪录弹窗 | `screenshots/13-win-dialog.png` |
| `14-win-board.png` | 胜利后的完整棋盘与墨镜表情 | `screenshots/14-win-board.png` |
| `15-implicit-intent.png` | 隐式 Intent 跳转对比标注图（菜单项 + 外部浏览器 + 代码与日志） | `screenshots/15-implicit-intent.png` |
| `16-implicit-intent-browser.png` | 隐式 Intent 拉起的外部浏览器完整竖屏原图 | `screenshots/16-implicit-intent-browser.png` |

</details>

---

<a id="sec-3-1"></a>
### 3.1 启动页界面

![启动页界面](screenshots/01-start-page.png)

**画面说明**：
- 这是应用的桌面启动入口 Activity：`com.example.minesweeper.start`（类名首字母为小写），在 `AndroidManifest.xml` 中配置 `MAIN` + `LAUNCHER` Intent 过滤器。
- 布局文件为 `res/layout/inerface.xml`（注意文件名拼写即为 `inerface.xml`），根节点是 `ConstraintLayout`，背景引用矢量图 `@drawable/ic_launcher_foreground`，呈现黑底金色抽象几何图案。
- 页面底部居中显示白色加粗（`24sp`、`bold`）的**“开始游戏”**按钮 `R.id.button`，按钮背景透明（`android:background="@android:color/transparent"`），底部外边距 `76dp`，直接浮在背景图上。
- 启动页同样采用 `EdgeToEdge.enable(this)` 边到边显示，并通过 `ViewCompat.setOnApplyWindowInsetsListener` 给根布局设置状态栏/导航栏方向的 padding，避免控件被系统栏遮挡。

<a id="sec-3-2"></a>
### 3.2 点击开始进入游戏与广播 Toast

![点击开始游戏后弹出广播 Toast](screenshots/02-start-toast.png)

**画面说明**：
- 点击启动页的“开始游戏”按钮后，`start.java` 中的点击监听器依次执行两个动作：
  1. **显式 Intent 启动 Activity**：`new Intent(start.this, MainActivity.class)`，调用 `startActivity(intent)` 进入游戏主界面（启动页本身未调用 `finish()`，在游戏页按系统返回键可回到启动页）。
  2. **发送应用内广播**：创建 Action 为 `"com.example.minesweeper.START_GAME"` 的 `Intent`，并通过 `bc.setClass(start.this, StartGameReceiver.class)` 指定接收器后调用 `sendBroadcast(bc)`。
- `StartGameReceiver`（在 `AndroidManifest.xml` 中注册，`android:exported="false"`）收到广播后执行 `Toast.makeText(context, "游戏开始！", Toast.LENGTH_SHORT).show()`。
- 截图底部圆角白色 Toast 左侧显示应用图标、右侧显示**“游戏开始！”**文字，即为该广播接收器的工作结果。主界面此时也已加载完成：顶部左侧 LED 显示 `010`（10 颗雷），中间是黄色微笑表情，右侧 LED 显示 `000`（尚未开始计时）。

<a id="sec-3-3"></a>
### 3.3 初级初始棋盘与游戏窗口

![初级初始棋盘](screenshots/03-beginner-initial.png)

**画面说明**：
- Toast 消失后看到的是默认难度**初级**（`diff = 0`）的全新未开局棋盘。
- 游戏主界面布局 `res/layout/activity_main.xml` 从上到下/从外到内的层次为：
  - 根布局垂直 `LinearLayout`（`R.id.root`，`gravity="center"`，`background="@drawable/ic_launcher_foreground"`）居中放置游戏窗口。
  - **游戏窗口**（外层 `LinearLayout`，背景 `bg_raised`）：凸起的经典灰面板，包裹状态面板和雷区。
  - **状态面板**（`FrameLayout`，背景 `bg_sunken`，内边距 `4dp`）：左侧放 `led_mines`（高 `30dp`，起始对齐）、正中间放 `face`（`42dp × 42dp`，居中）、右侧放 `led_timer`（高 `30dp`，末尾对齐）。
  - **雷区外框**（`FrameLayout` 包裹 `BoardView`，背景 `bg_sunken`，内边距 `4dp`）：凹陷边框将棋盘围住，形成经典立体纵深。
- 初始状态下 `game.started == false`、`gameOver == false`、`time == 0`、`flags == 0`，因此两侧 LED 分别显示 `010` 和 `000`，所有 81 个格子均为左上亮白、右下暗灰的凸起方块。

<a id="sec-3-4"></a>
### 3.4 右上角菜单与难度选择

![右上角溢出菜单展开](screenshots/04-main-menu.png)

**画面说明**：
- 点击右上角溢出图标 `⋮`（位于“新的一局”图标按钮右侧）展开 `res/menu/main_menu.xml` 中的菜单项。
- 菜单内容从上到下依次为：
  1. **初级（9×9 · 10 雷）**：当前选中，右侧显示紫色单选圆点（`checkableBehavior="single"` 单选组效果）。
  2. **中级（16×16 · 40 雷）**：未选中的空心单选圆圈。
  3. **高级（16×30 · 99 雷）**：未选中的空心单选圆圈。
  4. **显示问号 (?)**：复选框（`android:checkable="true"`），当前处于勾选状态（蓝色方块白勾）。取消勾选后长按标记不再出现问号。
  5. **最佳成绩...**：打开三难度成绩对话框。
  6. **玩法说明**：打开规则说明对话框。
  7. **关于扫雷**：打开版本与简介对话框。
  8. **项目地址**：通过**隐式 Intent**（`Intent.ACTION_VIEW` + `Uri.parse("https://github.com/FUSHANGUANG/Minesweeper")`）调用外部浏览器打开本项目 GitHub 仓库（应用自身未声明 `INTERNET` 权限，跳转由系统浏览器完成）。
- 菜单勾选状态由 `syncMenuChecks(Menu menu)` 在 `onCreateOptionsMenu()` 中初始化，并在用户切换菜单项时通过 `item.setChecked(...)` 同步更新。
- 切换难度时，`onOptionsItemSelected()` 调用 `newGame(0/1/2)` 重置游戏并写入 SharedPreferences，随后触发 `boardView.requestLayout()` 让棋盘按新的行列数重新测量尺寸。

<a id="sec-3-5"></a>
### 3.5 玩法说明对话框

![玩法说明对话框](screenshots/05-rules-dialog.png)

**画面说明**：
- 选择菜单中的“玩法说明”后，调用 `showRules()` 使用 `AlertDialog.Builder` 弹出标题为**“玩法说明”**的系统风格对话框，正文读取 `R.string.rules_text`（位于 `res/values/strings.xml`），底部提供**“确定”**按钮关闭。
- 对话框完整列出 5 条内置规则说明：
  1. **轻点**：翻开格子，第一次点击永远不会踩雷（代码实际进一步保证首点周围 8 格也无雷）。
  2. **长按**：插旗 🚩 标记雷位；再次长按变问号 `?`；第三次长按取消标记。
  3. **数字的含义**：以该格为中心，周围 8 个格子中地雷的数量。
  4. **快速翻开**：在已翻开的数字上轻点，若周围插旗数正好等于该数字，其余格子自动翻开。
  5. **计时与记录**：从第一次点击开始计时，获胜后自动保存该难度的最佳成绩。

<a id="sec-3-6"></a>
### 3.6 最佳成绩对话框与记录管理

![最佳成绩对话框](screenshots/06-best-scores.png)

**画面说明**：
- 选择菜单中的“最佳成绩...”后，调用 `showBest()` 弹出标题为**“最佳成绩”**的对话框，依次展示初级、中级、高级的最佳用时。
- 每个难度的成绩通过 `bestText(int diffIndex)` 读取 SharedPreferences 中键名为 `"best." + diffIndex` 的整数值（默认 `-1`）：
  - 未记录时返回 `"暂无记录"`（图中中级、高级均为暂无记录）。
  - 有记录时返回 `"xx 秒"`（图中初级已有记录 `57 秒`）。
- 底部按钮：
  - **清除记录**（Neutral 按钮）：循环移除 `best.0`、`best.1`、`best.2` 三个键并 `apply()`，随后重新调用 `showBest()` 展示刷新后的成绩列表。**该操作只清除成绩键，不会修改当前难度设置 `diff` 或问号开关 `marks`**。
  - **关闭**（Positive 按钮）：关闭对话框，不修改数据。

<a id="sec-3-7"></a>
### 3.7 关于扫雷对话框

![关于扫雷对话框](screenshots/07-about-dialog.png)

**画面说明**：
- 选择菜单中的“关于扫雷”后，调用 `showAbout()` 弹出标题为**“关于扫雷”**的对话框，正文读取 `res/values/strings.xml` 中的 `R.string.about_text`：
  - 版本行：`扫雷 · Android 版 v1.0`（与 `app/build.gradle.kts` 中的 `versionName = "1.0"` 对应）。
  - 简介行：`复刻 Windows 7 自带小游戏《扫雷》的经典界面与手感。`
- 点击**“确定”**按钮关闭对话框，不影响当前棋局进度。

<a id="sec-3-8"></a>
### 3.8 按住格子的按压反馈与惊讶表情

![按住格子时的惊讶表情与长按插旗](screenshots/08-press-surprised.png)

**画面说明**：
- 手指在雷区任意格子按下（`MotionEvent.ACTION_DOWN`）时，`BoardView.onTouchEvent()` 会立即执行：
  - 记录当前按住的格子下标 `pressedIndex = i`，绘制时该格不再画亮白凸起边，而是改画暗灰平边框以表现“按下去”的视觉效果。
  - 调用 `face.setKind(FaceView.SURPRISED)` 将顶部笑脸切换为**惊讶表情（SURPRISED）**——可以看到图中黄色圆脸挑起了两条眉毛、嘴巴张成圆形。
  - 调用 `postDelayed(longPress, 350)` 启动一个延迟 **350 ms（0.35 秒）** 的长按任务。
- 图中手指持续按住超过 350 ms，因此 `longPress` 任务触发：对未翻开的左上角格子执行 `game.toggleMark(pressedIndex, marksOn)` 插上一面红旗 🚩，左上角剩余雷数 LED 随之从 `010` 变为 **`009`**，右侧计时器已开始走秒。
- 抬起手指（`ACTION_UP`）时，代码会移除尚未执行的长按任务 `removeCallbacks(longPress)`，在游戏未结束的前提下恢复普通笑脸 `NORMAL`，并根据 `longFired` 标志决定本次抬手是否还要触发翻开：若已触发过长按插旗（`longFired == true`），抬手**不会**再翻开格子，避免“插旗又翻开”的误操作；若手指滑出或触摸被系统取消（`ACTION_CANCEL`），同样清理任务、恢复表情并重绘。

<a id="sec-3-9"></a>
### 3.9 插旗、问号标记与经典数字配色

![旗子、问号标记与彩色数字](screenshots/09-marks-question.png)

**画面说明**：
- 图中展示了标记体系与数字提示同时工作的中后盘局面：
  - **红旗 🚩**（红色三角旗面 `#E00000` + 黑色旗杆与底座）：标记玩家推测是地雷的位置。左上角剩余雷数 LED 显示 **`001`**（`10` 颗雷 − `9` 面旗 = `1`）。注意剩余雷数只是按旗子数量推算的显示值，**并不代表已经找对了雷**；旗子插得过多时还会显示负数（如 `-02`）。
  - **问号 ?**（黑色问号字符）：图中左上角 `(第 1 行, 第 1 列)` 与底部 `(第 9 行, 第 3 列)` 的两个格子处于问号状态，用于标记“不确定是否有雷”的格子。问号属于纯视觉备忘标记：**不计入** `flags`（不影响剩余雷数 LED），也**不具备防误触保护**——`reveal(i)` 只拦截 `mark[i] == MARK_FLAG` 的旗子格，因此轻点问号格仍会正常将其翻开。
  - **彩色数字**：每个数字表示其周围 8 格内的真实地雷数量，`BoardView` 使用经典配色数组 `NUM_COLORS` 绘制（字号为格子边长的 `68%`，加粗居中）：

| 数字 | 颜色名称 | 色值 | 示例位置参考（上图） |
| :---: | :--- | :--- | :--- |
| 1 | 纯蓝 | `#0000FF` | 大面积边缘与内部 `1` |
| 2 | 绿色 | `#008000` | 左侧与右上区域的绿色 `2` |
| 3 | 红色 | `#FF0000` | 第 2 行左数第 3 格红色 `3` |
| 4 | 藏青（深蓝） | `#000080` | 第 4 行中部的深蓝色 `4` |
| 5 | 栗色（暗红） | `#800000` | 高级图 `11-expert.png` 中部可见栗色 `5` |
| 6 | 青色 | `#008080` | `NUM_COLORS[6]` 定义 |
| 7 | 黑色 | `#000000` | `NUM_COLORS[7]` 定义 |
| 8 | 灰色 | `#808080` | `NUM_COLORS[8]` 定义 |

- **长按标记的精确循环逻辑**（对应 `MinesweeperGame.toggleMark(int i, boolean marksOn)`）：
  - 仅对未翻开且游戏未结束的格子生效；如果该格已翻开或是旗子，直接返回。
  - 状态流转：
    - `MARK_NONE (0)` → `MARK_FLAG (1)`：同时 `flags++`。
    - `MARK_FLAG (1)` → 若 `marksOn == true` 则变为 `MARK_QUESTION (2)`，否则直接变回 `MARK_NONE (0)`；两种情况都会执行 `flags--`。
    - `MARK_QUESTION (2)` → `MARK_NONE (0)`（不再改变 `flags`）。
  - 因此，在菜单中关闭“显示问号 (?)”后，长按行为简化为**插旗 ↔ 取消旗**两态切换，插旗计数始终与画面上的旗子数量保持一致。

<a id="sec-3-10"></a>
### 3.10 中级难度实战（16×16 · 40 雷）

![中级难度棋盘](screenshots/10-intermediate.png)

**画面说明**：
- 通过菜单选择“中级（16×16 · 40 雷）”后，`MinesweeperGame.newGame(1)` 按 `rows = 16`、`cols = 16`、`mineCount = 40` 重建长度为 `256` 的四个棋盘数组。
- 图中正在进行中级对局：剩余雷数 LED 显示 **`024`**（`40` 颗雷 − `16` 面旗），计时器显示 **`022`**（用时 22 秒），棋盘上已翻开大量蓝色 `1`、绿色 `2`、红色 `3` 和藏青色 `4`。
- **自适应测量表现**：相比初级，`BoardView` 的列数从 9 变为 16，`onMeasure()` 重新计算格子边长 `cell`（本图中格子明显变小），使 `16 × 16` 棋盘完整居中容纳在横屏面板内，外层灰色凸起窗口和凹陷状态面板随棋盘宽度自动收紧适配。

<a id="sec-3-11"></a>
### 3.11 高级难度与横屏自适应棋盘（16 行 × 30 列 · 99 雷）

![高级难度棋盘与自适应测量](screenshots/11-expert.png)

**画面说明**：
- 高级难度在 `MinesweeperGame.DIFFS` 中定义为 `new Diff("高级", 16, 30, 99)`，即 **`rows = 16`（16 行）、`cols = 30`（30 列）、`mineCount = 99` 颗雷**，总计 `16 × 30 = 480` 个格子，菜单与成绩对话框中的文案写作“高级（16×30 · 99 雷）”。
- 图中正在进行高级对局：剩余雷数 LED 显示 **`069`**（`99 − 30 = 69`，棋盘上共插了 30 面旗），计时器显示 **`037`**（37 秒），棋盘上出现了蓝 `1`、绿 `2`、红 `3`、藏青 `4` 以及栗色的 **`5`**。
- **`BoardView.onMeasure()` 自适应算法详解**：
  - 先计算扣除自身 `padding`（凹陷边框宽度）后的可用宽高 `availW`、`availH`；若高度测量模式为 `UNSPECIFIED`（例如外层放入 `ScrollView`），则不按高度限制。
  - 格子边长公式为：

    \[
    \text{cell} = \max\Big(6\text{dp},\ \min\Big(44\text{dp},\ \min\Big(\frac{\text{availW}}{\text{cols}},\ \frac{\text{availH}}{\text{rows}}\Big)\Big)\Big)
    \]

  - 下限 `6dp` 防止格子小到无法绘制，上限 `44dp` 防止小棋盘格子过大撑破布局；高级 `16 行 × 30 列` 时，横向 30 列成为主要宽度约束，格子自动缩小（本图实测每格约 `35px`，密度为 `2.0` 即约 `17.5dp` 边长），让 30 列宽棋盘在横屏下一屏完整呈现，无需左右滚动。
  - 测量结果尺寸为 `round(cell × cols) + paddingLeft + paddingRight`（高同理），外层 `wrap_content` 的窗口面板因此始终紧贴棋盘。
  - 切换难度时 `MainActivity.newGame()` 在 `game.newGame(diff)` 之后特意调用 **`boardView.requestLayout()`** 而非仅调用 `invalidate()`：因为 `invalidate()` 只触发 `onDraw()` 重绘，不会触发重新测量；行列数改变后必须 `requestLayout()` 才能让系统重新执行 `onMeasure()` 算出新的格子尺寸。

<a id="sec-3-12"></a>
### 3.12 踩雷失败与终局画面绘制规则

![踩雷失败终局画面](screenshots/12-game-over.png)

**画面说明**：
当玩家轻点踩中地雷，或在快速翻开 `chord()` 时因旗插错翻到地雷，`MinesweeperGame.lose(hit)` 会立即执行：
1. 设置 `gameOver = true`，记录踩中的雷下标 `hitIndex = hit`，并将踩中格标记 `open[hit] = true`。
2. 通过 `changed()` 刷新棋盘与 LED，再回调 `MainActivity.onFinished(false)` 将顶部表情切换为**阵亡表情 `DEAD`**（双眼变成黑色的 `× ×` 叉号，嘴角向下撇）。
3. 计时器立即停止累加（图中定格在 `004` 秒），左侧 LED 显示当前旗子推算后的剩余雷数（本图插了 1 面正确旗与 2 面错误旗，共 3 面旗，显示 **`007`**，即 `10 − 3`）。
4. **失败不弹出对话框**，完整棋盘直接留在屏幕上方便玩家复盘；点击中间的表情按钮或右上角“新的一局”图标即可重开。

`BoardView.drawCell()` 在失败终局（`gameOver == true`）下的绘制分支，在下图中全部清晰可见：

| 格子类型 | 绘制效果 | 上图位置示例 |
| :--- | :--- | :--- |
| **踩中的那颗雷**（`i == hitIndex`） | 整格填充纯红底色 `#FF0000`，中央画黑色地雷图标 | 第 6 行右侧醒目的**红底地雷** |
| **插错的旗**（`mark == MARK_FLAG` 且 `!mine[i]`） | 在该格画出地雷图标，并在对角线叠加红色粗叉 `drawCross()`（`#FF0000`） | 红底雷正上方的**两颗雷图标加红叉**（第 4、5 行相邻位置） |
| **插对的旗**（`mark == MARK_FLAG` 且 `mine[i]`） | 保留显示原来的红色小旗，不画叉、不改成雷 | 底部偏左（第 9 行）保留的**一面红色小旗** |
| **未插旗的其他地雷**（`gameOver && mine[i]` 且未标旗） | 在原本未翻开的灰色格子上直接画出黑色地雷图标 | 棋盘四周其余散落的黑色地雷图标 |
| **已翻开的数字格** | 保持平坦灰底细线框与原数字颜色 | 左侧和中部的蓝 `1`、绿 `2`、红 `3` |

> 地雷图标本身使用 16×16 的局部坐标系绘制：`canvas.scale()` 缩放到格子边长的 `68%` 后，画出圆心 `(8,8)` 半径 `4.9` 的黑圆、4 条十字交叉直线形成的 8 根放射引线，以及左上角一小块白色高光方块，视觉辨识度高。

<a id="sec-3-13"></a>
### 3.13 胜利祝贺弹窗与最佳成绩判定

![胜利祝贺弹窗与新纪录提示](screenshots/13-win-dialog.png)

**画面说明**：
当翻开的非雷格子数达到总数减去雷数（`opened == rows * cols - mineCount`，`checkWin()` 判定）时：
- `MinesweeperGame.win()` 设置 `gameOver = true`，将所有尚未插旗的地雷格自动设为 `MARK_FLAG`，令 `flags = mineCount`（因此剩余雷数 LED 必定归零为 **`000`**），随后回调 `MainActivity.onFinished(true)`。
- `MainActivity` 将笑脸切换为**墨镜胜利表情 `COOL`**，并调用 `saveBestAndCongratulate()` 检查、保存成绩并弹出标题为**“扫雷”**的祝贺 `AlertDialog`。
- 上图是一次真实胜利结算画面：顶部中央可见戴着黑色墨镜的笑脸、左侧剩余雷数 **`000`**、右侧计时定格 **`013`**；对话框显示：
  - `🎉 恭喜！你以 13 秒完成了「初级」扫雷！`
  - `🏆 新纪录！原最佳成绩：57 秒`
- `saveBestAndCongratulate()` 读取 `best.<diffIndex>`（默认 `-1`）后分为三种分支：
  1. **首次记录**（`prev < 0`）：立即保存本局用时 `game.time` 为该难度最佳成绩，追加提示 `“这是你在该难度的第一个最佳成绩！”`。
  2. **打破纪录**（`game.time < prev`）：将更短的用时写入 SharedPreferences 覆盖旧纪录，追加提示 `“🏆 新纪录！原最佳成绩：xx 秒”`（上图即此分支）。
  3. **未破纪录**（`game.time >= prev`）：不修改已存最佳成绩，追加提示 `“当前最佳成绩：xx 秒，再快一点就能打破啦。”`。
- 点击对话框中的**“确定”**按钮即可关闭弹窗，查看完整胜利棋盘。

<a id="sec-3-14"></a>
### 3.14 胜利棋盘、自动插旗与墨镜表情

![胜利后的完整棋盘](screenshots/14-win-board.png)

**画面说明**：
- 上图是关闭祝贺对话框后的完整胜利棋盘：所有非雷格子均已翻开，所有 10 颗地雷位置全部插上了红色小旗（`win()` 自动补齐标记并令 `flags = mineCount`）。
- 左侧剩余雷数 LED 为 **`000`**，右侧计时器 LED 定格在 **`013`**，顶部中央为 `COOL` 墨镜表情（黑色圆角镜片、镜腿与鼻梁均由 `FaceView` 在 32×32 坐标系下绘制后缩放完成）。
- 注意：与手动插旗不同，胜利判定**只看翻开的安全格数量**（`opened == rows * cols - mineCount`），不要求玩家事先手动插对旗帜——哪怕全程不插一面旗，只要把所有安全格翻开同样获胜，剩余旗帜会在胜利瞬间自动补上。
- 游戏结束后棋盘触摸被锁定（`BoardView` 中 `game.gameOver` 为 `true` 时按下不再响应，`MinesweeperGame` 各操作方法开头也都有 `if (gameOver) return;` 守卫）。点击**笑脸按钮**或**右上角“新的一局”图标**即可用相同难度开始下一局；若需要换难度则打开溢出菜单选择。

<a id="sec-3-15"></a>
### 3.15 隐式 Intent：点击“项目地址”跳转外部浏览器

![隐式 Intent 点击项目地址与外部浏览器跳转对比标注图](screenshots/15-implicit-intent.png)

下图为隐式 Intent 拉起的外部浏览器**未裁剪完整竖屏原图**（与上图右半部分为同一次运行抓取）：

![隐式 Intent 拉起的外部浏览器完整实机画面](screenshots/16-implicit-intent-browser.png)

**触发源码**（`MainActivity.java` 第 216～219 行，`onOptionsItemSelected` 的 `action_address` 分支）：

```java
} else if (id == R.id.action_address){
    //Intent隐式启动
    Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/FUSHANGUANG/Minesweeper"));
    startActivity(intent);
}
```

**原理与实测现象说明**：

- **为什么属于隐式 Intent**：构造 `Intent` 时只指定了动作 `Action`（`Intent.ACTION_VIEW`）与数据 `Data`（`Uri.parse("https://github.com/FUSHANGUANG/Minesweeper")`），**既没有**像启动页那样用 `new Intent(start.this, MainActivity.class)` 指定目标 Activity 类，**也没有**像开始广播那样调用 `setClass(...)` 指定接收器组件。目标由谁承接，完全交给系统 `PackageManager` 去匹配各应用清单里的 `<intent-filter>`。
- **为什么实测没有弹出“选择打开方式”列表**：点击前通过系统包管理查询可处理该 `https` 链接的组件，本机**只有 1 个匹配项**：`com.android.chromium/com.google.android.apps.chrome.IntentDispatcher`（模拟器内置 Chromium 浏览器）。系统只匹配到唯一应用时直接启动它，不弹 `ResolverActivity` 多选框；若设备装有多个浏览器且均未设为默认，系统才会自动弹出“打开方式”选择列表（同样属于隐式 Intent 的标准解析流程）。
- **系统日志（`logcat -s ActivityTaskManager:I`）佐证**：

  ```text
  12-27 00:06:08.090  1255  1771 I ActivityTaskManager: START u0 {act=android.intent.action.VIEW dat=https://github.com/... cmp=com.android.chromium/com.google.android.apps.chrome.IntentDispatcher} from uid 10092, pid 10935
  12-27 00:06:08.160  1255  1771 I ActivityTaskManager: START u0 {act=android.intent.action.VIEW dat=https://github.com/... flg=0x14002000 cmp=com.android.chromium/org.chromium.chrome.browser.ChromeTabbedActivity (has extras)} from uid 10032, pid 6043
  ```

  第一条日志中 `act=android.intent.action.VIEW` 和 `dat=https://github.com/...` 正是代码传入的两个参数；`cmp=...`（目标组件）源码里并未写死，是**系统解析后填进去的**，并由 `from uid 10092`（扫雷应用 UID）发起；紧接着第二条日志由 Chromium 自身进程把请求交接到真正显示网页的 `ChromeTabbedActivity`。
- **画面与横竖屏细节核对**：
  - 右图顶部地址栏显示 `github.com/FUSHANGUANG/Minesw…`（因竖屏宽度限制末尾省略显示），页面内仓库路径显示为 **`FUSHANGUANG / Minesweeper`**，仓库简介为“扫雷Android大作业”，与代码中的目标 `Uri` 一致。
  - 扫雷界面固定横屏（`1600×900`），外部浏览器未锁定横屏，被拉起后按设备方向渲染为竖屏 **`900×1600`**，属于跨应用正常的屏幕方向变化。
  - 整个网络访问和网页渲染都发生在外部浏览器内部；扫雷自身的 `AndroidManifest.xml` **未声明 `INTERNET` 权限**，即便在断网环境点击“项目地址”也能正常拉起浏览器（仅网页内容由浏览器提示无法加载）。

---

<a id="sec-4"></a>
## 4. 操作方式与游戏规则

### 4.1 触屏与界面操作速查

| 操作动作 | 生效区域 | 触发条件 | 对应代码入口与效果 |
| :--- | :--- | :--- | :--- |
| **轻点（单击）未翻开的非旗格** | 棋盘格子 | 手指按下后 `< 350 ms` 内抬起，且未移动出判定流程 | `BoardView` `ACTION_UP` → `game.reveal(j)` 翻开格子（首点触发安全布雷） |
| **轻点已翻开的数字格（快速翻开）** | 已翻开且数字 `1~8` 的格子 | 轻点 | `BoardView` `ACTION_UP` → `game.chord(j)`：周围旗数等于数字时翻开其余未插旗邻格 |
| **长按插旗 / 问号 / 取消** | 未翻开的格子 | 按住不动持续约 `350 ms`（0.35 秒） | `BoardView` 的 `longPress` 任务 → `game.toggleMark(pressedIndex, marksOn)` 循环切换标记 |
| **按住拖动前观察按压态** | 棋盘格子 | 手指按住未抬起期间 | `pressedIndex` 使格子呈按压平边框，`face` 切换为 `SURPRISED` 惊讶表情 |
| **重开本局** | 顶部中央表情按钮 | 点击 | `faceView.setOnClickListener` → `newGame(game.diffIndex)` 重置当前难度新局 |
| **工具栏一键重开** | 右上角“新的一局”图标按钮 | 点击 | 菜单项 `R.id.action_new` → `newGame(game.diffIndex)` |
| **切换难度** | 溢出菜单前 3 项 | 点击初级 / 中级 / 高级 | `newGame(0)` / `newGame(1)` / `newGame(2)`，自动保存难度到 SharedPreferences |
| **开关问号标记** | 溢出菜单“显示问号 (?)” | 点击切换复选框勾选 | 翻转 `marksOn` 并保存到 `KEY_MARKS`，调用 `boardView.setMarksOn(marksOn)` |
| **查看 / 清除最佳成绩** | 溢出菜单“最佳成绩...” | 点击菜单项 → 对话框按钮 | `showBest()` 展示三难度成绩；“清除记录”清空全部难度成绩 |
| **查看规则 / 关于信息** | 溢出菜单“玩法说明” / “关于扫雷” | 点击菜单项 | `showRules()` / `showAbout()` 显示对应字符串资源对话框 |
| **打开 GitHub 项目主页** | 溢出菜单“项目地址” | 点击菜单项 | 隐式 Intent（`ACTION_VIEW`）跳转到外部浏览器打开仓库链接 |
| **返回启动页** | 系统返回键 | 按设备返回键 / 返回手势 | 默认 Activity 返回栈行为：`MainActivity` 出栈，回到未 `finish()` 的 `start` 页面 |

### 4.2 核心规则与算法细节

#### （1）邻居定位 `neighborsOf(int i)`

- 棋盘以**一维数组**存储，第 `r` 行第 `c` 列的元素下标为 `i = r * cols + c`（`0 <= r < rows`，`0 <= c < cols`）。
- 遍历 `dr ∈ [-1, 1]`、`dc ∈ [-1, 1]`，跳过自身 `(dr == 0 && dc == 0)` 和越界坐标，将有效的 `nr * cols + nc` 写入临时长度为 8 的数组并截取前 `n` 个有效元素返回。
- 因此内部格子返回 8 个邻居，四条边上的格子返回 5 个邻居，四个角落的格子返回 3 个邻居。

#### （2）首次点击布雷 `firstClick(int safe)`（首点及邻域安全 + Fisher–Yates）

1. **首点与八邻域排除**：新建 `boolean[] exclude`（长度 `rows * cols`），将首点 `safe` 本身及 `neighborsOf(safe)` 全部标记为排除格，使这些位置绝不放雷。因此首点格子的相邻雷数 `num[safe]` 必为 `0`，首次轻点必触发连片展开。
2. **构建候选池**：把所有 `!exclude[i]` 的位置下标依次放入 `pool` 数组，得到有效候选数量 `n`。
   - 兜底保护：若极端情况下棋盘太小导致 `n < mineCount`，则重新构建仅排除首点本身（`i != safe`）的候选池，保证至少首点本身安全（三种内置难度格子数远大于雷数，不会触发该兜底）。
3. **Fisher–Yates 洗牌抽取前 `mineCount` 个位置**：

   ```text
   for k = 0 .. mineCount - 1:
       j = k + random.nextInt(n - k)    // j 在 [k, n) 区间均匀随机
       swap(pool[k], pool[j])
       mine[pool[k]] = true
   ```

   每次迭代把随机选中的雷位交换到区间前部固定位置并标记为雷，剩余候选不重复参与后续抽取，保证不重复布雷且各雷位组合等概率。
4. **预计算数字与启动计时标志**：遍历所有非雷格，统计其 `neighborsOf(i)` 中 `mine[nb]` 为 `true` 的个数写入 `num[i]`；最后置 `started = true`，此后游戏才允许踩雷判负、秒表才开始计时。

#### （3）翻开与洪水填充 `reveal(int i)`

- 前置守卫：`if (gameOver || open[i] || mark[i] == MARK_FLAG) return;`
  - 旗子格受保护不能被直接轻点翻开；已翻开格和已结束对局直接忽略。
  - 问号格（`MARK_QUESTION`）不受守卫拦截，轻点可以正常翻开。
- 若 `!started` 先调用 `firstClick(i)` 完成布雷。
- 若 `mine[i] == true` 调用 `lose(i)` 判负并返回。
- 否则使用 `ArrayDeque<Integer>` 作为栈执行洪水填充：
  - 弹出栈顶 `j`，若 `open[j]` 或 `mark[j] == MARK_FLAG` 则跳过（**洪水填充不会越过旗子格**）。
  - 标记 `open[j] = true` 并递增已翻开计数 `opened++`。
  - 当 `num[j] == 0`（周围无雷的空格）时，把所有尚未翻开的邻居压入栈继续扩散；遇到数字非 `0` 的格子只翻开它自身，不再向外扩展，从而形成经典的“空白带 + 边界数字圈”。
- 填充结束后依次调用 `changed()`（通知界面刷新）与 `checkWin()`（检查是否达成胜利）。

#### （4）快速翻开（中键快开）`chord(int i)`

- 前置守卫：`if (gameOver || !open[i] || num[i] == 0) return;`（只能在已翻开的非零数字格上使用）。
- 统计相邻格子中 `mark[nb] == MARK_FLAG` 的数量 `flagCount`，若 `flagCount != num[i]` 则不做任何操作。
- 若旗数吻合，遍历所有邻居：跳过已翻开或已插旗的格子；对其余格子若是雷则 `lose(nb)` 立即判负（错误旗会导致快开失败），否则调用 `reveal(nb)` 翻开；每次 `reveal` 后立即检查 `if (gameOver) return;`，防止在触发胜利等终局后继续执行后续翻开。

#### （5）胜负判定条件

- **胜利条件**：`!gameOver && opened == rows * cols - mineCount`，即**所有非雷格全部翻开**。不要求旗子位置正确；获胜时自动给所有雷补旗，并将 `flags` 设为 `mineCount`。
- **失败条件**：任何导致非安全雷格被翻开的路径——直接轻点未保护的雷格（`reveal`），或旗子插错后对数字格执行快速翻开（`chord`）——都会调用 `lose(hit)`。
- **终局锁定**：`gameOver == true` 后，`reveal`、`chord`、`toggleMark` 均在入口处直接返回；`BoardView` 也不再响应 `ACTION_DOWN` 返回可触摸状态。

---

<a id="sec-5"></a>
## 5. 难度规格与成绩存储

### 5.1 三种内置难度（`MinesweeperGame.DIFFS`）

| 菜单显示名称 | `diffIndex`（数组下标） | `rows` 行数 | `cols` 列数 | `mineCount` 雷数 | 总格数 | 最佳成绩存储键 |
| :--- | :---: | :---: | :---: | :---: | :---: | :--- |
| 初级（9×9 · 10 雷） | `0` | 9 | 9 | 10 | 81 | `best.0` |
| 中级（16×16 · 40 雷） | `1` | 16 | 16 | 40 | 256 | `best.1` |
| 高级（16×30 · 99 雷） | `2` | 16 | 30 | 99 | 480 | `best.2` |

> 说明：`MinesweeperGame.Diff` 的构造参数顺序为 `(String name, int rows, int cols, int mines)`；高级菜单文案中的“16×30”对应 `rows = 16`、`cols = 30`，即竖向 16 行、横向 30 列，专为横屏宽视野布局设计。

### 5.2 SharedPreferences 持久化设计

`MainActivity` 通过 `getSharedPreferences("minesweeper", MODE_PRIVATE)` 获取应用私有共享偏好（文件保存在应用私有目录的 `shared_prefs/minesweeper.xml` 中，无需任何存储权限）：

| 键常量 / 键名 | 存储类型 | 默认值 | 含义与写入时机 |
| :--- | :--- | :--- | :--- |
| `KEY_DIFF` = `"diff"` | `int` | `0` | 上次游玩的难度下标。在 `newGame(int diff)` 中通过 `prefs.edit().putInt(KEY_DIFF, diff).apply()` 写入；启动时读取并做 `0..DIFFS.length-1` 越界校验，越界回退 `0`。 |
| `KEY_MARKS` = `"marks"` | `boolean` | `true` | 是否允许长按出现问号标记。在菜单切换“显示问号 (?)”时写入；`onCreate` 读取后同步到 `boardView.setMarksOn(marksOn)`。 |
| `KEY_BEST + "0"`（`"best.0"`） | `int` | `-1` | 初级最佳成绩（秒）。`-1` 表示暂无记录；仅在获胜且首次记录或比原纪录更小时写入。 |
| `KEY_BEST + "1"`（`"best.1"`） | `int` | `-1` | 中级最佳成绩（秒），规则同上。 |
| `KEY_BEST + "2"`（`"best.2"`） | `int` | `-1` | 高级最佳成绩（秒），规则同上。 |

**关于棋局状态范围**：
- 持久化只保存“设置与历史最佳成绩”，**不保存进行中的棋盘局面**；退出游戏或点击重开后，当前雷区、旗子和计时均会重新初始化。
- 退出再进入应用时：自动恢复上次的难度、上次的问号开关设置以及历史最佳成绩，但会以该难度直接开启一局全新的初始棋盘。

---

<a id="sec-6"></a>
## 6. 项目架构与核心实现

### 6.1 源码类职责一览（包名 `com.example.minesweeper`）

| 文件路径（位于 `app/src/main/java/com/example/minesweeper/`） | 继承 / 实现 | 核心职责 | 关键方法 / 成员 |
| :--- | :--- | :--- | :--- |
| `start.java` | 继承 `ComponentActivity` | **启动页 Activity**。加载 `inerface.xml`，设置状态栏/导航栏 Insets 边距；点击“开始游戏”后启动主界面并发送开始游戏广播。 | `onCreate(Bundle)`；匿名内部类 `View.OnClickListener` |
| `MainActivity.java` | 继承 `AppCompatActivity`，实现 `MinesweeperGame.Callback` | **游戏主界面与控制器（Presenter/协调层）**。组装 Model 与各自定义 View，处理菜单与所有 `AlertDialog`，管理 `Handler` 秒表与 `SharedPreferences`。 | `onCreate`、`newGame(int)`、`onStateChanged()`、`onFinished(boolean)`、`onCreateOptionsMenu`、`onOptionsItemSelected`、`showBest`、`showRules`、`showAbout`、`saveBestAndCongratulate` |
| `StartGameReceiver.java` | 继承 `BroadcastReceiver` | **广播接收器**。接收 `com.example.minesweeper.START_GAME` 广播并弹出“游戏开始！”Toast。 | `onReceive(Context, Intent)` |
| `MinesweeperGame.java` | 纯 Java 类（不继承 Android View/Activity） | **核心游戏模型与规则引擎（Model）**。维护棋盘数据、布雷、展开、插旗、快开与胜负判定；通过内部接口 `Callback` 向 UI 层通知变化，解耦界面刷新。 | `DIFFS`、`Callback` 接口、`newGame`、`reveal`、`chord`、`toggleMark`、`neighborsOf`、`firstClick`、`checkWin`、`win`、`lose` |
| `BoardView.java` | 继承 `View` | **雷区自定义 View**。负责格子自适应测量（`onMeasure`）、棋盘与图标逐格绘制（`onDraw`/`drawCell`）以及触屏手势识别（`onTouchEvent` + 长按延时任务）。 | `setup(MinesweeperGame, FaceView)`、`setMarksOn(boolean)`、`onMeasure`、`onDraw`、`onTouchEvent`、`cellAt` |
| `FaceView.java` | 继承 `View` | **表情按钮自定义 View**。在 32×32 虚拟坐标系下绘制圆形黄脸与四种状态五官，`setKind` 切换状态时触发 `invalidate()`。 | `NORMAL/SURPRISED/DEAD/COOL` 常量、`setKind`、`getKind`、`onDraw` |
| `LedView.java` | 继承 `View` | **七段数码管 LED 计数器**。将整数转换为 3 位字符串，按 `SEGMENTS` 查表点亮对应的六边形数码管段，黑底上保留暗红未亮段残影。 | `setNumber(int)`（支持 `-99..999` 与负号 `-`）、`onMeasure`、`onDraw` |

### 6.2 模块协作与启动流程图

```mermaid
flowchart TD
    A["桌面点击图标启动应用"] --> B["启动页 Activity：start"]
    B --> C["加载布局 R.layout.inerface（inerface.xml）"]
    C --> D{"用户点击“开始游戏”按钮"}
    D -->|显式 Intent| E["启动游戏页 Activity：MainActivity"]
    D -->|显式广播 com.example.minesweeper.START_GAME| F["StartGameReceiver.onReceive"]
    F --> G["弹出 Toast：游戏开始！"]

    E --> H["MainActivity.onCreate"]
    H --> I["读取 SharedPreferences：diff / marks"]
    H --> J["MinesweeperGame.newGame(diff) 初始化棋盘数据"]
    H --> K["boardView.setup(game, faceView) 绑定棋盘与表情"]
    H --> L["handler.post(tick) 启动 1 秒循环定时任务"]

    M["用户触摸棋盘"] --> N["BoardView.onTouchEvent"]
    N -->|轻点| O["MinesweeperGame.reveal / chord"]
    N -->|长按 350ms| P["MinesweeperGame.toggleMark"]
    O --> Q{"调用 Callback 回调"}
    P --> Q
    Q -->|"onStateChanged()"| R["更新两块 LedView 数值 + boardView.invalidate()"]
    Q -->|"onFinished(win)"| S["切换 FaceView 为 COOL 或 DEAD"]
    S -->|win == true| T["saveBestAndCongratulate 保存最佳成绩并弹窗"]
```

### 6.3 Model–View 解耦与回调接口（`MinesweeperGame.Callback`）

`MinesweeperGame` 内部不持有任何 `Activity` 或 `View` 引用，只定义并持有一个回调接口引用 `private Callback callback`：

```java
public interface Callback {
    /** 某个格子或计数变了：重画棋盘 + 刷新 LED 计数器 */
    void onStateChanged();

    /** 游戏结束。win=true 是赢了，false 是踩雷了 */
    void onFinished(boolean win);
}
```

- `MainActivity` 实现该接口并在 `onCreate` 中调用 `game.setCallback(this)` 完成注册。
- 每当 `reveal`、`chord`、`toggleMark`、`newGame` 改变棋盘数据后调用私有方法 `changed()`（内部判空后调用 `callback.onStateChanged()`），`MainActivity` 在 `onStateChanged()` 里执行：
  - `ledMines.setNumber(game.mineCount - game.flags)`
  - `ledTimer.setNumber(game.time)`
  - `boardView.invalidate()`（请求系统在下一次绘制周期调用 `onDraw`）
- 仅在胜负产生时额外调用 `callback.onFinished(win)`，`MainActivity` 在 `onFinished(boolean win)` 中切换表情（`win ? FaceView.COOL : FaceView.DEAD`），胜利时再执行成绩保存与弹窗。
- 这种单向依赖结构让核心规则类可以在普通 JVM 单元测试中被直接实例化测试，而不依赖 Android 设备或模拟器。

### 6.4 计时器与生命周期安全（`Handler` + `Runnable`）

`MainActivity` 在主线程 `Looper.getMainLooper()` 上创建 `Handler`，定义循环 `Runnable tick`：

- `onCreate` 末尾调用 `handler.post(tick)` 启动循环。
- 每次 `tick.run()` 执行时检查 `if (game.started && !game.gameOver && game.time < 999)`：只有满足“已首点布雷、游戏未结束、时间未达 999 秒”才执行 `game.time++` 并刷新 `ledTimer`；随后无条件执行 `handler.postDelayed(this, 1000)` 安排下一次任务（循环自身常驻，靠条件判断休眠）。
- 秒表计时基于每 `1000 ms` 累加一次 `int time`（非读取系统时钟差值），因此界面切换或重开时 `game.time` 直接由 `game.newGame()` 归零。
- `onDestroy()` 中调用 `handler.removeCallbacks(tick)` 移除所有排队任务，防止 Activity 销毁后 Handler 仍持有内部类引用造成内存泄漏与后台空转。

### 6.5 三个自定义 View 的绘制实现

#### （1）`BoardView` —— 雷区棋盘

- **立体边框视觉原理（左上光源）**：未翻开格先铺 `#C0C0C0` 底色，再调用 `bevel(canvas, x, y, cell, 2, true)` 画宽度为 `2` 的边框线：
  - 上边、左边画亮白色 `#FFFFFF`（受光面 `COLOR_LIGHT`）。
  - 下边、右边画暗灰色 `#7B7B7B`（背光面 `COLOR_DARK`）。
  - 由于人的视觉习惯将“左上亮、右下暗”感知为凸起，无需任何图片素材即可画出立体方块；翻开后格子改为画一圈 `1px` 的 `#9B9B9B` 细线，形成平坦下凹感。
- **图标与数字坐标缩放技巧**：绘制地雷、旗帜、表情五官时不直接写死像素坐标，而是先 `canvas.save()`，平移到格子中心偏移位置后执行 `canvas.scale(icon / 16f, icon / 16f)`（表情为 `s / 32f`），随后在固定的 `16×16` 或 `32×32` 坐标系内按矢量路径坐标绘制，最后 `canvas.restore()`。因此无论高级棋盘格子缩多小，图标比例始终一致且不变形。
- **三种纯 Canvas 图形元素**：
  - 地雷 `drawMine`：4 条交叉直线（`STROKE`，线宽 `1.5`）+ 黑实心圆 + 左上白色高光小方块。
  - 旗帜 `drawFlag`：使用 `Path`（`moveTo` → `lineTo` → `close`）闭合红色三角旗面，再画 `drawRect` 黑旗杆与两级底座。
  - 红叉 `drawCross`：在格子两条对角线方向各画一条红色粗线。
- **重绘效率**：`Paint`、`Path` 对象均作为成员字段在初始化时创建一次，`onDraw` 循环内反复复用并只调用 `setColor`/`setStyle` 等修改属性，避免每帧分配大量临时对象引发 GC 抖动（插旗三角形的 `Path` 在单次绘制内创建，量级极小）。

#### （2）`FaceView` —— 四态表情按钮

- 先画黄色圆脸：圆心 `(16,16)`、半径 `13.5` 的 `#FFD93B` 实心圆，外描 `#7A6A00` 深黄色 `1px` 圆轮廓。
- 五官统一用黑色 `Paint`（圆头线帽 `Paint.Cap.ROUND`），曲线由 `curve(...)` 工具方法调用 `Path.quadTo` 绘制**二次贝塞尔曲线**：

| `kind` 常量 | 数值 | 触发时机 | 五官造型 |
| :--- | :---: | :--- | :--- |
| `NORMAL` | `0` | 开局 / 新局 / 手指抬起且游戏未结束 | 两颗黑色圆眼 + 向上弯的微笑弧线 |
| `SURPRISED` | `1` | `BoardView` `ACTION_DOWN` 按住雷区时 | 两条上挑眉毛 + 圆眼 + 张圆的嘴（小圆点嘴） |
| `DEAD` | `2` | `onFinished(false)` 踩雷失败 | 双眼位置画两组交叉斜线 `× ×` + 向下撇的难过嘴弧 |
| `COOL` | `3` | `onFinished(true)` 获胜 | 黑色圆角矩形墨镜双镜片 + 鼻梁 + 两侧镜腿 + 微笑弧线 |

- `setKind(int k)` 只有在状态值确实改变时才调用 `invalidate()`，避免按住期间每一帧重复触发无效重绘。

#### （3）`LedView` —— 七段数码管显示屏

- 七段命名遵循通用定义：`a`（顶横）、`b`（右上竖）、`c`（右下竖）、`d`（底横）、`e`（左下竖）、`f`（左上竖）、`g`（中横）。
- 静态数组 `SEGMENTS` 存储每个字符所需点亮的段字母组合（如 `'2'` 对应 `"abged"`、`'-'` 对应 `"g"`、空格对应 `""`）。
- 几何坐标 `PTS` 由 `hSeg`（横段）与 `vSeg`（竖段）生成六边形多边形顶点数组（`20×36` 设计尺寸），`onDraw` 按当前控件高度计算缩放系数 `scale = (getHeight() - 4) / 36f` 后逐个绘制闭合多边形。
- 配色与数字格式：
  - 点亮的段：`#FF0000` 纯红；未点亮的段：`#2C0808` 暗红色（在黑底 `#000000` 上形成淡淡的段影，接近真实数码管质感）。
  - `setNumber(int v)` 先将 `v` 限制在 `[-99, 999]` 区间：负数格式化为 `"-" + 两位补零数字`（例如 `-5` 显示 `-05`），非负数格式化为 `%03d`（例如 `7` 显示 `007`），固定 3 位字符布局，数字位置稳定不跳动。

### 6.6 Android 组件与资源机制说明

- **Intent 的两种用法**：
  - **显式 Intent**：`start.java` 中 `new Intent(start.this, MainActivity.class)` 明确指定目标类跳转页面；发送广播时也通过 `bc.setClass(start.this, StartGameReceiver.class)` 限定到本应用内的接收器组件，符合 Android 对隐式广播与组件安全的要求。
  - **隐式 Intent**：`MainActivity` 菜单项“项目地址”通过 `new Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/FUSHANGUANG/Minesweeper"))` 交由系统中能处理 HTTP 链接的应用（浏览器）打开（实机跳转截图与 `logcat` 解析日志见 [3.15 隐式 Intent 实测](#sec-3-15)）。
- **BroadcastReceiver 与 Toast**：`StartGameReceiver` 在 `AndroidManifest.xml` 静态注册 `intent-filter`（Action 为 `com.example.minesweeper.START_GAME`），并声明 `android:exported="false"`（不允许外部其他应用触发该接收器）。`onReceive` 中创建并显示 `Toast.LENGTH_SHORT` 提示。
- **Manifest 其他配置**：
  - 两个 Activity 均设置 `android:screenOrientation="landscape"` 固定横屏；`MainActivity` 额外设置 `android:windowSoftInputMode="adjustResize"`。
  - 应用主题 `@style/Theme.EmptyViewsActivity`，继承 `Theme.Material3.DayNight`（并配有 `res/values-night/themes.xml` 夜间主题资源），其中透明化 `statusBarColor` 与 `navigationBarColor`、关闭浅色状态栏图标，并通过 `ThemeOverlay.App.ActionBar` 将 `colorControlNormal` 和 `actionMenuTextColor` 设为白色，保证右上角菜单图标在深色背景上清晰可见。
  - 应用未声明任何 `<uses-permission>` 权限。
- **边到边显示（EdgeToEdge）与系统栏避让**：
  - `start` 和 `MainActivity` 均在 `onCreate` 中调用 `EdgeToEdge.enable(this)` 让内容延伸到系统状态栏/导航栏下方，再使用 `ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.root), ...)` 读取 `WindowInsetsCompat.Type.systemBars()` 并给根布局设置对应方向的 `padding`，使棋盘与按钮不被刘海、状态栏或底部导航条遮挡。
  - `MainActivity` 还获取 `getSupportActionBar()` 并关闭标题文字（`setDisplayShowTitleEnabled(false)`）、设置背景为透明 `ColorDrawable`、取消阴影 `setElevation(0)`，因此屏幕上看到的是完全悬浮在黑金背景右上角的两枚白色/金色菜单图标。
- **XML 立体边框 `layer-list` 原理（`bg_raised.xml` / `bg_sunken.xml`）**：
  - 两种边框都由三层 `<shape>` 矩形叠加而成，中间填充色均为经典窗口灰 `#C0C0C0`：
    - **凸起 `bg_raised`**：底层纯白 `#FFFFFF`，第二层 `#808080` 向右下各偏移 `2dp`（`left="2dp" top="2dp"`），第三层 `#C0C0C0` 四边各内缩 `2dp`（`left/top/right/bottom="2dp"`）盖回中心——最终只在**上、左**露出白边，在**下、右**露出灰边。
    - **凹陷 `bg_sunken`**：底层暗灰 `#808080`，第二层白色 `#FFFFFF` 向右下偏移 `2dp`，第三层 `#C0C0C0` 四边内缩 `2dp`——与凸起相反，在**上、左**露出灰边，在**下、右**露出白边。
  - `bg_face.xml` 是一个 `selector`：当表情按钮处于 `android:state_pressed="true"` 时引用 `bg_sunken`（按下凹陷），平时引用 `bg_raised`（常态凸起），无需在 Java 代码中手动切换背景即可实现按键按压立体反馈。
- **背景资源说明**：`res/drawable/` 下同时提供了蓝色渐变背景 `bg_page.xml`（`#3A6EA5` → `#25567E` → `#16334F`），不过当前 `activity_main.xml` 与 `inerface.xml` 的根背景均引用的是矢量图案 `@drawable/ic_launcher_foreground`（黑底金色几何纹样），因此实机画面以黑金背景为准。

---

<a id="sec-7"></a>
## 7. 目录结构说明

以下为项目的真实文件组织（省略 `.git`、`.idea`、`.gradle` 与自动生成的 `build/` 中间产物目录）：

```text
Minesweeper/
├── README.md                          # 项目介绍文档（本文件）
├── screenshots/                       # README 引用的实机运行截图（共 17 张 PNG）
│   ├── 00-ui-annotated.png            # 界面结构编号标注图
│   ├── 01-start-page.png              # 启动页
│   ├── 02-start-toast.png             # 广播 Toast 提示
│   ├── 03-beginner-initial.png        # 初级初始棋盘
│   ├── 04-main-menu.png               # 右上角菜单
│   ├── 05-rules-dialog.png            # 玩法说明对话框
│   ├── 06-best-scores.png             # 最佳成绩对话框
│   ├── 07-about-dialog.png            # 关于对话框
│   ├── 08-press-surprised.png         # 按压与惊讶表情
│   ├── 09-marks-question.png          # 插旗、问号与数字配色
│   ├── 10-intermediate.png            # 中级棋盘
│   ├── 11-expert.png                  # 高级棋盘
│   ├── 12-game-over.png               # 失败终局绘制
│   ├── 13-win-dialog.png              # 胜利成绩弹窗
│   ├── 14-win-board.png               # 胜利完整棋盘
│   ├── 15-implicit-intent.png          # 隐式 Intent 对比标注图
│   └── 16-implicit-intent-browser.png  # 隐式 Intent 外部浏览器原图
├── build.gradle.kts                   # 根构建脚本（声明 com.android.application 插件）
├── settings.gradle.kts                # 仓库配置、Foojay 工具链插件、包含 :app 模块
├── gradle.properties                  # JVM 参数（-Xmx2048m，UTF-8）与 Configuration Cache 开关
├── local.properties                   # 本机 SDK 路径 sdk.dir（不入库，由 Android Studio 生成）
├── gradlew / gradlew.bat               # Gradle Wrapper 启动脚本（Linux/macOS 与 Windows）
├── gradle/
│   ├── libs.versions.toml             # Version Catalog：AGP 与所有依赖的版本统一管理
│   ├── gradle-daemon-jvm.properties   # Gradle 守护进程 JVM 工具链版本（toolchainVersion=25）及下载源
│   └── wrapper/
│       ├── gradle-wrapper.jar
│       └── gradle-wrapper.properties # Wrapper 配置（Gradle 9.6.0，腾讯云分发镜像）
└── app/
    ├── build.gradle.kts               # app 模块构建配置（SDK 版本、Java 11 兼容、依赖、release 优化）
    ├── .gitignore                     # 忽略模块内 /build 目录
    ├── release/
    │   └── app-release.apk            # 仓库内已附带并已签名的 Release 安装包（可直接安装）
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml    # 组件声明（start、MainActivity、StartGameReceiver）、主题与横屏配置
        │   ├── ic_launcher-playstore.png
        │   ├── keepRules/rules.keep   # 自定义 R8 keep 规则目录（当前为注释模板）
        │   ├── java/com/example/minesweeper/
        │   │   ├── start.java                 # 启动页 Activity
        │   │   ├── MainActivity.java          # 游戏主界面 Activity（控制器与回调实现）
        │   │   ├── StartGameReceiver.java     # 游戏开始广播接收器
        │   │   ├── MinesweeperGame.java       # 扫雷核心规则与数据模型（纯 Java）
        │   │   ├── BoardView.java             # 雷区棋盘自定义 View
        │   │   ├── FaceView.java              # 表情按钮自定义 View
        │   │   └── LedView.java               # 七段数码管 LED 自定义 View
        │   └── res/
        │       ├── layout/
        │       │   ├── inerface.xml           # 启动页布局（ConstraintLayout + “开始游戏”按钮）
        │       │   └── activity_main.xml      # 游戏主界面布局（窗口面板 + LED + 表情 + 棋盘）
        │       ├── menu/main_menu.xml         # 右上角操作栏与溢出菜单定义
        │       ├── drawable/
        │       │   ├── bg_raised.xml          # 凸起立体边框（layer-list 三层偏移）
        │       │   ├── bg_sunken.xml          # 凹陷立体边框（layer-list 三层偏移）
        │       │   ├── bg_face.xml            # 表情按钮按下/常态边框选择器（selector）
        │       │   ├── bg_page.xml            # 蓝色渐变背景（备用，当前布局未引用）
        │       │   ├── ic_launcher_foreground.xml # 背景与菜单图标矢量图（黑金图案）
        │       │   └── ic_launcher_background.xml # 启动图标背景矢量层
        │       ├── mipmap-*/                  # 各分辨率启动图标（webp）与自适应图标 XML
        │       ├── values/
        │       │   ├── strings.xml            # 应用名称、rules_text 玩法说明、about_text 关于文案
        │       │   ├── colors.xml             # 基础黑白色值
        │       │   └── themes.xml             # Material3 DayNight 基础主题与 ActionBar 白色图标主题覆盖
        │       ├── values-night/themes.xml    # 夜间模式主题配置
        │       └── xml/                       # 备份与数据提取规则（backup_rules、data_extraction_rules）
        ├── test/java/com/example/minesweeper/
        │   └── ExampleUnitTest.java       # 本地 JVM 单元测试（JUnit 4 模板用例）
        └── androidTest/java/com/example/minesweeper/
            └── ExampleInstrumentedTest.java # 设备仪器化测试（AndroidJUnit4 + 包名校验）
```

---

<a id="sec-8"></a>
## 8. 环境要求、安装与构建

### 8.1 构建与依赖版本清单

| 项目 | 当前配置值 | 说明 |
| :--- | :--- | :--- |
| Gradle Wrapper | `9.6.0`（`gradle-9.6.0-bin.zip`） | 分发地址配置为腾讯云镜像 `https://mirrors.cloud.tencent.com/gradle/gradle-9.6.0-bin.zip` |
| Android Gradle Plugin（AGP） | `9.5.3` | 在 `gradle/libs.versions.toml` 中通过 `alias(libs.plugins.android.application)` 引用 |
| 守护进程 JDK 工具链 | `toolchainVersion = 25` | `gradle/gradle-daemon-jvm.properties` 指定；配合 Foojay 解析插件 `1.0.0` |
| 源码/字节码兼容级别 | `JavaVersion.VERSION_11` | `app/build.gradle.kts` 的 `compileOptions` 配置 |
| `compileSdk` / `targetSdk` | `36` / `36` | `compileSdk { version = release(36) }` |
| `minSdk` | `31`（Android 12） | Android 12 及以下低版本系统无法安装运行 |
| 包名 / 命名空间 | `com.example.minesweeper` | `namespace` 与 `applicationId` 一致 |
| 配置缓存 | 已开启 | `gradle.properties` 中 `org.gradle.configuration-cache=true` |
| Release 优化 | 已启用 `optimization` | `release` 块配置 `optimization { enable = true; packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**") }` |

**`app/build.gradle.kts` 声明的依赖**（版本来自 `gradle/libs.versions.toml`）：

| 类型 | 依赖坐标与版本 |
| :--- | :--- |
| 界面与组件库 | `androidx.appcompat:appcompat:1.8.0` |
|  | `com.google.android.material:material:1.10.0` |
|  | `androidx.constraintlayout:constraintlayout:2.2.2` |
|  | `androidx.activity:activity-ktx:1.8.0`（构建脚本声明依赖，业务代码仍全部使用 Java 编写） |
| 本地单元测试 | `junit:junit:4.13.2` |
| 仪器化测试 | `androidx.test.ext:junit:1.1.5` |
|  | `androidx.test.espresso:espresso-core:3.7.0` |

> **重要区分：Java 11 编译兼容 ≠ Gradle 运行 JDK 为 11**
> 项目业务代码使用 Java 编写且 `sourceCompatibility` / `targetCompatibility` 设为 `VERSION_11`，这只是规定业务源码的语法与目标字节码级别；**Gradle 9.6.0 与 AGP 9.5.3 自身的运行环境要求更高的 JDK 版本**，且 `gradle-daemon-jvm.properties` 指定了 `toolchainVersion = 25` 的守护进程工具链。因此不要直接用 JDK 11 运行 `gradlew` 构建。

### 8.2 方式一：免构建直接安装仓库附带 APK（最快体验）

仓库已经提交了一份打包好的 Release 安装包 **`app/release/app-release.apk`**（已启用 v2 APK 签名校验，可直接被 Android 系统识别安装）：

1. 准备一台 **Android 12（API 31）及以上**的手机或模拟器，开启 USB 调试并连接电脑，确保本机 `adb` 可用。
2. 在项目根目录执行：

   ```bash
   adb install -r app/release/app-release.apk
   ```

3. 安装完成后在应用列表点击**“扫雷”**图标，或在连接状态下执行以下命令直接启动：

   ```bash
   adb shell am start -n com.example.minesweeper/.start
   ```

> 若设备上已存在包名相同但**签名不同**的 `com.example.minesweeper` 版本，`adb install -r` 会提示签名冲突（`INSTALL_FAILED_UPDATE_INCOMPATIBLE`）。此时需要先执行 `adb uninstall com.example.minesweeper` 卸载旧版本再安装（注意：卸载会清除该应用原有的最佳成绩等本地数据）。

### 8.3 方式二：使用 Android Studio 构建运行

1. 使用**支持 AGP 9.5.3 的 Android Studio 版本**打开项目根目录（`Minesweeper`）。
2. Android Studio 会自动生成 `local.properties` 并写入本机 SDK 路径（`sdk.dir`）；也可手动创建该文件：

   ```properties
   sdk.dir=C\:\\Users\\你的用户名\\AppData\\Local\\Android\\Sdk
   ```

   > `local.properties` 已加入 `.gitignore`，属于本机私有配置，不会提交到 Git 仓库。
3. 确认本机 JDK 环境满足 Gradle Daemon 工具链要求（见上方 JDK 25 提示），等待 Gradle Sync 完成。
4. 连接设备或启动模拟器，选择 `app` 运行配置点击 **Run ▶** 即可编译、安装并自动启动 `.start` 入口 Activity。

### 8.4 方式三：命令行 Gradle Wrapper 构建与测试

确保本机已配置好 Android SDK（`local.properties` 的 `sdk.dir` 或环境变量 `ANDROID_HOME`）及符合要求的 JDK，在项目根目录执行：

**Windows（PowerShell / CMD）**：

```powershell
# 构建 Debug APK（自动使用调试签名，可直接安装）
.\gradlew.bat :app:assembleDebug

# 构建 Release APK
.\gradlew.bat :app:assembleRelease

# 构建 Debug APK 并安装到当前连接的设备
.\gradlew.bat :app:installDebug

# 执行本地 JVM 单元测试
.\gradlew.bat :app:testDebugUnitTest

# 在已连接设备/模拟器上执行仪器化测试
.\gradlew.bat :app:connectedDebugAndroidTest
```

**macOS / Linux**（将 `.\gradlew.bat` 替换为 `./gradlew` 即可）：

```bash
./gradlew :app:assembleDebug
./gradlew :app:installDebug
```

标准构建输出位置：
- Debug APK：`app/build/outputs/apk/debug/app-debug.apk`
- Release APK：`app/build/outputs/apk/release/app-release.apk`

#### 关于离线构建与避免自动下载的说明

项目默认联网仓库配置在 `settings.gradle.kts` 中（插件与依赖仓库为 `google()`、`mavenCentral()`、`gradlePluginPortal()`，Gradle 发行包本身使用腾讯云镜像）：

- **首次在未缓存依赖的机器上构建**会从上述仓库拉取 AGP、AndroidX、Material 等依赖。
- **已完成过一次同步/构建、本地缓存齐全时**，可以在命令末尾追加 `--offline` 参数强制离线构建，禁止 Gradle 发起依赖下载：

  ```powershell
  .\gradlew.bat :app:assembleDebug --offline
  ```

- **JDK 工具链自动下载提醒**：`settings.gradle.kts` 启用了 `org.gradle.toolchains.foojay-resolver-convention`（版本 `1.0.0`），而 `gradle/gradle-daemon-jvm.properties` 指定了 `toolchainVersion = 25`。如果构建机上没有匹配的本机 JDK 25，Gradle 可能通过 Foojay 解析服务自动下载 JDK 25 工具链。若希望完全不触发任何网络下载，请提前在本机安装对应 JDK 并在 Android Studio / 构建参数中配置好本地工具链路径后再使用 `--offline` 构建。

---

<a id="sec-9"></a>
## 9. 测试说明

当前仓库包含 Android Studio 工程模板自带的基础测试类（位于 `app/src/test` 与 `app/src/androidTest`），尚未编写针对扫雷业务规则的专项自动化测试用例：

| 测试文件 | 测试类型 | 当前测试内容 |
| :--- | :--- | :--- |
| `app/src/test/java/com/example/minesweeper/ExampleUnitTest.java` | 本地 JVM 单元测试（JUnit 4，`@Test`） | `addition_isCorrect()`：断言 `2 + 2` 等于 `4`，验证本地测试环境可用 |
| `app/src/androidTest/java/com/example/minesweeper/ExampleInstrumentedTest.java` | 设备/模拟器仪器化测试（`AndroidJUnit4`） | `useAppContext()`：通过 `InstrumentationRegistry` 获取上下文并断言应用包名为 `"com.example.minesweeper"` |

对应的执行命令见 [8.4 命令行 Gradle Wrapper 构建与测试](#sec-8)。

**后续扩展单元测试的建议切入点**：
由于核心逻辑类 `MinesweeperGame` 是纯 Java 实现（不依赖 `android.view.View` 或 `Activity`，只通过 `Callback` 接口通知外部），可以直接在 `app/src/test` 中实例化并编写 JUnit 测试，例如：
1. **首点安全测试**：对任意首次点击下标调用 `reveal`，断言该格 `mine[i] == false`、`num[i] == 0` 且其所有 `neighborsOf` 邻居均不为雷。
2. **标记状态机测试**：分别在 `marksOn = true` 与 `false` 下连续调用 `toggleMark`，断言 `mark` 值与 `flags` 计数的同步变化。
3. **快速翻开与胜负回调测试**：构造受控棋盘（通过 `Callback` 记录 `onStateChanged` / `onFinished` 调用次数与参数），验证 `chord` 旗数不匹配时不动作、旗数匹配时正确展开、翻开数达 `rows * cols - mineCount` 时触发 `onFinished(true)` 并自动补齐旗帜。
