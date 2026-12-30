# 프로젝트 지침

이 파일은 하네스가 아니라 이 레포가 직접 관리하는 규칙입니다.
스킬과 에이전트는 이 문서에 적힌 규칙을 기본 규칙보다 먼저 따릅니다.

## 먼저 할 일

프로젝트를 시작할 때 아래 "커밋 규칙", "브랜치 규칙", "PR 규칙"의 빈칸을 직접 채웁니다.
채워 두면 에이전트는 그대로 따릅니다.

## 규칙이 비어 있을 때 (에이전트에게)

커밋, 브랜치, PR 규칙 칸이 비어 있으면 형식을 임의로 정하지 않는다.

- 사용자가 처음 만든 커밋 메시지(또는 PR 제목)의 형식을 이 프로젝트의 규칙으로 삼는다.
- 형식을 정리해서 사용자에게 보여 주고, 확인받은 뒤에 이 문서의 빈칸에 적는다.
- 아직 커밋이 없으면 첫 커밋 메시지는 사용자에게 정해 달라고 하거나, 제안해서 사용자가 고치게 한다. 혼자 정하지 않는다.
- 이미 채워진 칸은 사용자가 바꾸라고 하기 전에는 고치지 않는다.
- PR 본문은 `.github/PULL_REQUEST_TEMPLATE.md`가 있으면 그것을 따른다. 없으면 제목 형식만 기록한다.

## 프로젝트 개요

- 이름: 핑사주 (pingsaju-server)
- 한 줄 설명: 가입과 결제 없이 연애 사주 풀이를 보여주는 웹 서비스의 API 서버
- 기술 스택: Kotlin 2.4, Spring Boot 4.1(Web MVC, Validation), JDK 21, Gradle(Kotlin DSL), JUnit 5, MockMvc, JaCoCo, PIT, ktlint, GitHub Actions

## 이슈 규칙

- 제목: `[타입] 문제 또는 할 일` (예: `[chore] 클라이언트 기본 설정`, `[검증] 음력 교차검증`)
- 본문: `.github/ISSUE_TEMPLATE/task.md`의 섹션을 그 순서대로 쓴다.

## 커밋 규칙

- 형식: `type: 설명` (feat, fix, docs, chore, refactor, test), 한 커밋에 한 가지 변경
- 언어와 문체: 한국어, 명사형 끝맺음(~ 추가, ~ 수정)
- 본문 사용 여부: 쓰지 않음
- AI 공동 저자 표기 여부: 표기하지 않음

## 브랜치 규칙

- 기본 브랜치: develop
- 배포 브랜치: main. 배포할 때만 develop을 main에 머지한다.
- 작업 브랜치는 develop에서 따고, develop으로 PR을 올린다.
- 작업 브랜치 이름 형식: `<type>/<이슈 번호>-<영문 kebab-case 설명>`

## PR 규칙

- 제목 형식: `[type] 설명 - #이슈번호`
- 본문에 꼭 들어갈 항목: `.github/PULL_REQUEST_TEMPLATE.md`의 양식을 따르고 `closes #이슈번호`를 적는다.
- 검사: 제목, 브랜치 이름, 본문, 커밋 메시지는 CI의 `pr-rules`가 자동으로 검사한다. `node scripts/check-pr.mts`로 실행하며 규칙은 `scripts/pr-rules.mts`에 있다.

## 검증 명령

- `./gradlew check`: ktlint 검사, 단위 테스트와 API 테스트(JUnit 5, MockMvc), 커버리지 기준(줄 95%, 분기 90%)을 한 번에 검사한다. 커버리지 대상은 `build.gradle.kts`의 `coverageTargets`에 적는다.
- `./gradlew ktlintFormat`: 코드 스타일 자동 정리
- `./gradlew pitest`: 뮤테이션 테스트(PIT). 점수가 80 미만이면 실패한다. 대상은 `build.gradle.kts`의 `pitest.targetClasses`에 적는다.
- `./gradlew bootRun`: 서버 실행(포트 4000)
- 로직이 담긴 코드를 새로 만들면 단위 테스트를 같이 쓰고, 커버리지 대상과 뮤테이션 테스트 대상에 추가한다.
- API를 새로 만들면 MockMvc로 요청과 응답을 확인하는 테스트를 추가한다.

## API 규칙

- 명세: https://claude.ai/artifact/7LwvMFhgRkdEkK2E8gaQW3
- 주소는 `/v1/`로 시작한다.
- 오류는 `{ error: { code, message, fields? } }` 모양으로 보낸다. 새 오류는 `common/ApiException.kt`의 `companion object`에 추가한다.
- 입력 검증은 Bean Validation(`@Valid`, `@field:` 제약)으로 한다. 틀린 칸 이름은 `fields`에 담긴다.
- 비밀값(API 키, 웹훅 주소)은 `.env`에만 두고 `application.properties`에서 `${이름}`으로 읽는다. 커밋하지 않는다.

## 코드 스타일

- 불필요한 주석을 쓰지 않는다.
- 기능마다 `com.pingsaju.server.<기능>` 패키지로 나눈다.
- 두 번째 사용처가 생기기 전에는 공용 코드로 빼지 않는다.

## 하지 말 것

- 확인받지 않고 커밋하지 않는다.
