#!/usr/bin/env bash
#
# Usage: preview.sh [dark]
# Builds every lesson as a web page in target/preview, for checking content and figures on a computer.
# Serve that folder (for example: python3 -m http.server -d target/preview 8123), open sweep.html to
# draw every figure at phone width and list layout problems, or <lesson-id>.html to read one lesson.

set -euo pipefail
cd "$(dirname "$0")/.."
OUT=target/preview
CLASSES=target/preview-classes
JUNIT="$HOME/.m2/repository/junit/junit/4.13.2/junit-4.13.2.jar"
ANDROID="$HOME/.m2/repository/com/google/android/android/30/android-30.jar"
rm -rf "$OUT" "$CLASSES"
mkdir -p "$OUT/reader" "$CLASSES"
javac -nowarn -d "$CLASSES" -cp "$JUNIT:$ANDROID" -sourcepath src/main/java:src/test/java \
  src/test/java/com/blueprint/PagesPreview.java
java -cp "$CLASSES:$JUNIT" com.blueprint.PagesPreview "$OUT" "$@"
cp src/main/assets/reader/* "$OUT/reader/"
cp src/main/res/font/*.ttf "$OUT/reader/"
sed -i.bak 's#file:///android_res/font/##' "$OUT/reader/reader.css" && rm "$OUT/reader/reader.css.bak"
cp tools/sweep.html tools/sheet.html "$OUT/"
echo "Pages in $(pwd)/$OUT"
