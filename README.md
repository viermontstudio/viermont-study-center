# 🎓 Viermont Study Center

**Motor de estudio tipo test, diagnóstico de dominio real y plataforma gamificada para el Grado Superior en Desarrollo de Aplicaciones Multiplataforma (DAM) — y escalable a cualquier otro temario.**

![Java](https://img.shields.io/badge/Java-motor%20POO-orange)
![Plataforma](https://img.shields.io/badge/CLI-Windows%20UTF--8-blue)
![Próximo hito](https://img.shields.io/badge/Próximo%20hito-Android%20Studio-3DDC84)
![Módulos](https://img.shields.io/badge/Módulos-13-informational)
![Insignias](https://img.shields.io/badge/Insignias-100-gold)

---

## 📖 ¿Qué es?

Viermont Study Center no se limita a decirte si aciertas o fallas: mide **cuánto sabes de verdad**. Respondes la pregunta y, si dudas, marcas la casilla **«con duda / intuición»**: así el sistema distingue entre dominar un concepto y acertarlo por suerte, y sabe qué preguntas debe reforzar en el futuro.

El motor está escrito en **Java puro y desacoplado**: hoy funciona en consola (CLI) y toda su lógica de negocio está pensada para migrar a **Android Studio** (Room / SQLite / Jetpack Compose) sin reescribirla.

## ✨ Características

- 📂 **Carga dinámica de contenidos:** módulos y unidades de trabajo (UT) se descubren desde el manifiesto y los cuestionarios cifrados (`.enc`) presentes en disco. Nada de datos simulados: un módulo sin preguntas muestra `0 / 0 preguntas`.
- 🎯 **Diagnóstico de dominio real (CBM):** con certeza (`C1`), un acierto suma 2 y un fallo resta 3; con duda (`C2` o `C3`), un acierto suma 1 y un fallo resta 1.
- 🧠 **Repaso inteligente:** selección de preguntas por prioridad (no vistas → falladas con certeza → falladas con duda → acertadas con duda → … → dominadas).
- 🎮 **Dos formas de estudiar:** Modo Tutor (explicación tras cada pregunta) y Simulacro de Examen (cronómetro, nota y desglose al final).
- 💾 **Guardado de progreso:** teclea `0` o `Q` durante un test para terminar y conservar las respuestas realizadas.
- 🏆 **Gamificación:** 13 mundos, 7 niveles de madurez, 100 insignias (78 modulares, 21 conductuales y 1 global), títulos oficiales por género y logros persistidos.
- 🔐 **Exámenes protegidos:** archivos `.enc` con AES-256-GCM (descifrado solo en memoria); la clave se configura localmente y nunca se sube al repositorio.
- 🔗 **Teoría a un paso:** enlaces directos a los resúmenes del propio repositorio.
- 🏗️ **Arquitectura escalable:** añade DAW, ASIR, Ciberseguridad u oposiciones solo con un nuevo manifiesto y sus cuestionarios.

## 🧭 Menú principal (CLI)

| Opción | Función |
|---|---|
| `[1]` | Consultar teoría y apuntes en GitHub |
| `[2]` | Estudiar con test (Modo Tutor) |
| `[3]` | Simulacro de examen (corrección al finalizar) |
| `[4]` | Estadísticas y diagnóstico (Diana Radial) |
| `[5]` | Perfil de usuario y ajustes (nombre, género) |
| `[6]` | Guardar y salir |

## 🚀 Inicio rápido

**Requisitos:** JDK instalado y [`gson-2.10.1.jar`](https://github.com/google/gson) junto al código.

```bash
# Windows (PowerShell, desde la raíz del proyecto)
javac -encoding UTF-8 -cp "src\gson-2.10.1.jar" -d bin src\model\*.java src\service\*.java src\controller\*.java src\ui\*.java src\Main.java src\CifradorTest.java
java -cp "bin;src\gson-2.10.1.jar" Main

# Linux / macOS
javac -encoding UTF-8 -cp "src/gson-2.10.1.jar" -d bin src/model/*.java src/service/*.java src/controller/*.java src/ui/*.java src/Main.java src/CifradorTest.java
java -cp "bin:src/gson-2.10.1.jar" Main
```

Al iniciar, el programa solicitará la clave privada en el terminal si no encuentra
`VIERMONT_EXAM_PASSWORD`. Los caracteres no se muestran al escribirla. Puedes usar
esta alternativa automática:

```powershell
# PowerShell: mantiene la clave solo en esta terminal
$secure = Read-Host "Clave privada de los bancos" -AsSecureString
$env:VIERMONT_EXAM_PASSWORD = [System.Net.NetworkCredential]::new("", $secure).Password
try {
    java -cp "bin;src\gson-2.10.1.jar" Main
} finally {
    Remove-Item Env:\VIERMONT_EXAM_PASSWORD
    $secure.Dispose()
}
```

```bash
# Linux/macOS: variable temporal en la misma ejecución
read -s -p "Clave privada de los bancos: " VIERMONT_EXAM_PASSWORD
echo
VIERMONT_EXAM_PASSWORD="$VIERMONT_EXAM_PASSWORD" java -cp "bin:src/gson-2.10.1.jar" Main
unset VIERMONT_EXAM_PASSWORD
```

No añadas la clave a `Main.java`, a scripts guardados, al historial de comandos ni
a archivos del repositorio. Si no hay clave, consola interactiva ni manifiesto
público disponible, la aplicación terminará con un mensaje controlado.

### Pruebas de regresión

```bash
javac -encoding UTF-8 -cp "src\gson-2.10.1.jar" -d bin src\model\*.java src\service\*.java src\controller\*.java src\ui\*.java src\Main.java src\CifradorTest.java src\RegressionTests.java
java -cp "bin;src\gson-2.10.1.jar" RegressionTests
```

Las pruebas verifican límites de nivel, filtros UT, cifrado AES-GCM con detección
de manipulación y persistencia completa de una respuesta.

> En Windows la aplicación activa UTF-8 automáticamente (`chcp 65001`) para mostrar bien tildes, `ñ` y símbolos gráficos. Se recomienda Windows Terminal o PowerShell.

### Cifrar los JSON de autoría

Para seguir una guía sencilla, paso a paso, consulta [Guía fácil: crear los archivos `.enc`](docs/GUIA_FACIL_CIFRAR_CUESTIONARIOS.md).

1. Guarda los archivos JSON (`manifest.json` y los bancos `xx-utYY.json`) en una carpeta local, por ejemplo `src\json-pendientes`. Los JSON están excluidos de Git.
2. Desde la raíz del proyecto, compila la herramienta:

   ```powershell
   javac -encoding UTF-8 -cp "src\gson-2.10.1.jar" -d bin src\service\CryptoUtils.java src\CifradorTest.java
   ```

3. Prepara una clave nueva y larga en un gestor de contraseñas. En PowerShell, escríbela en el prompt oculto (no la pegues en el código ni en el chat) y cifra:

   ```powershell
   $secure = Read-Host "Clave nueva de los bancos" -AsSecureString
   $env:VIERMONT_EXAM_PASSWORD = [System.Net.NetworkCredential]::new("", $secure).Password
   try {
       java -cp "bin;src\gson-2.10.1.jar" CifradorTest encrypt "src\json-pendientes" "src" --replace
   } finally {
       Remove-Item Env:\VIERMONT_EXAM_PASSWORD
       $secure.Dispose()
   }
   ```

   Por cada `xx-utYY.json` se crea `src\xx-utYY.enc`; `manifest.json` produce `src\manifest.enc`. La herramienta verifica cada archivo y deja intactos los JSON. Con `--replace`, guarda el `.enc` anterior como `.enc.bak` (ignorado por Git) antes de instalar el nuevo. La aplicación usa los `.enc`; puedes mantener los JSON en una carpeta local ignorada por Git.

La clave solo vive en la variable de entorno de esa terminal y en la memoria del proceso. Para abrir la aplicación en otra terminal, vuelve a configurarla allí. **Guárdala en un gestor de contraseñas:** si se pierde, no se podrán descifrar esos `.enc`. Los archivos CBC antiguos solo se migran si aún se conoce la clave antigua; sin ella, vuelve a cifrar los JSON originales con una clave nueva.

## 🎮 Modos de estudio

| Modo | Comportamiento |
|---|---|
| 👨‍🏫 **Tutor** | Elige cuántas preguntas responder (30 por defecto, hasta el total disponible). Tras cada pregunta: estado de certeza/duda, respuesta correcta, explicación teórica y desglose de por qué cada distractor es incorrecto. |
| ⏱️ **Simulacro** | Elige cuántas preguntas responder (30 por defecto, hasta el total disponible) y el límite de tiempo (60 min por defecto; Enter acepta los valores por defecto). Sin corrección durante la prueba; nota estimada y desglose de certeza/duda al final. |

### Puntuación por pregunta

| Estado | Acierta | Falla | Propósito pedagógico |
|---|---|---|---|
| **C1 — con certeza** | +2.0 pts | −3.0 pts | Premia la solidez del conocimiento y penaliza severamente el error por falsa confianza |
| **C2 — certeza intermedia** | +1.0 pt | −1.0 pts | Reconoce el acierto con reservas y penaliza poco al alumno por admitir su incertidumbre |
| **C3 — con duda** | +1.0 pt | −1.0 pts | Refuerza la pregunta cuando se responde con incertidumbre |

En cada pregunta responde `A`, `B`, `C` o `D`; añade `~` para C2 o `?` para C3 (por ejemplo, `B?`). Sin marca se registra C1.

### Selección de unidades

Para elegir unidades: `1`, `UT01`, `1,2,5`, `1 2 5`, `1-4`, `UT01-UT04` o combinaciones como `1-3, 5, 7`.

## 🏆 Mundos, niveles e insignias

13 módulos del ciclo DAM, cada uno convertido en un **mundo** con su propia identidad visual:

| Curso | Módulos |
|---|---|
| **1.º** | PR · BD · SI · ED · LM · IPE I · ING |
| **2.º** | AD · DI · PMDM · SGE · IPE II · PROY |

**Escala de madurez (0.0 – 10.0):**

| Nivel | Puntuación | Rango base |
|---|---|---|
| 0 | Sin respuestas o nota inferior a 2.0 | Sin insignia: inexplorado o por debajo del mínimo |
| 1 | [2.0, 3.5) | Estudiante |
| 2 | [3.5, 5.0) | Becario/a en Prácticas |
| 3 | [5.0, 6.5) | Junior |
| 4 | [6.5, 8.0) | Mid |
| 5 | [8.0, 10.0) | Senior |
| 6 | 10.0 exacto | Arquitecto/a o Referente máximo — **insignia 6, etiqueta Legendaria** |

**Insignias modulares (78):** cada mundo concede una insignia en cada nivel del 1 al 6. El nivel 0 no concede insignia. La insignia 6 requiere una nota de 10.0 exacto y lleva la etiqueta **Legendaria**; no hay una insignia ni un título temático adicional. Total modular: 13 mundos × 6 insignias = 78.

El catálogo de módulos se carga desde `manifest.json`. En otros planes, el número total se ajusta a sus módulos y a los logros conductuales aplicables; los títulos modulares no configurados usan los títulos genéricos.

**Insignias conductuales (21):**

| # | Título | Criterio |
|---:|---|---|
| 1 | Ángel Caído | Bajar de >8.0 a <1.0 tras fallar una respuesta con certeza. |
| 2 | Fénix | Subir de <1.0 a >8.0 en madurez. |
| 3 | Francotirador | 20 aciertos consecutivos con certeza, sin fallos ni respuestas con duda. |
| 4 | Ave Nocturna | Más del 80 % de aciertos en una sesión iniciada entre 00:00 y 06:00. |
| 5 | Perseverante | Tras suspender una UT con nota CBM <5.0, completar cinco reintentos de esa UT. |
| 6 | Velocista de Código | Media <15 segundos por pregunta respondida y al menos 90 % de aciertos. |
| 7 | Arquitecto Fullstack | Nivel 6 simultáneo en AD y DI. |
| 8 | Alba de Estudio | Sesiones completadas entre 06:00 y 09:00 durante siete fechas locales consecutivas. |
| 9 | Racha de 7 días | Completar una sesión en cada una de siete fechas locales consecutivas. |
| 10 | Racha de 15 días | Completar una sesión en cada una de 15 fechas locales consecutivas. |
| 11 | Racha de 30 días | Completar una sesión en cada una de 30 fechas locales consecutivas. |
| 12 | Racha de 60 días | Completar una sesión en cada una de 60 fechas locales consecutivas. |
| 13 | Racha de 90 días | Completar una sesión en cada una de 90 fechas locales consecutivas. |
| 14 | Racha de 6 meses | Completar una sesión en cada una de 180 fechas locales consecutivas. |
| 15 | Racha de 1 año | Completar una sesión en cada una de 365 fechas locales consecutivas. |
| 16 | Cazador de Bugs | Corregir 20 preguntas distintas previamente falladas, acertándolas en el segundo intento. |
| 17 | Alianza Sistemas-Código | Nivel 6 (10.0 exacto) simultáneo en SI y PR. |
| 18 | Primeros Pasos | Completar la primera sesión de estudio. |
| 19 | Centenario | Responder 100 IDs de pregunta distintos en una fecha local. |
| 20 | Sesión Perfecta | Completar una sesión de al menos 30 preguntas con 100 % de aciertos. |
| 21 | Multidisciplinar | Nivel 6 en cinco módulos distintos. |

**Insignia global (1):** **Dios / Diosa / Deidad del Silicio**, con etiqueta **Legendaria**, al alcanzar nivel 6 (10.0 exacto) en los 13 mundos.

**Total: 78 + 21 + 1 = 100 insignias.** Al alcanzar nivel 6 en un mundo se desbloquean sus insignias 1–6 pendientes. La etiqueta **Legendaria** identifica la insignia modular 6 y la insignia global, sin añadir títulos ni insignias. Las 21 conductuales se consideran completadas cuando se responde toda la sesión seleccionada; salir con `Q`, EOF o agotar el tiempo antes de terminar no cuenta como sesión completada.

## 📝 Formato de los cuestionarios

Cada unidad se redacta en `xx-utYY.json` (módulo en minúsculas + UT de dos dígitos, p. ej. `si-ut01.json`) y se **cifra a `xx-utYY.enc`**: la aplicación lee únicamente los `.enc`. Reglas clave:

- Cada pregunta tiene un `id` **único** (`PREG_SI_UT01_001`) y `answerIndex` **0-indexado** (0 = a, 1 = b, 2 = c, 3 = d).
- Retroalimentación 100 % offline con `extendedExplanation` y `optionExplanations` (A–D); sin enlaces ni anclas externas.
- Cada JSON contiene el **100 % de las preguntas oficiales** de la unidad, sin truncar.

```json
{
  "id": "PREG_SI_UT01_001",
  "statement": "…",
  "options": ["a) …", "b) …", "c) …", "d) …"],
  "answerIndex": 1,
  "extendedExplanation": "…",
  "optionExplanations": { "A": "…", "B": "…", "C": "…", "D": "…" },
  "imagenAsset": null,
  "contieneCodigo": false,
  "esFavorita": false,
  "disponibleDesde": null
}
```

## 🗂️ Arquitectura

Cuatro paquetes desacoplados:

| Paquete | Responsabilidad |
|---|---|
| `model` | Entidades del dominio: `Question`, `Quiz`, `Manifest`, `ModuleInfo`, `UnitInfo`, `Student`, `UserAnswer`, `QuestionProgress`, `GameMode` |
| `service` | `AssetLoader`, `ProgressManager`, `BadgeManager`, `StudyAnalytics`, `CryptoUtils` |
| `controller` | `TestEngine`: barajado y selección priorizada en 7 niveles |
| `ui` | `ConsoleUI`, `StatsUI`, `Main` (CLI hoy, Android UI mañana) |

## 📚 Contenidos por unidad de trabajo

Cada UT completada publica su paquete de artefactos con la nomenclatura `[MODULO]-[UTXX]-[TIPO]-[nombre-unidad].[ext]`:

| Artefacto | Archivo | Publicación |
|---|---|---|
| 📖 Guía teórica | `MODULO-UTXX-RESUMEN-nombre-unidad.md` | Repositorio |
| 📐 Esquema y diagramas ASCII | `MODULO-UTXX-ESQUEMA-nombre-unidad.md` | Repositorio |
| 🎙️ Audiopodcast | `AUDIOPODCAST-MODULO-UTXX-nombre-unidad.mp3` | GitHub Releases (`v1.0-podcasts`) |
| 📄 Solucionario | `MODULO_UTXX_SOLUCIONARIO_nombre_unidad.pdf` | **Privado, no se sube** |

### Índice de unidades

<!-- Añadir un bloque por cada UT completada, con esta plantilla: -->
<!--
* **UTXX — Nombre de la Unidad:**
  * 📖 [Guía Teórica de Estudio (Resumen Completo)](./XX-nombre-modulo/UTXX-nombre-carpeta/MODULO-UTXX-RESUMEN-nombre-unidad.md)
  * 📐 [Esquema Resumen y Diagramas ASCII](./XX-nombre-modulo/UTXX-nombre-carpeta/MODULO-UTXX-ESQUEMA-nombre-unidad.md)
  * 🎙️ [Audiopodcast UTXX (MP3 en GitHub Release)](enlace-a-release-github-podcasts)
  * 📄 [Lab XX — Título de la Práctica (PDF)](./XX-nombre-modulo/UTXX-nombre-carpeta/labs/actividad-UTXX-alumno.pdf)
-->

_Próximamente: las unidades se irán listando aquí a medida que se completen._

## 🔒 Privacidad y seguridad

- Los **solucionarios PDF**, los **exámenes privados** (`src/private/`, `*.private.json`) y la **clave de cifrado** viven solo en local y están excluidos mediante `.gitignore`.
- Los cuestionarios se leen de archivos cifrados (`.enc`, AES-256) y se descifran únicamente en memoria RAM, sin archivos temporales.
- Si el repositorio se clona en otro equipo, las opciones privadas simplemente no aparecen en el menú, sin errores.

## 🛣️ Hoja de ruta

- [x] **Cimientos:** modelo de preguntas, 0-indexado, soporte de código, imágenes y favoritas.
- [x] **Motor de consola:** carga con Gson, menús, modos Tutor y Simulacro, autoguardado.
- [x] **Protección y organización:** cifrado AES-256, detección dinámica de contenidos, bloqueo por fecha.
- [x] **Repaso inteligente:** perfil local, marca de duda/intuición, repaso priorizado, estadísticas y Diana Radial.
- [x] **Gamificación:** catálogo de 100 insignias, logros conductuales persistidos, desbloqueo retroactivo y títulos oficiales por género.
- [ ] **App móvil:** migración nativa a Android Studio (Activities, XML, Material Design 3), con dashboard visual y persistencia SQLite/Room.
- [ ] **Identidad visual:** insignias 3D, fondos de mundo 9:16 y recursos de interfaz.

## 👤 Autoría

**Desarrollador principal:** Javier Montero Martínez — [@viermontstudio](https://github.com/viermontstudio) · Viermont Studio.
Diseñado y desarrollado con el apoyo de asistentes de IA para arquitectura, programación y documentación.

---

<p align="center"><sub>Hecho para estudiar mejor, no solo para aprobar. 💪</sub></p>
