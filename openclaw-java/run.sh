#!/bin/bash

# OpenClaw Java Build and Run Script
# ===================================

set -e

echo "🦞 OpenClaw Java - Build and Run"
echo "================================="

# Check Java version
if ! command -v java &> /dev/null; then
    echo "❌ Java not found. Please install Java 17 or higher."
    exit 1
fi

JAVA_VERSION=$(java -version 2>&1 | head -n 1 | cut -d'"' -f2 | cut -d'.' -f1)
if [ "$JAVA_VERSION" -lt 17 ]; then
    echo "❌ Java 17 or higher is required. Found Java $JAVA_VERSION"
    exit 1
fi

echo "✅ Java version: $(java -version 2>&1 | head -n 1)"

# Check Maven
if ! command -v mvn &> /dev/null; then
    echo "❌ Maven not found. Please install Maven 3.8 or higher."
    exit 1
fi

echo "✅ Maven version: $(mvn -version | head -n 1)"

# Build the project
echo ""
echo "📦 Building OpenClaw Java..."
mvn clean package -DskipTests

# Check if build succeeded
if [ ! -f "target/openclaw-java-1.0.0-SNAPSHOT.jar" ]; then
    echo "❌ Build failed. JAR file not found."
    exit 1
fi

echo ""
echo "✅ Build successful!"
echo ""

# Run the application
echo "🚀 Starting OpenClaw Java..."
echo ""

java -jar target/openclaw-java-1.0.0-SNAPSHOT.jar "$@"
