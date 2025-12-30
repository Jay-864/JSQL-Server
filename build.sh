#!/bin/bash
# Simple build script for JSQL Server (no Gradle required)

echo "Building JSQL Server..."

# Create build directory
mkdir -p build/classes

# Compile Java files
echo "Compiling Java sources..."
javac -d build/classes -sourcepath src src/**/*.java src/Main.java

if [ $? -eq 0 ]; then
    echo "Build successful!"
    echo ""
    echo "To run the demo:"
    echo "  java -cp build/classes Main"
    echo ""
    echo "To run the CLI:"
    echo "  java -cp build/classes Main --cli"
else
    echo "Build failed!"
    exit 1
fi