[English](README.md) | [Deutsch](README.de.md) | [Español](README.es.md) | [中文 (简体)](README.zh-CN.md) | [Français](README.fr.md) | **Português** | [Русский](README.ru.md)

## ⬇️ [Baixar DirtyVivo — versão mais recente](https://github.com/SuTeCH007/DirtyVivo/releases/latest)

> [!WARNING]
> **O suporte para X300 Pro e X500 Pro Max é experimental e NÃO foi testado em um dispositivo real pelo autor.**
> Apenas o **vivo X200 Pro (V2413)** com firmware `PD2405F_EX_A_17.2.12.1.W30` foi testado em hardware. Os ports do X300 Pro (`V2514`, `PD2502F_EX_A_17.1.18.2.W20`) e X500 Pro Max (`V2610`, `PD2602F_EX_A_17.0.13.21.W20`) foram criados apenas a partir da análise de firmware, exigem confirmação manual, mantêm a execução automática desativada e podem falhar, causar kernel panic ou bootloop. Use apenas no seu próprio dispositivo e por sua conta e risco.

**v1.3.2:** os ports experimentais do X300 Pro e X500 Pro Max agora usam o vazamento KASLR ToolSerial OOB (CVE-2026-98499) e desativam os tracepoints `sys_enter` / `sys_exit` / `module_load` do vr.ko. Ainda não testados em hardware real.

# DISCLAIMER

> **Testado apenas no firmware `PD2405F_EX_A_17.2.12.1.W30`.**
>
> O autor do projeto **testou o DirtyVivo apenas no firmware `PD2405F_EX_A_17.2.12.1.W30`** (vivo X200 Pro / V2413, kernel `6.6.127-android15-8-g9219fdbf541a-ab16467006-4k`).
>
> O suporte a firmwares mais antigos — **`PD2405F_EX_A_17.2.11.3.W20`**, **`PD2405F_EX_A_17.2.11.3.W30`** e **`PD2405F_EX_A_16.1.18.6.W30`** (kernel `6.6.127-android15-8-g94150e51ff28-ab16242081-4k`) — foi derivado **apenas de imagens completas de firmware** (`boot.img`, kernel extraído, kallsyms). **Esses perfis antigos nunca foram testados em um dispositivo real pelo autor.** São fornecidos como estão, sem qualquer garantia de funcionamento; executá-los pode falhar, deixar o sistema instável ou causar kernel panic / perda de dados.
>
> Esta é uma ferramenta experimental de root temporário para **seu próprio dispositivo**, não um desbloqueio permanente nem um produto suportado. Use por sua conta e risco. O autor não se responsabiliza por danos, perda de dados, violação de garantia ou de leis. Não use em dispositivos que não sejam seus ou sem permissão.

> **vivo X300 Pro — port experimental (não testado em hardware):** a build `PD2502F_EX_A_17.1.18.2.W20` (modelo `V2514`, kernel `6.12.58-android16-6-g09eda8c8505a-ab15950084-4k`) agora tem um port experimental dedicado (payloads X300 + LKMs android16-6.12). Nunca foi executado em um dispositivo real; RUN EXPLOIT manual exige confirmar um aviso e a execução automática continua desativada. Pode falhar, causar kernel panic ou bootloop — use apenas no seu próprio dispositivo e por sua conta e risco.

> **vivo X500 Pro Max — port experimental (não testado em hardware):** `V2610` / `PD2602F_EX_A_17.0.13.21.W20` (kernel `6.18.21-android17-5-g9342cbc81749-ab16234377-4k`) tem um port experimental dedicado (payloads X500 + LKMs android17-6.18). RUN EXPLOIT manual avisa e a execução automática continua desativada; nunca foi executado em um dispositivo real — use apenas no seu próprio dispositivo e por sua conta e risco.

---

# DirtyVivo

**DirtyVivo** é um utilitário experimental de **root temporário + KernelSU** para o **vivo X200 Pro (V2413 / PD2405F)** com OriginOS 7. Ele usa **CVE-2026-99491** para obter um shell root temporário, neutraliza a barreira do módulo `hooks_defend` da vivo e carrega um **LKM KernelSU** — o módulo oficial KernelSU v3.3.2 ou o KernelSU-Next v3.4.2, conforme o gerenciador SU selecionado. Depois disso, `su` funciona em apps comuns e seu gerenciador KernelSU / KernelSU Next pode conceder root a eles.

