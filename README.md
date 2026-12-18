# appML-Mobile

Aplicativo Android do appML. A interface principal exibe as páginas do Rails no WebView, usando o HTML, CSS, sessão Devise e permissões do próprio site. Os cards, o cabeçalho azul, a navegação e os formulários acompanham a versão publicada. Não existe uma aba de notificações no menu.

O menu acrescenta acesso ao formulário de perfil do Devise e à leitura bíblica nativa. A Bíblia também pode ser aberta na tela inicial de configuração ou sem conexão. O botão Voltar do Android percorre o histórico. Links externos abrem no aplicativo apropriado. A cópia do Pix usa a área de transferência do Android.

## Configuração

Requer JDK 17, Android SDK 35 e Gradle 8.7.

```sh
gradle :app:testDebugUnitTest :app:assembleDebug :app:lintDebug
```

Na primeira abertura, informe a URL HTTPS da versão web. O aplicativo usa a validação normal de certificados do Android e não permite conexões HTTP. Se o site ainda estiver disponível apenas por HTTP, será necessário configurar HTTPS no servidor.

Também é possível definir o endereço na compilação.

```sh
gradle :app:assembleDebug -PappmlWebUrl=https://seu-dominio/ -PappmlApiUrl=https://seu-dominio/api/
```

As URLs devem terminar em `/`. A API legada opcional usa HTTPS. Sem endereço configurado, o app solicita o endereço web ao abrir. Atualizações do aplicativo são instaladas pelo usuário.

## Sessão e leitura

A sessão web substitui o login nativo anterior. Na primeira abertura pode ser necessário entrar novamente. O progresso bíblico fica no dispositivo, separado por endereço web e identidade da conta. Progresso gravado pela versão anterior com identificação numérica permanece no dispositivo e não é associado automaticamente à nova sessão. Sem conta identificada, o progresso da leitura é guardado localmente em um perfil de visitante separado.

Notificações do navegador dependem dos recursos de push do navegador e da infraestrutura do site. O WebView não oferece Web Push nativo. A versão anterior do serviço de consulta em segundo plano usa a sessão nativa e não é iniciada pelo novo fluxo web.

## API Rails

O repositório appML contém endpoints JSON adicionais em `/api/mobile/v1` na branch `gpt_work`. A interface Android funciona com as páginas web existentes. Os endpoints precisam ser implantados separadamente no servidor Rails. Consulte `docs/mobile-api-v1.md` no repositório Rails.

## Bíblia

A leitura usa o plano de M’Cheyne em 365 dias e o texto offline da Almeida Revista e Corrigida de Lisboa de 1911. Consulte [fontes e validação](docs/leitura-biblica.md).

O plano e o leitor usam o Bootstrap 5.3.3 e os estilos do cabeçalho, menu e rodapé do Rails. A interface bíblica funciona offline. Os links do menu para outras páginas abrem a versão web quando disponível.

## Versão

A versão padrão é definida em `gradle.properties`. O workflow Android validation testa, compila e publica o APK de debug como artefato. Commits de publicação marcados com `[tag-mobile]` criam a tag anotada da versão após a validação. Tags existentes nunca são sobrescritas.
