(() => {
  'use strict';

  const STORAGE_KEYS = {
    FAVS: 'ebp_favorites_v1',
    HISTORY: 'ebp_history_v1',
    FONT_SIZE: 'ebp_font_size_v1',
    THEME_MODE: 'ebp_theme_mode_v1',
    PALETTE: 'ebp_palette_v1',
    SHARE_BG: 'ebp_share_bg_v1'
  };

  const FOOTER_LEGEND =
    'Himnario Cantar de Cantares - Iglesia del Dios Vivo Columna y Apoyo de la Verdad El Buen Pastor';

  const PALETTES = [
    {
      id: 'pergamino',
      name: 'Pergamino y Vino',
      sub: 'Tono clásico del himnario',
      lightDots: ['#FAF6ED', '#F3ECE0', '#7B2828'],
      darkDots: ['#0E1014', '#161920', '#E3A68F']
    },
    {
      id: 'azul',
      name: 'Azul Celestial',
      sub: 'Sereno con acentos zafiro',
      lightDots: ['#F3F7FC', '#E7EFF8', '#1C4E80'],
      darkDots: ['#0B121E', '#121C2C', '#8EC1F2']
    },
    {
      id: 'olivo',
      name: 'Verde Olivo',
      sub: 'Suave y natural para lectura',
      lightDots: ['#F4F7F1', '#E9EFE3', '#2E5A36'],
      darkDots: ['#0D140F', '#151F18', '#96D1A1']
    },
    {
      id: 'marfil',
      name: 'Marfil Dorado',
      sub: 'Luminoso con detalles en oro',
      lightDots: ['#FFFCF5', '#F7F0DE', '#7D5A12'],
      darkDots: ['#13110C', '#1D1A12', '#E7C46F']
    },
    {
      id: 'sepia',
      name: 'Sepia Cálido',
      sub: 'Descanso visual prolongado',
      lightDots: ['#F3E9D2', '#EADBC0', '#6E3F1D'],
      darkDots: ['#16110D', '#211A14', '#E0B187']
    }
  ];

  const SHARE_BACKGROUNDS = [
    {
      id: 'img_cielo',
      label: 'Cielo',
      imgSrc: './assets/img_share_bg_cielo.jpg',
      top: '#FAF4E6',
      bottom: '#F1DFC2',
      isDark: false,
      overlay: 'rgba(252, 248, 240, 0.56)',
      accent: '#7B2828',
      primaryText: '#231814',
      secondaryText: '#5C483D',
      coroBg: 'rgba(243, 228, 190, 0.62)'
    },
    {
      id: 'img_olivo',
      label: 'Olivo',
      imgSrc: './assets/img_share_bg_olivo.jpg',
      top: '#F6F3E8',
      bottom: '#E8E2CF',
      isDark: false,
      overlay: 'rgba(250, 246, 237, 0.45)',
      accent: '#2E5A36',
      primaryText: '#1B241C',
      secondaryText: '#4B5A4C',
      coroBg: 'rgba(225, 236, 219, 0.62)'
    },
    {
      id: 'img_santuario',
      label: 'Santuario',
      imgSrc: './assets/img_share_bg_santuario.jpg',
      top: '#2D1418',
      bottom: '#111018',
      isDark: true,
      overlay: 'rgba(18, 12, 16, 0.50)',
      accent: '#E6C36E',
      primaryText: '#FAF5EA',
      secondaryText: '#D8CBB8',
      coroBg: 'rgba(87, 34, 27, 0.48)'
    },
    {
      id: 'img_campo',
      label: 'Campo',
      imgSrc: './assets/img_share_bg_campo.jpg',
      top: '#FAF5E4',
      bottom: '#E7D6AC',
      isDark: false,
      overlay: 'rgba(252, 249, 241, 0.54)',
      accent: '#7D5A12',
      primaryText: '#211A10',
      secondaryText: '#5C4D36',
      coroBg: 'rgba(245, 234, 200, 0.62)'
    },
    {
      id: 'color_vino',
      label: 'Vino',
      imgSrc: null,
      top: '#7B2828',
      bottom: '#3E1010',
      isDark: true,
      overlay: null,
      accent: '#F3D88C',
      primaryText: '#FAF6ED',
      secondaryText: '#EADBC8',
      coroBg: 'rgba(255, 255, 255, 0.14)'
    },
    {
      id: 'color_pergamino',
      label: 'Pergamino',
      imgSrc: null,
      top: '#FAF6ED',
      bottom: '#EBDEC5',
      isDark: false,
      overlay: null,
      accent: '#7B2828',
      primaryText: '#1D1915',
      secondaryText: '#5D5347',
      coroBg: 'rgba(243, 228, 190, 0.72)'
    },
    {
      id: 'color_azul',
      label: 'Azul',
      imgSrc: null,
      top: '#1B436E',
      bottom: '#0D213A',
      isDark: true,
      overlay: null,
      accent: '#E8C872',
      primaryText: '#F4F8FC',
      secondaryText: '#CBD9E8',
      coroBg: 'rgba(255, 255, 255, 0.14)'
    },
    {
      id: 'color_olivo',
      label: 'Verde',
      imgSrc: null,
      top: '#2A4D31',
      bottom: '#152919',
      isDark: true,
      overlay: null,
      accent: '#E6C875',
      primaryText: '#F5F8F3',
      secondaryText: '#CFDDC9',
      coroBg: 'rgba(255, 255, 255, 0.14)'
    }
  ];

  const imageCache = new Map();

  const state = {
    bundle: null,
    cantos: [],
    estribillos: [],
    indexedCantos: [],
    activeTab: 'todos',
    query: '',
    favorites: new Set(),
    history: [],
    fontSize: 19,
    themeMode: 'system',
    palette: 'pergamino',
    readerItem: null,
    deferredPrompt: null,
    vocab: [],
    shareFormat: 'image',
    shareBgId: 'img_cielo',
    shareSelectedStanzas: new Set(),
    shareBlob: null,
    sharePreviewUrl: null
  };

  const els = {
    brandSubtitle: document.getElementById('brand-subtitle'),
    btnInstall: document.getElementById('btn-install'),
    btnTheme: document.getElementById('btn-theme'),
    btnPortada: document.getElementById('btn-portada'),
    searchWrap: document.getElementById('search-wrap'),
    searchInput: document.getElementById('search-input'),
    btnClearSearch: document.getElementById('btn-clear-search'),
    tabs: Array.from(document.querySelectorAll('.tab-pill')),
    favBadge: document.getElementById('fav-badge'),
    statusBanner: document.getElementById('status-banner'),
    loadingState: document.getElementById('loading-state'),
    contentArea: document.getElementById('content-area'),
    readerView: document.getElementById('reader-view'),
    readerBody: document.getElementById('reader-body'),
    readerKicker: document.getElementById('reader-kicker'),
    readerHeaderTitle: document.getElementById('reader-header-title'),
    readerNumberBadge: document.getElementById('reader-number-badge'),
    readerTitle: document.getElementById('reader-title'),
    readerSubtitle: document.getElementById('reader-subtitle'),
    readerStanzas: document.getElementById('reader-stanzas'),
    btnReaderBack: document.getElementById('btn-reader-back'),
    btnReaderFav: document.getElementById('btn-reader-fav'),
    btnReaderTheme: document.getElementById('btn-reader-theme'),
    btnReaderShare: document.getElementById('btn-reader-share'),
    btnWhatsapp: document.getElementById('btn-whatsapp'),
    btnPrevItem: document.getElementById('btn-prev-item'),
    btnNextItem: document.getElementById('btn-next-item'),
    btnFontDec: document.getElementById('btn-font-dec'),
    btnFontInc: document.getElementById('btn-font-inc'),
    fontSizeValue: document.getElementById('font-size-value'),
    portadaView: document.getElementById('portada-view'),
    btnPortadaBack: document.getElementById('btn-portada-back'),
    portadaContent: document.getElementById('portada-content'),
    offlinePill: document.getElementById('offline-pill'),
    shareSheet: document.getElementById('share-sheet'),
    shareSheetTitle: document.getElementById('share-sheet-title'),
    btnCloseShare: document.getElementById('btn-close-share'),
    shareModeImage: document.getElementById('share-mode-image'),
    shareModeText: document.getElementById('share-mode-text'),
    shareImagePane: document.getElementById('share-image-pane'),
    shareTextPane: document.getElementById('share-text-pane'),
    shareBgList: document.getElementById('share-bg-list'),
    shareStanzaWrap: document.getElementById('share-stanza-wrap'),
    shareStanzaList: document.getElementById('share-stanza-list'),
    sharePreviewImg: document.getElementById('share-preview-img'),
    shareTextPreview: document.getElementById('share-text-preview'),
    btnDownloadImg: document.getElementById('btn-download-img'),
    btnSendImg: document.getElementById('btn-send-img'),
    btnSendText: document.getElementById('btn-send-text'),
    btnSendWaText: document.getElementById('btn-send-wa-text'),
    themeSheet: document.getElementById('theme-sheet'),
    btnCloseTheme: document.getElementById('btn-close-theme'),
    themeModeBtns: Array.from(document.querySelectorAll('[data-theme-mode]')),
    paletteList: document.getElementById('palette-list'),
    themeFontVal: document.getElementById('theme-font-val'),
    themeFontSample: document.getElementById('theme-font-sample'),
    btnThemeFontDec: document.getElementById('btn-theme-font-dec'),
    btnThemeFontInc: document.getElementById('btn-theme-font-inc')
  };

  function escapeHtml(str) {
    return String(str ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function normalizeText(str) {
    return String(str ?? '')
      .toLowerCase()
      .normalize('NFD')
      .replace(/[\u0300-\u036f]/g, '')
      .replace(/[¡!¿?.,;:()«»"“”'’/\-]/g, ' ')
      .replace(/\s+/g, ' ')
      .trim();
  }

  function isEffectiveDark() {
    if (state.themeMode === 'dark') return true;
    if (state.themeMode === 'light') return false;
    return window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches;
  }

  function loadPreferences() {
    try {
      const savedFavs = JSON.parse(localStorage.getItem(STORAGE_KEYS.FAVS) || '[]');
      if (Array.isArray(savedFavs)) {
        state.favorites = new Set(savedFavs.map(String));
      }
      const savedHist = JSON.parse(localStorage.getItem(STORAGE_KEYS.HISTORY) || '[]');
      if (Array.isArray(savedHist)) {
        state.history = savedHist.slice(0, 50);
      }
      const savedFont = parseInt(localStorage.getItem(STORAGE_KEYS.FONT_SIZE) || '19', 10);
      if (!Number.isNaN(savedFont) && savedFont >= 14 && savedFont <= 32) {
        state.fontSize = savedFont;
      }
      const savedMode = localStorage.getItem(STORAGE_KEYS.THEME_MODE);
      if (savedMode === 'system' || savedMode === 'light' || savedMode === 'dark') {
        state.themeMode = savedMode;
      }
      const savedPalette = localStorage.getItem(STORAGE_KEYS.PALETTE);
      if (PALETTES.some((p) => p.id === savedPalette)) {
        state.palette = savedPalette;
      }
      const savedShareBg = localStorage.getItem(STORAGE_KEYS.SHARE_BG);
      if (SHARE_BACKGROUNDS.some((b) => b.id === savedShareBg)) {
        state.shareBgId = savedShareBg;
      }
    } catch (_) {}

    applyTheme();
    updateFavBadge();
    updateFontDisplay();
  }

  function saveFavorites() {
    try {
      localStorage.setItem(STORAGE_KEYS.FAVS, JSON.stringify(Array.from(state.favorites)));
    } catch (_) {}
    updateFavBadge();
  }

  function saveHistory() {
    try {
      localStorage.setItem(STORAGE_KEYS.HISTORY, JSON.stringify(state.history.slice(0, 50)));
    } catch (_) {}
  }

  function applyTheme() {
    const isDark = isEffectiveDark();
    document.documentElement.classList.toggle('dark', isDark);
    if (state.palette === 'pergamino') {
      document.documentElement.removeAttribute('data-palette');
    } else {
      document.documentElement.setAttribute('data-palette', state.palette);
    }
    const metaTheme = document.querySelector('meta[name="theme-color"]');
    if (metaTheme) {
      metaTheme.setAttribute('content', isDark ? '#161920' : '#7B2828');
    }
  }

  function setThemeMode(mode) {
    state.themeMode = mode;
    try {
      localStorage.setItem(STORAGE_KEYS.THEME_MODE, mode);
    } catch (_) {}
    applyTheme();
    renderThemeSheetControls();
  }

  function setPalette(paletteId) {
    state.palette = paletteId;
    try {
      localStorage.setItem(STORAGE_KEYS.PALETTE, paletteId);
    } catch (_) {}
    applyTheme();
    renderThemeSheetControls();
  }

  function updateFavBadge() {
    const count = state.favorites.size;
    els.favBadge.textContent = String(count);
    els.favBadge.classList.toggle('hidden', count === 0);
  }

  function updateFontDisplay() {
    els.fontSizeValue.textContent = String(state.fontSize);
    els.readerStanzas.style.fontSize = `${state.fontSize}px`;
    if (els.themeFontVal) {
      els.themeFontVal.textContent = `${state.fontSize} px`;
    }
    if (els.themeFontSample) {
      els.themeFontSample.style.fontSize = `${state.fontSize}px`;
    }
  }

  function changeFontSize(delta) {
    state.fontSize = Math.max(14, Math.min(32, state.fontSize + delta));
    try {
      localStorage.setItem(STORAGE_KEYS.FONT_SIZE, String(state.fontSize));
    } catch (_) {}
    updateFontDisplay();
  }

  function openThemeSheet() {
    renderThemeSheetControls();
    els.themeSheet.classList.remove('hidden');
  }

  function closeThemeSheet() {
    els.themeSheet.classList.add('hidden');
  }

  function renderThemeSheetControls() {
    els.themeModeBtns.forEach((btn) => {
      btn.classList.toggle('active', btn.dataset.themeMode === state.themeMode);
    });
    const dark = isEffectiveDark();
    els.paletteList.innerHTML = PALETTES.map((p) => {
      const dots = dark ? p.darkDots : p.lightDots;
      const isSelected = p.id === state.palette;
      return `
        <button class="palette-card ${isSelected ? 'active' : ''}" type="button" data-select-palette="${escapeHtml(p.id)}">
          <span class="palette-dots">
            <span class="palette-dot" style="background:${dots[0]}"></span>
            <span class="palette-dot" style="background:${dots[1]}"></span>
            <span class="palette-dot" style="background:${dots[2]}"></span>
          </span>
          <span class="palette-info">
            <span class="palette-name">${escapeHtml(p.name)}</span>
            <span class="palette-sub">${escapeHtml(p.sub)}</span>
          </span>
          <span>${isSelected ? '✓' : ''}</span>
        </button>
      `;
    }).join('');
    updateFontDisplay();
  }

  function buildSearchIndex() {
    const vocabSet = new Set();
    state.indexedCantos = state.cantos.map((canto) => {
      const fullLyrics = (canto.letra_completa || []).map((s) => s.texto || '').join('\n');
      const normTitle = normalizeText(canto.titulo);
      const normLyrics = normalizeText(fullLyrics);
      const normTags = normalizeText((canto.tags || []).join(' '));
      for (const word of `${normTitle} ${normLyrics}`.split(' ')) {
        if (word.length >= 4) vocabSet.add(word);
      }
      return {
        canto,
        numeroStr: String(canto.numero),
        fullLyrics,
        normTitle,
        normLyrics,
        normTags,
        combined: `${String(canto.numero)} ${normTitle} ${normLyrics} ${normTags}`
      };
    });
    state.vocab = Array.from(vocabSet);
  }

  function levenshtein(a, b) {
    if (Math.abs(a.length - b.length) > 2) return 99;
    const dp = Array.from({ length: a.length + 1 }, (_, i) => [i]);
    for (let j = 0; j <= b.length; j++) dp[0][j] = j;
    for (let i = 1; i <= a.length; i++) {
      for (let j = 1; j <= b.length; j++) {
        const cost = a[i - 1] === b[j - 1] ? 0 : 1;
        dp[i][j] = Math.min(
          dp[i - 1][j] + 1,
          dp[i][j - 1] + 1,
          dp[i - 1][j - 1] + cost
        );
      }
    }
    return dp[a.length][b.length];
  }

  function findSuggestion(rawQuery) {
    const terms = normalizeText(rawQuery).split(' ').filter((w) => w.length >= 4);
    if (terms.length === 0) return null;
    const target = terms[terms.length - 1];
    let bestWord = null;
    let bestDist = 3;
    for (const candidate of state.vocab) {
      if (Math.abs(candidate.length - target.length) > 2) continue;
      const dist = levenshtein(target, candidate);
      if (dist > 0 && dist < bestDist) {
        bestDist = dist;
        bestWord = candidate;
      }
    }
    return bestWord;
  }

  function highlightMatches(rawText, queryTerms) {
    const safe = escapeHtml(rawText);
    if (!queryTerms.length) return safe;
    const accents = {
      a: '[aáàä]',
      e: '[eéèë]',
      i: '[iíìï]',
      o: '[oóòö]',
      u: '[uúùü]',
      n: '[nñ]'
    };
    const patterns = queryTerms
      .filter((t) => t.length >= 1)
      .map((term) =>
        term
          .split('')
          .map((ch) => accents[ch] || ch.replace(/[.*+?^${}()|[\]\\]/g, '\\$&'))
          .join('')
      );
    if (!patterns.length) return safe;
    const regex = new RegExp(`(${patterns.join('|')})`, 'gi');
    return safe.replace(regex, '<mark>$1</mark>');
  }

  function extractSnippet(fullLyrics, queryTerms) {
    const lines = fullLyrics.split('\n').map((l) => l.trim()).filter(Boolean);
    if (!queryTerms.length) {
      return lines.slice(0, 2).join(' / ');
    }
    for (const line of lines) {
      const norm = normalizeText(line);
      if (queryTerms.some((t) => norm.includes(t))) {
        return line;
      }
    }
    return lines.slice(0, 2).join(' / ');
  }

  function searchCantos(rawQuery) {
    const norm = normalizeText(rawQuery);
    if (!norm) {
      return state.indexedCantos.map((entry) => ({
        canto: entry.canto,
        snippet: extractSnippet(entry.fullLyrics, []),
        terms: []
      }));
    }
    const terms = norm.split(' ').filter(Boolean);
    const results = [];

    for (const entry of state.indexedCantos) {
      let score = 0;
      if (entry.numeroStr === norm) {
        score += 1000;
      } else if (entry.numeroStr.startsWith(norm)) {
        score += 450;
      }

      const allMatch = terms.every((t) => entry.combined.includes(t));
      if (!allMatch) continue;

      if (entry.normTitle.includes(norm)) score += 300;
      for (const t of terms) {
        if (entry.normTitle.includes(t)) score += 60;
        if (entry.normLyrics.includes(t)) score += 20;
        if (entry.normTags.includes(t)) score += 10;
      }

      results.push({
        canto: entry.canto,
        snippet: extractSnippet(entry.fullLyrics, terms),
        terms,
        score
      });
    }

    results.sort((a, b) => b.score - a.score || (Number(a.canto.numero) - Number(b.canto.numero)));
    return results;
  }

  function toggleFavorite(numeroStr, event) {
    if (event) event.stopPropagation();
    if (state.favorites.has(numeroStr)) {
      state.favorites.delete(numeroStr);
    } else {
      state.favorites.add(numeroStr);
    }
    saveFavorites();
    if (state.readerItem && state.readerItem.type === 'canto' && String(state.readerItem.data.numero) === numeroStr) {
      els.btnReaderFav.textContent = state.favorites.has(numeroStr) ? '★' : '☆';
    }
    renderContent();
  }

  function recordHistory(type, numero, titulo) {
    const key = `${type}:${numero}`;
    state.history = state.history.filter((item) => `${item.type}:${item.numero}` !== key);
    state.history.unshift({
      type,
      numero: String(numero),
      titulo,
      timestamp: Date.now()
    });
    state.history = state.history.slice(0, 50);
    saveHistory();
  }

  function renderCantoCards(items, emptyMessage) {
    if (!items.length) {
      els.contentArea.innerHTML = `<div class="empty-state"><p>${escapeHtml(emptyMessage)}</p></div>`;
      return;
    }

    const html = items.slice(0, 650).map(({ canto, snippet, terms }) => {
      const num = String(canto.numero);
      const isFav = state.favorites.has(num);
      return `
        <div class="hymn-card" role="button" tabindex="0" data-open-canto="${escapeHtml(num)}">
          <div class="num-badge">${escapeHtml(num)}</div>
          <div class="hymn-info">
            <h3 class="hymn-title">${highlightMatches(canto.titulo, terms || [])}</h3>
            <p class="hymn-snippet">${highlightMatches(snippet || '', terms || [])}</p>
          </div>
          <button
            class="fav-inline-btn ${isFav ? 'is-fav' : ''}"
            type="button"
            data-toggle-fav="${escapeHtml(num)}"
            aria-label="${isFav ? 'Quitar de favoritos' : 'Guardar en favoritos'}"
          >${isFav ? '★' : '☆'}</button>
        </div>
      `;
    }).join('');

    els.contentArea.innerHTML = html;
  }

  function renderEstribillos() {
    if (!state.estribillos.length) {
      els.contentArea.innerHTML = `<div class="empty-state"><p>No hay estribillos cargados.</p></div>`;
      return;
    }

    const colofon = state.bundle?.informacion_inicial?.colofon_estribillos || '';
    const cardsHtml = state.estribillos.map((est) => {
      const firstLines = String(est.letra || '').split('\n').slice(0, 2).join(' / ');
      return `
        <div class="hymn-card" role="button" tabindex="0" data-open-estribillo="${escapeHtml(est.numero)}">
          <div class="num-badge gold">${escapeHtml(est.numero)}</div>
          <div class="hymn-info">
            <h3 class="hymn-title">${escapeHtml(est.titulo)}</h3>
            <p class="hymn-snippet">${escapeHtml(firstLines)}</p>
          </div>
        </div>
      `;
    }).join('');

    const colofonHtml = colofon
      ? `<div class="colofon-card">${escapeHtml(colofon)}</div>`
      : '';

    els.contentArea.innerHTML = `
      <div class="section-header-row">
        <span class="section-caption">26 Estribillos (Coritos del repertorio)</span>
      </div>
      ${cardsHtml}
      ${colofonHtml}
    `;
  }

  function renderHistorial() {
    if (!state.history.length) {
      els.contentArea.innerHTML = `
        <div class="empty-state">
          <p>Aún no has abierto ningún canto.<br />Aquí aparecerán los últimos 50 cantos consultados.</p>
        </div>
      `;
      return;
    }

    const rows = state.history.map((item) => {
      const dateText = new Date(item.timestamp).toLocaleString('es-MX', {
        month: 'short',
        day: 'numeric',
        hour: '2-digit',
        minute: '2-digit'
      });
      const attr = item.type === 'estribillo'
        ? `data-open-estribillo="${escapeHtml(item.numero)}"`
        : `data-open-canto="${escapeHtml(item.numero)}"`;
      const badgeClass = item.type === 'estribillo' ? 'num-badge gold' : 'num-badge';
      const label = item.type === 'estribillo' ? `Estribillo · ${dateText}` : `Canto · ${dateText}`;
      return `
        <div class="hymn-card" role="button" tabindex="0" ${attr}>
          <div class="${badgeClass}">${escapeHtml(item.numero)}</div>
          <div class="hymn-info">
            <h3 class="hymn-title">${escapeHtml(item.titulo)}</h3>
            <p class="hymn-snippet">${escapeHtml(label)}</p>
          </div>
        </div>
      `;
    }).join('');

    els.contentArea.innerHTML = `
      <div class="section-header-row">
        <span class="section-caption">Últimos ${state.history.length} cantos abiertos</span>
        <button id="btn-clear-history" class="text-action-btn" type="button">Limpiar historial</button>
      </div>
      ${rows}
    `;

    const clearBtn = document.getElementById('btn-clear-history');
    if (clearBtn) {
      clearBtn.addEventListener('click', () => {
        state.history = [];
        saveHistory();
        renderContent();
      });
    }
  }

  function renderPrincipios() {
    const info = state.bundle?.informacion_inicial;
    if (!info) {
      els.contentArea.innerHTML = `<div class="empty-state"><p>Información inicial no disponible.</p></div>`;
      return;
    }

    const zonasHtml = (info.zonas || []).map((z) => `
      <div class="zona-item">
        <span class="zona-num">${escapeHtml(z.numero)}</span>
        <span>${escapeHtml(z.nombre)}</span>
      </div>
    `).join('');

    const doctrinalHtml = (info.secciones_doctrinales || []).map((sec) => `
      <article class="info-card">
        <h3>${escapeHtml(sec.titulo)}</h3>
        <div style="white-space: pre-line;">${escapeHtml(sec.contenido)}</div>
      </article>
    `).join('');

    els.contentArea.innerHTML = `
      <div class="jump-chips">
        <button class="jump-chip" type="button" data-jump="sec-portada">Portada</button>
        <button class="jump-chip" type="button" data-jump="sec-alabanza">Alabanza</button>
        <button class="jump-chip" type="button" data-jump="sec-directorio">Directorio (${(info.zonas || []).length} Zonas)</button>
        <button class="jump-chip" type="button" data-jump="sec-doctrina">Principios EBP</button>
      </div>

      <article id="sec-portada" class="info-card hero">
        <h2>${escapeHtml(info.titulo_oficial)}</h2>
        <img src="./assets/templo_mayor.jpg" alt="${escapeHtml(info.templo_nombre)}" class="templo-img" />
        <p><strong>${escapeHtml(info.templo_nombre)}</strong></p>
        <p style="font-style: italic; color: var(--muted);">${escapeHtml(info.templo_cita)}</p>
      </article>

      <article id="sec-alabanza" class="info-card">
        <h3>Propósito de la Alabanza</h3>
        <p>${escapeHtml(info.proposito_alabanza)}</p>
        <div class="quote-box">${escapeHtml(info.alabanza_cita_texto)}</div>
        <p style="font-size: 13px; color: var(--primary); font-weight: 700;">${escapeHtml(info.alabanza_cita_referencia)}</p>
      </article>

      <article id="sec-directorio" class="info-card">
        <h3>${escapeHtml(info.directorio_titulo)}</h3>
        <div class="zonas-grid">${zonasHtml}</div>
      </article>

      <div id="sec-doctrina" style="display: flex; flex-direction: column; gap: 10px;">
        ${doctrinalHtml}
      </div>
    `;

    els.contentArea.querySelectorAll('[data-jump]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const target = document.getElementById(btn.dataset.jump);
        if (target) target.scrollIntoView({ behavior: 'smooth', block: 'start' });
      });
    });
  }

  function renderContent() {
    if (!state.bundle) return;
    els.loadingState.classList.add('hidden');
    els.statusBanner.classList.add('hidden');
    els.statusBanner.innerHTML = '';

    const showSearch = state.activeTab === 'todos' || state.activeTab === 'favoritos';
    els.searchWrap.classList.toggle('hidden', !showSearch);

    if (state.activeTab === 'estribillos') {
      renderEstribillos();
      return;
    }
    if (state.activeTab === 'historial') {
      renderHistorial();
      return;
    }
    if (state.activeTab === 'principios') {
      renderPrincipios();
      return;
    }

    let results = searchCantos(state.query);
    if (state.activeTab === 'favoritos') {
      results = results.filter((r) => state.favorites.has(String(r.canto.numero)));
    }

    if (state.query.trim() && results.length === 0) {
      const suggestion = findSuggestion(state.query);
      if (suggestion) {
        els.statusBanner.classList.remove('hidden');
        els.statusBanner.innerHTML = `
          No se encontraron coincidencias exactas. ¿Quisiste decir
          <button type="button" class="suggestion-link" id="btn-apply-suggestion">${escapeHtml(suggestion)}</button>?
        `;
        const sugBtn = document.getElementById('btn-apply-suggestion');
        if (sugBtn) {
          sugBtn.addEventListener('click', () => {
            els.searchInput.value = suggestion;
            state.query = suggestion;
            els.btnClearSearch.classList.remove('hidden');
            renderContent();
          });
        }
      }
    }

    const emptyMsg = state.activeTab === 'favoritos'
      ? (state.query ? 'Ningún favorito coincide con tu búsqueda.' : 'Aún no tienes cantos favoritos. Toca la estrella ☆ en cualquier canto para guardarlo.')
      : 'No se encontraron cantos con esa búsqueda.';

    renderCantoCards(results, emptyMsg);
  }

  function openCanto(numeroStr, updateHash = true) {
    const idx = state.cantos.findIndex((c) => String(c.numero) === String(numeroStr));
    if (idx === -1) return;
    const canto = state.cantos[idx];
    state.readerItem = { type: 'canto', data: canto, index: idx };
    recordHistory('canto', canto.numero, canto.titulo);

    els.readerView.classList.remove('hidden', 'distraction-free');
    els.readerKicker.textContent = `CANTO ${canto.numero}`;
    els.readerHeaderTitle.textContent = canto.titulo;
    els.readerNumberBadge.textContent = `Canto N.º ${canto.numero}`;
    els.readerTitle.textContent = canto.titulo;
    els.readerSubtitle.classList.add('hidden');
    els.btnReaderFav.classList.remove('hidden');
    els.btnReaderFav.textContent = state.favorites.has(String(canto.numero)) ? '★' : '☆';

    els.readerStanzas.innerHTML = (canto.letra_completa || []).map((st) => {
      const label = st.es_coro ? 'Coro' : `Estrofa ${st.numero_estrofa}`;
      return `
        <div class="stanza-block ${st.es_coro ? 'coro' : ''}">
          <span class="stanza-label">${escapeHtml(label)}</span>
          <div>${escapeHtml(st.texto)}</div>
        </div>
      `;
    }).join('');

    els.btnPrevItem.disabled = idx <= 0;
    els.btnNextItem.disabled = idx >= state.cantos.length - 1;
    els.readerBody.scrollTop = 0;

    if (updateHash) {
      history.pushState({ view: 'canto', id: String(canto.numero) }, '', `#canto/${canto.numero}`);
    }
  }

  function openEstribillo(numeroStr, updateHash = true) {
    const idx = state.estribillos.findIndex((e) => String(e.numero) === String(numeroStr));
    if (idx === -1) return;
    const est = state.estribillos[idx];
    state.readerItem = { type: 'estribillo', data: est, index: idx };
    recordHistory('estribillo', est.numero, est.titulo);

    els.readerView.classList.remove('hidden', 'distraction-free');
    els.readerKicker.textContent = `ESTRIBILLO ${est.numero}`;
    els.readerHeaderTitle.textContent = est.titulo;
    els.readerNumberBadge.textContent = `Estribillo N.º ${est.numero}`;
    els.readerTitle.textContent = est.titulo;
    if (est.subtitulo) {
      els.readerSubtitle.textContent = est.subtitulo;
      els.readerSubtitle.classList.remove('hidden');
    } else {
      els.readerSubtitle.classList.add('hidden');
    }
    els.btnReaderFav.classList.add('hidden');

    els.readerStanzas.innerHTML = `
      <div class="stanza-block">${escapeHtml(est.letra)}</div>
    `;

    els.btnPrevItem.disabled = idx <= 0;
    els.btnNextItem.disabled = idx >= state.estribillos.length - 1;
    els.readerBody.scrollTop = 0;

    if (updateHash) {
      history.pushState({ view: 'estribillo', id: String(est.numero) }, '', `#estribillo/${est.numero}`);
    }
  }

  function closeReader(fromPopstate = false) {
    els.readerView.classList.add('hidden');
    state.readerItem = null;
    if (!fromPopstate && location.hash) {
      history.back();
    }
    if (state.activeTab === 'historial') {
      renderContent();
    }
  }

  /* ===================== SHARE IMAGE RENDERER ===================== */
  function loadImageAsset(src) {
    if (!src) return Promise.resolve(null);
    if (imageCache.has(src)) return imageCache.get(src);
    const p = new Promise((resolve) => {
      const img = new Image();
      img.onload = () => resolve(img);
      img.onerror = () => resolve(null);
      img.src = src;
    });
    imageCache.set(src, p);
    return p;
  }

  function wrapLines(ctx, text, maxWidth) {
    const out = [];
    for (const rawLine of String(text || '').split('\n')) {
      const words = rawLine.trim().split(/\s+/).filter(Boolean);
      if (!words.length) {
        out.push('');
        continue;
      }
      let current = words[0];
      for (let i = 1; i < words.length; i++) {
        const test = `${current} ${words[i]}`;
        if (ctx.measureText(test).width <= maxWidth) {
          current = test;
        } else {
          out.push(current);
          current = words[i];
        }
      }
      out.push(current);
    }
    return out;
  }

  function drawRoundedRect(ctx, x, y, w, h, r) {
    ctx.beginPath();
    ctx.moveTo(x + r, y);
    ctx.arcTo(x + w, y, x + w, y + h, r);
    ctx.arcTo(x + w, y + h, x, y + h, r);
    ctx.arcTo(x, y + h, x, y, r);
    ctx.arcTo(x, y, x + w, y, r);
    ctx.closePath();
  }

  function buildShareCardModel() {
    if (!state.readerItem) return null;
    if (state.readerItem.type === 'estribillo') {
      const est = state.readerItem.data;
      const blocks = String(est.letra || '')
        .split('\n\n')
        .map((s) => s.trim())
        .filter(Boolean)
        .map((text) => ({ label: '', text, isCoro: false }));
      return {
        badge: `Estribillo ${est.numero}`,
        title: est.titulo,
        subtitle: est.subtitulo || '',
        sections: blocks,
        slug: `estribillo_${est.numero}`
      };
    }

    const c = state.readerItem.data;
    const all = c.letra_completa || [];
    const chosen = state.shareSelectedStanzas.size === 0
      ? all
      : all.filter((_, idx) => state.shareSelectedStanzas.has(idx));
    return {
      badge: `Canto ${c.numero}`,
      title: c.titulo,
      subtitle: '',
      sections: (chosen.length ? chosen : all).map((st) => ({
        label: st.es_coro ? 'CORO' : `Estrofa ${st.numero_estrofa}`,
        text: (st.texto || '').trim(),
        isCoro: Boolean(st.es_coro)
      })),
      slug: `canto_${String(c.numero).replace(/\s+/g, '_')}`
    };
  }

  async function renderSharePreview() {
    const model = buildShareCardModel();
    if (!model) return;

    const style = SHARE_BACKGROUNDS.find((b) => b.id === state.shareBgId) || SHARE_BACKGROUNDS[0];
    const [bgImg, logoImg] = await Promise.all([
      loadImageAsset(style.imgSrc),
      loadImageAsset('./assets/logo_ebp.png')
    ]);

    const W = 1080;
    const padX = 76;
    const contentW = W - padX * 2;
    const logoW = 112;
    const logoH = 165;
    const titleMaxW = contentW - logoW - 36;

    const totalChars = model.sections.reduce((acc, s) => acc + s.text.length, 0);
    const bodySize =
      totalChars > 1400 || model.sections.length >= 7 ? 30 :
      totalChars > 950 || model.sections.length >= 5 ? 33 :
      totalChars > 550 || model.sections.length >= 3 ? 36 : 40;
    const lineHeight = Math.round(bodySize * 1.38);
    const titleSize = model.title.length > 36 ? 44 : 50;

    const measureCanvas = document.createElement('canvas');
    const mctx = measureCanvas.getContext('2d');

    mctx.font = `bold ${titleSize}px Georgia, serif`;
    const titleLines = wrapLines(mctx, model.title, titleMaxW);
    const titleLineH = Math.round(titleSize * 1.2);

    mctx.font = 'italic 26px sans-serif';
    const subtitleLines = model.subtitle ? wrapLines(mctx, model.subtitle, titleMaxW) : [];

    mctx.font = '21px sans-serif';
    const footerLines = wrapLines(mctx, FOOTER_LEGEND, contentW);

    const measuredSections = model.sections.map((sec) => {
      const innerPadX = sec.isCoro ? 28 : 0;
      const innerPadY = sec.isCoro ? 22 : 0;
      mctx.font = `${sec.isCoro ? 'italic ' : ''}${bodySize}px Georgia, serif`;
      const lines = wrapLines(mctx, sec.text, contentW - innerPadX * 2);
      const labelH = sec.label ? 34 : 0;
      const height = innerPadY * 2 + labelH + lines.length * lineHeight;
      return { sec, lines, height, innerPadX, innerPadY };
    });

    const badgeH = 52;
    const headerTextH =
      badgeH + 18 + titleLines.length * titleLineH + (subtitleLines.length ? subtitleLines.length * 32 + 10 : 0);
    const headerBlockH = Math.max(headerTextH, logoH);
    const sectionGap = 30;
    const allSectionsH =
      measuredSections.reduce((sum, x) => sum + x.height, 0) +
      Math.max(0, measuredSections.length - 1) * sectionGap;

    const topMargin = 72;
    const dividerGapTop = 34;
    const dividerGapBottom = 38;
    const bottomMargin = 56;
    const footerBlockH = 48 + 24 + footerLines.length * 28 + bottomMargin;

    const H = Math.max(
      1350,
      topMargin + headerBlockH + dividerGapTop + 3 + dividerGapBottom + allSectionsH + footerBlockH
    );

    const canvas = document.createElement('canvas');
    canvas.width = W;
    canvas.height = H;
    const ctx = canvas.getContext('2d');

    // 1. Background image or gradient
    if (bgImg) {
      const scale = Math.max(W / bgImg.width, H / bgImg.height);
      const sw = bgImg.width * scale;
      const sh = bgImg.height * scale;
      ctx.drawImage(bgImg, (W - sw) / 2, (H - sh) / 2, sw, sh);
      if (style.overlay) {
        ctx.fillStyle = style.overlay;
        ctx.fillRect(0, 0, W, H);
      }
    } else {
      const grad = ctx.createLinearGradient(0, 0, 0, H);
      grad.addColorStop(0, style.top);
      grad.addColorStop(1, style.bottom);
      ctx.fillStyle = grad;
      ctx.fillRect(0, 0, W, H);
    }

    // 2. Subtle border frame
    ctx.save();
    ctx.globalAlpha = style.isDark ? 0.42 : 0.34;
    ctx.strokeStyle = style.accent;
    ctx.lineWidth = 2.5;
    drawRoundedRect(ctx, 28, 28, W - 56, H - 56, 28);
    ctx.stroke();
    ctx.restore();

    // 3. Top-right corner logo
    if (logoImg) {
      const lx = W - padX - logoW;
      const ly = topMargin;
      if (style.isDark) {
        ctx.save();
        ctx.fillStyle = 'rgba(250, 246, 237, 0.92)';
        drawRoundedRect(ctx, lx - 12, ly - 12, logoW + 24, logoH + 24, 20);
        ctx.fill();
        ctx.restore();
      }
      ctx.drawImage(logoImg, lx, ly, logoW, logoH);
    }

    // 4. Header: Badge + Title
    let cursorY = topMargin;
    ctx.font = 'bold 26px sans-serif';
    const badgeTextW = ctx.measureText(model.badge).width;
    ctx.fillStyle = style.accent;
    drawRoundedRect(ctx, padX, cursorY, badgeTextW + 44, badgeH, 14);
    ctx.fill();

    ctx.fillStyle = style.isDark ? '#1D1610' : '#FFFFFF';
    ctx.textBaseline = 'middle';
    ctx.fillText(model.badge, padX + 22, cursorY + badgeH / 2);
    cursorY += badgeH + 20;

    ctx.textBaseline = 'top';
    ctx.font = `bold ${titleSize}px Georgia, serif`;
    ctx.fillStyle = style.primaryText;
    for (const line of titleLines) {
      ctx.fillText(line, padX, cursorY);
      cursorY += titleLineH;
    }

    if (subtitleLines.length) {
      cursorY += 8;
      ctx.font = 'italic 26px sans-serif';
      ctx.fillStyle = style.secondaryText;
      for (const line of subtitleLines) {
        ctx.fillText(line, padX, cursorY);
        cursorY += 32;
      }
    }

    // 5. Divider line
    let bodyY = topMargin + headerBlockH + dividerGapTop;
    ctx.save();
    ctx.globalAlpha = 0.55;
    ctx.strokeStyle = style.accent;
    ctx.lineWidth = 3;
    ctx.beginPath();
    ctx.moveTo(padX, bodyY);
    ctx.lineTo(W - padX, bodyY);
    ctx.stroke();
    ctx.restore();
    bodyY += dividerGapBottom;

    const availableBody = H - footerBlockH - bodyY;
    if (availableBody > allSectionsH + 24) {
      bodyY += (availableBody - allSectionsH) / 2.2;
    }

    // 6. Lyric stanzas
    for (const item of measuredSections) {
      if (item.sec.isCoro) {
        ctx.fillStyle = style.coroBg;
        drawRoundedRect(ctx, padX, bodyY, contentW, item.height, 20);
        ctx.fill();

        ctx.save();
        ctx.globalAlpha = 0.45;
        ctx.strokeStyle = style.accent;
        ctx.lineWidth = 2;
        drawRoundedRect(ctx, padX, bodyY, contentW, item.height, 20);
        ctx.stroke();
        ctx.restore();
      }

      const innerX = padX + item.innerPadX;
      let innerY = bodyY + item.innerPadY;

      if (item.sec.label) {
        ctx.font = 'bold 22px sans-serif';
        ctx.fillStyle = style.accent;
        ctx.fillText(item.sec.label.toUpperCase(), innerX, innerY);
        innerY += 34;
      }

      ctx.font = `${item.sec.isCoro ? 'italic ' : ''}${bodySize}px Georgia, serif`;
      ctx.fillStyle = style.primaryText;
      for (const line of item.lines) {
        if (line) ctx.fillText(line, innerX, innerY);
        innerY += lineHeight;
      }

      bodyY += item.height + sectionGap;
    }

    // 7. Bottom legend requested by user
    const footerDividerY = H - bottomMargin - footerLines.length * 28 - 22;
    ctx.save();
    ctx.globalAlpha = 0.35;
    ctx.strokeStyle = style.accent;
    ctx.lineWidth = 2;
    ctx.beginPath();
    ctx.moveTo(padX + 80, footerDividerY);
    ctx.lineTo(W - padX - 80, footerDividerY);
    ctx.stroke();
    ctx.restore();

    ctx.font = '21px sans-serif';
    ctx.fillStyle = style.secondaryText;
    ctx.textAlign = 'center';
    let fy = footerDividerY + 18;
    for (const line of footerLines) {
      ctx.fillText(line, W / 2, fy);
      fy += 28;
    }

    const blob = await new Promise((resolve) => canvas.toBlob(resolve, 'image/png', 1.0));
    if (!blob) return;

    if (state.sharePreviewUrl) {
      URL.revokeObjectURL(state.sharePreviewUrl);
    }
    state.shareBlob = blob;
    state.sharePreviewUrl = URL.createObjectURL(blob);
    els.sharePreviewImg.src = state.sharePreviewUrl;
  }

  function renderShareComposerControls() {
    const model = buildShareCardModel();
    if (!model) return;
    els.shareSheetTitle.textContent = `Compartir ${model.badge}`;

    els.shareModeImage.classList.toggle('active', state.shareFormat === 'image');
    els.shareModeText.classList.toggle('active', state.shareFormat === 'text');
    els.shareImagePane.classList.toggle('hidden', state.shareFormat !== 'image');
    els.shareTextPane.classList.toggle('hidden', state.shareFormat !== 'text');

    els.shareBgList.innerHTML = SHARE_BACKGROUNDS.map((bg) => {
      const isSelected = bg.id === state.shareBgId;
      const boxStyle = bg.imgSrc
        ? `background-image:url('${bg.imgSrc}')`
        : `background:linear-gradient(180deg, ${bg.top}, ${bg.bottom})`;
      return `
        <button class="bg-swatch-item ${isSelected ? 'active' : ''}" type="button" data-share-bg="${escapeHtml(bg.id)}">
          <span class="bg-swatch-box" style="${boxStyle}"></span>
          <span>${escapeHtml(bg.label)}</span>
        </button>
      `;
    }).join('');

    if (state.readerItem?.type === 'canto' && (state.readerItem.data.letra_completa || []).length > 1) {
      const stanzas = state.readerItem.data.letra_completa;
      els.shareStanzaWrap.classList.remove('hidden');
      const allSelected = state.shareSelectedStanzas.size === 0;
      els.shareStanzaList.innerHTML = [
        `<button class="jump-chip ${allSelected ? 'active' : ''}" style="${allSelected ? 'background:var(--primary);color:var(--on-primary);' : ''}" type="button" data-stanza-idx="all">Todo</button>`,
        ...stanzas.map((st, idx) => {
          const sel = state.shareSelectedStanzas.has(idx);
          const lbl = st.es_coro ? 'Coro' : `Est. ${st.numero_estrofa}`;
          return `<button class="jump-chip" style="${sel ? 'background:var(--primary);color:var(--on-primary);' : ''}" type="button" data-stanza-idx="${idx}">${escapeHtml(lbl)}</button>`;
        })
      ].join('');
    } else {
      els.shareStanzaWrap.classList.add('hidden');
      els.shareStanzaList.innerHTML = '';
    }

    els.shareTextPreview.textContent = formatShareText();

    if (state.shareFormat === 'image') {
      renderSharePreview();
    }
  }

  function openShareSheet() {
    if (!state.readerItem) return;
    state.shareFormat = 'image';
    state.shareSelectedStanzas = new Set();
    els.shareSheet.classList.remove('hidden');
    renderShareComposerControls();
  }

  function closeShareSheet() {
    els.shareSheet.classList.add('hidden');
  }

  function downloadCurrentImage() {
    if (!state.shareBlob) return;
    const model = buildShareCardModel();
    const a = document.createElement('a');
    a.href = state.sharePreviewUrl || URL.createObjectURL(state.shareBlob);
    a.download = `himnario_ebp_${model?.slug || 'canto'}.png`;
    document.body.appendChild(a);
    a.click();
    a.remove();
  }

  async function shareRenderedImage() {
    if (!state.shareBlob) return;
    const model = buildShareCardModel();
    const filename = `himnario_ebp_${model?.slug || 'canto'}.png`;
    const file = new File([state.shareBlob], filename, { type: 'image/png' });

    if (navigator.canShare && navigator.canShare({ files: [file] }) && navigator.share) {
      try {
        await navigator.share({
          title: `${model?.badge || 'Himnario EBP'} — ${model?.title || ''}`,
          files: [file]
        });
        closeShareSheet();
        return;
      } catch (_) {}
    }
    downloadCurrentImage();
  }

  function formatShareText() {
    if (!state.readerItem) return '';
    if (state.readerItem.type === 'estribillo') {
      const est = state.readerItem.data;
      return `*Estribillo ${est.numero} — ${est.titulo}*\n\n${est.letra}\n\n— Himnario EBP (El Buen Pastor)`;
    }
    const c = state.readerItem.data;
    const body = (c.letra_completa || []).map((st) => {
      const prefix = st.es_coro ? 'CORO:\n' : `${st.numero_estrofa}.\n`;
      return `${prefix}${st.texto}`;
    }).join('\n\n');
    return `*Canto ${c.numero} — ${c.titulo}*\n\n${body}\n\n— Himnario EBP (El Buen Pastor)`;
  }

  async function shareTextOnly(preferWhatsapp = false) {
    const text = formatShareText();
    if (!text) return;

    if (!preferWhatsapp && navigator.share) {
      try {
        await navigator.share({ title: 'Himnario EBP', text });
        return;
      } catch (_) {}
    }
    window.open(`https://wa.me/?text=${encodeURIComponent(text)}`, '_blank', 'noopener,noreferrer');
  }

  function openPortada(updateHash = true) {
    const p = state.bundle?.portada;
    if (!p) return;

    const graciasHtml = (p.agradecimientos || [])
      .map((n) => `<span class="name-chip">${escapeHtml(n)}</span>`)
      .join('');

    els.portadaContent.innerHTML = `
      <div class="modal-inner" style="display: flex; flex-direction: column; gap: 14px;">
        <article class="info-card hero">
          <img src="./assets/logo_ebp.png" alt="Escudo El Buen Pastor" class="portada-hero-logo" />
          <h2>${escapeHtml(p.titulo)}</h2>
          <p style="font-weight: 600;">${escapeHtml(p.subtitulo)}</p>
          <p style="font-size: 13px; color: var(--primary); font-weight: 700;">
            ${escapeHtml(p.templo)} · ${state.cantos.length} cantos y ${state.estribillos.length} estribillos offline
          </p>
        </article>

        <article class="info-card">
          <h3>Cita Bíblica</h3>
          <div class="quote-box">“${escapeHtml(p.epigrafe_cita)}”</div>
          <p style="font-size: 13px; color: var(--primary); font-weight: 700;">${escapeHtml(p.epigrafe_referencia)}</p>
        </article>

        <article class="info-card">
          <h3>Reseña del Himnario</h3>
          <p style="white-space: pre-line;">${escapeHtml(p.historia)}</p>
        </article>

        <article class="info-card">
          <h3>Créditos y Agradecimientos</h3>
          <p>${escapeHtml(p.creditos_autor)}</p>
          <p><strong>${escapeHtml(p.creditos_app)}</strong></p>
          <p style="font-size: 13px; color: var(--muted);">
            Contacto PDF: ${escapeHtml(p.contacto)}<br />
            Sitio: ${escapeHtml(p.sitio_web)}
          </p>
          <p style="font-size: 13px; font-weight: 700; margin-bottom: 6px;">Participación y agradecimientos:</p>
          <div class="chips-wrap">${graciasHtml}</div>
        </article>

        <article class="info-card">
          <h3>Instalar en tu celular (Sin Internet)</h3>
          <p style="font-size: 14px;">
            <strong>En Android (Chrome):</strong> Toca el botón <em>📲 Instalar</em> arriba (o el menú ⋮ del navegador → <em>Agregar a la pantalla principal / Instalar aplicación</em>).<br /><br />
            <strong>En iPhone (Safari):</strong> Toca el botón <em>Compartir</em> (cuadro con flecha ↑ abajo) → <em>Agregar a inicio</em>.
          </p>
          <a class="primary-link-btn" href="../index.html" target="_blank" rel="noopener">Ver Política de Privacidad</a>
        </article>
      </div>
    `;

    els.portadaView.classList.remove('hidden');
    if (updateHash) {
      history.pushState({ view: 'portada' }, '', '#portada');
    }
  }

  function closePortada(fromPopstate = false) {
    els.portadaView.classList.add('hidden');
    if (!fromPopstate && location.hash === '#portada') {
      history.back();
    }
  }

  function registerServiceWorker() {
    if (!('serviceWorker' in navigator)) {
      els.offlinePill.textContent = 'Navegador estándar';
      return;
    }
    navigator.serviceWorker
      .register('./sw.js')
      .then((reg) => {
        const markReady = () => {
          els.offlinePill.textContent = 'Listo sin internet ✓';
        };
        if (reg.active) markReady();
        reg.addEventListener('updatefound', () => {
          const worker = reg.installing;
          if (!worker) return;
          worker.addEventListener('statechange', () => {
            if (worker.state === 'activated') markReady();
          });
        });
      })
      .catch(() => {
        els.offlinePill.textContent = 'Modo en línea';
      });
  }

  function wireEvents() {
    els.btnTheme.addEventListener('click', openThemeSheet);
    els.btnReaderTheme.addEventListener('click', openThemeSheet);
    els.btnCloseTheme.addEventListener('click', closeThemeSheet);
    els.themeSheet.addEventListener('click', (e) => {
      if (e.target === els.themeSheet) closeThemeSheet();
    });

    els.themeModeBtns.forEach((btn) => {
      btn.addEventListener('click', () => setThemeMode(btn.dataset.themeMode));
    });

    els.paletteList.addEventListener('click', (e) => {
      const card = e.target.closest('[data-select-palette]');
      if (card) setPalette(card.dataset.selectPalette);
    });

    els.btnThemeFontDec.addEventListener('click', () => changeFontSize(-2));
    els.btnThemeFontInc.addEventListener('click', () => changeFontSize(2));

    if (window.matchMedia) {
      window.matchMedia('(prefers-color-scheme: dark)').addEventListener('change', () => {
        if (state.themeMode === 'system') applyTheme();
      });
    }

    els.btnPortada.addEventListener('click', () => openPortada(true));
    els.btnPortadaBack.addEventListener('click', () => closePortada(false));
    els.btnReaderBack.addEventListener('click', () => closeReader(false));

    els.btnReaderFav.addEventListener('click', () => {
      if (state.readerItem && state.readerItem.type === 'canto') {
        toggleFavorite(String(state.readerItem.data.numero));
      }
    });

    els.btnReaderShare.addEventListener('click', openShareSheet);
    els.btnWhatsapp.addEventListener('click', openShareSheet);
    els.btnCloseShare.addEventListener('click', closeShareSheet);
    els.shareSheet.addEventListener('click', (e) => {
      if (e.target === els.shareSheet) closeShareSheet();
    });

    els.shareModeImage.addEventListener('click', () => {
      state.shareFormat = 'image';
      renderShareComposerControls();
    });
    els.shareModeText.addEventListener('click', () => {
      state.shareFormat = 'text';
      renderShareComposerControls();
    });

    els.shareBgList.addEventListener('click', (e) => {
      const btn = e.target.closest('[data-share-bg]');
      if (!btn) return;
      state.shareBgId = btn.dataset.shareBg;
      try {
        localStorage.setItem(STORAGE_KEYS.SHARE_BG, state.shareBgId);
      } catch (_) {}
      renderShareComposerControls();
    });

    els.shareStanzaList.addEventListener('click', (e) => {
      const btn = e.target.closest('[data-stanza-idx]');
      if (!btn) return;
      const val = btn.dataset.stanzaIdx;
      if (val === 'all') {
        state.shareSelectedStanzas = new Set();
      } else {
        const idx = parseInt(val, 10);
        if (state.shareSelectedStanzas.has(idx)) {
          state.shareSelectedStanzas.delete(idx);
        } else {
          state.shareSelectedStanzas.add(idx);
        }
      }
      renderShareComposerControls();
    });

    els.btnDownloadImg.addEventListener('click', downloadCurrentImage);
    els.btnSendImg.addEventListener('click', shareRenderedImage);
    els.btnSendText.addEventListener('click', () => shareTextOnly(false));
    els.btnSendWaText.addEventListener('click', () => shareTextOnly(true));

    els.btnFontDec.addEventListener('click', () => changeFontSize(-2));
    els.btnFontInc.addEventListener('click', () => changeFontSize(2));

    els.readerBody.addEventListener('click', (e) => {
      if (e.target.closest('button')) return;
      els.readerView.classList.toggle('distraction-free');
    });

    els.btnPrevItem.addEventListener('click', () => {
      if (!state.readerItem) return;
      const prevIdx = state.readerItem.index - 1;
      if (prevIdx < 0) return;
      if (state.readerItem.type === 'canto') {
        openCanto(state.cantos[prevIdx].numero, false);
      } else {
        openEstribillo(state.estribillos[prevIdx].numero, false);
      }
    });

    els.btnNextItem.addEventListener('click', () => {
      if (!state.readerItem) return;
      const nextIdx = state.readerItem.index + 1;
      if (state.readerItem.type === 'canto' && nextIdx < state.cantos.length) {
        openCanto(state.cantos[nextIdx].numero, false);
      } else if (state.readerItem.type === 'estribillo' && nextIdx < state.estribillos.length) {
        openEstribillo(state.estribillos[nextIdx].numero, false);
      }
    });

    els.searchInput.addEventListener('input', (e) => {
      state.query = e.target.value;
      els.btnClearSearch.classList.toggle('hidden', state.query.length === 0);
      renderContent();
    });

    els.btnClearSearch.addEventListener('click', () => {
      els.searchInput.value = '';
      state.query = '';
      els.btnClearSearch.classList.add('hidden');
      renderContent();
      els.searchInput.focus();
    });

    els.tabs.forEach((tab) => {
      tab.addEventListener('click', () => {
        state.activeTab = tab.dataset.tab;
        els.tabs.forEach((t) => t.classList.toggle('active', t === tab));
        renderContent();
      });
    });

    els.contentArea.addEventListener('click', (e) => {
      const favBtn = e.target.closest('[data-toggle-fav]');
      if (favBtn) {
        toggleFavorite(favBtn.dataset.toggleFav, e);
        return;
      }
      const cantoCard = e.target.closest('[data-open-canto]');
      if (cantoCard) {
        openCanto(cantoCard.dataset.openCanto, true);
        return;
      }
      const estCard = e.target.closest('[data-open-estribillo]');
      if (estCard) {
        openEstribillo(estCard.dataset.openEstribillo, true);
      }
    });

    window.addEventListener('beforeinstallprompt', (e) => {
      e.preventDefault();
      state.deferredPrompt = e;
      els.btnInstall.classList.remove('hidden');
    });

    els.btnInstall.addEventListener('click', async () => {
      if (!state.deferredPrompt) return;
      state.deferredPrompt.prompt();
      await state.deferredPrompt.userChoice;
      state.deferredPrompt = null;
      els.btnInstall.classList.add('hidden');
    });

    window.addEventListener('appinstalled', () => {
      els.btnInstall.classList.add('hidden');
    });

    window.addEventListener('popstate', () => {
      const hash = location.hash;
      if (hash.startsWith('#canto/')) {
        els.portadaView.classList.add('hidden');
        openCanto(hash.slice('#canto/'.length), false);
      } else if (hash.startsWith('#estribillo/')) {
        els.portadaView.classList.add('hidden');
        openEstribillo(hash.slice('#estribillo/'.length), false);
      } else if (hash === '#portada') {
        els.readerView.classList.add('hidden');
        openPortada(false);
      } else {
        closePortada(true);
        closeReader(true);
      }
    });
  }

  async function init() {
    loadPreferences();
    wireEvents();
    registerServiceWorker();

    try {
      const res = await fetch('./himnario.json');
      if (!res.ok) throw new Error('No se pudo cargar el himnario');
      const data = await res.json();
      state.bundle = data;
      state.cantos = data.cantos || [];
      state.estribillos = data.estribillos || [];
      buildSearchIndex();

      els.brandSubtitle.textContent = `${state.cantos.length} cantos · ${state.estribillos.length} estribillos · Sin internet`;
      renderContent();

      if (location.hash.startsWith('#canto/')) {
        openCanto(location.hash.slice('#canto/'.length), false);
      } else if (location.hash.startsWith('#estribillo/')) {
        openEstribillo(location.hash.slice('#estribillo/'.length), false);
      } else if (location.hash === '#portada') {
        openPortada(false);
      }
    } catch (err) {
      els.loadingState.innerHTML = `
        <p>Error al cargar el himnario (${escapeHtml(err.message)}).<br />Verifica tu conexión la primera vez para descargar el repertorio.</p>
      `;
    }
  }

  init();
})();
