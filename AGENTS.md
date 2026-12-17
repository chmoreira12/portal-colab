# Instruções permanentes
Trabalhe exclusivamente neste repositório. Comunicação e documentação em português, código em inglês. Priorize simplicidade, arquitetura em camadas e funcionalidade real.

## Retomada em novo chat
1. Leia README, AGENTS, docs/architecture/overview.md, docs/business-rules/requirements.md e docs/continuity/current-state.md.
2. Consulte HEAD da main, árvore, código, histórico cronológico de commits e resultados/logs do GitHub Actions. O código e CI prevalecem sobre resumos desatualizados.
3. Identifique pendências e prossiga sem recriar funcionalidades existentes.

## Entrega
Faça o máximo de mudanças coerentes por interação sem sacrificar qualidade. Conventional Commits granulares por domínio; agrupe arquivos que precisam compilar juntos. Não faça squash, force push ou reescreva histórico. Não declare testes aprovados sem evidência. Corrija falhas do CI antes de expandir escopo. Atualize checkpoint ao final de cada etapa com limitações, testes, último commit de implementação e próximo passo. Não versionar segredos nem dados reais. Valide autorização no backend, inclusive escopo por setor; frontend não é fronteira de segurança.
