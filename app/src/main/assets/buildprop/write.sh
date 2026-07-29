#!/system/bin/sh
# Write build.prop from stdin or temp file
# Usage: cat file | sh write.sh
# Or: sh write.sh /path/to/file

if [ -n "$1" ] && [ -f "$1" ]; then
    INPUT="$1"
else
    INPUT="/data/local/tmp/buildprop_new.tmp"
    if [ ! -s "$INPUT" ]; then
        echo "Error: no input"
        exit 1
    fi
fi

# Safety: backup
cp /system/build.prop /system/build.prop.bak 2>/dev/null

# Write
cp "$INPUT" /system/build.prop
chmod 644 /system/build.prop

# Cleanup temp if we used it
[ "$INPUT" = "/data/local/tmp/buildprop_new.tmp" ] && rm -f "$INPUT"

echo "OK"
