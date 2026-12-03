#!/data/user/0/com.agy/files/usr/bin/bash
set -eo pipefail

WORKSPACE_DIR="/data/user/0/com.agy/files/Siska"
cd "$WORKSPACE_DIR"

# Flags
FORCE_BUILD=0
INSTALL_REQ=0
for arg in "$@"; do
  case "$arg" in
    clean)
      echo "=== Cleaning build artifacts ==="
      rm -rf build BOOTV.apk BOOTV.apk.idsig
      echo "Clean complete."
      exit 0
      ;;
    --force|-f)
      FORCE_BUILD=1
      ;;
    install)
      INSTALL_REQ=1
      ;;
  esac
done

START_TIME=$(date +%s%N 2>/dev/null || date +%s)

export ANDROID_JAR="/data/user/0/com.agy/files/usr/share/android-sdk/platforms/android-34/android.jar"
export PATH="/data/user/0/com.agy/files/usr/lib/jvm/java-17-openjdk/bin:/data/user/0/com.agy/files/usr/bin:$PATH"
export LD_LIBRARY_PATH="/data/user/0/com.agy/files/usr/lib:$LD_LIBRARY_PATH"
export JAVA_TOOL_OPTIONS="-XX:+TieredCompilation -XX:TieredStopAtLevel=1 -Xshare:auto -Xms64m -Xmx768m"

CACHE_DIR="build/cache"
mkdir -p build/compiled_res build/gen build/obj build/apk build/predex "$CACHE_DIR"

