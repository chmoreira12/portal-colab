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

POST/PUT recebem {"name":"Tecnologia da Informação"} (não vazio, até 120 caracteres). Retornam id (UUID), name, active. POST 201, PUT 200, nome duplicado sem distinção de maiúsculas/minúsculas 409, registro inexistente 404. GET lista ordenada pelo nome. Desativação ainda não implementada. Rotas /api/employees/me e /api/employees/team implementadas.

## Cadastro e consulta de profissionais

- POST /api/admin/employees (ADMIN): recebe id UUID gerado pelo cliente, email, fullName, cpf (11 dígitos), registration, role (MANAGER ou COLLABORATOR), departmentId, positionId e password temporária. Retorna perfil e provisioned. Repetir o mesmo identificador e dados em caso de falha remota; não gerar outro ID.
- GET /api/admin/employees (ADMIN): lista perfis, inclusive pendentes.
- GET /api/admin/employees/{id}/link (ADMIN): vínculo mínimo usado pelo Identity Service para confirmar a existência do perfil antes de provisionar conta.
- GET /api/employees/me (MANAGER/COLLABORATOR): perfil próprio provisionado.
- GET /api/employees/team (MANAGER): colaboradores provisionados do próprio setor, sem CPF.
- Uma reserva de gerente por setor é garantida por índice único. Uma reserva pendente também ocupa a vaga. Desativação e cancelamento ainda pendentes.

Fluxo: reservar perfil em transação local, confirmar vínculo no Employee Service a partir do Identity Service, provisionar conta com mesmo UUID e senha BCrypt, marcar perfil como provisionado. Senha não persistida no Employee Service. Uma falha depois de criar a conta e antes de marcar o perfil deixa o cadastro pendente; repetir o mesmo ID reconcilia o estado. O perfil já existe, mas uma conta pode autenticar antes da confirmação final; endpoints profissionais rejeitam perfis pendentes. Testes ponta a ponta e controle de desativação ainda necessários. Não expor APIs internas por gateway público.
