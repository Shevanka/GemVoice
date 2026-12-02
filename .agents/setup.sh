#!/usr/bin/env bash
set -euo pipefail

# Allow ~/.bashrc exports to load in non-interactive shells
if [ -f "$HOME/.bashrc" ]; then
  sed -i '/case \$- in/,/esac/d' "$HOME/.bashrc" 2>/dev/null || true
fi

# Resolve and persist Android SDK & Java environment variables
if [ -z "${ANDROID_HOME:-}" ] && [ -d "/opt/android-sdk" ]; then
  export ANDROID_HOME="/opt/android-sdk"
fi
if [ -n "${ANDROID_HOME:-}" ]; then
  export ANDROID_SDK_ROOT="${ANDROID_SDK_ROOT:-$ANDROID_HOME}"
  export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$PATH"
fi
if [ -z "${JAVA_HOME:-}" ] && [ -d "/usr/lib/jvm/java-21-openjdk-amd64" ]; then
  export JAVA_HOME="/usr/lib/jvm/java-21-openjdk-amd64"
fi

persist_bashrc() {
  local line="$1"
  touch "$HOME/.bashrc"
  grep -qxF "$line" "$HOME/.bashrc" || echo "$line" >> "$HOME/.bashrc"
}

if [ -n "${ANDROID_HOME:-}" ]; then
  persist_bashrc "export ANDROID_HOME=\"\${ANDROID_HOME:-$ANDROID_HOME}\""
  persist_bashrc 'export ANDROID_SDK_ROOT="${ANDROID_SDK_ROOT:-$ANDROID_HOME}"'
  persist_bashrc 'export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$PATH"'
fi
if [ -n "${JAVA_HOME:-}" ]; then
  persist_bashrc "export JAVA_HOME=\"\${JAVA_HOME:-$JAVA_HOME}\""
fi

# Ensure Android SDK platform 35 and build-tools 35.0.0 are installed
if [ -n "${ANDROID_HOME:-}" ] && command -v sdkmanager >/dev/null 2>&1; then
  if [ ! -d "$ANDROID_HOME/platforms/android-35" ] || [ ! -d "$ANDROID_HOME/build-tools/35.0.0" ]; then
    yes | sdkmanager --licenses >/dev/null 2>&1 || true
    sdkmanager --install "platforms;android-35" "build-tools;35.0.0"
  fi
fi

# Route Maven Central via Google's official Maven Central mirror to avoid HTTP 429 rate limits
mkdir -p "$HOME/.gradle/init.d"
cat <<'EOF' > "$HOME/.gradle/init.d/maven-central-mirror.gradle"
def mirrorUrl = "https://maven-central.storage-download.googleapis.com/maven2"

def rewriteMavenCentral = { RepositoryHandler repos ->
    repos.withType(MavenArtifactRepository).configureEach { repo ->
        def url = repo.url?.toString()
        if (url != null && (
                url.startsWith("https://repo.maven.apache.org/maven2") ||
                url.startsWith("https://repo1.maven.org/maven2"))) {
            repo.setUrl(mirrorUrl)
        }
    }
}

gradle.settingsEvaluated { settings ->
    rewriteMavenCentral(settings.pluginManagement.repositories)
    rewriteMavenCentral(settings.dependencyResolutionManagement.repositories)
}

allprojects {
    rewriteMavenCentral(buildscript.repositories)
    rewriteMavenCentral(repositories)
}
EOF

# Pre-warm Gradle wrapper + dependencies and verify debug APK build and unit tests
(
  cd GemVoice
  sh ./gradlew assembleDebug testDebugUnitTest --no-daemon
)
