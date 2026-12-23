#!/system/bin/sh
# Why1Time module boot service. Runs as root once at late_start, starts the
# helper as UID 1000 and exits. Root is never used again; the helper refuses
# to run with any UID other than 1000.
MODDIR=${0%/*}
JAR="$MODDIR/helper/why1time-helper.jar"
LOG="$MODDIR/helper.log"

if [ ! -f "$JAR" ]; then
  exit 0
fi

: > "$LOG" 2>/dev/null
chown 1000:1000 "$LOG" 2>/dev/null
chmod 0640 "$LOG" 2>/dev/null

# KernelSU and APatch su accept the target UID as the first positional argument.
su 1000 sh -c "CLASSPATH='$JAR' exec app_process /system/bin com.piboh.why1time.helper.Main serve >> '$LOG' 2>&1" &
