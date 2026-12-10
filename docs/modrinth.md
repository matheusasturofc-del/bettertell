# Publicar no Modrinth

Guia para colocar o BetterTell no [Modrinth](https://modrinth.com). Um projeto só guarda o mod Fabric e o plugin Paper: cada `.jar` vira uma **versão** do projeto, e o Modrinth mostra o loader certo em cada uma.

## 1. Criar o projeto

| Campo | O que colocar |
| --- | --- |
| Name | `BetterTell` |
| URL | `bettertell` |
| Owner | Você ou a sua organização (ex.: ThisWay Studios) |
| Visibility | `Public` (o projeto só aparece depois que a equipe do Modrinth aprovar) |
| Summary | `Turns /tell, /msg and /w whispers into a Minecraft-style chat window: one conversation per player, alerts, history, search, blocking and themes. Client-side Fabric mod, plus an optional Paper plugin.` |

O Modrinth é em inglês, então o resumo e a descrição em inglês alcançam mais gente. A descrição abaixo tem um trecho em português e espanhol no final.

## 2. Configurações do projeto (Settings)

| Onde | O que colocar |
| --- | --- |
| **Icon** | `fabric/common/src/main/resources/assets/bettertell/icon.png` (128×128) |
| **Tags → Categories** | `Social` e `Utility` |
| **Environments** (Client / Server) | Client: **Optional**, Server: **Optional**. Cada forma funciona sozinha: o mod só no jogo do jogador, o plugin só no servidor. |
| **License** | `MIT` |
| **Links → Source code** | `https://github.com/matheusasturofc-del/bettertell` |
| **Links → Issue tracker** | `https://github.com/matheusasturofc-del/bettertell/issues` |
| **Disclosures → Contains AI-generated content** | **Ligado**. O código foi escrito em grande parte com o Claude, então a IA conta como coautora. |
| **Disclosures → Contains generative AI functionality** | **Desligado**. O mod e o plugin não usam IA quando rodam. |

Se a verificação dos links der erro mesmo com o repositório público, é um bug do Modrinth ([modrinth/code#8310](https://github.com/modrinth/code/issues/8310)): tente de novo mais tarde ou deixe os campos vazios por enquanto. A descrição já tem o link do GitHub.

Se o Modrinth pedir o ambiente por versão, use: versões Fabric → *client-side*; versões Paper → *server-side*.

## 3. Galeria (Gallery)

Suba estas imagens da pasta `docs/` (marque a primeira como **Featured**):

| Arquivo | Título sugerido |
| --- | --- |
| `screenshot.png` | Fabric: the chat window with the conversation menu |
| `ocean-search.png` | Fabric: ocean theme and search |
| `dark.png` | Fabric: dark theme |
| `languages.png` | English, Português and Español |
| `paper-list.png` | Paper: conversation list (no mod needed) |
| `paper-conversation.png` | Paper: a conversation with pin, mute and block |
| `paper-mail.png` | Paper: mail delivered when you join |
| `paper-blocked.png` | Paper: messages to someone who blocked you are not delivered |

## 4. Versões (Versions → Create version)

Crie uma versão para cada `.jar` da pasta `releases/`. Os 34 da versão 1.4.0 (18 Fabric e 16 Paper; o Paper não tem 1.21.2 nem 26.1):

| Arquivo | Version number | Version title | Loaders | Game versions | Dependência |
| --- | --- | --- | --- | --- | --- |
| `releases/fabric/bettertell-fabric-1.4.0+mc26.4.jar` | `1.4.0+fabric-26.4` | BetterTell 1.4.0 (Fabric 26.4) | Fabric | 26.4 | Fabric API (required) |
| `releases/fabric/bettertell-fabric-1.4.0+mc26.3.jar` | `1.4.0+fabric-26.3` | BetterTell 1.4.0 (Fabric 26.3) | Fabric | 26.3 | Fabric API (required) |
| `releases/fabric/bettertell-fabric-1.4.0+mc26.2.jar` | `1.4.0+fabric-26.2` | BetterTell 1.4.0 (Fabric 26.2) | Fabric | 26.2 | Fabric API (required) |
| `releases/fabric/bettertell-fabric-1.4.0+mc26.1.2.jar` | `1.4.0+fabric-26.1.2` | BetterTell 1.4.0 (Fabric 26.1.2) | Fabric | 26.1.2 | Fabric API (required) |
| `releases/fabric/bettertell-fabric-1.4.0+mc26.1.1.jar` | `1.4.0+fabric-26.1.1` | BetterTell 1.4.0 (Fabric 26.1.1) | Fabric | 26.1.1 | Fabric API (required) |
| `releases/fabric/bettertell-fabric-1.4.0+mc26.1.jar` | `1.4.0+fabric-26.1` | BetterTell 1.4.0 (Fabric 26.1) | Fabric | 26.1 | Fabric API (required) |
| `releases/fabric/bettertell-fabric-1.4.0+mc1.21.11.jar` | `1.4.0+fabric-1.21.11` | BetterTell 1.4.0 (Fabric 1.21.11) | Fabric | 1.21.11 | Fabric API (required) |
| `releases/fabric/bettertell-fabric-1.4.0+mc1.21.10.jar` | `1.4.0+fabric-1.21.10` | BetterTell 1.4.0 (Fabric 1.21.10) | Fabric | 1.21.10 | Fabric API (required) |
| `releases/fabric/bettertell-fabric-1.4.0+mc1.21.9.jar` | `1.4.0+fabric-1.21.9` | BetterTell 1.4.0 (Fabric 1.21.9) | Fabric | 1.21.9 | Fabric API (required) |
| `releases/fabric/bettertell-fabric-1.4.0+mc1.21.8.jar` | `1.4.0+fabric-1.21.8` | BetterTell 1.4.0 (Fabric 1.21.8) | Fabric | 1.21.8 | Fabric API (required) |
| `releases/fabric/bettertell-fabric-1.4.0+mc1.21.7.jar` | `1.4.0+fabric-1.21.7` | BetterTell 1.4.0 (Fabric 1.21.7) | Fabric | 1.21.7 | Fabric API (required) |
| `releases/fabric/bettertell-fabric-1.4.0+mc1.21.6.jar` | `1.4.0+fabric-1.21.6` | BetterTell 1.4.0 (Fabric 1.21.6) | Fabric | 1.21.6 | Fabric API (required) |
| `releases/fabric/bettertell-fabric-1.4.0+mc1.21.5.jar` | `1.4.0+fabric-1.21.5` | BetterTell 1.4.0 (Fabric 1.21.5) | Fabric | 1.21.5 | Fabric API (required) |
| `releases/fabric/bettertell-fabric-1.4.0+mc1.21.4.jar` | `1.4.0+fabric-1.21.4` | BetterTell 1.4.0 (Fabric 1.21.4) | Fabric | 1.21.4 | Fabric API (required) |
| `releases/fabric/bettertell-fabric-1.4.0+mc1.21.3.jar` | `1.4.0+fabric-1.21.3` | BetterTell 1.4.0 (Fabric 1.21.3) | Fabric | 1.21.3 | Fabric API (required) |
| `releases/fabric/bettertell-fabric-1.4.0+mc1.21.2.jar` | `1.4.0+fabric-1.21.2` | BetterTell 1.4.0 (Fabric 1.21.2) | Fabric | 1.21.2 | Fabric API (required) |
| `releases/fabric/bettertell-fabric-1.4.0+mc1.21.1.jar` | `1.4.0+fabric-1.21.1` | BetterTell 1.4.0 (Fabric 1.21.1) | Fabric | 1.21.1 | Fabric API (required) |
| `releases/fabric/bettertell-fabric-1.4.0+mc1.21.jar` | `1.4.0+fabric-1.21` | BetterTell 1.4.0 (Fabric 1.21) | Fabric | 1.21 | Fabric API (required) |
| `releases/paper/bettertell-paper-1.4.0+mc26.4.jar` | `1.4.0+paper-26.4` | BetterTell 1.4.0 (Paper 26.4) | Paper, Purpur | 26.4 | nenhuma |
| `releases/paper/bettertell-paper-1.4.0+mc26.3.jar` | `1.4.0+paper-26.3` | BetterTell 1.4.0 (Paper 26.3) | Paper, Purpur | 26.3 | nenhuma |
| `releases/paper/bettertell-paper-1.4.0+mc26.2.jar` | `1.4.0+paper-26.2` | BetterTell 1.4.0 (Paper 26.2) | Paper, Purpur | 26.2 | nenhuma |
| `releases/paper/bettertell-paper-1.4.0+mc26.1.2.jar` | `1.4.0+paper-26.1.2` | BetterTell 1.4.0 (Paper 26.1.2) | Paper, Purpur | 26.1.2 | nenhuma |
| `releases/paper/bettertell-paper-1.4.0+mc26.1.1.jar` | `1.4.0+paper-26.1.1` | BetterTell 1.4.0 (Paper 26.1.1) | Paper, Purpur | 26.1.1 | nenhuma |
| `releases/paper/bettertell-paper-1.4.0+mc1.21.11.jar` | `1.4.0+paper-1.21.11` | BetterTell 1.4.0 (Paper 1.21.11) | Paper, Purpur | 1.21.11 | nenhuma |
| `releases/paper/bettertell-paper-1.4.0+mc1.21.10.jar` | `1.4.0+paper-1.21.10` | BetterTell 1.4.0 (Paper 1.21.10) | Paper, Purpur | 1.21.10 | nenhuma |
| `releases/paper/bettertell-paper-1.4.0+mc1.21.9.jar` | `1.4.0+paper-1.21.9` | BetterTell 1.4.0 (Paper 1.21.9) | Paper, Purpur | 1.21.9 | nenhuma |
| `releases/paper/bettertell-paper-1.4.0+mc1.21.8.jar` | `1.4.0+paper-1.21.8` | BetterTell 1.4.0 (Paper 1.21.8) | Paper, Purpur | 1.21.8 | nenhuma |
| `releases/paper/bettertell-paper-1.4.0+mc1.21.7.jar` | `1.4.0+paper-1.21.7` | BetterTell 1.4.0 (Paper 1.21.7) | Paper, Purpur | 1.21.7 | nenhuma |
| `releases/paper/bettertell-paper-1.4.0+mc1.21.6.jar` | `1.4.0+paper-1.21.6` | BetterTell 1.4.0 (Paper 1.21.6) | Paper, Purpur | 1.21.6 | nenhuma |
| `releases/paper/bettertell-paper-1.4.0+mc1.21.5.jar` | `1.4.0+paper-1.21.5` | BetterTell 1.4.0 (Paper 1.21.5) | Paper, Purpur | 1.21.5 | nenhuma |
| `releases/paper/bettertell-paper-1.4.0+mc1.21.4.jar` | `1.4.0+paper-1.21.4` | BetterTell 1.4.0 (Paper 1.21.4) | Paper, Purpur | 1.21.4 | nenhuma |
| `releases/paper/bettertell-paper-1.4.0+mc1.21.3.jar` | `1.4.0+paper-1.21.3` | BetterTell 1.4.0 (Paper 1.21.3) | Paper, Purpur | 1.21.3 | nenhuma |
| `releases/paper/bettertell-paper-1.4.0+mc1.21.1.jar` | `1.4.0+paper-1.21.1` | BetterTell 1.4.0 (Paper 1.21.1) | Paper, Purpur | 1.21.1 | nenhuma |
| `releases/paper/bettertell-paper-1.4.0+mc1.21.jar` | `1.4.0+paper-1.21` | BetterTell 1.4.0 (Paper 1.21) | Paper, Purpur | 1.21 | nenhuma |

- **Release channel**: `Release`. Para o Paper 26.1.1 e 26.4, que usam a API do Paper ainda em alpha, use `Alpha`.
- **Dependência Fabric API**: em *Dependencies*, procure "Fabric API", tipo **Required**, sem escolher versão.
- O Modrinth costuma preencher loader e versão do jogo sozinho ao ler o `.jar`; confira antes de publicar.
- **Changelog** (pode colar o mesmo em todas):

```markdown
- New Minecraft versions: 1.21, 1.21.2 to 1.21.10, 26.1, 26.1.1, 26.1.2 and 26.2
- Fabric 1.21 to 1.21.5: the window is no longer covered by the blurred background
- Fabric 26.x: right-click to copy a message now works; clicking a link opens it
- Search scrolls to the message found
- Conversations are saved and come back after restarting
- Search messages
- Pin conversations to the top
- Mute or block a player
- Clickable links; copy a message
- Unread counter on screen (Fabric) / unread boss bar (Paper)
- Paper: mail for offline players, delivered when they join
- Day separators (Today, Yesterday, date)
- Fabric: ocean theme and 8 bubble colors; Paper: pick the color of your messages
```

## 5. Descrição (Description)

Cole o texto abaixo no campo **Description** (aceita Markdown). As imagens usam os arquivos do GitHub; se preferir, troque pelos links da galeria do Modrinth.

````markdown
# BetterTell

**Private messages, the comfortable way.** BetterTell turns `/tell`, `/msg` and `/w` whispers into a Minecraft-style chat window with one conversation per player.

![BetterTell window](https://raw.githubusercontent.com/matheusasturofc-del/bettertell/claude/keen-franklin-pueq1i/docs/screenshot.png)

It comes in two forms. Pick one, or use both:

| | **Fabric mod** | **Paper plugin** |
| --- | --- | --- |
| Installed on | Each player's game (client-side) | The server only |
| Players need to install anything? | Yes: this mod and Fabric API | **No**, works with vanilla clients |
| Works on any server | Yes, even without plugins | Only on servers that have the plugin |
| Window | Its own inventory-style window | The game's dialog screen (1.21.11+) or a book (1.21.1) |

Supported versions: **1.21 to 1.21.11 and 26.1 to 26.4** (the Paper plugin covers every version Paper released: all of these except 1.21.2 and 26.1).

## Fabric mod

- **One conversation per player**, with skin heads, online status and unread counts
- **Players on the server** in a strip at the top: click someone to start chatting
- **Saved history**, kept per server
- **Search** conversations and messages; matches are highlighted
- **Pin**, **mute** or **block** a player from the ⋯ menu. Blocked players' whispers are hidden, even in chat
- **Clickable links**; right-click a message to **copy** it
- **Unread counter** on the game screen
- **"Not delivered"** in red when the server refuses a message (offline, blocked, messages disabled...), with the reason
- **Toasts and a sound** when someone whispers to you; optionally hide whispers from the normal chat
- **Day separators**, **light, dark and ocean themes**, and **8 bubble colors**
- Recognizes vanilla and common plugin whisper formats (EssentialsX, CMI and others)
- Press **U** (rebindable) or run `/bettertell [player]`

## Paper plugin

Players install **nothing**: the window is drawn by the game itself.

- Conversations from `/tell`, `/msg`, `/w` and `/whisper`, saved across restarts
- **Mail for offline players**: delivered when they join, and the sender is told
- **Search**, **pin**, **mute** and **block** (blocks work both ways), plus a list of blocked players
- **Unread boss bar**, clickable links, click a message to copy it, day separators, your own message color
- Commands: `/bt` (or `/dm`, `/bettertell`), `/bt <player>`, `/bt search <text>`, `/bt pin|mute|block|unblock <player>`, `/bt blocked`, `/bt color`, `/bt lang <auto|en|pt|es>`
- Config: history size and saving, offline mail limits, which alerts to show

## Languages

English, Português and Español. Both follow the player's game language, or let them pick one.

---

**PT:** Transforma o `/tell`, `/msg` e `/w` numa janela de conversas. Mod Fabric (no jogo de cada jogador) ou plugin Paper (só no servidor, ninguém precisa instalar nada). Em português, inglês e espanhol.

**ES:** Convierte `/tell`, `/msg` y `/w` en una ventana de chat. Mod de Fabric (en el juego de cada jugador) o plugin de Paper (solo en el servidor, nadie tiene que instalar nada). En español, inglés y portugués.

[Source code on GitHub](https://github.com/matheusasturofc-del/bettertell) · MIT License
````

## 6. Enviar para aprovação

Com descrição, ícone, galeria e pelo menos uma versão, clique em **Submit for review**. A equipe do Modrinth costuma responder em alguns dias. Se pedirem mudança, eles explicam o que ajustar.

## Próximas atualizações

A cada nova versão do BetterTell: rode `./gradlew buildAll`, e no Modrinth crie uma versão nova para cada `.jar` de `releases/`, trocando o número (ex.: `1.5.0+fabric-26.4`). As versões antigas ficam em `releases/old/` se precisar subir alguma.
