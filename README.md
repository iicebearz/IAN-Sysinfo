# IAN SysInfo

Root system toolkit for Android — dashboard, live monitor, kernel tuning, network diagnostics, video compression, WiFi WPS testing, Play Integrity check, and AI image upscaling.

**Stack:** Kotlin · Jetpack Compose · Material3 · libsu · Media3 · OkHttp

**Min SDK 29 · Target 34 · compileSdk 36 · Version 2 Build 2**

## Screens

- **Dashboard** — Bento grid: system overview, memory (RAM + storage), battery, CPU/GPU, thermal zones. Root auto-detected.
- **Monitor** — Live charts (rolling 60-sample history): CPU/GPU usage + temp, memory, battery, network RX/TX. Refreshes every 2s.
- **Tools** — Kernel tuning, system modding, video compression, image upscaling, network diagnostics, WiFi WPS testing, Play Integrity. Root required for write operations.
- **Profile** — App info, version, contributors.

## Tools

### Performance & Kernel Control
- **Android Enhancer** — CPU/GPU/IO kernel tuning profiles (Powersaver / Balanced / Performance / Gaming).
- **Memory Management** — ZRAM resize, compression algorithm, swappiness, dirty ratio.
- **Flush RAM** — Drop page caches (safe/aggressive/extreme).
- **DND Control** — Toggle DND, view schedules, per-app config.

### Advanced System Utilities
- **Kernel Flasher** — Flash kernel image, backup/restore boot partition to `/sdcard/IAN-TOOLBOX/kernel-flasher/`.
- **Dex2oat Compiler** — Compile all/system apps with speed-profile mode.
- **Video Compressor** — Native video & image compression. Video: Media3 Transformer, H.264/H.265/AV1 codec, quality presets, resolution scaling, FPS reduction, audio removal. Image: quality presets (Low/Medium/High), max resolution (720p/1080p/1440p), EXIF rotation handling. Runs as foreground service with progress notifications.
- **Image Upscale** — ONNX-based super-resolution upscaling (2x/4x), Real-ESRGAN compatible models, output to `/sdcard/IAN-TOOLBOX/upscale/`.
- **KSU WebUI** — Launch KernelSU WebUI for module management.
- **System Modding** — DPI changer, build.prop editor, settings DB viewer.
- **App Management** — Debloater, disable/enable/restore system apps.
- **FPS Overlay** — Real-time FPS counter with CPU/GPU/temp/RAM stats. Game auto-detection.

### Network & Security
- **Network Checker** — DNS resolution, IPv4/IPv6 connectivity, HTTPS handshake, public IP + GeoIP, DNS provider latency (8 providers).
- **WiFi WPS Tester** — Scan networks, test WPS PINs (Pixie Dust, default PIN, brute force, custom PIN). PIN database from 3wifi-wpspin (3333 PINs). Requires WiFi disabled during test.
- **Play Integrity** — Google Play Integrity API attestation, DEVICE verdict check, MEETS_INTEGRITY verdict, JTI extraction and verification.

## IAN-TOOLBOX

Output directory structure created on device at `/sdcard/IAN-TOOLBOX/`:

```
IAN-TOOLBOX/
├── kernel-flasher/   # Kernel flash logs and backups
├── compression/      # Compressed video/image output
└── upscale/          # Upscaled image output
```

## Dashboard Cards

| Card | Content |
|------|---------|
| Overview | Device, model, Android, kernel, uptime, deep sleep, root status, custom icon |
| Memory | RAM + internal storage donut charts, expandable SD card |
| Storage | Internal + SD capacity and usage |
| Battery | Level, status, health, temp, voltage, current, charge type |
| CPU | Cores, arch, governor, max freq, usage bars |
| GPU | Model, freq, load, temp |
| Thermal | CPU/GPU/battery temp summary, expandable sysfs zone list |

## Monitor Tabs

| Tab | Metrics |
|-----|---------|
| CPU | Usage %, temperature, cluster/core frequency |
| GPU | Load, temperature, model, frequency |
| Memory | Usage %, chart, storage summary |
| Battery | Level chart, status, temp, voltage |
| Network | RX/TX rate history (KB/s) |

