[English](README.md) | [Deutsch](README.de.md) | [Español](README.es.md) | [中文 (简体)](README.zh-CN.md) | **Français** | [Português](README.pt.md) | [Русский](README.ru.md)

## ⬇️ [Télécharger DirtyVivo — dernière version](https://github.com/SuTeCH007/DirtyVivo/releases/latest)

> [!WARNING]
> **La prise en charge de X300 Pro et X500 Pro Max est expérimentale et n'a PAS été testée sur un appareil réel par l'auteur.**
> Seul le **vivo X200 Pro (V2413)** sous firmware `PD2405F_EX_A_17.2.12.1.W30` est testé sur matériel. Les ports X300 Pro (`V2514`, `PD2502F_EX_A_17.1.18.2.W20`) et X500 Pro Max (`V2610`, `PD2602F_EX_A_17.0.13.21.W20`) ont été construits uniquement à partir de l'analyse du firmware, exigent une confirmation manuelle, gardent l'auto-exécution désactivée et peuvent échouer, provoquer un kernel panic ou un bootloop. À utiliser uniquement sur votre propre appareil et à vos risques.

**v1.3.2 :** les ports expérimentaux X300 Pro et X500 Pro Max utilisent désormais la fuite KASLR ToolSerial OOB (CVE-2026-98499) et désactivent les tracepoints `sys_enter` / `sys_exit` / `module_load` de vr.ko. Toujours non testés sur matériel réel.

# DISCLAIMER

> **Testé uniquement sur le firmware `PD2405F_EX_A_17.2.12.1.W30`.**
>
> L'auteur du projet a **testé DirtyVivo uniquement sur le firmware `PD2405F_EX_A_17.2.12.1.W30`** (vivo X200 Pro / V2413, noyau `6.6.127-android15-8-g9219fdbf541a-ab16467006-4k`).
>
> La prise en charge des firmwares plus anciens — **`PD2405F_EX_A_17.2.11.3.W20`**, **`PD2405F_EX_A_17.2.11.3.W30`** et **`PD2405F_EX_A_16.1.18.6.W30`** (noyau `6.6.127-android15-8-g94150e51ff28-ab16242081-4k`) — a été dérivée **uniquement d'images firmware complètes** (`boot.img`, noyau extrait, kallsyms). **Ces profils plus anciens n'ont jamais été testés sur un appareil réel par l'auteur.** Ils sont fournis tels quels, sans garantie de fonctionnement ; leur exécution peut échouer, rendre le système instable ou provoquer un kernel panic / une perte de données.
>
> Cet outil expérimental de root temporaire est destiné à **votre propre appareil**, ce n'est ni un déverrouillage permanent ni un produit supporté. Utilisation à vos risques. L'auteur décline toute responsabilité en cas de dommage, perte de données, violation de garantie ou de loi. Ne l'utilisez pas sur des appareils qui ne vous appartiennent pas ou sans autorisation.

> **vivo X300 Pro — port expérimental (non testé sur matériel) :** le build `PD2502F_EX_A_17.1.18.2.W20` (modèle `V2514`, noyau `6.12.58-android16-6-g09eda8c8505a-ab15950084-4k`) dispose maintenant d'un port expérimental dédié (payloads X300 + LKM android16-6.12). Il n'a jamais été exécuté sur un appareil réel ; RUN EXPLOIT manuel exige de confirmer un avertissement et l'auto-exécution reste désactivée. Il peut échouer, provoquer un kernel panic ou un bootloop — à utiliser uniquement sur votre propre appareil et à vos risques.

> **vivo X500 Pro Max — port expérimental (non testé sur matériel) :** `V2610` / `PD2602F_EX_A_17.0.13.21.W20` (noyau `6.18.21-android17-5-g9342cbc81749-ab16234377-4k`) dispose d'un port expérimental dédié (payloads X500 + LKM android17-6.18). RUN EXPLOIT manuel avertit et l'auto-exécution reste désactivée ; il n'a jamais été exécuté sur un appareil réel — à utiliser uniquement sur votre propre appareil et à vos risques.

