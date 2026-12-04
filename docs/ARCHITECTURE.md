# javaboard 아키텍처 기준

## 기술 스택 및 실행 환경
- Java 25, Spring Boot 4.0.0, Spring Data JPA, Spring Session JDBC (세션 저장소: PostgreSQL)
- 현재 1차 대상 DB: PostgreSQL (`spring.jpa.hibernate.ddl-auto=validate`, `spring.sql.init.mode=never`)
- 스키마 변경: Flyway가 `classpath:db/migration`을 적용한 뒤 Hibernate가 매핑을 검증
- 추후 이관 대상 DB: MariaDB / MySQL

## 패키지 기준
- 루트 패키지: `com.javaboard`
- 도메인 엔티티: `com.javaboard.domain.{member,security,point,audit,analytics,settings}`
- 세션 테이블(`SPRING_SESSION`, `SPRING_SESSION_ATTRIBUTES`): V1 마이그레이션이 만들고 Spring Session JDBC가 사용하며(쿠키 이름 `SESSION`, 30분 유휴 만료), 별도 JPA 엔티티를 두지 않음. 세션이 DB에 있으므로 재시작 후에도 로그인이 유지되고 여러 서버가 세션을 공유함

## 운영 원칙
- 민감한 DB 접속 정보는 환경변수(`SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`)로 주입
- 코드 작성·수정·테스트는 AI 코딩 도구(Claude Code)가 이 저장소 기준으로 수행하고, 스키마·도메인 정책·작업 단위는 설계 문서 기준으로 협의 후 반영
