#!/usr/bin/env bash
# Derleme oncesi surum ve bagimlilik kontrolu.
# Kullanim:  bash scripts/check-versions.sh          (agi kullanir; her bagimlilik gercekten var mi bakar)
#            bash scripts/check-versions.sh --dry    (agsiz; yalnizca kontrol edilecek adresleri yazar)
set -u
cd "$(dirname "$0")/.."
DRY=0; [ "${1:-}" = "--dry" ] && DRY=1

prop() { grep -E "^$1=" gradle.properties | head -1 | cut -d= -f2- | sed 's/[[:space:]]*#.*$//'; }
MC=$(prop minecraft_version); LOADER=$(prop loader_version); YARN=$(prop yarn_mappings)
API=$(prop fabric_api_version); LOOM=$(prop loom_version); GRADLE=$(prop gradle_version)
enc() { printf '%s' "$1" | sed 's/+/%2B/g'; }

fail=0
check() { # ad, url
  if [ "$DRY" = 1 ]; then echo "[dry] $1 -> $2"; return; fi
  if curl -fsSL --retry 2 -o /dev/null "$2"; then echo "OK    $1"; else echo "HATA  $1  ($2)"; fail=1; fi
}

echo "Minecraft $MC | Loader $LOADER | Yarn $YARN | Fabric API $API | Loom $LOOM | Gradle $GRADLE | Java 21"

# Java
if [ "$DRY" = 0 ] && command -v java >/dev/null; then
  JV=$(java -version 2>&1 | head -1 | sed -E 's/.*"([0-9]+).*/\1/')
  if [ "${JV:-0}" -ge 21 ]; then echo "OK    Java $JV (>= 21)"; else echo "HATA  Java $JV; Minecraft $MC icin Java 21+ gerekir"; fail=1; fi
fi

M=https://maven.fabricmc.net
check "Fabric Loader $LOADER"   "$M/net/fabricmc/fabric-loader/$LOADER/fabric-loader-$LOADER.pom"
check "Yarn $YARN"              "$M/net/fabricmc/yarn/$(enc "$YARN")/yarn-$(enc "$YARN").pom"
check "Fabric API $API"         "$M/net/fabricmc/fabric-api/fabric-api/$(enc "$API")/fabric-api-$(enc "$API").pom"
check "Loom (remap) $LOOM"      "$M/net/fabricmc/fabric-loom-remap/net.fabricmc.fabric-loom-remap.gradle.plugin/$LOOM/maven-metadata.xml"
check "Gradle $GRADLE"          "https://services.gradle.org/distributions/gradle-$GRADLE-bin.zip"

# Minecraft surumu Mojang'in surum listesinde var mi
if [ "$DRY" = 1 ]; then
  echo "[dry] Minecraft $MC -> https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"
else
  if curl -fsSL https://piston-meta.mojang.com/mc/game/version_manifest_v2.json | grep -q "\"id\": *\"$MC\""; then
    echo "OK    Minecraft $MC"; else echo "HATA  Minecraft $MC Mojang listesinde yok"; fail=1; fi
fi

# Dosyalar arasi tutarlilik
grep -q "gradle-$GRADLE-bin.zip" gradle/wrapper/gradle-wrapper.properties && echo "OK    wrapper Gradle $GRADLE" || { echo "HATA  gradle-wrapper.properties Gradle $GRADLE ile uyumsuz"; fail=1; }
grep -q "gradle-version: $GRADLE" .github/workflows/build.yml && echo "OK    CI Gradle $GRADLE" || { echo "HATA  build.yml Gradle $GRADLE ile uyumsuz"; fail=1; }
grep -q "java-version: 21" .github/workflows/build.yml && echo "OK    CI Java 21" || { echo "HATA  build.yml Java 21 degil"; fail=1; }
grep -q "options.release = 21" build.gradle && echo "OK    derleme hedefi Java 21" || { echo "HATA  build.gradle Java 21 degil"; fail=1; }

[ "$fail" = 0 ] && echo "Tum kontroller GECTI" || { echo "Kontrol BASARISIZ"; exit 1; }
