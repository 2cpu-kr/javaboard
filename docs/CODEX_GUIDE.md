# Codex 작업 가이드

## 작업 방식
- 한 번에 한 가지 목적의 작업 단위(예: Repository 추가, `site_settings` 시드 로더 구현, 회원 조회 서비스 작성)로 요청
- 기존 `schema.sql`과 `domain` 엔티티의 컬럼/제약/타입을 임의로 깨뜨리지 말 것
- DB 방언 종속 SQL이나 트리거 의존 코드 추가 지양

## 완료 기준
- `./gradlew compileJava` 통과
- 관련 단위/통합 테스트 추가 및 통과
- `spring.jpa.hibernate.ddl-auto=validate` 기준 기동 검증 유지
