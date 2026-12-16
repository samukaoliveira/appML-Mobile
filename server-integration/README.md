# Integração Rails do appML-Mobile

Esta integração acompanha a branch do aplicativo e pode ser instalada no repositório Rails appML. A referência de compatibilidade é o commit `5154a8611738fd3b8c420bffe974dd0071fe3f7e`. O servidor de produção não é alterado automaticamente.

## Instalação

Faça backup do banco e revise os dados em um ambiente de homologação. A migração adiciona controle de concorrência, posições do repertório, sessões, eventos, auditoria e índices únicos. Ela interrompe a execução se houver vínculos ou cobranças duplicados. Reconcilie os dados antes de prosseguir.

A partir da raiz deste repositório, execute

```sh
ruby server-integration/bin/install.rb /caminho/para/appML
cd /caminho/para/appML
bundle install
bundle exec rails db:migrate
bundle exec rails test test/appml_mobile_api_test.rb
```

O instalador copia os arquivos, monta a nova API em `/api` e substitui o agendamento legado reconhecido em `config/schedule.rb`. A nova API assume todos os caminhos sob `/api` e retorna 404 para caminhos desconhecidos, inclusive os endpoints legados de consulta de token. Verifique outros clientes antes da implantação. As rotas web permanecem no aplicativo Rails. Revise e versione as alterações no repositório Rails, inclusive o schema atualizado.

O instalador não sobrescreve arquivos de integração diferentes. Para atualizar uma instalação anterior, compare os arquivos antes de substituí-los.

## Configuração

Defina os valores pelo gerenciador de segredos da infraestrutura e disponibilize-os aos processos web e de tarefas.

| Variável | Uso |
| --- | --- |
| `APPML_MOBILE_JWT_SECRET` | Segredo exclusivo da API móvel, aleatório, com pelo menos 32 bytes. A troca invalida as sessões anteriores. |
| `APPML_MOBILE_TIME_ZONE` | Fuso para consultas. O padrão é America/Sao_Paulo. |
| `APPML_PIX_KEY` | Chave Pix do recebedor autorizado. |
| `APPML_PIX_NAME` | Nome do recebedor em ASCII, até 25 caracteres. |
| `APPML_PIX_CITY` | Cidade em ASCII, até 15 caracteres. |
| `APPML_MONTHLY_AMOUNTS` | Objeto JSON com ID do ministério e valor decimal, por exemplo `{"1":"25.50"}`. |
| `APPML_MONTHLY_TIME_ZONE` | Fuso usado para determinar a competência mensal. |
| `APPML_MOBILE_RELEASE_METADATA` | Caminho de um JSON de release produzido pelo script de metadados do app. |

Sem configuração Pix válida, o servidor não retorna código de pagamento. Configure o recebimento real e valide uma cobrança antes da distribuição. O agendamento diário usa a competência do fuso configurado e cria cobranças apenas para membros ativos. Repetições preservam cobranças existentes. Atualize a programação do Whenever no ambiente de implantação. Se não existir `config/schedule.rb`, configure a execução diária de `bundle exec rake appml_mobile:monthly` no agendador utilizado.

Contas com `ativo` nulo ou falso não podem entrar na API. Revise os usuários existentes e habilite explicitamente os autorizados. Administradores recebem capacidades de gestão. Usuários ativos podem consultar os ministérios vinculados e seus membros, consultar versões e criar músicas. A escrita administrativa restante exige papel admin. A escala permite uma pessoa em funções diferentes, mas impede a repetição nas quatro posições de voz.

Os eventos são registrados na transação de criação ou alteração da escala e entregues somente aos membros do ministério que ainda têm acesso. A primeira consulta do worker estabelece o cursor sem reproduzir o histórico. A caixa pessoal consulta a partir do cursor zero. O relatório de músicas mais tocadas considera, por padrão, escalas até a data atual. O relatório por instrumento conta cada função preenchida. Músicas esquecidas usam a última data e o limite de seis meses.

Os links de áudio são assinados, expiram em 15 minutos e podem ser renovados consultando o detalhe. O servidor limita uploads a 50 MB e verifica o tipo de conteúdo. Configure Active Storage, e-mail e HTTPS no ambiente. O endereço HTTP legado foi mantido na configuração Android conforme ML-001. Para uso seguro, configure a API HTTPS ao gerar o APK.

## Segurança e implantação

O segredo de autenticação legado e os arquivos de chaves encontrados no repositório Rails exigem inventário e rotação pela equipe de infraestrutura. Revogue credenciais antigas, substitua certificados quando aplicável e revise histórico e logs. A integração usa um segredo próprio e não executa a rotação dos serviços existentes. Proteja o endpoint de login com limitação de tentativas no proxy ou na infraestrutura.

O workflow de integração usa PostgreSQL e um host Rails sintético em `test-host`, com os contratos necessários para testar a instalação. Ele não acessa o repositório privado do servidor. Para validar diferenças do aplicativo real, execute os testes instalados no próprio appML em homologação.
