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
| SHARE_DB_PATH | 공유한 풀이를 저장할 SQLite 파일 | data/shares.db |
| READINGS_PER_HOUR | IP당 1시간에 만들 수 있는 풀이 수 | 20 |
| DISCORD_WEBHOOK_URL | 풀이가 끝날 때 알림을 보낼 디스코드 웹훅. 비밀값이고, 없으면 보내지 않는다 | |

## API

| 주소 | 하는 일 |
| --- | --- |
| `POST /v1/readings` | 풀이 만들기 시작. `202`와 풀이 번호 |
| `GET /v1/readings/{readingId}` | 풀이 조회. `generating`, `done`, `failed` |
| `POST /v1/readings/{readingId}/share` | 완성된 풀이의 공유 링크 만들기. `201`과 공유 번호, 만료 시각 |
| `GET /v1/shares/{shareId}` | 공유받은 풀이 조회. 챕터와 월별 흐름, 만료 시각만 |

풀이는 메모리에 24시간 보관한다. 생년월일시와 취향은 저장하지 않는다.
풀이 만들기는 IP당 1시간에 20번까지다. IPv6는 앞 64비트가 같으면 한 사람으로 센다. 넘으면 `429`와 다시 시도할 수 있을 때까지 남은 초(`Retry-After`)를 준다.
공유한 풀이는 SQLite 파일(`SHARE_DB_PATH`)에 30일 보관하고, 이름과 사주는 넣지 않는다.

## 만세력

사주는 만세력 라이브러리 [saju-kr](https://github.com/ryusuye0n/manseryeok)(MIT) 0.1.1에서 뽑은 절기 표와 음력 표로 계산한다.
표는 `src/main/resources/manseryeok`에 있고, 테스트가 `saju-kr`의 결과와 같은지 대조한다.
라이브러리가 바뀌면 표를 다시 만든다(Node 24 이상).

```bash
npm install --prefix build/saju-kr saju-kr@0.1.1
node scripts/generate-manseryeok.mts build/saju-kr/node_modules/saju-kr
```

## 배포

배포 조건, 환경변수, 백업 방법은 [docs/deploy.md](docs/deploy.md)에 있다.

## 검증

```bash
./gradlew check
./gradlew pitest
```
