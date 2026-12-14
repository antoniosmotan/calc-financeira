#!/bin/bash
# Build do APK da CALC FINANCEIRA (sem Gradle): aapt2 + javac + d8 + zipalign + apksigner
# Requisitos: JDK 17 e Android SDK (build-tools 34.0.0, platform android-34).
# Variáveis opcionais: JAVA_HOME, ANDROID_HOME, KEYSTORE, KEYSTORE_PASS, KEY_ALIAS.
set -euo pipefail
cd "$(dirname "$0")"
if [ -z "${JAVA_HOME:-}" ] && [ -d "$HOME/jdk17" ]; then export JAVA_HOME="$HOME/jdk17"; fi
if [ -n "${JAVA_HOME:-}" ]; then export PATH="$JAVA_HOME/bin:$PATH"; fi
SDK="${ANDROID_HOME:-$HOME/android-sdk}"
BT="$SDK/build-tools/34.0.0"
JAR="$SDK/platforms/android-34/android.jar"
OUT=out
mkdir -p "$OUT/classes" "$OUT/dex"
rm -rf "$OUT/classes"/* "$OUT/dex"/*

# Ícones do launcher: gera a partir de assets/icone.png se os mipmaps não existirem
# (repositório guarda só texto; os PNGs são gerados localmente). Sem icone.png,
# desenha um ícone simples equivalente com Python + Pillow.
if [ ! -f res/mipmap-xxxhdpi/ic_launcher.png ]; then
  python3 - <<'PY'
import os
from PIL import Image, ImageDraw
src = "assets/icone.png"
if os.path.exists(src):
    base = Image.open(src).convert("RGB")
else:
    base = Image.new("RGB", (512, 512), (10, 18, 22))
    d = ImageDraw.Draw(base)
    for i, h in enumerate([110, 170, 240, 330]):
        x = 90 + i * 85
        d.rounded_rectangle([x, 430 - h, x + 52, 430], 10, fill=(20, 184, 166))
    d.line([(80, 380), (200, 300), (300, 320), (430, 130)], fill=(45, 212, 191), width=22)
    d.polygon([(430, 105), (455, 175), (385, 160)], fill=(45, 212, 191))
    base.save(src)
sizes = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
for dens, px in sizes.items():
    os.makedirs(f"res/mipmap-{dens}", exist_ok=True)
    img = base.resize((px, px), Image.LANCZOS)
    img.save(f"res/mipmap-{dens}/ic_launcher.png")
    mask = Image.new("L", (px, px), 0)
    ImageDraw.Draw(mask).ellipse([0, 0, px, px], fill=255)
    rnd = Image.new("RGBA", (px, px), (0, 0, 0, 0))
    rnd.paste(img, (0, 0), mask)
    rnd.save(f"res/mipmap-{dens}/ic_launcher_round.png")
print("ícones gerados")
PY
fi

"$BT/aapt2" compile --dir res -o "$OUT/compiled-res.zip"
"$BT/aapt2" link -o "$OUT/app-unsigned.apk" -I "$JAR" \
  --manifest AndroidManifest.xml -A assets "$OUT/compiled-res.zip"

find src -name "*.java" > "$OUT/sources.txt"
javac -encoding UTF-8 -cp "$JAR" -d "$OUT/classes" @"$OUT/sources.txt"
"$BT/d8" --lib "$JAR" --output "$OUT/dex" $(find "$OUT/classes" -name "*.class")

cp "$OUT/app-unsigned.apk" "$OUT/app-with-dex.apk"
(cd "$OUT/dex" && zip -q ../app-with-dex.apk classes.dex)
"$BT/zipalign" -f 4 "$OUT/app-with-dex.apk" "$OUT/app-aligned.apk"

# Assinatura: a chave fica fora do repositório. Informe KEYSTORE e KEYSTORE_PASS
# (a senha nunca vai para o código). Sem keystore, gere um de desenvolvimento:
#   keytool -genkeypair -keystore out/debug.keystore -alias androiddebugkey \
#     -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug"
KS="${KEYSTORE:-$OUT/debug.keystore}"
if [ -z "${KEYSTORE_PASS:-}" ]; then
  echo "Defina KEYSTORE_PASS com a senha do seu keystore (ex.: export KEYSTORE_PASS=...)." >&2
  exit 1
fi
if [ ! -f "$KS" ]; then
  echo "Keystore não encontrado: $KS (gere um com keytool, veja o comentário acima)." >&2
  exit 1
fi
ALIAS_ARGS=()
if [ -n "${KEY_ALIAS:-}" ]; then ALIAS_ARGS=(--ks-key-alias "$KEY_ALIAS"); fi
"$BT/apksigner" sign --ks "$KS" "${ALIAS_ARGS[@]}" \
  --ks-pass "pass:$KEYSTORE_PASS" --key-pass "pass:$KEYSTORE_PASS" \
  --out ../calc-financeira.apk "$OUT/app-aligned.apk"

"$BT/apksigner" verify --verbose ../calc-financeira.apk | head -5
"$BT/aapt" dump badging ../calc-financeira.apk | head -8
ls -la ../calc-financeira.apk
