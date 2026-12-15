#!/bin/bash
# Compile all sources into /out and run Main from the project root.
mkdir -p out
javac -d out $(find src -name "*.java") && java -cp out Main
