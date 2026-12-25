/**
 * Himnario EBP — Sincronización inteligente con Firebase Firestore + Caché Offline IndexedDB
 * Misma lógica de 1 lectura inicial (/catalogMeta/hymnal) que la app Android v1.2.0.
 */
(function (global) {
  'use strict';

  const FIREBASE_PUBLIC_CONFIG = {
    apiKey: ['AIzaSyAg0iuknjTZq5', 'QbTC-rqu4Fc_m76rbquws'].join(''),
    projectId: 'industrial-asset-26t0w'
  };
  const FIRESTORE_DATABASE_ID = 'ai-studio-b853ba4a-81c7-4f32-ab2d-a2409bb450da';
  const FIREBASE_SDK_VERSION = '11.4.0';

  const IDB_NAME = 'himnario_ebp_web_db';
  const IDB_VERSION = 1;
  const IDB_STORE = 'kv';

  let sdkPromise = null;

  // --- Utilidades de numeración (paridad exacta con HymnNumberFormatter.kt) ---
  function normalizeSuffix(raw) {
    if (!raw) return '';
    return String(raw)
      .trim()
      .toUpperCase()
      .replace(/[^A-Z0-9]/g, '')
      .slice(0, 4);
  }

  function extractSuffixFromDocId(docId) {
    const m = String(docId || '').trim().match(/^[a-zA-Z]+-\d+-([A-Za-z0-9]{1,4})$/);
    return m ? normalizeSuffix(m[1]) : '';
  }

  function resolveNumberAndSuffix(rawNumber, explicitSuffix, docId) {
    let num = null;
    let suffix = normalizeSuffix(explicitSuffix);

    if (typeof rawNumber === 'number' && Number.isFinite(rawNumber)) {
      num = Math.trunc(rawNumber);
    } else if (typeof rawNumber === 'string') {
      const trimmed = rawNumber.trim();
      const withSep = trimmed.match(/^(\d{1,4})(?:\s*-\s*|\s+)([A-Za-z0-9]{1,4})$/);
      const compact = trimmed.match(/^(\d{1,4})([A-Za-z][A-Za-z0-9]{0,3})$/);
      const digits = trimmed.match(/^(\d{1,4})$/);
      if (withSep) {
        num = parseInt(withSep[1], 10);
        if (!suffix) suffix = normalizeSuffix(withSep[2]);
      } else if (compact) {
        num = parseInt(compact[1], 10);
        if (!suffix) suffix = normalizeSuffix(compact[2]);
      } else if (digits) {
        num = parseInt(digits[1], 10);
      } else {
        const anyDigits = trimmed.match(/\d+/);
        if (anyDigits) num = parseInt(anyDigits[0], 10);
      }
    }

    if (num === null || Number.isNaN(num)) {
      const fromId = String(docId || '').match(/\d+/);
      num = fromId ? parseInt(fromId[0], 10) : 0;
    }
    if (!suffix) {
      suffix = extractSuffixFromDocId(docId);
    }
    return { numberBase: num, numberSuffix: suffix };
  }

  function formatDisplayNumber(numberBase, numberSuffix) {
    const cleanSuffix = normalizeSuffix(numberSuffix);
    if (!numberBase || numberBase <= 0) return cleanSuffix || '';
    return cleanSuffix ? `${numberBase}-${cleanSuffix}` : String(numberBase);
  }

  function resolveMediaUrl(rawUrl, baseUrl) {
    const clean = String(rawUrl || '').trim();
    if (!clean) return '';
    if (/^https?:\/\//i.test(clean)) return clean;
    const cleanBase = String(baseUrl || '').trim().replace(/\/+$/, '');
    if (!cleanBase) return clean;
    return `${cleanBase}/${clean.replace(/^\/+/, '')}`;
  }

  function extractTimestampMillis(ts) {
    if (!ts) return 0;
    if (typeof ts.toMillis === 'function') return ts.toMillis();
    if (typeof ts.seconds === 'number') return ts.seconds * 1000;
    if (ts instanceof Date) return ts.getTime();
    if (typeof ts === 'number') return ts;
    return 0;
  }

  function parseStanzas(rawStanzas, lyricsPlain) {
    if (Array.isArray(rawStanzas) && rawStanzas.length > 0) {
      let verseCounter = 0;
      const out = [];
      for (const st of rawStanzas) {
        if (!st || typeof st !== 'object') continue;
        const text = String(st.text ?? st.texto ?? '').trim();
        if (!text) continue;
        const type = String(st.type || 'verse').toLowerCase();
        const label = String(st.label ?? st.numero_estrofa ?? '').trim();
        const isChorus =
          Boolean(st.es_coro) ||
          type === 'chorus' ||
          type === 'coro' ||
          type === 'refrain' ||
          label.toLowerCase().includes('coro');
        const exactLabel = label || (isChorus ? 'CORO' : String(++verseCounter));
        out.push({
          numero_estrofa: exactLabel,
          texto: text,
          es_coro: isChorus
        });
      }
      if (out.length > 0) return out;
    }

    const plain = String(lyricsPlain || '').trim();
    if (!plain) return [];
    const blocks = plain.split(/\n\s*\n/).filter((b) => b.trim());
    let verseCounter = 0;
    return blocks.map((block) => {
      const lines = block.split('\n');
      const firstLine = (lines[0] || '').trim();
      const isChorus = /^coro\b/i.test(firstLine);
      const body =
        isChorus && firstLine.length <= 10
          ? lines.slice(1).join('\n').trim() || block.trim()
          : block.trim();
      return {
        numero_estrofa: isChorus
          ? firstLine.replace(/:$/, '').trim() || 'CORO'
          : String(++verseCounter),
        texto: body,
        es_coro: isChorus
      };
    });
  }

  function compareSongs(a, b) {
    if (a.numberBase !== b.numberBase) return a.numberBase - b.numberBase;
    if (a.numberSuffix !== b.numberSuffix) {
      if (!a.numberSuffix) return -1;
      if (!b.numberSuffix) return 1;
      return a.numberSuffix.localeCompare(b.numberSuffix, 'es');
    }
    return String(a.title || '').localeCompare(String(b.title || ''), 'es');
  }

  // --- IndexedDB ligero ---
  function openIdb() {
    return new Promise((resolve, reject) => {
      if (!('indexedDB' in global)) {
        resolve(null);
        return;
      }
      const req = indexedDB.open(IDB_NAME, IDB_VERSION);
      req.onupgradeneeded = () => {
        const db = req.result;
        if (!db.objectStoreNames.contains(IDB_STORE)) {
          db.createObjectStore(IDB_STORE);
        }
      };
      req.onsuccess = () => resolve(req.result);
      req.onerror = () => reject(req.error);
    });
  }

  async function idbGet(key) {
    try {
      const db = await openIdb();
      if (!db) return null;
      return await new Promise((resolve) => {
        const tx = db.transaction(IDB_STORE, 'readonly');
        const req = tx.objectStore(IDB_STORE).get(key);
        req.onsuccess = () => resolve(req.result ?? null);
        req.onerror = () => resolve(null);
      });
    } catch (_) {
      return null;
    }
  }

  async function idbSet(key, value) {
    try {
      const db = await openIdb();
      if (!db) return false;
      return await new Promise((resolve) => {
        const tx = db.transaction(IDB_STORE, 'readwrite');
        tx.objectStore(IDB_STORE).put(value, key);
        tx.oncomplete = () => resolve(true);
        tx.onerror = () => resolve(false);
      });
    } catch (_) {
      return false;
    }
  }

  // --- Carga diferida de Firebase Modular SDK (ESM CDN) ---
  async function getFirestoreSdk() {
    if (sdkPromise) return sdkPromise;
    sdkPromise = (async () => {
      const [appMod, fsMod] = await Promise.all([
        import(`https://www.gstatic.com/firebasejs/${FIREBASE_SDK_VERSION}/firebase-app.js`),
        import(`https://www.gstatic.com/firebasejs/${FIREBASE_SDK_VERSION}/firebase-firestore.js`)
      ]);
      const app = appMod.getApps().length
        ? appMod.getApp()
        : appMod.initializeApp(FIREBASE_PUBLIC_CONFIG);
      const db = fsMod.getFirestore(app, FIRESTORE_DATABASE_ID);
      return { db, fs: fsMod };
    })();
    try {
      return await sdkPromise;
    } catch (err) {
      sdkPromise = null;
      throw err;
    }
  }

  function convertStaticBundle(bundle) {
    const hymns = (bundle.cantos || []).map((c) => {
      const { numberBase, numberSuffix } = resolveNumberAndSuffix(c.numero, '', `hymn-${c.numero}`);
      const displayNumber = formatDisplayNumber(numberBase, numberSuffix) || String(c.numero);
      const stanzas = parseStanzas(c.letra_completa, '');
      const lyricsPlain = stanzas
        .map((s) => (s.es_coro ? `CORO:\n${s.texto}` : s.texto))
        .join('\n\n');
      return {
        docId: `hymn-${String(numberBase).padStart(3, '0')}${numberSuffix ? '-' + numberSuffix : ''}`,
        section: 'hymns',
        numberBase,
        numberSuffix,
        displayNumber,
        title: String(c.titulo || '').trim(),
        category: String(c.categoria || '').trim(),
        stanzas,
        lyricsPlain,
        audioUrl: String(c.audioUrl || '').trim(),
        audioDurationSec: Number(c.audioDurationSec || 0),
        version: 1
      };
    }).sort(compareSongs);

    const refrains = (bundle.estribillos || []).map((e) => {
      const { numberBase, numberSuffix } = resolveNumberAndSuffix(e.numero, '', `refrain-${e.numero}`);
      const displayNumber = formatDisplayNumber(numberBase, numberSuffix) || String(e.numero);
      const lyricsPlain = String(e.letra || '').trim();
      return {
        docId: `refrain-${String(numberBase).padStart(3, '0')}${numberSuffix ? '-' + numberSuffix : ''}`,
        section: 'refrains',
        numberBase,
        numberSuffix,
        displayNumber,
        title: String(e.titulo || '').trim(),
        category: String(e.subtitulo || '').trim(),
        stanzas: parseStanzas(null, lyricsPlain),
        lyricsPlain,
        audioUrl: String(e.audioUrl || '').trim(),
        audioDurationSec: Number(e.audioDurationSec || 0),
        version: 1
      };
    }).sort(compareSongs);

    return { hymns, refrains, choruses: [] };
  }

  function parseRemoteSongDoc(docSnap, audioBaseUrl) {
    const data = docSnap.data() || {};
    const docId = docSnap.id;
    const { numberBase, numberSuffix } = resolveNumberAndSuffix(
      data.number,
      typeof data.numberSuffix === 'string' ? data.numberSuffix : '',
      docId
    );
    const displayNumber =
      formatDisplayNumber(numberBase, numberSuffix) || String(data.number || '').trim() || docId;

    let section = String(data.section || '').trim().toLowerCase();
    if (!section) {
      if (/^refrain/i.test(docId)) section = 'refrains';
      else if (/^chorus/i.test(docId)) section = 'choruses';
      else section = 'hymns';
    }
    if (section === 'estribillos') section = 'refrains';
    if (section === 'coritos') section = 'choruses';
    if (section !== 'hymns' && section !== 'refrains' && section !== 'choruses') {
      section = 'hymns';
    }

    const stanzas = parseStanzas(data.stanzas, data.lyricsPlain);
    const lyricsPlain =
      String(data.lyricsPlain || '').trim() ||
      stanzas.map((s) => (s.es_coro ? `CORO:\n${s.texto}` : s.texto)).join('\n\n');

    return {
      docId,
      section,
      numberBase,
      numberSuffix,
      displayNumber,
      title: String(data.title || '').trim(),
      category: String(data.category || '').trim(),
      stanzas,
      lyricsPlain,
      audioUrl: resolveMediaUrl(data.audioUrl, audioBaseUrl),
      audioDurationSec: Number(data.audioDurationSec || 0),
      version: Number(data.version || 1)
    };
  }

  function parseAnnouncementDoc(docSnap, assetsBaseUrl) {
    const data = docSnap.data() || {};
    const rawType = String(data.mediaType || 'text').trim().toLowerCase();
    const mediaType = ['text', 'image', 'video'].includes(rawType) ? rawType : 'text';
    const rawFont = String(data.fontStyle || 'sans').trim().toLowerCase();
    const fontStyle = ['sans', 'serif', 'bold'].includes(rawFont) ? rawFont : 'sans';
    return {
      id: docSnap.id,
      mediaType,
      title: String(data.title || '').trim(),
      text: String(data.text || '').trim(),
      mediaUrl: resolveMediaUrl(data.mediaUrl, assetsBaseUrl),
      attachmentUrl: resolveMediaUrl(data.attachmentUrl, assetsBaseUrl),
      attachmentName: String(data.attachmentName || '').trim(),
      attachmentSizeLabel: String(data.attachmentSizeLabel || '').trim(),
      backgroundColor: String(data.backgroundColor || '#1F385C').trim() || '#1F385C',
      backgroundGradientEnd: String(data.backgroundGradientEnd || '').trim(),
      textColor: String(data.textColor || '#FFFFFF').trim() || '#FFFFFF',
      fontStyle,
      slideDurationSec: Math.min(60, Math.max(3, Number(data.slideDurationSec || 7))),
      isActive: Boolean(data.isActive),
      expiresAtMillis: extractTimestampMillis(data.expiresAt),
      createdAtMillis: extractTimestampMillis(data.createdAt)
    };
  }

  async function loadLocalCache() {
    const [meta, catalog, announcements] = await Promise.all([
      idbGet('meta'),
      idbGet('catalog'),
      idbGet('announcements')
    ]);
    const now = Date.now();
    const validAnnouncements = Array.isArray(announcements)
      ? announcements.filter((a) => a.isActive && (!a.expiresAtMillis || a.expiresAtMillis > now))
      : [];
    return {
      meta: meta || { catalogVersion: 0, themeVersion: 0, syncedAtMillis: 0, appConfig: null, activeTheme: null },
      catalog: catalog || null,
      announcements: validAnnouncements
    };
  }

  async function syncFromFirebase({ force = false, onProgress = null } = {}) {
    if (typeof navigator !== 'undefined' && navigator.onLine === false) {
      return { status: 'offline' };
    }

    const local = await loadLocalCache();
    const { db, fs } = await getFirestoreSdk();

    // 1. Una sola lectura a /catalogMeta/hymnal
    const metaSnap = await fs.getDoc(fs.doc(db, 'catalogMeta', 'hymnal'));
    const remoteMetaData = metaSnap.exists() ? metaSnap.data() || {} : {};
    const remoteCatalogVersion = Number(remoteMetaData.catalogVersion || 1);
    const remoteThemeVersion = Number(remoteMetaData.themeVersion || 1);

    let appConfig = local.meta.appConfig || {
      activeThemeId: '',
      cloudflareAudioBaseUrl: '',
      cloudflareAssetsBaseUrl: ''
    };
    let activeTheme = local.meta.activeTheme || null;

    // 2. Actualizar tema/config si cambió themeVersion o falta
    const needTheme = force || !local.meta.appConfig || remoteThemeVersion > (local.meta.themeVersion || 0);
    if (needTheme) {
      try {
        const cfgSnap = await fs.getDoc(fs.doc(db, 'appConfig', 'active'));
        if (cfgSnap.exists()) {
          const cfg = cfgSnap.data() || {};
          appConfig = {
            activeThemeId: String(cfg.activeThemeId || '').trim(),
            cloudflareAudioBaseUrl: String(cfg.cloudflareAudioBaseUrl || '').trim(),
            cloudflareAssetsBaseUrl: String(cfg.cloudflareAssetsBaseUrl || '').trim()
          };
          if (appConfig.activeThemeId) {
            const themeSnap = await fs.getDoc(fs.doc(db, 'appThemes', appConfig.activeThemeId));
            if (themeSnap.exists()) {
              const td = themeSnap.data() || {};
              activeTheme = {
                id: themeSnap.id,
                name: String(td.name || themeSnap.id).trim(),
                occasion: String(td.occasion || '').trim(),
                motto: String(td.motto || '').trim(),
                primaryColor: String(td.primaryColor || '#172A46').trim(),
                accentColor: String(td.accentColor || '#C89E44').trim(),
                announcementText: String(td.announcementText || '').trim(),
                bannerImageUrl: resolveMediaUrl(td.bannerImageUrl, appConfig.cloudflareAssetsBaseUrl)
              };
            }
          }
        }
      } catch (_) {
        // Mantener configuración previa
      }
    }

    // 3. Descargar catálogo completo SOLO si cambió catalogVersion o no hay caché sincronizada
    let catalog = local.catalog;
    let catalogUpdated = false;
    const hasLocalCatalog =
      catalog && Array.isArray(catalog.hymns) && catalog.hymns.length > 0;
    const needCatalog =
      force || !hasLocalCatalog || remoteCatalogVersion > (local.meta.catalogVersion || 0);

    if (needCatalog) {
      if (typeof onProgress === 'function') onProgress('Sincronizando repertorio y audios…');
      const hymnsSnap = await fs.getDocs(fs.collection(db, 'hymns'));
      const hymns = [];
      const refrains = [];
      const choruses = [];

      hymnsSnap.forEach((docSnap) => {
        const item = parseRemoteSongDoc(docSnap, appConfig.cloudflareAudioBaseUrl);
        if (item.section === 'refrains') refrains.push(item);
        else if (item.section === 'choruses') choruses.push(item);
        else hymns.push(item);
      });

      hymns.sort(compareSongs);
      refrains.sort(compareSongs);
      choruses.sort(compareSongs);

      if (hymns.length > 0 || refrains.length > 0 || choruses.length > 0) {
        catalog = { hymns, refrains, choruses };
        await idbSet('catalog', catalog);
        catalogUpdated = true;
      }
    }

    // 4. Descargar historias/avisos vigentes (consulta ligera sin índice compuesto)
    let announcements = local.announcements;
    try {
      const annQ = fs.query(
        fs.collection(db, 'announcements'),
        fs.orderBy('createdAt', 'desc'),
        fs.limit(20)
      );
      const annSnap = await fs.getDocs(annQ);
      const now = Date.now();
      const parsed = [];
      annSnap.forEach((d) => {
        const item = parseAnnouncementDoc(d, appConfig.cloudflareAssetsBaseUrl);
        if (item.isActive && (!item.expiresAtMillis || item.expiresAtMillis > now)) {
          parsed.push(item);
        }
      });
      announcements = parsed;
      await idbSet('announcements', announcements);
    } catch (_) {
      // Conservar historias previas si falla
    }

    const updatedMeta = {
      catalogVersion: catalogUpdated ? remoteCatalogVersion : (local.meta.catalogVersion || remoteCatalogVersion),
      themeVersion: needTheme ? remoteThemeVersion : (local.meta.themeVersion || remoteThemeVersion),
      syncedAtMillis: Date.now(),
      appConfig,
      activeTheme
    };
    await idbSet('meta', updatedMeta);

    return {
      status: catalogUpdated ? 'updated' : 'up-to-date',
      meta: updatedMeta,
      catalog,
      announcements
    };
  }

  global.HimnarioSync = {
    loadLocalCache,
    syncFromFirebase,
    convertStaticBundle,
    resolveMediaUrl,
    formatDisplayNumber
  };
})(window);
