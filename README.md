# appML-Mobile

Aplicativo Android do projeto AppML.

## Executar

Instale JDK 17, Android SDK 35 e Gradle 8.7. Execute gradle :app:assembleDebug e gradle :app:testDebugUnitTest.

O endereço da API pode ser configurado com -PappmlApiUrl=https://seu-dominio/api/. O padrão mantém o endereço legado conforme a decisão ML-001.

## Integração

O formulário de decisões orientou a implementação desta branch. Consulte o [Contrato da API](docs/api-mobile.md) e a [Integração Rails](server-integration/README.md) para instalar os endpoints no servidor. Os fluxos administrativos dependem das capacidades retornadas pela API.

O workflow Android validation executa testes unitários, compilação e lint no GitHub Actions.
