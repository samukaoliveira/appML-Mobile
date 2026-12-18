# Leitura anual da Bíblia

O menu **Leitura anual da Bíblia** oferece um calendário de 365 dias baseado no plano histórico de Robert Murray M’Cheyne (1842). São quatro leituras por dia, com alguns capítulos divididos em passagens. O plano percorre o Antigo Testamento uma vez e os Salmos e o Novo Testamento duas vezes.

## Uso

- **Leitura de hoje** usa a data local no calendário de 365 dias. Em 29 de fevereiro há um dia livre para revisão, sem deslocar as datas seguintes.
- **Continuar leitura** abre a primeira passagem ainda não marcada, no primeiro dia incompleto. Também é possível abrir qualquer dia pela lista ou pelo número.
- Marque ou desmarque cada passagem manualmente. Um dia é concluído quando todas as suas passagens estão marcadas.
- O progresso é local ao dispositivo, separado pela URL da API e pelo identificador da conta. Não há sincronização entre aparelhos. Para acessar a área, a sessão precisa identificar uma conta do AppML. O identificador do token é usado apenas para separar o armazenamento local e nunca para autorizar uma operação no servidor.
- A leitura e o calendário funcionam offline depois da instalação. O aplicativo não oferece o texto da edição moderna da SBB.

## Edição e fontes

O texto incorporado é **Almeida Revista e Corrigida, Lisboa, 1911**, com grafia histórica. Não corresponde à revisão de 1995/2009 da Sociedade Bíblica do Brasil. Para distribuir uma edição moderna, obtenha a licença aplicável junto ao titular. Não há texto dessa edição moderna nos assets.

- Texto-base histórico: [Project Gutenberg, eBook 62383](https://www.gutenberg.org/ebooks/62383).
- Estruturação dos versículos e limites, dedicada a CC0: [mazza/biblia-arc1911](https://github.com/mazza/biblia-arc1911/tree/eda2823f85894a2b09f5c191186325467410739f). A importação remove marcações e notas de referência, preservando a grafia dos versículos. Os ajustes de numeração documentados pelo projeto de origem seguem os limites protestantes.
- Plano histórico: [M’Cheyne](https://ipbriopreto.org.br/plano-de-leitura-biblica-robert-murray-mcheyne/). As referências foram normalizadas a partir da transcrição [khornberg/readingplans](https://github.com/khornberg/readingplans/blob/c98f8adddf2350185475b722da985aeb26896455/mcheyne.json). Os intervalos de capítulos foram expandidos e os trechos de versículos preservados.

## Dados e validação

O arquivo `app/src/main/assets/bible/plan.json` contém a ordem dos livros, os limites de cada capítulo e as passagens dos dias. Os arquivos `arc1911/<USFM>.json` contêm matrizes de capítulos e versículos, indexadas a partir de zero no JSON. Os números das referências começam em 1.

Execute:

```sh
python3 scripts/validate-bible.py
gradle :app:testDebugUnitTest :app:assembleDebug
```

O validador verifica os 66 livros, 1.189 capítulos, 31.104 versículos, 365 dias e a cobertura de cada versículo. Ao trocar de edição ou plano, revise as referências e a chave de progresso antes de publicar uma nova versão.

## Interface Android

O plano e o leitor são páginas HTML locais exibidas em um WebView sem JavaScript. Os arquivos Bootstrap 5.3.3, as imagens do rodapé e as regras de estilo do cabeçalho seguem o Rails. O WebView fornece apenas os arquivos permitidos da pasta `bible-ui` e bloqueia requisições externas.

Ao abrir a Bíblia pelo site, o aplicativo preserva os links disponíveis no menu atual. Cada link permitido abre a página correspondente no WebView do Rails. Sem acesso ao site, o plano, os versículos e as marcações continuam disponíveis. A navegação do site exige conexão.

Os testes `BibleHtmlTest` e `BibleMenuTest` verificam a marcação, o progresso exibido, o escape do texto e os limites das rotas.

## Reimportação

Os scripts usam entradas locais e gravam em um destino explícito. Para conferir uma atualização, gere primeiro em uma pasta temporária.

```sh
python3 scripts/import-arc1911.py --canon /caminho/biblia-arc1911/canon --output /tmp/arc1911
python3 scripts/import-mcheyne.py --source /caminho/readingplans/mcheyne.json --output /tmp/plan.json
```

Compare os resultados com os assets antes de substituí-los e execute o validador. Se o plano mudar, incremente a versão da chave em `BiblePlan.progressKey` para não misturar marcações de planos diferentes.
