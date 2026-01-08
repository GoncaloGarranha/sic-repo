#!/bin/bash
# Build script for Serie 10 Final - Saga Pattern Microservices

set -e  # Exit on error

echo "================================"
echo "Serie 10 Final - Build Script"
echo "================================"
echo ""

# Set Java 8
ZULU8_HOME="/Library/Java/JavaVirtualMachines/zulu-8.jdk/Contents/Home"

if [ ! -d "$ZULU8_HOME" ]; then
    echo "ERROR: Zulu 8 not found at $ZULU8_HOME"
    echo "Please install it with: brew install zulu@8"
    exit 1
fi

export JAVA_HOME="$ZULU8_HOME"
export PATH="$JAVA_HOME/bin:$PATH"

echo "Using Java:"
java -version
echo ""

# Navigate to project root
cd "$(dirname "$0")"

echo "Building all services..."
echo ""

# Clean and build
mvn clean package -DskipTests

if [ $? -eq 0 ]; then
    echo ""
    echo "================================"
    echo "✓ BUILD SUCCESSFUL"
    echo "================================"
    echo ""
    echo "Built artifacts:"
    echo "  - sales-service/target/m3saga-sales-1.0.0.jar"
    echo "  - payment-service/target/m3saga-payment-1.0.0.jar"
    echo "  - stock-service/target/m3saga-stock-1.0.0.jar"
    echo "  - store-service/target/m3saga-store-1.0.0.jar"
    echo "  - hq-service/target/m3saga-hq-1.0.0.jar"
    echo ""
    echo "Next steps:"
    echo "  1. Start databases: cd payment-service && docker-compose up -d"
    echo "  2. Start services: docker-compose up --build"
    echo "  OR run services locally with: mvn spring-boot:run"
else
    echo ""
    echo "================================"
    echo "✗ BUILD FAILED"
    echo "================================"
    exit 1
fi

