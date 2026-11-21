#!/bin/bash
set -e
ROOT="$(cd "$(dirname "$0")" && pwd)"
WORK=/home/scottfoliage/simulatedexertion-test
SERVER=/home/scottfoliage/simulatedexertion-server
MOD_JAR=/home/scottfoliage/simulatedexertion/build/SimulatedExertion-1.12.2-1.4.0-server.jar

mkdir -p "$WORK"
cd "$WORK"
rm -rf build
mkdir -p build/classes
CP="$MOD_JAR:/home/scottfoliage/simpleauth/dev/mc-deobf.jar:/home/scottfoliage/simpleauth/dev/forge-deobf.jar:/home/scottfoliage/poamc/mods/!mixinbooter-12.3.jar"
while IFS= read -r j; do
  CP="$CP:$j"
done < <(find /home/scottfoliage/poamc/libraries -name '*.jar' | sort)
/usr/lib/jvm/temurin-8-jdk-amd64/bin/javac -encoding UTF-8 -source 8 -target 8 -Xlint:-options -cp "$CP" \
  -d build/classes $(find "$ROOT/test-src" -name '*.java')
cp "$ROOT/test-resources/mcmod.info" build/classes/
cd build/classes
/usr/lib/jvm/temurin-8-jdk-amd64/bin/jar cf "$WORK/build/SimulatedExertionTest.jar" .

rm -rf "$SERVER"
mkdir -p "$SERVER/mods" "$SERVER/config/VitalSpeed"
cd "$SERVER"
cp /home/scottfoliage/poamc/minecraft_server.1.12.2.jar .
cp /home/scottfoliage/poamc/forge-1.12.2-14.23.5.2859.jar .
cp -r /home/scottfoliage/poamc/libraries .
cp /home/scottfoliage/poamc/eula.txt .
sed -e "s/^server-port=.*/server-port=25573/" -e "s/^level-name=.*/level-name=simulatedtest_world/" /home/scottfoliage/poamc/server.properties > server.properties
cp "$MOD_JAR" mods/
cp "$WORK/build/SimulatedExertionTest.jar" mods/
cp /home/scottfoliage/poamc/mods/!mixinbooter-12.3.jar mods/
cat > config/VitalSpeed/settings.cfg <<'EOF'
# legacy VitalSpeed fixture for migration test
a=-1.0
b=2.0
c=0.0
regen=0.5
decay=4.0
jumpdecay=1.0
EOF
ls -l mods
echo stop | timeout 300 /usr/lib/jvm/temurin-8-jdk-amd64/bin/java -Xms512M -Xmx1G -jar forge-1.12.2-14.23.5.2859.jar nogui > run.log 2>&1
echo "EXIT=$?"
grep -nE "SETEST|SimulatedExertion|Migrated|mixin|Mixin|ERROR|Exception|NoSuchMethod|NoClassDef|Done \(" run.log | head -160
