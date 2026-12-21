/**
 * Cloudflare Worker puente para subir imágenes, videos y archivos adjuntos de historias
 * desde el Modo Administrador de Himnario EBP hacia Cloudflare R2.
 *
 * CONFIGURACIÓN EN CLOUDFLARE DASHBOARD (100% gratis):
 * 1. Workers & Pages -> Create Worker -> pega este código y haz Deploy.
 * 2. Settings -> Bindings -> Add R2 Bucket Binding:
 *      Variable name: R2_BUCKET
 *      R2 bucket:     (tu bucket donde guardas los audios y recursos)
 * 3. Settings -> Variables and Secrets -> agrega estas variables:
 *      R2_PUBLIC_BASE_URL = https://tu-dominio-publico-r2.dev   (sin barra al final)
 *      FIREBASE_PROJECT_ID = industrial-asset-26t0w
 *      ADMIN_EMAILS = giovanniangeliturralde@gmail.com          (puedes separar varios con coma)
 * 4. Copia la URL del Worker (ej. https://himnario-ebp-upload.tu-cuenta.workers.dev/upload)
 *    y pégala en la app: Modo Administrador -> pestaña Historias -> Conexión Cloudflare R2.
 */

const FIREBASE_JWKS_URL =
  "https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com";

let cachedJwks = null;
let cachedJwksAt = 0;

export default {
  async fetch(request, env) {
    const corsHeaders = {
      "Access-Control-Allow-Origin": "*",
      "Access-Control-Allow-Methods": "POST, OPTIONS",
      "Access-Control-Allow-Headers": "Authorization, Content-Type",
    };

    if (request.method === "OPTIONS") {
      return new Response(null, { status: 204, headers: corsHeaders });
    }

    if (request.method !== "POST") {
      return jsonResponse({ error: "Método no permitido. Usa POST." }, 405, corsHeaders);
    }

    try {
      // 1. Verificar token de Firebase Auth y correo administrador
      const authHeader = request.headers.get("Authorization") || "";
      const token = authHeader.startsWith("Bearer ") ? authHeader.slice(7).trim() : "";
      if (!token) {
        return jsonResponse({ error: "Falta el token de autorización." }, 401, corsHeaders);
      }

      const projectId = (env.FIREBASE_PROJECT_ID || "industrial-asset-26t0w").trim();
      const claims = await verifyFirebaseIdToken(token, projectId);

      const allowedEmails = (env.ADMIN_EMAILS || "giovanniangeliturralde@gmail.com")
        .split(",")
        .map((e) => e.trim().toLowerCase())
        .filter(Boolean);

      const userEmail = String(claims.email || "").toLowerCase();
      if (!userEmail || !allowedEmails.includes(userEmail)) {
        return jsonResponse(
          { error: `Cuenta no autorizada para subir archivos: ${userEmail || "desconocida"}` },
          403,
          corsHeaders
        );
      }

      // 2. Leer multipart/form-data
      const formData = await request.formData();
      const file = formData.get("file");
      if (!file || typeof file === "string") {
        return jsonResponse({ error: "No se recibió ningún archivo en el campo 'file'." }, 400, corsHeaders);
      }

      const folder = sanitizePathSegment(String(formData.get("folder") || "announcements"));
      const mediaType = sanitizePathSegment(String(formData.get("mediaType") || "image"));
      const originalName = String(file.name || "archivo");
      const safeExt = extractSafeExtension(originalName, file.type);
      const timestamp = Date.now();
      const randomHex = crypto.randomUUID().slice(0, 8);
      const objectKey = `${folder}/${mediaType}_${timestamp}_${randomHex}${safeExt}`;

      // 3. Guardar en el bucket R2
      const arrayBuffer = await file.arrayBuffer();
      if (arrayBuffer.byteLength === 0) {
        return jsonResponse({ error: "El archivo está vacío." }, 400, corsHeaders);
      }
      if (arrayBuffer.byteLength > 50 * 1024 * 1024) {
        return jsonResponse({ error: "El archivo excede el límite de 50 MB." }, 413, corsHeaders);
      }

      await env.R2_BUCKET.put(objectKey, arrayBuffer, {
        httpMetadata: {
          contentType: file.type || "application/octet-stream",
          cacheControl: "public, max-age=31536000, immutable",
        },
        customMetadata: {
          uploadedBy: userEmail,
          originalName: originalName.slice(0, 120),
        },
      });

      const baseUrl = String(env.R2_PUBLIC_BASE_URL || "").trim().replace(/\/+$/, "");
      if (!baseUrl) {
        return jsonResponse(
          { error: "Falta configurar la variable R2_PUBLIC_BASE_URL en el Worker." },
          500,
          corsHeaders
        );
      }

      const publicUrl = `${baseUrl}/${objectKey}`;
      return jsonResponse(
        {
          url: publicUrl,
          key: objectKey,
          fileName: originalName,
          sizeBytes: arrayBuffer.byteLength,
          sizeLabel: formatBytes(arrayBuffer.byteLength),
        },
        200,
        corsHeaders
      );
    } catch (err) {
      return jsonResponse(
        { error: err && err.message ? err.message : "Error interno subiendo archivo." },
        500,
        corsHeaders
      );
    }
  },
};

