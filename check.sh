#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p build/test
src=app/src/main/java/local/fox/qremote
java -m jdk.compiler/com.sun.tools.javac.Main -d build/test "$src"/{Geometry,Wake,Tuner,Network,Commands}.java tests/Check.java tests/HttpCheck.java
java -cp build/test local.fox.qremote.Check > build/geometry.txt
java -cp build/test local.fox.qremote.HttpCheck
echo "Remote checks passed"
