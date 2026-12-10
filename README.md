# BetterTell

Transforma o `/tell` (sussurro), o `/msg` e o `/w` do **Minecraft Java** numa janela de conversas, com uma conversa para cada jogador.

Vem em duas formas, escolha uma (ou use as duas):

| | **Fabric** (`fabric/`) | **Paper** (`paper/`) |
| --- | --- | --- |
| Onde instala | No jogo de cada jogador (mod client-side) | Só no servidor (plugin) |
| Os jogadores precisam instalar algo? | Sim, o mod e o Fabric API | **Não**, funciona no Minecraft vanilla |
| Funciona em qualquer servidor | Sim, até sem plugins | Só no servidor que tiver o plugin |
| Janela | Janela própria no estilo do inventário | Diálogo do jogo (1.21.7+) ou livro (1.21 a 1.21.6) |

**Versões do Minecraft:**

| | Fabric | Paper |
| --- | --- | --- |
| 1.21, 1.21.1 | ✔ | ✔ |
| 1.21.2 | ✔ | (o Paper não lançou essa versão) |
| 1.21.3 a 1.21.11 | ✔ | ✔ |
| 26.1 | ✔ | (o Paper não lançou essa versão) |
| 26.1.1, 26.1.2, 26.2, 26.3, 26.4 | ✔ | ✔ |

Os `.jar` prontos ficam em [`releases/`](releases/), um para cada versão do Minecraft. As versões antigas do BetterTell (1.0.0 a 1.3.0) continuam em [`releases/old/`](releases/old/).

---

## Fabric (mod client-side)

| Tema claro, com o menu da conversa | Tema oceano, buscando "vila" |
| --- | --- |
| ![BetterTell Fabric](docs/screenshot.png) | ![Tema oceano e busca](docs/ocean-search.png) |

<details><summary>Tema escuro</summary>

![Tema escuro](docs/dark.png)

</details>

<details><summary>English / Português / Español</summary>

![Idiomas](docs/languages.png)

</details>

### O que ele faz

- **Uma conversa por jogador**, com a cabeça da skin, o indicador de online e o número de mensagens não lidas.
- **Fileira de jogadores do servidor** no topo: role com as setas `<` `>` ou a roda do mouse e clique em alguém para começar a conversa.
- **Mensagem não entregue**: se o servidor recusar a mensagem (jogador offline, bloqueado, mensagens desativadas, você está mutado...), ela fica em vermelho com **✘ Não entregue** e aparece um aviso dizendo que não dá para enviar mensagens para aquele jogador, com a resposta do servidor. Reconhece as respostas do vanilla e dos plugins mais comuns, em português, inglês e espanhol.
- **Histórico salvo**: as conversas continuam lá depois de fechar o jogo, separadas por servidor (`config/bettertell/history/`).
- **Busca**: o campo **Buscar...** acima da lista filtra as conversas pelo nome ou pelo texto das mensagens (sem diferenciar acentos), destaca as mensagens encontradas em amarelo e rola até elas.
- **Menu da conversa** (botão **⋯**): **★ Fixar** no topo da lista, **Silenciar avisos** (sem som nem aviso na tela), **Bloquear jogador** e **Fechar conversa**.
- **Bloquear**: as mensagens de quem você bloqueou somem da janela e do chat, e a caixa de texto fica desativada até desbloquear.
- **Links clicáveis**: links nas mensagens ficam azuis e abrem (o jogo pergunta antes). **Clique com o botão direito** numa mensagem para copiá-la.
- **Contador de não lidas** no canto da tela (✉ 3) enquanto a janela está fechada.
- **Separadores de dia**: Hoje, Ontem ou a data entre as mensagens.
- **Temas**: claro, escuro e oceano, no botão ao lado do globo.
- **Cor dos balões**: 8 cores para as suas mensagens (verde, azul, roxo, laranja, rosa, ciano, vermelho, dourado), no botão com o quadradinho colorido.
- **Balões de mensagem**: as suas ficam à direita, as do outro jogador à esquerda, com horário.
- **Responder sem digitar comando**: escolha a conversa, escreva e aperte Enter. O mod manda o `/tell <jogador> <mensagem>` por você.
- **Aviso no canto da tela** (igual ao de conquista) e um som quando alguém te sussurra.
- **Opção de tirar os sussurros do chat normal** (botão `Chat: ✔/✘`).
- **Funciona em servidores com plugins**: reconhece o formato do vanilla e os mais comuns de plugins, como `[Steve -> eu] oi` (EssentialsX, CMI), `From [VIP] Steve: oi` / `To Steve: oi` e `Steve -> Você: oi`.
- **Português, English e Español**: segue o idioma do jogo, ou escolha no botão de globo 🌐 (Automático → English → Português → Español).

