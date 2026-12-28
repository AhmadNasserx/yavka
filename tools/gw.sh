#!/usr/bin/env bash
# Runs Gradle with a simple lock so that builds started at the same time wait for each other.
cd "$(dirname "$0")/.." || exit 1
lock=.gradle-build-lock
start=$SECONDS
until mkdir "$lock" 2>/dev/null; do
  pid=$(cat "$lock/pid" 2>/dev/null)
  if [ -n "$pid" ] && ! kill -0 "$pid" 2>/dev/null; then rm -f "$lock/pid"; rmdir "$lock" 2>/dev/null; continue; fi
  [ $((SECONDS - start)) -gt 540 ] && { echo "Still waiting for another build after 9 minutes"; exit 75; }
  sleep 1
done
echo $$ > "$lock/pid"
trap 'rm -f "$lock/pid"; rmdir "$lock" 2>/dev/null' EXIT INT TERM
if [ -z "$JAVA_HOME" ] && [ -d "C:/Program Files/Android/Android Studio/jbr" ]; then export JAVA_HOME="C:/Program Files/Android/Android Studio/jbr"; fi
./gradlew --console=plain -q "$@"
status=$?
[ $status -eq 0 ] && echo "BUILD OK: $*"
exit $status
