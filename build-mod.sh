#!/bin/bash
set -e
ROOT="$(cd "$(dirname "$0")" && pwd)"
WORK=/home/scottfoliage/simulatedexertion
mkdir -p "$WORK"
rm -rf "$WORK/build/classes"
mkdir -p "$WORK/build/classes"

CP="/home/scottfoliage/orienteering-build/client-deobf.jar:/home/scottfoliage/simpleauth/dev/mc-deobf.jar:/home/scottfoliage/simpleauth/dev/forge-deobf.jar:/home/scottfoliage/poamc/mods/!mixinbooter-12.3.jar"
while IFS= read -r j; do
  CP="$CP:$j"
done < <(find /home/scottfoliage/poamc/libraries -name '*.jar' | sort)

/usr/lib/jvm/temurin-8-jdk-amd64/bin/javac -encoding UTF-8 -source 8 -target 8 -Xlint:-options -cp "$CP" \
  -d "$WORK/build/classes" $(find "$ROOT/src/main/java" -name '*.java')
cp -r "$ROOT/src/main/resources/." "$WORK/build/classes/"

cat > "$WORK/build/MANIFEST.MF" <<'EOF'
Manifest-Version: 1.0
FMLCorePlugin: cn.foliagepeer.simulatedexertion.mixin.SimulatedExertionMixinLoader
FMLCorePluginContainsFMLMod: true
EOF

cd "$WORK/build/classes"
/usr/lib/jvm/temurin-8-jdk-amd64/bin/jar cfm "$WORK/build/SimulatedExertion-1.12.2-1.4.0.jar" "$WORK/build/MANIFEST.MF" .
cd "$WORK/build"
ls -lh SimulatedExertion-1.12.2-1.4.0.jar
/usr/lib/jvm/temurin-8-jdk-amd64/bin/jar tf SimulatedExertion-1.12.2-1.4.0.jar
