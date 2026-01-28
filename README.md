# MCP Server for Oracle 12c

Oracle 12c 데이터베이스에 연결하는 Java 8 기반의 MCP (Model Context Protocol) 서버입니다.

## 프로젝트 구조

```
mcpProject/
├── pom.xml
├── README.md
└── src/
    └── main/
        ├── java/
        │   └── com/mcp/
        │       ├── server/
        │       │   ├── MCPServer.java      # 메인 서버 클래스
        │       │   └── RequestHandler.java # 요청 처리 핸들러
        │       ├── db/
        │       │   └── OracleDatabase.java # Oracle 데이터베이스 관리
        │       └── model/
        │           ├── MCPRequest.java     # MCP 요청 모델
        │           ├── MCPResponse.java    # MCP 응답 모델
        │           └── MCPError.java       # MCP 에러 모델
        └── resources/
            └── log4j.properties            # 로깅 설정
```

## 필수 요구사항

- Java 8 이상
- Maven 3.6 이상
- Oracle 12c 데이터베이스

## 설치

### 1. Oracle JDBC 드라이버 설치

```bash
mvn install:install-file -Dfile=ojdbc8.jar -DgroupId=com.oracle.database.jdbc -DartifactId=ojdbc8 -Dversion=21.0.0.0 -Dpackaging=jar
```

또는 pom.xml에서 저장소를 설정하여 자동으로 다운로드받을 수 있습니다.

### 2. 프로젝트 빌드

```bash
cd mcpProject
mvn clean package
```

### 3. 서버 실행

```bash
java -jar target/oracle-mcp-server-1.0.0-jar-with-dependencies.jar
```

서버는 기본적으로 포트 8080에서 실행됩니다.

## API 엔드포인트

### 1. `/` (GET) - 서비스 정보
서버 정보 및 사용 가능한 메서드 목록을 반환합니다.

```bash
curl http://localhost:8080/
```

### 2. `/health` (GET) - 헬스 체크
서버 상태를 확인합니다.

```bash
curl http://localhost:8080/health
```

### 3. `/rpc` (POST) - JSON-RPC 2.0 엔드포인트
모든 데이터베이스 작업을 수행합니다.

## 사용 예제

### 데이터베이스 연결

```bash
curl -X POST http://localhost:8080/rpc \
  -H "Content-Type: application/json" \
  -d '{
    "jsonrpc": "2.0",
    "method": "db.connect",
    "params": {
      "host": "localhost",
      "port": 1521,
      "serviceName": "ORCL",
      "username": "scott",
      "password": "tiger"
    },
    "id": "1"
  }'
```

응답:
```json
{
  "jsonrpc": "2.0",
  "result": {
    "connected": true,
    "message": "Oracle 12c 데이터베이스에 연결되었습니다"
  },
  "id": "1"
}
```

### 연결 상태 확인

```bash
curl -X POST http://localhost:8080/rpc \
  -H "Content-Type: application/json" \
  -d '{
    "jsonrpc": "2.0",
    "method": "db.status",
    "params": {},
    "id": "2"
  }'
```

응답:
```json
{
  "jsonrpc": "2.0",
  "result": {
    "connected": true,
    "message": "데이터베이스에 연결됨"
  },
  "id": "2"
}
```

### 테이블 목록 조회

```bash
curl -X POST http://localhost:8080/rpc \
  -H "Content-Type: application/json" \
  -d '{
    "jsonrpc": "2.0",
    "method": "db.getTables",
    "params": {},
    "id": "3"
  }'
```

응답:
```json
{
  "jsonrpc": "2.0",
  "result": {
    "tables": ["DEPT", "EMP", "SALGRADE"],
    "count": 3
  },
  "id": "3"
}
```

### 테이블 구조 조회

```bash
curl -X POST http://localhost:8080/rpc \
  -H "Content-Type: application/json" \
  -d '{
    "jsonrpc": "2.0",
    "method": "db.getTableStructure",
    "params": {
      "tableName": "EMP"
    },
    "id": "4"
  }'
```

응답:
```json
{
  "jsonrpc": "2.0",
  "result": {
    "table": "EMP",
    "columns": [
      {
        "COLUMN_NAME": "EMPNO",
        "DATA_TYPE": "NUMBER",
        "DATA_LENGTH": 4,
        "NULLABLE": "N"
      },
      {
        "COLUMN_NAME": "ENAME",
        "DATA_TYPE": "VARCHAR2",
        "DATA_LENGTH": 10,
        "NULLABLE": "Y"
      }
    ]
  },
  "id": "4"
}
```

