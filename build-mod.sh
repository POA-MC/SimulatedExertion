#!/bin/bash
set -e
ROOT="$(cd "$(dirname "$0")" && pwd)"
WORK=/home/scottfoliage/simulatedexertion
mkdir -p "$WORK"
rm -rf "$WORK/build/classes-server" "$WORK/build/classes-client" "$WORK/build/classes-universal" "$WORK/build/client-resources"
mkdir -p "$WORK/build/classes-server" "$WORK/build/classes-client" "$WORK/build/classes-universal" "$WORK/build/client-resources"

COMMON_CP="/home/scottfoliage/orienteering-build/client-deobf.jar:/home/scottfoliage/simpleauth/dev/mc-deobf.jar:/home/scottfoliage/simpleauth/dev/forge-deobf.jar"
while IFS= read -r j; do
  COMMON_CP="$COMMON_CP:$j"
done < <(find /home/scottfoliage/poamc/libraries -name '*.jar' | sort)
SERVER_CP="$COMMON_CP:/home/scottfoliage/poamc/mods/!mixinbooter-12.3.jar"

SERVER_SOURCES=$(find "$ROOT/src/main/java" -name '*.java' \
  ! -name 'SimulatedExertionClientMod.java' \
  ! -name 'ClientJumpFactor.java' \
  ! -name 'ClientJumpHandler.java' \
  ! -name 'MsgJumpFactorHandler.java' \
  ! -name 'SimulatedExertionUniversalMod.java' \
  ! -name 'SimulatedExertionUniversalMixinLoader.java')
CLIENT_SOURCES="$ROOT/src/main/java/cn/foliagepeer/simulatedexertion/SimulatedExertionShared.java $ROOT/src/main/java/cn/foliagepeer/simulatedexertion/MsgJumpFactor.java $ROOT/src/main/java/cn/foliagepeer/simulatedexertion/MsgJumpFactorHandler.java $ROOT/src/main/java/cn/foliagepeer/simulatedexertion/ClientJumpFactor.java $ROOT/src/main/java/cn/foliagepeer/simulatedexertion/ClientJumpHandler.java $ROOT/src/main/java/cn/foliagepeer/simulatedexertion/SimulatedExertionClientMod.java"
UNIVERSAL_SOURCES=$(find "$ROOT/src/main/java" -name '*.java' \
  ! -name 'SimulatedExertionMod.java' \
  ! -name 'SimulatedExertionClientMod.java' \
  ! -name 'SimulatedExertionMixinLoader.java')

/usr/lib/jvm/temurin-8-jdk-amd64/bin/javac -encoding UTF-8 -source 8 -target 8 -Xlint:-options -cp "$SERVER_CP" \
  -d "$WORK/build/classes-server" $SERVER_SOURCES
/usr/lib/jvm/temurin-8-jdk-amd64/bin/javac -encoding UTF-8 -source 8 -target 8 -Xlint:-options -cp "$COMMON_CP" \
  -d "$WORK/build/classes-client" $CLIENT_SOURCES
/usr/lib/jvm/temurin-8-jdk-amd64/bin/javac -encoding UTF-8 -source 8 -target 8 -Xlint:-options -cp "$SERVER_CP" \
  -d "$WORK/build/classes-universal" $UNIVERSAL_SOURCES

cp -r "$ROOT/src/main/resources/." "$WORK/build/classes-server/"
cp -r "$ROOT/src/main/resources/." "$WORK/build/classes-universal/"
cp "$ROOT/src/main/resources/mcmod.info" "$WORK/build/client-resources/"

cat > "$WORK/build/MANIFEST-SERVER.MF" <<'EOF'
Manifest-Version: 1.0
FMLCorePlugin: cn.foliagepeer.simulatedexertion.mixin.SimulatedExertionMixinLoader
FMLCorePluginContainsFMLMod: true
EOF
cat > "$WORK/build/MANIFEST-UNIVERSAL.MF" <<'EOF'
Manifest-Version: 1.0
FMLCorePlugin: cn.foliagepeer.simulatedexertion.mixin.SimulatedExertionUniversalMixinLoader
FMLCorePluginContainsFMLMod: true
EOF
cat > "$WORK/build/MANIFEST-CLIENT.MF" <<'EOF'
Manifest-Version: 1.0
EOF

cd "$WORK/build/classes-server"
/usr/lib/jvm/temurin-8-jdk-amd64/bin/jar cfm "$WORK/build/SimulatedExertion-1.12.2-1.4.0-server.jar" "$WORK/build/MANIFEST-SERVER.MF" .
cd "$WORK/build/classes-client"
/usr/lib/jvm/temurin-8-jdk-amd64/bin/jar cfm "$WORK/build/SimulatedExertion-1.12.2-1.4.0-client.jar" "$WORK/build/MANIFEST-CLIENT.MF" .
cd "$WORK/build/client-resources"
/usr/lib/jvm/temurin-8-jdk-amd64/bin/jar uf "$WORK/build/SimulatedExertion-1.12.2-1.4.0-client.jar" mcmod.info
cd "$WORK/build/classes-universal"
/usr/lib/jvm/temurin-8-jdk-amd64/bin/jar cfm "$WORK/build/SimulatedExertion-1.12.2-1.4.0-universal.jar" "$WORK/build/MANIFEST-UNIVERSAL.MF" .
cd "$WORK/build"

ls -lh SimulatedExertion-1.12.2-1.4.0-server.jar SimulatedExertion-1.12.2-1.4.0-client.jar SimulatedExertion-1.12.2-1.4.0-universal.jar
printf '%s\n' '=== server jar ==='
/usr/lib/jvm/temurin-8-jdk-amd64/bin/jar tf SimulatedExertion-1.12.2-1.4.0-server.jar
printf '%s\n' '=== client jar ==='
/usr/lib/jvm/temurin-8-jdk-amd64/bin/jar tf SimulatedExertion-1.12.2-1.4.0-client.jar
printf '%s\n' '=== universal jar ==='
/usr/lib/jvm/temurin-8-jdk-amd64/bin/jar tf SimulatedExertion-1.12.2-1.4.0-universal.jar