# 📱 APP DAM Study Center

> Centro de estudio interactivo y motor de autoevaluación diseñado para estudiantes del Grado Superior en Desarrollo de Aplicaciones Multiplataforma (DAM).

---

## 📖 Descripción del Proyecto

**APP DAM Study Center** es un entorno de estudio inteligente y modular creado para practicar, repasar y medir tu nivel de dominio real sobre las distintas Unidades de Trabajo (UTs) del ciclo formativo.

La aplicación utiliza un **motor desacoplado en Java** capaz de procesar dinámicamente cuestionarios en formato **JSON** (organizados por módulos y temas), ofreciendo una experiencia de aprendizaje adaptativa que no solo evalúa si aciertas o fallas, sino también tu nivel de certeza y confianza en cada concepto.

### ✨ Características clave
- 📂 **Carga dinámica por contenidos:** Selección ágil de Módulos y Unidades de Trabajo.
- 🎯 **Diagnóstico de dominio real:** Algoritmo que distingue entre el acierto seguro y el acierto por intuición o suerte.
- 🔗 **Conexión directa con resúmenes:** Enlace directo a las guías teóricas en GitHub (`DAM-JobieFP`) para repasar dudas al instante.
- 🏗️ **Arquitectura escalable:** Código Java modular preparado para su posterior migración nativa a **Android Studio**.

---

## 🚀 Hoja de Ruta (Roadmap)

### 🌱 Paso 1: Cimientos del proyecto
- [x] Diseñar las preguntas y las respuestas (`Question`, `Quiz`).
- [x] Asegurar que las respuestas coincidan 1:1 con los solucionarios oficiales (0-indexado).
- [x] Preparar las preguntas para que puedan llevar código, imágenes o marcarlas como favoritas.

### 🎮 Paso 2: Motor de pruebas en consola
- [x] Leer los archivos JSON de preguntas de forma automática mediante **Gson**.
- [x] Menú interactivo en terminal para elegir Módulo y Unidad de Trabajo (UT).
- [ ] **Añadir los 3 modos de estudio:**
  - ⏱️ **SIMULACRO DE EXAMEN:** Cronómetro activado, nota al acabar y revisión de fallos.
  - 🏋️ **ENTRENAMIENTO:** Corregir al momento de responder (solo si se falla o si se acierta marcando casilla de duda).
  - 👨‍🏫 **TUTOR:** Se acierte o se falle, ver la solución explicada justo al responder.
- [ ] Botón directo al corregir para abrir el tema en tus resúmenes de GitHub (`DAM-JobieFP`) si tienes dudas.

### 🔐 Paso 3: Protección y organización de archivos
- [ ] Cifrar los test (`.enc`) con **AES-256** para que nadie los abra en texto plano antes de tiempo.
- [ ] Detección automática en 2 niveles: la app busca sola qué asignaturas y UTs tienes guardadas en la carpeta.
- [ ] Bloqueo automático por fecha en exámenes calificables (`disponibleDesde`).

### 🧠 Paso 4: Repaso inteligente, perfil y estadísticas
- [ ] Perfil de estudiante local (`Student.java`) para guardar tus intentos y avances.
- [ ] Casilla de *"Tengo dudas / Respondo por intuición"* al contestar.
- [ ] Medidor real de lo que dominas (Matriz CBM: diferencia entre saberlo seguro o acertar por suerte/intuición).
- [ ] Rincón de **Preguntas Atascadas** para machacar donde más fallas.
- [ ] Guardar tus progresos, historial y notas en una base de datos local (SQLite).

### 📱 Paso 5: ¡La App en el móvil!
- [ ] Llevar todo este motor a **Android Studio**.
- [ ] Crear pantallas adecuadas y cómodas para estudiar desde el teléfono.
- [ ] Dashboard visual interactivo para ver tus avances y gráficos de estudio.

---

## ✒️ Autoría y Colaboración

* **Desarrollador Principal:** [viermontstudio](https://github.com/viermontstudio)
* **Asistencia Técnica:** Diseñado y desarrollado con el soporte de **Gemini Notebook** como asistente de arquitectura, programación y documentación.
