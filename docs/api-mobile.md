# Contrato da API para o appML-Mobile

A branch implementa o cliente Android e inclui uma [integração instalável no Rails](../server-integration/README.md). Os endpoints novos precisam ser instalados e implantados no appML para habilitar os fluxos administrativos. O servidor deve autenticar e autorizar cada operação, inclusive leituras, independentemente dos controles exibidos no app.

## Sessão e conta

| Método e caminho sob /api/ | Contrato |
| --- | --- |
| POST login/ | Mantém {usuario:{email,password}} e retorna {token}. Validar conta ativa, assinatura, expiração, emissor e revogação em todas as rotas protegidas. |
| DELETE logout/ | Revoga a sessão apresentada no Bearer e retorna 204. Definir se sessões simultâneas são permitidas. |
| GET me | Retorna {id,nome,email,role,ativo,capabilities:[...]}. As capacidades são calculadas no servidor. |
| PATCH me | Recebe {usuario:{nome,email,senha_atual,password?,password_confirmation?}}. Exige senha atual e só altera o titular. |
| POST password/recuperar | Recebe {email}. Responde igualmente para emails existentes e inexistentes. Envia link de recuperação seguro e expirável pelo serviço de email. |

O app armazena o token com Android Keystore e exclui as preferências de backup. Respostas 401 invalidam a sessão correspondente sem abrir telas a partir do worker. A revogação remota no logout é uma operação de melhor esforço quando o dispositivo está offline. O servidor deve limitar a validade da sessão.

Capacidades seguem recurso.ação ou recurso.manage. Ações usadas são read, create, update, delete, além de mensalidades.generate e mensalidades.pay. Recursos são escalas, musicas, versoes, ministerios, membros, usuarios, tipo_skills, mensalidades e relatorios. Não conceder capacidades administrativas ao papel comum.

## Listas, escalas e repertório

As listas aceitam nome e cursor. Uma lista pode ser um array legado ou {items:[...],next_cursor:"..."}. As listas tipadas de consulta também aceitam o cabeçalho X-Next-Cursor. Retornar dados de apenas um escopo autorizado, com ordenação estável. A busca considera nome e data nas escalas e nome e intérprete nas músicas. minhas_escalas conserva o recorte desde segunda-feira e a ordem crescente. escalas usa ordem decrescente.

- GET escalas/, minhas_escalas/, escalas/:id. Em detalhe, escalas_musicas é uma lista ordenada com id da música, nome, tom e versao:{id,nome,link_youtube,audio_url}. Horário pode ser nulo. Retornar data ISO ou data legada DD/MM/AAAA.
- GET/POST admin/escalas, GET/PATCH/DELETE admin/escalas/:id. GET aceita ministerio_id. Escrita recebe {escala:{nome,data,hora,ministerio_id,baterista_id,baixista_id,tecladista_id,guitarrista_id,violonista_id,saxofonista_id,vocalista_id,vocalista_2_id,vocalista_3_id,vocalista_4_id,obs,escalas_musicas:[{musica_id,versao_id,tom,posicao}],lock_version?}}. Validar escopo, funções, vínculos e correspondência da versão com a música. Gravar associações e eventos na mesma transação, publicar após commit. Usar controle de concorrência e 409 em conflito.
- GET ministerios/:id/candidatos?funcao=... retorna usuários elegíveis por função. disponiveis=true exclui vínculos existentes. Definir política de uma pessoa em várias funções.
- A interface utiliza quatro posições de repertório e quatro de voz. A posição é persistida explicitamente.

## Músicas e mídia

- GET musicas/, GET musicas/:id retornam nome, intérprete, tom_original, ultimo_tom_tocado, bmp_original, ultimo_bpm_tocado, obs e, no detalhe, versoes.
- POST musicas, PATCH/DELETE musicas/:id recebem {musica:{...}}. Validar referências antes de excluir.
- GET/POST musicas/:id/versoes; GET/PATCH/DELETE musicas/:id/versoes/:versao_id usam {versao:{nome,link_youtube,...}}. Retornar audio_url HTTPS temporária autorizada. Para upload, aceitar multipart com dados JSON e audio binário. Validar tamanho, tipo real e vínculo no servidor. URLs assinadas expiradas devem ser renováveis por nova consulta.
- O app aceita links HTTPS de hosts do YouTube conhecidos e só reproduz URLs de áudio válidas. A API não deve exigir Bearer em hosts de mídia externos.

## Financeiro

