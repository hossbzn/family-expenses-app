#!/usr/bin/env bash
set -euo pipefail

# 1. Configure non-interactive ~/.bashrc with JDK 21 and Android SDK exports
BASHRC="${HOME}/.bashrc"
touch "${BASHRC}"
sed -i '/case \$- in/,/esac/d' "${BASHRC}" 2>/dev/null || true

JAVA_HOME_VAL="${JAVA_HOME:-/usr/lib/jvm/java-21-openjdk-amd64}"
ANDROID_HOME_VAL="${ANDROID_HOME:-/opt/android-sdk}"

for line in \
  "export JAVA_HOME=\"${JAVA_HOME_VAL}\"" \
  "export ANDROID_HOME=\"${ANDROID_HOME_VAL}\"" \
  "export ANDROID_SDK_ROOT=\"${ANDROID_HOME_VAL}\"" \
  'export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$PATH"'; do
  grep -qxF "${line}" "${BASHRC}" || echo "${line}" >> "${BASHRC}"
done

export JAVA_HOME="${JAVA_HOME_VAL}"
export ANDROID_HOME="${ANDROID_HOME_VAL}"
export ANDROID_SDK_ROOT="${ANDROID_HOME_VAL}"
export PATH="${ANDROID_HOME}/cmdline-tools/latest/bin:${ANDROID_HOME}/platform-tools:${PATH}"

# 2. Ensure required Android SDK packages are installed (only if missing)
MISSING_PACKAGES=()
[ -d "${ANDROID_HOME}/platforms/android-35" ] || MISSING_PACKAGES+=("platforms;android-35")
[ -d "${ANDROID_HOME}/build-tools/35.0.0" ] || MISSING_PACKAGES+=("build-tools;35.0.0")
[ -d "${ANDROID_HOME}/build-tools/36.0.0" ] || MISSING_PACKAGES+=("build-tools;36.0.0")

if [ "${#MISSING_PACKAGES[@]}" -gt 0 ]; then
  if command -v sdkmanager >/dev/null 2>&1; then
    set +o pipefail
    yes | sdkmanager --licenses >/dev/null 2>&1 || true
    set -o pipefail
    sdkmanager "${MISSING_PACKAGES[@]}"
  else
    echo "Warning: sdkmanager not found; missing SDK packages: ${MISSING_PACKAGES[*]}" >&2
    exit 1
  fi
fi

# 3. Configure Gradle init script to route Maven Central and Robolectric via Google's mirror
#    (avoids HTTP 429 rate limits on repo.maven.apache.org / repo1.maven.org from cloud IPs)
GRADLE_INIT_DIR="${HOME}/.gradle/init.d"
MIRROR_SCRIPT="${GRADLE_INIT_DIR}/maven-central-mirror.gradle"
mkdir -p "${GRADLE_INIT_DIR}"
cat <<'EOF' > "${MIRROR_SCRIPT}"
import org.gradle.api.artifacts.repositories.MavenArtifactRepository
import org.gradle.api.tasks.testing.Test

def mirrorUrl = "https://maven-central.storage-download.googleapis.com/maven2"
def redirectMavenCentral = { repo ->
    if (repo instanceof MavenArtifactRepository && repo.url != null) {
        def urlStr = repo.url.toString()
        if (urlStr.startsWith("https://repo.maven.apache.org/maven2") ||
            urlStr.startsWith("http://repo.maven.apache.org/maven2") ||
            urlStr.startsWith("https://repo1.maven.org/maven2") ||
            urlStr.startsWith("http://repo1.maven.org/maven2")) {
            repo.setUrl(mirrorUrl)
        }
    }
}

beforeSettings { settings ->
    settings.pluginManagement.repositories.all(redirectMavenCentral)
    settings.dependencyResolutionManagement.repositories.all(redirectMavenCentral)
}

allprojects {
    buildscript {
        repositories.all(redirectMavenCentral)
    }
    tasks.withType(Test).configureEach {
        if (!systemProperties.containsKey("robolectric.dependency.repo.url")) {
            systemProperty "robolectric.dependency.repo.id", "google-maven-central"
            systemProperty "robolectric.dependency.repo.url", mirrorUrl
        }
    }
}
EOF

# 4. Warm Gradle wrapper and dependency caches cleanly without leaving a daemon running
if [ -f "./gradlew" ]; then
  chmod +x ./gradlew
  ./gradlew --no-daemon assembleDebugUnitTest assembleDebug
fi
