#!/bin/bash
# MCP Server for Oracle 12c - Linux/Mac 쉘 스크립트

echo ""
echo "=========================================="
echo "MCP Server for Oracle 12c"
echo "=========================================="
echo ""

# Java 버전 확인
java -version

echo ""
echo "Maven 빌드를 시작합니다..."
echo ""

mvn clean package -DskipTests

if [ $? -ne 0 ]; then
    echo ""
    echo "빌드 실패!"
    exit 1
fi

echo ""
echo "=========================================="
echo "빌드 완료!"
echo "=========================================="
echo ""
echo "서버를 시작합니다..."
echo ""

java -jar target/oracle-mcp-server-1.0.0-jar-with-dependencies.jar
