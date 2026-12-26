# DirtyVivo

**Temporary root + KernelSU Next pre vivo X200 Pro (V2413 / PD2405F) — Android 17 / OriginOS 7 (17.2.12.1).**
Root cez CVE-2026-99491, vyradenie vivo `hooks_defend` ochrany a načítanie KernelSU Next LKM — potom `su` funguje v bežných aplikáciách. Po rebooťe všetko zmizne (temporary root).

<p align="center">
  <img src="docs/screenshots/main.png" width="300" alt="DirtyVivo main screen" />
  &nbsp;&nbsp;
  <img src="docs/screenshots/log.png" width="300" alt="DirtyVivo log" />
</p>

---

## Funkcie

- **One-tap exploit** — `▶ RUN EXPLOIT` spraví celý reťazec: SELinux Permissive → vyradí `vr.ko` → nájde a vyradí `hooks_defend.ko` → načíta `kernelsu.ko` → spustí `ksud late-load` → nastaví KernelSU Next Manager.
- **KernelSU + `su` pre appky** — KernelSU Next Manager (`com.rifsxd.ksunext`) prideľuje root appkám v záložke **Superuser**; `allow_shell=1` je zapnuté, takže `su` funguje aj pre shell/Shizuku.
- **Auto-run po štarte** — po odomknutí počká na Shizuku (Shevery) a celý proces spustí sám.
- **Notifikácie s postupom** — foreground notifikácia ukazuje aktuálny krok (Krok 1/8 … 8/8, HOTOVO / chyba).
- **Log** — monospace log v appke, kopírovanie, uloženie do Download, vyčistenie.
- **Bez AndroidX** — čistý Android framework (Java + XML), malá APK (~9,5 MB).
- **Vlastný ochranný mechanizmus** — `panic_on_oops=0` ešte pred rizikovými krokmi (žiadne reštarty pri oops), všetky zápisy sa overujú (`verified=1`) a opakujú.

## Požiadavky

