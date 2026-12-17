# Portal Colab

Portal corporativo de autoatendimento para portfólio, independente do Portal do Colaborador anterior.

Stack planejada: Java 21, Spring Boot, Angular, microsserviços, REST, Kafka, PostgreSQL, Redis, Flyway, Docker, Jenkins, GitHub Actions e Kubernetes.

## Documentação
- [Instruções para agentes](AGENTS.md)
- [Arquitetura](docs/architecture/overview.md)
- [Regras de negócio](docs/business-rules/requirements.md)
- [Estado atual](docs/continuity/current-state.md)

Projeto em construção. Somente dados fictícios.

## Execução local da base
Pré-requisitos: Java 21, Maven 3.9+, Docker e Docker Compose v2.
```bash
cp .env.example .env
# Edite .env e defina POSTGRES_PASSWORD antes de executar.
docker compose up -d --wait
set -a
source .env
set +a
mvn -pl backend/identity-service spring-boot:run
```
Em outro terminal: `curl http://localhost:8081/actuator/health`.
Para testes: `mvn -B -ntp verify` (Docker ativo para Testcontainers; banco de teste isolado).
Para parar a infraestrutura: `docker compose down`. A opção `-v` apaga os dados locais.
O Compose fornece PostgreSQL, Redis e Kafka para desenvolvimento, com portas publicadas apenas no localhost. Os quatro bancos locais usam a mesma credencial por simplicidade; produção exigiria usuários separados e configuração segura. O script de criação de bancos roda apenas na primeira inicialização do volume.
O serviço identity possui persistência, login JWT e troca de senha. O cadastro administrativo integrado ainda não existe. Não utilize a base como sistema pronto.

## Autenticação local
Antes de iniciar o Identity Service, preencha PORTAL_JWT_SECRET no .env (gere com `openssl rand -base64 32`). Opcionalmente configure PORTAL_ADMIN_EMAIL e PORTAL_ADMIN_PASSWORD (12 caracteres no mínimo, até 72 bytes UTF-8) para criar o administrador inicial. O bootstrap não redefine a senha de contas existentes; remova as credenciais de bootstrap depois de criar o administrador. Nunca publique o .env.

- POST /api/auth/login: JSON com email e password; retorna accessToken, tokenType e passwordChangeRequired.
- POST /api/auth/change-password: Authorization: Bearer TOKEN; JSON com currentPassword e newPassword; retorna novo token.
- Token temporário: escopo password:change, sem papel, validade 5 minutos. Token normal: portal:access, papel ADMIN/MANAGER/COLLABORATOR, validade 15 minutos.
- A versão de credencial é validada no endpoint de troca de senha para impedir reutilização de token antigo. Serviços futuros devem verificar escopo, papel e estado atual da conta para operações protegidas; não há revogação global implementada ainda.
- HS256 com segredo local compartilhável apenas entre serviços confiáveis; evolução para chaves assimétricas é possível. Não usar credenciais reais ou publicar serviços diretamente na internet nesta etapa.
