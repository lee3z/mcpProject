# MCP Server for Oracle 12c - 빌드 및 실행 가이드

## 1. 사전 준비사항

### 필수 소프트웨어
- **Java 8 (JDK 1.8)** 이상
  - Windows: JDK 8 이상 설치 필요
  - 확인: `java -version`
  
- **Maven 3.6** 이상
  - 다운로드: https://maven.apache.org/download.cgi
  - 설치 후 환경변수 PATH에 Maven bin 디렉터리 추가
  - 확인: `mvn -version`

- **Oracle 12c 데이터베이스**
  - 데이터베이스 접속 정보 준비 (호스트, 포트, SID/서비스명, 사용자명, 비밀번호)

### Oracle JDBC 드라이버
두 가지 방법 중 하나를 선택합니다:

#### 방법 1: Oracle 공식 저장소에서 자동 다운로드 (권장)
pom.xml에 다음을 추가합니다:

```xml
<repositories>
    <repository>
        <id>oracle</id>
        <name>Oracle Repository</name>
        <url>https://maven.oracle.com</url>
    </repository>
</repositories>
```

Maven이 자동으로 oracle.jdbc 드라이버를 다운로드합니다.

#### 방법 2: 수동으로 설치
1. Oracle 공식 사이트에서 ojdbc8.jar 다운로드
2. 다음 명령어 실행:

```bash
mvn install:install-file \
  -Dfile=ojdbc8.jar \
  -DgroupId=com.oracle.database.jdbc \
  -DartifactId=ojdbc8 \
  -Dversion=21.0.0.0 \
  -Dpackaging=jar
```

## 2. 프로젝트 빌드

### Windows에서 빌드

#### 옵션 1: 배치 파일 사용 (가장 간단함)
```batch
cd mcpProject
run-server.bat
```

#### 옵션 2: Maven 명령어 직접 사용
```batch
cd mcpProject
mvn clean package -DskipTests
```

### Linux/Mac에서 빌드

#### 옵션 1: 쉘 스크립트 사용
```bash
cd mcpProject
chmod +x run-server.sh
./run-server.sh
```

#### 옵션 2: Maven 명령어 직접 사용
```bash
cd mcpProject
mvn clean package -DskipTests
```

## 3. 빌드 결과 확인

빌드가 성공하면 다음 파일이 생성됩니다:

```
target/
  ├── oracle-mcp-server-1.0.0.jar                    (일반 JAR)
  └── oracle-mcp-server-1.0.0-jar-with-dependencies.jar (의존성 포함)
```

## 4. 서버 실행

### Windows
```batch
java -jar target\oracle-mcp-server-1.0.0-jar-with-dependencies.jar
```

### Linux/Mac
```bash
java -jar target/oracle-mcp-server-1.0.0-jar-with-dependencies.jar
```

### 서버 실행 결과
```
==========================================
MCP Server for Oracle 12c 시작 중...
==========================================
MCP Server가 포트 8080에서 실행 중입니다
CTRL+C를 눌러서 종료할 수 있습니다
```

## 5. 서버 포트 변경

다른 포트에서 실행하려면 MCPServer.java의 DEFAULT_PORT 값을 변경합니다:

```java
private static final int DEFAULT_PORT = 9090; // 포트 번호 변경
```

그 후 다시 빌드합니다:
```bash
mvn clean package -DskipTests
```

## 6. 서버 테스트

### A. 헬스 체크 (모든 플랫폼)
```bash
curl http://localhost:8080/health
```

### B. 데이터베이스 연결 테스트

#### Windows (PowerShell 사용)
```powershell
$body = @{
    jsonrpc = "2.0"
    method = "db.connect"
    params = @{
        host = "192.168.1.100"
        port = 1521
        serviceName = "ORCL"
        username = "scott"
        password = "tiger"
    }
    id = "1"
} | ConvertTo-Json

Invoke-WebRequest -Uri "http://localhost:8080/rpc" `
    -Method POST `
    -Headers @{"Content-Type"="application/json"} `
    -Body $body
