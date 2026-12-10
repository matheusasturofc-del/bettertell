# BetterTell

Transforma o `/tell` (sussurro), o `/msg` e o `/w` do **Minecraft Java** numa janela de conversas, com uma conversa para cada jogador.

Vem em duas formas, escolha uma (ou use as duas):

| | **Fabric** (`fabric/`) | **Paper** (`paper/`) |
| --- | --- | --- |
| Onde instala | No jogo de cada jogador (mod client-side) | Só no servidor (plugin) |
| Os jogadores precisam instalar algo? | Sim, o mod e o Fabric API | **Não**, funciona no Minecraft vanilla |
| Funciona em qualquer servidor | Sim, até sem plugins | Só no servidor que tiver o plugin |
| Janela | Janela própria no estilo do inventário | Diálogo do jogo (1.21.11+) ou livro (1.21.1) |

**Versões:** 1.21.1, 1.21.11, 26.3 e 26.4 nas duas formas. Os `.jar` prontos ficam em [`releases/`](releases/).

---

## Fabric (mod client-side)

| Tema claro | Tema escuro |
| --- | --- |
| ![BetterTell Fabric](docs/screenshot.png) | ![Tema escuro](docs/dark.png) |

<details><summary>English / Português / Español</summary>

![Idiomas](docs/languages.png)

</details>

### O que ele faz

- **Uma conversa por jogador**, com a cabeça da skin, o indicador de online e o número de mensagens não lidas.
- **Fileira de jogadores do servidor** no topo: role com as setas `<` `>` ou a roda do mouse e clique em alguém para começar a conversa.
- **Mensagem não entregue**: se o servidor recusar a mensagem (jogador offline, bloqueado, mensagens desativadas, você está mutado...), ela fica em vermelho com **✘ Não entregue** e aparece um aviso dizendo que não dá para enviar mensagens para aquele jogador, com a resposta do servidor. Reconhece as respostas do vanilla e dos plugins mais comuns, em português, inglês e espanhol.
- **Tema claro e escuro**: botão ☾/☀ no topo da janela.
- **Balões de mensagem**: as suas ficam à direita (verde), as do outro jogador à esquerda, com horário.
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
| Tema claro/escuro | Botão ☾/☀ no topo da janela |

As conversas ficam guardadas, separadas por servidor, enquanto o jogo estiver aberto.

### Instalação

