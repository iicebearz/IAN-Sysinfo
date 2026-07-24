# IAN SysInfo

All-in-one Android system utility & performance toolkit.

**Stack:** Kotlin 2.0.21 · Jetpack Compose · Material3 · libsu

**Min SDK:** 29 · **Target:** 34 · **Version:** 1.0.0

## Screens

- **Dashboard** — bento-style overview: system, memory (RAM + storage donut charts), battery, thermal zones, CPU/GPU, root status
- **Tools** — performance & kernel control, advanced system utilities, DND control. Each tool opens a BottomPopup with action options and live shell output. Flush RAM includes Safe/Aggressive/Extreme mode picker.
- **Profile** — app info, version, build

## Features

### Dashboard
- System info: device, model, Android version, kernel, uptime, deep sleep
- Root status indicator (auto-detect on launch)
- Memory: RAM & storage usage with animated donut charts (reads `/proc/meminfo`, `StatFs`)
- Battery: level, health, technology, temperature, voltage (reads `power_supply` uevent)
- Thermal: all sysfs thermal zones (`/sys/class/thermal/thermal_zone*`) + battery temp, sorted by hottest, expandable list
- CPU: cores, architecture, governor, max frequency
- GPU: model, frequency, usage (reads kgsl / Mali / proc paths)
- Chipset detection: `/proc/cpuinfo` SoC vendor (Qualcomm Snapdragon, MediaTek, Exynos, Kirin, Google Tensor)

### Tools (decomposed — each tool in its own file under `ui/screens/tools/`)
- **CPU/GPU Tuning** — governor control, frequency limits, boost profiles
- **Memory Management** — LMK settings, ZRAM config, swap management
- **Flush RAM** — Safe (`flush`), Aggressive (`flush2`), Extreme (`flush3`)
- **Battery & Doze** — wakelock blocker, deep sleep, idle drain monitoring
- **DND Control** — toggle DND, view schedules, check DND status, per-app config redirect
- **Kernel Flasher** — flash kernel, backup/restore boot partition
- **Dex2oat Compiler** — compile all/system apps, speed-profile mode
- **KsuWebUI** — launch KernelSU WebUI, manage modules
- **System Modding** — build.prop editor, settings editor, DPI changer
- **App Management** — debloater, activity launcher, app info
- **Real-time Monitor** — FPS counter, CPU monitor, network traffic

### UI
- Shimmer skeleton — per-screen layouts (card shapes, donut placeholders, avatar)
- BottomPopup (ModalBottomSheet) on every tool for contextual actions
- Live shell output display in tool popups
- Animations — pulse battery %, animated donut sweep, nav bar icon spring bounce, slide+fade tab transitions
- 3-tab floating nav pill — Dashboard, Tools, Profile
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
- All tools use `RootUtil.exec()` / `RootUtil.execOrNull()` for shell commands
- FlushRAM uses `su -c flush/flush2/flush3` binary commands from util
- Non-root fallback: basic info from `/proc` and `/sys` still works without root

## Adding a New Tool

1. Create `NewToolNameTool.kt` in `ui/screens/tools/`
2. Define `fun newToolNameTool(deps: ToolDeps): ToolDef`
3. Add `newToolNameTool(deps)` to the relevant section in `ToolRegistry.kt`

That's it — `ToolsScreen.kt` doesn't need to change.

## Notes

- Reads `/proc`, `/sys` directly for basic info (no root required)
- Root required for: tool execution, flush RAM, kernel flashing, system modding
- No network access or internet permission declared
- All shell commands run via libsu with automatic root handling

### Fixed bugs (v1.0.0)
- Uptime now uses `SystemClock.elapsedRealtime()` (was `System.nanoTime()` — arbitrary base, overflow risk)
- CPU max frequency scans all cores (was only reading cpu0)
- RAM usage uses `MemAvailable` (was `total - free - cached` — missing buffers/slab)
- GPU frequency uses `maxOf` (was `.lastOrNull()` — assumes ascending order)
- Removed `BATTERY_STATS` permission (signature/privileged only, never granted)

## Project tree

```
IAN/
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/ian/sysinfo/
│       │   ├── MainActivity.kt
│       │   ├── ui/
│       │   │   ├── MainScreen.kt
│       │   │   ├── SharedComponents.kt
│       │   │   ├── Theme.kt
│       │   │   └── screens/
│       │   │       ├── DashboardScreen.kt
│       │   │       ├── PlaceholderScreen.kt
│       │   │       ├── ProfileScreen.kt
│       │   │       ├── ToolsScreen.kt
│       │   │       └── tools/
│       │   │           ├── ToolModels.kt
│       │   │           ├── ToolRegistry.kt
│       │   │           ├── CpuGpuTuningTool.kt
│       │   │           ├── MemoryManagementTool.kt
│       │   │           ├── FlushRamTool.kt
│       │   │           ├── BatteryDozeTool.kt
│       │   │           ├── DndControlTool.kt
│       │   │           ├── KernelFlasherTool.kt
│       │   │           ├── Dex2oatTool.kt
│       │   │           ├── KsuWebUiTool.kt
│       │   │           ├── SystemModdingTool.kt
│       │   │           ├── AppManagementTool.kt
│       │   │           └── RealtimeMonitorTool.kt
│       │   └── util/
│       │       ├── RootUtil.kt
│       │       ├── SystemInfo.kt
│       │       └── flush-ram/
│       │           ├── flush
│       │           ├── flush2
│       │           └── flush3
│       └── res/
│           ├── drawable/
│           ├── font/
│           │   ├── ubuntu_bold.ttf
│           │   ├── ubuntu_font.xml
│           │   ├── ubuntu_medium.ttf
│           │   └── ubuntu_regular.ttf
│           ├── mipmap-hdpi/
│           ├── mipmap-mdpi/
│           ├── mipmap-xhdpi/
│           ├── mipmap-xxhdpi/
│           ├── mipmap-xxxhdpi/
│           └── values/
│               ├── strings.xml
│               └── themes.xml
├── build.gradle.kts
├── gradle/
│   └── wrapper/
│       ├── gradle-wrapper.jar
│       └── gradle-wrapper.properties
├── gradle.properties
├── gradlew
├── gradlew.bat
├── local.properties
├── README.md
└── settings.gradle.kts
```
