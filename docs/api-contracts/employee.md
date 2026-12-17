# Contratos do Employee Service

Base local: http://localhost:8082. PostgreSQL employee. Iniciar identity-service antes de usar as APIs protegidas. PORTAL_IDENTITY_URL configura a base HTTP (padrão http://localhost:8081).

Todas as rotas de negócio exigem Authorization: Bearer TOKEN. O filtro consulta GET /api/auth/me no identity-service a cada requisição; usa o papel retornado pelo serviço, não um papel enviado pelo frontend. Timeouts de conexão 2s e leitura 3s. Falhas de identidade negam a operação (401 para token inválido, 503 para indisponibilidade). Health check público.

| Método | Rota | Perfil |
|---|---|---|
| GET | /api/admin/departments | ADMIN |
| POST | /api/admin/departments | ADMIN |
| PUT | /api/admin/departments/{id} | ADMIN |
| GET | /api/admin/positions | ADMIN |
| POST | /api/admin/positions | ADMIN |
| PUT | /api/admin/positions/{id} | ADMIN |

POST/PUT recebem {"name":"Tecnologia da Informação"} (não vazio, até 120 caracteres). Retornam id (UUID), name, active. POST 201, PUT 200, nome duplicado sem distinção de maiúsculas/minúsculas 409, registro inexistente 404. GET lista ordenada pelo nome. Desativação ainda não implementada. Rotas /api/employees/me e /api/employees/team reservadas na configuração de segurança, ainda sem controllers.

Cadastro de usuários e vínculos organizacionais será introduzido em etapa posterior, sem criar contas ativas órfãs.
