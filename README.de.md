[English](README.md) | **Deutsch** | [Español](README.es.md) | [中文 (简体)](README.zh-CN.md) | [Français](README.fr.md) | [Português](README.pt.md) | [Русский](README.ru.md)

## ⬇️ [DirtyVivo herunterladen — neueste Version](https://github.com/SuTeCH007/DirtyVivo/releases/latest)

> [!WARNING]
> **Die Unterstützung für X300 Pro und X500 Pro Max ist experimentell und wurde vom Autor NICHT auf einem echten Gerät getestet.**
> Nur **vivo X200 Pro (V2413)** mit Firmware `PD2405F_EX_A_17.2.12.1.W30` wurde auf Hardware getestet. Die Ports für X300 Pro (`V2514`, `PD2502F_EX_A_17.1.18.2.W20`) und X500 Pro Max (`V2610`, `PD2602F_EX_A_17.0.13.21.W20`) basieren nur auf Firmware-Analyse, erfordern manuelle Bestätigung, lassen Auto-Start deaktiviert und können fehlschlagen, einen Kernel-Panic oder Bootloop verursachen. Nur auf eigenen Geräten und auf eigenes Risiko verwenden.

**v1.3.2:** Die experimentellen Ports für X300 Pro und X500 Pro Max nutzen jetzt den ToolSerial-OOB-KASLR-Leak (CVE-2026-98499) und deaktivieren die vr.ko-Tracepoints `sys_enter` / `sys_exit` / `module_load`. Weiterhin nicht auf echter Hardware getestet.

# DISCLAIMER

> **Nur auf Firmware `PD2405F_EX_A_17.2.12.1.W30` getestet.**
>
> Der Projektautor hat **DirtyVivo nur auf der Firmware `PD2405F_EX_A_17.2.12.1.W30` getestet** (vivo X200 Pro / V2413, Kernel `6.6.127-android15-8-g9219fdbf541a-ab16467006-4k`).
>
> Die Unterstützung für ältere Firmwares — **`PD2405F_EX_A_17.2.11.3.W20`**, **`PD2405F_EX_A_17.2.11.3.W30`** und **`PD2405F_EX_A_16.1.18.6.W30`** (Kernel `6.6.127-android15-8-g94150e51ff28-ab16242081-4k`) — wurde **nur aus vollständigen Firmware-Images** (`boot.img`, extrahierter Kernel, kallsyms) abgeleitet. **Diese älteren Profile wurden vom Autor nie auf einem echten Gerät getestet.** Sie werden ohne jegliche Garantie bereitgestellt; die Ausführung kann fehlschlagen, das System instabil machen oder einen Kernel-Panic / Datenverlust verursachen.
>
> Dies ist ein experimentelles Temporary-Root-Tool für **dein eigenes Gerät**, kein dauerhaftes Unlock und kein unterstütztes Produkt. Benutzung auf eigene Gefahr. Der Autor haftet nicht für Schäden, Datenverlust, Garantie- oder Gesetzesverstöße. Nicht auf Geräten verwenden, die dir nicht gehören oder für die du keine Erlaubnis hast.

> **vivo X300 Pro — experimenteller Port (auf Hardware ungetestet):** Build `PD2502F_EX_A_17.1.18.2.W20` (Modell `V2514`, Kernel `6.12.58-android16-6-g09eda8c8505a-ab15950084-4k`) hat jetzt einen eigenen experimentellen Port (X300-Payloads + android16-6.12-LKMs). Er wurde nie auf einem echten Gerät ausgeführt; manuelles RUN EXPLOIT erfordert eine Warnbestätigung und Auto-Start bleibt deaktiviert. Er kann fehlschlagen, einen Kernel-Panic oder Bootloop verursachen — nur auf eigenen Geräten und auf eigenes Risiko verwenden.

> **vivo X500 Pro Max — experimenteller Port (auf Hardware ungetestet):** `V2610` / `PD2602F_EX_A_17.0.13.21.W20` (Kernel `6.18.21-android17-5-g9342cbc81749-ab16234377-4k`) hat einen eigenen experimentellen Port (X500-Payloads + android17-6.18-LKMs). Manuelles RUN EXPLOIT warnt, Auto-Start bleibt aus; er wurde nie auf einem echten Gerät ausgeführt — nur auf eigenen Geräten und auf eigenes Risiko verwenden.

