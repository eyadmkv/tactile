#!/usr/bin/env bash
# Renders every component state on the JVM and builds the preview clips.
# Needs a JDK 17, the Android SDK, and ffmpeg. No device and no emulator.
set -euo pipefail
cd "$(dirname "$0")/.."

command -v ffmpeg >/dev/null 2>&1 || {
  echo "ffmpeg is required to build the clips" >&2
  exit 1
}

# Maven Central answers a busy CI runner with 429 often enough to matter, and a
# preview job that dies on one 429 keeps dying. Retry a bounded number of times.
run_tests() {
  local attempt
  for attempt in 1 2 3; do
    # The frames are a side effect of the tests, so Gradle must not restore the test
    # task from its cache or skip it as up to date: that would leave no frames behind.
    if ./gradlew :testDebugUnitTest --tests '*ComponentRenderTest*' \
        --no-build-cache --rerun-tasks --no-daemon; then
      return 0
    fi
    echo "render pass failed on attempt $attempt of 3, retrying in $((attempt * 20))s" >&2
    sleep $((attempt * 20))
  done
  return 1
}

run_tests

for clip in press drag swipe overscroll spring-smooth spring-snappy spring-bouncy spring-soft spring-elastic spring-interactive; do
  test -d "build/renders/frames/$clip" || {
    echo "the render pass wrote no frames for $clip" >&2
    exit 1
  }
done

mkdir -p build/renders/clips docs/assets/previews/stills docs/assets/previews/clips
for clip in press drag swipe overscroll spring-smooth spring-snappy spring-bouncy spring-soft spring-elastic spring-interactive; do
  ffmpeg -y -loglevel error -framerate 60 -i "build/renders/frames/$clip/frame-%03d.png" \
    -c:v libx264 -pix_fmt yuv420p -crf 20 -movflags +faststart "build/renders/clips/$clip.mp4"
  ffmpeg -y -loglevel error -framerate 60 -i "build/renders/frames/$clip/frame-%03d.png" \
    -vf "scale=360:-1:flags=lanczos,split[a][b];[a]palettegen=max_colors=64[p];[b][p]paletteuse=dither=bayer:bayer_scale=3" \
    -loop 0 "build/renders/clips/$clip.gif"
done

cp build/renders/stills/*.png docs/assets/previews/stills/
cp build/renders/clips/* docs/assets/previews/clips/
echo "stills: $(ls docs/assets/previews/stills | wc -l), clips: $(ls docs/assets/previews/clips | wc -l)"
