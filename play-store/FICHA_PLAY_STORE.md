# Guía y Ficha Técnica para Google Play Console — Himnario EBP

Este archivo contiene todos los textos y respuestas exactas que puedes copiar y pegar directamente en **Google Play Console** desde tu celular.

---

## 1. Ficha de Play Store (Detalles de la app)

- **Nombre de la app (máx. 30 caracteres):**
  `Himnario EBP`

- **Descripción breve (máx. 80 caracteres):**
  `Himnario El Buen Pastor: 637 cantos, 26 estribillos y directorio sin internet.`

- **Descripción completa (máx. 4000 caracteres):**
  ```text
  Himnario EBP reúne el repertorio completo de alabanza de la Iglesia del Dios Vivo Columna y Apoyo de la Verdad "El Buen Pastor" en una aplicación rápida, clara y 100 % funcional sin conexión a internet.

  Contenido incluido:
  • 637 cantos completos con estrofas y coros ordenados.
  • 26 estribillos (coritos) en su sección especial de acceso rápido.
  • Información inicial del himnario: portada oficial, citas bíblicas sobre la alabanza, directorio de obispados (31 zonas), fundamento, finalidad y forma de gobierno.

  Herramientas pensadas para el culto y la devoción:
  • Búsqueda inteligente sin internet: encuentra cualquier canto por número, título, tema o palabras dentro de la letra, con resaltado visual de coincidencias y sugerencias si escribes alguna palabra aproximada.
  • Modo lectura sin distracciones: toca la pantalla para ocultar botones, ajusta el tamaño de letra (+ / -) y alterna entre tema claro tipo pergamino y tema oscuro para lugares con poca luz.
  • Favoritos e historial reciente: guarda tus cantos preferidos y consulta fácilmente los últimos 50 cantos abiertos.
  • Compartir fácilmente: envía la letra limpia de cualquier canto o estribillo por WhatsApp u otras aplicaciones.
  • Privacidad total: sin anuncios, sin cuentas, sin rastreo y sin necesidad de datos móviles o Wi-Fi.

  Créditos:
  Compilación digital original del repertorio en PDF: Hno. Juan Alberto Esparza Flores.
  Desarrollo y creación de la aplicación: Hno. Giovanni Angel Iturralde (Zihuatanejo, Gro.).
  ```

- **Categoría recomendada:**
  `Libros y obras de consulta` (en inglés: *Books & Reference*)

- **Correo electrónico de contacto:**
  `giovanniangeliturralde@gmail.com`

- **Política de privacidad (URL):**
  Activa **GitHub Pages** en tu repositorio (`Settings` → `Pages` → Branch: `main` / Folder: `/docs`).
  La URL resultante será:
  `https://<tu-usuario-github>.github.io/<nombre-del-repo>/`

---

## 2. Respuestas rápidas para los cuestionarios de Play Console

### A. Seguridad de los datos (*Data safety*)
- ¿Tu app recopila o comparte alguno de los tipos de datos de usuario obligatorios?
  → **No**
- ¿Por qué? La app funciona 100 % sin internet, sin analíticas, sin anuncios y sin servidores.

### B. Acceso a la app (*App access*)
- ¿Todas las funciones están disponibles sin acceso restringido?
  → **Todas las funciones están disponibles sin acceso restringido** (no requiere inicio de sesión ni contraseña).

### C. Anuncios (*Ads*)
- ¿Tu app contiene anuncios?
  → **No**

### D. Clasificación de contenido (*IARC*)
- Categoría del cuestionario: **Referencia, noticias o educación** (o *Utilidades / Libros*).
- Violencia, contenido sexual, lenguaje ofensivo, sustancias controladas, compras dentro de la app, interacción entre usuarios, compartir ubicación:
  → **No** a todo.

### E. Público objetivo (*Target audience*)
- Marca **13-15, 16-17 y 18+** (o **18+** si prefieres el flujo más rápido).
  *Nota:* Evita marcar rangos menores de 13 años a menos que quieras llenar la declaración adicional de "Diseñado para familias", aunque el contenido sea apto para todos.

### F. Otras declaraciones
- **Apps de noticias:** **No**
- **COVID-19:** **No**
- **App gubernamental:** **No**
- **Funciones financieras:** **No**
- **Salud:** **No**

---

## 3. Gráficos incluidos en esta carpeta (`play-store/`)

1. `icon_512x512.png` → Ícono de la app para Play Store (`512 × 512 px`).
2. `feature_graphic_1024x500.png` → Gráfico de funciones / banner superior de Play Store (`1024 × 500 px`).
3. *Capturas de pantalla del teléfono:* Toma de 2 a 4 capturas directamente desde tu celular usando la app instalada (Portada, Buscador, Modo Lectura y Principios/Estribillos) y súbelas en Play Console.

---

## 4. Cómo generar el `.aab` firmado desde GitHub (desde tu celular)

Google Play exige un archivo **`.aab`** firmado con una llave propia (**Upload Keystore**), distinta a la llave `debug.keystore` de pruebas.

### Paso 1: Crear tu llave de subida (`.jks`) una sola vez
Si estás en Android, puedes usar la app gratuita **Termux** (descárgala de F-Droid o GitHub) o cualquier computadora con Java:

```bash
pkg update && pkg install openjdk-17
keytool -genkey -v -keystore my-upload-key.jks -keyalg RSA -keysize 2048 -validity 10000 -alias upload
base64 -w 0 my-upload-key.jks > keystore.txt
```
*Guarda `my-upload-key.jks` y tus contraseñas en un lugar muy seguro (por ejemplo, tu Google Drive privado), ya que Google Play te pedirá esa misma llave para futuras actualizaciones.*

### Paso 2: Agregar los 3 Secretos en GitHub
En tu repositorio de GitHub (desde el navegador del celular):
`Settings` → `Secrets and variables` → `Actions` → **New repository secret**:

1. `UPLOAD_KEYSTORE_BASE64`: pega todo el texto de `keystore.txt` (en una sola línea, sin espacios extra).
2. `STORE_PASSWORD`: la contraseña del almacén que escribiste al crear la llave.
3. `KEY_PASSWORD`: la contraseña de la llave (normalmente la misma que `STORE_PASSWORD`).

### Paso 3: Compilar y descargar el `.aab`
1. Ve a la pestaña **Actions** de tu repositorio en GitHub.
2. Selecciona **Build Release AAB (Google Play)**.
3. Toca **Run workflow** → **Run workflow**.
4. Cuando termine en verde, baja hasta **Artifacts** y descarga **`himnario-ebp-release-aab`**, descomprime el ZIP y sube el archivo `app-release.aab` a Google Play Console.
