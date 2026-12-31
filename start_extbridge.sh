#!/system/bin/sh
# ExtBridge daemon bootstrap script (safe under both shell uid=2000 and root uid=0)

if [ "$(id -u 2>/dev/null)" = "0" ]; then
    SCRIPT_REAL=$(realpath "$0" 2>/dev/null || echo "$0")
    case "$SCRIPT_REAL" in
        *\'*|"")
            echo "ERR_UNSAFE_SCRIPT_PATH: refusing unsafe script path under root" >&2
            exit 20
            ;;
    esac
    if [ ! -f "$SCRIPT_REAL" ] || [ -L "$SCRIPT_REAL" ]; then
        echo "ERR_INVALID_SCRIPT: script path must be a regular file" >&2
        exit 20
    fi
    exec su 2000 -c "/system/bin/sh '$SCRIPT_REAL'" 2>/dev/null \
        || exec su shell -c "/system/bin/sh '$SCRIPT_REAL'" 2>/dev/null \
        || exec su 2000 /system/bin/sh "$SCRIPT_REAL"
    echo "ERR_DROP_ROOT: failed to switch from root to shell uid 2000 before touching /data/local/tmp" >&2
    exit 20
fi

is_daemon_alive() {
    pgrep -f '^app_process.*com[.]extbridge[.]daemon[.]SkyBridgeDaemon( |$)' >/dev/null 2>&1 || pgrep -f '^/system/bin/app_process.*com[.]extbridge[.]daemon[.]SkyBridgeDaemon( |$)' >/dev/null 2>&1
}

kill_old_daemon() {
    if is_daemon_alive; then
        (pkill -f '^app_process.*com[.]extbridge[.]daemon[.]SkyBridgeDaemon( |$)' 2>/dev/null || true)
        (pkill -f '^/system/bin/app_process.*com[.]extbridge[.]daemon[.]SkyBridgeDaemon( |$)' 2>/dev/null || true)
        sleep 1.0
        (pkill -f -l KILL '^app_process.*com[.]extbridge[.]daemon[.]SkyBridgeDaemon( |$)' 2>/dev/null || true)
        (pkill -f -l KILL '^/system/bin/app_process.*com[.]extbridge[.]daemon[.]SkyBridgeDaemon( |$)' 2>/dev/null || true)
    fi
}

APK_PATH=$(pm path com.extbridge.helper.sky0458 2>/dev/null | sed -n 's/^package://p' | tr -d '\r' | head -n1)

