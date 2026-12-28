#!/usr/bin/env bash
# Starts a client with the control port of tools/dev/remote on a virtual display. Usage: [VIEWER=jei|emi|rei] client.sh fabric|forge [display] [port]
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
version:3465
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
jdk=$(ls -d ~/.gradle/jdks/*17*/bin | head -1)
cache=~/.gradle/caches/modules-2/files-2.1
mkdir -p build/remote
if [ -n "$(find tools/dev/remote -newer build/remote/agent.jar 2>/dev/null || echo new)" ]; then
    "$jdk/javac" -nowarn -d build/remote/classes -cp "forge/build/moddev/artifacts/forge-$(sed -n 's/^minecraft_version=//p' gradle.properties)-$(sed -n 's/^forge_version=//p' gradle.properties)-merged.jar:$(find $cache/com.mojang $cache/com.google.code.gson $cache/org.lwjgl $cache/org.joml $cache/it.unimi.dsi $cache/com.google.guava -name '*.jar' ! -name '*sources*' | tr '\n' ':')" tools/dev/remote/*.java
    printf 'Premain-Class: Agent\nCan-Redefine-Classes: true\n' > build/remote/manifest
    "$jdk/jar" cfm build/remote/agent.jar build/remote/manifest -C build/remote/classes .
fi
export DISPLAY="$display" LIBGL_ALWAYS_SOFTWARE=1 ALSOFT_DRIVERS=null
exec ./gradlew --console=plain ":$loader:runClient" -Premote="${3:-25599}" -Pviewer="${VIEWER:-jei}"
