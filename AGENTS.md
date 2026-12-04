# AGENTS.md — javaboard 작업 규칙

## 역할 분담
- 설계, 스키마, 도메인 정책, 작업 범위 결정은 협의 후 반영합니다.
- 코드 작성, 수정, 테스트 및 빌드 확인은 이 저장소 기준으로 수행합니다.

## 핵심 제약 및 원칙
1. 루트 패키지 및 구조: 루트 패키지는 com.javaboard이며, 엔티티는 com.javaboard.domain.*에 위치합니다.
2. 스키마 및 엔티티 보존: 스키마의 유일한 기준은 Flyway 마이그레이션(src/main/resources/db/migration)입니다. 마이그레이션과 domain 엔티티의 컬럼명, 제약조건, 타입을 임의로 변경하지 마세요. 필요한 변경은 먼저 협의 후 새 버전의 마이그레이션으로 반영하고, 적용된 마이그레이션은 수정하지 않습니다.
3. DB 이관 호환성: PostgreSQL에서 MariaDB/MySQL로 이관할 수 있도록 @GeneratedValue(strategy = GenerationType.IDENTITY)를 유지하고, 특정 DB 방언 종속 문법이나 트리거 의존 로직을 넣지 마세요.
4. 감사 필드: created_at, updated_at은 엔티티의 @PrePersist / @PreUpdate로 관리합니다.
5. 작업 단위: 한 번에 너무 넓은 범위(예: 전체 CRUD + 컨트롤러 + 보안 설정 한 번에)를 바꾸지 말고, 요청한 단위(예: Repository, 시드 로더, 서비스)에 집중하세요.

## 참고 문서
- README.md
- docs/ARCHITECTURE.md
- docs/DB_DESIGN.md
- docs/DOMAIN_RULES.md
