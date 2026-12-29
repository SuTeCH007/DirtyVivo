[English](README.md) | [Deutsch](README.de.md) | **Español** | [中文 (简体)](README.zh-CN.md) | [Français](README.fr.md) | [Português](README.pt.md) | [Русский](README.ru.md)

## ⬇️ [Descargar DirtyVivo — última versión](https://github.com/SuTeCH007/DirtyVivo/releases/latest)

> [!WARNING]
> **El soporte para X300 Pro y X500 Pro Max es experimental y NO ha sido probado en un dispositivo real por el autor.**
> Solo **vivo X200 Pro (V2413)** con firmware `PD2405F_EX_A_17.2.12.1.W30` está probado en hardware. Los ports de X300 Pro (`V2514`, `PD2502F_EX_A_17.1.18.2.W20`) y X500 Pro Max (`V2610`, `PD2602F_EX_A_17.0.13.21.W20`) se crearon solo a partir del análisis de firmware, requieren confirmación manual, mantienen el auto-inicio desactivado y pueden fallar, provocar kernel panic o bootloop. Úsalos solo en tu propio dispositivo y bajo tu responsabilidad.

**v1.3.2:** los ports experimentales de X300 Pro y X500 Pro Max ahora usan la fuga KASLR ToolSerial OOB (CVE-2026-98499) y desactivan los tracepoints `sys_enter` / `sys_exit` / `module_load` de vr.ko. Siguen sin probar en hardware real.

# DISCLAIMER

> **Probado solo en el firmware `PD2405F_EX_A_17.2.12.1.W30`.**
>
> El autor del proyecto ha **probado DirtyVivo solo en el firmware `PD2405F_EX_A_17.2.12.1.W30`** (vivo X200 Pro / V2413, kernel `6.6.127-android15-8-g9219fdbf541a-ab16467006-4k`).
>
> La compatibilidad con firmwares más antiguos — **`PD2405F_EX_A_17.2.11.3.W20`**, **`PD2405F_EX_A_17.2.11.3.W30`** y **`PD2405F_EX_A_16.1.18.6.W30`** (kernel `6.6.127-android15-8-g94150e51ff28-ab16242081-4k`) — se derivó **solo a partir de imágenes completas de firmware** (`boot.img`, kernel extraído, kallsyms). **El autor nunca ha probado estos perfiles antiguos en un dispositivo real.** Se ofrecen tal cual, sin garantía de que funcionen; ejecutarlos puede fallar, dejar el sistema inestable o causar un kernel panic / pérdida de datos.
>
> Esta es una herramienta experimental de root temporal para **tu propio dispositivo**, no un desbloqueo permanente ni un producto soportado. Úsala bajo tu propio riesgo. El autor no se responsabiliza de daños, pérdida de datos, garantías ni infracciones legales. No la uses en dispositivos que no sean tuyos o sin permiso.

> **vivo X300 Pro — port experimental (sin probar en hardware):** la compilación `PD2502F_EX_A_17.1.18.2.W20` (modelo `V2514`, kernel `6.12.58-android16-6-g09eda8c8505a-ab15950084-4k`) ya tiene un port experimental dedicado (payloads X300 + LKM android16-6.12). Nunca se ha ejecutado en un dispositivo real; RUN EXPLOIT manual requiere confirmar una advertencia y el auto-inicio sigue desactivado. Puede fallar, provocar kernel panic o bootloop — úsalo solo en tu propio dispositivo y bajo tu responsabilidad.

> **vivo X500 Pro Max — port experimental (sin probar en hardware):** `V2610` / `PD2602F_EX_A_17.0.13.21.W20` (kernel `6.18.21-android17-5-g9342cbc81749-ab16234377-4k`) tiene un port experimental dedicado (payloads X500 + LKM android17-6.18). RUN EXPLOIT manual avisa y el auto-inicio sigue desactivado; nunca se ha ejecutado en un dispositivo real — úsalo solo en tu propio dispositivo y bajo tu responsabilidad.

---

# DirtyVivo

**DirtyVivo** es una utilidad experimental de **root temporal + KernelSU** para el **vivo X200 Pro (V2413 / PD2405F)** con OriginOS 7. Usa **CVE-2026-99491** para obtener una shell root temporal, neutraliza la puerta del módulo `hooks_defend` de vivo y carga un **LKM de KernelSU** — ya sea el módulo oficial de KernelSU v3.3.2 o KernelSU-Next v3.4.2, según el gestor SU seleccionado. Después, `su` funciona en apps normales y tu gestor KernelSU / KernelSU Next puede concederles root.