| Čo | Detail |
|---|---|
| Zariadenie | vivo X200 Pro (V2413 / PD2405F), OriginOS 7, build **17.2.12.1** |
| Kernel | **6.6.127-android15-8-g9219fdbf541a-ab16467006-4k** (adresy v exploite sú pre tento build) |
| Shizuku | [Shevery](https://github.com/HmnDev-Tech/shevery) (Shizuku fork) nainštalované, povolené bezdrôtové ladenie, server spustený |
| SU Manager | [KernelSU Next](https://github.com/KernelSU-Next/KernelSU-Next/releases) **v3.4.x** (`com.rifsxd.ksunext`) nainštalovaný |
| Android | 17 (API 37), minSdk 28 |

> ⚠️ **Iba tento build!** Exploit aj neutralizácia `hooks_defend` používajú adresy a tabuľku symbolov konkrétneho kernelu `6.6.127-android15-8-g9219fdbf541a`. Na inom buildi to nebude fungovať (a môže spôsobiť kernel panic).

## Inštalácia

1. Nainštaluj **Shevery** a **KernelSU Next Manager v3.4.x**.
2. Nainštaluj DirtyVivo APK (build nižšie, alebo z Releases).
3. Zapni v Shevery **bezdrôtové ladenie** a spusti server cez bezdrôtové ladenie.

## Použitie

1. Otvor **DirtyVivo**.
2. Ak treba, ťukni na stavový pill / `RUN EXPLOIT` a povoľ **Shizuku oprávnenie**.
3. Stlač **▶ RUN EXPLOIT** (alebo len počkaj, ak máš zapnutý **Auto-run po štarte** a Shevery už beží).
4. Sleduj notifikáciu / log — kroky:
   - `1/8` SELinux → Permissive + obnova `initialized`
   - `1b` `panic_on_oops → 0` (poistka)
   - `2/8` vypnutie `vr.ko` sys_exit probe
   - `3/8` hľadanie `hooks_defend` hookov (kprobe read)
   - `4/8` vyradenie hookov + notifieru
   - `5/8` načítanie `kernelsu.ko`
   - `6/8` návrat do Permissive (pre `ksud`)
   - `7/8` `ksud late-load`
   - `8/8` nastavenie KernelSU Next Manager
   - `kontrola` `getenforce = Permissive ; su: OK` → **HOTOVO**
5. Otvor **KernelSU Next** → **Superuser** → povoľ root appkám, ktoré ho potrebujú (napr. Root Checker Basic).
6. Otestuj: `su -c id` → `uid=0(root)`, context `u:r:ksu:s0`.

> **Poznámka:** Kým exploit neprebehne, KernelSU Next Manager ukazuje **„Not installed“** — to je normálne, modul `kernelsu.ko` sa načíta až v kroku 5/8.

### Auto-run po štarte

- Zapni prepínač **Auto-run po štarte**.
- Po rebooťe: **odomkni telefón** (bez odomknutia sa appky nespustia), spusti **Shevery** + server cez bezdrôtové ladenie.
- DirtyVivo (foreground service) čaká na Shizuku a potom sám spustí všetky kroky; notifikácia ukazuje postup.
- Ak niečo zlyhá, telefón sa **nereštartuje** (panic_on_oops=0) — appka to skúsi ešte raz, prípadne ťukni na RUN EXPLOIT a pozri log.

## Riešenie problémov

| Problém | Riešenie |
|---|---|
| KernelSU Next píše „Not installed“ pred exploitom | Normálne — modul sa načíta počas kroku 5/8. |
| `NO SHIZUKU` / Shizuku nebeží | Spusti Shevery → bezdrôtové ladenie → server. |
| `PERMISSION` | Ťukni na stavový pill alebo RUN EXPLOIT a povoľ Shizuku oprávnenie. |
| Appka dlho pracuje (2–4 min) | Exploit zápisy sú flaky — appka ich overuje a opakuje; nechaj to bežať. |
| Systém je rozbitý (`Found 0 services`, nejde bežný reštart) | Podrž **Power + Volume Down** ~10–15 s (hardvérový reboot). |
| `su` funguje len pre shell | V KernelSU Next → Superuser povoľ konkrétnu appku. |
| Root zmizol po rebooťe | Temporary root — spusti exploit znova (alebo zapni Auto-run). |

## Ako to funguje (skrátene)

1. **CVE-2026-99491** — uhid fake Wacom touch+pad → UAF `input_dev` → skb spray → write primitive (8 nulových bajtov alebo fixed word na ľubovoľnú kernel adresu).
2. **SELinux** — zero `selinux_state.enforcing` (+ obnova `initialized=0x05` fixed wordom na `selinux_state+1`).
3. **`vr.ko`** — zero `__tracepoint_sys_exit.funcs` (zabije sys_exit killer pre uid 0).
4. **`hooks_defend.ko`** — kprobe-based kernel read cez tracefs (`@adresa` fetcharg) nájde jeho kprobes/notifier; zero `pre_handler` polí, `module_notify_list.head`, `panic_on_oops`.
5. **KernelSU Next LKM** — `kernelsu.ko` s upraveným vermagic; vlastný loader vyrieši 227 neexportovaných symbolov cez statickú tabuľku + KASLR slide a zavolá `init_module`.
6. **`ksud late-load`** — nainštaluje `/data/adb/ksud`, sepolicy, feature inicializáciu.
7. **Manager** — supercall `CHANGE_MANAGER_UID` nastaví UID KernelSU Next Manager (`com.rifsxd.ksunext`), ten dostane driver fd a spravuje allowlist.

Viac v [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## Build

Požiadavky: JDK 17, Android SDK (compileSdk 36), Android NDK r28, Python 3.

```bash
# 1) závislosti (kernelsu.ko z KernelSU-Next v3.4.2 + vermagic patch, ksud z manager APK)
python3 tools/fetch-deps.py

# 2) natívne binárky do app/src/main/assets
ANDROID_NDK_HOME="$HOME/Library/Android/sdk/ndk/28.2.13676358" bash tools/build.sh

# 3) APK
JAVA_HOME=/path/to/jdk17 ./gradlew :app:assembleDebug
# → app/build/outputs/apk/debug/app-debug.apk
```

## Credits

- **gsmchen** — [CVE-2026-99491-SAMSUNG-S25-POC](https://github.com/gsmchen/CVE-2026-99491-SAMSUNG-S25-POC), z ktorého je adaptovaný exploit (`vivo_exp.c`).
- **ShiYue207** — [vivo-gate-research](https://github.com/ShiYue207/vivo-gate-research) (analýza `hooks_defend.ko` / `bsp_security`).
- **kailashrs** — [pd2454-kernelsu-runner](https://github.com/kailashrs/pd2454-kernelsu-runner) (inšpirácia pre neutralizáciu `hooks_defend` a late-load KernelSU).
- **KernelSU-Next** — LKM `kernelsu.ko`, `ksud`, Manager (GPL-2.0).
- **Shizuku / Shevery** — shell (uid 2000) prístup.
- **Dirty Frag** — inšpirácia pre UI.

## Licencia

GPL-2.0-only — viď [LICENSE](LICENSE).

## Disclaimer

Projekt je určený na vzdelávacie a výskumné účely na **vlastnom zariadení**. Temporary root je efemérny (zmizne po rebooťe), môže spôsobiť nestabilitu systému alebo stratu dát. Autor neručí za žiadne škody ani za porušenie záruk či zákonov. Nepoužívaj na zariadeniach, ktoré nevlastníš.
