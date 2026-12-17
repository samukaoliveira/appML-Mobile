# appML-Mobile

Aplicativo Android do projeto AppML.

## Executar

Instale JDK 17, Android SDK 35 e Gradle 8.7. Execute gradle :app:assembleDebug e gradle :app:testDebugUnitTest.

O endereço da API pode ser configurado com -PappmlApiUrl=https://seu-dominio/api/. O padrão mantém o endereço legado conforme a decisão ML-001.

## Leitura anual da Bíblia

O menu **Leitura anual da Bíblia** abre o plano de M’Cheyne em 365 dias, com texto offline da Almeida Revista e Corrigida de Lisboa (1911). O progresso é guardado neste dispositivo por conta. Consulte [fontes, limites e validação](docs/leitura-biblica.md).

## Integração

O formulário de decisões orientou a implementação desta branch. Consulte o [Contrato da API](docs/api-mobile.md) e a [Integração Rails](server-integration/README.md) para instalar os endpoints no servidor. Os fluxos administrativos dependem das capacidades retornadas pela API.

O workflow Android validation executa testes unitários, compilação e lint no GitHub Actions.
