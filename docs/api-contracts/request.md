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
