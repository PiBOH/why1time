# Why1Time — Manual do usuário

Captura tela e áudio protegidos em Android 12+ com Magisk.

## Início rápido

1. Baixe `Why1Time-installer-v*.zip` das Releases e extraia no PC.
2. No celular ative Opções do desenvolvedor e depuração USB, e conecte ao PC.
3. No Magisk 31.1 ou mais novo: abra o Magisk, aba Superuser, toque em + e ative Shell. No Magisk mais antigo: aprove o pedido de root.
4. Execute `install-why1time.cmd` (Windows) ou `install-why1time.sh` (Linux/macOS).
5. Depois de reiniciar, abra o Why1Time e confira se o helper está conectado.

## Como o app funciona

| Parte | O que faz | Permissões |
|---|---|---|
| App Why1Time | Painel, configurações, salva os arquivos | App normal, sem root |
| Helper | Captura tela e áudio | Usuário do sistema (UID 1000) |
| Módulo Magisk | Inicia o helper na inicialização | Root por poucos segundos |

Fluxo:

1. O helper espera um gesto ou comando do app.
2. O app abre o painel de vidro.
3. Escolha Screenshot, Video ou Audio.
4. O helper cria uma tela virtual segura e/ou grava áudio.
5. O app salva o arquivo no MediaStore.

Parar, tela desligada ou app fechado: o helper interrompe a captura e libera tudo. O app não tem internet, não tem anúncios e nunca chama `su`. Fala com o helper por um socket local, e o helper só aceita o app instalado.

## Como o root funciona

1. Você desbloqueia o bootloader: isso apaga todos os dados do celular.
2. Instala o Magisk com patch na imagem de boot.
3. Instala o módulo Why1Time (pelo instalador ou pelo app Magisk).
4. A cada inicialização, `service.sh` roda como root, inicia o helper com `su 1000 -c ...` e sai.
5. O helper verifica que é UID 1000 e recusa qualquer outro UID.

Nenhum processo root fica ativo. O Magisk é systemless: a partição do sistema não muda e a política SELinux não é tocada.

## Funções

### Captura

| Função | O que faz | Arquivo |
|---|---|---|
| Screenshot | PNG em resolução total, também janelas `FLAG_SECURE` | `Pictures/Why1Time` |
| Video | MP4 H.264 a 30 fps, qualidade Nativa/75 %/50 %, com áudio quando disponível | `Movies/Why1Time` |
| Audio | M4A (AAC), só som | `Music/Why1Time` |

### Fontes de áudio

| Fonte | O que captura |
|---|---|
| Automática (padrão) | Escolhe sozinha entre sistema, chamadas/VoIP e microfone |
| Sistema (mídia) | Vídeos, mensagens de voz, música |
| Chamadas e VoIP | Ligações telefônicas e WhatsApp/VoIP |
| Microfone | O microfone do celular |

O áudio do sistema e das chamadas é capturado mesmo com o volume de mídia em 0; o volume não muda.

### Como abrir o painel

| Modo | Uso |
|---|---|
| Pressionar e segurar Recents | Segure o botão quadrado por 0,4 s. Um toque curto abre Recents. Só com navegação de 3 botões. |
| Bolha flutuante | Ative nas configurações e toque nela. Arraste para onde quiser. Para navegação por gestos. |
| Bloco de configurações rápidas | Adicione o bloco Why1Time. Abre o painel, ou o app se o serviço estiver desligado. |
| Mostrar sobreposição | Botão no app. Precisa do serviço de acessibilidade ativo. |

### Painel e app

| Item | O que faz |
|---|---|
| Painel de vidro | Screenshot, Video, Audio, Parar tudo, Fechar; status visível durante a gravação |
| App — status | Helper conectado e versão, acessibilidade on/off, botões Acessibilidade e Mostrar sobreposição |
| Captura rápida | Os mesmos botões Screenshot, Video e Audio |
| Configurações | Fonte de áudio, qualidade de vídeo, bolha flutuante |
| Capturas recentes e Info | Lista de arquivos recentes; versão app/helper, licença Unlicense, sem rastreamento |

Os arquivos se chamam `Why1Time_YYYYMMDD_HHmmss.png|mp4|m4a`. O log do helper fica em `/data/adb/modules/why1time/helper.log` (logcat: `Why1Time`).

## Vantagens

- Captura janelas `FLAG_SECURE`, como fotos e vídeos view-once do WhatsApp.
- Captura áudio do sistema e de chamadas/VoIP mesmo com o volume em 0.
- Sem permissão de internet, sem anúncios, sem telemetria.
- O app não tem root; o root só é usado na inicialização para iniciar o helper.
- O Magisk é fácil de remover: sem alterações na partição do sistema.

## Desvantagens e limites

- Precisa de Android 12+, bootloader desbloqueado e Magisk.
- Desbloquear o bootloader apaga os dados e pode quebrar o Play Integrity (bancos, pagamentos).
- Conteúdo DRM (Netflix e similares) fica preto.
- Tela parada = um só quadro de vídeo; a rotação durante a captura não é tratada.
- Várias verificações em um celular Magisk real continuam abertas: inicialização do módulo, WhatsApp view-once, chamadas reais, áudio VoIP, alto-falante durante uma chamada.

## Riscos

- O root dá controle total do celular: um módulo ou app malicioso pode ler e alterar tudo.
- Bootloader desbloqueado = celular menos seguro se você perder ou emprestar.
- Dar Shell ao ADB dá root a qualquer PC autorizado para depuração USB.
- As capturas não são criptografadas e podem conter dados sensíveis.
- Um bootloader desbloqueado pode fazer apps bancários e atualizações OTA recusarem funcionar.

## Reversibilidade

1. Execute `uninstall-why1time.cmd` (Windows) ou `uninstall-why1time.sh` (Linux/macOS) com o celular conectado.
2. Ou: remova o módulo Why1Time no Magisk, desligue "Why1Time overlay" em Acessibilidade e desinstale o app.
3. Reinicie o celular: o helper para e o módulo desaparece.
4. Para remover o Magisk: restaure a imagem de boot original (backup do Magisk ou firmware) e reinicie.
5. O bootloader continua desbloqueado; bloquear de novo apaga os dados outra vez.

Os arquivos capturados ficam em `Pictures/Why1Time`, `Movies/Why1Time` e `Music/Why1Time`. O módulo vive só em `/data/adb/modules/why1time` (e em `modules_update` antes de reiniciar).

## Se algo falhar

- `Magisk was not found` → instale o Magisk em um celular com bootloader desbloqueado.
- `Root access was denied` → permita Shell no Magisk (Superuser, +).
- `Helper não conectado` → confira se o módulo Why1Time está ativo no Magisk e reinicie.
- Vídeo ou screenshot preto → conteúdo DRM.
- Instalação falhou → leia `[ERROR]` e `[SOLUTION]` e siga os passos.

## Próximo passo

Abra o app Why1Time e confira se no topo aparece "Helper conectado".