if [ -n "$APK_PATH" ]; then
    TMP_JAR=$(mktemp /data/local/tmp/extbridge_sky0458.XXXXXX 2>/dev/null)
    if [ -z "$TMP_JAR" ] || [ -L "$TMP_JAR" ]; then
        rm -f "$TMP_JAR" 2>/dev/null
        echo "ERR_STAGE_JAR: failed to create exclusive temp file in /data/local/tmp" >&2
        exit 21
    fi

    if ! unzip -p "$APK_PATH" assets/extbridge.jar > "$TMP_JAR" 2>/dev/null \
        || [ ! -s "$TMP_JAR" ] \
        || [ -L "$TMP_JAR" ] \
        || [ "$(dd if="$TMP_JAR" bs=1 count=2 2>/dev/null)" != "PK" ]; then
        rm -f "$TMP_JAR" 2>/dev/null
        echo "ERR_STAGE_JAR: failed to extract valid assets/extbridge.jar from $APK_PATH" >&2
        exit 21
    fi

    if [ -n "$EXTBRIDGE_JAR_SHA256" ]; then
        ACTUAL_SHA=$(sha256sum "$TMP_JAR" 2>/dev/null | cut -d' ' -f1)
        if [ "$ACTUAL_SHA" != "$EXTBRIDGE_JAR_SHA256" ]; then
            rm -f "$TMP_JAR" 2>/dev/null
            echo "ERR_JAR_HASH: expected $EXTBRIDGE_JAR_SHA256, got $ACTUAL_SHA" >&2
            exit 25
        fi
    fi

    chmod 644 "$TMP_JAR" || { rm -f "$TMP_JAR" 2>/dev/null; exit 21; }

    if ! timeout 6 env CLASSPATH="$TMP_JAR" app_process /data/local/tmp com.extbridge.daemon.SkyBridgeDaemon --verify-helper >/dev/null 2>&1; then
        rm -f "$TMP_JAR" 2>/dev/null
        echo "ERR_UNTRUSTED_APK: extracted daemon rejected com.extbridge.helper.sky0458 signing certificate" >&2
        exit 24
    fi

    (timeout 8 env CLASSPATH="$TMP_JAR" /system/bin/app_process /data/local/tmp com.extbridge.daemon.SkyBridgeDaemon --stop >/dev/null 2>&1 || true)
    kill_old_daemon

    rm -f /data/local/tmp/extbridge_sky0458.jar 2>/dev/null
    if ! mv -f "$TMP_JAR" /data/local/tmp/extbridge_sky0458.jar \
        || [ -L /data/local/tmp/extbridge_sky0458.jar ] \
        || [ ! -s /data/local/tmp/extbridge_sky0458.jar ]; then
        rm -f "$TMP_JAR" 2>/dev/null
        echo "ERR_SWAP_JAR: failed to replace /data/local/tmp/extbridge_sky0458.jar" >&2
        exit 22
    fi

    appops set com.extbridge.helper.sky0458 SYSTEM_ALERT_WINDOW allow 2>/dev/null
    appops set com.extbridge.helper.sky0458 POST_NOTIFICATION allow 2>/dev/null
    appops set com.extbridge.helper.sky0458 RUN_ANY_IN_BACKGROUND allow 2>/dev/null
    appops set com.extbridge.helper.sky0458 10021 allow 2>/dev/null
    appops set com.extbridge.helper.sky0458 ACCESS_RESTRICTED_SETTINGS allow 2>/dev/null
    pm grant com.extbridge.helper.sky0458 android.permission.POST_NOTIFICATIONS 2>/dev/null
    dumpsys deviceidle whitelist +com.extbridge.helper.sky0458 >/dev/null 2>&1
else
    echo "ERR_NO_HELPER: install the separately signed Sky0458 helper; no daemon swap performed" >&2
    exit 23
fi

LOG_DST=/dev/null
rm -f /data/local/tmp/extbridge_sky0458.log 2>/dev/null
if (umask 022; set -C; : > /data/local/tmp/extbridge_sky0458.log) 2>/dev/null && [ -f /data/local/tmp/extbridge_sky0458.log ] && [ ! -L /data/local/tmp/extbridge_sky0458.log ]; then
    chown -h 2000:2000 /data/local/tmp/extbridge_sky0458.log 2>/dev/null
    LOG_DST=/data/local/tmp/extbridge_sky0458.log
fi
chown -h 2000:2000 /data/local/tmp/extbridge_sky0458.jar /data/local/tmp/extbridge_sky0458.conf /data/local/tmp/extbridge_sky0458_apps.conf /data/local/tmp/extbridge_sky0458_healed_v2 2>/dev/null

export CLASSPATH=/data/local/tmp/extbridge_sky0458.jar
CUR_CTX=$(id -Z 2>/dev/null || echo "")
case "$CUR_CTX" in
    *:shell:*)
        (setsid /system/bin/app_process /data/local/tmp com.extbridge.daemon.SkyBridgeDaemon </dev/null >>"$LOG_DST" 2>&1 &)
        sleep 0.5
        ;;
    *)
        (setsid runcon u:r:shell:s0 /system/bin/app_process /data/local/tmp com.extbridge.daemon.SkyBridgeDaemon </dev/null >>"$LOG_DST" 2>&1 &)
        sleep 0.5
        if ! is_daemon_alive; then
            (setsid /system/bin/app_process /data/local/tmp com.extbridge.daemon.SkyBridgeDaemon </dev/null >>"$LOG_DST" 2>&1 &)
            sleep 0.5
        fi
        ;;
esac
if ! is_daemon_alive; then
    nohup app_process /data/local/tmp com.extbridge.daemon.SkyBridgeDaemon >>"$LOG_DST" 2>&1 </dev/null &
fi
sleep 1.0
[ "$LOG_DST" != "/dev/null" ] && cat "$LOG_DST"
