# FinanceUp

Controle financeiro mensal para Android, em tons pastéis: registre receitas e
despesas, acompanhe o saldo do mês, controle orçamentos por categoria, cartões
de crédito com parcelamento, metas de poupança e lembretes de vencimento.

Os dados ficam no celular (banco local Room). O backup no Google Drive é
opcional e o lançamento automático por notificação bancária só acontece se
você ativar e aprovar — nada é enviado sem a sua ação. Veja a
[Política de Privacidade](PRIVACY_POLICY.md).

## O que o app faz

- **Transações:** receitas e despesas com valor, categoria, descrição, data,
  conta ou cartão, recorrência e lembrete de vencimento.
- **Saldo do mês e gráfico:** quanto entrou, quanto saiu e para onde o
  dinheiro foi, por categoria e por mês.
- **Orçamento por categoria:** meta mensal por categoria, com alerta.
- **Cartões de crédito:** limite, dia de fechamento e de vencimento,
  parcelamento (até 24x) e pagamento da fatura.
- **Metas de poupança:** objetivo, valor guardado e prazo, com aportes.
- **Leitura de notificações bancárias (opcional):** o app pode ler as
  notificações dos seus bancos e sugerir o lançamento correspondente. Cada
  sugestão fica pendente para você aprovar ou descartar — nada entra no seu
  controle sozinho. Apps monitorados: Nubank, Banco Inter, Caixa, Caixa Tem,
  Itaú, Bradesco, Santander, InfinitePay, PicPay, Mercado Pago e Google Wallet. A leitura
  de notificações é um recurso sensível do Android e precisa ser ativada por
  você em Ajustes do app (veja “Permissões” abaixo).
- **Extração por IA de comprovantes (opcional):** fotografe um cupom fiscal,
  comprovante Pix/cartão ou cole o texto de uma notificação e o app usa o
  Firebase AI Logic (Gemini) para extrair estabelecimento, valor, data,
  parcelas e categoria. Só acontece quando você usa esse recurso.
- **Backup no Google Drive (opcional):** ao conectar sua conta Google, o
  salvamento automático envia o backup alguns minutos após alterações e uma
  vez por dia (dá para desligar nos Ajustes). Restauração guarda antes uma
  cópia local de segurança. Desconectar ou desativar não apaga os dados
  locais nem o arquivo que já está no Drive.
- **Resetar o app:** em Ajustes → Backup e dados, com confirmação em duas
  etapas; opcionalmente apaga também o backup no Drive.
- **Exportação:** relatório mensal em CSV.
- **Segurança:** trava por biometria (opcional) e dados locais sem
  sincronização com servidor próprio.

## Como compilar e rodar

### Pré-requisitos

- JDK 21 (Temurin ou outro OpenJDK 21)
- Android SDK com `platforms;android-36` e `build-tools;36.0.0`
- Android Studio (recomendado) ou Gradle pela linha de comando
- Android 7.0 (API 24) ou superior no aparelho

### Pela linha de comando

```bash
export JAVA_HOME=/caminho/para/jdk-21
export ANDROID_HOME=/caminho/para/android-sdk
export PATH=$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$PATH

./gradlew :app:testDebugUnitTest   # testes unitários
./gradlew :app:assembleDebug      # gera o APK de depuração
```

O APK de depuração fica em
`app/build/outputs/apk/debug/app-debug.apk`.

### No Android Studio

Abra a pasta do projeto, aguarde a sincronização do Gradle e rode com o
botão ▶ em um aparelho ou emulador com API 24 ou superior.

### Release (Play Store)

O build de release precisa de um keystore próprio, fora do repositório:

```bash
export KEYSTORE_PATH=/caminho/para/meu-upload-key.jks
export STORE_PASSWORD=...
export KEY_PASSWORD=...
./gradlew :app:assembleRelease
```

O `applicationId` é `com.leancelot.financeup` e o `versionCode`/`versionName`
estão em `app/build.gradle.kts`. Antes de publicar, leia a seção
“Publicação na Play Store” abaixo.

### Firebase (opcional, só para a extração por IA)

O app usa o Firebase AI Logic, o App Check e o Cloud Firestore (coleção
pública `avisos`, somente leitura para os usuários, para os avisos do
sistema exibidos na central de notificações). A escrita de avisos é
feita pelo desenvolvedor na área reservada do app (5 toques na versão,
em Ajustes → Sobre), com login e-mail/senha do Firebase Authentication;
as regras do Firestore só aceitam escrita dessa conta. Usuários comuns
não têm conta nem enviam dados. Sem o arquivo de configuração,
o build compila (o plugin `google-services` está em modo `WARN`), mas a
extração por IA não funciona em tempo de execução.

