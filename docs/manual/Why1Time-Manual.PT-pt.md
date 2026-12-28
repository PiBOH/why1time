# Why1Time — Manual do utilizador

Captura ecrã e áudio protegidos em Android 12+ com Magisk.

## Início rápido

1. Descarrega `Why1Time-installer-v*.zip` das Releases e extrai-o no PC.
2. No telemóvel ativa Opções de programador e depuração USB e liga-o ao PC.
3. No Magisk 31.1 ou mais recente: abre o Magisk, separador Superuser, toca em + e ativa Shell. Em Magisk mais antigo: aprova o pedido de root.
4. Executa `install-why1time.cmd` (Windows) ou `install-why1time.sh` (Linux/macOS).
5. Depois de reiniciar, abre o Why1Time e verifica se o helper está ligado.

## Como funciona a app

| Parte | O que faz | Permissões |
|---|---|---|
| App Why1Time | Painel, definições, guarda os ficheiros | App normal, sem root |
| Helper | Captura ecrã e áudio | Utilizador de sistema (UID 1000) |
| Módulo Magisk | Inicia o helper no arranque | Root durante poucos segundos |

Fluxo:

1. O helper espera por um gesto ou comando da app.
2. A app abre o painel de vidro.
3. Escolhe Screenshot, Video ou Audio.
4. O helper cria um ecrã virtual seguro e/ou grava áudio.
5. A app guarda o ficheiro no MediaStore.

Stop, ecrã desligado ou app fechada: o helper para a captura e liberta tudo. A app não tem internet, não tem anúncios e nunca chama `su`. Fala com o helper através de um socket local, e o helper só aceita a app instalada.

## Como funciona o root

1. Desbloqueias o bootloader: isto apaga todos os dados do telemóvel.
2. Instalas o Magisk com patch à imagem de arranque.
3. Instalas o módulo Why1Time (pelo instalador ou pela app Magisk).
4. Em cada arranque, `service.sh` corre como root, inicia o helper com `su 1000 -c ...` e termina.
5. O helper verifica que é UID 1000 e recusa qualquer outro UID.

Nenhum processo root fica ativo. O Magisk é systemless: a partição de sistema não muda e a política SELinux não é tocada.

## Funções

### Captura

| Função | O que faz | Ficheiro |
|---|---|---|
| Screenshot | PNG em resolução total, também janelas `FLAG_SECURE` | `Pictures/Why1Time` |
| Video | MP4 H.264 a 30 fps, qualidade Nativa/75 %/50 %, com áudio se disponível | `Movies/Why1Time` |
| Audio | M4A (AAC), só som | `Music/Why1Time` |

### Fontes de áudio

| Fonte | O que captura |
|---|---|
| Automática (padrão) | Escolhe sozinha entre sistema, chamadas/VoIP e microfone |
| Sistema (média) | Vídeos, mensagens de voz, música |
| Chamadas e VoIP | Chamadas telefónicas e WhatsApp/VoIP |
| Microfone | O microfone do telemóvel |

O áudio do sistema e das chamadas é capturado mesmo com o volume multimédia a 0; o volume não muda.

### Como abrir o painel

| Modo | Utilização |
|---|---|
| Pressão longa em Recents | Mantém o botão quadrado 0,4 s. Um toque curto abre Recents. Só com navegação de 3 botões. |
| Bolha flutuante | Ativa-a nas definições e toca nela. Arrasta-a para onde quiseres. Para navegação por gestos. |
| Azulejo de definições rápidas | Adiciona o azulejo Why1Time. Abre o painel, ou a app se o serviço estiver desligado. |
| Mostrar sobreposição | Botão na app. Precisa do serviço de acessibilidade ativo. |

### Painel e app

| Elemento | O que faz |
|---|---|
| Painel de vidro | Screenshot, Video, Audio, Parar tudo, Fechar; estado visível durante a gravação |
| App — estado | Helper ligado e versão, acessibilidade on/off, botões Acessibilidade e Mostrar sobreposição |
| Captura rápida | Os mesmos botões Screenshot, Video e Audio |
| Definições | Fonte de áudio, qualidade de vídeo, bolha flutuante |
| Capturas recentes e Info | Lista de ficheiros recentes; versão app/helper, licença Unlicense, sem rastreio |

Os ficheiros chamam-se `Why1Time_YYYYMMDD_HHmmss.png|mp4|m4a`. O registo do helper está em `/data/adb/modules/why1time/helper.log` (logcat: `Why1Time`).

## Vantagens

- Captura janelas `FLAG_SECURE`, como fotos e vídeos view-once do WhatsApp.
- Captura áudio de sistema e chamadas/VoIP mesmo com o volume a 0.
- Sem permissão de internet, sem anúncios, sem telemetria.
- A app não tem root; o root só é usado no arranque para iniciar o helper.
- O Magisk é fácil de remover: sem alterações à partição de sistema.

## Desvantagens e limites

- Precisa de Android 12+, bootloader desbloqueado e Magisk.
- Desbloquear o bootloader apaga os dados e pode quebrar o Play Integrity (bancos, pagamentos).
- Conteúdo DRM (Netflix e semelhantes) fica preto.
- Ecrã parado = um só fotograma de vídeo; a rotação durante a captura não é tratada.
- Várias verificações num telemóvel Magisk real continuam abertas: arranque do módulo, WhatsApp view-once, chamadas reais, áudio VoIP, altifalante durante uma chamada.

## Riscos

- O root dá controlo total do telemóvel: um módulo ou app maliciosa pode ler e alterar tudo.
- Bootloader desbloqueado = telemóvel menos seguro se o perderes ou emprestares.
- Dar Shell ao ADB dá root a qualquer PC autorizado para depuração USB.
- As capturas não estão cifradas e podem conter dados sensíveis.
- Um bootloader desbloqueado pode fazer apps bancárias e atualizações OTA recusarem funcionar.

## Reversibilidade

1. Executa `uninstall-why1time.cmd` (Windows) ou `uninstall-why1time.sh` (Linux/macOS) com o telemóvel ligado.
2. Ou: remove o módulo Why1Time no Magisk, desliga "Why1Time overlay" em Acessibilidade e desinstala a app.
3. Reinicia o telemóvel: o helper para e o módulo desaparece.
4. Para remover o Magisk: restaura a imagem de arranque original (cópia do Magisk ou firmware) e reinicia.
5. O bootloader continua desbloqueado; voltar a bloqueá-lo apaga os dados outra vez.

Os ficheiros capturados ficam em `Pictures/Why1Time`, `Movies/Why1Time` e `Music/Why1Time`. O módulo vive só em `/data/adb/modules/why1time` (e em `modules_update` antes de reiniciar).

## Se algo falhar

- `Magisk was not found` → instala o Magisk num telemóvel com bootloader desbloqueado.
- `Root access was denied` → permite Shell no Magisk (Superuser, +).
- `Helper não ligado` → verifica se o módulo Why1Time está ativo no Magisk e reinicia.
- Vídeo ou screenshot preto → conteúdo DRM.
- Instalação falhou → lê `[ERROR]` e `[SOLUTION]` e segue os passos.

## Próximo passo

Abre a app Why1Time e verifica se no topo aparece "Helper ligado".
