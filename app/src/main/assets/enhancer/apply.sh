#!/system/bin/sh
# Android Enhancer — kernel tuning profiles
# Usage: sh apply.sh <intensity>
# Intensity: 0.0 (powersaver) to 1.0 (gaming)
# Forked from github.com/iamlooper/Android-Enhancer

I="${1:-0.35}"

# ── CPU ──────────────────────────────────────────────────────────────
hispeed_load=$(awk "BEGIN{printf \"%d\", (1.0-(0.1+${I}*0.3))*100}")
up_rate=$(awk "BEGIN{printf \"%d\", 80000/8*4*(1.0-${I})}")
dn_factor=$(awk "BEGIN{
  if(${I}<0.1) print 8;
  else if(${I}<0.5) print 4;
  else if(${I}<0.8) print 2;
  else print 6
}")
dn_rate=$(awk "BEGIN{printf \"%d\", 80000/8*${dn_factor}}")
freq_ratio=$(awk "BEGIN{printf \"%.4f\", 0.70+${I}*0.30}")
boost_val=$(awk "BEGIN{print (${I}<0.1)?0:1}")
use_perf=$(awk "BEGIN{print (${I}>0.9)?1:0}")
iowait=$(awk "BEGIN{print (${I}<0.1)?0:1}")

[ "$SKIP_CPU" = "1" ] || {
for g in /sys/devices/system/cpu/cpu*/cpufreq; do
    [ -f "$g/scaling_available_governors" ] || continue
    av=$(cat "$g/scaling_available_governors")
    gov=""
    if [ "$use_perf" = "1" ] && echo "$av" | grep -q performance; then
        gov=performance
    elif echo "$av" | grep -q schedutil; then
        gov=schedutil
    elif echo "$av" | grep -q interactive; then
        gov=interactive
    elif echo "$av" | grep -q ondemand; then
        gov=ondemand
    fi
    [ -z "$gov" ] && continue
    echo "$gov" > "$g/scaling_governor"
    if [ "$gov" = "schedutil" ]; then
        echo "$up_rate" > "$g/schedutil/up_rate_limit_us"
        echo "$dn_rate" > "$g/schedutil/down_rate_limit_us"
        echo 1 > "$g/schedutil/pl"
        echo "$hispeed_load" > "$g/schedutil/hispeed_load"
        echo "$iowait" > "$g/schedutil/iowait_boost_enable"
        max=$(cat "$g/cpuinfo_max_freq")
        echo "$max" > "$g/schedutil/hispeed_freq"
    fi
    max=$(cat "$g/cpuinfo_max_freq")
    cap=$(awk "BEGIN{printf \"%d\", ${max}*${freq_ratio}}")
    echo "$cap" > "$g/scaling_max_freq"
done
echo "$boost_val" > /sys/devices/system/cpu/cpufreq/boost
for b in /sys/devices/system/cpu/cpu*/cpufreq/boost; do echo "$boost_val" > "$b" 2>/dev/null; done
}

# ── CPU Boost ────────────────────────────────────────────────────────
[ "$SKIP_CPU" = "1" ] || {
boost_dur=$(awk "BEGIN{printf \"%d\", 60+${I}*140}")
stune=$(awk "BEGIN{printf \"%d\", ${I}*50}")

if [ -d /sys/module/cpu_boost/parameters ]; then
    echo "$boost_dur" > /sys/module/cpu_boost/parameters/input_boost_ms
    echo 1 > /sys/module/cpu_boost/parameters/input_boost_enabled
    echo 0 > /sys/module/cpu_boost/parameters/sched_boost_on_input
    echo 500 > /sys/module/cpu_boost/parameters/powerkey_input_boost_ms
    echo "$stune" > /sys/module/cpu_boost/parameters/dynamic_stune_boost
    echo 700 > /sys/module/cpu_boost/parameters/dynamic_stune_boost_ms
fi
if [ -d /sys/module/cpu_input_boost/parameters ]; then
    echo "$boost_dur" > /sys/module/cpu_input_boost/parameters/input_boost_duration
fi
}

