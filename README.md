# Rain World no Android

Protótipo Android independente que lê salas de uma cópia local de Rain World com dados de The Watcher. A versão 0.6 usa uma Activity Java, desenho em Canvas e um personagem de teste com física própria. Os experimentos de reconstrução em Unity ficam separados.

## Project overview

This independent Android prototype explores how to turn Rain World room files into a scene you can navigate on a phone. A Python importer reads the terrain and traces shortcut connections. A Java tool uses the room palette to render each camera view. On Android, a touch-controlled test character moves through those views and collides with the terrain. Building the APK requires a local copy of the game data.

On a physical phone, the test character fell through all five camera views of `WORA_START`, landed, jumped, and crossed into `WORA_DESERT11`. Version 0.6 adds a route to a third room, `WORA_DESERT3X`. That round trip has passed a local simulation and still needs a phone test.

## Estado no aparelho

- Em `WORA_START`, os testes no celular confirmaram o desenho das cinco câmeras, a sobreposição do terreno, movimento e salto por toque, a queda pelo poço e a câmera acompanhando o personagem até o fundo.
- O teste no aparelho confirmou a passagem entre `WORA_START` e `WORA_DESERT11`. A 0.6 acrescenta três atalhos internos na torre e a conexão com `WORA_DESERT3X`. A ida até a terceira sala e o retorno foram exercitados em simulação. A confirmação dessa passagem no aparelho está pendente.
- Os círculos azuis indicam atalhos internos e os verdes indicam mudança de sala. Aproxime o personagem e toque em **Entrar**. A arte usa cores pré-calculadas e iluminação estática.
- O personagem original, a simulação de criaturas, os saves e a progressão da campanha ainda faltam. A execução das campanhas de Downpour e The Watcher permanece sem validação.

## Compilar o APK de teste

O build usado no projeto roda em Linux e gera um APK de depuração para Android 7 ou posterior. Use Bash, Python 3, um JDK com execução de fonte Java (17 ou posterior), o compilador Eclipse JDT batch, aapt nativo, android-framework-res, Android SDK Platform 36 e Build Tools 35.0.0. O script usa o JAR do compilador em `/usr/share/java/eclipse-jdt-core-compiler-batch.jar` e a tabela de recursos em `/usr/share/android-framework-res/framework-res.apk`. Esta última também pode ser indicada por `ANDROID_FRAMEWORK_RES`.

1. A partir de sua própria instalação com os dados do Watcher, compacte o **conteúdo** de `RainWorld_Data/StreamingAssets` em ZIP. O formato testado foi o de dados v1.11.8. Na raiz do ZIP deve existir `mods/watcher/`, com a paleta 69, o mapa de WORA, arquivos de sala e imagens numeradas de câmera. O caminho relativo é importante para os importadores.
2. Tenha uma chave de **debug** local em `~/.android/debug.keystore`, com o alias padrão `androiddebugkey` e senha de debug padrão. O Android Studio normalmente cria essa chave durante um build de depuração. Para criar uma em uma instalação nova, execute o comando abaixo apenas se o arquivo estiver ausente.

   ```sh
   mkdir -p ~/.android
   test -e ~/.android/debug.keystore || keytool -genkeypair -keystore ~/.android/debug.keystore \
     -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 \
     -storepass android -keypass android -dname 'CN=Android Debug'
   ```

3. Na raiz do repositório, execute:

   ```sh
   export ANDROID_HOME=/caminho/para/android-sdk
   export ROOM_ARCHIVE=/caminho/para/meus-dados.zip
   bash independente/android-room/build.sh
   ```

O script resolve as conexões da região, importa três salas, colore as 16 imagens de câmera, compila Java para DEX, empacota e verifica a assinatura. A saída padrão é `independente/android-room/WORA_START-0.6.apk`. Defina `APK_OUTPUT` com um caminho absoluto diferente para guardar outra compilação. O APK contém dados da cópia local.

## Organização

- `independente/android-room/` contém o protótipo Android e seu build.
- `independente/tools/` contém importadores de sala, shaders e eixos de entrada e uma ferramenta para comparar objetos Unity entre versões. Os comandos aceitam `--help`.
- `independente/Assets/Editor/` contém as ferramentas do editor Unity 2020.3.45f1 para inspecionar a sala e preparar shaders para Android. O protótipo Java compila separadamente.
- `unity/Assets/Editor/` e `android/controls/smali/org/` contêm a integração experimental da Activity Unity. Ela depende de um overlay externo recuperado localmente e ainda precisa de teste de execução.

O Git acompanha uma lista explícita de fontes e configurações. Instalações do jogo, conteúdo importado, overlay recuperado, arquivos de comparação, chaves e artefatos de build ficam locais.
