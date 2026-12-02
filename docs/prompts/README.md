# 프롬프트 히스토리 관리 가이드

이 디렉터리는 javaboard 프로젝트 개발 과정에서 사용된 AI 프롬프트와 작업 기록을 관리하는 공간입니다.

## 1. 파일 명명 규칙
- prompts.txt: 현재 진행 중이거나 최근 작성 중인 프롬프트 텍스트
- NNN-주제.md: 단계별 프롬프트 및 실행 결과 기록 (예: 001-site-setting-init.md)

## 2. 프롬프트 표준 기록 양식
매 작업마다 아래 형식을 복사하여 사용합니다.

[날짜] 작업명
- 작업 목표: 
- 담당 AI: OpenAI GPT-4o / Codex (via OpenCode)

### 프롬프트
(실제 OpenCode에 입력한 프롬프트 전문)

### 실행 결과 및 검증
- 생성/수정 파일:
- 빌드/테스트 명령어: ./gradlew compileJava compileTestJava
- 상태: 성공 / 실패 / 재시도

## 3. 작업 및 복구(Rollback) 절차
1. 프롬프트 작성: VS Code Insiders에서 프롬프트를 작성하여 prompts.txt에 저장합니다.
2. OpenCode 실행: OpenCode 앱 또는 CLI에서 prompts.txt 내용을 기반으로 작업을 요청합니다.
3. 검증: WSL 우분투 터미널에서 `./gradlew compileJava compileTestJava`를 실행합니다.
4. 문제 발생 시:
   - `git reset --hard HEAD` 명령으로 코드 변경사항을 취소합니다.
   - prompts.txt에서 실패한 원인을 보완해 프롬프트를 수정하고 다시 실행합니다.
5. 완료 후 커밋: 코드 작업이 정상 검증되면 문서와 함께 Git에 커밋합니다.

## 4. Local Environment Setup (.env)
새 로컬 PC에서 기동 시 `~/javaboard/.env` 파일을 작성해야 합니다.

```bash
cat << 'EOF' > .env
SPRING_DATASOURCE_URL=jdbc:postgresql://127.0.0.1:5432/app_db
SPRING_DATASOURCE_USERNAME=app_user
SPRING_DATASOURCE_PASSWORD=실제_DB_비밀번호
EOF


## 1. 완료된 핵심 작업 (Completed)
- [x] Spring Boot 4.0 / Java 25 환경 구성
- [x] Flyway 도입 및 V1__init_schema.sql 적용 완료
- [x] Swagger UI 연동 확인 완료
- [x] SiteSetting 관리자 GET/PUT REST API 구현 완료
- [x] DeepSeek 리뷰 반영 1탄: 클래스 레벨 Security, settingKey/valueType 검증, description 보존
- [x] DeepSeek 리뷰 반영 2탄: RestExceptionHandler 전역 예외 처리 및 ProblemDetail 도입
- [x] DeepSeek 리뷰 반영 3탄: ResponseEntityExceptionHandler 상속 전환, settingKey 소문자 정규화, 500 예외 방어
- [x] DeepSeek 리뷰 반영 4탄: 401/403 Security 예외 ProblemDetail 통일, settingValue 1만자 제한 및 description null 정규화 (총 30개 테스트 PASS)
- [x] SiteSetting PUT API 감사 로그(Audit Log) 연동 및 트랜잭션 롤백 보장 구현 (총 32개 테스트 PASS)
- [x] DB 기반 운영 계정 연동(users & admin_users, BCrypt 해시, is_active 차단) 및 감사 로그 FK 매핑 완비 (총 37개 테스트 PASS)
- [x] Admin Web UI 구축 (사이트 설정 목록 조회, 추가/수정 폼, CSRF 자동 첨부, ProblemDetail 에러 처리, 총 39개 테스트 PASS)
- [x] 인증/인가 실패(401/403/로그인 실패) 감사 로그 확장 (REQUIRES_NEW 독립 트랜잭션, 민감 정보 제외, 총 42개 테스트 PASS)

## 2. 현재 상태 (Current Architecture State)
- DB: PostgreSQL (`app_db`) - Flyway v1 적용 완료
- Security: ROLE_ADMIN 기반 접근 제어 및 401/403 ProblemDetail 표준화 완료
- Exception: RestExceptionHandler & Security Handlers (RFC 7807 ProblemDetail 규격 100% 통일)
- API Module: SiteSetting Admin REST API & 운영 보안/감사 체계 구축 완전 통과 (Production Ready)
- Audit: admin_access_logs 성공 이력 및 실패 이력(REQUIRES_NEW) 무결성 기록 완비
- Web UI: 관리자 전용 사이트 설정 관리 화면 구축 완료
- Total Quality Gate: 42개 단위/통합 테스트 전원 통과, Production Ready 완비
- Active Task: 실제 관리자 계정 로그인 검증 및 다음 관리자 모듈 개발
