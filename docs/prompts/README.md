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
- [x] SiteSetting 관리자 GET API (GET /api/admin/settings) 구현 완료
- [x] SiteSetting 관리자 GET/PUT REST API 구현 완료
- [x] DeepSeek 리뷰 피드백 반영 (Step 1: 클래스 레벨 Security, settingKey/valueType 검증, description 보존)
- [x] DeepSeek 리뷰 피드백 반영 (Step 2: RestExceptionHandler 및 RFC 7807 ProblemDetail 전역 예외 처리 구현)
- [x] DeepSeek 리뷰 피드백 반영 (Step 3: ResponseEntityExceptionHandler 상속 전환, settingKey 소문자 정규화 및 500 예외 방어)

## 2. 현재 상태 (Current Architecture State)
- DB: PostgreSQL (`app_db`) - Flyway v1 적용 완료
- Security: ROLE_ADMIN 기반 엔드포인트 및 클래스 레벨 접근 제어 적용 완료
- Exception: RestExceptionHandler (ResponseEntityExceptionHandler 상속, 400/404/405/406/409/415/500 ProblemDetail) 전역 적용 완료
- API: SiteSetting GET/PUT REST API 26개 통합/단위 테스트 검증 완료
- Active Task: Admin Web UI (실제 화면) 구축 또는 운영 계정/감사 로그(Audit) 연동 준비