#!/bin/bash
# Mac/Linux: compile, make the JAR and run it (to test before building the Windows installer)
cd "$(dirname "$0")"
rm -rf out dist
mkdir out dist
javac -d out *.java || exit 1
printf "Main-Class: Main\n" > manifest.txt
jar cfm dist/SnakeLink.jar manifest.txt -C out . || exit 1
echo "Built dist/SnakeLink.jar - starting..."
java -jar dist/SnakeLink.jar