1. Crie um projeto no [Console do Firebase](https://console.firebase.google.com/)
   e cadastre o app Android com o pacote `com.leancelot.financeup`.
2. Baixe o `google-services.json` e coloque em `app/google-services.json`.
   Esse arquivo **não** deve ser versionado (já está no `.gitignore`).
3. Opcionalmente, defina `GOOGLE_OAUTH_WEB_CLIENT_ID` como variável de
   ambiente (ou no GitHub Secrets) para o login do Google Drive via
   Credential Manager. Veja o `.env.example`.

Modelos Gemini usados (verificados em 2026-12-10 na página oficial de
modelos suportados do Firebase AI Logic,
<https://firebase.google.com/docs/ai-logic/models>, e na página de modelos
do Gemini, <https://ai.google.dev/gemini-api/docs/models>):

- Principal: `gemini-4-hydrogen` (Stable, lançado em 12/11/2026)
- Fallback: `gemini-3.5-flash-lite` (Stable, lançado em 21/07/2026)

Se o Google aposentar um deles, atualize o nome em
`app/src/main/java/com/leancelot/financeup/core/ai/TransactionAiExtractor.kt`
e teste antes de publicar.

## Permissões

| Permissão | Para quê | Obrigatória? |
| --- | --- | --- |
| Internet | Firebase AI (só ao extrair comprovante), leitura de avisos do sistema e backup no Drive | Não para o uso básico |
| Acesso à rede | Verificar conectividade | Não |
| Notificações | Lembretes de vencimento | Não |
| Receber após reiniciar | Reagendar lembretes | Não |
| **Acesso a notificações (NotificationListener)** | **Ler notificações bancárias e sugerir lançamentos** | **Não — recurso opcional** |

**Acesso a notificações — leia com atenção:** essa é uma permissão sensível
do Android. O FinanceUp a usa somente para ler notificações dos bancos
listados acima e sugerir lançamentos, que ficam pendentes até você aprovar.
O app não lê notificações de outros apps (mensagens, e-mail, redes sociais),
não envia o conteúdo das notificações para nenhum servidor e não usa essa
permissão para nenhum outro fim. Você pode ativar ou desativar o acesso a
qualquer momento em Ajustes do Android → Apps → FinanceUp → Acesso a
notificações, ou dentro do app, em Ajustes. Sem essa permissão, o app
continua funcionando normalmente com lançamento manual.

Também é pedida, em tempo de execução, a permissão de notificações do
Android 13+ (para os lembretes) — negar não impede o uso do app.

## Dados e backup

- Os dados (transações, categorias, contas, cartões e metas) ficam no banco
  local Room, no aparelho, e não são enviados a nenhum servidor do app.
- O backup no Google Drive só acontece se você conectar sua conta Google e
  mantiver o backup automático ativado (ele liga ao conectar e pode ser
  desligado). O arquivo de backup fica na sua conta do Google Drive e só é
  apagado se você pedir no reset ou apagar direto no Drive.
- A extração por IA envia a imagem ou o texto do comprovante ao Google
  (Firebase AI Logic / Gemini) somente quando você usa esse recurso, para
  devolver os dados extraídos. Veja a Política de Privacidade.
- Não há conta, rastreamento por publicidade nem venda de dados.

## Testes e CI

- Testes unitários e Robolectric: `./gradlew :app:testDebugUnitTest`
- Lint: `./gradlew :app:lintDebug`
- O workflow `.github/workflows/android-ci.yml` roda, a cada push para
  `main`: verificação de segredos, testes, lint, build do APK de depuração
  (publicado como artefato `financeup-debug-apk`) e, quando os secrets de
  assinatura estão configurados, o build de release.

## Publicação na Play Store (pendências)

Antes de publicar, ainda falta:

1. **Keystore de release próprio** — gerar um keystore de upload, guardar
   fora do repositório e configurar `KEYSTORE_PATH`, `STORE_PASSWORD` e
   `KEY_PASSWORD` (no CI, como GitHub Secrets). O keystore de depuração
   não serve para publicar.
2. **Conta de desenvolvedor do Google Play** — criar a conta, pagar a taxa
   e preencher os dados do app.
3. **Política de privacidade publicada** — hospedar a
   `PRIVACY_POLICY.md` em uma URL pública e informar o link no Play
   Console (obrigatório para apps que acessam dados do usuário).
4. **Declaração de acesso a notificações** — no Play Console, declarar o
   uso da permissão sensível de acesso a notificações, justificando que
   ela serve apenas para sugerir lançamentos a partir de notificações
   bancárias, com aprovação do usuário. Apps com essa permissão passam
   por revisão adicional do Google.
5. **Ícone, capturas de tela e descrição** da ficha na loja.
6. **Testes em aparelho real** — validar o lançamento por notificação nos
   bancos que você usa, o backup/restauração no Drive e a extração por IA
   com um `google-services.json` do seu projeto Firebase.
7. **Revisão dos modelos Gemini** — confirmar que `gemini-4-hydrogen` e
   `gemini-3.5-flash-lite` continuam suportados na data da publicação.

## Estrutura do projeto

- `app/src/main/java/com/leancelot/financeup/` — código Kotlin
  (Jetpack Compose, Room, WorkManager, DataStore)
- `app/src/main/java/com/leancelot/financeup/core/` — domínio, banco de
  dados, notificações, IA, Drive e exportação
- `app/src/main/java/com/leancelot/financeup/ui/` — telas e componentes
- `app/src/test/` — testes unitários (inclui o parser de notificações,
  parcelamento e exportação CSV)
- `.github/workflows/android-ci.yml` — CI (testes, lint e APK)

## Licença

Projeto pessoal, sem licença definida no momento.
