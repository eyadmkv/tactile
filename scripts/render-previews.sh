#!/usr/bin/env bash
# Renders every component state on the JVM and builds the preview clips.
# Needs a JDK 17, the Android SDK, and ffmpeg. No device and no emulator.
set -euo pipefail
cd "$(dirname "$0")/.."

./gradlew :testDebugUnitTest --tests '*ComponentRenderTest*' --no-daemon

mkdir -p build/renders/clips docs/assets/previews/stills docs/assets/previews/clips
for clip in press drag swipe overscroll; do
  ffmpeg -y -loglevel error -framerate 60 -i "build/renders/frames/$clip/frame-%03d.png" \
    -c:v libx264 -pix_fmt yuv420p -crf 20 -movflags +faststart "build/renders/clips/$clip.mp4"
  ffmpeg -y -loglevel error -framerate 60 -i "build/renders/frames/$clip/frame-%03d.png" \
    -vf "scale=360:-1:flags=lanczos,split[a][b];[a]palettegen=max_colors=64[p];[b][p]paletteuse=dither=bayer:bayer_scale=3" \
    -loop 0 "build/renders/clips/$clip.gif"
done

cp build/renders/stills/*.png docs/assets/previews/stills/
cp build/renders/clips/* docs/assets/previews/clips/
echo "stills: $(ls docs/assets/previews/stills | wc -l), clips: $(ls docs/assets/previews/clips | wc -l)"