1. Instale o [Fabric Loader](https://fabricmc.net/use/) da sua versão.
2. Coloque na pasta `mods` o [Fabric API](https://modrinth.com/mod/fabric-api) e o `bettertell-fabric-1.2.0+mc<versão>.jar` de `releases/fabric/`.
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
  "theme": "light"
}
```

- `command`: o comando usado para enviar. Troque para `msg`, `w`, `m` etc. se o servidor usar outro.
- `hideInChat`: `true` tira os sussurros do chat normal (o mesmo que o botão `Chat`).
- `language`: `auto` (segue o jogo), `en_us`, `pt_br` ou `es_es`.
- `toasts` e `sound`: aviso na tela e som ao receber mensagem.
- `theme`: `light` (claro) ou `dark` (escuro), o mesmo que o botão ☾/☀.

---

## Paper (plugin de servidor)

Instale só no servidor. **Nenhum jogador precisa instalar nada**: a janela é mostrada pelo próprio jogo.

| Lista de conversas | Conversa | Jogador offline |
| --- | --- | --- |
| ![Lista](docs/paper-list.png) | ![Conversa](docs/paper-conversation.png) | ![Offline](docs/paper-offline.png) |

### O que ele faz

- Guarda os sussurros de `/tell`, `/msg`, `/w` e `/whisper` de cada jogador, separados por conversa.
- **1.21.11, 26.3 e 26.4**: abre um diálogo do jogo com a lista de conversas (com não lidas), os jogadores do servidor (botões **+ Nome**, com **◀ Anterior** / **Próximo ▶** quando são muitos), um campo para começar conversa nova, e a conversa com as últimas mensagens, um campo de texto e os botões **Enviar**, **Atualizar** e **Voltar**.
- **1.21.1** (ainda não tem diálogos): abre um livro com as conversas e uma página com os jogadores do servidor; os nomes são clicáveis e o botão **[Responder]** já escreve o `/tell <jogador> ` no chat.
- Mensagem para quem está offline fica marcada **✘ Não entregue** em vermelho, e a conversa mostra o aviso de que não dá para enviar mensagens para aquele jogador agora.
- Quando chega um sussurro: som, aviso na barra de ação e um botão clicável **[Abrir conversa]** no chat (cada jogador liga ou desliga em **Avisos**).
- Português, English e Español: segue o idioma do jogador, ou ele escolhe no botão **Idioma** ou com `/bettertell lang`.

### Comandos

| Comando | O que faz |
| --- | --- |
| `/bettertell`, `/bt` ou `/dm` | Abre a lista de conversas |
| `/bt <jogador>` | Abre a conversa com o jogador |
| `/bt lang <auto\|en\|pt\|es>` | Muda o idioma da janela |

Permissão: `bettertell.use` (todos têm por padrão).

Se um jogador tiver também o mod Fabric, o `/bettertell` abre a janela do mod; use `/bt` ou `/dm` para a do servidor.

### Instalação

1. Coloque o `bettertell-paper-1.2.0+mc<versão>.jar` de `releases/paper/` na pasta `plugins` do servidor Paper (ou fork, como Purpur).
2. Reinicie o servidor.

A versão 26.4 foi feita com a API do Paper 26.4, que ainda está em **alpha**.

### Configuração (`plugins/BetterTell/config.yml`)

- `capture-vanilla-commands`: comandos de sussurro que o plugin acompanha.
- `send-command`: comando usado ao enviar pela janela (padrão `tell`).
- `default-language`: `auto`, `en`, `pt` ou `es`.
- `notify.sound`, `notify.action-bar`, `notify.chat-button`: os avisos.
- `history-size`: quantas mensagens guardar por conversa (só em memória; some quando o servidor reinicia).

---

## Estrutura do repositório

```
fabric/common/          código compartilhado do mod (detecção, conversas, janela, idiomas)
fabric/versions/<mc>/   o que muda em cada versão do Minecraft
paper/common/           código compartilhado do plugin
paper/ui/dialog/        janela com diálogos (1.21.11+)
paper/ui/book/          janela com livro (1.21.1)
paper/versions/<mc>/    versão da API do Paper e qual janela usar
releases/               os .jar prontos
```

## Compilar

```bash
./gradlew buildAll
```

Compila todas as versões, roda os testes e copia os `.jar` para `releases/fabric` e `releases/paper`. Precisa do JDK 25.

---

## English

BetterTell turns `/tell`, `/msg` and `/w` whispers into a chat window with one conversation per player. It comes in two forms, for Minecraft 1.21.1, 1.21.11, 26.3 and 26.4:

- **Fabric** (`fabric/`): a client-side mod with its own Minecraft-style window (light or dark theme). Press **U** or run `/bettertell [player]`. A strip at the top lists the players on the server: click one to chat. Messages the server refuses are marked **✘ Not delivered** in red, with a warning that you can't message that player. It works on any server and recognizes common plugin whisper formats.
- **Paper** (`paper/`): a server plugin. **Players install nothing.** Run `/bettertell`, `/bt` or `/dm` to open an in-game dialog (1.21.11+) or a book (1.21.1) with your conversations. Players can reply, get notified, and switch language with `/bt lang <auto|en|pt|es>`.

Both follow the player's language and can be switched between English, Portuguese and Spanish. Prebuilt jars are in `releases/`. Build everything with `./gradlew buildAll` (JDK 25).

## Español

BetterTell convierte los susurros de `/tell`, `/msg` y `/w` en una ventana de chat con una conversación por jugador. Viene en dos formas, para Minecraft 1.21.1, 1.21.11, 26.3 y 26.4:

- **Fabric** (`fabric/`): un mod solo para el cliente, con su propia ventana al estilo de Minecraft (tema claro u oscuro). Pulsa **U** o usa `/bettertell [jugador]`. Arriba hay una fila con los jugadores del servidor: haz clic en uno para chatear. Los mensajes que el servidor rechaza quedan en rojo como **✘ No entregado**, con un aviso de que no puedes enviarle mensajes a ese jugador. Funciona en cualquier servidor.
- **Paper** (`paper/`): un plugin de servidor. **Los jugadores no instalan nada.** Usa `/bettertell`, `/bt` o `/dm` para abrir un diálogo del juego (1.21.11+) o un libro (1.21.1) con tus conversaciones. Puedes responder, recibir avisos y cambiar el idioma con `/bt lang <auto|en|pt|es>`.

Los dos siguen el idioma del jugador y se pueden cambiar entre inglés, portugués y español. Los `.jar` listos están en `releases/`. Para compilar todo: `./gradlew buildAll` (JDK 25).
