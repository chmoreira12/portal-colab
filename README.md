# Portal Colab

Portal corporativo de autoatendimento para portfólio, independente do Portal do Colaborador anterior.

Stack planejada: Java 21, Spring Boot, Angular, microsserviços, REST, Kafka, PostgreSQL, Redis, Flyway, Docker, Jenkins, GitHub Actions e Kubernetes.

## Documentação
- [Instruções para agentes](AGENTS.md)
- [Arquitetura](docs/architecture/overview.md)
- [Regras de negócio](docs/business-rules/requirements.md)
- [Estado atual](docs/continuity/current-state.md)

Projeto em construção. Somente dados fictícios.

## Execução completa com Docker Compose

Pré-requisitos: Docker e Docker Compose v2. Não é necessário instalar Java, Maven ou Node.js no host para esta opção.

```bash
cp .env.example .env
# Preencha POSTGRES_PASSWORD, PORTAL_JWT_SECRET e as credenciais de bootstrap.
docker compose -f compose.yaml -f compose.apps.yaml up --build -d --wait --wait-timeout 360
```

Acesse `http://localhost:4200`. O Nginx serve o Angular e encaminha `/api` ao gateway; o gateway também fica acessível localmente em `http://localhost:8080`. Os microsserviços de negócio comunicam-se pela rede interna do Compose. Não execute simultaneamente a opção nativa abaixo, pois as portas locais coincidem.

```bash
docker compose -f compose.yaml -f compose.apps.yaml ps
docker compose -f compose.yaml -f compose.apps.yaml logs -f request-service
docker compose -f compose.yaml -f compose.apps.yaml down
```

O volume PostgreSQL é preservado ao parar. Use `down -v` apenas se realmente desejar apagar os dados. A pilha é destinada a desenvolvimento, não a produção; não publique as portas de infraestrutura.

## Execução local (serviços nativos)
Pré-requisitos: Java 21, Maven 3.9+, Docker, Docker Compose v2 e Node.js 22 (22.18 ou superior).
```bash
cp .env.example .env
# Edite .env e defina POSTGRES_PASSWORD e PORTAL_JWT_SECRET.
# Defina também as credenciais de bootstrap do administrador para o primeiro acesso.
docker compose up -d --wait
set -a
source .env
set +a
mvn -pl backend/identity-service spring-boot:run
```
Aguarde o Identity responder em `http://localhost:8081/actuator/health`. Em quatro terminais separados, a partir da raiz do repositório, carregue as variáveis do .env (`set -a; source .env; set +a`) e execute um serviço por terminal:
```bash
mvn -pl backend/employee-service spring-boot:run
mvn -pl backend/request-service spring-boot:run
mvn -pl backend/notification-service spring-boot:run
mvn -pl backend/api-gateway spring-boot:run
```
Em outro terminal:
```bash
cd frontend/portal-colab-web
npm install
npm start
```
Acesse `http://localhost:4200`. O proxy encaminha as chamadas /api ao gateway na porta 8080. Use somente dados fictícios. Para checagem do frontend: `npm test` e `npm run build`. Para testes do backend: `mvn -B -ntp verify` (Docker ativo para Testcontainers; banco de teste isolado).
Para parar a infraestrutura: `docker compose down`. A opção `-v` apaga os dados locais.
O Compose fornece PostgreSQL, Redis e Kafka para desenvolvimento, com portas publicadas apenas no localhost. Os quatro bancos locais usam a mesma credencial por simplicidade; produção exigiria usuários separados e configuração segura. O script de criação de bancos roda apenas na primeira inicialização do volume.
A base inclui login, cadastro administrativo integrado, perfil/equipe, requerimentos, decisões, notificações Kafka, dashboards, relatório gerencial, calendário pessoal, comunicados e documentos PDF internos (até 5 MiB). O administrador pode alterar setor e cargo e consultar o histórico de operações administrativas do Employee Service. Use apenas PDFs fictícios/confiáveis: não há análise antivírus. Não utilize como sistema pronto para produção.

## Autenticação local
Antes de iniciar o Identity Service, preencha PORTAL_JWT_SECRET no .env (gere com `openssl rand -base64 32`). Opcionalmente configure PORTAL_ADMIN_EMAIL e PORTAL_ADMIN_PASSWORD (12 caracteres no mínimo, até 72 bytes UTF-8) para criar o administrador inicial. O bootstrap não redefine a senha de contas existentes; remova as credenciais de bootstrap depois de criar o administrador. Nunca publique o .env.

- POST /api/auth/login: JSON com email e password; retorna accessToken, tokenType e passwordChangeRequired.
- POST /api/auth/change-password: Authorization: Bearer TOKEN; JSON com currentPassword e newPassword; retorna novo token.
- Token temporário: escopo password:change, sem papel, validade 5 minutos. Token normal: portal:access, papel ADMIN/MANAGER/COLLABORATOR, validade 15 minutos.
- A versão de credencial é validada no endpoint de troca de senha para impedir reutilização de token antigo. Os serviços de negócio consultam /api/auth/me para verificar escopo, papel e estado atual da conta nas operações protegidas; não há refresh token. A sessão frontend é mantida somente em memória.
- HS256 com segredo local compartilhável apenas entre serviços confiáveis; evolução para chaves assimétricas é possível. Não usar credenciais reais ou publicar serviços diretamente na internet nesta etapa.

## Verificação automatizada e CI

O GitHub Actions executa testes e build Maven/Angular, verifica a configuração do Compose e constrói e inicializa a pilha completa em um ambiente descartável. O script `scripts/e2e.py` utiliza Python 3 sem dependências externas e chama as APIs reais através do Nginx e do gateway. Ele altera a senha inicial do administrador, cria contas fictícias e modifica dados: use-o **somente** em uma pilha nova e descartável, com credenciais de bootstrap próprias desse ambiente.

O `Jenkinsfile` oferece a mesma verificação em um agente Linux isolado com Java 21, Maven, Node 22, Docker/Compose v2, Python 3 e OpenSSL. Gera credenciais descartáveis, executa os testes e encerra a pilha removendo somente seus volumes. A execução em um servidor Jenkins ainda precisa ser validada. O teste de API não automatiza cliques no navegador.
