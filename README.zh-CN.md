[English](README.md) | [Deutsch](README.de.md) | [Español](README.es.md) | **中文 (简体)** | [Français](README.fr.md) | [Português](README.pt.md) | [Русский](README.ru.md)

## ⬇️ [下载 DirtyVivo — 最新版本](https://github.com/SuTeCH007/DirtyVivo/releases/latest)

> [!WARNING]
> **X300 Pro 和 X500 Pro Max 支持为实验性，作者尚未在真实设备上测试。**
> 只有 **vivo X200 Pro（V2413）** 固件 `PD2405F_EX_A_17.2.12.1.W30` 已在真机测试。X300 Pro（`V2514`，`PD2502F_EX_A_17.1.18.2.W20`）和 X500 Pro Max（`V2610`，`PD2602F_EX_A_17.0.13.21.W20`）移植仅基于固件分析，需要手动确认，自动运行保持关闭，可能失败、导致内核崩溃或无法启动。仅限在您自己的设备上使用，风险自负。

**v1.3.2：** X300 Pro 和 X500 Pro Max 实验性移植现使用 ToolSerial OOB KASLR 泄露（CVE-2026-98499），并禁用 vr.ko 的 `sys_enter` / `sys_exit` / `module_load` tracepoint。仍未在真机测试。

# 免责声明

> **仅已在固件 `PD2405F_EX_A_17.2.12.1.W30` 上测试。**
>
> 项目作者**仅在固件 `PD2405F_EX_A_17.2.12.1.W30` 上测试过 DirtyVivo**（vivo X200 Pro / V2413，内核 `6.6.127-android15-8-g9219fdbf541a-ab16467006-4k`）。
>
> 对旧版固件的支持——**`PD2405F_EX_A_17.2.11.3.W20`**、**`PD2405F_EX_A_17.2.11.3.W30`** 和 **`PD2405F_EX_A_16.1.18.6.W30`**（内核 `6.6.127-android15-8-g94150e51ff28-ab16242081-4k`）——**仅根据完整固件镜像**（`boot.img`、提取的内核、kallsyms）推导得出。**作者从未在真实设备上测试过这些旧版配置。** 它们按原样提供，不保证可用；运行可能导致失败、系统不稳定、内核崩溃或数据丢失。
>
> 这是一个面向**你自己设备**的实验性临时 root 工具，不是永久解锁，也不是受支持的产品。使用风险自负。作者对任何损坏、数据丢失、保修或法律问题概不负责。请勿在非本人设备或未经许可的设备上使用。

> **vivo X300 Pro — 实验性移植（未在真机测试）：** 构建 `PD2502F_EX_A_17.1.18.2.W20`（型号 `V2514`，内核 `6.12.58-android16-6-g09eda8c8505a-ab15950084-4k`）现已有专门的实验性移植（X300 payload + android16-6.12 LKM）。它从未在真实设备上运行过；手动 RUN EXPLOIT 需要确认警告，自动运行保持关闭。可能失败、导致内核崩溃或无法启动 — 仅限在您自己的设备上使用，风险自负。

> **vivo X500 Pro Max — 实验性移植（未在真机测试）：** `V2610` / `PD2602F_EX_A_17.0.13.21.W20`（内核 `6.18.21-android17-5-g9342cbc81749-ab16234377-4k`）已有专门的实验性移植（X500 payload + android17-6.18 LKM）。手动 RUN EXPLOIT 会发出警告，自动运行保持关闭；它从未在真实设备上运行过 — 仅限在您自己的设备上使用，风险自负。

---

# DirtyVivo

**DirtyVivo** 是一款面向 **vivo X200 Pro（V2413 / PD2405F）**、运行 OriginOS 7 的实验性**临时 root + KernelSU** 工具。它利用 **CVE-2026-99491** 获得短时 root shell，禁用 vivo 的 `hooks_defend` 模块限制，并延迟加载 **KernelSU LKM**——根据所选 SU 管理器，加载官方 KernelSU v3.3.2 模块或 KernelSU-Next v3.4.2。之后，普通应用即可使用 `su`，你的 KernelSU / KernelSU Next 管理器也可以为其授予 root。

