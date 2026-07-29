# IAN SysInfo

All-in-one Android system utility & performance toolkit.

**Stack:** Kotlin 2.0.21 · Jetpack Compose · Material3 · libsu

**Min SDK:** 29 · **Target:** 34 · **Version:** 1.0.0

## Screens

- **Dashboard** — bento-style overview: system, expandable memory (RAM + Internal + SD Card), battery, thermal (CPU/GPU/Battery top row), CPU/GPU, root status
- **Monitor** — live CPU/GPU monitor: per-cluster freq, usage %, temps, FPS, refresh rate, device specs
- **Tools** — performance & kernel control, advanced system utilities. Interactive popups with live sysfs read/write, governor/frequency selection, ZRAM controls, charging toggles.
- **Profile** — app info, version, build

## Features

### Dashboard
- System info: device, model, Android version, kernel, uptime, deep sleep
- Root status indicator (auto-detect on launch)
- Memory: RAM + Internal Storage donut charts with expandable SD Card section (reads `/proc/meminfo`, `StatFs`)
- Battery: level, status, health, tech, temp, voltage, plugged type, current (BatteryManager API — no root, sysfs fallback for current)
- Thermal: CPU/GPU/Battery temperature summary row, expandable list of all sysfs zones
- CPU: cores, architecture, governor, max frequency
- GPU: model, frequency, usage, temperature (reads kgsl / Mali / proc paths + thermal zones)
- Chipset detection: `/proc/cpuinfo` SoC vendor (Qualcomm Snapdragon, MediaTek, Exynos, Kirin, Google Tensor)

### Tools (Interactive)