El root es **efímero**: reiniciar devuelve el teléfono a un estado limpio sin root (el bootloader sigue bloqueado). DirtyVivo incluye además una puerta de compilación/perfil, un selector de gestor SU que prepara `ksud` desde el APK del gestor seleccionado, auto-inicio tras arrancar (cuando Shizuku/Shevery está en marcha), bloqueo tras fallos repetidos, un interruptor de emergencia para desactivar módulos, protección RO de particiones, una UI de progreso por pasos con notificaciones, verificación estricta de `su` + fd del driver del gestor y 7 idiomas de UI.

> **Aviso de realidad:** pese a la inspiración en DirtyFrag/DFRoot, DirtyVivo **no funciona sin Shizuku** hoy. CVE-2026-99491 necesita `/dev/uhid` y tracefs sin procesar, a los que una app no confiable no puede acceder en esta compilación, y la ruta accesible desde apps CVE-2026-43284 ya está parcheada en este kernel. Ver [docs/NO-SHIZUKU.md](docs/NO-SHIZUKU.md).

<p align="center">
  <img src="docs/screenshots/main.png" width="200" alt="Pantalla principal de DirtyVivo" />
  &nbsp;
  <img src="docs/screenshots/log.png" width="200" alt="Registro de DirtyVivo" />
  &nbsp;
  <img src="docs/screenshots/light.png" width="200" alt="Tema claro de DirtyVivo" />
</p>

---

- **UI y herramientas** — temporizador en vivo, valores resaltados en amarillo, tarjeta de dispositivo agrupada con iconos de color, logo en la barra de título, tarjeta del gestor SU activo con el icono real de la app + chip LKM (tocar abre el gestor), iconos de apps en el selector de gestor, acciones rápidas con root, filtro de registro + modo COMPLETO/PASOS, cambio de tema oscuro/claro y negro AMOLED, compartir diagnóstico, comprobación de actualizaciones en GitHub y guía de limpieza/desinstalación.
- **Preflight y perfiles externos** — comprobaciones de solo lectura (perfil/modelo/build/kernel/tamaño de página/Shizuku/uhid/tracefs/SELinux/símbolos/gestor/payloads) antes de cada exploit; menú → Diagnóstico de preparación; fuente externa `profiles-v1.json` con payloads verificados por SHA-256 e importación local de perfiles JSON. Ver [docs/PROFILES.md](docs/PROFILES.md). También incluye banner/diálogos de requisito de Shizuku con detección de la app auxiliar, resúmenes legibles de fallos de preflight, correcciones de posición de desplazamiento y regreso automático a DirtyVivo tras una ejecución manual. El menú está agrupado en Perfiles / Diagnóstico / Ajustes; Diagnóstico → Exportar diagnóstico guarda un informe JSON (dispositivo, kernel, perfil, payloads, Shizuku, gestor SU, preflight, cola del registro) en Download y abre el menú de compartir. El análisis estático del port de X300 Pro está en [docs/X300PRO-PORT.md](docs/X300PRO-PORT.md) (el perfil sigue bloqueado).

## Funciones

- **Exploit con un toque** — `▶ RUN EXPLOIT` ejecuta toda la cadena: SELinux Permissive → desactivar `vr.ko` → encontrar y neutralizar `hooks_defend.ko` → cargar `kernelsu*.ko` → ejecutar `ksud late-load` → configurar el gestor SU.
- **KernelSU + `su` para apps** — concede root a las apps desde la pestaña **Superuser** del gestor; `allow_shell=1` está activado, así que `su` también funciona para shell/Shizuku.
- **Perfiles + puerta estricta de compilación** — se niega a ejecutar salvo que el dispositivo sea un vivo V2413 con un perfil de firmware compatible:
  - `PD2405F_EX_A_17.2.12.1.W30` — kernel `6.6.127-android15-8-g9219fdbf541a-ab16467006-4k` (`new`) — **probado en un dispositivo real por el autor**
  - `PD2405F_EX_A_17.2.11.3.W20`, `17.2.11.3.W30`, `16.1.18.6.W30` — kernel `6.6.127-android15-8-g94150e51ff28-ab16242081-4k` (`old`) — **solo derivado de firmware completo, NUNCA probado en un dispositivo real por el autor**
  En otra compilación no se escribe nada. `hkdprobe` y `ksloader` eligen la tabla de símbolos adecuada; el loader parchea el vermagic del módulo para el kernel en ejecución. (vivo X300 Pro V2514 en PD2502F_EX_A_17.1.18.2.W20 tiene un port experimental independiente, no probado en hardware.)