---

# DirtyVivo

**DirtyVivo** est un utilitaire expérimental de **root temporaire + KernelSU** pour le **vivo X200 Pro (V2413 / PD2405F)** sous OriginOS 7. Il utilise **CVE-2026-99491** pour obtenir un shell root temporaire, neutralise la barrière du module `hooks_defend` de vivo et charge un **LKM KernelSU** — soit le module officiel KernelSU v3.3.2, soit KernelSU-Next v3.4.2, selon le gestionnaire SU choisi. Ensuite, `su` fonctionne dans les applications normales et votre gestionnaire KernelSU / KernelSU Next peut leur accorder le root.

Le root est **éphémère** : un redémarrage remet le téléphone dans un état propre sans root (le bootloader reste verrouillé). DirtyVivo comprend aussi une porte de build/profil, un sélecteur de gestionnaire SU qui stage `ksud` depuis l'APK du gestionnaire choisi, l'auto-exécution au démarrage (une fois Shizuku/Shevery lancé), un verrouillage après échecs répétés, un interrupteur d'urgence pour désactiver les modules, une protection RO des partitions, une UI de progression par étapes avec notifications, une vérification stricte `su` + fd du pilote du gestionnaire, et 7 langues d'interface.

> **Réalité :** malgré l'inspiration DirtyFrag/DFRoot, DirtyVivo **n'est pas sans Shizuku** aujourd'hui. CVE-2026-99491 exige `/dev/uhid` et tracefs brut, inaccessibles à une application non fiable sur ce build, et le chemin accessible aux applications CVE-2026-43284 est déjà corrigé dans ce noyau. Voir [docs/NO-SHIZUKU.md](docs/NO-SHIZUKU.md).

<p align="center">
  <img src="docs/screenshots/main.png" width="200" alt="Écran principal DirtyVivo" />
  &nbsp;
  <img src="docs/screenshots/log.png" width="200" alt="Journal DirtyVivo" />
  &nbsp;
  <img src="docs/screenshots/light.png" width="200" alt="Thème clair DirtyVivo" />
</p>

---

- **UI et outils** — chronomètre en direct, valeurs en jaune, carte appareil groupée avec icônes colorées, logo dans la barre de titre, carte du gestionnaire SU actif avec la vraie icône de l'app + puce LKM (toucher ouvre le gestionnaire), icônes d'apps dans le sélecteur de gestionnaire, actions rapides avec root, filtre de journal + mode COMPLET/ÉTAPES, thème sombre/clair et noir AMOLED, partage de diagnostic, vérification des mises à jour GitHub et guide de nettoyage/désinstallation.
- **Preflight et profils externes** — contrôles en lecture seule (profil/modèle/build/noyau/taille de page/Shizuku/uhid/tracefs/SELinux/symboles/gestionnaire/payloads) avant chaque exploit ; menu → Diagnostic de disponibilité ; flux externe `profiles-v1.json` avec payloads vérifiés par SHA-256 et import local de profils JSON. Voir [docs/PROFILES.md](docs/PROFILES.md). Comprend aussi la bannière/les dialogues d\'exigence Shizuku avec détection de l\'app d\'aide, des résumés d\'échec preflight lisibles, des correctifs de position de défilement et le retour automatique à DirtyVivo après un lancement manuel. Le menu est regroupé en Profils / Diagnostic / Paramètres ; Diagnostic → Exporter le diagnostic enregistre un rapport JSON (appareil, noyau, profil, payloads, Shizuku, gestionnaire SU, preflight, fin du journal) dans Download et ouvre le partage. L'analyse statique du port X300 Pro est dans [docs/X300PRO-PORT.md](docs/X300PRO-PORT.md) (le profil reste bloqué).

## Fonctionnalités