- GET mensalidades retorna apenas cobranças do usuário, com id,mes,ano,valor,status,ministerio_nome,pix_payload. Usar decimal em reais ou representação decimal textual. Estado desconhecido não permite copiar Pix.
- Gerar o payload no servidor a partir de configuração protegida do recebedor, valor da cobrança e identificador ML<id>. Incluir valor, moeda BRL, país, GUI Pix e CRC16/CCITT válido. Validar o recebedor e a conciliação no servidor. O app verifica valor, identificador e CRC antes de oferecer a cópia.
- GET admin/mensalidades aceita ministerio_id e retorna lista e resumo de caixa restritos. POST ministerios/:id/mensalidades recebe {mensalidades:{mes,ano,valor}}. Criar de forma idempotente com índice único por membro, mês e ano.
- PATCH mensalidades/:id/pagamento confirma uma única transição de pendente para pago, com auditoria. Responder 409 a conflitos.
- O agendamento mensal é executado no servidor. Configurar valor, fuso e política de membros ativos por ministério. Reutilizar a operação idempotente e registrar falhas.

## Equipes, pessoas e relatórios

- GET/POST ministerios, GET/PATCH/DELETE ministerios/:id usam {ministerio:{nome,lider_id,administrador_id}}. Validar líder e referências.
- GET/POST ministerios/:id/membros, GET/DELETE ministerios/:id/membros/:vinculo_id usam {membro:{usuario_id}}. Garantir unicidade e enviar um aviso após commit.
- GET/POST usuarios, GET/PATCH/DELETE usuarios/:id, GET usuarios/candidatos usam {usuario:{nome,email,role,ativo,tipo_skill_ids,password?}}. Limitar campos e proteger papéis e histórico. Omitir hashes e segredos nas respostas.
- GET/POST tipo_skills, GET/PATCH/DELETE tipo_skills/:id usam {tipo_skill:{nome}}.
- GET relatorios/mais_tocadas, relatorios/mais_escalas, relatorios/musicas_esquecidas, relatorios/por_instrumento aceitam inicio e fim ISO. Contar associações de música, participações por usuário e função, e calcular a última data com MAX. Músicas sem escala ou cuja última escala ocorreu há mais de seis meses entram nas esquecidas. A tela por instrumento considera cada função preenchida uma participação no período. Revisar essa definição com a equipe antes de disponibilizar o relatório.
- Cada recurso retorna detalhes como objeto JSON e listas com objetos que incluem id e nome. Retornar 403/404 quando fora do escopo e 422 para validação.

## Eventos e distribuição

- GET notificacoes?cursor=... retorna {items:[{id,escala_id,tipo,data}],next_cursor}. O cursor representa o último evento entregue. Filtrar pelo usuário autenticado, persistir eventos de criação e alteração após commit e manter IDs estáveis. Uma primeira consulta deve retornar um cursor inicial apropriado para a conta. O worker usa polling periódico com o mesmo contrato e não inicia telas em segundo plano.
- GET app_update retorna {versionCode,versionName,apkUrl,sha256}. Usar URL HTTPS direta sem redirecionamento, SHA-256 do APK assinado e versionCode crescente. O app compara pacote, assinatura, versão e hash antes de abrir o instalador.
- Substituir e revogar os segredos expostos no repositório Rails e na infraestrutura. Revisar histórico, logs e credenciais dependentes. A rotação exige acesso aos serviços que emitem e validam tokens.

## Configuração

O endereço legado foi mantido conforme ML-001. Para apontar para outro ambiente, use -PappmlApiUrl=https://seu-dominio/api/. O endereço deve terminar com /. O transporte HTTP legado expõe credenciais e precisa ser substituído por HTTPS com certificado válido quando a política de transporte for revisada.

## Validação

Execute gradle :app:testDebugUnitTest :app:assembleDebug :app:lintDebug. O workflow Android executa esses comandos na branch. Teste a integração com uma API compatível, inclusive contas sem permissão, concorrência, Pix, notificações e assinatura de APK. O workflow Rails integration validation executa os testes da integração em PostgreSQL. A rotação de segredos exige acesso à infraestrutura.

Para gerar os metadados de uma versão já assinada, execute o script scripts/release-metadata.py com o caminho do APK, --url, --previous-code e --build-tools. O script verifica a assinatura, o pacote e o versionCode crescente. Os parâmetros Gradle appmlVersionCode e appmlVersionName permitem definir a versão da release. Publique o JSON somente depois de disponibilizar o APK na URL indicada.
