# Sourced by bootstrap_and_build.sh and scripts/test_emulator_regression.sh.
# Keep equal to gradle-version in .github/workflows.
GRADLE_PIN="9.9.4"

# The distribution named by the local, uncommitted wrapper is the pinned one.
wrapper_is_pinned() {
  [ -x "$1/gradlew" ] &&
    grep -Eq "/gradle-${GRADLE_PIN//./\\.}-(bin|all)\.zip" \
      "$1/gradle/wrapper/gradle-wrapper.properties" 2>/dev/null
}

# Fails unless the given launcher really runs the pinned version.
require_pinned_gradle() {
  local output actual
  output="$("$@" --version 2>&1)" || true
  actual="$(printf '%s\n' "$output" | sed -n 's/^Gradle \([0-9][^ ]*\).*/\1/p' | tr -d '\r')"
  [ "$actual" = "$GRADLE_PIN" ] && return 0
  echo "This build needs Gradle $GRADLE_PIN, but '$1' runs ${actual:-no recognizable version}." >&2
  echo "Refresh the wrapper with: gradle wrapper --gradle-version $GRADLE_PIN" >&2
  echo "or, without a wrapper, set GRADLE to a Gradle $GRADLE_PIN launcher." >&2
  return 1
}
