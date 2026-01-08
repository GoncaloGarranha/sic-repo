#!/bin/bash
# Startup script for Serie 10 Final - Saga Pattern Microservices

set -e

echo "================================"
echo "Serie 10 Final - Startup Script"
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

# Navigate to project root
cd "$(dirname "$0")"

echo "Step 1: Starting shared database..."
cd payment-service
docker-compose down -v 2>/dev/null || true
docker-compose up -d
echo "  ✓ Shared database started on port 5436"
cd ..

echo ""
echo "Step 2: Starting stock database..."
cd stock-service
docker-compose down -v 2>/dev/null || true
docker-compose up -d
echo "  ✓ Stock database started on port 5438"
cd ..

echo ""
echo "Waiting for databases to be ready..."
sleep 5

echo ""
echo "Step 3: Starting microservices..."
echo ""

# Start Payment Service in background
echo "  Starting Payment Service (port 8081)..."
cd payment-service
mvn spring-boot:run > ../logs/payment-service.log 2>&1 &
PAYMENT_PID=$!
cd ..

sleep 3

# Start Stock Service in background
echo "  Starting Stock Service (port 8083)..."
cd stock-service
mvn spring-boot:run > ../logs/stock-service.log 2>&1 &
STOCK_PID=$!
cd ..

sleep 3

# Start Sales Service in background
echo "  Starting Sales Service (port 8082)..."
cd sales-service
mvn spring-boot:run > ../logs/sales-service.log 2>&1 &
SALES_PID=$!
cd ..

echo ""
echo "================================"
echo "✓ ALL SERVICES STARTED"
echo "================================"
echo ""
echo "Services:"
echo "  - Payment Service: http://localhost:8081 (PID: $PAYMENT_PID)"
echo "  - Stock Service:   http://localhost:8083 (PID: $STOCK_PID)"
echo "  - Sales Service:   http://localhost:8082 (PID: $SALES_PID)"
echo ""
echo "Logs are available in:"
echo "  - logs/payment-service.log"
echo "  - logs/stock-service.log"
echo "  - logs/sales-service.log"
echo ""
echo "To stop all services, run: ./stop.sh"
echo "Or kill processes: kill $PAYMENT_PID $STOCK_PID $SALES_PID"
echo ""

# Save PIDs to file for stop script
mkdir -p logs
echo "$PAYMENT_PID" > logs/payment.pid
echo "$STOCK_PID" > logs/stock.pid
echo "$SALES_PID" > logs/sales.pid

echo "Press Ctrl+C to view logs (services will continue running in background)"
echo ""

# Tail logs
tail -f logs/*.log