root 是**临时的**：重启后手机会恢复为干净、未 root 的状态（bootloader 仍保持锁定）。DirtyVivo 还包含构建/配置校验、SU 管理器选择器（从所选管理器自己的 APK 中提取 `ksud`）、开机后自动运行（Shizuku/Shevery 启动后）、失败锁定、禁用模块应急开关、分区只读保护、带通知的分步进度 UI、严格的 `su` 与管理器驱动 fd 校验，以及 7 种界面语言。

> **实际情况：** 尽管受到 DirtyFrag/DFRoot 启发，DirtyVivo 目前**仍离不开 Shizuku**。CVE-2026-99491 需要 `/dev/uhid` 和原始 tracefs，普通应用在此版本上无法访问；而普通应用可用的 CVE-2026-43284 路径已在此内核中修复。详见 [docs/NO-SHIZUKU.md](docs/NO-SHIZUKU.md)。

<p align="center">
  <img src="docs/screenshots/main.png" width="200" alt="DirtyVivo 主界面" />
  &nbsp;
  <img src="docs/screenshots/log.png" width="200" alt="DirtyVivo 日志" />
  &nbsp;
  <img src="docs/screenshots/light.png" width="200" alt="DirtyVivo 浅色主题" />
</p>

---

- **界面与工具** — 实时计时器、数值黄色高亮、彩色图标的设备信息分组卡片、标题栏标志、带真实应用图标和 LKM 标签的当前 SU 管理器卡片（点按打开管理器）、管理器选择器中的应用图标、有 root 时的快捷操作、日志筛选 + 完整/步骤模式、深色/浅色主题切换和 AMOLED 纯黑、分享诊断信息、GitHub 更新检查以及清理/卸载指南。
- **预检与外部配置** — 每次运行 exploit 前进行只读就绪检查（配置/型号/版本/内核/页大小/Shizuku/uhid/tracefs/SELinux/符号/管理器/payloads）；菜单 → 就绪诊断；外部 `profiles-v1.json` 源（SHA-256 校验 payload）以及本地 JSON 配置导入。见 [docs/PROFILES.md](docs/PROFILES.md)。 还包括 Shizuku 要求横幅/对话框（自动检测 helper 应用）、可读的预检失败摘要、滚动位置修复以及手动运行后自动返回 DirtyVivo。 菜单分为 配置 / 诊断 / 设置；诊断 → 导出诊断信息会将 JSON 报告（设备、内核、配置、payload、Shizuku、SU 管理器、预检、日志末尾）保存到 Download 并打开分享面板。X300 Pro 静态移植分析见 [docs/X300PRO-PORT.md](docs/X300PRO-PORT.md)（配置仍被阻止）。

## 功能

- **一键 exploit** — `▶ RUN EXPLOIT` 执行完整流程：SELinux 设为 Permissive → 禁用 `vr.ko` → 查找并中和 `hooks_defend.ko` → 加载 `kernelsu*.ko` → 执行 `ksud late-load` → 配置 SU 管理器。
- **KernelSU + 应用 `su`** — 在管理器的 **Superuser** 标签页为应用授予 root；已启用 `allow_shell=1`，因此 shell/Shizuku 也能使用 `su`。
- **配置 + 严格构建校验** — 除非设备是运行受支持固件配置的 vivo V2413，否则拒绝运行：
  - `PD2405F_EX_A_17.2.12.1.W30` — 内核 `6.6.127-android15-8-g9219fdbf541a-ab16467006-4k`（`new`）——**作者已在真实设备上测试**
  - `PD2405F_EX_A_17.2.11.3.W20`、`17.2.11.3.W30`、`16.1.18.6.W30` — 内核 `6.6.127-android15-8-g94150e51ff28-ab16242081-4k`（`old`）——**仅从完整固件推导，作者从未在真实设备上测试**
  其他版本不会写入任何内容。`hkdprobe` 和 `ksloader` 会选择对应的符号表；loader 会为当前内核修补模块 vermagic。（vivo X300 Pro V2514 在 PD2502F_EX_A_17.1.18.2.W20 上有单独的实验性、未在真机测试的移植。）