# ── GPU ──────────────────────────────────────────────────────────────
[ "$SKIP_GPU" = "1" ] || {
gpu_hs=$(awk "BEGIN{
  if(${I}>0.9) print 70;
  else if(${I}>0.5) print 80;
  else if(${I}>0.2) print 90;
  else print 99
}")
gpu_thr=$(awk "BEGIN{print (${I}<0.2)?1:0}")
gpu_dvfs=$(awk "BEGIN{print (${I}>0.9)?0:1}")
gpu_pol=$(awk "BEGIN{print (${I}<0.2)?\"coarse_demand\":\"always_on\"}")
gpu_gov=$(awk "BEGIN{print (${I}>0.9)?\"performance\":\"simple_ondemand\"}")

if [ -d /sys/class/kgsl/kgsl-3d0 ]; then
    av=$(cat /sys/class/kgsl/kgsl-3d0/devfreq/available_governors 2>/dev/null)
    if echo "$av" | grep -q "$gpu_gov"; then echo "$gpu_gov" > /sys/class/kgsl/kgsl-3d0/devfreq/governor; fi
    echo "$gpu_thr" > /sys/class/kgsl/kgsl-3d0/throttling
    echo 0 > /sys/class/kgsl/kgsl-3d0/thermal_pwrlevel
    echo "$gpu_hs" > /sys/class/kgsl/kgsl-3d0/highspeed_load
    maxf=$(cat /sys/class/kgsl/kgsl-3d0/devfreq/max_freq 2>/dev/null)
    [ -n "$maxf" ] && echo "$maxf" > /sys/class/kgsl/kgsl-3d0/highspeed_clock
    echo "$gpu_dvfs" > /sys/class/kgsl/kgsl-3d0/dvfs
    echo "$gpu_pol" > /sys/class/kgsl/kgsl-3d0/power_policy
fi

# GPU freq floor
for pair in \
    "/sys/class/kgsl/kgsl-3d0/devfreq/max_freq /sys/class/kgsl/kgsl-3d0/devfreq/min_freq" \
    "/sys/class/devfreq/mali0/max_freq /sys/class/devfreq/mali0/min_freq" \
    "/sys/kernel/gpu/gpu_max_clock /sys/kernel/gpu/gpu_min_clock"; do
    set -- $pair; mxp=$1; mnp=$2
    if [ -f "$mxp" ] && [ -f "$mnp" ]; then
        mx=$(cat "$mxp")
        floor=$(awk "BEGIN{v=0.15+${I}*0.65; printf \"%d\", ${mx}*v}")
        [ "$floor" -gt 100000 ] 2>/dev/null && echo "$floor" > "$mnp"
    fi
done
}

# ── Memory ───────────────────────────────────────────────────────────
[ "$SKIP_VM" = "1" ] || {
swappiness=$(awk "BEGIN{v=100*(0.50-${I}*0.25); if(v<5)v=5; if(v>200)v=200; printf \"%d\", v}")
dirty_bg=$(awk "BEGIN{v=15+5*(1.0-2.0*${I}); if(v<3)v=3; if(v>30)v=30; printf \"%d\", v}")
dirty_ratio=$(awk "BEGIN{v=${dirty_bg}*3; if(v<10)v=10; if(v>50)v=50; printf \"%d\", v}")
vfs_pressure=$(awk "BEGIN{v=100*(1.0+${I}*0.5); if(v<50)v=50; if(v>200)v=200; printf \"%d\", v}")
dirty_expire=$(awk "BEGIN{printf \"%d\", 1000+${I}*5000}")

echo 3 > /proc/sys/vm/drop_caches
echo "$dirty_bg" > /proc/sys/vm/dirty_background_ratio
echo "$dirty_ratio" > /proc/sys/vm/dirty_ratio
echo "$vfs_pressure" > /proc/sys/vm/vfs_cache_pressure
echo "$swappiness" > /proc/sys/vm/swappiness
echo "$dirty_expire" > /proc/sys/vm/dirty_expire_centisecs
echo 3000 > /proc/sys/vm/dirty_writeback_centisecs
echo 0 > /proc/sys/vm/page-cluster
echo 10 > /proc/sys/vm/stat_interval
echo 1 > /proc/sys/vm/overcommit_memory
echo 100 > /proc/sys/vm/overcommit_ratio
echo 0 > /proc/sys/vm/laptop_mode
echo 0 > /proc/sys/vm/oom_dump_tasks
totalram=$(free | awk '/Mem:/{print $2}')
minfree=$(awk "BEGIN{v=${totalram}/128; if(v<8192)v=8192; if(v>262144)v=262144; printf \"%d\", v}")
echo "$minfree" > /proc/sys/vm/min_free_kbytes
wsf=$(awk "BEGIN{v=360*1024/(${totalram}/1024); if(v<10)v=10; if(v>500)v=500; printf \"%d\", v}")
echo "$wsf" > /proc/sys/vm/watermark_scale_factor

# ── LMK ──────────────────────────────────────────────────────────────
[ -f /sys/module/lowmemorykiller/parameters/oom_reaper ] && echo 1 > /sys/module/lowmemorykiller/parameters/oom_reaper
[ -f /sys/module/lowmemorykiller/parameters/lmk_fast_run ] && echo 0 > /sys/module/lowmemorykiller/parameters/lmk_fast_run
[ -f /sys/module/lowmemorykiller/parameters/enable_adaptive_lmk ] && echo 0 > /sys/module/lowmemorykiller/parameters/enable_adaptive_lmk
}

