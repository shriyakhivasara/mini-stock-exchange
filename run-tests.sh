#!/bin/sh
# Compile, then run every test (macOS and Linux).
# Usage:  ./run-tests.sh

set -e
cd "$(dirname "$0")"

mkdir -p out
javac -cp "lib/*" -d out $(find src -name "*.java")

echo "=== Engine tests ==="
java -cp "out:lib/*" test.EngineTest
echo
echo "=== Database and CSV tests ==="
java -cp "out:lib/*" test.DataTest
echo
echo "=== Bot (multithreading) tests ==="
java -cp "out:lib/*" test.BotTest
echo
echo "=== Watchlist and price alert tests ==="
java -cp "out:lib/*" test.AlertTest
echo
echo "=== Candlestick tests ==="
java -cp "out:lib/*" test.CandleTest
echo
echo "=== Market movers tests ==="
java -cp "out:lib/*" test.MoversTest