```

#### Linux/Mac (curl 사용)
```bash
curl -X POST http://localhost:8080/rpc \
  -H "Content-Type: application/json" \
  -d '{
    "jsonrpc": "2.0",
    "method": "db.connect",
    "params": {
      "host": "192.168.1.100",
      "port": 1521,
      "serviceName": "ORCL",
      "username": "scott",
      "password": "tiger"
    },
    "id": "1"
  }'
```

## 7. 주요 문제 해결

### Maven을 찾을 수 없음
**증상**: "mvn: command not found" 또는 "'mvn'는 내부 또는 외부 명령이 아닙니다"

**해결방법**:
1. Maven을 설치합니다
2. 환경변수 PATH에 Maven bin 디렉터리 추가
3. 터미널을 다시 시작합니다

### Java 버전 오류
**증상**: "Unsupported major.minor version 52.0" 등

**해결방법**:
- Java 8 이상이 설치되어 있는지 확인: `java -version`
- JAVA_HOME 환경변수가 올바른지 확인

### Oracle JDBC 드라이버 오류
**증상**: "java.lang.ClassNotFoundException: oracle.jdbc.driver.OracleDriver"

**해결방법**:
1. Oracle JDBC 드라이버를 설치합니다 (위의 "Oracle JDBC 드라이버" 섹션 참고)
2. pom.xml에서 드라이버 버전이 올바른지 확인

### 포트 이미 사용 중
**증상**: "Address already in use"

**해결방법**:
1. 다른 포트를 사용하도록 설정합니다 (위의 "서버 포트 변경" 섹션 참고)
2. 또는 기존 프로세스를 종료합니다

Windows:
```batch
netstat -ano | findstr :8080
taskkill /PID <PID> /F
```

Linux/Mac:
```bash
lsof -i :8080
kill -9 <PID>
```

### 데이터베이스 연결 실패
**증상**: "java.sql.SQLException: Listener refused the connection"

**해결방법**:
1. Oracle 데이터베이스가 실행 중인지 확인
2. 호스트, 포트, 서비스명이 정확한지 확인
3. 사용자명과 비밀번호가 정확한지 확인
4. 네트워크 연결성 확인

## 8. 로그 확인

로그 파일은 `logs/mcp-server.log`에 저장됩니다.

```bash
# Linux/Mac: 실시간으로 로그 확인
tail -f logs/mcp-server.log

# Windows: 로그 파일 열기
type logs\mcp-server.log
```

로깅 레벨 변경:
```properties
# src/main/resources/log4j.properties
log4j.rootLogger=DEBUG, console, file  # INFO를 DEBUG로 변경
```

## 9. 프로덕션 배포

프로덕션 환경에서는 다음 항목을 추가로 고려하세요:

### 보안
- [ ] HTTPS 설정 추가
- [ ] API 인증/인가 추가
- [ ] SQL 인젝션 방지 (파라미터화된 쿼리)
- [ ] 입력 검증 강화

### 성능
- [ ] 데이터베이스 연결 풀 추가 (HikariCP)
- [ ] 스레드 풀 설정
- [ ] 캐싱 메커니즘 추가
- [ ] 로드 밸런싱 설정

### 모니터링
- [ ] 에러 로깅 개선
- [ ] 성능 메트릭 수집
- [ ] 헬스 체크 강화
- [ ] 알림 설정

## 10. 유용한 참고자료

- [Oracle JDBC 드라이버 다운로드](https://www.oracle.com/database/technologies/appdev/jdbc.html)
- [Maven 공식 문서](https://maven.apache.org/guides/)
- [JSON-RPC 2.0 명세](https://www.jsonrpc.org/specification)
- [Java 8 문서](https://docs.oracle.com/javase/8/docs/)

## 지원

문제가 발생하거나 질문이 있으면:
1. README.md의 "주의사항" 섹션을 확인
2. logs/mcp-server.log에서 오류 메시지 확인
3. 위의 "주요 문제 해결" 섹션 참고