---

# DirtyVivo

**DirtyVivo** ist ein experimentelles **Temporary-Root- + KernelSU**-Tool für das **vivo X200 Pro (V2413 / PD2405F)** mit OriginOS 7. Es nutzt **CVE-2026-99491**, um eine kurzlebige Root-Shell zu erhalten, neutralisiert vivos `hooks_defend`-Modul-Sperre und lädt ein **KernelSU-LKM** nach — entweder das offizielle KernelSU-v3.3.2-Modul oder KernelSU-Next v3.4.2, passend zum ausgewählten SU-Manager. Danach funktioniert `su` in normalen Apps und dein KernelSU-/KernelSU-Next-Manager kann ihnen Root erteilen.

Root ist **ephemer**: Ein Neustart versetzt das Telefon in einen sauberen, ungerooteten Zustand (der Bootloader bleibt gesperrt). DirtyVivo enthält außerdem ein Build-/Profil-Gate, eine SU-Manager-Auswahl, die `ksud` aus dem eigenen APK des gewählten Managers staged, Auto-Start nach dem Booten (sobald Shizuku/Shevery läuft), eine Fehlversuchs-Sperre, einen Modul-Deaktivieren-Notausgang, RO-Partitionsschutz, eine Schritt-Fortschrittsanzeige mit Benachrichtigungen, strenge `su`- + Manager-Treiber-fd-Prüfung und 7 UI-Sprachen.

> **Realitätscheck:** Trotz der DirtyFrag/DFRoot-Inspiration ist DirtyVivo heute **nicht Shizuku-frei**. CVE-2026-99491 benötigt `/dev/uhid` und rohes Tracefs, worauf eine nicht vertrauenswürdige App auf diesem Build nicht zugreifen kann, und der app-zugängliche Weg CVE-2026-43284 ist in diesem Kernel bereits gepatcht. Siehe [docs/NO-SHIZUKU.md](docs/NO-SHIZUKU.md).

<p align="center">
  <img src="docs/screenshots/main.png" width="200" alt="DirtyVivo Hauptbildschirm" />
  &nbsp;
  <img src="docs/screenshots/log.png" width="200" alt="DirtyVivo Protokoll" />
  &nbsp;
  <img src="docs/screenshots/light.png" width="200" alt="DirtyVivo helles Thema" />
</p>

---

- **UI & Werkzeuge** — Live-Timer, gelbe Wert-Hervorhebung, gruppierte Gerätekarte mit farbigen Icons, Logo in der Titelleiste, Aktiv-SU-Manager-Karte mit echtem App-Icon + LKM-Chip (Tippen öffnet den Manager), App-Icons in der Manager-Auswahl, Schnellaktionen bei Root, Protokollfilter + VOLL/SCHRITTE-Modus, Dark/Light-Themenwechsel und AMOLED-Schwarz, Diagnose teilen, GitHub-Update-Prüfung und Bereinigungs-/Deinstallationshilfe.
- **Preflight & externe Profile** — schreibgeschützte Bereitschaftsprüfungen (Profil/Modell/Build/Kernel/Page-Size/Shizuku/uhid/tracefs/SELinux/Symbole/Manager/Payloads) vor jedem Exploit; Menü → Bereitschaftsdiagnose; externe `profiles-v1.json`-Quelle mit SHA-256-geprüften Payloads und lokaler JSON-Profilimport. Siehe [docs/PROFILES.md](docs/PROFILES.md). Enthält außerdem Shizuku-Hinweisbanner/-dialoge mit Helper-App-Erkennung, lesbare Preflight-Fehlermeldungen, Scroll-Positions-Fixes und die automatische Rückkehr zu DirtyVivo nach einem manuellen Lauf. Das Überlaufmenü ist in Profile / Diagnose / Einstellungen gruppiert; Diagnose → Diagnose exportieren speichert einen JSON-Bericht (Gerät, Kernel, Profil, Payloads, Shizuku, SU-Manager, Preflight-Prüfungen, Log-Ende) in Download und öffnet den Teilen-Dialog. Die statische X300-Pro-Portanalyse steht in [docs/X300PRO-PORT.md](docs/X300PRO-PORT.md) (Profil bleibt blockiert).