- **Exploit en un tap** — `▶ RUN EXPLOIT` exécute toute la chaîne : SELinux Permissive → désactiver `vr.ko` → trouver et neutraliser `hooks_defend.ko` → charger `kernelsu*.ko` → exécuter `ksud late-load` → configurer le gestionnaire SU.
- **KernelSU + `su` pour les applications** — accorde le root aux applications dans l'onglet **Superuser** du gestionnaire ; `allow_shell=1` est activé, donc `su` fonctionne aussi pour shell/Shizuku.
- **Profils + porte de build stricte** — refuse de s'exécuter sauf si l'appareil est un vivo V2413 sur un profil firmware pris en charge :
  - `PD2405F_EX_A_17.2.12.1.W30` — noyau `6.6.127-android15-8-g9219fdbf541a-ab16467006-4k` (`new`) — **testé sur un appareil réel par l'auteur**
  - `PD2405F_EX_A_17.2.11.3.W20`, `17.2.11.3.W30`, `16.1.18.6.W30` — noyau `6.6.127-android15-8-g94150e51ff28-ab16242081-4k` (`old`) — **dérivé uniquement du firmware complet, JAMAIS testé sur un appareil réel par l'auteur**
  Rien n'est écrit sur un autre build. `hkdprobe` et `ksloader` sélectionnent la table de symboles correspondante ; le loader patche le vermagic du module pour le noyau en cours. (le vivo X300 Pro V2514 sous PD2502F_EX_A_17.1.18.2.W20 dispose d'un port expérimental séparé, non testé sur matériel.)
- **Sélecteur de gestionnaire SU + LKM associé** — scanne les applications installées contenant `libksud.so`, permet d'en choisir une, stage `ksud` depuis son propre APK et charge le LKM embarqué correspondant :
  - KernelSU Next (`com.rifsxd.ksunext`) → `kernelsu.ko` (KernelSU-Next v3.4.2, 227 symboles non exportés)
  - KernelSU officiel (`me.weishu.kernelsu`) → `kernelsu_official.ko` (KernelSU v3.3.2, 242 symboles non exportés ; le gestionnaire est couronné automatiquement par le throne tracker du noyau)
  Les deux sont testés comme pleinement fonctionnels sur `17.2.12.1.W30` ; Magisk n'est pas compatible — détails dans [docs/MANAGERS.md](docs/MANAGERS.md).
- **Réparation d'état partiel** — si `kernelsu` est déjà chargé dans ce boot mais que `su`/la configuration du gestionnaire est incomplète, DirtyVivo saute l'exploit et répare seulement `ksud` + le gestionnaire.
- **Auto-exécution au démarrage avec verrouillage** — après déverrouillage, attend Shizuku (Shevery) ; après 2 auto-exécutions échouées, se désactive au lieu de boucler.
- **Interrupteur « Désactiver les modules KernelSU »** — marque tous les `/data/adb/modules/*` installés comme désactivés avant le démarrage de `ksud`, au cas où un module casserait le root.
- **Protection RO des partitions** — marque `super`, `misc`, `steady` et les périphériques bloc `*_a`/`*_b` en lecture seule pour le boot en cours.
- **UI de progression** — l'encart affiche l'étape courante, le pourcentage et une barre de progression lime déterminée (0 → 100 %), avec fondu enchaîné à chaque étape et disparition à la fin. La notification affiche la même étape.
- **Vérification stricte** — DONE exige à la fois `su -c id` = uid 0 **et** un fd `anon_inode:[ksu_driver]` détenu par le processus du gestionnaire. Un statut vert ne peut plus masquer un gestionnaire cassé.
- **7 langues** — anglais, allemand, espagnol, chinois simplifié, français, portugais et russe. Suit la langue système par défaut ; modifiable à tout moment dans **⋮ → Langue**.
- **Journal** — vue monospace avec copie, sauvegarde dans Download et effacement.
- **Sans AndroidX** — framework Android pur (Java + XML), APK légère (~4 Mo).

