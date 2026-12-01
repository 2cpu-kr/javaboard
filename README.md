# javaboard

Java 25 및 Spring Boot 4.0.0 기반 커뮤니티/게시판 백엔드 프로젝트입니다.
개발은 PostgreSQL 기준으로 진행하며, 추후 MariaDB/MySQL 이관을 고려해 표준 JPA 매핑과 환경변수 기반 구성을 유지합니다.

## 기술 스택
- Java 25, Spring Boot 4.0.0, Spring Data JPA (Hibernate 7.1.8)
- Spring Session JDBC + Redis
- Database: PostgreSQL (1차), MariaDB / MySQL (이관 대상)

## 환경변수 및 실행
src/main/resources/application.yml은 아래 환경변수를 사용합니다.

- SPRING_DATASOURCE_URL (기본값: jdbc:postgresql://127.0.0.1:5432/app_db)
- SPRING_DATASOURCE_USERNAME (기본값: app_user)
- SPRING_DATASOURCE_PASSWORD

기동 및 스키마 검증(ddl-auto=validate) 테스트:

SPRING_DATASOURCE_PASSWORD=your_password ./gradlew bootRun --args='--spring.main.web-application-type=none'

## API 문서

DB를 준비한 뒤 웹 모드(`./gradlew bootRun`)로 기동하면 [Swagger UI](http://localhost:8080/swagger-ui.html)에서
문서를 볼 수 있습니다. OpenAPI JSON은 `/v3/api-docs`에 있습니다. `SiteSetting`은 Schemas에 표시되며,
사이트 설정 API 엔드포인트나 저장된 설정값을 노출하지 않습니다.

## 문서 안내
- AGENTS.md: 코딩/작업 원칙 및 Codex 협업 가이드
- docs/ARCHITECTURE.md: 아키텍처 및 패키지 구조
- docs/DB_DESIGN.md: 17개 테이블 설계 및 DB 이관 기준
- docs/DOMAIN_RULES.md: 도메인 핵심 규칙
