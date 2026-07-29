# Dashboard Redesign — IAN SysInfo

## Summary

Replace the current dashboard with a premium glassmorphism Bento Grid layout. UI restyle only — no architecture changes (no ViewModel/Hilt/StateFlow refactor).

## Scope

### In
- New theme colors (glassmorphism, green accent #39D353, bg #0B0F16)
- New bento grid layout with 7 card types
- New reusable composables
- Animated circular progress, progress bars, number counters
- Scale-on-click, fade transitions

### Out
- Bottom navigation changes (keep current icon-only style)
- ViewModel/Hilt/StateFlow refactor
- Monitor, Tools, Profile screen changes

## Theme

| Token | Value |
|-------|-------|
| Accent | `#39D353` |
| Background | `#0B0F16` |
| Card Background | `#161B22` |
| Surface | `#1D232D` |
| Text Primary | `#FFFFFF` |
| Text Secondary | `#9AA4AF` |
| Card Radius | 24dp |
| Gap | 16dp |
| Inner Padding | 18dp |
| Outer Padding | 20dp |

## Cards

1. **Overview** (Large) — Android version, API, device, codename, uptime, deep sleep, root status. Large device icon. Clickable.
2. **Memory** (Medium) — Two circular progress indicators (RAM + Internal). Bottom segmented indicator.
3. **Storage** (Small) — Storage icon, horizontal progress bar, used/total, percentage.
4. **Battery** (Large) — Large circular progress, status/health right side, bottom grid (temp/voltage/plugged/current).
5. **CPU** (Large) — CPU icon, name, arch, freq, core usage, mini graph, 4 core mini cards.
6. **GPU** (Medium) — GPU icon, name, usage, clock speed, renderer.
7. **Thermal** (Wide) — Three mini cards (CPU/GPU/Battery temp) with thermometer icons.

## Bento Grid

```
┌─────────────────────┐
│     Overview        │  Full
├──────────┬──────────┤
│  Memory  │ Storage  │  Half + Half
├──────────┴──────────┤
│      Battery        │  Full
├──────────┬──────────┤
│   CPU    │   GPU    │  Half + Half
├──────────┴──────────┤
│      Thermal        │  Full
└─────────────────────┘
```

## Reusable Components

- `DashboardCard()` — glassmorphism card wrapper
- `CircularUsage()` — animated circular progress
- `UsageBar()` — animated horizontal progress
- `InfoRow()` — label + value row
- `MiniGraph()` — small sparkline graph
- `StatItem()` — icon + value stat
- `SectionTitle()` — card section header

## Files to Modify

1. `ui/Theme.kt` — new color scheme
2. `ui/SharedComponents.kt` — remove old shimmer/dashboard components
3. `ui/screens/dashboard/DashboardComponents.kt` — new reusable composables
4. `ui/screens/dashboard/DashboardModels.kt` — update SectionSpan if needed
5. `ui/screens/dashboard/DashboardScreen.kt` — new bento layout
6. `ui/screens/dashboard/DashboardRegistry.kt` — new section definitions

## Files to Delete

- `ui/screens/dashboard/OverviewSection.kt`
- `ui/screens/dashboard/MemorySection.kt`
- `ui/screens/dashboard/BatterySection.kt`
- `ui/screens/dashboard/ThermalSection.kt`
- `ui/screens/dashboard/CpuGpuSection.kt`

## Files to Create

- `ui/screens/dashboard/OverviewCard.kt`
- `ui/screens/dashboard/MemoryCard.kt`
- `ui/screens/dashboard/StorageCard.kt`
- `ui/screens/dashboard/BatteryCard.kt`
- `ui/screens/dashboard/CpuCard.kt`
- `ui/screens/dashboard/GpuCard.kt`
- `ui/screens/dashboard/ThermalCard.kt`

## Animations

- Animated circular progress (tween 900ms, FastOutSlowIn)
- Animated progress bars
- Animated number counter
- Smooth card elevation on press
- Scale animation on click (0.97f → 1f)
- Fade transitions between sections
