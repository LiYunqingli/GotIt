# 赚了么 · GotIt

上班打卡 / 实时收入计算 App。点一下开始上班，屏幕上的钱就一位一位往上滚；下班、杀后台、重启手机都不会丢一秒。

<p>
<img src="docs/screenshots/01-home.png" width="24%" />
<img src="docs/screenshots/02-calendar.png" width="24%" />
<img src="docs/screenshots/03-stats.png" width="24%" />
<img src="docs/screenshots/04-settings.png" width="24%" />
</p>


## 功能

**首页（运动中）**
- 圆环进度 + 里程表式滚动金额，每 **100ms** 刷新，**小数点后 4 位**
- 夜班津贴与总金额**同步滚动**（`+¥0.1234 夜班津贴` 单独一行，小数位同样滚动）
- 净在岗时长 `HH:MM:SS`、折算时薪、上班时间、夜班时长
- 暂停 / 继续 / 下班；暂停时收入冻结，继续后无缝接着算
- 每日目标进度环，达标提示

**不丢数据**
- 数据库里只存「上班时间 + 暂停区间 + 费率」，所有数字都是**按当前时间现算**的
- 熄屏、切换 App、系统杀进程、重启手机，回来继续显示，一分不差

**日历**
- 月视图，每格显示当天收入，颜色按金额深浅渐变
- 点任意一天查看当天所有打卡：起止时间、净在岗、暂停、夜班津贴

**统计**
- 本月收入 / 在岗 / 打卡次数 / 平均时薪，环比上月
- 本月每日收入柱状图
- 夜班津贴本月 & 累计，全部累计（总收入 / 总在岗 / 出勤天数 / 日均）

**设置**
- 正常时薪、夜班时薪（自动算出「每小时多赚多少」）
- 夜班 / 加班时段，30 分钟步进 + 4 组快捷预设，自动识别是否跨零点
- 每日目标金额、震动反馈、上班时屏幕常亮
- 清空记录（二次确认）

**下班结算**
- 撒花动效 + 今日战报弹窗：收入、时长、折算时薪、夜班津贴、起止时间

## 技术栈

| 项 | 选择 |
|---|---|
| 语言 | Kotlin |
| UI | Jetpack Compose + Material 3（纯深色） |
| 数据库 | Room（SQLite） |
| 配置存储 | DataStore Preferences |
| 动画 | Compose Animation / 自绘 Canvas（圆环、撒花、里程表） |
| minSdk | 26（Android 8.0）→ 覆盖 Android 11 及更低 |
| targetSdk / compileSdk | 34 |
| AGP / Gradle / Kotlin | 8.5.2 / 8.7 / 2.0.20 |

无需联网，无任何危险权限（只申请了 `VIBRATE`）。数据只在本机。

## 怎么跑起来

**这一版是在本机命令行完整编译、安装、跑通之后才提交的**：APK 已产出并实测过（模拟器 Android 14 / API 34）。

### 最快：一条命令

```bash
./run.sh            # 只编译，产出 APK
./run.sh install    # 编译 + 装到已连接的设备 + 启动
```

Windows 下用 `run.bat` / `run.bat install`。脚本会自动找本机的便携工具链（`~/.workbuddy/binaries`），
找不到就用环境变量里的 `JAVA_HOME` / `ANDROID_HOME`。

### 用 Android Studio

1. 下载安装：https://developer.android.com/studio ，勾上 **Android SDK** 和 **Android Virtual Device**
2. `Open` 选**本目录**（不要选 app 子目录）
3. 等 Gradle Sync 转完（首次下 Gradle 8.7 + 依赖约 300 MB）
4. 建模拟器（Device Manager → Pixel 7 → API 34）或插真机（连点版本号 7 次开开发者选项 → 开 USB 调试）
5. 点 ▶

### 纯命令行

```bash
export JAVA_HOME=/path/to/jdk17
export ANDROID_HOME=/path/to/android-sdk
echo "sdk.dir=$ANDROID_HOME" > local.properties
./gradlew :app:assembleDebug
# 产物：app/build/outputs/apk/debug/app-debug.apk
```

需要的 SDK 组件：`platforms;android-34`、`build-tools;34.0.0`、`platform-tools`。
没有 Gradle 也不用手装，`gradle-wrapper.jar` 已经在仓库里。

### 国内网络

工程里已经配好了：

- Gradle 发行版走腾讯镜像（`gradle/wrapper/gradle-wrapper.properties`）
- 依赖走阿里云镜像，找不到的版本自动回落到官方源（`settings.gradle.kts`）

实测官方源 300 KB/s、阿里云 1 MB/s，不动的话首次构建能拖到几十分钟。

### 常见报错

