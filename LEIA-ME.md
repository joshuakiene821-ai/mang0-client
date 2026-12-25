# Mang0 Client 1.1.0 (Fabric 1.21.11)

## O que tem

Menu no **Right Shift**, com abas: HUD, Posições, Jogo, Teclas e Tema.

**HUD:** FPS, CPS (esquerdo | direito), ping, coordenadas + direção, velocidade (blocos/s), relógio,
keystrokes (W A S D, LMB, RMB, espaço) e armadura com durabilidade. Cada bloco vai para o canto que quiser.

**Jogo:**
- **Zoom** (segurar **C**): 2x, 4x ou 8x.
- **Swing speed**: Normal, Rápido ou Lento (só a animação).
- **Mãos pequenas**: item da mão menor e mais baixo.
- **Sem fogo na tela**: tira o fogo que cobre a tela quando você queima (o dano continua normal).
- **Correr sozinho**: corre sem segurar Ctrl (respeita fome e agachar).
- **FPS Boost**: desliga nuvens e sombras, mistura de bioma 0 e entidades um pouco mais perto. Desligar volta ao padrão.
- **Freelook** (segurar **Alt esquerdo**) e **Freecam** (só criativo/espectador).

**Teclas:** tudo pode ser trocado em Opções > Controles > Diversos (ou pela aba Teclas do menu):
menu, zoom, freelook, freecam, mostrar/esconder HUD, correr sozinho e mãos pequenas.

**Tema:** cor do client (Manga, Laranja, Verde, Azul, Roxo, Rosa, Branco), fundo do menu (claro/médio/escuro),
fonte Mang0 (Montserrat) e logo da manga na tela inicial.

Tudo fica salvo em `.minecraft/config/mang0client.json`.

## Como compilar (gerar o .jar)

Você precisa do **JDK 21** (ex.: Eclipse Temurin 21) instalado.

### Jeito mais fácil: IntelliJ IDEA Community (grátis)
1. Abra o IntelliJ > **Open** > escolha a pasta `mang0`.
2. Espere ele baixar tudo (a primeira vez demora alguns minutos).
3. No painel **Gradle** (direita) > `mang0-client` > Tasks > build > **build** (duplo clique).
4. O mod sai em `build/libs/mang0-client-1.0.0.jar`.

### Pelo terminal
O projeto não vem com o `gradlew` (o "Gradle wrapper"). Faça uma vez:
1. Instale o **Gradle 9.2** (https://gradle.org/install/).
2. Dentro da pasta `mang0`, rode: `gradle wrapper`
3. Depois, sempre que quiser compilar: `gradlew build` (Windows) ou `./gradlew build` (Linux/Mac).

## Como jogar
1. Instale o **Fabric Loader** para a 1.21.11 (ou crie uma instância Fabric 1.21.11 no Modrinth App / Prism Launcher).
2. Coloque na pasta `mods`: o `mang0-client-1.0.0.jar` e o **Fabric API** para 1.21.11.
3. Recomendado para desempenho: **Sodium** e **Lithium**.

## Fonte
A fonte Montserrat é da licença SIL Open Font License (pode distribuir junto com o mod).
A licença está em `src/main/resources/assets/mang0client/font/LICENCA-FONTE-OFL.txt`.

## Se der erro ao compilar ou ao abrir o jogo
Mande a mensagem de erro (ou o arquivo `logs/latest.log`). Zoom, mãos pequenas e sem fogo usam
pontos internos do jogo; se algum mudar de nome na 1.21.11, aquela função só não funciona, sem travar o jogo.
