# BetterTell

Mod **client-side** para **Minecraft Java 26.3** (Fabric) que transforma o `/tell` (sussurro), o `/msg` e o `/w` numa janela de conversas no estilo do Minecraft, com uma conversa para cada jogador.

![BetterTell](docs/screenshot.png)

<details><summary>English / Português / Español</summary>

![Idiomas](docs/languages.png)

</details>

## O que ele faz

- **Uma conversa por jogador**, com a cabeça da skin, o indicador de online e o número de mensagens não lidas.
- **Balões de mensagem**: as suas ficam à direita (verde), as do outro jogador à esquerda, com horário.
- **Responder sem digitar comando**: escolha a conversa, escreva e aperte Enter. O mod manda o `/tell <jogador> <mensagem>` por você.
- **Aviso no canto da tela** (igual ao de conquista) e um som quando alguém te sussurra.
- **Opção de tirar os sussurros do chat normal** (botão `Chat: ✔/✘`), para não poluir o chat.
- **Funciona em servidores com plugins**: reconhece o formato do vanilla e os mais comuns de plugins, como `[Steve -> eu] oi` (EssentialsX, CMI), `From [VIP] Steve: oi` / `To Steve: oi` (redes tipo Hypixel) e `Steve -> Você: oi`.
- **Português, English e Español**: o mod segue o idioma do jogo, ou você escolhe no botão de globo 🌐 da janela (Automático → English → Português → Español).
- Não precisa instalar nada no servidor.

## Como usar

| Ação | Como |
| --- | --- |
| Abrir a janela | Tecla **U** (dá para mudar em Opções > Controles > Multijogador) |
| Abrir direto numa conversa | `/bettertell <jogador>` |
| Nova conversa | Digite o nome embaixo da lista e aperte Enter (**Tab** completa os jogadores online) |
| Enviar | Enter ou o botão **Enviar** |
| Rolar o histórico | Roda do mouse |
| Fechar uma conversa | Botão **Fechar** (apaga as mensagens dela) |
| Trocar o idioma | Botão de globo no topo da janela |

As conversas ficam guardadas, separadas por servidor, enquanto o jogo estiver aberto.

## Instalação

1. Instale o [Fabric Loader](https://fabricmc.net/use/) para a 26.3.
2. Coloque na pasta `mods` o [Fabric API](https://modrinth.com/mod/fabric-api) e o `bettertell-1.0.0.jar`.
3. É preciso Java 25 (o launcher oficial já usa).

## Configuração

O arquivo `config/bettertell.json` é criado na primeira vez que o jogo abre:

```json
{
  "command": "tell",
  "hideInChat": false,
  "toasts": true,
  "sound": true,
  "language": "auto"
}
```

- `command`: o comando usado para enviar. Troque para `msg`, `w`, `m` etc. se o seu servidor usar outro.
- `hideInChat`: `true` tira os sussurros do chat normal (o mesmo que o botão `Chat`).
- `language`: `auto` (segue o jogo), `en_us`, `pt_br` ou `es_es`.
- `toasts` e `sound`: aviso na tela e som ao receber mensagem (o botão `Avisos` liga e desliga o aviso).

## Compilar

```bash
./gradlew build
```

O `.jar` fica em `build/libs/`. Precisa do JDK 25.

---

## English

BetterTell is a client-side Fabric mod for Minecraft 26.3 that turns `/tell`, `/msg` and `/w` whispers into a Minecraft-style chat window with one conversation per player, notifications, and an option to keep whispers out of the main chat. Press **U** or run `/bettertell [player]`. The window follows the game language, or use the globe button to pick English, Portuguese or Spanish.

## Español

BetterTell es un mod de Fabric, solo para el cliente, para Minecraft 26.3. Convierte los susurros de `/tell`, `/msg` y `/w` en una ventana de chat al estilo de Minecraft, con una conversación por jugador, avisos y la opción de sacar los susurros del chat normal. Pulsa **U** o usa `/bettertell [jugador]`. La ventana sigue el idioma del juego, o puedes elegir inglés, portugués o español con el botón del globo.
