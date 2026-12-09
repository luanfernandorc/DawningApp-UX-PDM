# Dawning

Aplicativo Android para organização de atividades, hábitos e compromissos, desenvolvido como projeto acadêmico do curso Técnico em Informática do Instituto Federal do Norte de Minas Gerais (IFNMG).

## Identificação

| Campo | Informação |
|---|---|
| Aplicativo | Dawning |
| Versão | 2.0 |
| Turma | 3º ano — Técnico em Informática |
| Início e entrega | 15/11/2026 |
| Instituição | Instituto Federal do Norte de Minas Gerais (IFNMG) |
| Contato | dawning.apps@gmail.com |

### Equipe

- Luan F.
- João Davi
- Arthur Pereira
- Arthur Neres
- Luca S.

## Funcionalidades

- Tela Início com botão "Nova atividade" em destaque, resumo do dia, atividades de hoje (conclusão com um toque e opção Desfazer), próximos prazos e próxima atividade.
- Cadastro, edição, exclusão e conclusão de hábitos e tarefas, com prioridade, categoria, horário e notas.
- Recorrência semanal (dias à escolha) ou mensal (dia do mês, com ajuste automático em meses curtos).
- Lembretes no horário, lembrete antecipado (5 min a 1 h) e alerta de atividades atrasadas.
- Rotina por dia e semana, com pesquisa e filtros por prioridade e tipo.
- Calendário com visão mensal ou semanal (seletor na própria tela e visão padrão em Configurações), compromissos, anotações e lembretes.
- Estados vazios com atalho para cadastrar atividades e prazos.
- Tema claro/escuro, primeiro dia da semana configurável e mensagem de boas-vindas na primeira abertura.
- Backup local por exportação e importação de arquivo JSON.
- Persistência local com Room sobre SQLite, funcionando sem internet.

## Tecnologias

- Kotlin
- Android SDK
- AndroidX / AppCompat
- Room
- Coroutines e Lifecycle
- XML para interfaces
- Gradle Kotlin DSL

## Requisitos de desenvolvimento

- Android Studio compatível com Android Gradle Plugin 8.6.0.
- JDK 17.
- Android SDK 34.
- Dispositivo ou emulador com Android 7.0 (API 24) ou superior.
- Gradle Wrapper 8.7, incluído no repositório.

## Executar o projeto

1. Clone o repositório ou baixe o código-fonte.
2. No Android Studio, selecione **File → Open** e abra a pasta raiz que contém `settings.gradle.kts`.
3. Aguarde a sincronização do Gradle.
4. Conecte um dispositivo Android com depuração USB habilitada ou inicie um emulador.
5. Selecione a configuração `app` e execute o projeto.

### Compilar pelo terminal

Linux ou macOS:

```bash
./gradlew assembleDebug
```

Windows:

```bat
gradlew.bat assembleDebug
```

O APK de depuração será gerado em `app/build/outputs/apk/debug/`.

## Estrutura do repositório

```text
Dawning/
├── app/
│   ├── src/main/
│   │   ├── java/com/example/dawningapp/
│   │   │   ├── data/              # Entidades, DAOs e banco Room
│   │   │   ├── MainActivity.kt
│   │   │   ├── ActivityRotina.kt
│   │   │   ├── ActivityCalendario.kt
│   │   │   ├── ActivityConfiguracoes.kt
│   │   │   └── NotificacoesDawning.kt
│   │   └── res/                   # Layouts, cores, ícones e temas
│   └── build.gradle.kts
├── gradle/
├── README.md
└── settings.gradle.kts
```

## Publicação no GitHub

1. Crie um repositório público no GitHub com o nome `Dawning`.
2. Não marque as opções de criação automática de README, `.gitignore` ou licença, pois esses arquivos já estão neste projeto.
3. Abra um terminal na pasta raiz do projeto.
4. Execute os comandos abaixo, substituindo o endereço pelo URL do repositório criado:

```bash
git init
git add .
git commit -m "Dawning 2.0"
git branch -M main
git remote add origin https://github.com/SEU-USUARIO/Dawning.git
git push -u origin main
```

5. No GitHub, acesse **Settings → General → Danger Zone** apenas para conferir que a visibilidade está como **Public**; não é necessário alterar outras configurações.
6. Para registrar a versão acadêmica, abra **Releases → Create a new release**, use a tag `v2.0` e o título `Dawning 2.0`.

> A licença de uso do código deve ser definida pela equipe antes de adicionar um arquivo de licença. Um repositório público permite visualizar e baixar o código, mas não concede automaticamente permissões amplas de reutilização.

### Atualizações futuras

Após modificar o código, revise e teste as alterações no Android Studio. Em seguida:

```bash
git add .
git commit -m "Descrição objetiva da alteração"
git push
```

## Contato

Dúvidas e informações sobre o projeto: **dawning.apps@gmail.com**.

## Histórico de versões

### 2.0 - UX e funcionalidades

- Formulário de atividade curto: repetição, lembrete e notas ficam em "Mais opções", e os botões Salvar e Cancelar ficam fixos no rodapé.
- Botão "Nova atividade" em destaque na Início e conclusão de atividades pela própria Início, com Desfazer.
- Alvos de toque de 48dp, textos maiores, mais contraste e descrições para leitores de tela.
- Recorrência mensal, lembrete antecipado, alerta de atrasadas e visão semanal do calendário.
- Cartões com prioridade em etiqueta colorida, horário e categoria em etiquetas separadas e ícone de olho para ver os detalhes.
- Exclusão dentro dos detalhes, com confirmação e opção Desfazer.

### 1.1 - Design

- Nova identidade visual, com ícone gerado a partir de `logo.png` (adaptativo, redondo e monocromático para Android 13+).
- Tipografia Poppins e componentes Material 3 com cantos arredondados.
- Criação de atividades e compromissos em painéis inferiores, com seletores de data e horário, chips de prioridade e categorias sugeridas.

### 1.0

- Versão inicial entregue em 15/11/2026.