# ── I/O ──────────────────────────────────────────────────────────────
readahead=$(awk "BEGIN{
  if(${I}<0.1) print 64;
  else if(${I}<0.5) print 96;
  else if(${I}<0.8) print 32;
  else print 256
}")
nr_req=$(awk "BEGIN{v=32*(4.0-${I}*3.0); if(v<16)v=16; printf \"%d\", v}")
rq_aff=$(awk "BEGIN{if(${I}>0.5) print 2; else if(${I}>0.2) print 1; else print 0}")
nomerge=$(awk "BEGIN{print (${I}>0.7)?2:0}")
lat=$(awk "BEGIN{print (${I}<0.1)?0:1}")

for q in /sys/block/*/queue; do
    [ -d "$q" ] || continue
    av=$(cat "$q/scheduler" 2>/dev/null)
    for s in mq-deadline deadline bfq cfq noop none; do
        if echo "$av" | grep -q "$s"; then echo "$s" > "$q/scheduler"; break; fi
    done
    echo 0 > "$q/add_random"
    echo 0 > "$q/iostats"
    echo 0 > "$q/rotational"
    echo "$readahead" > "$q/read_ahead_kb"
    echo "$nomerge" > "$q/nomerges"
    echo "$rq_aff" > "$q/rq_affinity"
    echo "$nr_req" > "$q/nr_requests"
    if [ -d "$q/iosched" ]; then
        echo 0 > "$q/iosched/slice_idle"
        echo 1 > "$q/iosched/group_idle"
        echo 16 > "$q/iosched/quantum"
        echo 1 > "$q/iosched/back_seek_penalty"
        echo "$lat" > "$q/iosched/low_latency"
    fi
done

# ZRAM: no readahead
for z in /sys/block/zram*/queue; do
    [ -d "$z" ] && echo 0 > "$z/read_ahead_kb"
done

# ── Network ──────────────────────────────────────────────────────────
netipv4=/proc/sys/net/ipv4
netcore=/proc/sys/net/core
avail_cc=$(cat "$netipv4/tcp_available_congestion_control" 2>/dev/null)
cc=cubic
for c in bbr2 bbr westwood cubic; do
    echo "$avail_cc" | grep -q "$c" && cc=$c && break
done
echo "$cc" > "$netipv4/tcp_congestion_control"
echo 0 > "$netipv4/ip_no_pmtu_disc"
echo 1 > "$netipv4/tcp_ecn"
echo 0 > "$netipv4/tcp_timestamps"
echo 1 > "$netipv4/route/flush" 2>/dev/null
echo 1 > "$netipv4/tcp_rfc1337"
echo 1 > "$netipv4/tcp_tw_reuse"
echo 1 > "$netipv4/tcp_sack"
echo 1 > "$netipv4/tcp_fack"
echo 3 > "$netipv4/tcp_fastopen"
echo 1 > "$netipv4/tcp_no_metrics_save"
echo 0 > "$netipv4/tcp_syncookies"
echo 1 > "$netipv4/tcp_window_scaling"
echo 10 > "$netipv4/tcp_keepalive_probes"
echo 30 > "$netipv4/tcp_keepalive_intvl"
echo 30 > "$netipv4/tcp_fin_timeout"
echo 1 > "$netipv4/tcp_mtu_probing"
echo 0 > "$netipv4/tcp_slow_start_after_idle"
totalram=$(free | awk '/Mem:/{print $2}')
rmem=$(awk "BEGIN{v=${totalram}/500; if(v<262144)v=262144; if(v>16777216)v=16777216; printf \"%d\", v}")
echo 327680 > "$netcore/rmem_default"
echo "$rmem" > "$netcore/rmem_max"
echo 327680 > "$netcore/wmem_default"
echo "$rmem" > "$netcore/wmem_max"
echo 20480 > "$netcore/optmem_max"
ncpu=$(nproc)
backlog=$((ncpu * 2500))
echo "$backlog" > "$netcore/netdev_max_backlog"
echo "2097152 4194304 8388608" > "$netipv4/tcp_rmem"
echo "262144 524288 8388608" > "$netipv4/tcp_wmem"

# ── Power ────────────────────────────────────────────────────────────
core_ctl_en=$(awk "BEGIN{print (${I}>0.5)?0:1}")
core_ctl_dis=$(awk "BEGIN{print (${I}>0.5)?1:0}")
hotplug=$(awk "BEGIN{print (${I}>0.5)?0:1}")
pewq=$(awk "BEGIN{print (${I}>0.5)?\"N\":\"Y\"}")
sleep_dis=$(awk "BEGIN{print (${I}>0.5)?\"Y\":\"N\"}")

