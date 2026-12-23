#!/bin/sh
# Recompiles BloodChain.jar from the source code.
cd "$(dirname "$0")" && rm -rf out && mkdir out &&
javac -encoding UTF-8 --release 8 -Xlint:-options -d out src/bloodchain/*.java &&
cp src/schema.sql out/schema.sql &&
printf 'Class-Path: lib/mariadb-java-client.jar\n' > out/manifest.txt &&
jar cfme BloodChain.jar out/manifest.txt bloodchain.App -C out bloodchain -C out schema.sql &&
rm -rf out && echo "Built BloodChain.jar"
