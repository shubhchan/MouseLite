#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
c++ -std=c++17 -Wall -Wextra -pedantic tests/protocol_test.cpp -o "$tmp/protocol_test"
"$tmp/protocol_test"
javac -d "$tmp" android/app/src/main/java/com/mouselite/app/Protocol.java tests/ProtocolTest.java
java -cp "$tmp" com.mouselite.app.ProtocolTest
