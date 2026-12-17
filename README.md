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
O serviço identity possui persistência de contas, mas ainda não oferece autenticação, cadastro ou emissão de tokens. Não utilize a base como sistema pronto.
