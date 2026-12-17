# Estado atual
Etapa: fundação Java e infraestrutura local, persistência inicial do identity-service.

Concluído no código: Maven multimódulo/Java 21/Spring Boot 3.5.8; identity-service MVC e Actuator; Compose PostgreSQL 17 (quatro bancos, mesma credencial local), Redis 7.4 e Kafka 3.9.1 KRaft; JPA, Flyway V1 accounts, Role, AccountRepository; testes de integração com PostgreSQL Testcontainers; GitHub Actions Maven e smoke test de infraestrutura. README inclui execução local.

Último commit de implementação: 1891121139b38e4032571ae22b74e9527d43f4f9. Último CI configurado em 1254f9ec371990265d78c34258a7a684f8df5058.
CI observado: execução 50114849677 (fundação Maven) e 50115014693 (Maven após Compose) concluídas com sucesso. Atenção: ainda não testavam Compose. Execuções 50115142805 (JPA/Testcontainers) e 50115205865 (Maven + smoke Compose) ainda em andamento na última consulta. Verificar resultados e logs, corrigir falhas antes de avançar; não considerar essas integrações validadas até conclusão.
Não implementado: autenticação, JWT, cadastro, troca de senha, autorização, employee/request/notification services, gateway, frontend, Jenkins e Kubernetes.

Próximo passo: verificar CI, implementar segurança Spring Security/BCrypt, bootstrap admin seguro, autenticação JWT e troca de senha obrigatória, com testes por responsabilidade. Não expor cadastro de contas ativas sem vínculo organizacional consistente. Depois gestão organizacional e demais etapas planejadas.