## Funktionen

- **Ein-Tap-Exploit** — `▶ RUN EXPLOIT` führt die ganze Kette aus: SELinux Permissive → `vr.ko` deaktivieren → `hooks_defend.ko` finden und neutralisieren → `kernelsu*.ko` laden → `ksud late-load` ausführen → SU-Manager konfigurieren.
- **KernelSU + `su` für Apps** — erteilt Root für Apps im Tab **Superuser** des Managers; `allow_shell=1` ist aktiv, daher funktioniert `su` auch für Shell/Shizuku.
- **Profile + hartes Build-Gate** — verweigert die Ausführung, außer das Gerät ist ein vivo V2413 mit unterstütztem Firmware-Profil:
  - `PD2405F_EX_A_17.2.12.1.W30` — Kernel `6.6.127-android15-8-g9219fdbf541a-ab16467006-4k` (`new`) — **vom Autor auf einem echten Gerät getestet**
  - `PD2405F_EX_A_17.2.11.3.W20`, `17.2.11.3.W30`, `16.1.18.6.W30` — Kernel `6.6.127-android15-8-g94150e51ff28-ab16242081-4k` (`old`) — **nur aus vollständiger Firmware abgeleitet, NIEMALS vom Autor auf einem echten Gerät getestet**
  Auf anderen Builds wird nichts geschrieben. `hkdprobe` und `ksloader` wählen die passende Symboltabelle; der Loader patcht die Modul-Vermagic für den laufenden Kernel. (vivo X300 Pro V2514 auf PD2502F_EX_A_17.1.18.2.W20 hat einen separaten experimentellen, auf Hardware ungetesteten Port.)
- **SU-Manager-Auswahl + passendes LKM** — scannt installierte Apps mit `libksud.so`, lässt dich eine wählen, staged `ksud` aus deren eigenem APK und lädt das passende gebündelte LKM:
  - KernelSU Next (`com.rifsxd.ksunext`) → `kernelsu.ko` (KernelSU-Next v3.4.2, 227 nicht exportierte Symbole)
  - offizielles KernelSU (`me.weishu.kernelsu`) → `kernelsu_official.ko` (KernelSU v3.3.2, 242 nicht exportierte Symbole; der Manager wird automatisch vom Throne-Tracker des Kernels gekrönt)
  Beide wurden auf `17.2.12.1.W30` als voll funktionsfähig getestet; Magisk ist nicht kompatibel — Details in [docs/MANAGERS.md](docs/MANAGERS.md).
- **Reparatur bei Teilzustand** — wenn `kernelsu` in diesem Boot bereits geladen ist, aber `su`/Manager-Setup unvollständig ist, überspringt DirtyVivo den Exploit und repariert nur `ksud` + Manager.
- **Auto-Start mit Fehlversuchs-Sperre** — wartet nach dem Entsperren auf Shizuku (Shevery); nach 2 fehlgeschlagenen Auto-Starts deaktiviert es sich selbst statt zu schleifen.
- **„KernelSU-Module deaktivieren“** als Notausgang — markiert alle installierten `/data/adb/modules/*` vor dem `ksud`-Start als deaktiviert, falls ein Modul Root bricht.
- **RO-Partitionsschutz** — markiert `super`, `misc`, `steady` und `*_a`/`*_b`-Blockgeräte für den aktuellen Boot schreibgeschützt.
- **Schritt-Fortschritts-UI** — die Hero-Fortschrittsbox zeigt aktuellen Schritt, Prozent und einen determinierten Limetten-Fortschrittsbalken (0 → 100 %), mit Überblendung beim Weiterschalten und Ausblenden am Ende. Die Benachrichtigung zeigt denselben Schritt.
- **Strenge Verifikation** — DONE verlangt sowohl `su -c id` = uid 0 **als auch** einen echten `anon_inode:[ksu_driver]`-fd im Manager-Prozess. Ein grüner Status kann einen kaputten Manager nicht mehr verbergen.
- **7 Sprachen** — Englisch, Deutsch, Spanisch, vereinfachtes Chinesisch, Französisch, Portugiesisch und Russisch. Folgt standardmäßig der Systemsprache; jederzeit änderbar unter **⋮ → Sprache**.
- **Protokoll** — Monospace-Protokollansicht mit Kopieren, Speichern nach Download und Leeren.
- **Kein AndroidX** — reines Android-Framework (Java + XML), kleine APK (~4 MB).

