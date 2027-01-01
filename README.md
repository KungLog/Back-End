# 쿵로그 Back-End

## 개발 환경

- Eclipse Temurin 21.0.13.1+2
- Spring Boot 4.2.1, Gradle Wrapper 9.9.4
- Docker Compose와 PostgreSQL 18.7

팀 공통 규칙은 [컨벤션 v1.9](https://github.com/KungLog/Convention)에서 확인한다.

## 로컬 실행

`.env.example`을 `.env`로 복사하고 로컬 테스트용 `DB_USER`와 `DB_PASSWORD`를 입력한다. `DB_NAME`, `DB_PORT`, `APP_PORT`는 비우면 각각 `kunglog`, `5432`, `8080`을 사용한다. 포트가 이미 사용 중이면 다른 포트를 지정한다.

```powershell
.\gradlew.bat bootJar
docker compose --profile app up -d --build
Invoke-RestMethod http://127.0.0.1:8080/actuator/health
```

`APP_PORT`를 수정했다면 상태 확인 주소에도 같은 포트를 사용한다. 앱과 DB 포트는 호스트의 루프백 주소에 바인딩된다. 종료하려면 `docker compose --profile app down`을 실행한다. DB 볼륨을 유지한 채 컨테이너를 종료할 수 있다.

## 검증

```powershell
.\gradlew.bat --version
.\gradlew.bat build integrationTest
```

macOS와 Linux에서는 `./gradlew`를 사용한다. `integrationTest`는 Docker에서 PostgreSQL을 시작하고 Spring과 Flyway 초기화를 검증한다. 업무용 스키마는 ERD 합의 후 Flyway 마이그레이션을 추가한다. API 계약 작성 위치는 `docs/api/openapi.yaml`이다.
