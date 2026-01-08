#!/bin/bash
# Stop script for Serie 10 Final services

echo "Stopping all services..."

cd "$(dirname "$0")"

# Stop Spring Boot applications
if [ -f logs/payment.pid ]; then
    PID=$(cat logs/payment.pid)
    echo "  Stopping Payment Service (PID: $PID)..."
    kill $PID 2>/dev/null || true
    rm logs/payment.pid
fi

if [ -f logs/stock.pid ]; then
    PID=$(cat logs/stock.pid)
    echo "  Stopping Stock Service (PID: $PID)..."
    kill $PID 2>/dev/null || true
    rm logs/stock.pid
fi

if [ -f logs/sales.pid ]; then
    PID=$(cat logs/sales.pid)
    echo "  Stopping Sales Service (PID: $PID)..."
    kill $PID 2>/dev/null || true
    rm logs/sales.pid
fi

# Stop databases
echo "  Stopping databases..."
cd payment-service && docker-compose down 2>/dev/null && cd .. || true
cd stock-service && docker-compose down 2>/dev/null && cd .. || true

echo ""
echo "✓ All services stopped"