- **SU 管理器选择 + 匹配的 LKM** — 扫描安装了带 `libksud.so` 应用的已安装程序，允许选择其一，从其 APK 中提取 `ksud`，并加载匹配的内置 LKM：
  - KernelSU Next（`com.rifsxd.ksunext`）→ `kernelsu.ko`（KernelSU-Next v3.4.2，227 个未导出符号）
  - 官方 KernelSU（`me.weishu.kernelsu`）→ `kernelsu_official.ko`（KernelSU v3.3.2，242 个未导出符号；管理器由内核的 throne tracker 自动加冕）
  两者在 `17.2.12.1.W30` 上均测试为完全可用；Magisk 不兼容——详见 [docs/MANAGERS.md](docs/MANAGERS.md)。
- **部分状态修复** — 如果本次启动中 `kernelsu` 已加载，但 `su`/管理器配置不完整，DirtyVivo 会跳过 exploit，只修复 `ksud` + 管理器。
- **开机自动运行 + 失败锁定** — 解锁后等待 Shizuku（Shevery）；连续 2 次自动运行失败后会自动关闭，避免循环。
- **禁用 KernelSU 模块** 应急开关 — 在 `ksud` 启动前，将所有已安装的 `/data/adb/modules/*` 标记为禁用，以防模块破坏 root。
- **分区只读保护** — 在本次启动中将 `super`、`misc`、`steady` 以及 `*_a`/`*_b` 块设备设为只读。
- **分步进度 UI** — 顶部进度框显示当前步骤、百分比和确定性的青柠色进度条（0 → 100 %），切换步骤时淡入淡出，结束时淡出隐藏。通知显示相同步骤。
- **严格校验** — DONE 同时要求 `su -c id` 为 uid 0 **且** 管理器进程确实拥有 `anon_inode:[ksu_driver]` fd。绿色状态不再能掩盖损坏的管理器。
- **7 种语言** — 英语、德语、西班牙语、简体中文、法语、葡萄牙语和俄语。默认跟随系统语言；可随时在 **⋮ → 语言** 中更改。
- **日志** — 等宽日志视图，支持复制、保存到 Download 和清空。
- **无 AndroidX** — 纯 Android framework（Java + XML），APK 小（约 4 MB）。

## 要求

