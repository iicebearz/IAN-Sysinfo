#!/system/bin/sh
# Restore /system/build.prop from backup
# Usage: sh restore.sh /sdcard/path/backup.prop

SRC="${1:-/sdcard/IAN/BuildProp/backup.prop}"

if [ ! -f "$SRC" ]; then
    echo "Error: backup not found at $SRC"
    exit 1
fi

# Safety backup before restore
cp /system/build.prop /system/build.prop.pre-restore 2>/dev/null

# Restore
cp "$SRC" /system/build.prop
chmod 644 /system/build.prop

echo "Restored from: $SRC"