## Prérequis

| Élément | Détail |
|---|---|
| Appareil | vivo X200 Pro (V2413 / PD2405F), OriginOS 7 |
| Firmware (testé) | **PD2405F_EX_A_17.2.12.1.W30** — le seul firmware testé sur un appareil réel par l'auteur |
| Firmware (non testé) | **17.2.11.3.W20 / W30**, **16.1.18.6.W30** — profils dérivés d'images firmware complètes, jamais testés sur matériel par l'auteur |
| Noyau | `6.6.127-android15-8-g9219fdbf541a-ab16467006-4k` (nouveau) ou `6.6.127-android15-8-g94150e51ff28-ab16242081-4k` (ancien) |
| Shizuku | [Shevery](https://github.com/HmnDev-Tech/shevery) (fork de Shizuku) installé, débogage sans fil activé, serveur lancé |
| Gestionnaire SU | **KernelSU Next v3.4.x** (`com.rifsxd.ksunext`) ou **KernelSU officiel v3.3.x** (`me.weishu.kernelsu`) — les deux testés comme pleinement fonctionnels sur `17.2.12.1.W30`. Magisk n'est pas pris en charge. Voir [docs/MANAGERS.md](docs/MANAGERS.md). |
| Android | 17 (API 37), minSdk 28 |

> ⚠️ **Ces profils uniquement !** L'exploit et la neutralisation de `hooks_defend` utilisent des adresses et une table de symboles propres aux noyaux ci-dessus. Ils ne fonctionneront pas sur un autre build (et peuvent provoquer un kernel panic). DirtyVivo l'impose dans l'application et refuse de s'exécuter ailleurs.

> ℹ️ **Shizuku reste requis.** CVE-2026-99491 nécessite `/dev/uhid` et tracefs brut, inaccessibles à une application non fiable sur ce build ; le chemin DirtyFrag sans Shizuku (CVE-2026-43284) est déjà corrigé dans ce noyau. Détails : [docs/NO-SHIZUKU.md](docs/NO-SHIZUKU.md).

## Installation

1. Installez **Shevery** et soit **KernelSU officiel v3.3.x** (`me.weishu.kernelsu`), soit **KernelSU Next v3.4.x** (`com.rifsxd.ksunext`).
2. Installez l'APK DirtyVivo — **[télécharger la dernière APK depuis Releases](https://github.com/SuTeCH007/DirtyVivo/releases/latest)** (ou la compiler ci-dessous).
3. Activez le **débogage sans fil** dans Shevery et lancez le serveur.

## Utilisation

1. Ouvrez **DirtyVivo**.
2. Si besoin, touchez la pilule de statut / `RUN EXPLOIT` et accordez la **permission Shizuku**.
3. Appuyez sur **▶ RUN EXPLOIT** (ou attendez si **Auto-exécution au démarrage** est activée et Shevery tourne déjà).
4. Suivez la notification / le journal — les étapes :
   - `1/8` SELinux → Permissive + restaurer `initialized`
   - `1b` `panic_on_oops → 0` (sécurité)
   - `2/8` désactiver la sonde sys_exit de `vr.ko`
   - `3/8` trouver les hooks `hooks_defend` (lecture kprobe ; attend 11 cibles)
   - `4/8` neutraliser hooks + notificateur
   - `5/8` charger `kernelsu*.ko`
   - `6/8` Permissive à nouveau (pour `ksud`)
   - `7/8` protection RO, désactivation optionnelle des modules, `ksud late-load`
   - `8/8` configurer le gestionnaire SU + vérifier qu'il a reçu le fd `ksu_driver`
   - `verification` `su: OK ; manager fd: OK` → **TERMINÉ**
5. Ouvrez votre gestionnaire SU (**KernelSU** ou **KernelSU Next**) → **Superuser** → autorisez le root pour les applications qui en ont besoin (ex. Root Checker Basic).
6. Test : `su -c id` → `uid=0(root)`, contexte `u:r:ksu:s0`.

> **Note :** avant l'exploit, votre gestionnaire SU affiche **« Not installed »** — c'est normal ; le module `kernelsu*.ko` correspondant n'est chargé qu'à l'étape 5/8.

### Auto-exécution au démarrage

- Activez l'interrupteur **Auto-exécution au démarrage**.
- Après un redémarrage : **déverrouillez le téléphone** (les applications ne démarrent pas verrouillé), puis lancez **Shevery** et le serveur de débogage sans fil.
- DirtyVivo (service de premier plan) attend Shizuku puis exécute toutes les étapes tout seul ; la notification affiche la progression.
- En cas d'échec, le téléphone **ne redémarre pas** (`panic_on_oops=0`) — l'application réessaie une fois, ou appuyez sur RUN EXPLOIT et consultez le journal.
- **Verrouillage après échecs :** deux auto-exécutions échouées désactivent Auto-exécution automatiquement et affichent une notification, pour qu'un mauvais état ne provoque pas de boucle. Réactivez-la manuellement après avoir vérifié le journal.

### Langue

- Par défaut, l'application suit la langue du système (si prise en charge, sinon anglais).
- Pour changer : **⋮ → Langue** → choisissez l'une des 7 langues → **OK**. Le choix est enregistré uniquement pour l'application.

## Dépannage

| Problème | Solution |
|---|---|
| Le gestionnaire SU affiche « Not installed » avant l'exploit | Normal — le module noyau est chargé à l'étape 5/8. |
| `NO SHIZUKU` / Shizuku ne tourne pas | Lancez Shevery → Débogage sans fil → serveur. |
| `PERMISSION` | Touchez la pilule de statut ou RUN EXPLOIT et accordez la permission Shizuku. |
| L'application travaille longtemps (2–4 min) | Les écritures de l'exploit sont irrégulières — l'application vérifie et réessaie ; laissez tourner. |
| Système cassé (`Found 0 services`, redémarrage normal impossible) | Maintenez **Power + Volume bas** ~10–15 s (redémarrage matériel). |
| `su` ne fonctionne que pour le shell | Dans KernelSU / KernelSU Next → Superuser, autorisez l'application concernée. |
| Root disparu après redémarrage | Root temporaire — relancez l'exploit (ou activez Auto-exécution). |
| Profil firmware ancien | **Non testé sur matériel par l'auteur.** Les profils `17.2.11.3.W20/W30` et `16.1.18.6.W30` sont dérivés uniquement de `boot.img` + kallsyms (l'application détecte `old` et utilise ses propres tables `hkdprobe`/`ksloader` et vermagic). Flasher à vos risques ; si `hooks_defend` diffère, l'application s'arrête sur `targets: 11` avant d'écrire. |
| Build non pris en charge | DirtyVivo refuse de s'exécuter sur d'autres builds/noyaux. Pris en charge : `17.2.12.1.W30` (nouveau noyau), `17.2.11.3.W20/W30`, `16.1.18.6.W30` (ancien noyau). |
| Nombre de cibles `hooks_defend` différent de 11 | Mauvais noyau ou hook constructeur modifié. L'exécution s'arrête avant toute écriture. |
| Le gestionnaire affiche « Not installed » après l'exécution | Cherchez `manager fd: NO` dans le journal ; essayez CHANGE SU MANAGER et sélectionnez le gestionnaire installé. |