| 现象 | 原因 | 处理 |
|---|---|---|
| `SDK location not found` | 缺 `local.properties` | 跑一次 `run.sh`，或手写一份 |
| `Unsupported class file major version` | JDK 版本不对 | 用 JDK 17（Studio 自带 JBR 21 也行） |
| `Failed to find Build Tools revision 34.0.0` | SDK 组件没下全 | SDK Manager → Show Package Details → 装 Build-Tools 34 |
| 依赖下载卡住 | 网络 | 检查 `settings.gradle.kts` 里的阿里云镜像是否生效 |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | 装过同包名不同签名的包 | `adb uninstall com.gotit.app` 再装 |

## 结构

```
run.sh / run.bat                 一键编译（可带 install）
app/src/main/java/com/gotit/app/
├── GotItApplication.kt          依赖容器
├── MainActivity.kt              edge-to-edge + setContent
├── data/
│   ├── Entities.kt              WorkSession / PauseRecord
│   ├── AppDatabase.kt           Room 库 + DAO
│   ├── AppSettings.kt           DataStore 设置
│   └── WorkRepository.kt        开始/暂停/继续/结算
├── domain/WorkMath.kt           夜班重叠计算、金额结算、格式化
├── ui/
│   ├── MainViewModel.kt         单一 VM，combine 出 AppUiState
│   ├── AppScaffold.kt           4 Tab + 底部导航
│   ├── FinishDialog.kt          下班战报
│   ├── home/HomeScreen.kt       运动健康风首页
│   ├── calendar/CalendarScreen.kt
│   ├── stats/StatsScreen.kt
│   ├── settings/SettingsScreen.kt
│   ├── components/
│   │   ├── RollingAmount.kt     里程表滚动数字（核心）
│   │   ├── RingProgress.kt      渐变发光圆环
│   │   ├── Confetti.kt          粒子撒花
│   │   └── Widgets.kt           卡片/按钮/标签
│   └── theme/Theme.kt           调色板
└── util/Haptics.kt
```

## 几个关键实现

**1. 为什么杀后台不丢数据**

不存「已赚多少」（那需要定时写库，还会漂移），只存 `startAt`、暂停区间、费率。
收入 = 净时长 × 时薪 + 夜班时长 × (夜班时薪 − 时薪)，每次渲染用 `System.currentTimeMillis()` 重算。
所以进程被杀了，重进首次绘制就是正确值，连「补算」都不需要。

**2. 夜班时长怎么算**

夜班窗口允许跨零点（默认 22:00 → 次日 06:00）。`WorkMath.nightOverlap(start, end)` 按本地日期逐天求交集再累加；
暂停区间用同样的函数减掉，只把真正在岗的时间算进津贴。

**3. 滚动数字踩了三个坑（都已修）**

- **进位判断**：只看低位的小数进度、不判断低位是不是 9，会让高位在任意时刻跟着滚，整数位永远「半截卡住」。
  必须 `低位数字 == 9 && 进度 > 0.9` 才允许进位。
- **字形留白**：Compose 的 `Text` 排版高度含 ascent/descent 的额外空白，字形墨迹填不满格子，
  滚动到中间时上下两个数字之间露出黑缝，看起来像碎掉的两片。改用原生 `Paint` 按 `getTextBounds` 量出墨迹高度做格子高度，相邻数字首尾相接。
- **负 letterSpacing**：负数会把 `Text` 的测量宽度压窄，`clipToBounds` 直接切掉字形右半边。间距一律归零。

另外第 4 位小数在 ¥22/时 下每秒变 60 多次，比屏幕刷新还快，做滚动只会长期停在「两个数字叠一起」的乱码状态，所以这一位直接跳变，其余位保留滚动。

**4. 进行中的班次也要进日历和统计**

`repo.sessions` 返回的是全部记录，里面本来就有那条还没结算的 running 记录（各字段都是 0）。
如果直接拼上实时快照，同一条班次会被算两遍：行里显示 ¥0.00，合计里却多算一份。
正确做法是先 `filter { it.isFinished }` 再拼快照。首页圆环标签是「今日收入」，
所以传的是今天全部班次（含已完成）的合计，而「折算时薪」必须用本班收入单独算，否则会算出 ¥66 这种离谱数字。

## 可以继续加的东西

- 桌面小组件（实时金额），需要 `AppWidget` + 手动刷新
- 前台服务常驻通知，让系统更不愿意杀进程
- 手动补录 / 编辑某条记录（现在只支持整条删除）
- 周末 / 节假日倍率、多档津贴时段
- CSV 导出

## 说明

- 改时薪会立刻影响**进行中的这一班**（结束时按当时设置结算）；已结束的历史记录不会被改动。
- 数据全在 `gotit.db`，卸载即清空。
