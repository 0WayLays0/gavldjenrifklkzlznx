#!/bin/bash
# Render lab benchmark: how long each scene's model takes to build a frame (microseconds), and how many vertices.
#   tools/renderlab/bench.sh <scene,scene,...|all> [ages, default 10,40,75] [iterations, default 400]
set -e
HERE=$(cd "$(dirname "$0")" && pwd)
ROOT=$(cd "$HERE/../.." && pwd)
CACHE=$HOME/.cache/renderlab
JOML=$CACHE/joml.jar
mkdir -p "$CACHE"
if ! unzip -tq "$JOML" >/dev/null 2>&1; then
    curl -sSL -o "$JOML" https://repo1.maven.org/maven2/org/joml/joml/1.10.5/joml-1.10.5.jar
fi
SRC=$ROOT/src/main/java/com/waylays/arcanes/client/render
BUILD=$CACHE/bench
rm -rf "$BUILD" && mkdir -p "$BUILD"
FILES=$(find "$HERE/stubs" "$HERE/lab" -name '*.java'; echo "$SRC/RenderHelper.java"; echo "$ROOT/src/main/java/com/waylays/arcanes/spells/fire/HeatColors.java"; find "$SRC/water" "$SRC/fire" "$SRC/ritual" "$SRC/wind" "$SRC/boss" "$SRC/sand" "$SRC/lotus" "$SRC/gem" "$SRC/aurora" "$SRC/clockwork" "$SRC/pollution" -name "*.java" 2>/dev/null || true)
javac -nowarn -d "$BUILD" -cp "$JOML" $FILES
SCENES=$1
if [ "$SCENES" = all ]; then
    SCENES=$(grep -oE 'case "[a-z0-9_]+"' "$HERE/lab/renderlab/Scenes.java" | sed 's/case //;s/"//g' | paste -sd, -)
fi
java -cp "$BUILD:$JOML" renderlab.Bench "$SCENES" "${2:-10,40,75}" "${3:-400}"