## Fonctionnement (version courte)

1. **CVE-2026-99491** — faux UHID Wacom touch+pad → UAF `input_dev` → spray skb → primitive d'écriture (8 octets zéro ou un mot fixe à une adresse noyau arbitraire).
2. **SELinux** — mettre à zéro `selinux_state.enforcing` (+ restaurer `initialized=0x05` avec un mot fixe à `selinux_state+1`).
3. **`vr.ko`** — mettre à zéro `__tracepoint_sys_exit.funcs` (désactive le tueur sys_exit pour uid 0).
4. **`hooks_defend.ko`** — lecture noyau via kprobe/tracefs (`@address`) trouve ses kprobes/notificateur ; mettre à zéro les `pre_handler`, `module_notify_list.head`, `panic_on_oops`.
5. **LKM KernelSU** — `kernelsu.ko` (KernelSU-Next v3.4.2, 227 symboles non exportés) pour KernelSU Next, ou `kernelsu_official.ko` (KernelSU officiel v3.3.2, 242 symboles) pour KernelSU officiel. Un loader maison résout les symboles via des tables statiques par profil + slide KASLR, patche le vermagic en mémoire et appelle `init_module`.
6. **`ksud late-load`** — installe `/data/adb/ksud`, la sepolicy et l'initialisation des features.
7. **Gestionnaire** — pour KernelSU Next, le supercall `CHANGE_MANAGER_UID` fixe l'UID du gestionnaire (`com.rifsxd.ksunext`). KernelSU officiel couronne automatiquement son gestionnaire intégré (`me.weishu.kernelsu`) via son throne tracker noyau, donc `setmgr` est sauté. Dans les deux cas, le gestionnaire reçoit ensuite le fd du pilote et gère la liste autorisée.

