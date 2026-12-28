#!/usr/bin/env bash
# Uji logika inti/ tanpa Android SDK dan tanpa Maven, memakai kompiler Kotlin bawaan Gradle.
# Jalankan dari akar repositori: bash tools/uji_lokal.sh
# Sebagian saja: bash tools/uji_lokal.sh PasukanTest TempurTest.bangunanRuntuh
set -euo pipefail
LIB="${GRADLE_LIB:-/opt/gradle/lib}"
CP="$(ls "$LIB"/*.jar | tr '\n' ':')"
STD="$(ls "$LIB"/kotlin-stdlib-[0-9]*.jar | head -1)"
KELUAR="$(mktemp -d)"
trap 'rm -rf "$KELUAR"' EXIT
java -cp "$CP" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-stdlib -no-reflect -nowarn -Xallow-kotlin-package \
  -classpath "$STD" -d "$KELUAR" inti/src/main/kotlin inti/src/test/kotlin tools/uji_lokal
java -cp "$KELUAR:$STD" JalankanKt "$KELUAR" "$@"
