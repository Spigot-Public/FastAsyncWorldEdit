#!/usr/bin/env bash
# Builds modified classes from the supplied corresponding source tree and
# overlays them on the exact DawningW Bukkit release.
set -euo pipefail

if [[ $# != 7 ]]; then
    echo "Usage: $0 BASE_FAWE_JAR SPIGOT_1_8_8_JAR BUNDLED_WORLDEDIT_1_0_0_JAR FACTIONS_2_13_7_JAR MASSIVECORE_2_14_0_JAR WORLDGUARD_6_JAR OUTPUT_JAR" >&2
    exit 2
fi

source_directory=$(cd "$(dirname "$0")" && pwd)
baseline=$1
spigot=$2
worldedit=$3
factions=$4
massivecore=$5
worldguard=$6
output=$7
baseline_hash=60bcbeb5abb0b1698c89c7b6d7e017d806a3866b2ce4c4bed2591719a9a42188
worldedit_hash=ecbfb3d64fd99faeb5ea774f60e9fa93b855ce466d225f6af54fb008c86206b5

if command -v sha256sum >/dev/null 2>&1; then
    sha256() { sha256sum "$1" | cut -d ' ' -f 1; }
else
    sha256() { shasum -a 256 "$1" | cut -d ' ' -f 1; }
fi
if [[ $(sha256 "$baseline") != "$baseline_hash" ]]; then
    echo "Expected the published DawningW build #1292 Bukkit JAR." >&2
    exit 1
fi
if [[ $(sha256 "$worldedit") != "$worldedit_hash" ]]; then
    echo "Expected the matching Mineage WorldEdit 1.0.0 backport JAR." >&2
    exit 1
fi
if [[ -e "$output" ]]; then
    echo "Output already exists. Choose a new destination." >&2
    exit 1
fi

if [[ -n ${FAWE_JAVA8_HOME:-} ]]; then
    java8=$FAWE_JAVA8_HOME
elif [[ -x /usr/libexec/java_home ]]; then
    java8=$(/usr/libexec/java_home -v 1.8)
else
    echo "Set FAWE_JAVA8_HOME to a Java 8 JDK." >&2
    exit 1
fi
if [[ $("$java8/bin/javac" -version 2>&1) != "javac 1.8."* ]]; then
    echo "A Java 8 JDK is required." >&2
    exit 1
fi

build_directory=$(mktemp -d "${TMPDIR:-/tmp}/fawe-bukkit.XXXXXX")
clean() {
    # The directory and everything in it was created for this build.
    find "$build_directory" -depth -delete
}
trap clean EXIT
mkdir "$build_directory/classes" "$build_directory/empty-source"

sources=()
base_classes=()
while IFS= read -r source; do
    [[ -n "$source" ]] || continue
    [[ -f "$source_directory/$source" ]]
    sources+=("$source_directory/$source")
    source_class=${source#*src/main/java/}
    base_classes+=("${source_class%.java}")
done < "$source_directory/bukkit-patch-sources.txt"

"$java8/bin/javac" -encoding UTF-8 -source 8 -target 8 -parameters -proc:none -implicit:none \
    -sourcepath "$build_directory/empty-source" \
    -classpath "$baseline:$spigot:$worldedit:$factions:$massivecore:$worldguard:$source_directory/core/lib/plotsquared-api-3.830.jar" \
    -d "$build_directory/classes" "${sources[@]}"

# Drop the whole family of classes for each rebuilt top-level class. This also
# removes nested classes that the backport may no longer produce.
unzip -Z1 "$baseline" > "$build_directory/entries"
prune=()
while IFS= read -r entry; do
    for class in "${base_classes[@]}"; do
        if [[ "$entry" == "$class.class" || "$entry" == "$class"'$'*.class ]]; then
            prune+=("$entry")
            break
        fi
    done
done < "$build_directory/entries"

candidate=$build_directory/result.jar
cp "$baseline" "$candidate"
if ((${#prune[@]})); then
    zip -qd "$candidate" "${prune[@]}"
fi

cp "$source_directory/bukkit/src/main/resources/plugin.yml" "$build_directory/classes/plugin.yml"
cp "$source_directory/core/src/main/resources/fawe.properties" "$build_directory/classes/fawe.properties"
for language in cn tr; do
    mkdir -p "$build_directory/classes/$language"
    cp "$source_directory/core/src/main/resources/$language/message.yml" "$build_directory/classes/$language/"
done
mkdir -p "$build_directory/classes/META-INF/fawe"
cp "$worldedit" "$build_directory/classes/META-INF/fawe/WorldEdit-1.0.0.jar"
"$java8/bin/jar" uf "$candidate" -C "$build_directory/classes" .
unzip -tq "$candidate"
cp "$candidate" "$output"
printf 'Built %s\n' "$output"