O root é **efêmero** — reiniciar devolve o telefone a um estado limpo, sem root (o bootloader continua bloqueado). O DirtyVivo também inclui trava de build/perfil, seletor de gerenciador SU que prepara `ksud` a partir do próprio APK do gerenciador selecionado, execução automática após iniciar (quando Shizuku/Shevery estiver rodando), bloqueio após falhas repetidas, interruptor de emergência para desativar módulos, proteção RO de partições, UI de progresso por etapas com notificações, verificação rigorosa de `su` + fd do driver do gerenciador e 7 idiomas de interface.

> **Alerta de realidade:** apesar da inspiração no DirtyFrag/DFRoot, o DirtyVivo **não é livre de Shizuku** hoje. O CVE-2026-99491 precisa de `/dev/uhid` e tracefs bruto, inacessíveis a um app não confiável nesta build, e o caminho acessível a apps CVE-2026-43284 já está corrigido neste kernel. Veja [docs/NO-SHIZUKU.md](docs/NO-SHIZUKU.md).

<p align="center">
  <img src="docs/screenshots/main.png" width="200" alt="Tela principal do DirtyVivo" />
  &nbsp;
  <img src="docs/screenshots/log.png" width="200" alt="Registro do DirtyVivo" />
  &nbsp;
  <img src="docs/screenshots/light.png" width="200" alt="Tema claro do DirtyVivo" />
</p>

---

- **UI e ferramentas** — cronômetro ao vivo, valores em amarelo, cartão de dispositivo agrupado com ícones coloridos, logo na barra de título, cartão do gerente SU ativo com o ícone real do app + chip LKM (toque abre o gerente), ícones de apps no seletor de gerente, ações rápidas com root, filtro de registro + modo COMPLETO/ETAPAS, tema escuro/claro e preto AMOLED, compartilhar diagnóstico, verificação de atualizações no GitHub e guia de limpeza/desinstalação.
- **Preflight e perfis externos** — verificações somente leitura (perfil/modelo/build/kernel/tamanho de página/Shizuku/uhid/tracefs/SELinux/símbolos/gerente/payloads) antes de cada exploit; menu → Diagnóstico de prontidão; feed externo `profiles-v1.json` com payloads verificados por SHA-256 e importação local de perfis JSON. Ver [docs/PROFILES.md](docs/PROFILES.md). Também inclui banner/diálogos de requisito do Shizuku com detecção do app auxiliar, resumos legíveis de falhas do preflight, correções de posição de rolagem e retorno automático ao DirtyVivo após uma execução manual. O menu é agrupado em Perfis / Diagnóstico / Configurações; Diagnóstico → Exportar diagnóstico salva um relatório JSON (dispositivo, kernel, perfil, payloads, Shizuku, gerente SU, preflight, final do log) em Download e abre o compartilhamento. A análise estática do port do X300 Pro está em [docs/X300PRO-PORT.md](docs/X300PRO-PORT.md) (o perfil continua bloqueado).

## Recursos

- **Exploit com um toque** — `▶ RUN EXPLOIT` executa toda a cadeia: SELinux Permissive → desativar `vr.ko` → encontrar e neutralizar `hooks_defend.ko` → carregar `kernelsu*.ko` → executar `ksud late-load` → configurar o gerenciador SU.
- **KernelSU + `su` para apps** — concede root aos apps na aba **Superuser** do gerenciador; `allow_shell=1` está ativado, então `su` também funciona para shell/Shizuku.
- **Perfis + trava rígida de build** — recusa executar a menos que o dispositivo seja um vivo V2413 com perfil de firmware suportado:
  - `PD2405F_EX_A_17.2.12.1.W30` — kernel `6.6.127-android15-8-g9219fdbf541a-ab16467006-4k` (`new`) — **testado em dispositivo real pelo autor**
  - `PD2405F_EX_A_17.2.11.3.W20`, `17.2.11.3.W30`, `16.1.18.6.W30` — kernel `6.6.127-android15-8-g94150e51ff28-ab16242081-4k` (`old`) — **derivado apenas de firmware completo, NUNCA testado em dispositivo real pelo autor**
  Nada é escrito em outra build. `hkdprobe` e `ksloader` selecionam a tabela de símbolos correspondente; o loader corrige o vermagic do módulo para o kernel em execução. (o vivo X300 Pro V2514 em PD2502F_EX_A_17.1.18.2.W20 tem um port experimental separado, não testado em hardware.)