if [ "$FORCE_BUILD" -eq 1 ]; then
  echo "=== Force rebuild requested: invalidating caches ==="
  rm -rf "$CACHE_DIR"/* build/unaligned.apk build/aligned.apk BOOTV.apk
fi

# Dynamic classpath
CP="$ANDROID_JAR"
HAS_LIBS=0
if [ -d "libs" ] && ls libs/*.jar >/dev/null 2>&1; then
  HAS_LIBS=1
  for jar in libs/*.jar; do
    [ -f "$jar" ] && CP="$CP:$jar"
  done
fi

# Track states for cascade skipping
RES_CHANGED=0
RES_LINKED=0
JAVA_COMPILED=0
DEX_UPDATED=0

# -------------------------------------------------------------
# 1. AAPT2 COMPILE
# -------------------------------------------------------------
RES_SUM_FILE="$CACHE_DIR/res.sum"
CUR_RES_SUM=$(find res AndroidManifest.xml -type f -exec stat -c "%n %Y %s" {} + 2>/dev/null | sha256sum | awk '{print $1}')
PREV_RES_SUM=$(cat "$RES_SUM_FILE" 2>/dev/null || true)

if [ "$CUR_RES_SUM" != "$PREV_RES_SUM" ] || [ ! -f build/resources.zip ]; then
  echo "=== [1/5] Compiling resources with aapt2 ==="
  aapt2 compile --dir res -o build/resources.zip
  echo "$CUR_RES_SUM" > "$RES_SUM_FILE"
  RES_CHANGED=1
else
  echo "=== [1/5] Resources cached (up-to-date) ==="
fi

# -------------------------------------------------------------
# 2. AAPT2 LINK
# -------------------------------------------------------------
if [ "$RES_CHANGED" -eq 1 ] || [ ! -f build/unaligned.apk ] || [ ! -f build/gen/tv/bootv/app/R.java ]; then
  echo "=== [2/5] Linking resources with aapt2 link ==="
  aapt2 link build/resources.zip \
    -I "$ANDROID_JAR" \
    --manifest AndroidManifest.xml \
    --java build/gen \
    --custom-package tv.bootv.app \
    -o build/unaligned.apk \
    --auto-add-overlay \
    --no-version-vectors
  RES_LINKED=1
else
  echo "=== [2/5] Resource linking cached (up-to-date) ==="
fi

# -------------------------------------------------------------
# 3. JAVAC COMPILATION
# -------------------------------------------------------------
JAVA_SUM_FILE="$CACHE_DIR/java.sum"
CUR_JAVA_SUM=$(find src build/gen -type f -name "*.java" -exec sha256sum {} + 2>/dev/null | sha256sum | awk '{print $1}')
PREV_JAVA_SUM=$(cat "$JAVA_SUM_FILE" 2>/dev/null || true)
OBJ_COUNT=$(find build/obj -type f -name "*.class" 2>/dev/null | wc -l)

if [ "$CUR_JAVA_SUM" != "$PREV_JAVA_SUM" ] || [ "$OBJ_COUNT" -eq 0 ]; then
  echo "=== [3/5] Compiling Java code (accelerated) ==="
  JAVA_FILES=$(find build/gen src -name "*.java")
  javac -J-XX:+TieredCompilation -J-XX:TieredStopAtLevel=1 -J-Xshare:auto \
    -source 8 -target 8 -proc:none \
    -bootclasspath "$ANDROID_JAR" \
    -cp "$CP" \
    -d build/obj \
    $JAVA_FILES
  echo "$CUR_JAVA_SUM" > "$JAVA_SUM_FILE"
  JAVA_COMPILED=1
else
  echo "=== [3/5] Java bytecode cached (up-to-date) ==="
fi

# -------------------------------------------------------------
# 4. DEXING WITH D8
# -------------------------------------------------------------
# Pre-dex third-party JARs only when they change
if [ "$HAS_LIBS" -eq 1 ]; then
  LIBS_SUM_FILE="$CACHE_DIR/libs.sum"
  CUR_LIBS_SUM=$(sha256sum libs/*.jar 2>/dev/null || true)
  PREV_LIBS_SUM=$(cat "$LIBS_SUM_FILE" 2>/dev/null || true)

  if [ "$CUR_LIBS_SUM" != "$PREV_LIBS_SUM" ] || [ ! -f "build/predex/classes.dex" ]; then
    echo "  -> Pre-dexing third-party libraries (cached) ..."
    rm -rf build/predex/*
    d8 --min-api 21 --release --thread-count 8 --lib "$ANDROID_JAR" \
      --output build/predex libs/*.jar
    echo "$CUR_LIBS_SUM" > "$LIBS_SUM_FILE"
    DEX_UPDATED=1
  fi
fi

if [ "$JAVA_COMPILED" -eq 1 ] || [ ! -f build/apk/classes.dex ]; then
  echo "=== [4/5] Dexing bytecode with d8 ==="
  rm -f build/apk/*.dex
  d8 --min-api 21 --release --thread-count 8 --lib "$ANDROID_JAR" \
    --output build/apk \
    $(find build/obj -name "*.class")

  # Merge library dex as multidex (classes2.dex, classes3.dex, etc.)
  if [ -d "build/predex" ]; then
    DEX_INDEX=2
    for predex in build/predex/*.dex; do
      if [ -f "$predex" ]; then
        cp -f "$predex" "build/apk/classes${DEX_INDEX}.dex"
        DEX_INDEX=$((DEX_INDEX + 1))
      fi
    done
  fi
  DEX_UPDATED=1
else
  echo "=== [4/5] Dex bytecode cached (up-to-date) ==="
fi

# -------------------------------------------------------------
# 5. PACKAGING, ALIGNING & SIGNING
# -------------------------------------------------------------
APK_UPDATED=0
if [ "$RES_LINKED" -eq 1 ] || [ "$DEX_UPDATED" -eq 1 ] || [ ! -f BOOTV.apk ]; then
  echo "=== [5/5] Aligning and signing APK ==="
  (cd build/apk && zip -1 -u -q ../unaligned.apk classes*.dex)
  zipalign -f -p 4 build/unaligned.apk build/aligned.apk

  if [ ! -f debug.keystore ]; then
    keytool -genkey -v -keystore debug.keystore \
      -alias bootv -keyalg RSA -keysize 2048 -validity 10000 \
      -storepass android -keypass android \
      -dname "CN=BOOTV, OU=App, O=BOOTLOOP, L=City, S=State, C=US"
  fi

  apksigner sign --ks debug.keystore \
    --ks-key-alias siska \
    --ks-pass pass:android \
    --key-pass pass:android \
    --out BOOTV.apk \
    build/aligned.apk
  APK_UPDATED=1
else
  echo "=== [5/5] Signed APK cached (up-to-date) ==="
fi

# -------------------------------------------------------------
# DEPLOYMENT TO /storage/emulated/0/Download
# -------------------------------------------------------------
DOWNLOAD_DIR="/storage/emulated/0/Download"
IS_BETA=0
if grep -qi "beta" AndroidManifest.xml; then
  IS_BETA=1
fi

if [ "$APK_UPDATED" -eq 1 ]; then
  if [ "$IS_BETA" -eq 1 ]; then
    cp -f BOOTV.apk BOOTV_beta.apk
  fi
  if [ -d "$DOWNLOAD_DIR" ]; then
    cp -f BOOTV.apk "$DOWNLOAD_DIR/BOOTV.apk" 2>/dev/null || true
    echo "=== Deployed to: $DOWNLOAD_DIR/BOOTV.apk ==="
    if [ "$IS_BETA" -eq 1 ]; then
      cp -f BOOTV.apk "$DOWNLOAD_DIR/BOOTV_beta.apk" 2>/dev/null || true
      echo "=== Deployed to: $DOWNLOAD_DIR/BOOTV_beta.apk ==="
    fi
  fi
else
  # APK is cached; only copy if destination missing
  if [ -d "$DOWNLOAD_DIR" ]; then
    if [ ! -f "$DOWNLOAD_DIR/BOOTV.apk" ]; then
      cp -f BOOTV.apk "$DOWNLOAD_DIR/BOOTV.apk" 2>/dev/null || true
      echo "=== Deployed to: $DOWNLOAD_DIR/BOOTV.apk ==="
    fi
    if [ "$IS_BETA" -eq 1 ] && [ ! -f "$DOWNLOAD_DIR/BOOTV_beta.apk" ]; then
      cp -f BOOTV.apk "$DOWNLOAD_DIR/BOOTV_beta.apk" 2>/dev/null || true
      echo "=== Deployed to: $DOWNLOAD_DIR/BOOTV_beta.apk ==="
    fi
  fi
fi

# Optional: Instant install & launch via Shizuku
if [ "$INSTALL_REQ" -eq 1 ]; then
  if command -v rish >/dev/null 2>&1; then
    echo "=== Auto-installing via Shizuku (rish) ==="
    rish -c "pm install -r '$DOWNLOAD_DIR/BOOTV.apk'" && \
    rish -c "am start -n tv.bootv.app/.MainActivity" || true
  fi
fi

END_TIME=$(date +%s%N 2>/dev/null || date +%s)
if [ ${#START_TIME} -gt 10 ] && [ ${#END_TIME} -gt 10 ]; then
  DIFF_MS=$(( (END_TIME - START_TIME) / 1000000 ))
  echo "=== Build finished in ${DIFF_MS}ms ==="
fi

echo "=== APK Built Successfully: $WORKSPACE_DIR/BOOTV.apk ==="
ls -lh "$WORKSPACE_DIR/BOOTV.apk"
