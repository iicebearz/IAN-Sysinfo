#!/system/bin/sh
# Backup /system/build.prop to specified path
# Usage: sh backup.sh /sdcard/path/backup.prop

DEST="${1:-/sdcard/IAN/BuildProp/backup.prop}"

mkdir -p "$(dirname "$DEST")"
cp /system/build.prop "$DEST"
chmod 644 "$DEST"

echo "Backup: $DEST"
