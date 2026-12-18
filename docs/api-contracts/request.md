# Contratos do Request Service

Base local: http://localhost:8083 (gateway 8080). Todas as rotas exigem conta ativa e Authorization: Bearer TOKEN.

| Método | Rota | Perfil |
|---|---|---|
| POST | /api/requests | MANAGER/COLLABORATOR |
| GET | /api/requests/mine | MANAGER/COLLABORATOR |
| GET | /api/requests/mine/summary | MANAGER/COLLABORATOR |
| GET | /api/requests/received?status=SUBMITTED | MANAGER/ADMIN |
| GET | /api/requests/received/summary | MANAGER/ADMIN |
| PUT | /api/requests/{id}/review | MANAGER/ADMIN |

Envio de férias: {type:"VACATION",vacationPeriods:[{startDate:"2027-01-01",days:30}]}; licenças: {type:"PATERNITY_LEAVE",startDate:"2027-01-01",endDate:"2027-01-05",justification:"Exemplo fictício"}. Decisão: {decision:"APPROVED",opinion:"Parecer fictício"} ou REJECTED. Regras de negócio em docs/business-rules/requirements.md.
GET received (status SUBMITTED, APPROVED ou REJECTED) e revisão respeitam a equipe atual do gerente; ADMIN apenas requerimentos de gerentes. Não confiam em dados de setor enviados pelo cliente.

Resumo: lista de {type,status,total}, agregada pelo banco por tipo e situação, sem justificativa, parecer, identificador pessoal ou dados profissionais. mine/summary inclui apenas requerimentos do titular; received/summary inclui colaboradores da equipe atual para MANAGER e requerimentos de gerentes para ADMIN. Retorna lista vazia para ausência de registros; frontend exibe zeros. Período: histórico integral, sem filtros de datas nesta versão. O calendário pessoal usa mine e mostra exclusivamente intervalos aprovados (datas inclusivas).

## Reenvio de requerimentos

Para proteger uma operação de criação, envie um UUID em `Idempotency-Key` no POST /api/requests e reutilize-o em caso de perda de resposta. Clientes sem o cabeçalho mantêm o comportamento anterior e cada envio pode criar um novo registro.

- A chave pertence ao usuário autenticado. A mesma chave pode ser usada por usuários distintos.
- O primeiro envio válido devolve 201. Um reenvio com os mesmos dados devolve 201 com o mesmo ID e a situação atual, inclusive após decisão. O servidor verifica o acesso atual e não cria outro evento.
- Chave inválida retorna 400. Reutilizar a chave com conteúdo diferente retorna 409. A comparação usa SHA-256 do DTO serializado, incluindo a ordem dos períodos.
- A reserva no PostgreSQL, o requerimento e o evento do outbox participam da mesma transação. Se houver rollback, a chave pode ser usada novamente. A chave acompanha o registro sem expiração automática. A entrega Kafka continua sendo pelo menos uma vez.
- O Angular guarda a tentativa em memória até o sucesso, outro envio com dados diferentes ou a saída da tela. Se recarregar ou sair da tela após falha, consulte o histórico antes de enviar novamente.
