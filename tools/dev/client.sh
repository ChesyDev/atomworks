#!/usr/bin/env bash
# Starts a client with the MCTest control API on a virtual display. Usage: [VIEWER=jei|emi|rei] client.sh fabric|neoforge [display] [port]
set -euo pipefail
cd "$(dirname "$0")/../.."
loader=$1
display=${2:-:99}
if ! pgrep -f "Xvfb $display" >/dev/null; then
    rm -f "/tmp/.X${display#:}-lock" "/tmp/.X11-unix/X${display#:}"
    (Xvfb "$display" -screen 0 1600x900x24 +extension GLX +render -noreset >"/tmp/atomworks-xvfb${display#:}.log" 2>&1 &)
    sleep 2
fi
mkdir -p "$loader/runs/client"
if [ ! -f "$loader/runs/client/options.txt" ]; then
    cat > "$loader/runs/client/options.txt" <<'O'
version:3955
onboardAccessibility:false
skipMultiplayerWarning:true
tutorialStep:none
joinedFirstServer:true
renderDistance:6
simulationDistance:6
maxFps:60
graphicsMode:1
guiScale:3
enableVsync:false
pauseOnLostFocus:false
fov:0.0
O
fi
export DISPLAY="$display" LIBGL_ALWAYS_SOFTWARE=1 ALSOFT_DRIVERS=null MCTEST_PORT="${3:-25599}"
export JAVA_TOOL_OPTIONS="${JAVA_TOOL_OPTIONS:-} -Dmctest.port=${3:-25599}"
exec ./gradlew --console=plain ":$loader:runClient" -Pmctest -Pviewer="${VIEWER:-jei}"