- **Seletor de gerenciador SU + LKM correspondente** — escaneia apps instalados com `libksud.so`, permite escolher um, prepara `ksud` a partir do APK dele e carrega o LKM empacotado correspondente:
  - KernelSU Next (`com.rifsxd.ksunext`) → `kernelsu.ko` (KernelSU-Next v3.4.2, 227 símbolos não exportados)
  - KernelSU oficial (`me.weishu.kernelsu`) → `kernelsu_official.ko` (KernelSU v3.3.2, 242 símbolos não exportados; o gerenciador é coroado automaticamente pelo throne tracker do kernel)
  Ambos foram testados como totalmente funcionais em `17.2.12.1.W30`; o Magisk não é compatível — detalhes em [docs/MANAGERS.md](docs/MANAGERS.md).
- **Reparo de estado parcial** — se `kernelsu` já está carregado neste boot mas `su`/configuração do gerenciador está incompleta, o DirtyVivo pula o exploit e repara apenas `ksud` + gerenciador.
- **Execução automática ao iniciar com bloqueio por falhas** — após desbloquear, espera o Shizuku (Shevery); após 2 execuções automáticas falhas, desativa-se em vez de entrar em loop.
- **Interruptor «Desativar módulos do KernelSU»** — marca todos os `/data/adb/modules/*` instalados como desativados antes de o `ksud` iniciar, caso um módulo quebre o root.
- **Proteção RO de partições** — marca `super`, `misc`, `steady` e dispositivos de bloco `*_a`/`*_b` como somente leitura para o boot atual.
- **UI de progresso por etapas** — a caixa de progresso mostra a etapa atual, porcentagem e uma barra de progresso lima determinada (0 → 100 %), com transição ao avançar e desaparecimento ao final. A notificação mostra a mesma etapa.
- **Verificação rigorosa** — DONE exige tanto `su -c id` = uid 0 **quanto** um fd `anon_inode:[ksu_driver]` no processo do gerenciador. Um status verde não pode mais esconder um gerenciador quebrado.
- **7 idiomas** — inglês, alemão, espanhol, chinês simplificado, francês, português e russo. Segue o idioma do sistema por padrão; altere quando quiser em **⋮ → Idioma**.
- **Registro** — visualização monoespaçada com copiar, salvar em Download e limpar.
- **Sem AndroidX** — framework Android puro (Java + XML), APK pequeno (~4 MB).

## Requisitos