- **Selector de gestor SU + LKM correspondiente** — escanea apps instaladas con `libksud.so`, te permite elegir una, prepara `ksud` desde su propio APK y carga el LKM empaquetado correspondiente:
  - KernelSU Next (`com.rifsxd.ksunext`) → `kernelsu.ko` (KernelSU-Next v3.4.2, 227 símbolos no exportados)
  - KernelSU oficial (`me.weishu.kernelsu`) → `kernelsu_official.ko` (KernelSU v3.3.2, 242 símbolos no exportados; el gestor se corona automáticamente por el throne tracker del kernel)
  Ambos están probados como totalmente funcionales en `17.2.12.1.W30`; Magisk no es compatible — detalles en [docs/MANAGERS.md](docs/MANAGERS.md).
- **Reparación de estado parcial** — si `kernelsu` ya está cargado en este arranque pero la configuración de `su`/gestor está incompleta, DirtyVivo omite el exploit y solo repara `ksud` + gestor.
- **Auto-inicio al arrancar con bloqueo por fallos** — tras desbloquear espera a Shizuku (Shevery); tras 2 auto-inicios fallidos se desactiva en vez de entrar en bucle.
- **Interruptor «Desactivar módulos de KernelSU»** — marca todos los `/data/adb/modules/*` instalados como desactivados antes de que arranque `ksud`, por si un módulo rompe el root.
- **Protección RO de particiones** — marca `super`, `misc`, `steady` y dispositivos de bloque `*_a`/`*_b` como solo lectura durante el arranque actual.
- **UI de progreso por pasos** — la caja de progreso muestra el paso actual, el porcentaje y una barra de progreso lima determinada (0 → 100 %), con fundido al avanzar y al desaparecer al terminar. La notificación muestra el mismo paso.
- **Verificación estricta** — DONE exige tanto `su -c id` = uid 0 **como** que el proceso del gestor tenga un fd `anon_inode:[ksu_driver]`. Un estado verde ya no puede ocultar un gestor roto.
- **7 idiomas** — inglés, alemán, español, chino simplificado, francés, portugués y ruso. Sigue el idioma del sistema por defecto; cámbialo cuando quieras en **⋮ → Idioma**.
- **Registro** — vista monospace con copiar, guardar en Download y borrar.
- **Sin AndroidX** — framework Android puro (Java + XML), APK pequeña (~4 MB).

## Requisitos

