# Acompanhamento das decisões

As decisões Manter preservam o comportamento existente. A integração Rails está em [server-integration](../server-integration/README.md) e exige implantação no servidor. A rotação de segredos exige acesso à infraestrutura.

| ID | Funcionalidade | Decisão | Área de implementação |
| --- | --- | --- | --- |
| ML-001 | Transporte seguro | Manter | Comportamento existente |
| ML-002 | Sessão e expiração | Implementar | Sessão Android e autenticação Rails |
| ML-003 | Papéis e usuário ativo | Implementar | Capacidades Android e autorização Rails |
| ML-004 | Lembrar sessão e sair | Manter | Comportamento existente |
| ML-005 | Cadastro | Manter | Comportamento existente |
| ML-006 | Recuperar senha | Implementar | Recuperação Android e email Rails |
| ML-007 | Perfil e senha | Implementar | Perfil Android e API de conta |
| ML-008 | Erros e sessão em segundo plano | Implementar | SessionStore e interceptor |
| ML-009 | Minhas escalas | Manter | Comportamento existente |
| ML-010 | Todas as escalas | Implementar | Busca e lista de escalas |
| ML-011 | Busca de escalas | Implementar | SearchListActivity e consultas Rails |
| ML-012 | Indicadores de período | Implementar | AppRules e EscalasAdapter |
| ML-013 | Detalhe e elenco | Implementar | EscalaDetalheActivity |
| ML-014 | Repertório e versão | Implementar | Playlist e detalhe de escala |
| ML-015 | Ordem e itens incompletos | Implementar | Playlist e editor de escala |
| ML-016 | Criar escala | Implementar | EditorActivity e contrato admin/escalas |
| ML-017 | Editar e excluir escala | Implementar | ResourceActivity e contrato admin/escalas |
| ML-018 | Escolha de músicos | Implementar | EditorActivity e candidatos Rails |
| ML-019 | Contexto do ministério | Implementar | ResourceActivity e seletor de ministério |
| ML-020 | Catálogo | Implementar | MusicasActivity e busca |
| ML-021 | Metadados do detalhe | Implementar | MusicaDetalhada e detalhe |
| ML-022 | Versões da música | Implementar | VersaoAdapter e mídia Rails |
| ML-023 | Criar música | Implementar | EditorActivity e API de músicas |
| ML-024 | Editar e excluir música | Implementar | ResourceActivity e API de músicas |
| ML-025 | Gerenciar versões | Implementar | EditorActivity e upload de versões |
| ML-026 | Reproduzir e alternar versões | Implementar | Playlist e MediaLinks |
| ML-027 | Índices da fila e estado | Implementar | Playlist e MusicService |
| ML-028 | Controles e interrupções | Implementar | MusicService e encerramento de sessão |
| ML-029 | Abrir YouTube | Implementar | MediaLinks e adaptadores |
| ML-030 | Minhas mensalidades | Implementar | MensalidadeActivity e contrato financeiro |
| ML-031 | Pix de pendências | Implementar | PixPayload e geração Rails |
| ML-032 | Gerar mensalidades | Implementar | EditorActivity e geração idempotente Rails |
| ML-033 | Registrar pagamento | Implementar | ResourceActivity e baixa Rails |
| ML-034 | Caixa e visão administrativa | Implementar | ResourceActivity e resumo Rails |
| ML-035 | Consultar membros | Implementar | Picker e membros Rails |
| ML-036 | Vincular ou remover membro | Implementar | EditorActivity e vínculo Rails |
| ML-037 | Consultar ministérios | Implementar | ResourceActivity e ministérios Rails |
| ML-038 | Gerenciar ministérios | Implementar | EditorActivity e ministérios Rails |
| ML-039 | Consultar e administrar usuários | Implementar | EditorActivity e usuários Rails |
| ML-040 | Tipos de função | Implementar | EditorActivity e tipos de função Rails |
| ML-041 | Músicas mais tocadas | Implementar | ResourceActivity e relatório Rails |
| ML-042 | Membros com mais escalas | Implementar | ResourceActivity e relatório Rails |
| ML-043 | Músicas esquecidas | Implementar | ResourceActivity e relatório Rails |
| ML-044 | Escalas por instrumento | Implementar | ResourceActivity e definição de contagem no contrato |
| ML-045 | Novas escalas do ministério | Implementar | EscalaPollWorker e eventos Rails |
| ML-046 | Escalas alteradas | Implementar | EscalaPollWorker e eventos Rails |
| ML-047 | Permissões e ciclo da conta | Implementar | WorkScheduler e SessionStore |
| ML-048 | Atualização do aplicativo | Implementar | UpdateChecker e release-metadata.py |
| ML-049 | Instalação de APK | Implementar | UpdateChecker e assinatura APK |
| ML-050 | Segredos e exposição | Implementar | Rotação de segredos no Rails e infraestrutura pendente |
| ML-051 | Escopo de acesso às escalas | Implementar | Capacidades Android e autorização Rails |
| ML-052 | Datas e horários opcionais | Implementar | Detalhe de escala e tratamento de erros |
| ML-053 | Estados e precisão monetária | Implementar | Mensalidade e PixPayload; validações Rails |
| ML-054 | Geração automática mensal | Implementar | Agendamento Rails configurável na integração |
| ML-055 | Consulta de notificações pessoais | Implementar | NotificationsActivity e API de eventos |
| ML-056 | Contrato e privacidade | Implementar | SessionStore e testes de contrato; revisão Rails |
| ML-057 | Estados e acessibilidade | Implementar | SearchListActivity e telas de detalhe |
