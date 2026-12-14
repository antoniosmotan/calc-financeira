# CALC FINANCEIRA

Calculadora financeira para Android, em português, com juros simples e
compostos, usuários separados no aparelho e índices oficiais do Banco
Central atualizados automaticamente ao entrar.

![Ícone da CALC FINANCEIRA](icone.svg)

## O que o app faz

- **Boas-vindas com carregamento** e **seleção de usuários**: inserir,
  excluir e trocar de usuário. Cada usuário tem histórico, cálculos
  salvos, ajustes e foto próprios, guardados apenas no aparelho.
  Nenhum dado vem pré-cadastrado.
- **Calculadora em 4 modos**, em tela estática, iniciando sem valores:
  - **Básico** — VP, VF, TAXA, N e PMT com teclado próprio;
  - **Financeira** — cálculo de VP/VF/TAXA/N/PMT e ferramentas como
    VPL, TIR, amortização, fluxo de caixa, taxa equivalente e payback;
  - **Investimentos** — projeção de patrimônio com aportes, inflação,
    meta e atalhos de Poupança, CDB 100% CDI, Tesouro IPCA+ e
    Ações/FIIs;
  - **Empréstimo** — simulação SAC e Price com tabela, CET,
    antecipação, saldo devedor, seguro e comparação.
- **Juros simples e compostos** com seletor visível: no regime simples
  só aparecem as opções desse regime (juros, desconto, taxa
  proporcional, montante); no composto, todas as ferramentas.
- **Índices do Banco Central** (Selic, CDI, poupança e IPCA de 12
  meses) buscados na API oficial do BCB ao entrar na calculadora, com
  data/hora da atualização. Sem internet, o app usa o último valor
  conhecido e avisa.
- **Histórico** com busca e filtros, **Salvos** e **Análises** com
  gráficos.
- **Ajustes completos**: foto do usuário (galeria), moeda, período da
  taxa (% a.a./% a.m.), casas decimais, capitalização e amortização
  padrão, separador decimal, arredondamento, tema escuro/claro/sistema,
  notificações com lembrete diário, **proteção de tela com PIN e
  impressão digital**, **backup** exportável (salve no Google Drive
  pelo seletor de arquivos do Android) e restauração, manter tela
  ligada, vibração e som das teclas, exportar histórico em CSV.

## Instalar o APK

Baixe o `calc-financeira.apk` na página de **Releases** deste
repositório, toque no arquivo no Android e confirme em **Instalar**.
Se o Android pedir, permita "instalar apps desconhecidos" para o
navegador/arquivos — é o caminho normal de app fora da loja.

> O APK é assinado com chave de desenvolvimento: instala normalmente
> fora da loja, mas não é uma assinatura de publicação na Play Store.
> Os dados ficam só no aparelho e não sincronizam com nenhum servidor.

Requisitos: Android 7.0 ou superior.

## Compilar a partir do código

Sem Gradle: o `build.sh` usa `aapt2`, `javac`, `d8`, `zipalign` e
`apksigner` diretamente.

Pré-requisitos: JDK 17, Android SDK com build-tools 34.0.0 e platform
android-34, Python 3 com Pillow (para gerar os ícones PNG, que não
ficam no repositório).

```bash
# 1. Gere um keystore de desenvolvimento (uma vez) e guarde a senha fora do código
keytool -genkeypair -keystore out/debug.keystore -alias androiddebugkey \
  -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug"

# 2. Informe a senha por variável de ambiente e compile
export KEYSTORE_PASS="a-senha-do-seu-keystore"
./build.sh
```

O APK sai em `../calc-financeira.apk`. Variáveis opcionais:
`JAVA_HOME`, `ANDROID_HOME`, `KEYSTORE`, `KEY_ALIAS`.

Estrutura: `AndroidManifest.xml`, código Java em
`src/com/antonio/calcfinanceira/`, interface em
`assets/calc-financeira.html` (HTML/CSS/JS embutido na WebView) e
recursos em `res/`.

## Licença

MIT — veja [LICENSE](LICENSE).