| Elemento | Detalle |
|---|---|
| Dispositivo | vivo X200 Pro (V2413 / PD2405F), OriginOS 7 |
| Firmware (probado) | **PD2405F_EX_A_17.2.12.1.W30** — el único firmware probado en dispositivo real por el autor |
| Firmware (no probado) | **17.2.11.3.W20 / W30**, **16.1.18.6.W30** — perfiles derivados de imágenes completas de firmware, nunca probados en hardware por el autor |
| Kernel | `6.6.127-android15-8-g9219fdbf541a-ab16467006-4k` (nuevo) o `6.6.127-android15-8-g94150e51ff28-ab16242081-4k` (antiguo) |
| Shizuku | [Shevery](https://github.com/HmnDev-Tech/shevery) (fork de Shizuku) instalado, depuración inalámbrica activada, servidor en ejecución |
| Gestor SU | **KernelSU Next v3.4.x** (`com.rifsxd.ksunext`) o **KernelSU oficial v3.3.x** (`me.weishu.kernelsu`) — ambos probados como totalmente funcionales en `17.2.12.1.W30`. Magisk no es compatible. Ver [docs/MANAGERS.md](docs/MANAGERS.md). |
| Android | 17 (API 37), minSdk 28 |

> ⚠️ **¡Solo estos perfiles!** El exploit y la neutralización de `hooks_defend` usan direcciones y una tabla de símbolos para los kernels indicados. No funcionarán en otra compilación (y pueden causar un kernel panic). DirtyVivo lo aplica en la app y se niega a ejecutar en otros casos.

> ℹ️ **Shizuku sigue siendo necesario.** CVE-2026-99491 necesita `/dev/uhid` y tracefs sin procesar, inaccesibles para una app no confiable en esta compilación; la ruta DirtyFrag sin Shizuku (CVE-2026-43284) ya está parcheada en este kernel. Detalles: [docs/NO-SHIZUKU.md](docs/NO-SHIZUKU.md).

## Instalación

1. Instala **Shevery** y **KernelSU oficial v3.3.x** (`me.weishu.kernelsu`) o **KernelSU Next v3.4.x** (`com.rifsxd.ksunext`).
2. Instala la APK de DirtyVivo — **[descargar la última APK desde Releases](https://github.com/SuTeCH007/DirtyVivo/releases/latest)** (o compílala abajo).
3. Activa la **depuración inalámbrica** en Shevery e inicia el servidor.

## Uso

1. Abre **DirtyVivo**.
2. Si hace falta, toca la píldora de estado / `RUN EXPLOIT` y concede el **permiso de Shizuku**.
3. Pulsa **▶ RUN EXPLOIT** (o espera si **Auto-inicio al arrancar** está activado y Shevery ya corre).
4. Observa la notificación / registro — los pasos:
   - `1/8` SELinux → Permissive + restaurar `initialized`
   - `1b` `panic_on_oops → 0` (seguridad)
   - `2/8` desactivar la sonda sys_exit de `vr.ko`
   - `3/8` buscar hooks de `hooks_defend` (lectura kprobe; espera 11 objetivos)
   - `4/8` neutralizar hooks + notificador
   - `5/8` cargar `kernelsu*.ko`
   - `6/8` Permissive de nuevo (para `ksud`)
   - `7/8` protección RO, desactivar módulos opcional, `ksud late-load`
   - `8/8` configurar gestor SU + verificar que recibió el fd `ksu_driver`
   - `verification` `su: OK ; manager fd: OK` → **LISTO**
5. Abre tu gestor SU (**KernelSU** o **KernelSU Next**) → **Superuser** → concede root a las apps que lo necesiten (p. ej. Root Checker Basic).
6. Prueba: `su -c id` → `uid=0(root)`, contexto `u:r:ksu:s0`.

> **Nota:** antes del exploit tu gestor SU muestra **«Not installed»**; es normal — el módulo `kernelsu*.ko` correspondiente solo se carga en el paso 5/8.

### Auto-inicio al arrancar

- Activa el interruptor **Auto-inicio al arrancar**.
- Tras reiniciar: **desbloquea el teléfono** (las apps no arrancan bloqueadas), luego inicia **Shevery** y el servidor de depuración inalámbrica.
- DirtyVivo (servicio en primer plano) espera a Shizuku y ejecuta todos los pasos solo; la notificación muestra el progreso.
- Si algo falla, el teléfono **no** se reinicia (`panic_on_oops=0`) — la app reintenta una vez, o pulsa RUN EXPLOIT y revisa el registro.
- **Bloqueo por fallos:** dos auto-inicios fallidos desactivan Auto-inicio automáticamente y muestran una notificación, para que un mal estado no te deje en bucle. Vuelve a activarlo manualmente tras revisar el registro.

### Idioma

- Por defecto la app sigue el idioma del sistema (si está entre los compatibles; si no, inglés).
- Para cambiarlo: **⋮ → Idioma** → elige uno de los 7 idiomas → **OK**. La elección se guarda solo para la app.

## Solución de problemas

| Problema | Solución |
|---|---|
| El gestor SU muestra «Not installed» antes del exploit | Normal — el módulo del kernel se carga en el paso 5/8. |
| `NO SHIZUKU` / Shizuku no está en ejecución | Inicia Shevery → Depuración inalámbrica → servidor. |
| `PERMISSION` | Toca la píldora de estado o RUN EXPLOIT y concede el permiso de Shizuku. |
| La app tarda mucho (2–4 min) | Las escrituras del exploit son irregulares — la app verifica y reintenta; déjala correr. |
| Sistema roto (`Found 0 services`, el reinicio normal falla) | Mantén **Power + Volumen abajo** ~10–15 s (reinicio por hardware). |
| `su` solo funciona para shell | En KernelSU / KernelSU Next → Superuser, concede permiso a la app concreta. |
| El root desapareció tras reiniciar | Root temporal — ejecuta el exploit otra vez (o activa Auto-inicio). |
| Perfil de firmware antiguo | **No probado en hardware por el autor.** Los perfiles `17.2.11.3.W20/W30` y `16.1.18.6.W30` se derivaron solo de `boot.img` + kallsyms (la app detecta `old` y usa sus propias tablas `hkdprobe`/`ksloader` y vermagic). Flashea bajo tu riesgo; si `hooks_defend` difiere, la app aborta en `targets: 11` antes de escribir. |
| Compilación no compatible | DirtyVivo se niega a ejecutar en otras compilaciones/kernels. Compatibles: `17.2.12.1.W30` (kernel nuevo), `17.2.11.3.W20/W30`, `16.1.18.6.W30` (kernel antiguo). |
| El número de objetivos de `hooks_defend` no es 11 | Kernel incorrecto o hook del fabricante cambiado. El proceso aborta antes de escribir. |
| El gestor muestra «Not installed» tras la ejecución | Busca `manager fd: NO` en el registro; prueba CHANGE SU MANAGER y selecciona el gestor instalado. |

## Cómo funciona (versión corta)

1. **CVE-2026-99491** — UHID Wacom falso touch+pad → UAF de `input_dev` → spray de skb → primitiva de escritura (8 bytes cero o una palabra fija en cualquier dirección del kernel).
2. **SELinux** — poner a cero `selinux_state.enforcing` (+ restaurar `initialized=0x05` con una palabra fija en `selinux_state+1`).
3. **`vr.ko`** — poner a cero `__tracepoint_sys_exit.funcs` (desactiva el asesino sys_exit para uid 0).
4. **`hooks_defend.ko`** — lectura del kernel vía kprobe/tracefs (`@address` fetcharg) encuentra sus kprobes/notificador; poner a cero los `pre_handler`, `module_notify_list.head`, `panic_on_oops`.
5. **LKM de KernelSU** — `kernelsu.ko` (KernelSU-Next v3.4.2, 227 símbolos no exportados) para KernelSU Next, o `kernelsu_official.ko` (KernelSU oficial v3.3.2, 242 símbolos) para KernelSU oficial. Un loader propio resuelve los símbolos con tablas estáticas por perfil + slide KASLR, parchea el vermagic en memoria y llama a `init_module`.
6. **`ksud late-load`** — instala `/data/adb/ksud`, sepolicy e inicialización de features.
7. **Gestor** — en KernelSU Next, la supercall `CHANGE_MANAGER_UID` fija el UID del gestor (`com.rifsxd.ksunext`). El KernelSU oficial corona automáticamente a su gestor embebido (`me.weishu.kernelsu`) mediante su throne tracker, así que se omite `setmgr`. En ambos casos el gestor recibe después el fd del driver y gestiona la lista de permitidos.

Más en [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## Build

Requisitos: JDK 17, Android SDK (compileSdk 36), Android NDK r28, Python 3.

```bash
# 1) dependencias (kernelsu.ko de KernelSU-Next v3.4.2 + kernelsu_official.ko de KernelSU v3.3.2 + parche vermagic;
#    ksud se prepara en tiempo de ejecución desde el libksud.so del gestor seleccionado;
#    ksloader parchea el vermagic en memoria para el perfil activo)
python3 tools/fetch-deps.py

# 2) binarios nativos en app/src/main/assets (vivo_exp, ksloader, hkdprobe, setmgr, trig, roprotect)
ANDROID_NDK_HOME="$HOME/Library/Android/sdk/ndk/28.2.13676358" bash tools/build.sh

# 3) APK
JAVA_HOME=/path/to/jdk17 ./gradlew :app:assembleDebug
# → app/build/outputs/apk/debug/app-debug.apk
```

## Créditos

- **gsmchen** — [CVE-2026-99491-SAMSUNG-S25-POC](https://github.com/gsmchen/CVE-2026-99491-SAMSUNG-S25-POC), exploit adaptado en `vivo_exp.c`.
- **ShiYue207** — [vivo-gate-research](https://github.com/ShiYue207/vivo-gate-research) (análisis de `hooks_defend.ko` / `bsp_security`).
- **kailashrs** — [pd2454-kernelsu-runner](https://github.com/kailashrs/pd2454-kernelsu-runner) (inspiración para neutralizar `hooks_defend` y late-load de KernelSU).
- **KernelSU-Next** — LKM `kernelsu.ko`, `libksud.so` del APK del gestor, Manager (GPL-2.0).
- **KernelSU (oficial)** — LKM `kernelsu_official.ko`, `libksud.so` del APK del gestor, Manager (GPL-2.0).
- **Shizuku / Shevery** — acceso shell (uid 2000).
- **Dirty Frag / DFRoot / 1Root-S26** — inspiración de UI, selector de gestor, interruptor de módulos, protección RO, bloqueo por fallos y puerta de perfiles. Ver [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

## Licencia

GPL-2.0-only — ver [LICENSE](LICENSE).

## Descargo de responsabilidad

Este proyecto es para fines educativos y de investigación en **tu propio dispositivo**. El root temporal es efímero (desaparece al reiniciar) y puede causar inestabilidad o pérdida de datos. El autor no se responsabiliza de daños ni de incumplimientos de garantía o leyes. No lo uses en dispositivos que no sean tuyos.