### Como usar

| Ação | Como |
| --- | --- |
| Abrir a janela | Tecla **U** (dá para mudar em Opções > Controles > Multijogador) |
| Abrir direto numa conversa | `/bettertell <jogador>` |
| Nova conversa | Digite o nome embaixo da lista e aperte Enter (**Tab** completa os jogadores online) |
| Enviar | Enter ou o botão **Enviar** |
| Rolar o histórico | Roda do mouse |
| Conversar com quem está no servidor | Clique na pessoa na fileira do topo (setas ou roda do mouse para navegar) |
| Fechar uma conversa | O **×** vermelho na conversa da lista (apaga as mensagens dela) |
| Fechar a janela | Botão **X** no canto ou Esc |
| Trocar o idioma | Botão de globo no topo da janela |
| Trocar o tema | Botão com a janelinha, ao lado do globo (claro → escuro → oceano) |
| Trocar a cor dos balões | Botão com o quadradinho colorido |
| Buscar | Campo **Buscar...** acima da lista |
| Fixar, silenciar, bloquear | Botão **⋯** no canto da conversa |
| Copiar uma mensagem | Botão direito do mouse na mensagem |
| Abrir um link | Clique no link |

### Instalação

1. Instale o [Fabric Loader](https://fabricmc.net/use/) da sua versão.
2. Coloque na pasta `mods` o [Fabric API](https://modrinth.com/mod/fabric-api) e o `bettertell-fabric-1.4.0+mc<versão>.jar` de `releases/fabric/`.
3. Java 25 para 26.x, Java 21 para 1.21.x (o launcher oficial já usa o certo).

### Configuração

O arquivo `config/bettertell.json` é criado na primeira vez que o jogo abre:

```json
{
  "command": "tell",
  "hideInChat": false,
  "toasts": true,
  "sound": true,
  "language": "auto",
  "theme": "light",
  "bubbleColor": "green",
  "saveHistory": true,
  "hudCounter": true
}
```

- `command`: o comando usado para enviar. Troque para `msg`, `w`, `m` etc. se o servidor usar outro.
- `hideInChat`: `true` tira os sussurros do chat normal (o mesmo que o botão `Chat`).
- `language`: `auto` (segue o jogo), `en_us`, `pt_br` ou `es_es`.
- `toasts` e `sound`: aviso na tela e som ao receber mensagem.
- `theme`: `light` (claro), `dark` (escuro) ou `ocean` (oceano).
- `bubbleColor`: `green`, `blue`, `purple`, `orange`, `pink`, `cyan`, `red` ou `gold`.
- `saveHistory`: `false` para não salvar as conversas no disco.
- `hudCounter`: `false` para esconder o contador de não lidas no canto da tela.

---

## Paper (plugin de servidor)

Instale só no servidor. **Nenhum jogador precisa instalar nada**: a janela é mostrada pelo próprio jogo.

| Lista de conversas | Conversa | Jogador offline |
| --- | --- | --- |
| ![Lista](docs/paper-list.png) | ![Conversa](docs/paper-conversation.png) | ![Offline](docs/paper-offline.png) |

| Correio entregue ao entrar | Mensagem para quem te bloqueou |
| --- | --- |
| ![Correio](docs/paper-mail.png) | ![Bloqueado](docs/paper-blocked.png) |

### O que ele faz

- Guarda os sussurros de `/tell`, `/msg`, `/w` e `/whisper` de cada jogador, separados por conversa.
- **1.21.7 em diante**: abre um diálogo do jogo com a lista de conversas (com não lidas), os jogadores do servidor (botões **+ Nome**, com **◀ Anterior** / **Próximo ▶** quando são muitos), um campo para começar conversa nova, e a conversa com as últimas mensagens, um campo de texto e os botões **Enviar**, **Atualizar** e **Voltar**.
- **1.21 a 1.21.6** (o Paper ainda não tinha diálogos): abre um livro com as conversas e uma página com os jogadores do servidor; os nomes são clicáveis e o botão **[Responder]** já escreve o `/tell <jogador> ` no chat.
- **Histórico salvo** em `plugins/BetterTell/history/`: conversas, fixadas, silenciadas e bloqueios continuam depois de reiniciar o servidor.
- **Correio para quem está offline**: a mensagem fica marcada **✉ Na caixa de correio** e é entregue quando o jogador entrar ("Você recebeu 1 mensagem enquanto estava fora. [Abrir conversa]"); quem mandou recebe o aviso de entrega.
- **Busca** nas mensagens de todas as conversas (campo **Buscar nas mensagens** na lista, ou `/bt buscar <texto>`).
- **Fixar** conversas no topo, **Silenciar** (sem som nem aviso) e **Bloquear**: o bloqueio vale para os dois lados, ninguém manda mensagem para o outro, e a mensagem recusada fica **✘ Não entregue**. A lista **Bloqueados** mostra quem você bloqueou para desbloquear.
- **Barra de chefe** no topo da tela com o número de mensagens não lidas.
- **Links clicáveis** nas mensagens, e **clique numa mensagem para copiá-la**.
- **Separadores de dia** (Hoje, Ontem, data) e **cor das suas mensagens** (botão **Cor**).
- Mensagem que não chega fica marcada **✘ Não entregue** em vermelho, com o aviso do motivo.
- Quando chega um sussurro: som, aviso na barra de ação e um botão clicável **[Abrir conversa]** no chat (cada jogador liga ou desliga em **Avisos**).
- Português, English e Español: segue o idioma do jogador, ou ele escolhe no botão **Idioma** ou com `/bettertell lang`.

### Comandos

| Comando | O que faz |
| --- | --- |
| `/bettertell`, `/bt` ou `/dm` | Abre a lista de conversas |
| `/bt <jogador>` | Abre a conversa com o jogador |
| `/bt lang <auto\|en\|pt\|es>` | Muda o idioma da janela |
| `/bt buscar <texto>` (ou `search`) | Busca nas mensagens |
| `/bt fixar <jogador>` (ou `pin`) | Fixa ou desafixa a conversa no topo |
| `/bt silenciar <jogador>` (ou `mute`) | Silencia ou tira o silêncio dos avisos daquele jogador |
| `/bt bloquear <jogador>` / `/bt desbloquear <jogador>` (ou `block` / `unblock`) | Bloqueia ou desbloqueia |
| `/bt bloqueados` (ou `blocked`) | Lista quem você bloqueou |
| `/bt cor [cor]` (ou `color`) | Troca a cor das suas mensagens |

Permissão: `bettertell.use` (todos têm por padrão).

Se um jogador tiver também o mod Fabric, o `/bettertell` abre a janela do mod; use `/bt` ou `/dm` para a do servidor.

### Instalação

1. Coloque o `bettertell-paper-1.4.0+mc<versão>.jar` de `releases/paper/` na pasta `plugins` do servidor Paper (ou fork, como Purpur).
2. Reinicie o servidor.

As versões 26.1.1 e 26.4 foram feitas com a API do Paper dessas versões, que ainda está em **alpha**.

### Configuração (`plugins/BetterTell/config.yml`)

- `capture-vanilla-commands`: comandos de sussurro que o plugin acompanha.
- `send-command`: comando usado ao enviar pela janela (padrão `tell`).
- `default-language`: `auto`, `en`, `pt` ou `es`.
- `notify.sound`, `notify.action-bar`, `notify.chat-button`, `notify.unread-bossbar`: os avisos.
- `history-size`: quantas mensagens guardar por conversa.
- `history.save`: `false` para guardar só na memória (some quando o servidor reinicia).
- `offline-messages.enabled`: correio para jogadores offline (padrão `true`).
- `offline-messages.max-per-player`: quantas mensagens podem esperar na caixa de um jogador (padrão 50).

---

## Estrutura do repositório

```
fabric/common/          código compartilhado do mod (detecção, conversas, janela, idiomas)
fabric/versions/<mc>/   o que muda em cada versão do Minecraft
paper/common/           código compartilhado do plugin
paper/ui/dialog/        janela com diálogos (1.21.7+)
paper/ui/book/          janela com livro (1.21 a 1.21.6)
paper/versions/<mc>/    versão da API do Paper e qual janela usar
releases/               os .jar prontos (releases/old/: versões antigas)
```

## Compilar

```bash
./gradlew buildAll
```

Compila todas as versões, roda os testes e copia os `.jar` para `releases/fabric` e `releases/paper`. Precisa do JDK 25.

Para publicar no Modrinth, veja o passo a passo em [`docs/modrinth.md`](docs/modrinth.md).

---

## English

BetterTell turns `/tell`, `/msg` and `/w` whispers into a chat window with one conversation per player. It comes in two forms, for Minecraft 1.21 to 1.21.11 and 26.1 to 26.4 (Paper: every version Paper released, so not 1.21.2 or 26.1):

- **Fabric** (`fabric/`): a client-side mod with its own Minecraft-style window. Press **U** or run `/bettertell [player]`. A strip at the top lists the players on the server: click one to chat. History is saved per server; search conversations; pin, mute or block players from the **⋯** menu; links are clickable and right-click copies a message; an unread counter shows on screen; day separators; light, dark and ocean themes and 8 bubble colors. Messages the server refuses are marked **✘ Not delivered** in red. It works on any server and recognizes common plugin whisper formats.
- **Paper** (`paper/`): a server plugin. **Players install nothing.** Run `/bettertell`, `/bt` or `/dm` to open an in-game dialog (1.21.7+) or a book (1.21 to 1.21.6) with your conversations. Saved history, search (`/bt search <text>`), pin, mute and block (`/bt pin|mute|block|unblock <player>`, `/bt blocked`), mail for offline players delivered when they join, an unread boss bar, clickable links and click-to-copy, day separators and a color for your own messages (`/bt color`). Language: `/bt lang <auto|en|pt|es>`.

Both follow the player's language and can be switched between English, Portuguese and Spanish. Prebuilt jars are in `releases/`; older BetterTell versions are in `releases/old/`. Build everything with `./gradlew buildAll` (JDK 25).

## Español

BetterTell convierte los susurros de `/tell`, `/msg` y `/w` en una ventana de chat con una conversación por jugador. Viene en dos formas, para Minecraft 1.21 a 1.21.11 y 26.1 a 26.4 (Paper: todas las versiones que Paper lanzó, o sea, sin 1.21.2 ni 26.1):

- **Fabric** (`fabric/`): un mod solo para el cliente, con su propia ventana al estilo de Minecraft. Pulsa **U** o usa `/bettertell [jugador]`. Arriba hay una fila con los jugadores del servidor: haz clic en uno para chatear. Historial guardado por servidor, búsqueda, fijar, silenciar o bloquear desde el menú **⋯**, enlaces clicables y clic derecho para copiar, contador de no leídos en pantalla, separadores de día, temas claro, oscuro y océano y 8 colores de burbuja. Los mensajes que el servidor rechaza quedan en rojo como **✘ No entregado**. Funciona en cualquier servidor.
- **Paper** (`paper/`): un plugin de servidor. **Los jugadores no instalan nada.** Usa `/bettertell`, `/bt` o `/dm` para abrir un diálogo del juego (1.21.7+) o un libro (1.21 a 1.21.6) con tus conversaciones. Historial guardado, búsqueda (`/bt search <texto>`), fijar, silenciar y bloquear (`/bt pin|mute|block|unblock <jugador>`, `/bt blocked`), correo para jugadores desconectados que llega cuando entran, barra de jefe con los no leídos, enlaces clicables y clic para copiar, separadores de día y color para tus mensajes (`/bt color`). Idioma: `/bt lang <auto|en|pt|es>`.

Los dos siguen el idioma del jugador y se pueden cambiar entre inglés, portugués y español. Los `.jar` listos están en `releases/`; las versiones anteriores de BetterTell, en `releases/old/`. Para compilar todo: `./gradlew buildAll` (JDK 25).
