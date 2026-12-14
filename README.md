# CALC FINANCEIRA

Calculadora financeira para Android, feita por Antonio Soares Mota Neto.

## Funcionalidades

- Juros simples e compostos (valor presente, valor futuro, taxa, períodos e prestação)
- Investimentos com aportes, inflação e meta
- Empréstimo SAC e Price, com tabela de amortização, CET, antecipação e saldo devedor
- VPL, TIR e payback
- Usuários com foto, proteção por PIN e biometria
- Índices do Banco Central (Selic, CDI, poupança e IPCA) atualizados ao entrar no app
- Histórico e cálculos salvos, com exportação

Os dados ficam no aparelho. A internet é usada apenas para buscar os índices
públicos do Banco Central.

## Como compilar

Projeto Android padrão (Gradle):

```sh
./gradlew assembleDebug
```

Requer JDK 17 e Android SDK (compileSdk 34, minSdk 24).

## Download

APKs publicados nas [releases](https://github.com/antoniosmotan/calc-financeira/releases).

## Licença

MIT — veja [LICENSE](LICENSE).
