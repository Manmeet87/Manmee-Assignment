@echo off
rem Compiles the program and tests and runs every test (Windows).
rem Needs JDK 17+ and junit-4.13.2.jar + hamcrest-core-1.3.jar in .\lib (or use: mvn test)
setlocal enabledelayedexpansion
cd /d %~dp0
if "%JUNIT_CP%"=="" set JUNIT_CP=lib\junit-4.13.2.jar;lib\hamcrest-core-1.3.jar
if exist out rmdir /s /q out
mkdir out\main out\test
dir /s /b src\main\java\*.java > out\main-sources.txt
javac --release 17 -encoding UTF-8 -d out\main @out\main-sources.txt || exit /b 1
dir /s /b src\test\java\*.java > out\test-sources.txt
javac --release 17 -encoding UTF-8 -cp "out\main;%JUNIT_CP%" -d out\test @out\test-sources.txt || exit /b 1
set TESTS=
for /r src\test\java %%f in (*Test.java) do (
  set "p=%%f"
  set "p=!p:%CD%\src\test\java\=!"
  set "p=!p:.java=!"
  set "p=!p:\=.!"
  set TESTS=!TESTS! !p!
)
java -cp "out\main;out\test;%JUNIT_CP%" org.junit.runner.JUnitCore %TESTS%