async function verifyFirebaseIdToken(token, projectId) {
  const parts = token.split(".");
  if (parts.length !== 3) throw new Error("Token JWT con formato inválido.");

  const header = JSON.parse(decodeBase64UrlToString(parts[0]));
  const payload = JSON.parse(decodeBase64UrlToString(parts[1]));

  if (header.alg !== "RS256" || !header.kid) {
    throw new Error("Algoritmo JWT no soportado.");
  }

  const nowSec = Math.floor(Date.now() / 1000);
  if (payload.aud !== projectId) throw new Error("Proyecto Firebase no coincide.");
  if (payload.iss !== `https://securetoken.google.com/${projectId}`) {
    throw new Error("Emisor de token inválido.");
  }
  if (!payload.sub || typeof payload.sub !== "string") throw new Error("Token sin UID.");
  if (typeof payload.exp !== "number" || payload.exp <= nowSec) {
    throw new Error("La sesión expiró. Cierra y vuelve a iniciar sesión en Administrador.");
  }

  const jwk = await getGoogleJwk(header.kid);
  const cryptoKey = await crypto.subtle.importKey(
    "jwk",
    jwk,
    { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
    false,
    ["verify"]
  );

  const signingInput = new TextEncoder().encode(`${parts[0]}.${parts[1]}`);
  const signature = decodeBase64UrlToBytes(parts[2]);
  const valid = await crypto.subtle.verify(
    "RSASSA-PKCS1-v1_5",
    cryptoKey,
    signature,
    signingInput
  );

  if (!valid) throw new Error("Firma del token de Firebase inválida.");
  return payload;
}

async function getGoogleJwk(kid) {
  const now = Date.now();
  if (!cachedJwks || now - cachedJwksAt > 30 * 60 * 1000) {
    const res = await fetch(FIREBASE_JWKS_URL);
    if (!res.ok) throw new Error("No se pudieron obtener las llaves públicas de Google.");
    const data = await res.json();
    cachedJwks = data.keys || [];
    cachedJwksAt = now;
  }
  const match = cachedJwks.find((k) => k.kid === kid);
  if (!match) {
    cachedJwks = null;
    throw new Error("Llave pública (kid) no encontrada; reintenta.");
  }
  return match;
}

function decodeBase64UrlToString(str) {
  const bytes = decodeBase64UrlToBytes(str);
  return new TextDecoder().decode(bytes);
}

function decodeBase64UrlToBytes(str) {
  const padded = str.replace(/-/g, "+").replace(/_/g, "/") + "=".repeat((4 - (str.length % 4)) % 4);
  const binary = atob(padded);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) {
    bytes[i] = binary.charCodeAt(i);
  }
  return bytes;
}

function sanitizePathSegment(raw) {
  return raw.replace(/[^a-zA-Z0-9/_-]/g, "").replace(/^\/+|\/+$/g, "") || "announcements";
}

function extractSafeExtension(fileName, mimeType) {
  const dot = fileName.lastIndexOf(".");
  if (dot >= 0) {
    const ext = fileName.slice(dot).toLowerCase();
    if (/^\.[a-z0-9]{1,8}$/.test(ext)) return ext;
  }
  if (mimeType === "image/jpeg") return ".jpg";
  if (mimeType === "image/png") return ".png";
  if (mimeType === "image/webp") return ".webp";
  if (mimeType === "video/mp4") return ".mp4";
  if (mimeType === "video/webm") return ".webm";
  if (mimeType === "application/pdf") return ".pdf";
  return "";
}

function formatBytes(bytes) {
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${Math.round(bytes / 1024)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
}

function jsonResponse(obj, status, extraHeaders) {
  return new Response(JSON.stringify(obj), {
    status,
    headers: {
      "Content-Type": "application/json; charset=utf-8",
      ...extraHeaders,
    },
  });
}