| Item | Detalhe |
|---|---|
| Dispositivo | vivo X200 Pro (V2413 / PD2405F), OriginOS 7 |
| Firmware (testado) | **PD2405F_EX_A_17.2.12.1.W30** — o único firmware testado em dispositivo real pelo autor |
| Firmware (não testado) | **17.2.11.3.W20 / W30**, **16.1.18.6.W30** — perfis derivados de imagens completas de firmware, nunca testados em hardware pelo autor |
| Kernel | `6.6.127-android15-8-g9219fdbf541a-ab16467006-4k` (novo) ou `6.6.127-android15-8-g94150e51ff28-ab16242081-4k` (antigo) |
| Shizuku | [Shevery](https://github.com/HmnDev-Tech/shevery) (fork do Shizuku) instalado, depuração sem fio ativada, servidor em execução |
| Gerenciador SU | **KernelSU Next v3.4.x** (`com.rifsxd.ksunext`) ou **KernelSU oficial v3.3.x** (`me.weishu.kernelsu`) — ambos testados como totalmente funcionais em `17.2.12.1.W30`. Magisk não é suportado. Veja [docs/MANAGERS.md](docs/MANAGERS.md). |
| Android | 17 (API 37), minSdk 28 |

> ⚠️ **Somente estes perfis!** O exploit e a neutralização do `hooks_defend` usam endereços e uma tabela de símbolos para os kernels listados acima. Não funcionarão em outra build (e podem causar kernel panic). O DirtyVivo aplica isso no app e recusa executar em outros casos.

> ℹ️ **O Shizuku ainda é necessário.** O CVE-2026-99491 precisa de `/dev/uhid` e tracefs bruto, inacessíveis a um app não confiável nesta build; o caminho DirtyFrag sem Shizuku (CVE-2026-43284) já está corrigido neste kernel. Detalhes: [docs/NO-SHIZUKU.md](docs/NO-SHIZUKU.md).

## Instalação

1. Instale o **Shevery** e o **KernelSU oficial v3.3.x** (`me.weishu.kernelsu`) ou o **KernelSU Next v3.4.x** (`com.rifsxd.ksunext`).
2. Instale o APK do DirtyVivo — **[baixar o APK mais recente em Releases](https://github.com/SuTeCH007/DirtyVivo/releases/latest)** (ou compile abaixo).
3. Ative a **depuração sem fio** no Shevery e inicie o servidor.

## Uso

1. Abra o **DirtyVivo**.
2. Se necessário, toque na pílula de status / `RUN EXPLOIT` e permita a **permissão do Shizuku**.
3. Pressione **▶ RUN EXPLOIT** (ou apenas aguarde se **Execução automática ao iniciar** estiver ativada e o Shevery já estiver rodando).
4. Acompanhe a notificação / registro — as etapas:
   - `1/8` SELinux → Permissive + restaurar `initialized`
   - `1b` `panic_on_oops → 0` (segurança)
   - `2/8` desativar a sonda sys_exit do `vr.ko`
   - `3/8` encontrar hooks do `hooks_defend` (leitura kprobe; espera 11 alvos)
   - `4/8` neutralizar hooks + notificador
   - `5/8` carregar `kernelsu*.ko`
   - `6/8` Permissive novamente (para o `ksud`)
   - `7/8` proteção RO, desativação opcional de módulos, `ksud late-load`
   - `8/8` configurar gerenciador SU + verificar se recebeu o fd `ksu_driver`
   - `verification` `su: OK ; manager fd: OK` → **CONCLUÍDO**
5. Abra seu gerenciador SU (**KernelSU** ou **KernelSU Next**) → **Superuser** → conceda root aos apps que precisam (ex.: Root Checker Basic).
6. Teste: `su -c id` → `uid=0(root)`, contexto `u:r:ksu:s0`.

> **Nota:** antes do exploit, seu gerenciador SU mostra **"Not installed"** — é normal; o módulo `kernelsu*.ko` correspondente só é carregado na etapa 5/8.

### Execução automática ao iniciar

- Ative o interruptor **Execução automática ao iniciar**.
- Após reiniciar: **desbloqueie o telefone** (apps não iniciam bloqueados), depois inicie o **Shevery** e o servidor de depuração sem fio.
- O DirtyVivo (serviço em primeiro plano) espera o Shizuku e executa todas as etapas sozinho; a notificação mostra o progresso.
- Se algo falhar, o telefone **não** reinicia (`panic_on_oops=0`) — o app tenta mais uma vez, ou pressione RUN EXPLOIT e verifique o registro.
- **Bloqueio por falhas:** duas execuções automáticas falhas desativam a execução automática e mostram uma notificação, para que um estado ruim não cause loop de inicialização. Reative manualmente depois de verificar o registro.

### Idioma

- Por padrão, o app segue o idioma do sistema (se for um dos suportados; caso contrário, inglês).
- Para alterar: **⋮ → Idioma** → escolha um dos 7 idiomas → **OK**. A escolha é salva apenas para o app.

## Solução de problemas

| Problema | Solução |
|---|---|
| Gerenciador SU mostra "Not installed" antes do exploit | Normal — o módulo do kernel é carregado na etapa 5/8. |
| `NO SHIZUKU` / Shizuku não está rodando | Inicie o Shevery → Depuração sem fio → servidor. |
| `PERMISSION` | Toque na pílula de status ou RUN EXPLOIT e permita a permissão do Shizuku. |
| O app demora muito (2–4 min) | As escritas do exploit são instáveis — o app verifica e tenta novamente; deixe rodar. |
| Sistema quebrado (`Found 0 services`, reinício normal falha) | Segure **Power + Volume abaixo** ~10–15 s (reinício por hardware). |
| `su` funciona apenas para shell | Em KernelSU / KernelSU Next → Superuser, permita o app específico. |
| Root sumiu após reiniciar | Root temporário — execute o exploit novamente (ou ative a execução automática). |
| Perfil de firmware antigo | **Não testado em hardware pelo autor.** Perfis para `17.2.11.3.W20/W30` e `16.1.18.6.W30` são derivados apenas de `boot.img` + kallsyms (o app detecta `old` e usa suas próprias tabelas `hkdprobe`/`ksloader` e vermagic). Flashe por sua conta e risco; se `hooks_defend` for diferente, o app aborta em `targets: 11` antes de escrever. |
| Build não suportada | O DirtyVivo recusa executar em outras builds/kernels. Suportadas: `17.2.12.1.W30` (kernel novo), `17.2.11.3.W20/W30`, `16.1.18.6.W30` (kernel antigo). |
| Contagem de alvos do `hooks_defend` não é 11 | Kernel errado ou hook do fabricante alterado. A execução aborta antes de qualquer escrita. |
| Gerenciador mostra "Not installed" após a execução | Verifique no registro `manager fd: NO`; tente CHANGE SU MANAGER e selecione o gerenciador instalado. |

## Como funciona (versão curta)

1. **CVE-2026-99491** — UHID Wacom falso touch+pad → UAF de `input_dev` → spray de skb → primitiva de escrita (8 bytes zero ou uma palavra fixa em qualquer endereço do kernel).
2. **SELinux** — zerar `selinux_state.enforcing` (+ restaurar `initialized=0x05` com palavra fixa em `selinux_state+1`).
3. **`vr.ko`** — zerar `__tracepoint_sys_exit.funcs` (desativa o assassino sys_exit para uid 0).
4. **`hooks_defend.ko`** — leitura do kernel via kprobe/tracefs (`@address`) encontra seus kprobes/notificador; zerar os `pre_handler`, `module_notify_list.head`, `panic_on_oops`.
5. **LKM KernelSU** — `kernelsu.ko` (KernelSU-Next v3.4.2, 227 símbolos não exportados) para KernelSU Next, ou `kernelsu_official.ko` (KernelSU oficial v3.3.2, 242 símbolos) para KernelSU oficial. Um loader próprio resolve os símbolos por tabelas estáticas por perfil + slide KASLR, corrige o vermagic em memória e chama `init_module`.
6. **`ksud late-load`** — instala `/data/adb/ksud`, sepolicy e inicialização de recursos.
7. **Gerenciador** — no KernelSU Next, a supercall `CHANGE_MANAGER_UID` define o UID do gerenciador (`com.rifsxd.ksunext`). O KernelSU oficial coroa automaticamente seu gerenciador embutido (`me.weishu.kernelsu`) via throne tracker do kernel, então `setmgr` é pulado. Em ambos os casos o gerenciador recebe o fd do driver e gerencia a allowlist.

Mais em [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## Build

Requisitos: JDK 17, Android SDK (compileSdk 36), Android NDK r28, Python 3.

```bash
# 1) dependências (kernelsu.ko do KernelSU-Next v3.4.2 + kernelsu_official.ko do KernelSU v3.3.2 + patch de vermagic;
#    ksud é preparado em runtime a partir do libksud.so do gerenciador selecionado;
#    ksloader corrige o vermagic em memória para o perfil em execução)
python3 tools/fetch-deps.py

# 2) binários nativos em app/src/main/assets (vivo_exp, ksloader, hkdprobe, setmgr, trig, roprotect)
ANDROID_NDK_HOME="$HOME/Library/Android/sdk/ndk/28.2.13676358" bash tools/build.sh

# 3) APK
JAVA_HOME=/path/to/jdk17 ./gradlew :app:assembleDebug
# → app/build/outputs/apk/debug/app-debug.apk
```

## Créditos

- **gsmchen** — [CVE-2026-99491-SAMSUNG-S25-POC](https://github.com/gsmchen/CVE-2026-99491-SAMSUNG-S25-POC), exploit adaptado em `vivo_exp.c`.
- **ShiYue207** — [vivo-gate-research](https://github.com/ShiYue207/vivo-gate-research) (análise de `hooks_defend.ko` / `bsp_security`).
- **kailashrs** — [pd2454-kernelsu-runner](https://github.com/kailashrs/pd2454-kernelsu-runner) (inspiração para neutralizar `hooks_defend` e late-load do KernelSU).
- **KernelSU-Next** — LKM `kernelsu.ko`, `libksud.so` do APK do gerenciador, Manager (GPL-2.0).
- **KernelSU (oficial)** — LKM `kernelsu_official.ko`, `libksud.so` do APK do gerenciador, Manager (GPL-2.0).
- **Shizuku / Shevery** — acesso shell (uid 2000).
- **Dirty Frag / DFRoot / 1Root-S26** — inspiração de UI, seletor de gerenciador, interruptor de módulos, proteção RO, bloqueio por falhas e trava de perfis. Veja [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

## Licença

GPL-2.0-only — veja [LICENSE](LICENSE).

## Aviso legal

Este projeto é destinado a fins educacionais e de pesquisa em **seu próprio dispositivo**. O root temporário é efêmero (desaparece após reiniciar) e pode causar instabilidade do sistema ou perda de dados. O autor não se responsabiliza por danos ou violações de garantia/leis. Não use em dispositivos que não sejam seus.
