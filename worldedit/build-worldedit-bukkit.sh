#!/usr/bin/env bash
# Overlay the patched Java 7 classes onto the exact published Bukkit 6.1.7.2 build.
set -euo pipefail

if [[ $# != 3 ]]; then
    echo "Usage: $0 WORLD_EDIT_6_1_7_2_JAR SPIGOT_1_8_8_JAR OUTPUT_JAR" >&2
    exit 2
fi

source_directory=$(cd "$(dirname "$0")" && pwd)
baseline=$1
spigot=$2
output=$3
expected_hash=711be37301a327aba4e347131875d0564dbfdc2f41053a12db97f0234661778b

if command -v sha256sum >/dev/null 2>&1; then
    digest=$(sha256sum "$baseline")
else
    digest=$(shasum -a 256 "$baseline")
fi
if [[ ${digest%% *} != "$expected_hash" ]]; then
    echo "Expected the official WorldEdit Bukkit 6.1.7.2 JAR." >&2
    exit 1
fi
if [[ -e "$output" ]]; then
    echo "Output already exists. Choose a new destination." >&2
    exit 1
fi

if [[ -n ${WORLDEDIT_JAVA8_HOME:-} ]]; then
    java8=$WORLDEDIT_JAVA8_HOME
elif [[ -x /usr/libexec/java_home ]]; then
    java8=$(/usr/libexec/java_home -v 1.8)
else
    echo "Set WORLDEDIT_JAVA8_HOME to a Java 8 JDK." >&2
    exit 1
fi
if [[ $("$java8/bin/javac" -version 2>&1) != "javac 1.8."* ]]; then
    echo "A Java 8 JDK is required." >&2
    exit 1
fi

build_directory=$(mktemp -d "${TMPDIR:-/tmp}/worldedit-bukkit.XXXXXX")
clean() {
    find "$build_directory" -depth -delete
}
trap clean EXIT
mkdir -p "$build_directory/classes" "$build_directory/empty-source" "$build_directory/metadata/META-INF"

sources=()
class_families=()
while IFS= read -r file; do
    [[ -n "$file" ]] || continue
    source_file="$source_directory/$file"
    class_name=${file#*src/main/java/}
    if [[ "$class_name" == com/sk89q/worldedit/session/storage/JsonFileSessionStore.java ]]; then
        # The published Bukkit jar relocates Gson. Gradle's sources use the original package.
        staged_source="$build_directory/JsonFileSessionStore.java"
        sed 's/^import com\.google\.gson\./import com.sk89q.worldedit.internal.gson./' "$source_file" > "$staged_source"
        source_file=$staged_source
    fi
    sources+=("$source_file")
    class_families+=("${class_name%.java}")
done < "$source_directory/bukkit-patch-sources.txt"

"$java8/bin/javac" -encoding UTF-8 -g -source 7 -target 7 -proc:none -implicit:none \
    -sourcepath "$build_directory/empty-source" -classpath "$baseline:$spigot" \
    -d "$build_directory/classes" "${sources[@]}"

candidate=$build_directory/result.jar
cp "$baseline" "$candidate"
unzip -Z1 "$baseline" > "$build_directory/entries"
prune=()
while IFS= read -r entry; do
    for class_name in "${class_families[@]}"; do
        if [[ "$entry" == "$class_name.class" || "$entry" == "$class_name"'$'*.class ]]; then
            prune+=("$entry")
            break
        fi
    done
done < "$build_directory/entries"
if ((${#prune[@]})); then
    zip -qd "$candidate" "${prune[@]}"
fi

unzip -p "$baseline" META-INF/MANIFEST.MF | \
    sed 's/^WorldEdit-Version: 6\.1\.7\.2/WorldEdit-Version: 1.0.0/' > "$build_directory/metadata/META-INF/MANIFEST.MF"
cp "$source_directory/worldedit-bukkit/src/main/resources/plugin.yml" "$build_directory/metadata/plugin.yml"
(
    cd "$build_directory/metadata"
    zip -q "$candidate" META-INF/MANIFEST.MF plugin.yml
)
"$java8/bin/jar" uf "$candidate" -C "$build_directory/classes" .
unzip -tq "$candidate"
cp "$candidate" "$output"
printf 'Built %s\n' "$output"
