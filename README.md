# IAN SysInfo

<p align="center">
  <img src="assets/banner.png" alt="IAN SysInfo banner" width="100%">
</p>

Root system toolkit for Android — dashboard, live monitor, kernel tuning, network diagnostics, video compression, WiFi WPS testing, Play Integrity check, AI image upscaling, DNS changer, script runner, and root module management.

## Screens

- **Dashboard** — Bento grid: system overview, memory (RAM + storage), battery, CPU/GPU, thermal zones. Root auto-detected.
- **Monitor** — Live charts (rolling 60-sample history): CPU/GPU usage + temp, memory, battery, network RX/TX. Refreshes every 2s.
- **Tools** — Kernel tuning, system modding, video compression, image upscaling, network diagnostics, WiFi WPS testing, Play Integrity, DNS changer, script runner, root module management. Root required for write operations.
- **Profile** — App info, version, in-app update checker (GitHub releases), contributors.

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
- **Image Upscale** — Upscale images locally (bilinear resize + color/saturation/contrast boost) or via any compatible AI upscaling API (custom URL + key), output to `/sdcard/IAN-TOOLBOX/upscale/`.
- **KSU WebUI** — Launch KernelSU WebUI for module management.
- **System Modding** — DPI changer, build.prop editor, settings DB viewer.
- **App Management** — Debloater, disable/enable/restore system apps.
- **FPS Overlay** — Real-time FPS counter with CPU/GPU/temp/RAM/network stats. Draggable, configurable appearance.

### Root Management
- **Module Manager** — List, enable, disable, remove KernelSU modules. Reboot required after changes.
- **Backup/Restore** — Full app backup (APK + data) and restore to `/sdcard/IAN-TOOLBOX/backup/`.

### Network & Security
- **Network Checker** — DNS resolution, IPv4/IPv6 connectivity, HTTPS handshake, public IP + GeoIP, DNS provider latency (8 providers).
- **WiFi WPS Tester** — Scan networks, test WPS PINs (Pixie Dust, default PIN, brute force, custom PIN). PIN database from 3wifi-wpspin (3333 PINs). Requires WiFi disabled during test.
- **WiFi Password Viewer** — View saved WiFi passwords via root.
- **Play Integrity** — Google Play Integrity API attestation, DEVICE verdict check, MEETS_INTEGRITY verdict, JTI extraction and verification.
- **DNS Changer** — Quick DNS switching (Cloudflare, Google, Quad9, OpenDNS, AdGuard, NextDNS, custom). Root required for programmatic changes.

### Utilities
- **Script Runner** — Execute shell scripts with root. Save/load scripts, view output history.

## IAN-TOOLBOX

Output directory structure created on device at `/sdcard/IAN-TOOLBOX/`:

```
IAN-TOOLBOX/
├── kernel-flasher/   # Kernel flash logs and backups
├── compression/      # Compressed video/image output
├── upscale/          # Upscaled image output
└── backup/           # App backups (APK + data)
```