### SQL 쿼리 실행 (SELECT)

```bash
curl -X POST http://localhost:8080/rpc \
  -H "Content-Type: application/json" \
  -d '{
    "jsonrpc": "2.0",
    "method": "db.query",
    "params": {
      "sql": "SELECT * FROM EMP WHERE DEPTNO = 10"
    },
    "id": "5"
  }'
```

응답:
```json
{
  "jsonrpc": "2.0",
  "result": {
    "rows": [
      {
        "EMPNO": 7782,
        "ENAME": "CLARK",
        "DEPTNO": 10,
        "SAL": 2450
      },
      {
        "EMPNO": 7839,
        "ENAME": "KING",
        "DEPTNO": 10,
        "SAL": 5000
      }
    ],
    "rowCount": 2
  },
  "id": "5"
}
```

### SQL 실행 (INSERT/UPDATE/DELETE)

```bash
curl -X POST http://localhost:8080/rpc \
  -H "Content-Type: application/json" \
  -d '{
    "jsonrpc": "2.0",
    "method": "db.execute",
    "params": {
      "sql": "UPDATE EMP SET SAL = 3000 WHERE ENAME = '"'"'CLARK'"'"'"
    },
    "id": "6"
  }'
```

응답:
```json
{
  "jsonrpc": "2.0",
  "result": {
    "affectedRows": 1,
    "message": "1개의 행이 영향을 받았습니다"
  },
  "id": "6"
}
```

### 데이터베이스 연결 해제

```bash
curl -X POST http://localhost:8080/rpc \
  -H "Content-Type: application/json" \
  -d '{
    "jsonrpc": "2.0",
    "method": "db.disconnect",
    "params": {},
    "id": "7"
  }'
```

응답:
```json
{
  "jsonrpc": "2.0",
  "result": {
    "disconnected": true,
    "message": "데이터베이스 연결을 해제했습니다"
  },
  "id": "7"
}
```

## 지원하는 메서드

| 메서드 | 설명 | 파라미터 |
|--------|------|---------|
| `db.connect` | Oracle 데이터베이스에 연결 | host, port, serviceName, username, password |
| `db.disconnect` | 데이터베이스 연결 해제 | 없음 |
| `db.status` | 연결 상태 확인 | 없음 |
| `db.getTables` | 사용자 테이블 목록 조회 | 없음 |
| `db.getTableStructure` | 테이블 구조(컬럼) 정보 조회 | tableName |
| `db.query` | SELECT 쿼리 실행 | sql |
| `db.execute` | INSERT/UPDATE/DELETE 실행 | sql |

## 에러 처리

오류 발생 시 JSON-RPC 2.0 형식의 에러 응답이 반환됩니다:

```json
{
  "jsonrpc": "2.0",
  "error": {
    "code": -32603,
    "message": "Internal server error",
    "data": "상세 오류 메시지"
  },
  "id": "1"
}
```

### 에러 코드

- `-32000`: 데이터베이스에 연결되지 않음
- `-32601`: 메서드를 찾을 수 없음
- `-32602`: Invalid params
- `-32603`: Internal server error

## 로깅

로그 파일은 `logs/mcp-server.log`에 저장됩니다.
로깅 레벨은 `src/main/resources/log4j.properties`에서 설정할 수 있습니다.

## 주의사항

1. **SQL 인젝션**: 사용자 입력이 포함된 SQL은 안전하지 않을 수 있습니다. 프로덕션 환경에서는 파라미터화된 쿼리를 사용하세요.

2. **보안**: 기본적으로 인증이 없습니다. 프로덕션 환경에서는 API 인증 및 HTTPS를 추가하세요.

3. **동시성**: 기본 설정에서는 스레드 풀을 사용하지 않습니다. 필요시 ExecutorService를 설정하세요.

4. **연결 풀**: 현재는 단일 연결을 사용합니다. 프로덕션 환경에서는 HikariCP 등의 연결 풀을 사용하세요.

## 향후 개선 사항

- [ ] 데이터베이스 연결 풀 추가
- [ ] API 인증/인가 추가
- [ ] HTTPS 지원
- [ ] 쿼리 결과 캐싱
- [ ] 배치 작업 지원
- [ ] 트랜잭션 관리
- [ ] 저장 프로시저 호출 지원

## 라이센스

MIT License

## 작성자

MCP Server for Oracle 12c Team
