# Política de Privacidade — FinanceUp

Última atualização: 10 de dezembro de 2026.

O FinanceUp é um aplicativo de controle financeiro pessoal para Android.
Esta política explica quais dados o app coleta, como usa e como você
controla tudo isso. Se você não concordar com esta política, não use o app.

## Resumo

- Seus lançamentos financeiros ficam **no seu celular** (banco local Room).
  Não temos servidor próprio e não recebemos seus dados.
- O backup no Google Drive é **opcional** e só acontece se você conectar
  sua conta Google e mantiver o backup ativado.
- A leitura de notificações bancárias é **opcional** e serve apenas para
  sugerir lançamentos, que você aprova ou descarta.
- A extração por IA de comprovantes usa o Google (Firebase AI Logic /
  Gemini) **somente quando você usa esse recurso**.
- Não vendemos dados, não exibimos publicidade e não compartilhamos seus
  dados com terceiros para fins de marketing.

## 1. Dados armazenados no aparelho

O app armazena localmente, no banco de dados Room do seu celular:

- transações (valor, data, descrição, categoria, conta/cartão, recorrência,
  lembretes e notas);
- categorias e orçamentos mensais;
- contas (carteiras), cartões de crédito e metas de poupança;
- preferências (tema, backup automático, trava por biometria e quais apps
  bancários você escolheu monitorar).

Esses dados **não saem do aparelho** por ação do app, exceto nos casos das
seções 2 e 3 abaixo, sempre por sua escolha. Desinstalar o app apaga os
dados locais (salvo o backup, se você tiver feito um — veja a seção 2).

## 2. Backup no Google Drive (opcional)

Se você conectar sua conta Google e ativar o backup:

- o app envia um arquivo de backup com seus dados financeiros para a
  **sua conta do Google Drive**, para que você possa restaurar em outro
  aparelho;
- o backup automático, quando ativado, envia o arquivo alguns minutos após
  alterações nos dados e uma vez por dia. Ele só funciona com a conta
  conectada e pode ser desativado a qualquer momento nos Ajustes do app;
- o arquivo de backup fica sob o controle da sua conta Google e das
  políticas do Google. Para apagar o backup, apague o arquivo no Google
  Drive e/ou revogue o acesso do app em sua conta Google.

Sem a sua conta Google conectada, não há backup nem envio de dados ao Drive.

## 3. Extração por IA de comprovantes (opcional)

Quando você fotografa um cupom fiscal, comprovante Pix/cartão, ou cola o
texto de uma notificação para extrair os dados:

- a imagem ou o texto é enviado ao **Google, por meio do Firebase AI Logic
  (modelos Gemini)**, somente para devolver os dados extraídos
  (estabelecimento, valor, data, parcelas e categoria);
- o envio acontece **apenas quando você usa esse recurso**. O app não envia
  suas transações para a IA em nenhum outro momento;
- o processamento segue as políticas do Google Cloud / Firebase e os dados
  podem ser tratados nos servidores do Google. Não controlamos essa etapa.

## 4. Leitura de notificações bancárias (opcional)

Se você ativar o acesso a notificações do app:

- o app lê notificações dos seguintes bancos e carteiras, **e somente
  deles**: Nubank, Banco Inter, Caixa, Caixa Tem, Itaú, Bradesco,
  Santander, InfinitePay, PicPay, Mercado Pago e Google Wallet;
- o objetivo é **sugerir lançamentos** (valor, estabelecimento e categoria)
  a partir de notificações de compras, Pix e vendas. Cada sugestão fica
  pendente para você **aprovar ou descartar** — nada é registrado
  automaticamente;
- o conteúdo das notificações é processado **no aparelho** pelo parser do
  app. Ele **não é enviado** a nenhum servidor do app e **não é usado**
  para nenhum outro fim;
- o app **não lê** notificações de outros aplicativos (mensagens, e-mail,
  redes sociais ou outros bancos não listados). Códigos de verificação,
  senhas e ofertas são ignorados pelo parser;
- você pode desativar o acesso a qualquer momento em Ajustes do Android →
  Apps → FinanceUp → Acesso a notificações, ou dentro do app, em Ajustes.
  Desativar não apaga seus lançamentos já registrados.

### Nota para a Play Store (permissão sensível)

O FinanceUp usa a permissão de acesso a notificações
(`BIND_NOTIFICATION_LISTENER_SERVICE`) **exclusivamente** para a
finalidade descrita acima: ler notificações dos bancos listados e sugerir
lançamentos financeiros, sempre com aprovação do usuário. O app não coleta
notificações para outros fins, não as transmite a terceiros e não as usa
para publicidade, perfilamento ou qualquer funcionalidade não relacionada
ao controle financeiro.

## 5. Outros dados e serviços

- **Firebase App Check:** o app usa o App Check (reCAPTCHA) para proteger
  as chamadas ao Firebase AI Logic contra uso indevido. Ele não coleta seus
  dados financeiros.
- **Avisos do sistema:** o app lê avisos públicos publicados pelo
  desenvolvedor (Cloud Firestore) e os exibe na central de notificações.
  É somente leitura: nenhum dado seu é enviado nessa consulta. A
  autenticação por e-mail/senha (Firebase Authentication) existe apenas
  na área reservada do desenvolvedor, para publicar esses avisos;
  usuários comuns não têm conta no app.
- **Login Google (opcional):** usado apenas para o backup no Google Drive,
  via Credential Manager. O app não acessa seu e-mail, contatos ou outros
  dados da conta Google.
- **Biometria:** a trava por biometria, quando ativada, usa apenas o
  sensor do aparelho. Nenhum dado biométrico sai do celular.
- **Sem publicidade e sem rastreamento:** o app não exibe anúncios, não
  usa SDKs de publicidade e não vende, aluga ou compartilha seus dados com
  terceiros para marketing.

## 6. Retenção e exclusão

- Os dados locais ficam no aparelho até você apagá-los no app ou
  desinstalar o aplicativo.
- O arquivo de backup no Google Drive permanece na sua conta até você
  apagá-lo no Drive.
- Para apagar todos os seus dados: use "Resetar o app" em Ajustes → Backup
  e dados (marcando, se quiser, apagar também o backup no Drive), revogue o
  acesso do app na sua conta Google e desinstale o aplicativo.

## 7. Segurança

- Os dados ficam no banco local do aparelho, sem transmissão a servidor
  próprio.
- O acesso ao app pode ser protegido por biometria (opcional).
- Nenhum sistema é 100% seguro: proteja seu aparelho com bloqueio de tela
  e mantenha o aplicativo atualizado.

## 8. Crianças

O app não é destinado a menores de 18 anos e não coleta dados de crianças.

## 9. Alterações nesta política

Se esta política mudar, a data de “Última atualização” no topo será
revisada e a nova versão passará a valer a partir da atualização do app.
Para publicar o app na Play Store, esta política deve ser hospedada em uma
URL pública e o link informado no Play Console.

## 10. Contato

Dúvidas sobre privacidade e seus dados: entre em contato com o
desenvolvedor do app pelos canais informados na ficha do aplicativo na
Play Store (a ser preenchido na publicação).
