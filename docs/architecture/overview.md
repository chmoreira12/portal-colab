# Arquitetura proposta
Monorepo, Java 21/Maven, Spring Boot MVC, Security, JPA, Validation, Actuator, Flyway, PostgreSQL. Angular/TypeScript/SCSS com rotas e formulários reativos. JWT assinado, BCrypt e validação de tokens em cada serviço. Gateway centraliza rotas, não substitui autorização local.

| Serviço | Responsabilidade |
|---|---|
| identity-service | Contas, credenciais, papéis e emissão de token |
| employee-service | Perfis, setores, cargos, equipe, documentos e comunicados |
| request-service | Férias, licenças, decisões, histórico e indicadores |
| notification-service | Consome eventos e persiste notificações |
| api-gateway | Roteamento |

Cada serviço de negócio possui banco lógico próprio, sem acesso direto às tabelas alheias. REST síncrono com timeouts para consultar vínculo e autorização atual; indisponibilidade deve negar operação protegida. Cadastro de conta e perfil entre serviços deve prever falha parcial e repetição segura antes de ativar login. Kafka para eventos REQUEST_CREATED, REQUEST_APPROVED, REQUEST_REJECTED; IDs únicos de evento, consumidor idempotente, publicação confiável a definir antes da integração. Não incluir CPF, dados de saúde ou parecer nos eventos. Redis para consultas não sensíveis (cargos/comunicados), com TTL e invalidação; nunca fonte de autorização. Docker Compose local, GitHub Actions para CI, Jenkinsfile e manifests Kubernetes básicos. Sem Eureka, CQRS ou service mesh inicialmente.

A arquitetura é alvo, não afirmação de implementação.
