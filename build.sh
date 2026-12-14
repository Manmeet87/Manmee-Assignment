#!/usr/bin/env bash
# Compiles the program and the tests, then runs every test.
# Needs JDK 17+ and JUnit 4.13.2 + Hamcrest 1.3 on JUNIT_CP
# (or use Maven: mvn test).
set -e
cd "$(dirname "$0")"
JUNIT_CP="${JUNIT_CP:-lib/junit-4.13.2.jar:lib/hamcrest-core-1.3.jar}"
rm -rf out
mkdir -p out/main out/test
javac --release 17 -encoding UTF-8 -d out/main $(find src/main/java -name "*.java")
javac --release 17 -encoding UTF-8 -cp "out/main:$JUNIT_CP" -d out/test $(find src/test/java -name "*.java")
TESTS=$(cd src/test/java && find . -name "*Test.java" | sed 's|^\./||; s|\.java$||; s|/|.|g' | sort)
java -cp "out/main:out/test:$JUNIT_CP" org.junit.runner.JUnitCore $TESTS
