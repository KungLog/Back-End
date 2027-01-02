# 쿵로그 MVP API 목록 · FE·BE 공동 검토 초안

이 문서는 컨벤션 v1.9와 기능 명세·요구사항 v0.4를 기준으로 작성했다. C1~C3와 공통 오류 응답은 확정했다. B1~B7의 경로, DTO 세부 필드, 추가 오류 코드와 운영 수치는 검토 중이다. 팀 합의 후 [OpenAPI 원본](openapi.yaml)의 커밋을 기준으로 구현한다.

| 기준 문서 | 적용 내용 |
| --- | --- |
| [API First와 REST 계약](https://github.com/KungLog/Convention/blob/main/docs/conventions/api.md) | `/api/v1`, OpenAPI, 공통 오류와 모의 서버 |
| [기능 명세 v0.4](https://github.com/KungLog/Convention/blob/main/docs/specifications/functional-specification.md) · [요구사항 v0.4](https://github.com/KungLog/Convention/blob/main/docs/specifications/requirements.md) | 화면 흐름과 수용 조건 |
| [저장 정책](https://github.com/KungLog/Convention/blob/main/docs/policies/storage.md) · [ADR-011](https://github.com/KungLog/Convention/blob/main/docs/decisions/ADR-011-relative-and-restore.md) | 기기 우선 저장, 참고 판정 보존, 빈 DB 최소 복원 |

## 공통 응답 · 확정

[Convention #2](https://github.com/KungLog/Convention/issues/2) · [기준 문서](https://github.com/KungLog/Convention/blob/4c542ec/docs/conventions/api.md) · [공통 오류 결정](https://github.com/KungLog/Back-End/issues/6#issuecomment-8284425586)

| 기준 | 서버 응답 | FE 동작 |
| --- | --- | --- |
| C1 성공 본문 | API별 DTO를 최상위에 직접 반환 | 해당 DTO로 파싱 |
| C2 일반 목록 0건 | 200과 `[]` | 빈 목록 표시 |
| C3 커서 목록 | 200과 목록 필드 및 필수 `nextCursor`. 빈 결과 예시는 `{"items":[],"nextCursor":null}` | 마지막 페이지와 빈 페이지에서 `nextCursor`가 null이면 추가 조회 종료 |
| 204 | 본문 없이 반환하고 OpenAPI에서 `content` 생략 | 파싱 생략 |

C3에서 마지막 페이지에 항목이 있어도 `nextCursor`는 null이다. 위 예시는 공통 규칙만 보여 준다. 복원 전용 필드와 페이지 크기는 B7 검토 대상이다.

오류 본문은 `code`, `message`, 서버 발급 `requestId`가 필수다. 사용자가 수정할 수 있는 입력이 있는 400에서만 `fieldErrors`를 선택적으로 제공한다. 그 외에는 키를 생략한다. FE는 HTTP 상태와 `code`로 분기하고 알 수 없는 코드는 작업에 맞는 기본 안내를 표시한다. 네트워크 실패는 HTTP 오류와 구분한다.

## API 목록

표의 경로 앞에 `/api/v1`을 붙인다.

| 메서드 | 경로 | 기능 | 접근 또는 요청 조건 | 정상 응답 |
| --- | --- | --- | --- | --- |
| GET | `/terms` | A103 약관 | 공개 | 200 현재 약관 |
| POST | `/auth/challenges` | A101·A102 인증 준비, A107 재인증 | 로그인 공개, 탈퇴는 활성 세션 | 201 단기 챌린지 |
| POST | `/auth/sessions` | A101·A102·A106 로그인 | 카카오 또는 Apple SDK 인증 증명 | 200 인증·가입 대기·전환 대기 |
| POST | `/registrations` | A103 가입 및 동의 | 가입 토큰, 최신 약관, 필수 3개 동의 | 201 회원·세션·동의 이력 |
| POST | `/auth/session-transfers` | A106 기기 전환 | 전환 토큰, 사용자 확인 | 200 새 세션 |
| POST | `/auth/token-refreshes` | A106 토큰 갱신 | 현재 기기 리프레시 토큰 | 200 새 토큰 쌍 |
| DELETE | `/auth/sessions/current` | A107 로그아웃 | 활성 세션 | 204 |
| GET | `/auth/device-status` | A106·A107 세션·탈퇴 상태 | 기기 상태 전용 토큰 | 200 세션 상태 또는 탈퇴 상태 |
| POST | `/account-deletions` | A107 탈퇴 접수 | 활성 세션, 소셜 재인증, 최종 확인 | 202 처리 상태 |
| GET | `/backup-settings` | A108 백업 범위 확인 | 활성 세션 | 200 현재 설정 및 세대 |
| PUT | `/backup-settings` | A108 최초 확인·해제·재활성화 | 활성 세션, 설정 버전 | 200 저장한 설정 |
| PUT | `/backup-records/{recordId}` | A108 백업 및 B205 기록 수정 동기화 | 활성 세션, 백업 켜짐, 현재 세대 | 201 신규, 200 수정·동일 재전송 |
| DELETE | `/backup-records/{recordId}` | A108·B205 개별 백업 삭제 | 활성 세션, 현재 세대 | 204 |
| DELETE | `/backup-records` | A108 전체 서버 백업 삭제 | 활성 세션, 별도 사용자 확인, 현재 세대 | 200 백업 끔·새 세대 |
| GET | `/backup-records` | A108·E-22 동일 계정 최소 복원 | 활성 세션, 앱이 빈 DB 조건 확인 | 200 복원 목록 또는 빈 목록 |

Flutter는 집 정보·권한 온보딩, 측정·참고 판정, 기록 목록, 성장·리포트, PDF, 마음 풀기, 주간 알림을 기기에서 처리한다. 서버에 전달하는 기록 변경은 A108 백업 API를 사용한다. 기존 Actuator 헬스 체크는 인프라용 경로다.

## 리뷰할 흐름

### 인증과 탈퇴 · A101~A107

1. 가입 전에는 회원을 생성하지 않는다. 필수 약관 3개와 선택 마케팅의 값·버전·서버 시각을 가입 시 저장한다. Apple은 iOS, 카카오는 Android와 iOS에서 사용한다. 제공자 이메일이 같아도 계정을 합치지 않는다.
2. 다른 기기 로그인은 확인을 받은 뒤 기존 세션 폐기와 새 세션 발급을 함께 처리한다. 취소하면 전환 호출을 생략한다. 보호 API는 활성 세션을 대조한다. FE는 갱신을 한 요청으로 합치고, 갱신 응답 유실 시 같은 리프레시 토큰을 자동 재전송하지 않는다.
3. 탈퇴 접수 후 일반 API를 즉시 차단한다. 별도로 발급한 상태 전용 토큰으로 응답 유실 또는 이전 기기 재연결을 처리하는 안을 제안한다. 상태 토큰은 연결된 계정의 상태만 확인하고, 목록 조회·갱신·삭제 요청에 사용할 수 없다. 토큰을 잃거나 만료됐을 때는 기존 기기 데이터를 보존한다. 서버 삭제 확인과 현 기기 정리까지 끝나야 완료 UI를 표시한다.

### 백업과 최소 복원 · A108

1. 기본 켜짐 안내 후 사용자가 범위를 확인하기 전에는 서버가 신규 업로드를 받지 않는다. 끄더라도 기존 사본은 유지한다. 꺼짐 상태에서도 명시적인 개별 삭제를 처리한다.
2. 신규·수정·삭제는 소유자를 서버 세션에서 판단한다. 동일 ID·버전·본문의 PUT은 동일 결과다. 과거 버전과 삭제 이력에 막힌 PUT은 409이며 FE가 임의로 버전을 올려 다시 보내지 않는다. 기록의 발생 시각과 측정 원본은 고정한다. 종류가 달라져도 편집은 원래 측정 방식과 저장된 기준을 사용한다. 미확정 종류를 보완할 때는 당시 적용할 수 있었던 기준의 존재를 확인한다.
3. 전체 서버 삭제는 백업 설정을 끄고 세대 값을 증가시킨다. 재활성화 후에는 확인 화면을 거쳐 현재 로컬의 미삭제 기록으로 새 전송 작업을 만들고 새 세대에 붙인다. 이전 큐의 요청에 세대 값만 바꿔 다시 보내면 안 된다. 세대 변경을 확인한 개별 삭제 작업은 서버 사본의 유무와 현재 기기 기록 상태에 따라 재확인한다.
4. 복원 조회에는 계정 ID가 없다. 앱이 동일 계정의 DB를 열 수 있고 기록이 비어 있는지 먼저 확인한다. 키 분실로 열 수 없는 DB는 빈 것으로 간주하지 않는다. SDK 재인증, 세션 종료, 커서 오류, 페이지 조회 실패가 나면 수신 데이터를 적용하기 전에 중지한다. 쓰기 직전에 세션·빈 상태·삭제 대기를 재확인하고 한 로컬 트랜잭션으로 기록을 반영한다. 미전송분, 털어놓기, 집 정보 원문, 신청인 정보, 원본 음성, PDF, 레벨, DB 파일과 키는 복원 대상에서 제외한다. 성장과 리포트 집계는 복원 뒤 앱에서 갱신한다.

## 데이터와 오류 규칙

- JSON 키는 `lowerCamelCase`, 시점은 UTC의 ISO 8601 `Z` 문자열, `timeZone`은 당시 IANA 시간대다. `occurredAt`은 측정 시작 또는 수동 발생 시각이다. `createdAt`·`updatedAt`은 기기 기록의 시각이며 수정 충돌 판단은 시계 대신 버전을 사용한다.
- `recordType`은 정상 완료 `completed`, 짧은 측정 `interrupted`, 수동 `manual`이다. 기기 내부의 직접 종료·외부 중단을 `interruptionReason`으로 구분한다. 수동 기록의 `measurement`와 `judgement`는 `null`, 중단의 평균은 `null`이다. 중단 자동 저장만 유형·체감 지속 시간 미입력을 허용한다. 길이 판정은 표시용 초 대신 `durationMs`를 쓴다. API는 수집·판정 로직을 실행하지 않는다.
- 기록의 `method`, `unit`과 적용 기준 버전을 보존한다. 상대 `dBFS`와 보정된 음압 `dBA`는 구분한다. `above`, `ambiguous`, `below`, `pending`은 각각 ‘선 넘은 쿵’, ‘애매해요’, ‘기준 아래’, ‘판정 보류’다. 예시의 측정 숫자는 API 검토용 합성값이다.
- 최초 복원은 `limit` 기본 50, 최대 100으로 제안한다. 정렬은 발생 시각·기록 ID 오름차순이며 마지막 페이지는 `nextCursor: null`이다. 빈 목록은 200 응답이다. `totalCount`와 `snapshotAt`은 준비 화면의 건수와 조회 기준 시점이다. 서버는 매 페이지의 현재 권한과 백업 변경 여부를 확인한다.
- 429에서는 `Retry-After`를 사용한다. 인증 실패와 보류·전환·탈퇴를 구분한다. 네트워크 단절은 HTTP 오류와 분리한다.

| 초안에 추가한 오류 코드 | HTTP | FE 처리 |
| --- | --- | --- |
| `AUTH_SESSION_REPLACED` | 401 | 전환 감지 후 로컬 접근 잠금, 기존 DB·대기열 보존 |
| `AUTH_REFRESH_EXPIRED` | 401 | 갱신 중단 후 재인증, 대기열 보존 |
| `AUTH_REFRESH_REUSED` | 401 | 자동 갱신 중단, 재인증 |
| `ACCOUNT_DELETION_PENDING` | 403 | 일반 요청 중단, 전용 상태 조회 |
| `AUTH_TRANSFER_CHANGED` · `TERMS_VERSION_CHANGED` | 409 | 로그인 다시 시작 또는 최신 약관 다시 조회 |
| `BACKUP_SETTINGS_CHANGED` · `BACKUP_DISABLED` | 409 | 설정 다시 확인 후 전송 조건 판단 |
| `BACKUP_RECORD_DELETED` · `BACKUP_GENERATION_STALE` | 409 | 재전송 중단 후 삭제 이력과 세대 확인 |
| `BACKUP_RESTORE_RESTART` | 409 | 받은 페이지 폐기 후 첫 페이지부터 조회 |

## 결정 위치와 검토 방법

[이슈 #6 색인](https://github.com/KungLog/Back-End/issues/6#issuecomment-8297777618)에서 원문과 검증 사례를 확인한다. 작성자가 방향을 제시하고 FE·BE는 문제가 있는 번호에 재현 조건과 영향을 남긴다. 파일 단위 의견은 [PR #5](https://github.com/KungLog/Back-End/pull/5)에 남긴다. 무응답을 승인으로 간주하지 않는다.

### 확정 기준 · 재논의 제외

- v1.9의 경로·메서드·JSON·시각·PATCH 생략과 null 구분·204를 적용한다. [오류 사전](https://github.com/KungLog/Convention/blob/8b58fe0/docs/errors/README.md)에 따라 입력 오류는 400 INPUT_001, 백업 일시 실패는 503 BACKUP_001, 기록 버전 충돌은 409 BACKUP_002다. AUTH_002는 액세스 토큰 만료에만 쓴다.
- 계정당 활성 세션 하나, 전환 전 확인, 계정 간 격리와 인증 실패 시 기기 데이터 보존을 지킨다. 탈퇴는 서버 처리 확인 없이 완료로 표시하지 않는다.
- 기기 저장이 먼저다. 최초 범위 확인 전 업로드하지 않는다. 끄기는 사본 유지, 전체 삭제는 백업 해제와 기기 원본 유지다. 동일 소유자·기록의 중복 생성과 과거 요청에 의한 덮어쓰기를 막는다. 삭제 우선과 본문 없는 최소 삭제 이력을 유지한다.
- 기록별 전송 범위와 원측정값·당시 기준을 보존한다. 상대 구간 수치는 PoC 대상이다. 복원은 동일 계정의 빈 DB에 미삭제 사본만 적용하며 병합은 제외한다.

### 개별 계약 · 검토 중

| 번호 | 작성자 기본안 | 남은 선택과 경계 사례 |
| --- | --- | --- |
| B1 인증·세션 | 카카오 accessToken, Apple identityToken·authorizationCode와 nonce 검증. 챌린지 만료·재사용 시 재시작. 로그인 성공·가입·전환을 분리하고 약관 변경은 409 후 재동의한다. 식별 가능한 요청은 탈퇴 대기 → 전환 → 토큰 오류 순으로 분기한다. | 챌린지·가입·전환 자격 TTL, 제공자 해제용 자격 보관, 갱신 유실 후 대기 요청 재개, 전환 유실 시 같은 설치 복구, 오프라인 종료 전용 자격의 수명과 만료 후 처리 |
| B2 탈퇴 | 202는 deletionPending만 제안한다. 유실 후 기존 키로 조회하고 active와 notAccepted를 함께 확인한 뒤 재접수한다. 서버 데이터 삭제와 소셜 해제가 끝나면 deleted로 전환하고 기기 정리 실패 시 잠근 채 재개한다. | 키 충돌·보존, 상태 토큰 발급·교체·철회·로그아웃 후 보관·TTL, 이전 기기 분실 복구와 완료 이력, 서버 재시도·운영자 확인 및 FE 재조회 한도 |
| B3 설정 | 계정별 pendingConfirmation·on·off, 설정 version과 범위 scopeVersion을 구분한다. 설정 충돌·응답 유실 시 재조회한다. | 활성화 시 acknowledgedScopeVersion 필수 조건, 범위 변경 재확인, 오프라인 변경 허용 |
| B4 기록 | 13개 키와 명시적 null, recordType별 oneOf를 검토한다. 최초 201, 수정·같은 본문 재전송 200과 Record 반환을 제안한다. | 결측·pendingReason 우선순위, criteria·중단 평균 생략, 종류 보완 시 과거 기준 검증, 금지 필드 처리, 버전 건너뛰기·본문 정규화·별도 키 필요성·충돌 코드 세분화와 해당 기록 중지 |
| B5 삭제 | 미전송 확실 시 호출 생략, 같은 세대에서 사본 부재·중복도 204, 더 높은 버전의 재업로드도 차단하는 안이다. 전체 삭제는 generation 증가와 설정 변경을 함께 처리하고 200과 BackupPolicy를 반환한다. | Tombstone 정리 시점, 개별 삭제 재전송 식별, 전체 삭제 키 충돌·보존·유실 복구, 이전 세대 삭제 재확인과 재활성화 시 새 작업 생성 |
| B6 대기열 | 같은 세대에서는 기록별 직렬 전송, 최신 수정으로 병합, 삭제 우선을 적용한다. | 로컬 삭제와 큐 저장의 트랜잭션·최소 필드, 동시 전송 수, 오류별 재시도 간격·상한, 상태별 건수와 마지막 성공·전체 완료 표시 |
| B7 복원 | 쓰기 전 세션·빈 DB·삭제 대기를 재확인하고 일괄 반영한다. 스냅샷 변경 시 처음부터 조회한다. | 빈 상태 판별, 페이지 크기·정렬·메타데이터, 커서 만료·무효 응답, 페이지 재시도, 임시 저장 한도·취소·앱 종료·롤백, 복원 직후 백업 상태 |

FE·BE 검토 결과와 최종 합의 커밋을 이슈 #6에 기록한 뒤 구현 이슈와 역할을 정한다.

## 명세 검증과 모의 서버

저장소 루트에서 실행한다. OpenAPI 3.0.3 문서를 Swagger Editor에서도 열 수 있다.

```sh
python -m openapi_spec_validator docs/api/openapi.yaml
npx --yes @stoplight/prism-cli@5.16.0 mock docs/api/openapi.yaml --host 127.0.0.1 --port 4010
```

다른 터미널에서 빈 목록과 복원 재시작 응답을 확인한다. Windows PowerShell에서는 `curl.exe`를 사용한다.

```sh
curl -i -H "Authorization: Bearer synthetic-test-value" -H "Prefer: example=empty" http://127.0.0.1:4010/api/v1/backup-records
curl -i -H "Authorization: Bearer synthetic-test-value" -H "Prefer: code=409, example=snapshotChanged" http://127.0.0.1:4010/api/v1/backup-records
```

Prism에는 실제 토큰·개인정보를 넣지 않는다. OpenAPI 예시는 UI와 HTTP 파싱 검토에 사용하고, 인증·중복·동시성은 Spring 구현 뒤 별도로 검증한다.