Plus dans [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## Build

Prérequis : JDK 17, Android SDK (compileSdk 36), Android NDK r28, Python 3.

```bash
# 1) dépendances (kernelsu.ko de KernelSU-Next v3.4.2 + kernelsu_official.ko de KernelSU v3.3.2 + patch vermagic ;
#    ksud est stagé à l'exécution depuis le libksud.so du gestionnaire choisi ;
#    ksloader patche le vermagic en mémoire pour le profil en cours)
python3 tools/fetch-deps.py

# 2) binaires natifs dans app/src/main/assets (vivo_exp, ksloader, hkdprobe, setmgr, trig, roprotect)
ANDROID_NDK_HOME="$HOME/Library/Android/sdk/ndk/28.2.13676358" bash tools/build.sh

# 3) APK
JAVA_HOME=/path/to/jdk17 ./gradlew :app:assembleDebug
# → app/build/outputs/apk/debug/app-debug.apk
```

## Crédits

- **gsmchen** — [CVE-2026-99491-SAMSUNG-S25-POC](https://github.com/gsmchen/CVE-2026-99491-SAMSUNG-S25-POC), exploit adapté dans `vivo_exp.c`.
- **ShiYue207** — [vivo-gate-research](https://github.com/ShiYue207/vivo-gate-research) (analyse de `hooks_defend.ko` / `bsp_security`).
- **kailashrs** — [pd2454-kernelsu-runner](https://github.com/kailashrs/pd2454-kernelsu-runner) (inspiration pour neutraliser `hooks_defend` et le late-load KernelSU).
- **KernelSU-Next** — LKM `kernelsu.ko`, `libksud.so` de l'APK gestionnaire, Manager (GPL-2.0).
- **KernelSU (officiel)** — LKM `kernelsu_official.ko`, `libksud.so` de l'APK gestionnaire, Manager (GPL-2.0).
- **Shizuku / Shevery** — accès shell (uid 2000).
- **Dirty Frag / DFRoot / 1Root-S26** — inspiration UI, sélecteur de gestionnaire, désactivation des modules, protection RO, verrouillage après échecs et porte de profils. Voir [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

## Licence

GPL-2.0-only — voir [LICENSE](LICENSE).

## Avertissement

Ce projet est destiné à des fins éducatives et de recherche sur **votre propre appareil**. Le root temporaire est éphémère (disparaît au redémarrage) et peut causer une instabilité système ou une perte de données. L'auteur décline toute responsabilité en cas de dommage ou de violation de garantie ou de loi. Ne l'utilisez pas sur des appareils qui ne vous appartiennent pas.
