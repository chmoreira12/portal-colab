# Contratos do Identity Service

Base local: http://localhost:8081. JSON, autenticação Bearer. Não expor diretamente na internet nesta etapa.

| Método | Rota | Acesso |
|---|---|---|
| POST | /api/auth/login | Público |
| POST | /api/auth/change-password | Token de troca ou acesso |
| GET | /api/auth/me | Token normal com conta ativa, papel e versão de credencial atuais |

Login: {"email":"admin@example.com","password":"senha"}.
Troca: {"currentPassword":"senha","newPassword":"nova senha"}.
Ambos retornam accessToken, tokenType (Bearer), passwordChangeRequired.
GET me retorna id (UUID), email e role. Não retorna hash nem informações de perfil profissional; estas pertencem ao futuro employee-service.

400: entrada inválida. 401: credencial/token inválido. 403: escopo insuficiente. Tokens temporários não têm papel e não podem consultar me. Token normal expira em 15 minutos; temporário em 5 minutos. Mudança de senha incrementa credential_version; me e troca consultam a versão atual. Outros serviços ainda não implementados: deverão conferir estado atual, escopo e papel, sem confiar apenas em claims antigos. Não há refresh token, revogação global nem cadastro público. HS256 exige segredo compartilhado somente entre serviços confiáveis; nenhuma chave real deve entrar no Git.