## Root

- Auto-detects via libsu on launch
- Dashboard shows root status
- Write tools use `RootUtil.exec()` / `RootUtil.writeSysfs()`
- Non-root: basic info from `/proc` and `/sys` still works

## Dependencies

| Library | Version |
|---------|---------|
| Compose BOM | 2024.10.01 |
| Material3 | — |
| Navigation Compose | 2.8.5 |
| Activity Compose | 1.9.3 |
| Core KTX | 1.13.1 |
| Lifecycle Runtime KTX | 2.8.7 |
| Material Icons Extended | — |
| libsu | 6.0.0 |
| WpsConnectionLibrary | v2.0.0 |
| Media3 Transformer | 1.5.0 |
| Media3 Effect | 1.5.0 |
| Media3 Common | 1.5.0 |
| ExifInterface | 1.3.7 |
| Play Integrity API | 1.4.0 |
| Gson | 2.11.0 |
| OkHttp | 4.12.0 |
| Kotlin Coroutines Play Services | 1.8.1 |
| Coil Compose | 2.7.0 |

## Permissions

| Permission | Purpose |
|------------|---------|
| `ACCESS_WIFI_STATE`, `CHANGE_WIFI_STATE` | WiFi scanning for WPS tester |
| `ACCESS_NETWORK_STATE` | Network connectivity check |
| `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION` | WiFi scan results (Android requirement) |
| `PACKAGE_USAGE_STATS` | Extended stats (optional) |
| `ACCESS_NOTIFICATION_POLICY` | DND control |
| `SYSTEM_ALERT_WINDOW` | FPS overlay |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC` | Compression and FPS overlay services |
| `INTERNET` | Network checker, Play Integrity, upscaling |

## Adding a Tool

1. Create `NewToolNameTool.kt` in `util/tools/`
2. Define `fun newToolNameTool(deps: ToolDeps): ToolDef`
3. For full-screen pages: define `@Composable fun NewToolNamePage(visible, onBack)`
4. Add to section in `ToolRegistry.kt`
5. Add routing in `ToolsScreen.kt`

## Project Structure

```
IAN/app/src/main/java/com/ian/sysinfo/
├── MainActivity.kt
├── ui/
│   ├── MainScreen.kt
│   ├── SharedComponents.kt
│   ├── Theme.kt
│   └── screens/
│       ├── DashboardScreen.kt
│       ├── MonitorScreen.kt
│       ├── ToolsScreen.kt
│       └── ProfileScreen.kt
└── util/
    ├── RootUtil.kt
    ├── SystemInfo.kt
    ├── SystemStatsReader.kt
    ├── GameDetector.kt
    ├── dashboard/          (OverviewCard, MemoryCard, etc.)
    ├── monitor/            (CpuMonitorCard, GpuMonitorCard, etc.)
    ├── components/         (MonitorLineChart)
    └── tools/
        ├── ToolModels.kt
        ├── ToolRegistry.kt
        ├── IanToolbox.kt
        ├── AndroidEnhancerTool.kt
        ├── MemoryManagementTool.kt
        ├── FlushRamTool.kt
        ├── DndControlTool.kt
        ├── KernelFlasherTool.kt
        ├── Dex2oatTool.kt
        ├── CompressorTool.kt
        ├── CompressorPage.kt
        ├── UpscaleTool.kt
        ├── PlayIntegrityTool.kt
        ├── KsuWebUiTool.kt
        ├── SystemModdingTool.kt
        ├── AppManagementTool.kt
        ├── FPSOverlayTool.kt
        ├── NetworkCheckerTool.kt
        ├── WifiWpsTool.kt
        ├── compressor/     (VideoCompressor, CompressorState, CompressionService)
        ├── fpsoverlay/     (FPSOverlayService, View, Settings)
        ├── upscale/        (UpscaleProcessor, UpscalePage)
        ├── playintegrity/  (PlayIntegrityApi, Models, Page)
        └── wifi/           (WpsPinGenerator)
```

## Build

```bash
./gradlew assembleDebug     # Debug build
./gradlew assembleRelease   # Release build (requires signing key)
```
