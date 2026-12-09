README.md도 읽고 내용을 수정해줘. 부족한 것은 보완하고. 수정하기 전에 방향을 알려주고.

(제안: 사실과 다른 곳 수정 — "백엔드 프로젝트", 메뉴 권한 화면이 "다음 작업"이라는 안내, DB_DESIGN "21개 테이블", MariaDB 이관 주의점 / "API 문서" 절에 섞인 기능 문단을 "주요 기능"으로 묶기 / 빠진 기능(스킨, 포인트, 레벨, 인기글, 출석, 팝업, 메일 인증, 찾기, 스크랩, Turnstile 등) 보완 / 환경변수·.env 작성 규칙은 INSTALL로 / 오래된 schema.sql baseline 안내 삭제 / 기여·보안 신고·라이선스 절 추가. LICENSE 파일이 없어 라이선스 선택 요청 — Apache-2.0 추천)

라이센스는 apache-2.0, 자바와 같은 라이센스라고 언급해줘

(참고: Java(OpenJDK)는 Apache-2.0이 아니라 GPLv2 + Classpath Exception이라 "자바와 같은 라이선스"는 사실과 달라, javaboard가 쓰는 Spring Framework·Spring Boot와 같은 라이선스라고 적음)

사용자 결정:
- 라이선스 Apache License 2.0, LICENSE 파일 추가
- README를 제안한 방향(구조 정리·사실 수정·빠진 기능 보완·기여·보안 신고·라이선스)으로 수정

--- 답변, Claude Opus 5.5 (Claude Code)

## 제안하고 반영한 것
- "자바와 같은 라이선스" 문구는 사실이 아니어서(OpenJDK는 GPLv2 + Classpath Exception) "Spring Framework·Spring Boot와 같은 라이선스"로 적음
- LICENSE는 시스템의 원문(`/usr/share/common-licenses/Apache-2.0`, apache.org 원문과 같은 MD5 3b83ef96…)을 그대로 복사
- 환경변수 전체 표는 INSTALL 4.2 한 곳에만 두고 README에는 DB 3개와 링크만(겹침 제거)
- 관리자 OTP 절은 전에 "README에도 자세히" 요청하셔서 그대로 둠
- 기능 설명은 코드·FEATURES.md에서 확인한 것만 씀(스킨 8종은 `BoardSkin` 빈 8개로 확인)

## 변경 내용
- 소개: "백엔드" → 사이트 화면과 관리자 화면이 함께 있는 커뮤니티 게시판 사이트, 주요 특징 4줄, 현재 상태(개발 중 0.0.1-SNAPSHOT), 목차
- 기술 스택: Spring Security 7, Thymeleaf 3.1, Tailwind 3.4, Tiptap 3, Flyway 11, Spring Session JDBC, Gradle, H2·Playwright, 선택 Redis·Turnstile·SMTP. DB 이관 때 PostgreSQL 전용(파티션 V26·V30, pg_trgm V35) 대체 필요
- 설치: 5단계 요약(빈 DB, `cp .env.bak .env`, 첫 관리자), 빠른 시작
- 환경변수: DB 3개만, 나머지는 INSTALL 4.2·4.1 링크, 저장 시간대 주의, 스키마는 마이그레이션만
- 주요 기능(새 절): 회원 / 게시판(스킨 8종, 글쓰기, 댓글·투표·신고·스크랩·인기글, 검색, 작성 제한·금지어) / 사이트 운영(설정, 배너·팝업, 통계, 메일, DB 파티션, custom 폴더) / 보안(로그인 분리, OTP, 로그인 차단 규칙, IP·이메일 도메인·봇 차단·Turnstile, 감사 로그 4종, CSP, 환경변수 비밀값, IPv4)
- SNS 로그인 설정: 작성 규칙을 INSTALL 4.1 링크로, 운영 콜백 예와 운영 전환 전 키 발급, 운영 재시작 명령
- 관리자 화면(새 절): 대시보드, 메뉴 권한은 관리자 관리의 "메뉴 권한" 화면(예전 "다음 작업·API로" 안내 삭제), 메뉴 관리, 권한 관리, 감사 로그 4종, 회원 메뉴
- API(새 절): Swagger(운영에서 꺼짐), 권한, 세션·HTTP Basic(OTP 관리자는 불가), CSRF 헤더, 설정 API 예, 감사 기록 범위
- 삭제: 오래된 `schema.sql` baseline 안내, 기능별 긴 문단(내용은 주요 기능과 docs/FEATURES.md에 있음)
- 문서 안내: 대상별 표로, 잘못된 "21개 테이블" 표기 삭제, 문서 고치는 규칙
- 기여, 보안 문제 신고(공개 이슈 금지, 비공개 신고), 라이선스(Apache-2.0 요약, Tiptap·ProseMirror MIT 포함 안내)
- 새 파일 `LICENSE`

## 재사용한 공통 코드
- 없음(문서 작업). SNS·OTP·테스트 절은 기존 내용을 그대로 옮기고 필요한 줄만 고침

## 새로 분리한 공통 코드
- 없음

## 변경 파일
- 새 파일: `LICENSE`, `docs/prompts/2026-12-09-readme-review.txt`
- 고친 파일: `README.md`, `docs/prompts/README.md`

## 테스트
- 코드 변경이 없어 테스트는 실행하지 않음
- 기술 스택 버전은 `./gradlew dependencies`로 확인(Hibernate 7.1.8, Spring Security 7.0.0, Thymeleaf 3.1.3, Flyway 11.14.1), 편집기 번들 라이선스는 `node_modules`의 package.json(MIT)으로 확인
- 다른 문서가 가리키는 README 절("SNS 로그인 설정", "설치")이 그대로 있는지 확인

## 남은 일·확인하지 못한 것
- GitHub 저장소의 비공개 보안 신고(Security 탭)가 켜져 있는지 확인하지 못함(저장소 설정에서 켜야 함)
- NOTICE 파일·소스 파일 머리 라이선스 표기는 넣지 않음(필수 아님, 필요하면 결정)
- 배포 jar에 들어가는 의존 라이브러리 라이선스 목록은 정리하지 않음
- docs/DB_DESIGN.md의 테이블 수(40개) 등 다른 문서의 오래된 내용은 이번 범위 밖
