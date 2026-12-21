# Guía y Ficha Técnica para Google Play Console — Himnario EBP (v1.2.0)

Este archivo contiene los textos y respuestas actualizadas para **Google Play Console**, alineadas con la versión **1.2.0 (`versionCode = 2`)**.

---

## 1. Ficha de Play Store (Detalles de la app)

- **Nombre de la app (máx. 30 caracteres):**
  `Himnario EBP`

- **Descripción breve (máx. 80 caracteres):**
  `Himnario El Buen Pastor: cantos, estribillos, audio, listas y lectura offline.`

- **Descripción completa (máx. 4000 caracteres):**
  ```text
  Himnario EBP reúne el repertorio de alabanza de la Iglesia del Dios Vivo Columna y Apoyo de la Verdad "El Buen Pastor" en una aplicación moderna, gratuita, sin anuncios y lista para acompañarte en cada culto y devoción personal.

  Contenido incluido:
  • 637 himnos completos con estrofas y coros ordenados.
  • 26 estribillos oficiales impresos y sección dinámica de estribillos congregacionales.
  • Principios EBP, directorio de obispados, créditos y reseña histórica del himnario.
  • Avisos congregacionales vigentes directamente desde el emblema principal.

  Herramientas pensadas para el culto y el aprendizaje:
  • Reproductor de audio integrado: escucha las melodías con interfaz dedicada, mini barra persistente al navegar y descarga opcional para reproducir sin internet.
  • Lectura totalmente adaptable: ajusta el tamaño de letra, alinea el texto (izquierda, centro o derecha), activa pantalla completa, mantén la pantalla encendida y elige entre múltiples paletas en modo claro u oscuro.
  • Búsqueda rápida e inteligente: encuentra cualquier canto por número, título o frase de la letra.
  • Listas personalizadas, favoritos e historial: organiza tus cantos por culto u ocasión desde el menú lateral.
  • Compartir y guardar: comparte cualquier canto como texto o imagen estilizada, o descárgalo directamente a tu galería.
  • Funciona sin conexión: una vez actualizado, consulta letras, listas, favoritos y audios descargados sin necesidad de internet.

  Créditos y agradecimientos:
  Compilación digital original del repertorio en PDF: Hno. Juan Alberto Esparza Flores.
  Desarrollo y mantenimiento de la aplicación: Hno. Giovanni Angel Iturralde (Zihuatanejo, Gro.).
  Mención especial al canal de YouTube "Himnario El Buen Pastor Cantado" por facilitar las melodías para el aprendizaje y edificación de la iglesia.
  ```

- **Categoría recomendada:**
  `Libros y obras de consulta` (*Books & Reference*)

- **Correo electrónico de contacto:**
  `giovanniangeliturralde@gmail.com`

- **Política de privacidad (URL en GitHub Pages):**
  Configura **GitHub Pages** en tu repositorio (`Settings` → `Pages` → Branch: `main` / Folder: `/docs`).
  La página actualizada está en `docs/index.html` y se publica en:
  `https://<tu-usuario-github>.github.io/<nombre-del-repo>/`

---

## 2. Respuestas actualizadas para los cuestionarios de Play Console

### A. Seguridad de los datos (*Data safety*)
Debido a que la app ahora incluye sincronización con Firebase y un acceso opcional de **Modo Administrador con Google Sign-In**, verifica tu declaración así:

1. **¿Tu app recopila o comparte alguno de los tipos de datos de usuario obligatorios?**
   - Si deseas máxima transparencia ante revisores de Google por el inicio de sesión opcional de administrador (Firebase Auth): responde **Sí**, declara **Información personal → Dirección de correo electrónico** como:
     - **Recopilado:** Sí (solo opcional para el modo administrador; los usuarios generales no inician sesión).
     - **Compartido con terceros:** No.
     - **Procesado de forma efímera:** No.
     - **Obligatorio u opcional:** **Opcional** (los usuarios pueden elegir no proporcionar estos datos).
     - **Finalidad:** **Funcionalidad de la app** y **Administración de cuentas**.
   - **¿Todos los datos de usuario que recopila tu app están encriptados en tránsito?** → **Sí** (todo viaja por HTTPS/TLS hacia Firebase y Cloudflare R2).
   - **¿Ofreces una forma de que los usuarios soliciten la eliminación de sus datos?** → **Sí** (puedes poner el enlace a tu página de Política de Privacidad en GitHub Pages, que incluye la sección de eliminación y correo de contacto).

### B. Acceso a la app (*App access*)
- **Todas las funciones están disponibles sin acceso restringido** (el himnario, búsqueda, listas, audio y lectura son 100 % libres sin cuenta; el panel de administración es únicamente interno para editores de la iglesia).

### C. Anuncios (*Ads*)
- ¿Tu app contiene anuncios? → **No**

### D. Clasificación de contenido (*IARC*)
- Categoría: **Referencia, noticias o educación** (o *Utilidades / Libros*).
- Violencia, contenido sexual, lenguaje ofensivo, sustancias controladas, compras integradas, interacción social entre usuarios, compartir ubicación → **No** a todo.

### E. Público objetivo (*Target audience*)
- Marca **13-15, 16-17 y 18+** (o **18+** para evitar el flujo extra de "Diseñado para familias").

### F. Permisos declarados en esta versión (`AndroidManifest.xml`)
- Únicamente permisos normales de red: `INTERNET` y `ACCESS_NETWORK_STATE`.
- **No** solicita cámara, micrófono, ubicación, contactos ni permisos amplios de almacenamiento (usa `MediaStore` y Photo Picker sin permisos).