## Voraussetzungen

| Punkt | Detail |
|---|---|
| Gerät | vivo X200 Pro (V2413 / PD2405F), OriginOS 7 |
| Firmware (getestet) | **PD2405F_EX_A_17.2.12.1.W30** — die einzige vom Autor auf echtem Gerät getestete Firmware |
| Firmware (ungestestet) | **17.2.11.3.W20 / W30**, **16.1.18.6.W30** — Profile nur aus vollständigen Firmware-Images, nie vom Autor auf Hardware getestet |
| Kernel | `6.6.127-android15-8-g9219fdbf541a-ab16467006-4k` (neu) oder `6.6.127-android15-8-g94150e51ff28-ab16242081-4k` (alt) |
| Shizuku | [Shevery](https://github.com/HmnDev-Tech/shevery) (Shizuku-Fork) installiert, kabelloses Debugging aktiv, Server läuft |
| SU-Manager | **KernelSU Next v3.4.x** (`com.rifsxd.ksunext`) oder **offizielles KernelSU v3.3.x** (`me.weishu.kernelsu`) — beide auf `17.2.12.1.W30` voll funktionsfähig getestet. Magisk wird nicht unterstützt. Siehe [docs/MANAGERS.md](docs/MANAGERS.md). |
| Android | 17 (API 37), minSdk 28 |

> ⚠️ **Nur diese Profile!** Exploit und `hooks_defend`-Neutralisierung nutzen Adressen und Symboltabellen für die oben genannten Kernel. Auf anderen Builds funktionieren sie nicht (und können einen Kernel-Panic verursachen). DirtyVivo erzwingt dies in der App und verweigert anderswo die Ausführung.

> ℹ️ **Shizuku wird weiterhin benötigt.** CVE-2026-99491 braucht `/dev/uhid` und rohes Tracefs, worauf eine nicht vertrauenswürdige App auf diesem Build nicht zugreifen kann; der Shizuku-freie DirtyFrag-Weg (CVE-2026-43284) ist in diesem Kernel bereits gepatcht. Details: [docs/NO-SHIZUKU.md](docs/NO-SHIZUKU.md).

## Installation

1. Installiere **Shevery** und entweder **offizielles KernelSU v3.3.x** (`me.weishu.kernelsu`) oder **KernelSU Next v3.4.x** (`com.rifsxd.ksunext`).
2. Installiere die DirtyVivo-APK — **[neueste APK aus Releases herunterladen](https://github.com/SuTeCH007/DirtyVivo/releases/latest)** (oder unten bauen).
3. Aktiviere **kabelloses Debugging** in Shevery und starte den Server.

## Verwendung

1. Öffne **DirtyVivo**.
2. Tippe bei Bedarf auf die Status-Pille / `RUN EXPLOIT` und erlaube die **Shizuku-Berechtigung**.
3. Drücke **▶ RUN EXPLOIT** (oder warte, wenn **Auto-Start beim Booten** aktiv ist und Shevery bereits läuft).
4. Beobachte Benachrichtigung / Protokoll — die Schritte:
   - `1/8` SELinux → Permissive + `initialized` wiederherstellen
   - `1b` `panic_on_oops → 0` (Sicherheit)
   - `2/8` `vr.ko`-sys_exit-Probe deaktivieren
   - `3/8` `hooks_defend`-Hooks finden (Kprobe-Lesen; erwartet 11 Ziele)
   - `4/8` Hooks + Notifier neutralisieren
   - `5/8` `kernelsu*.ko` laden
   - `6/8` wieder Permissive (für `ksud`)
   - `7/8` RO-Schutz, optional Module deaktivieren, `ksud late-load`
   - `8/8` SU-Manager konfigurieren + prüfen, dass er den `ksu_driver`-fd erhalten hat
   - `verification` `su: OK ; manager fd: OK` → **FERTIG**
5. Öffne deinen SU-Manager (**KernelSU** oder **KernelSU Next**) → **Superuser** → erlaube Root für die Apps, die es brauchen (z. B. Root Checker Basic).
6. Test: `su -c id` → `uid=0(root)`, Kontext `u:r:ksu:s0`.

> **Hinweis:** Vor dem Exploit zeigt dein SU-Manager **„Not installed“** — das ist normal; das passende `kernelsu*.ko`-Modul wird erst in Schritt 5/8 geladen.

### Auto-Start beim Booten

- Aktiviere den Schalter **Auto-Start beim Booten**.
- Nach einem Neustart: **Telefon entsperren** (Apps können im gesperrten Zustand nicht starten), dann **Shevery** und den Wireless-Debugging-Server starten.
- DirtyVivo (Foreground-Service) wartet auf Shizuku und führt alle Schritte selbst aus; die Benachrichtigung zeigt den Fortschritt.
- Wenn etwas fehlschlägt, startet das Telefon **nicht** neu (`panic_on_oops=0`) — die App versucht es einmal erneut, oder drücke RUN EXPLOIT und prüfe das Protokoll.
- **Fehlversuchs-Sperre:** Zwei fehlgeschlagene Auto-Starts deaktivieren Auto-Start automatisch und zeigen eine Benachrichtigung, damit ein schlechter Zustand keine Bootschleife verursacht. Nach Prüfung des Protokolls manuell wieder einschalten.

### Sprache

- Standardmäßig folgt die App deiner Systemsprache (wenn unterstützt, sonst Englisch).
- Ändern: **⋮ → Sprache** → eine der 7 Sprachen wählen → **OK**. Die Wahl gilt nur für die App.

## Fehlerbehebung

| Problem | Lösung |
|---|---|
| SU-Manager zeigt „Not installed“ vor dem Exploit | Normal — das Kernelmodul wird in Schritt 5/8 geladen. |
| `NO SHIZUKU` / Shizuku läuft nicht | Shevery starten → Kabelloses Debugging → Server. |
| `PERMISSION` | Auf die Status-Pille oder RUN EXPLOIT tippen und Shizuku-Berechtigung erlauben. |
| Die App arbeitet lange (2–4 Min.) | Exploit-Schreibvorgänge sind unzuverlässig — die App prüft und wiederholt sie; laufen lassen. |
| System kaputt (`Found 0 services`, normaler Neustart geht nicht) | **Power + Lautstärke runter** ~10–15 s halten (Hardware-Neustart). |
| `su` funktioniert nur für Shell | In KernelSU / KernelSU Next → Superuser die jeweilige App erlauben. |
| Root nach Neustart weg | Temporary Root — Exploit erneut ausführen (oder Auto-Start aktivieren). |
| Älteres Firmware-Profil | **Vom Autor nicht auf Hardware getestet.** Profile für `17.2.11.3.W20/W30` und `16.1.18.6.W30` nur aus Firmware `boot.img` + kallsyms abgeleitet (App erkennt `old` automatisch und nutzt eigene `hkdprobe`/`ksloader`-Tabellen und Vermagic). Flashen auf eigene Gefahr; wenn `hooks_defend` abweicht, bricht die App vor dem Schreiben bei `targets: 11` ab. |
| Nicht unterstützter Build | DirtyVivo verweigert die Ausführung auf anderen Builds/Kerneln. Unterstützt: `17.2.12.1.W30` (neuer Kernel), `17.2.11.3.W20/W30`, `16.1.18.6.W30` (alter Kernel). |
| `hooks_defend`-Zielanzahl nicht 11 | Falscher Kernel oder geänderter Vendor-Hook. Der Lauf bricht vor jedem Schreiben ab. |
| Manager zeigt „Not installed“ nach dem Lauf | Protokoll auf `manager fd: NO` prüfen; CHANGE SU MANAGER probieren und den installierten Manager auswählen. |

## So funktioniert es (kurz)

1. **CVE-2026-99491** — UHID-Fake-Wacom-Touch+Pad → `input_dev`-UAF → skb-Spray → Schreib-Primitive (8 Nullbytes oder ein festes Wort an eine beliebige Kernel-Adresse).
2. **SELinux** — `selinux_state.enforcing` nullen (+ `initialized=0x05` mit festem Wort bei `selinux_state+1` wiederherstellen).
3. **`vr.ko`** — `__tracepoint_sys_exit.funcs` nullen (deaktiviert den sys_exit-Killer für uid 0).
4. **`hooks_defend.ko`** — kprobe-basiertes Kernel-Lesen über tracefs (`@address`-Fetcharg) findet Kprobes/Notifier; `pre_handler`-Felder, `module_notify_list.head`, `panic_on_oops` nullen.
5. **KernelSU-LKM** — `kernelsu.ko` (KernelSU-Next v3.4.2, 227 nicht exportierte Symbole) für KernelSU Next oder `kernelsu_official.ko` (offizielles KernelSU v3.3.2, 242 Symbole) für offizielles KernelSU. Ein eigener Loader löst die Symbole über profil-spezifische statische Tabellen + KASLR-Slide, patcht die Vermagic im Speicher und ruft `init_module` auf.
6. **`ksud late-load`** — installiert `/data/adb/ksud`, Sepolicy, Feature-Initialisierung.
7. **Manager** — bei KernelSU Next setzt der Supercall `CHANGE_MANAGER_UID` die Manager-UID (`com.rifsxd.ksunext`). Offizielles KernelSU krönt seinen eingebauten Manager (`me.weishu.kernelsu`) automatisch über seinen Kernel-Throne-Tracker, daher wird `setmgr` übersprungen. In beiden Fällen erhält der Manager danach den Treiber-fd und verwaltet die Allowlist.

Mehr in [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## Build

Voraussetzungen: JDK 17, Android SDK (compileSdk 36), Android NDK r28, Python 3.

```bash
# 1) Abhängigkeiten (kernelsu.ko aus KernelSU-Next v3.4.2 + kernelsu_official.ko aus KernelSU v3.3.2 + Vermagic-Patch;
#    ksud wird zur Laufzeit aus der libksud.so des gewählten Managers gestaged;
#    ksloader patcht die Vermagic im Speicher für das laufende Profil)
python3 tools/fetch-deps.py

# 2) native Binärdateien nach app/src/main/assets (vivo_exp, ksloader, hkdprobe, setmgr, trig, roprotect)
ANDROID_NDK_HOME="$HOME/Library/Android/sdk/ndk/28.2.13676358" bash tools/build.sh

# 3) APK
JAVA_HOME=/path/to/jdk17 ./gradlew :app:assembleDebug
# → app/build/outputs/apk/debug/app-debug.apk
```

## Credits

- **gsmchen** — [CVE-2026-99491-SAMSUNG-S25-POC](https://github.com/gsmchen/CVE-2026-99491-SAMSUNG-S25-POC), der in `vivo_exp.c` angepasste Exploit.
- **ShiYue207** — [vivo-gate-research](https://github.com/ShiYue207/vivo-gate-research) (Analyse von `hooks_defend.ko` / `bsp_security`).
- **kailashrs** — [pd2454-kernelsu-runner](https://github.com/kailashrs/pd2454-kernelsu-runner) (Inspiration für `hooks_defend`-Neutralisierung und KernelSU-Late-Load).
- **KernelSU-Next** — LKM `kernelsu.ko`, `libksud.so` aus dem Manager-APK, Manager (GPL-2.0).
- **KernelSU (offiziell)** — LKM `kernelsu_official.ko`, `libksud.so` aus dem Manager-APK, Manager (GPL-2.0).
- **Shizuku / Shevery** — Shell-(uid 2000)-Zugriff.
- **Dirty Frag / DFRoot / 1Root-S26** — Inspiration für UI, Manager-Auswahl, Modul-Deaktivieren-Notausgang, RO-Partitionsschutz, Fehlversuchs-Sperre und Profil-Gate. Siehe [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

## Lizenz

GPL-2.0-only — siehe [LICENSE](LICENSE).

## Haftungsausschluss

Dieses Projekt dient Bildungs- und Forschungszwecken auf **deinem eigenen Gerät**. Temporary Root ist ephemer (nach Neustart weg) und kann Systeminstabilität oder Datenverlust verursachen. Der Autor haftet nicht für Schäden oder Garantie-/Gesetzesverstöße. Nicht auf Geräten verwenden, die dir nicht gehören.