| 项目 | 详情 |
|---|---|
| 设备 | vivo X200 Pro（V2413 / PD2405F），OriginOS 7 |
| 固件（已测试） | **PD2405F_EX_A_17.2.12.1.W30**——作者唯一在真实设备上测试过的固件 |
| 固件（未测试） | **17.2.11.3.W20 / W30**、**16.1.18.6.W30**——仅从完整固件镜像推导的配置，作者从未在硬件上测试 |
| 内核 | `6.6.127-android15-8-g9219fdbf541a-ab16467006-4k`（新）或 `6.6.127-android15-8-g94150e51ff28-ab16242081-4k`（旧） |
| Shizuku | 已安装 [Shevery](https://github.com/HmnDev-Tech/shevery)（Shizuku fork），已启用无线调试，服务器运行中 |
| SU 管理器 | **KernelSU Next v3.4.x**（`com.rifsxd.ksunext`）或 **官方 KernelSU v3.3.x**（`me.weishu.kernelsu`）——两者均在 `17.2.12.1.W30` 上测试为完全可用。不支持 Magisk。详见 [docs/MANAGERS.md](docs/MANAGERS.md)。 |
| Android | 17（API 37），minSdk 28 |

> ⚠️ **仅限这些配置！** exploit 和 `hooks_defend` 中和逻辑使用上面列出内核的地址与符号表。在其他版本上不会工作（且可能导致内核崩溃）。DirtyVivo 会在应用中强制检查并拒绝在其他设备上运行。

> ℹ️ **仍需要 Shizuku。** CVE-2026-99491 需要 `/dev/uhid` 和原始 tracefs，普通应用在此版本上无法访问；无 Shizuku 的 DirtyFrag 路径（CVE-2026-43284）已在此内核中修复。详情：[docs/NO-SHIZUKU.md](docs/NO-SHIZUKU.md)。

## 安装

1. 安装 **Shevery** 以及 **官方 KernelSU v3.3.x**（`me.weishu.kernelsu`）或 **KernelSU Next v3.4.x**（`com.rifsxd.ksunext`）。
2. 安装 DirtyVivo APK — **[从 Releases 下载最新 APK](https://github.com/SuTeCH007/DirtyVivo/releases/latest)**（或在下方自行构建）。
3. 在 Shevery 中开启**无线调试**并启动服务器。

## 使用

1. 打开 **DirtyVivo**。
2. 如有需要，点击状态胶囊 / `RUN EXPLOIT` 并授予 **Shizuku 权限**。
3. 按下 **▶ RUN EXPLOIT**（如果已开启**开机自动运行**且 Shevery 已运行，只需等待）。
4. 观察通知/日志——步骤如下：
   - `1/8` SELinux → Permissive，并恢复 `initialized`
   - `1b` `panic_on_oops → 0`（安全）
   - `2/8` 禁用 `vr.ko` 的 sys_exit 探针
   - `3/8` 查找 `hooks_defend` 钩子（kprobe 读取；预期 11 个目标）
   - `4/8` 中和钩子 + notifier
   - `5/8` 加载 `kernelsu*.ko`
   - `6/8` 再次设为 Permissive（供 `ksud` 使用）
   - `7/8` 只读保护、可选禁用模块、`ksud late-load`
   - `8/8` 配置 SU 管理器并校验其获得 `ksu_driver` fd
   - `verification` `su: OK ; manager fd: OK` → **完成**
5. 打开你的 SU 管理器（**KernelSU** 或 **KernelSU Next**）→ **Superuser** → 为需要 root 的应用授权（例如 Root Checker Basic）。
6. 测试：`su -c id` → `uid=0(root)`，上下文 `u:r:ksu:s0`。

> **注意：** exploit 运行前，SU 管理器显示 **“Not installed”** 是正常的——对应的 `kernelsu*.ko` 模块只在步骤 5/8 加载。

### 开机自动运行

- 打开 **开机自动运行** 开关。
- 重启后：**解锁手机**（锁屏时应用无法启动），然后启动 **Shevery** 和无线调试服务器。
- DirtyVivo（前台服务）会等待 Shizuku 并自动执行所有步骤；通知显示进度。
- 如果失败，手机**不会**重启（`panic_on_oops=0`）——应用会重试一次，或按 RUN EXPLOIT 并查看日志。
- **失败锁定：**连续两次自动运行失败会自动关闭自动运行并发出通知，避免糟糕状态导致启动循环。检查日志后请手动重新开启。

### 语言

- 默认跟随系统语言（如果属于支持的 7 种语言，否则为英语）。
- 更改方式：**⋮ → 语言** → 选择 7 种语言之一 → **确定**。选择仅保存在应用内。

## 故障排除

| 问题 | 解决方法 |
|---|---|
| exploit 前 SU 管理器显示“Not installed” | 正常——内核模块在步骤 5/8 加载。 |
| `NO SHIZUKU` / Shizuku 未运行 | 启动 Shevery → 无线调试 → 服务器。 |
| `PERMISSION` | 点击状态胶囊或 RUN EXPLOIT 并授予 Shizuku 权限。 |
| 应用运行很久（2–4 分钟） | exploit 写入不稳定——应用会校验并重试；请耐心等待。 |
| 系统损坏（`Found 0 services`，正常重启无效） | 按住 **电源键 + 音量下键** 约 10–15 秒（硬件重启）。 |
| `su` 只对 shell 有效 | 在 KernelSU / KernelSU Next → Superuser 中为具体应用授权。 |
| 重启后 root 消失 | 临时 root——重新运行 exploit（或开启自动运行）。 |
| 旧版固件配置 | **作者未在硬件上测试。** `17.2.11.3.W20/W30` 和 `16.1.18.6.W30` 配置仅从固件 `boot.img` + kallsyms 推导（应用会自动识别 `old` 并使用自己的 `hkdprobe`/`ksloader` 表和 vermagic）。刷机风险自负；如果 `hooks_defend` 不同，应用会在写入前于 `targets: 11` 检查处中止。 |
| 不支持的版本 | DirtyVivo 拒绝在其他版本/内核上运行。支持：`17.2.12.1.W30`（新内核）、`17.2.11.3.W20/W30`、`16.1.18.6.W30`（旧内核）。 |
| `hooks_defend` 目标数量不是 11 | 内核错误或厂商钩子发生变化。运行会在任何写入前中止。 |
| 运行后管理器仍显示“Not installed” | 在日志中查找 `manager fd: NO`；尝试 CHANGE SU MANAGER 并选择已安装的管理器。 |

## 工作原理（简述）

1. **CVE-2026-99491** — UHID 伪造 Wacom touch+pad → `input_dev` UAF → skb spray → 写入原语（向任意内核地址写入 8 个零字节或一个固定字）。
2. **SELinux** — 将 `selinux_state.enforcing` 清零（并在 `selinux_state+1` 写入固定字恢复 `initialized=0x05`）。
3. **`vr.ko`** — 将 `__tracepoint_sys_exit.funcs` 清零（禁用针对 uid 0 的 sys_exit killer）。
4. **`hooks_defend.ko`** — 通过 tracefs 的 kprobe 读取（`@address` fetcharg）查找其 kprobe/notifier；清零 `pre_handler` 字段、`module_notify_list.head`、`panic_on_oops`。
5. **KernelSU LKM** — KernelSU Next 使用 `kernelsu.ko`（KernelSU-Next v3.4.2，227 个未导出符号），官方 KernelSU 使用 `kernelsu_official.ko`（官方 KernelSU v3.3.2，242 个符号）。自定义 loader 通过按配置的静态表 + KASLR slide 解析符号，在内存中修补 vermagic，并调用 `init_module`。
6. **`ksud late-load`** — 安装 `/data/adb/ksud`、sepolicy 和功能初始化。
7. **管理器** — KernelSU Next 通过 supercall `CHANGE_MANAGER_UID` 设置管理器 UID（`com.rifsxd.ksunext`）。官方 KernelSU 通过其内核 throne tracker 自动加冕内置管理器（`me.weishu.kernelsu`），因此跳过 `setmgr`。两种情况下管理器随后都会获得驱动 fd 并管理白名单。

更多内容见 [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)。

## 构建

要求：JDK 17、Android SDK（compileSdk 36）、Android NDK r28、Python 3。

```bash
# 1) 依赖（来自 KernelSU-Next v3.4.2 的 kernelsu.ko + 来自 KernelSU v3.3.2 的 kernelsu_official.ko + vermagic 修补；
#    ksud 在运行时从所选管理器自己的 libksud.so 提取；
#    ksloader 在内存中为当前配置修补 vermagic）
python3 tools/fetch-deps.py

# 2) 将原生二进制构建到 app/src/main/assets（vivo_exp, ksloader, hkdprobe, setmgr, trig, roprotect）
ANDROID_NDK_HOME="$HOME/Library/Android/sdk/ndk/28.2.13676358" bash tools/build.sh

# 3) APK
JAVA_HOME=/path/to/jdk17 ./gradlew :app:assembleDebug
# → app/build/outputs/apk/debug/app-debug.apk
```

## 致谢

- **gsmchen** — [CVE-2026-99491-SAMSUNG-S25-POC](https://github.com/gsmchen/CVE-2026-99491-SAMSUNG-S25-POC)，`vivo_exp.c` 中适配的 exploit。
- **ShiYue207** — [vivo-gate-research](https://github.com/ShiYue207/vivo-gate-research)（`hooks_defend.ko` / `bsp_security` 分析）。
- **kailashrs** — [pd2454-kernelsu-runner](https://github.com/kailashrs/pd2454-kernelsu-runner)（中和 `hooks_defend` 与 KernelSU late-load 的灵感来源）。
- **KernelSU-Next** — LKM `kernelsu.ko`、管理器 APK 中的 `libksud.so`、Manager（GPL-2.0）。
- **KernelSU（官方）** — LKM `kernelsu_official.ko`、管理器 APK 中的 `libksud.so`、Manager（GPL-2.0）。
- **Shizuku / Shevery** — shell（uid 2000）访问。
- **Dirty Frag / DFRoot / 1Root-S26** — UI、管理器选择、禁用模块应急开关、分区只读保护、失败锁定和配置校验的灵感来源。见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。

## 许可证

GPL-2.0-only — 见 [LICENSE](LICENSE)。

## 免责声明

本项目仅用于在**你自己的设备**上进行教育和研究。临时 root 是临时的（重启后消失），可能导致系统不稳定或数据丢失。作者对任何损坏或保修/法律违规不承担责任。请勿在非本人设备上使用。