- **Android Enhancer** — kernel tuning profiles: Powersaver, Auto, Balanced, Performance, Gaming. BottomSheet UI with skip toggles. Detects [Encore](https://github.com/Rem01Gaming/encore) Magisk module — Gaming mode auto-uses Encore's SoC-aware performance script. Falls back to bundled [Android Enhancer](https://github.com/iamlooper/Android-Enhancer) shell script.
- **Memory Management** — ZRAM resize (swapoff → reset → mkswap → swapon), compression algorithm selector, swappiness slider, dirty ratio display.
- **Flush RAM** — Safe (`flush`), Aggressive (`flush2`), Extreme (`flush3`)
- **DND Control** — toggle DND, view schedules, check DND status, per-app config redirect (system API, no root)
- **Kernel Flasher** — flash kernel, backup/restore boot partition to `IAN/Kernel/Backup/` with `backup.log`
- **Dex2oat Compiler** — compile all/system apps, speed-profile mode
- **KsuWebUI** — launch KernelSU WebUI, manage modules
- **System Modding** — DPI changer with apply/reset, build.prop editor (read/write/edit/delete/backup/restore), settings DB viewer
- **App Management** — debloater, activity launcher, app info

### Monitor (TabRow: CPU / GPU / Memory / Battery / Network)
- **Line charts** — rolling 60-sample history with grid, fill, and critical threshold (80°C)
- **CPU** — usage %, temperature, per-cluster or per-core freq view toggle, governor
- **GPU** — load %, temperature, frequency, model
- **Memory** — RAM usage history, storage summary
- **Battery** — level history, status, temp, voltage
- **Network** — RX/TX rate history (KB/s)
- All data refreshes every 2s via `LaunchedEffect` + `Dispatchers.IO`
- Custom `Canvas` line chart component in `ui/components/MonitorLineChart.kt`

### UI
- Shimmer skeleton — per-screen layouts (card shapes, donut placeholders, avatar)
- BottomPopup (ModalBottomSheet) on every tool for contextual actions
- Interactive pickers — governor, frequency, ZRAM size, compression algorithm, thermal profile
- Live shell output display in tool popups
- Animations — pulse battery %, animated donut sweep, nav bar icon spring bounce, slide+fade tab transitions
- 4-tab floating nav pill — Dashboard, Monitor, Tools, Profile
- Dark theme — Ubuntu font, green accent (`#2ED573`)

## Dependencies

- Jetpack Compose BOM 2024.10.01
- Material3
- Navigation Compose 2.8.5
- Activity Compose 1.9.3
- Core KTX 1.13.1
- Lifecycle Runtime KTX 2.8.7
- Material Icons Extended
- libsu 6.0.0 (root shell access)

## Permissions

- `PACKAGE_USAGE_STATS` — optional, for extended stats (user must enable via Settings → Usage Access)
- `ACCESS_NOTIFICATION_POLICY` — for DND control (user must grant via Settings → Sound → DND)

## Root Support

- Auto-detects root on app launch via libsu
- Root status displayed on Dashboard
- **Interactive tools** write to sysfs via `RootUtil.writeSysfs()` / `RootUtil.exec()` for real-time kernel tuning
- Non-root fallback: basic info from `/proc` and `/sys` still works without root; interactive controls require root

## Adding a New Tool

1. Create `NewToolNameTool.kt` in `ui/screens/tools/` (or `util/` for tool+logic bundles)
2. Define `fun newToolNameTool(deps: ToolDeps): ToolDef`
3. Define a `@Composable fun NewToolNamePopup(...)` for interactive controls
4. Add `newToolNameTool(deps)` to the relevant section in `ToolRegistry.kt`
5. Add a `SOME_TITLE -> NewToolNamePopup(...)` branch in `ToolsScreen.kt`

## Notes

- Reads `/proc`, `/sys` directly for basic info (no root required)
- Root required for: tool execution, sysfs writes, flush RAM, kernel flashing, system modding
- No network access or internet permission declared
- All shell commands run via libsu with automatic root handling

## Project tree

```
IAN/
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── assets/
│       │   ├── enhancer/
│       │   │   └── apply.sh
│       │   └── buildprop/
│       │       ├── read.sh
│       │       ├── write.sh
│       │       ├── backup.sh
│       │       └── restore.sh
│       ├── java/com/ian/sysinfo/
│       │   ├── MainActivity.kt
│       │   ├── ui/
│       │   │   ├── MainScreen.kt
│       │   │   ├── SharedComponents.kt
│       │   │   ├── Theme.kt
│       │   │   └── screens/
│       │   │       ├── DashboardScreen.kt
│       │   │       ├── MonitorScreen.kt
│       │   │       ├── ProfileScreen.kt
│       │   │       ├── ToolsScreen.kt
│       │   │       ├── dashboard/
│       │   │       │   ├── DashboardModels.kt
│       │   │       │   ├── DashboardComponents.kt
│       │   │       │   ├── DashboardRegistry.kt
│       │   │       │   ├── OverviewSection.kt
│       │   │       │   ├── MemorySection.kt
│       │   │       │   ├── BatterySection.kt
│       │   │       │   ├── ThermalSection.kt
│       │   │       │   └── CpuGpuSection.kt
│       │   │       └── tools/
│       │   │           ├── ToolModels.kt
│       │   │           ├── ToolRegistry.kt
│       │   │           ├── AndroidEnhancerTool.kt
│       │   │           ├── MemoryManagementTool.kt
│       │   │           ├── FlushRamTool.kt
│       │   │           ├── DndControlTool.kt
│       │   │           ├── KernelFlasherTool.kt
│       │   │           ├── Dex2oatTool.kt
│       │   │           ├── KsuWebUiTool.kt
│       │   │           ├── SystemModdingTool.kt
│       │   │           └── AppManagementTool.kt
│       │   └── util/
│       │       ├── RootUtil.kt
│       │       ├── SystemInfo.kt
│       │       ├── BuildPropRunner.kt
│       │       ├── enhancer/
│       │       │   └── EnhancerRunner.kt
│       │       └── flush-ram/
│       └── res/
│           ├── drawable/
│           ├── font/
│           │   ├── ubuntu_bold.ttf
│           │   ├── ubuntu_font.xml
│           │   ├── ubuntu_medium.ttf
│           │   └── ubuntu_regular.ttf
│           ├── mipmap-*/ (launcher icons)
│           └── values/
│               ├── strings.xml
│               └── themes.xml
├── build.gradle.kts
├── gradle/
├── gradle.properties
├── gradlew
├── README.md
└── settings.gradle.kts
```
