# Calculadora Científica — Android

Versão de teste com motor matemático Kotlin e interface Android em português.

## Baixar e enviar pelo WhatsApp

1. Abra [Releases](https://github.com/777pedrolacerda/calculadora-cientifica/releases).
2. Na versão de teste mais recente, abra **Assets** e baixe **calculadora-cientifica.apk**.
3. No WhatsApp Web, selecione o clipe → Documento → APK.

O APK é destinado a testes em Android 8.0 (API 26) ou superior, não à Play Store. Pode ser necessário autorizar a instalação de fontes desconhecidas para o aplicativo que abre o arquivo. Uma versão de teste anterior com outra assinatura pode precisar ser desinstalada.

## Desenvolvimento

O projeto Gradle fica em `scientific-calculator/`. O workflow na raiz usa Gradle 8.11.1 instalado no runner, JDK 17 e Android SDK 35. Executa os testes JVM, compila o APK e verifica a assinatura antes de publicar uma pré-release. A compilação dos testes Android não equivale à execução em emulador.

Exemplos: `2^3^2`, `1/3+1/6`, `sin(30)` em DEG, `root(4,81)`, `polar(3,4)`.
