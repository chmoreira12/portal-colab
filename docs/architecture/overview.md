# Arquitetura do Portal Colab

O monorepo reúne cinco aplicações Java 21 com Spring Boot e Maven e uma aplicação Angular. Cada serviço de negócio mantém seu próprio banco lógico PostgreSQL e suas migrações Flyway. O gateway encaminha rotas HTTP permitidas. A autorização continua nos serviços.

| Serviço | Responsabilidade |
|---|---|
| identity-service | Contas, credenciais, papéis e emissão de token |
| employee-service | Perfis, setores, cargos, equipe, documentos e comunicados |
| request-service | Férias, licenças, decisões, histórico e indicadores |
| notification-service | Consome eventos e persiste notificações |
| api-gateway | Roteamento e limite de tentativas de login |

## Acesso e vínculo

O Identity emite o JWT. Os serviços consultam a conta atual com o token recebido e verificam o papel antes de liberar as operações. O Request consulta o Employee para obter o vínculo e a equipe atual. As chamadas usam limites de conexão e leitura. Uma falha na consulta de identidade ou vínculo impede a operação protegida.

O Employee reserva o perfil antes de provisionar a conta no Identity. O mesmo UUID permite retomar o cadastro após uma falha parcial. Redis guarda apenas listagens de setores e cargos com validade de 60 segundos. A autorização usa dados atuais dos serviços responsáveis.

## Requerimentos e notificações

O Request grava a alteração e o evento do outbox na mesma transação. Em envios com `Idempotency-Key`, a reserva por usuário também participa dessa transação. O publicador aguarda a confirmação do Kafka antes de marcar o evento como publicado. Se falhar após a confirmação, o envio pode se repetir. O Notification deduplica pelo identificador do evento e mantém o estado de leitura por usuário.

## Operação local

O Compose básico sobe a infraestrutura. `compose.apps.yaml` adiciona as aplicações e o Nginx. Os arquivos opcionais de métricas, Grafana e rastreamento estão descritos no [README](../../README.md). O kind usa um cluster descartável e testa o fluxo de API sem os componentes opcionais.

Com rastreamento ativo, o contexto W3C acompanha as chamadas HTTP pelos clientes configurados pelo Spring. A publicação agendada do outbox ocorre fora da requisição original. Para seguir uma operação, use o campo `eventId` dos logs JSON para localizar o `traceId` HTTP e o `traceId` da entrega Kafka. O identificador de rastreamento serve para diagnóstico e não participa de decisões de autorização ou deduplicação.


## Fronteiras da demonstração

O comando `python3 scripts/demo.py` usa apenas a API por meio do Nginx em loopback para preparar a demonstração. O login previsível vale somente para as três contas fictícias. O bootstrap usa uma senha gerada e a troca pela API invalida a credencial anterior. O script desativa o bootstrap nas próximas inicializações após preparar o cenário. A pilha Docker padrão não carrega essas contas automaticamente.

O contrato [OpenAPI](../openapi.yaml) documenta a superfície pública. O gateway exclui o contexto organizacional, a consulta interna de vínculo e o provisionamento de contas. O teste de ponta a ponta verifica essas exclusões e o acesso aos dados administrativos pelos diferentes papéis.