for c in /sys/devices/system/cpu/cpu*/online; do echo 1 > "$c" 2>/dev/null; done
for c in /sys/devices/system/cpu/cpu*/core_ctl; do
    [ -d "$c" ] || continue
    echo "$core_ctl_en" > "$c/enable"
    echo "$core_ctl_dis" > "$c/disable"
done
for p in /sys/power/cpuhotplug/enable /sys/power/cpuhotplug/enabled; do
    [ -f "$p" ] && echo "$hotplug" > "$p"
done
[ -f /sys/module/workqueue/parameters/power_efficient ] && echo "$pewq" > /sys/module/workqueue/parameters/power_efficient
if [ -d /sys/module/lpm_levels ]; then
    echo 0 > /sys/module/lpm_levels/parameters/lpm_prediction 2>/dev/null
    echo 0 > /sys/module/lpm_levels/parameters/lpm_ipi_prediction 2>/dev/null
    echo 2 > /sys/module/lpm_levels/parameters/bias_hyst 2>/dev/null
    echo "$sleep_dis" > /sys/module/lpm_levels/parameters/sleep_disabled 2>/dev/null
fi
hyst=$(awk "BEGIN{print (${I}<0.1)?2000000:1000000}")
echo "$hyst" > /proc/sys/kernel/sched_busy_hyst_ns 2>/dev/null
echo "$hyst" > /proc/sys/walt/sched_busy_hyst_ns 2>/dev/null
bat_saver=$(awk "BEGIN{print (${I}<0.1)?\"Y\":\"N\"}")
[ -f /sys/module/battery_saver/parameters/enabled ] && echo "$bat_saver" > /sys/module/battery_saver/parameters/enabled

# ── Thermal ──────────────────────────────────────────────────────────
for p in /sys/class/thermal/*/policy; do
    [ -f "$p" ] && echo step_wise > "$p"
done

# ── Filesystem ───────────────────────────────────────────────────────
[ -f /proc/sys/fs/dir-notify-enable ] && echo 0 > /proc/sys/fs/dir-notify-enable
echo 15 > /proc/sys/fs/lease-break-time
echo 1 > /proc/sys/fs/leases-enable
[ -f /sys/kernel/dyn_fsync/Dyn_fsync_active ] && echo 1 > /sys/kernel/dyn_fsync/Dyn_fsync_active
[ -f /sys/module/mmc_core/parameters/use_spi_crc ] && echo N > /sys/module/mmc_core/parameters/use_spi_crc

# ── Debug ────────────────────────────────────────────────────────────
for p in /sys/kernel/debug/tracing/tracing_on /sys/kernel/tracing/tracing_on; do
    [ -f "$p" ] && echo 0 > "$p"
done
[ -f /sys/module/lowmemorykiller/parameters/debug_level ] && echo 0 > /sys/module/lowmemorykiller/parameters/debug_level
[ -f /sys/module/alarm_dev/parameters/debug_mask ] && echo 0 > /sys/module/alarm_dev/parameters/debug_mask
[ -f /sys/module/binder/parameters/debug_mask ] && echo 0 > /sys/module/binder/parameters/debug_mask
[ -f /sys/module/kernel/parameters/debug ] && echo 0 > /sys/module/kernel/parameters/debug
[ -f /sys/module/printk/parameters/console_suspend ] && echo 0 > /sys/module/printk/parameters/console_suspend
[ -f /sys/module/msm_poweroff/parameters/download_mode ] && echo 0 > /sys/module/msm_poweroff/parameters/download_mode
[ -f /sys/module/subsystem_restart/parameters/enable_ramdumps ] && echo 0 > /sys/module/subsystem_restart/parameters/enable_ramdumps
[ -f /sys/module/edac_core/parameters/edac_mc_log_ce ] && echo 0 > /sys/module/edac_core/parameters/edac_mc_log_ce
[ -f /sys/module/edac_core/parameters/edac_mc_log_ue ] && echo 0 > /sys/module/edac_core/parameters/edac_mc_log_ue
[ -f /sys/module/spurious/parameters/noirqdebug ] && echo 1 > /sys/module/spurious/parameters/noirqdebug

# ── Kernel params ────────────────────────────────────────────────────
[ -f /sys/kernel/rcu_expedited ] && echo 1 > /sys/kernel/rcu_expedited
[ -f /sys/kernel/rcu_normal ] && echo 0 > /sys/kernel/rcu_normal
[ -f /proc/sys/dev/tty/ldisc_autoload ] && echo 0 > /proc/sys/dev/tty/ldisc_autoload

echo "Done: intensity=$I"
