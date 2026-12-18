# Contratos do Employee Service

Base local: http://localhost:8082. PostgreSQL employee. Iniciar identity-service antes de usar as APIs protegidas. PORTAL_IDENTITY_URL configura a base HTTP (padrão http://localhost:8081).

Todas as rotas de negócio exigem Authorization: Bearer TOKEN. O filtro consulta GET /api/auth/me no identity-service a cada requisição; usa o papel retornado pelo serviço, não um papel enviado pelo frontend. Timeouts de conexão 2s e leitura 3s. Falhas de identidade negam a operação (401 para token inválido, 503 para indisponibilidade). Health check público.

| Método | Rota | Perfil |
|---|---|---|
| GET | /api/admin/departments | ADMIN |
| POST | /api/admin/departments | ADMIN |
| PUT | /api/admin/departments/{id} | ADMIN |
| PUT | /api/admin/departments/{id}/deactivate | ADMIN |
| GET | /api/admin/positions | ADMIN |
| POST | /api/admin/positions | ADMIN |
| PUT | /api/admin/positions/{id} | ADMIN |
| PUT | /api/admin/positions/{id}/deactivate | ADMIN |

POST/PUT recebem {"name":"Tecnologia da Informação"} (não vazio, até 120 caracteres). Retornam id (UUID), name, active. POST 201, PUT 200, nome duplicado sem distinção de maiúsculas/minúsculas 409, registro inexistente 404. GET lista ordenada pelo nome. PUT /{id}/deactivate faz desativação lógica (sem corpo); retorna 409 se houver funcionários ativos vinculados. Rotas /api/employees/me e /api/employees/team implementadas.

## Cadastro e consulta de profissionais

- POST /api/admin/employees (ADMIN): recebe id UUID gerado pelo cliente, email, fullName, cpf (11 dígitos), registration, role (MANAGER ou COLLABORATOR), departmentId, positionId e password temporária. Retorna perfil e provisioned. Repetir o mesmo identificador e dados em caso de falha remota; não gerar outro ID.
- GET /api/admin/employees (ADMIN): lista perfis, inclusive pendentes.
- GET /api/admin/employees/{id}/link (ADMIN): vínculo mínimo usado pelo Identity Service para confirmar a existência do perfil antes de provisionar conta.
- GET /api/employees/me (MANAGER/COLLABORATOR): perfil próprio provisionado.
- GET /api/employees/team (MANAGER): colaboradores provisionados do próprio setor, sem CPF.
- PUT /api/admin/employees/{id}/deactivate (ADMIN): desativa primeiro a conta e depois o perfil. Cadastro pendente deve ser concluído antes de desativar. Não há exclusão, cancelamento, edição de vínculo ou reativação.
- Uma reserva de gerente por setor é garantida por índice único. Uma reserva pendente também ocupa a vaga.

Fluxo: reservar perfil em transação local, confirmar vínculo no Employee Service a partir do Identity Service, provisionar conta com mesmo UUID e senha BCrypt, marcar perfil como provisionado. Senha não persistida no Employee Service. Uma falha depois de criar a conta e antes de marcar o perfil deixa o cadastro pendente; repetir o mesmo ID reconcilia o estado. O perfil já existe, mas uma conta pode autenticar antes da confirmação final; endpoints profissionais rejeitam perfis pendentes. Na retomada, usar a senha temporária original; se a conta já foi criada, provisionar novamente não altera sua senha. Testes ponta a ponta e de concorrência de desativação ainda necessários. Não expor APIs internas por gateway público.

## Indicadores
GET /api/admin/employees/summary (ADMIN) retorna {activeEmployees,pendingEmployees,inactiveEmployees,activeDepartments,activePositions}. Contagens refletem o estado persistido no Employee Service: ativo e provisionado, ativo e pendente, ou inativo. Não retorna dados pessoais.

## Comunicados
| Método | Rota | Perfil |
|---|---|---|
| GET | /api/announcements | ADMIN/MANAGER/COLLABORATOR |
| GET | /api/admin/announcements | ADMIN |
| POST | /api/admin/announcements | ADMIN |
| PUT | /api/admin/announcements/{id}/deactivate | ADMIN |

Publicação JSON {title, body} (não vazios, 150 e 4000 caracteres respectivamente). POST 201. Resposta {id,title,body,publishedAt,active}. Listagem pública autenticada contém apenas ativos; administrativos veem histórico. Desativação idempotente, sem exclusão, grava autor e instante. Não há edição nem cache.

## Documentos PDF
| Método | Rota | Perfil |
|---|---|---|
| GET | /api/documents | ADMIN/MANAGER/COLLABORATOR |
| GET | /api/admin/documents | ADMIN |
| POST | /api/admin/documents | ADMIN |
| PUT | /api/admin/documents/{id}/deactivate | ADMIN |
| GET | /api/documents/{id}/download | ADMIN/MANAGER/COLLABORATOR |

POST multipart/form-data com campos title (não vazio, até 150 caracteres) e file (PDF, até 5 MiB). 201 retorna metadados {id,title,sizeBytes,publishedAt,deactivatedAt}; listagens não retornam bytes. Arquivos armazenados no banco employee (BYTEA). Validação de tamanho e cinco bytes iniciais (%PDF-); não é validação integral do formato nem análise de conteúdo malicioso. Uso local com arquivos fictícios/confiáveis. Download retorna application/pdf como anexo com nome gerado pelo servidor, sem cache, exige autenticação e estado atual da conta. Profissionais somente acessam documentos ativos e precisam de perfil provisionado; ADMIN pode baixar histórico inativo. Desativação preserva arquivo e registra autor e data; sem edição/reativação. Não há armazenamento externo, antivírus ou quotas globais nesta versão.
