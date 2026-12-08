# 🎓 Viermont Study Center

**Motor de estudio tipo test, diagnóstico de dominio real y plataforma gamificada para el Grado Superior en Desarrollo de Aplicaciones Multiplataforma (DAM) — y escalable a cualquier otro temario.**

![Java](https://img.shields.io/badge/Java-motor%20POO-orange)
![Plataforma](https://img.shields.io/badge/CLI-Windows%20UTF--8-blue)
![Próximo hito](https://img.shields.io/badge/Próximo%20hito-Android%20Studio-3DDC84)
![Módulos](https://img.shields.io/badge/Módulos-13-informational)
![Insignias](https://img.shields.io/badge/Insignias-90-gold)

---

## 📖 ¿Qué es?

Viermont Study Center no se limita a decirte si aciertas o fallas: mide **cuánto sabes de verdad**. Respondes la pregunta y, si dudas, marcas la casilla **«con duda / intuición»**: así el sistema distingue entre dominar un concepto y acertarlo por suerte, y sabe qué preguntas debe reforzar en el futuro.

El motor está escrito en **Java puro y desacoplado**: hoy funciona en consola (CLI) y toda su lógica de negocio está pensada para migrar a **Android Studio** (Room / SQLite / Jetpack Compose) sin reescribirla.

## ✨ Características

- 📂 **Carga dinámica de contenidos:** módulos y unidades de trabajo (UT) se descubren desde `manifest.json` y los cuestionarios cifrados (`.enc`) presentes en disco. Nada de datos simulados: un módulo sin preguntas muestra `0 / 0 preguntas`.
- 🎯 **Diagnóstico de dominio real:** puntúa más el acierto con certeza, penaliza la falsa confianza y no castiga admitir una duda.
- 🧠 **Repaso inteligente:** selección de preguntas por prioridad (no vistas → falladas con certeza → falladas con duda → acertadas con duda → … → dominadas).
- 🎮 **Dos formas de estudiar:** Modo Tutor (explicación tras cada pregunta) y Simulacro de Examen (cronómetro, nota y desglose al final).
- 💾 **Autoguardado instantáneo:** teclea `0` o `Q` durante un test y el progreso se guarda al momento.
- 🏆 **Gamificación:** 13 mundos, 7 niveles de madurez, 90 insignias y títulos legendarios con adaptación de género (masculino / femenino / neutro).
- 🔐 **Exámenes protegidos:** tests oficiales cifrados con AES-256 (descifrado solo en memoria) y exámenes privados que nunca se suben al repositorio.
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
# Windows (PowerShell / CMD)
javac -encoding UTF-8 -cp gson-2.10.1.jar -d out Main.java model/*.java service/*.java controller/*.java ui/*.java
java -cp "out;gson-2.10.1.jar" Main

# Linux / macOS
javac -encoding UTF-8 -cp gson-2.10.1.jar -d out Main.java model/*.java service/*.java controller/*.java ui/*.java
java -cp "out:gson-2.10.1.jar" Main
```

> En Windows la aplicación activa UTF-8 automáticamente (`chcp 65001`) para mostrar bien tildes, `ñ` y símbolos gráficos. Se recomienda Windows Terminal o PowerShell.

**Clave de cifrado:** se inyecta por `local.properties` / `BuildConfig`. **Nunca** se escribe en el código ni se sube a Git.

## 🎮 Modos de estudio

| Modo | Comportamiento |
|---|---|
| 👨‍🏫 **Tutor** | Tras cada pregunta (aciertes o falles): estado de certeza/duda, respuesta correcta, explicación teórica y desglose de por qué cada distractor es incorrecto. |
| ⏱️ **Simulacro** | Parámetros personalizables (por defecto 40 preguntas y 60 min; Enter acepta los valores por defecto). Sin corrección durante la prueba; nota estimada y desglose de certeza/duda al final. |

### Puntuación por pregunta

| Estado | Acierta | Falla | Propósito pedagógico |
|---|---|---|---|
| **Con certeza** | +2.0 pts | −3.0 pts | Premia la solidez del conocimiento y penaliza severamente el error por falsa confianza |
| **Con duda / intuición** | +1.0 pt | -1.0 pts | Reconoce el acierto con reservas y penaliza poco al alumno por admitir su incertidumbre |

No hay niveles de certeza: se contesta y, si hay dudas, se marca el tick de duda/intuición para que esa pregunta se refuerce más adelante.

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
| 0 | Sin exposiciones | Inexplorado |
| 1 | [0.0, 1.0] | Estudiante |
| 2 | (1.0, 3.5] | Becario/a en Prácticas |
| 3 | (3.5, 5.5] | Junior |
| 4 | (5.5, 7.5] | Mid |
| 5 | (7.5, 9.0] | Senior |
| 6 | (9.0, 10.0) | Ingeniero/a o Especialista principal |
| 7 | 10.0 exacto | Arquitecto/a o Referente máximo — **título legendario** |

**Catálogo de 90 insignias:** 78 de rango (13 mundos × niveles 1–6) · 11 de comportamiento (Ángel Caído, Fénix, Francotirador, Ave Nocturna, Perseverante, Velocista del Código, Arquitecto Full-Stack, Alba de Estudio, Llama Eterna, Cazador de Bugs, Alianza Sistemas y Código) · 1 logro global: **Dios / Diosa / Deidad del Silicio**, solo para quien alcance el nivel 7 en los 13 mundos.

Al llegar al nivel 7 se desbloquean retroactivamente los niveles 1–6 pendientes del mundo.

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
- [ ] **Gamificación completa:** catálogo de 90 insignias, desbloqueo retroactivo y títulos por género.
- [ ] **App móvil:** migración nativa a Android Studio (Activities, XML, Material Design 3), con dashboard visual y persistencia SQLite/Room.
- [ ] **Identidad visual:** insignias 3D, fondos de mundo 9:16 y recursos de interfaz.

## 👤 Autoría

**Desarrollador principal:** Javier Montero Martínez — [@viermontstudio](https://github.com/viermontstudio) · Viermont Studio.
Diseñado y desarrollado con el apoyo de asistentes de IA para arquitectura, programación y documentación.

---

<p align="center"><sub>Hecho para estudiar mejor, no solo para aprobar. 💪</sub></p>
