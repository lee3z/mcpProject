# Oracle MCP Server 고급 설정 가이드

## 데이터베이스 연결 설정

### Connection String 형식

Oracle JDBC의 기본 연결 문자열 형식:

```
jdbc:oracle:thin:@[호스트]:[포트]:[SID]
jdbc:oracle:thin:@[호스트]:[포트]/[서비스명]
```

#### 예제

```
jdbc:oracle:thin:@localhost:1521:ORCL           # SID 사용
jdbc:oracle:thin:@localhost:1521/orcl.example.com # 서비스명 사용
```

## 성능 최적화

### 1. 데이터베이스 연결 풀 추가

프로덕션 환경에서는 HikariCP를 추가하는 것을 권장합니다.

**pom.xml에 추가:**

```xml
<dependency>
    <groupId>com.zaxxer</groupId>
    <artifactId>HikariCP</artifactId>
    <version>4.0.11</version>
</dependency>
```

**OracleDatabase.java 수정 예제:**

```java
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

public class OracleDatabase {
    private HikariDataSource dataSource;
    
    public void initializeConnectionPool() {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl("jdbc:oracle:thin:@" + host + ":" + port + ":" + serviceName);
        config.setUsername(username);
        config.setPassword(password);
        config.setMaximumPoolSize(20);
        config.setMinimumIdle(5);
        config.setConnectionTimeout(30000);
        config.setIdleTimeout(600000);
        
        dataSource = new HikariDataSource(config);
    }
    
    public void connect() throws SQLException {
        initializeConnectionPool();
        connection = dataSource.getConnection();
    }
}
```

### 2. 스레드 풀 설정

MCPServer.java에서 ExecutorService를 설정합니다:

```java
// ExecutorService 추가
Executor executor = Executors.newFixedThreadPool(10);
httpServer.setExecutor(executor);
```

### 3. 쿼리 캐싱

자주 사용되는 쿼리의 결과를 캐시하려면:

```java
import java.util.concurrent.ConcurrentHashMap;

public class QueryCache {
    private ConcurrentHashMap<String, List<Map<String, Object>>> cache = 
        new ConcurrentHashMap<>();
    private static final long CACHE_EXPIRY = 3600000; // 1시간
    
    public List<Map<String, Object>> getOrQuery(String sql, OracleDatabase db) 
            throws SQLException {
        return cache.computeIfAbsent(sql, k -> {
            try {
                return db.executeQuery(sql);
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        });
    }
}
```

## 보안 강화

### 1. HTTPS 지원 추가

```java
import javax.net.ssl.SSLContext;
import javax.net.ssl.KeyManagerFactory;
import java.security.KeyStore;

public class MCPServer {
    private static HttpServer createSecureServer(int port, 
            String keystorePath, String keystorePassword) throws Exception {
        
        KeyStore ks = KeyStore.getInstance("JKS");
        ks.load(new FileInputStream(keystorePath), 
                keystorePassword.toCharArray());
        
        KeyManagerFactory kmf = KeyManagerFactory.getInstance("SunX509");
        kmf.init(ks, keystorePassword.toCharArray());
        
        SSLContext sslContext = SSLContext.getInstance("TLS");
        sslContext.init(kmf.getKeyManagers(), null, new java.security.SecureRandom());
        
        HttpsServer httpsServer = HttpsServer.create(
            new InetSocketAddress(port), 0);
        httpsServer.setHttpsConfigurator(
            new com.sun.net.httpserver.HttpsConfigurator(sslContext));
        
        return (HttpServer) httpsServer;
    }
}
```

### 2. API 인증 추가

```java
public class AuthHandler implements HttpHandler {
    
    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String authHeader = exchange.getRequestHeaders().getFirst("Authorization");
        
        if (authHeader == null || !isValidToken(authHeader)) {
            exchange.sendResponseHeaders(401, -1);
            return;
        }
        
        // 다음 핸들러로 전달
    }
    
    private boolean isValidToken(String authHeader) {
        // 토큰 검증 로직
        return authHeader.startsWith("Bearer ") && 
               validateJWT(authHeader.substring(7));
    }
}
```

### 3. SQL 인젝션 방지

항상 PreparedStatement를 사용합니다:

```java
// 안전한 방법 (사용 금지)
String sql = "SELECT * FROM EMP WHERE ENAME = '" + userName + "'";
database.executeQuery(sql);

// 안전한 방법 (권장)
String sql = "SELECT * FROM EMP WHERE ENAME = ?";
database.executePreparedQuery(sql, userName);
```

## 모니터링 및 로깅

### 1. 상세 로깅 설정

**log4j.properties:**

```properties
log4j.rootLogger=INFO, console, file

# 성능 모니터링
log4j.logger.com.mcp.db.OracleDatabase=DEBUG

# 요청/응답 로깅
log4j.logger.com.mcp.server.RequestHandler=DEBUG

# 파일 로깅 (rolling)
log4j.appender.file=org.apache.log4j.RollingFileAppender
log4j.appender.file.File=logs/mcp-server.log
log4j.appender.file.MaxFileSize=100MB
log4j.appender.file.MaxBackupIndex=30
```

### 2. 성능 메트릭 수적

```java
public class PerformanceMonitor {
    private long startTime;
    
    public void startTimer() {
        startTime = System.currentTimeMillis();
    }
    
    public void logElapsedTime(String operation) {
        long elapsed = System.currentTimeMillis() - startTime;
        logger.info(operation + " completed in " + elapsed + "ms");
    }
}
```

## 배포 설정

### 1. Docker 배포

**Dockerfile:**

```dockerfile
FROM openjdk:8-jdk

WORKDIR /app

COPY target/oracle-mcp-server-1.0.0-jar-with-dependencies.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
```

**빌드 및 실행:**

```bash
docker build -t oracle-mcp-server:1.0 .
docker run -p 8080:8080 -e DB_HOST=oracle-host oracle-mcp-server:1.0
```

### 2. Kubernetes 배포

**deployment.yaml:**

```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: oracle-mcp-server
spec:
  replicas: 3
  selector:
    matchLabels:
      app: oracle-mcp-server
  template:
    metadata:
      labels:
        app: oracle-mcp-server
    spec:
      containers:
      - name: oracle-mcp-server
        image: oracle-mcp-server:1.0
        ports:
        - containerPort: 8080
        env:
        - name: DB_HOST
          value: oracle-database
        - name: DB_PORT
          value: "1521"
        livenessProbe:
          httpGet:
            path: /health
            port: 8080
          initialDelaySeconds: 30
          periodSeconds: 10
```

## 트러블슈팅

### 메모리 누수

JVM 옵션으로 힙 메모리 설정:

```bash
java -Xms512m -Xmx1024m -jar target/oracle-mcp-server-1.0.0-jar-with-dependencies.jar
```

### 연결 타임아웃

로그에서 다음 메시지가 보이면 데이터베이스 설정 확인:

```
java.sql.SQLException: Listener refused the connection with the following error:
```

해결방법:
1. Oracle 리스너 상태 확인: `lsnrctl status`
2. 방화벽 설정 확인
3. 네트워크 연결성 확인

## 참고자료

- [Oracle JDBC 공식 문서](https://docs.oracle.com/en/database/oracle/oracle-database/21/jajdb/)
- [HikariCP 문서](https://github.com/brettwooldridge/HikariCP)
- [Log4j 공식 문서](https://logging.apache.org/log4j/1.2/)
- [JSON-RPC 2.0 명세](https://www.jsonrpc.org/specification)
