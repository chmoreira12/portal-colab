# Portal Colab

Portal corporativo de autoatendimento para portfólio, independente do Portal do Colaborador anterior.

Stack: Java 21, Spring Boot, Angular, microsserviços, REST, Kafka, PostgreSQL, Redis, Flyway, Docker, Jenkins, GitHub Actions e Kubernetes.

## Documentação
- [Instruções para agentes](AGENTS.md)
- [Arquitetura](docs/architecture/overview.md)
- [Regras de negócio](docs/business-rules/requirements.md)
- [Estado atual](docs/continuity/current-state.md)
- [Contrato OpenAPI das 37 operações públicas](docs/openapi.yaml)

## Demonstração local com três perfis

Use somente dados fictícios. Tenha Python 3.9+, Docker e Docker Compose v2 com suporte a `--wait`. Libere as portas 4200, 8080, 5432, 6379 e 9092 antes de iniciar. Se a pilha normal já estiver rodando, pare-a sem remover volumes. Na raiz do repositório, execute

```bash
python3 scripts/demo.py
```

A primeira execução compila as imagens, cria o projeto Compose `portal-colab-demo` e prepara os dados pela API. Acesse [o portal](http://127.0.0.1:4200) com as credenciais exibidas no terminal. Guarde o arquivo local `.env.demo` em sigilo. O script já conclui a troca inicial de senha. Se trocar uma senha pela interface, o arquivo não é atualizado automaticamente.

Em uma **demonstração nova**, use as contas fictícias abaixo. As senhas são públicas e só devem ser usadas na demonstração em loopback. Não exponha a pilha à rede nem reutilize essas senhas. O banco, a chave JWT e o bootstrap continuam com valores aleatórios.

| Perfil | Login | Senha |
| --- | --- | --- |
| Administrador | `admin@example.test` | `admin-portal` |
| Gerente | `gerente@example.test` | `gerente-portal` |
| Colaborador | `colaborador@example.test` | `colaborador-portal` |

Se já tiver uma demonstração, o script preserva o banco e as senhas anteriores. Consulte `python3 scripts/demo.py accounts` em um terminal privado. Para usar as novas senhas sem perder dados, altere-as pelo portal em cada conta. O comando `check` e a medição de leituras utilizam as senhas do arquivo local.

1. Entre como **colaborador**, abra o histórico e consulte o parecer da solicitação rejeitada. Confira as férias aprovadas no calendário, avançando um mês se necessário.
2. Em outra aba, entre como **gerente**. Abra os recebidos e decida o pedido pendente da equipe com um parecer. Volte à aba do colaborador e consulte o histórico e as notificações. A entrega via Kafka pode levar alguns segundos.
3. Como **administrador**, analise o pedido do gerente. Publique um comunicado ou um PDF fictício e consulte a auditoria. Confira a publicação na conta do colaborador.

```bash
python3 scripts/demo.py accounts  # mostra as credenciais iniciais
python3 scripts/demo.py down      # preserva o PostgreSQL
python3 scripts/demo.py           # reinicia sem repetir a carga inicial
python3 scripts/demo_load.py      # 60 leituras locais com quatro clientes
```

O comando `python3 scripts/demo.py check` confere o cenário inicial e pode falhar depois que você decidir pedidos ou alterar senhas. A medição de leituras serve para comparar execuções locais. Ela não estima capacidade de produção.

**Para descartar os dados da demonstração**, use `python3 scripts/demo.py reset --confirm`. Isso remove os volumes do projeto de demonstração, as credenciais e o marcador de inicialização. Se a carga inicial for interrompida depois de criar contas, descarte a demonstração incompleta antes de recomeçar. A pilha normal usa outro projeto e volume, mas compartilha as imagens locais.

## Consultar a API

Importe `docs/openapi.yaml` no seu cliente de API. Para consultar a documentação com Swagger UI em modo de leitura, execute na raiz e abra [a documentação local](http://127.0.0.1:8085). Use Ctrl+C para encerrar.

```bash
docker run --rm -p 127.0.0.1:8085:8080 \
  -v "$PWD/docs/openapi.yaml:/spec/openapi.yaml:ro" \
  -e SWAGGER_JSON=/spec/openapi.yaml -e VALIDATOR_URL=none \
  -e SUPPORTED_SUBMIT_METHODS='[]' swaggerapi/swagger-ui:v5.17.14
```

O Nginx limita o login por endereço a uma requisição por segundo com rajada de 15. O gateway também limita cada endereço de origem direta a 60 tentativas por minuto por instância. Clientes atrás do mesmo proxy compartilham essa cota. Em caso de HTTP 429, aguarde antes de tentar novamente. PDFs de até 5 MiB passam por leitura com PDFBox e precisam ter páginas e estar sem criptografia. Essa verificação não detecta malware.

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

O `Jenkinsfile` verifica o backend, o frontend e o fluxo de API em um agente Linux isolado com Java 21, Maven, Node 22, Docker/Compose v2, Python 3 e OpenSSL. Gera credenciais descartáveis, executa os testes e encerra a pilha removendo somente seus volumes. O workflow [Jenkins](.github/workflows/jenkins.yml) inicia um controlador temporário restrito ao loopback em um runner descartável. Executa o Jenkinsfile da revisão em teste e retorna o resultado da pipeline. Pode ser acionado manualmente em Actions e roda automaticamente na main quando a configuração do Jenkins muda.

## Kubernetes local com kind

Use Docker, Compose v2, Bash, kind e kubectl. O script cria um cluster de desenvolvimento chamado `portal-colab` e recusa sobrescrever um cluster existente com esse nome. A criação muda o contexto atual do kubectl. Para isolar a configuração, execute os comandos na mesma sessão com um KUBECONFIG temporário.

```bash
# Na raiz, preencha as quatro variáveis de .env com valores fictícios.
# Use um arquivo local confiável e compatível com Bash.
set -a
source .env
set +a
export KUBECONFIG="$(mktemp -d)/config"
docker compose -f compose.yaml -f compose.apps.yaml build
bash scripts/kind-up.sh
kubectl --context kind-portal-colab get pods
kubectl --context kind-portal-colab port-forward service/web 4200:80
```

Abra `http://127.0.0.1:4200` com a porta 4200 livre. O script carrega as imagens locais, reaproveita o SQL de inicialização, cria um Secret e aguarda as verificações de prontidão. Os serviços ficam internos ao cluster. Há uma réplica de cada componente e o PostgreSQL usa `emptyDir`. A substituição dos pods pode apagar os dados. Use apenas para testes descartáveis.

Para encerrar, interrompa o encaminhamento com Ctrl+C e execute `kind delete cluster --name portal-colab` na mesma sessão. Isso remove todo o cluster de teste. Feche essa sessão para voltar à configuração habitual.

## Testes de navegador

Em uma pilha descartável nova, com as credenciais de bootstrap exportadas, execute o fluxo abaixo uma única vez. Ele chama `scripts/e2e.py` internamente, altera a senha do administrador e usa a mesma conta no Chromium.

```bash
python3 -m venv /tmp/portal-browser-env
/tmp/portal-browser-env/bin/pip install playwright==1.55.0
/tmp/portal-browser-env/bin/python -m playwright install chromium
/tmp/portal-browser-env/bin/python scripts/browser_e2e.py
```

O GitHub Actions testa login, cadastro de setor, auditoria, publicação e download de PDF, desativação e saída pelo Chromium com Compose e repete o teste de API no kind. O Jenkinsfile mantém o teste de API com Compose. As dependências de sistema do Chromium podem ser instaladas com a opção `--with-deps` do Playwright.

## Métricas locais

Com o mesmo `.env` da execução completa, use a sobreposição opcional abaixo na raiz do projeto.

```bash
docker compose -f compose.yaml -f compose.apps.yaml -f compose.metrics.yaml up --build -d --wait --wait-timeout 360
python3 scripts/check_metrics.py
```

Abra [Prometheus](http://127.0.0.1:9090) e consulte `up{job="portal"}` ou `sum by (service) (jvm_memory_used_bytes{job="portal",area="heap"})`. A coleta ocorre a cada 10 segundos com retenção de seis horas. O script verifica a coleta de métricas de JVM nos cinco serviços e espera HTTP 404 para /actuator/prometheus na porta 8080.

Com essa opção, o Actuator muda para a porta 9091 interna de cada contêiner, inclusive a verificação de saúde. Os endpoints de métricas não exigem autenticação na rede do Compose. Use apenas em desenvolvimento local confiável. A interface do Prometheus fica vinculada ao loopback. Para encerrar, execute `docker compose -f compose.yaml -f compose.apps.yaml -f compose.metrics.yaml down`.

## Grafana e alertas locais

O Grafana é opcional. Para habilitá-lo, gere uma senha exclusiva com `openssl rand -hex 24` e defina `GRAFANA_ADMIN_PASSWORD` no `.env` local. Use o mesmo arquivo com as credenciais da pilha completa. Não versione esse arquivo.

```bash
docker compose -f compose.yaml -f compose.apps.yaml -f compose.metrics.yaml -f compose.grafana.yaml up --build -d --wait --wait-timeout 360
```

Acesse [Portal Colab · Serviços](http://127.0.0.1:3000/d/portal-services) com o usuário `admin` e a senha do Grafana. A conta é independente das contas do portal. O painel e a fonte Prometheus são carregados de `infrastructure/grafana` e devem ser alterados pelo repositório. Os dados locais do Grafana são descartáveis. A porta 3000 é publicada apenas em loopback.

O painel mostra o resultado da última coleta, tempo em execução, requisições por segundo, duração média, erros 5xx, CPU, heap e threads por serviço. As taxas usam uma janela de dois minutos. Após iniciar, gere tráfego no portal e aguarde pelo menos duas coletas. Uma duração em branco pode indicar ausência de requisições. A coleta bem-sucedida não garante que todos os fluxos de negócio funcionem.

Os [alertas no Prometheus](http://127.0.0.1:9090/alerts) também funcionam sem o Grafana. `PortalScrapeFailed` exige um alvo configurado com falha durante um minuto. `PortalServerErrors` exige média superior a 0,1 resposta 5xx por segundo durante dois minutos consecutivos por serviço. As regras são avaliadas a cada 30 segundos. Os limites são exemplos para desenvolvimento. Não há envio de notificações externas.

Para validar a pilha, exporte a mesma variável de senha na sessão e execute os comandos abaixo. O segundo teste gera requisições anônimas à lista de profissionais e espera 401 para verificar as séries HTTP sem alterar dados.

```bash
python3 scripts/check_metrics.py
python3 scripts/check_grafana.py
docker run --rm --entrypoint /bin/promtool -v "$PWD/infrastructure/prometheus:/rules:ro" -w /rules prom/prometheus:v3.5.0 test rules alerts.test.yml
```

Para encerrar a pilha com o Grafana, use `docker compose -f compose.yaml -f compose.apps.yaml -f compose.metrics.yaml -f compose.grafana.yaml down`. Esse comando preserva o volume do PostgreSQL.

## Logs estruturados e rastreamento distribuído

A partir da raiz e com o mesmo `.env` da pilha completa, inicie a configuração opcional de desenvolvimento.

```bash
docker compose -f compose.yaml -f compose.apps.yaml -f compose.tracing.yaml up --build -d --wait --wait-timeout 360
```

Abra [Zipkin](http://127.0.0.1:9411) e envie um requerimento fictício pelo portal. Aguarde a notificação. Consulte os eventos com o comando abaixo.

```bash
docker compose -f compose.yaml -f compose.apps.yaml -f compose.tracing.yaml logs --no-color --no-log-prefix request-service notification-service | grep -F '"eventId"'
```

1. Localize `Outbox event staged` e busque o valor de `traceId` no Zipkin. O rastro HTTP reúne a passagem pelo gateway, a autorização e a consulta do vínculo. Esse log ocorre antes do commit e, isoladamente, não comprova a gravação.
2. Procure o mesmo `eventId` em `Kafka send acknowledged`. É a confirmação do broker. Se a transação do publicador falhar após o envio, o evento poderá reaparecer.
3. Em `Notification event processed`, use o `traceId` para consultar a produção e o consumo Kafka. O publicador roda em segundo plano e inicia outro rastro. O `eventId` liga as etapas mesmo em novas tentativas. O log de processamento também pode ocorrer em uma entrega repetida.

O overlay ativa logs JSON nos aplicativos Java, propagação W3C e amostragem de 100% para testes. O Zipkin fica no loopback, sem autenticação, com armazenamento em memória. Os rastros podem incluir caminhos e identificadores. Use dados fictícios em ambiente local confiável. O Compose básico e o kind continuam sem exportação. Para combinar com os painéis, acrescente `-f compose.metrics.yaml -f compose.grafana.yaml` antes de `up` e configure a senha do Grafana.

Após enviar e decidir um requerimento, repita o comando de logs substituindo o filtro `grep` por `python3 scripts/check_traces.py`. Execute logo após o fluxo, antes de recriar os contêineres. Para encerrar, use `docker compose -f compose.yaml -f compose.apps.yaml -f compose.tracing.yaml down` com os mesmos arquivos usados na inicialização.
