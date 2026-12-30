# pingsaju-server

가입과 결제 없이 연애 사주 풀이를 보여주는 핑사주의 API 서버

- 기술 스택: Kotlin 2.4, Spring Boot 4.1, JDK 21, Gradle, JUnit 5, MockMvc, JaCoCo, PIT, ktlint
- API 명세: https://claude.ai/artifact/7LwvMFhgRkdEkK2E8gaQW3
- 작업 규칙: [CLAUDE.md](CLAUDE.md)

## 실행

JDK 21이 필요하다.

```bash
cp .env.example .env
./gradlew bootRun
```

`http://localhost:4000/health`가 `{ "status": "ok" }`를 주면 켜진 것이다.

## 환경변수

`.env`에 적거나 환경변수로 넣는다.

| 이름 | 쓰임 | 기본값 |
| --- | --- | --- |
| PORT | 서버 포트 | 4000 |
| CLIENT_ORIGIN | 허용할 프론트 주소. 쉼표로 여러 개 | http://localhost:3000 |
| FORWARD_HEADERS | 프록시 뒤에서 실제 IP를 읽을지. 프록시 뒤면 `native` | none |

## 검증

```bash
./gradlew check
./gradlew pitest
```
