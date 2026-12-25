(() => {
  'use strict';

  const STORAGE_KEYS = {
    FAVS: 'ebp_favorites_v2',
    LEGACY_FAVS: 'ebp_favorites_v1',
    HISTORY: 'ebp_history_v2',
    FONT_SIZE: 'ebp_font_size_v2',
    TEXT_ALIGN: 'ebp_text_align_v1',
    THEME_MODE: 'ebp_theme_mode_v1',
    PALETTE: 'ebp_palette_v2',
    SHARE_BG: 'ebp_share_bg_v1'
  };

  const FOOTER_LEGEND =
    'Himnario Cantar de Cantares — Iglesia del Dios Vivo Columna y Apoyo de la Verdad El Buen Pastor';

  const PALETTES = [
    {
      id: 'catedral',
      name: 'Azul Catedral',
      sub: 'Marino y oro litúrgico',
      lightDots: ['#F6F4EE', '#143258', '#C49B3E'],
      darkDots: ['#0B121D', '#18263C', '#E2BE68']
    },
    {
      id: 'pergamino',
      name: 'Pergamino y Vino',
      sub: 'Tono clásico del himnario',
      lightDots: ['#FAF6ED', '#F3ECE0', '#7B2828'],
      darkDots: ['#100E10', '#191517', '#E7A791']
    },
    {
      id: 'olivo',
      name: 'Verde Olivo',
      sub: 'Suave y natural',
      lightDots: ['#F4F7F1', '#E9EFE3', '#245234'],
      darkDots: ['#0D140F', '#151F18', '#93D2A2']
    },
    {
      id: 'marfil',
      name: 'Marfil Dorado',
      sub: 'Luminoso en oro',
      lightDots: ['#FFFCF5', '#F6EEDB', '#7D5A12'],
      darkDots: ['#13110C', '#1C1912', '#E7C46F']
    },
    {
      id: 'sepia',
      name: 'Sepia Cálido',
      sub: 'Descanso visual',
      lightDots: ['#F3E9D2', '#EADBC0', '#6E3F1D'],
      darkDots: ['#16110D', '#211A14', '#E2B386']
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
      accent: '#143258',
      primaryText: '#1A2230',
      secondaryText: '#4D5A6E',
      coroBg: 'rgba(243, 228, 190, 0.65)'
    },
    {
      id: 'img_olivo',
      label: 'Olivo',
      imgSrc: './assets/img_share_bg_olivo.jpg',
      top: '#F6F3E8',
      bottom: '#E8E2CF',
      isDark: false,
      overlay: 'rgba(250, 246, 237, 0.46)',
      accent: '#245234',
      primaryText: '#1B241C',
      secondaryText: '#4B5A4C',
      coroBg: 'rgba(225, 236, 219, 0.64)'
    },
    {
      id: 'img_santuario',
      label: 'Santuario',
      imgSrc: './assets/img_share_bg_santuario.jpg',
      top: '#0C1E36',
      bottom: '#121826',
      isDark: true,
      overlay: 'rgba(10, 18, 32, 0.54)',
      accent: '#E6C36E',
      primaryText: '#FAF5EA',
      secondaryText: '#D8CBB8',
      coroBg: 'rgba(20, 44, 78, 0.52)'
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
      coroBg: 'rgba(245, 234, 200, 0.64)'
    },
    {
      id: 'color_catedral',
      label: 'Catedral',
      imgSrc: null,
      top: '#0C1E36',
      bottom: '#1F4574',
      isDark: true,
      overlay: null,
      accent: '#F0D07A',
      primaryText: '#FAF6EE',
      secondaryText: '#CBD8E8',
      coroBg: 'rgba(255, 255, 255, 0.12)'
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
      id: 'color_olivo',
      label: 'Verde',
      imgSrc: null,
      top: '#184A3C',
      bottom: '#0B241D',
      isDark: true,
      overlay: null,
      accent: '#E6C875',
      primaryText: '#F5F8F3',
      secondaryText: '#CFDDC9',
      coroBg: 'rgba(255, 255, 255, 0.14)'
    }
  ];

  const imageCache = new Map();
  const audioPlayer = new window.WebHymnAudioPlayer();

  const state = {
    staticBundle: null,
    hymns: [],
    refrains: [],
    choruses: [],
    allSongs: [],
    songByDocId: new Map(),
    indexedSongs: [],
    vocab: [],
    announcements: [],
    meta: { catalogVersion: 0, themeVersion: 0, syncedAtMillis: 0, appConfig: null, activeTheme: null },
    isSyncing: false,
    activeNav: 'inicio',
    query: '',
    onlyWithAudio: false,
    favorites: new Set(),
    history: [],
    fontSize: 20,
    textAlign: 'left',
    themeMode: 'system',
    palette: 'catedral',
    wakeLockActive: false,
    wakeLockSentinel: null,
    readerSong: null,
    readerList: [],
    readerIndex: -1,
    presentationMode: false,
    deferredPrompt: null,
    shareFormat: 'image',
    shareBgId: 'color_catedral',
    shareSelectedStanzas: new Set(),
    shareBlob: null,
    sharePreviewUrl: null,
    storyIndex: -1,
    storyTimer: null,
    toastTimer: null
  };

  const els = {
    splitBody: document.getElementById('split-body'),
    catalogPane: document.getElementById('catalog-pane'),
    brandHomeTrigger: document.getElementById('brand-home-trigger'),
    brandSubtitle: document.getElementById('brand-subtitle'),
    desktopSyncSubtitle: document.getElementById('desktop-sync-subtitle'),
    sidebarSyncBadge: document.getElementById('sidebar-sync-badge'),
    btnDesktopSync: document.getElementById('btn-desktop-sync'),
    btnMobileSync: document.getElementById('btn-mobile-sync'),
    btnForceSyncSheet: document.getElementById('btn-force-sync-sheet'),
    btnInstall: document.getElementById('btn-install'),
    btnDesktopInstall: document.getElementById('btn-desktop-install'),
    btnTheme: document.getElementById('btn-theme'),
    btnDesktopTheme: document.getElementById('btn-desktop-theme'),
    btnPortada: document.getElementById('btn-portada'),
    searchWrap: document.getElementById('search-wrap'),
    searchInput: document.getElementById('search-input'),
    btnClearSearch: document.getElementById('btn-clear-search'),
    navButtons: Array.from(document.querySelectorAll('[data-nav]')),
    navCountHymns: document.getElementById('nav-count-hymns'),
    navCountChoruses: document.getElementById('nav-count-choruses'),
    navCountRefrains: document.getElementById('nav-count-refrains'),
    navCountFavs: document.getElementById('nav-count-favs'),
    favBadge: document.getElementById('fav-badge'),
    statusBanner: document.getElementById('status-banner'),
    loadingState: document.getElementById('loading-state'),
    contentArea: document.getElementById('content-area'),

    readerView: document.getElementById('reader-view'),
    readerEmptyState: document.getElementById('reader-empty-state'),
    readerActiveShell: document.getElementById('reader-active-shell'),
    readerBody: document.getElementById('reader-body'),
    readerKicker: document.getElementById('reader-kicker'),
    readerHeaderTitle: document.getElementById('reader-header-title'),
    readerNumberBadge: document.getElementById('reader-number-badge'),
    readerTitle: document.getElementById('reader-title'),
    readerSubtitle: document.getElementById('reader-subtitle'),
    readerStanzas: document.getElementById('reader-stanzas'),
    btnReaderBack: document.getElementById('btn-reader-back'),
    btnReaderFav: document.getElementById('btn-reader-fav'),
    btnReaderPresent: document.getElementById('btn-reader-present'),
    btnReaderTheme: document.getElementById('btn-reader-theme'),
    btnReaderShare: document.getElementById('btn-reader-share'),
    btnPrevItem: document.getElementById('btn-prev-item'),
    btnNextItem: document.getElementById('btn-next-item'),
    btnFontDec: document.getElementById('btn-font-dec'),
    btnFontInc: document.getElementById('btn-font-inc'),
    fontSizeValue: document.getElementById('font-size-value'),
    alignButtons: Array.from(document.querySelectorAll('.align-btn, .sheet-align-btn')),
    btnWakeLock: document.getElementById('btn-wake-lock'),

    readerAudioCard: document.getElementById('reader-audio-card'),
    readerAudioError: document.getElementById('reader-audio-error'),
    btnSongPlay: document.getElementById('btn-song-play'),
    songAudioStatus: document.getElementById('song-audio-status'),
    songAudioTime: document.getElementById('song-audio-time'),
    songAudioSeek: document.getElementById('song-audio-seek'),
    btnSongRepeat: document.getElementById('btn-song-repeat'),
    btnSongCache: document.getElementById('btn-song-cache'),

    miniPlayer: document.getElementById('mini-player'),
    miniProgressFill: document.getElementById('mini-progress-fill'),
    btnMiniOpen: document.getElementById('btn-mini-open'),
    miniTitle: document.getElementById('mini-title'),
    miniSubtitle: document.getElementById('mini-subtitle'),
    btnMiniPrev: document.getElementById('btn-mini-prev'),
    btnMiniPlay: document.getElementById('btn-mini-play'),
    btnMiniNext: document.getElementById('btn-mini-next'),
    btnMiniRepeat: document.getElementById('btn-mini-repeat'),
    btnMiniShuffle: document.getElementById('btn-mini-shuffle'),
    btnMiniClose: document.getElementById('btn-mini-close'),

    storyModal: document.getElementById('story-modal'),
    storyStage: document.getElementById('story-stage'),
    storyProgressBars: document.getElementById('story-progress-bars'),
    storyViewerTitle: document.getElementById('story-viewer-title'),
    storyViewerTime: document.getElementById('story-viewer-time'),
    storyMediaWrap: document.getElementById('story-media-wrap'),
    storyFooter: document.getElementById('story-footer'),
    btnCloseStory: document.getElementById('btn-close-story'),
    btnStoryPrev: document.getElementById('btn-story-prev'),
    btnStoryNext: document.getElementById('btn-story-next'),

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
    btnCopyText: document.getElementById('btn-copy-text'),
    btnSendWaText: document.getElementById('btn-send-wa-text'),

    themeSheet: document.getElementById('theme-sheet'),
    btnCloseTheme: document.getElementById('btn-close-theme'),
    themeModeBtns: Array.from(document.querySelectorAll('[data-theme-mode]')),
    paletteList: document.getElementById('palette-list'),
    themeFontVal: document.getElementById('theme-font-val'),
    themeFontSample: document.getElementById('theme-font-sample'),
    btnThemeFontDec: document.getElementById('btn-theme-font-dec'),
    btnThemeFontInc: document.getElementById('btn-theme-font-inc'),
    audioCacheSummary: document.getElementById('audio-cache-summary'),

    toast: document.getElementById('toast')
  };

  function escapeHtml(str) {
    return String(str ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function safeHttpUrl(raw) {
    const clean = String(raw || '').trim();
    if (!clean) return '';
    try {
      const parsed = new URL(clean);
      if (parsed.protocol === 'https:' || parsed.protocol === 'http:') return parsed.href;
    } catch (_) {}
    return '';
  }

  function safeHexColor(raw, fallback) {
    const clean = String(raw || '').trim();
    return /^#[0-9a-fA-F]{3,8}$/.test(clean) ? clean : fallback;
  }

  function normalizeText(str) {
    return String(str || '')
      .toLowerCase()
      .normalize('NFD')
      .replace(/[\u0300-\u036f]/g, '')
      .replace(/[^a-z0-9\s-]/g, ' ')
      .replace(/\s+/g, ' ')
      .trim();
  }

  function formatDisplayTitle(raw) {
    const text = String(raw || '').trim();
    if (!text) return 'Sin título';
    const letters = text.replace(/[^a-zA-ZáéíóúüñÁÉÍÓÚÜÑ]/g, '');
    if (letters.length > 4 && letters === letters.toUpperCase()) {
      return text
        .toLowerCase()
        .replace(/(^|[\s¡¿"'(/-])([a-záéíóúüñ])/g, (_, p1, p2) => p1 + p2.toUpperCase());
    }
    return text;
  }

  function sectionLabel(section) {
    if (section === 'refrains') return 'Estribillo Oficial';
    if (section === 'choruses') return 'Estribillo';
    return 'Himno';
  }

  function formatTime(sec) {
    if (!Number.isFinite(sec) || sec <= 0) return '0:00';
    const total = Math.floor(sec);
    const m = Math.floor(total / 60);
    const s = total % 60;
    return `${m}:${String(s).padStart(2, '0')}`;
  }

  function showToast(msg) {
    clearTimeout(state.toastTimer);
    els.toast.textContent = msg;
    els.toast.classList.remove('hidden');
    state.toastTimer = setTimeout(() => {
      els.toast.classList.add('hidden');
    }, 2600);
  }

  function isDesktopViewport() {
    return window.matchMedia('(min-width: 960px)').matches;
  }

  // =========================================================================
  // Preferencias y Tema
  // =========================================================================

  function loadPreferences() {
    try {
      const savedFavs = JSON.parse(localStorage.getItem(STORAGE_KEYS.FAVS) || 'null');
      if (Array.isArray(savedFavs)) {
        state.favorites = new Set(savedFavs.map(String));
      } else {
        const legacyFavs = JSON.parse(localStorage.getItem(STORAGE_KEYS.LEGACY_FAVS) || '[]');
        if (Array.isArray(legacyFavs)) {
          legacyFavs.forEach((n) => {
            const num = parseInt(String(n), 10);
            if (!Number.isNaN(num)) {
              state.favorites.add(`hymn-${String(num).padStart(3, '0')}`);
            }
          });
        }
      }
      const savedHist = JSON.parse(localStorage.getItem(STORAGE_KEYS.HISTORY) || '[]');
      if (Array.isArray(savedHist)) state.history = savedHist.slice(0, 40);

      const fs = parseInt(localStorage.getItem(STORAGE_KEYS.FONT_SIZE) || '20', 10);
      if (!Number.isNaN(fs) && fs >= 14 && fs <= 34) state.fontSize = fs;

      const align = localStorage.getItem(STORAGE_KEYS.TEXT_ALIGN);
      if (align === 'left' || align === 'center' || align === 'right') state.textAlign = align;

      const mode = localStorage.getItem(STORAGE_KEYS.THEME_MODE);
      if (mode === 'system' || mode === 'light' || mode === 'dark') state.themeMode = mode;

      const pal = localStorage.getItem(STORAGE_KEYS.PALETTE);
      if (PALETTES.some((p) => p.id === pal)) state.palette = pal;

      const bg = localStorage.getItem(STORAGE_KEYS.SHARE_BG);
      if (SHARE_BACKGROUNDS.some((b) => b.id === bg)) state.shareBgId = bg;
    } catch (_) {}

    applyTheme();
    applyTypography();
    updateFavBadges();
  }

  function saveFavorites() {
    try {
      localStorage.setItem(STORAGE_KEYS.FAVS, JSON.stringify(Array.from(state.favorites)));
    } catch (_) {}
    updateFavBadges();
  }

  function saveHistory() {
    try {
      localStorage.setItem(STORAGE_KEYS.HISTORY, JSON.stringify(state.history.slice(0, 40)));
    } catch (_) {}
  }

  function applyTheme() {
    const prefersDark =
      window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches;
    const resolvedDark =
      state.themeMode === 'dark' || (state.themeMode === 'system' && prefersDark);

    document.documentElement.dataset.theme = resolvedDark ? 'dark' : 'light';
    document.documentElement.dataset.palette = state.palette;

    const metaTheme = document.querySelector('meta[name="theme-color"]');
    if (metaTheme) {
      metaTheme.setAttribute('content', resolvedDark ? '#0B121D' : '#0C1E36');
    }

    els.themeModeBtns.forEach((btn) => {
      btn.classList.toggle('active', btn.dataset.themeMode === state.themeMode);
    });
    renderPalettePicker();
  }

  function applyTypography() {
    document.documentElement.style.setProperty('--reader-font-size', `${state.fontSize}px`);
    document.documentElement.style.setProperty('--reader-align', state.textAlign);
    els.fontSizeValue.textContent = String(state.fontSize);
    els.themeFontVal.textContent = `${state.fontSize} px`;
    els.alignButtons.forEach((btn) => {
      btn.classList.toggle('active', btn.dataset.align === state.textAlign);
    });
  }

  function changeFontSize(delta) {
    state.fontSize = Math.max(14, Math.min(34, state.fontSize + delta));
    try {
      localStorage.setItem(STORAGE_KEYS.FONT_SIZE, String(state.fontSize));
    } catch (_) {}
    applyTypography();
  }

  function setTextAlign(align) {
    if (!['left', 'center', 'right'].includes(align)) return;
    state.textAlign = align;
    try {
      localStorage.setItem(STORAGE_KEYS.TEXT_ALIGN, align);
    } catch (_) {}
    applyTypography();
  }

  async function toggleWakeLock() {
    if (!('wakeLock' in navigator)) {
      showToast('Este navegador no soporta mantener la pantalla encendida.');
      return;
    }
    if (state.wakeLockActive && state.wakeLockSentinel) {
      try {
        await state.wakeLockSentinel.release();
      } catch (_) {}
      state.wakeLockSentinel = null;
      state.wakeLockActive = false;
      els.btnWakeLock.classList.remove('active');
      showToast('Bloqueo de pantalla normal restaurado.');
      return;
    }
    try {
      state.wakeLockSentinel = await navigator.wakeLock.request('screen');
      state.wakeLockActive = true;
      els.btnWakeLock.classList.add('active');
      state.wakeLockSentinel.addEventListener('release', () => {
        state.wakeLockActive = false;
        els.btnWakeLock.classList.remove('active');
      });
      showToast('Pantalla encendida durante la lectura.');
    } catch (_) {
      showToast('No se pudo activar pantalla encendida.');
    }
  }

  function renderPalettePicker() {
    const isDark = document.documentElement.dataset.theme === 'dark';
    els.paletteList.innerHTML = PALETTES.map((p) => {
      const dots = isDark ? p.darkDots : p.lightDots;
      return `
        <button class="palette-card ${state.palette === p.id ? 'active' : ''}" type="button" data-select-palette="${p.id}">
          <span class="palette-dots">
            ${dots.map((c) => `<span style="background:${c}"></span>`).join('')}
          </span>
          <span>
            <strong>${escapeHtml(p.name)}</strong>
            <small>${escapeHtml(p.sub)}</small>
          </span>
        </button>
      `;
    }).join('');
  }

  // =========================================================================
  // Catálogo e Índice de Búsqueda
  // =========================================================================

  function setCatalogData({ hymns = [], refrains = [], choruses = [] }) {
    state.hymns = hymns;
    state.refrains = refrains;
    state.choruses = choruses;
    state.allSongs = [...hymns, ...choruses, ...refrains];
    state.songByDocId = new Map();
    const vocabSet = new Set();

    state.indexedSongs = state.allSongs.map((song) => {
      state.songByDocId.set(song.docId, song);
      const normTitle = normalizeText(song.title);
      const normLyrics = normalizeText(song.lyricsPlain);
      const normNum = normalizeText(song.displayNumber).replace(/\s+/g, '');
      normTitle.split(' ').forEach((w) => {
        if (w.length >= 4) vocabSet.add(w);
      });
      return {
        song,
        normTitle,
        normLyrics,
        normNum,
        numDigits: String(song.numberBase || '')
      };
    });
    state.vocab = Array.from(vocabSet);

    els.navCountHymns.textContent = String(state.hymns.length);
    els.navCountChoruses.textContent = String(state.choruses.length);
    els.navCountRefrains.textContent = String(state.refrains.length);

    updateHeaderSubtitles();

    // Si hay un canto abierto, refrescar sus datos (ej. cuando llega audioUrl nuevo)
    if (state.readerSong) {
      const updated = state.songByDocId.get(state.readerSong.docId);
      if (updated) {
        state.readerSong = updated;
        renderReaderSong(updated, false);
      }
    }
  }

  function updateHeaderSubtitles() {
    const audioTotal = state.allSongs.filter((s) => Boolean(s.audioUrl)).length;
    const v = state.meta.catalogVersion || 0;
    const online = navigator.onLine !== false;

    const shortMeta = audioTotal > 0
      ? `${state.hymns.length} himnos · ${audioTotal} audios`
      : `${state.hymns.length} himnos · Sin internet`;

    els.brandSubtitle.textContent = shortMeta;
    els.desktopSyncSubtitle.textContent = shortMeta;

    if (state.isSyncing) {
      els.sidebarSyncBadge.textContent = 'Sincronizando…';
    } else if (!online) {
      els.sidebarSyncBadge.textContent = `Offline · v${v || 1}`;
    } else if (v > 0) {
      els.sidebarSyncBadge.textContent = `Al día · Catálogo v${v}`;
    } else {
      els.sidebarSyncBadge.textContent = 'Copia local lista';
    }
  }

  function updateFavBadges() {
    const count = state.favorites.size;
    els.favBadge.textContent = String(count);
    els.favBadge.classList.toggle('hidden', count === 0);
    els.navCountFavs.textContent = String(count);
    els.navCountFavs.classList.toggle('hidden', count === 0);
  }

  function toggleFavorite(docId, evt) {
    if (evt) evt.stopPropagation();
    if (!docId) return;
    if (state.favorites.has(docId)) {
      state.favorites.delete(docId);
    } else {
      state.favorites.add(docId);
    }
    saveFavorites();
    if (state.readerSong && state.readerSong.docId === docId) {
      els.btnReaderFav.textContent = state.favorites.has(docId) ? '★' : '☆';
    }
    renderContent();
  }

  function recordHistory(song) {
    if (!song) return;
    state.history = state.history.filter((h) => h.docId !== song.docId);
    state.history.unshift({
      docId: song.docId,
      section: song.section,
      displayNumber: song.displayNumber,
      title: song.title,
      ts: Date.now()
    });
    state.history = state.history.slice(0, 40);
    saveHistory();
  }

  function parseNumericSearch(raw) {
    const clean = String(raw || '').trim();
    if (!clean) return null;
    const m = clean.match(/^(\d{1,4})(?:[\s-]*([A-Za-z0-9]{1,4}))?$/);
    if (!m) return null;
    return {
      num: parseInt(m[1], 10),
      suffix: (m[2] || '').toUpperCase()
    };
  }

  function searchSongs(pool, rawQuery) {
    const q = String(rawQuery || '').trim();
    let list = pool;
    if (state.onlyWithAudio) {
      list = list.filter((e) => Boolean(e.song.audioUrl));
    }
    if (!q) return list.map((e) => ({ song: e.song, snippet: '' }));

    const parsedNum = parseNumericSearch(q);
    const normQ = normalizeText(q);
    const tokens = normQ.split(' ').filter(Boolean);
    const scored = [];

    for (const entry of list) {
      const s = entry.song;
      let score = 0;
      let snippet = '';

      if (parsedNum) {
        if (s.numberBase === parsedNum.num) {
          if (!parsedNum.suffix || s.numberSuffix === parsedNum.suffix) score += 200;
          else score += 90;
        } else if (entry.numDigits.startsWith(String(parsedNum.num))) {
          score += 65;
        }
      }

      if (normQ) {
        if (entry.normTitle === normQ) score += 160;
        else if (entry.normTitle.startsWith(normQ)) score += 110;
        else if (entry.normTitle.includes(normQ)) score += 80;
        else if (tokens.length > 1 && tokens.every((t) => entry.normTitle.includes(t))) score += 65;

        if (entry.normLyrics.includes(normQ)) {
          score += 55;
          snippet = extractSnippet(s.lyricsPlain, q);
        } else if (tokens.length > 1 && tokens.every((t) => entry.normLyrics.includes(t))) {
          score += 40;
          snippet = extractSnippet(s.lyricsPlain, tokens[0]);
        }
      }

      if (score > 0) scored.push({ song: s, score, snippet });
    }

    scored.sort((a, b) => b.score - a.score || a.song.numberBase - b.song.numberBase);
    return scored;
  }

  function extractSnippet(lyrics, query) {
    const lines = String(lyrics || '').split('\n').map((l) => l.trim()).filter(Boolean);
    const normQ = normalizeText(query);
    const hit = lines.find((line) => normalizeText(line).includes(normQ));
    return hit ? `“…${hit.slice(0, 76)}”` : '';
  }

  function levenshtein(a, b) {
    if (Math.abs(a.length - b.length) > 2) return 99;
    const dp = Array.from({ length: a.length + 1 }, (_, i) => i);
    for (let j = 1; j <= b.length; j++) {
      let prev = dp[0];
      dp[0] = j;
      for (let i = 1; i <= a.length; i++) {
        const tmp = dp[i];
        dp[i] = a[i - 1] === b[j - 1] ? prev : 1 + Math.min(prev, dp[i], dp[i - 1]);
        prev = tmp;
      }
    }
    return dp[a.length];
  }

  function findSuggestion(rawQuery) {
    const norm = normalizeText(rawQuery);
    if (!norm || norm.length < 4 || norm.includes(' ')) return null;
    let best = null;
    let bestDist = 3;
    for (const word of state.vocab) {
      const d = levenshtein(norm, word);
      if (d > 0 && d < bestDist) {
        bestDist = d;
        best = word;
        if (d === 1) break;
      }
    }
    return best;
  }

  // =========================================================================
  // Renderizado de Secciones
  // =========================================================================

  function setActiveNav(navId) {
    state.activeNav = navId;
    state.onlyWithAudio = false;
    els.navButtons.forEach((btn) => {
      btn.classList.toggle('active', btn.dataset.nav === navId);
    });

    const isWide = navId === 'principios' || navId === 'portada';
    els.splitBody.classList.toggle('wide-catalog', isWide);

    if (!isDesktopViewport() && state.readerSong) {
      closeReader(true);
    }

    renderContent();
    els.catalogPane.scrollTop = 0;
  }

  function renderContent() {
    els.loadingState.classList.add('hidden');
    els.statusBanner.classList.add('hidden');
    els.statusBanner.innerHTML = '';

    const hasQuery = state.query.trim().length > 0;
    const showSearchBar = !['principios', 'portada'].includes(state.activeNav);
    els.searchWrap.classList.toggle('hidden', !showSearchBar);

    if (hasQuery && showSearchBar) {
      let pool = state.indexedSongs;
      if (state.activeNav === 'hymns') pool = state.indexedSongs.filter((e) => e.song.section === 'hymns');
      else if (state.activeNav === 'choruses') pool = state.indexedSongs.filter((e) => e.song.section === 'choruses');
      else if (state.activeNav === 'refrains') pool = state.indexedSongs.filter((e) => e.song.section === 'refrains');
      else if (state.activeNav === 'favoritos') pool = state.indexedSongs.filter((e) => state.favorites.has(e.song.docId));

      const results = searchSongs(pool, state.query);
      if (results.length === 0) {
        const sug = findSuggestion(state.query);
        if (sug) {
          els.statusBanner.classList.remove('hidden');
          els.statusBanner.innerHTML = `¿Quisiste decir <button type="button" class="suggestion-link" id="btn-apply-sug">${escapeHtml(sug)}</button>?`;
          document.getElementById('btn-apply-sug')?.addEventListener('click', () => {
            state.query = sug;
            els.searchInput.value = sug;
            els.btnClearSearch.classList.remove('hidden');
            renderContent();
          });
        }
      }
      renderSongList(results, `Resultados para “${state.query.trim()}”`, 'No se encontraron cantos con esa búsqueda.');
      return;
    }

    if (state.activeNav === 'inicio') {
      renderHomeDashboard();
    } else if (state.activeNav === 'hymns') {
      const pool = state.indexedSongs.filter((e) => e.song.section === 'hymns');
      renderSongList(searchSongs(pool, ''), 'Himnos', 'Aún no hay himnos sincronizados.', true);
    } else if (state.activeNav === 'choruses') {
      const pool = state.indexedSongs.filter((e) => e.song.section === 'choruses');
      renderSongList(searchSongs(pool, ''), 'Estribillos', 'Aún no hay estribillos en esta sección.', true);
    } else if (state.activeNav === 'refrains') {
      const pool = state.indexedSongs.filter((e) => e.song.section === 'refrains');
      renderSongList(searchSongs(pool, ''), 'Estribillos Oficiales', 'No hay estribillos oficiales disponibles.', true);
    } else if (state.activeNav === 'favoritos') {
      const pool = state.indexedSongs.filter((e) => state.favorites.has(e.song.docId));
      renderSongList(
        searchSongs(pool, ''),
        'Favoritos',
        'Aún no tienes cantos favoritos. Toca la estrella ☆ en cualquier canto para guardarlo.',
        false
      );
    } else if (state.activeNav === 'historial') {
      renderHistorial();
    } else if (state.activeNav === 'principios') {
      renderPrincipios();
    } else if (state.activeNav === 'portada') {
      renderPortada();
    }
  }

  function renderHomeDashboard() {
    const activeTheme = state.meta.activeTheme;
    const bannerHtml =
      activeTheme && activeTheme.announcementText
        ? `<div class="announcement-banner"><span aria-hidden="true">📣</span><div>${escapeHtml(activeTheme.announcementText)}</div></div>`
        : '';

    const storiesHtml =
      state.announcements.length > 0
        ? `
          <section class="stories-section" aria-label="Avisos e historias de la iglesia">
            <div class="section-heading">
              <h2>Avisos de la Iglesia</h2>
            </div>
            <div class="stories-strip">
              ${state.announcements
                .map((st, idx) => {
                  const bg1 = safeHexColor(st.backgroundColor, '#172A46');
                  const bg2 = safeHexColor(st.backgroundGradientEnd, bg1);
                  const imgUrl = st.mediaType === 'image' ? safeHttpUrl(st.mediaUrl) : '';
                  const inner = imgUrl
                    ? `<img src="${escapeHtml(imgUrl)}" alt="${escapeHtml(st.title || 'Aviso')}" loading="lazy" />`
                    : `<span style="background:linear-gradient(135deg,${bg1},${bg2});width:100%;height:100%;display:flex;align-items:center;justify-content:center;">${escapeHtml((st.title || st.text || 'Aviso').slice(0, 12))}</span>`;
                  return `
                    <button class="story-bubble" type="button" data-open-story="${idx}">
                      <span class="story-ring"><span class="story-ring-inner">${inner}</span></span>
                      <span class="story-bubble-label">${escapeHtml(st.title || 'Aviso')}</span>
                    </button>
                  `;
                })
                .join('')}
            </div>
          </section>
        `
        : '';

    const audioCount = state.allSongs.filter((s) => Boolean(s.audioUrl)).length;
    const recentItems = state.history
      .map((h) => state.songByDocId.get(h.docId))
      .filter(Boolean)
      .slice(0, 4);

    const recentHtml =
      recentItems.length > 0
        ? `
          <section style="display:flex;flex-direction:column;gap:8px;">
            <div class="section-heading">
              <h2>Recientes</h2>
              <button class="suggestion-link" type="button" data-jump-nav="historial">Ver todos</button>
            </div>
            <div class="song-list">
              ${recentItems.map((s) => renderSongCardHtml(s, '')).join('')}
            </div>
          </section>
        `
        : '';

    els.contentArea.innerHTML = `
      ${bannerHtml}
      ${storiesHtml}

      <button class="hero-hymns-card" type="button" data-jump-nav="hymns">
        <div class="hero-card-left">
          <div class="card-medallion" aria-hidden="true">📖</div>
          <div>
            <h2 class="hero-card-title">Himnos</h2>
            <span class="hero-pill-count">${state.hymns.length} cantos${audioCount > 0 ? ` · ${audioCount} audios` : ''}</span>
          </div>
        </div>
        <span class="hero-arrow" aria-hidden="true">→</span>
      </button>

      <div class="twin-cards-grid">
        <button class="twin-card wine" type="button" data-jump-nav="choruses">
          <div class="twin-card-top">
            <div class="card-medallion" aria-hidden="true">♪</div>
            <span aria-hidden="true">→</span>
          </div>
          <div>
            <h3>Estribillos</h3>
            <span class="twin-count-pill">${state.choruses.length} cantos</span>
          </div>
        </button>

        <button class="twin-card emerald" type="button" data-jump-nav="refrains">
          <div class="twin-card-top">
            <div class="card-medallion" aria-hidden="true">✦</div>
            <span aria-hidden="true">→</span>
          </div>
          <div>
            <h3>Estribillos Oficiales</h3>
            <span class="twin-count-pill">${state.refrains.length} cantos</span>
          </div>
        </button>
      </div>

      <div class="quick-links-row">
        <button class="quick-tile" type="button" data-jump-nav="favoritos">
          <span class="quick-tile-ico" aria-hidden="true">★</span>
          <span>
            <strong>Favoritos</strong>
            <span>${state.favorites.size} guardados</span>
          </span>
        </button>
        <button class="quick-tile" type="button" data-jump-nav="principios">
          <span class="quick-tile-ico" aria-hidden="true">⛪</span>
          <span>
            <strong>Principios EBP</strong>
            <span>Doctrina y zonas</span>
          </span>
        </button>
      </div>

      ${recentHtml}
    `;
  }

  function renderSongCardHtml(song, snippet) {
    const isFav = state.favorites.has(song.docId);
    const isSelected = state.readerSong && state.readerSong.docId === song.docId;
    const hasAudio = Boolean(song.audioUrl);
    const isOfflineAudio = hasAudio && audioPlayer.isCached(song.audioUrl);
    const badgeClass = song.section === 'hymns' ? '' : 'chorus';
    const subText = snippet || (song.category ? song.category : sectionLabel(song.section));

    return `
      <div class="song-card ${isSelected ? 'is-selected' : ''}" data-open-song="${escapeHtml(song.docId)}" role="button" tabindex="0">
        <span class="song-num-badge ${badgeClass}">${escapeHtml(song.displayNumber || '•')}</span>
        <div class="song-main">
          <p class="song-title">${escapeHtml(formatDisplayTitle(song.title))}</p>
          <p class="song-sub">
            ${
              hasAudio
                ? `<span class="audio-tag ${isOfflineAudio ? 'offline' : ''}">${isOfflineAudio ? '✓ Offline' : '♪ Audio'}</span>`
                : ''
            }
            <span>${escapeHtml(subText)}</span>
          </p>
        </div>
        <button
          class="fav-icon-btn ${isFav ? 'active' : ''}"
          type="button"
          data-toggle-fav="${escapeHtml(song.docId)}"
          aria-label="${isFav ? 'Quitar de favoritos' : 'Agregar a favoritos'}"
        >${isFav ? '★' : '☆'}</button>
      </div>
    `;
  }

  function renderSongList(results, heading, emptyMsg, allowAudioFilter = false) {
    const audioFilterHtml = allowAudioFilter
      ? `
        <button class="filter-chip ${state.onlyWithAudio ? 'active' : ''}" type="button" id="btn-filter-audio">
          ♪ Solo con audio
        </button>
      `
      : '';

    if (results.length === 0) {
      els.contentArea.innerHTML = `
        <div class="list-toolbar">
          <span class="list-meta">${escapeHtml(heading)} · 0</span>
          ${audioFilterHtml}
        </div>
        <div class="empty-state"><p>${escapeHtml(emptyMsg)}</p></div>
      `;
    } else {
      const cap = results.slice(0, 700);
      els.contentArea.innerHTML = `
        <div class="list-toolbar">
          <span class="list-meta">${escapeHtml(heading)} · ${results.length}</span>
          ${audioFilterHtml}
        </div>
        <div class="song-list">
          ${cap.map((r) => renderSongCardHtml(r.song, r.snippet)).join('')}
        </div>
      `;
    }

    document.getElementById('btn-filter-audio')?.addEventListener('click', () => {
      state.onlyWithAudio = !state.onlyWithAudio;
      renderContent();
    });
  }

  function renderHistorial() {
    const items = state.history
      .map((h) => state.songByDocId.get(h.docId))
      .filter(Boolean);

    if (items.length === 0) {
      els.contentArea.innerHTML = `<div class="empty-state"><p>Todavía no has abierto ningún canto recientemente.</p></div>`;
      return;
    }

    els.contentArea.innerHTML = `
      <div class="list-toolbar">
        <span class="list-meta">Recientes · ${items.length}</span>
        <button class="filter-chip" type="button" id="btn-clear-history">Limpiar historial</button>
      </div>
      <div class="song-list">
        ${items.map((s) => renderSongCardHtml(s, '')).join('')}
      </div>
    `;

    document.getElementById('btn-clear-history')?.addEventListener('click', () => {
      state.history = [];
      saveHistory();
      renderContent();
    });
  }

  function renderPrincipios() {
    const info = state.staticBundle?.informacion_inicial;
    if (!info) {
      els.contentArea.innerHTML = `<div class="empty-state"><p>Información doctrinal no disponible.</p></div>`;
      return;
    }

    const zonasHtml = (info.zonas || [])
      .map(
        (z) => `
          <div class="zona-item">
            <span class="zona-num">${escapeHtml(z.numero)}</span>
            <span>${escapeHtml(z.nombre)}</span>
          </div>
        `
      )
      .join('');

    const doctrinalHtml = (info.secciones_doctrinales || [])
      .map(
        (sec) => `
          <article class="info-card">
            <h3>${escapeHtml(sec.titulo)}</h3>
            <div style="white-space: pre-line;">${escapeHtml(sec.contenido)}</div>
          </article>
        `
      )
      .join('');

    els.contentArea.innerHTML = `
      <div class="jump-chips">
        <button class="jump-chip" type="button" data-jump="sec-portada">Templo</button>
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

      <div id="sec-doctrina" style="display:flex;flex-direction:column;gap:12px;">
        ${doctrinalHtml}
      </div>
    `;

    els.contentArea.querySelectorAll('[data-jump]').forEach((btn) => {
      btn.addEventListener('click', () => {
        document.getElementById(btn.dataset.jump)?.scrollIntoView({ behavior: 'smooth', block: 'start' });
      });
    });
  }

  function renderPortada() {
    const p = state.staticBundle?.portada;
    const syncedAt = state.meta.syncedAtMillis
      ? new Date(state.meta.syncedAtMillis).toLocaleString('es-MX', { dateStyle: 'medium', timeStyle: 'short' })
      : 'Copia local';

    els.contentArea.innerHTML = `
      <article class="info-card hero">
        <img src="./assets/logo_ebp.png" alt="Escudo Himnario EBP" style="width:84px;height:84px;border-radius:20px;margin-bottom:10px;" />
        <h2>${escapeHtml(p?.titulo || 'Himnario Cantar de Cantares')}</h2>
        <p style="color:var(--muted);margin-top:0;">${escapeHtml(p?.subtitulo || 'Iglesia del Dios Vivo Columna y Apoyo de la Verdad "El Buen Pastor"')}</p>
        ${
          p?.epigrafe_cita
            ? `<div class="quote-box">“${escapeHtml(p.epigrafe_cita)}”<br><strong style="font-style:normal;font-size:13px;color:var(--primary);">${escapeHtml(p.epigrafe_referencia || '')}</strong></div>`
            : ''
        }
      </article>

      ${
        p?.historia
          ? `<article class="info-card"><h3>Reseña Histórica</h3><div style="white-space:pre-line;">${escapeHtml(p.historia)}</div></article>`
          : ''
      }

      <article class="info-card">
        <h3>Estado de esta versión Web / Escritorio</h3>
        <p style="margin:0 0 8px;">
          <strong>Catálogo:</strong> ${state.hymns.length} himnos · ${state.choruses.length} estribillos · ${state.refrains.length} estribillos oficiales<br>
          <strong>Audios disponibles:</strong> ${state.allSongs.filter((s) => Boolean(s.audioUrl)).length} pistas (.m4a)<br>
          <strong>Audios guardados sin internet:</strong> ${audioPlayer.getState().cachedCount}<br>
          <strong>Última sincronización:</strong> ${escapeHtml(syncedAt)} (v${state.meta.catalogVersion || 1})
        </p>
        <div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:12px;">
          <button class="btn-primary" type="button" id="btn-portada-sync">↻ Sincronizar con Firebase ahora</button>
          <a class="btn-secondary" href="../" style="display:inline-flex;align-items:center;text-decoration:none;">Política de Privacidad</a>
        </div>
      </article>
    `;

    document.getElementById('btn-portada-sync')?.addEventListener('click', () => runFirebaseSync(true));
  }

  // =========================================================================
  // Lector de Cantos (Split-Pane en Escritorio / Overlay en Móvil)
  // =========================================================================

  function getSectionListForSong(song) {
    if (song.section === 'refrains') return state.refrains;
    if (song.section === 'choruses') return state.choruses;
    return state.hymns;
  }

  function openSongByDocId(docId, updateHash = true) {
    const song = state.songByDocId.get(docId);
    if (!song) return;
    state.readerSong = song;
    state.readerList = getSectionListForSong(song);
    state.readerIndex = state.readerList.findIndex((s) => s.docId === song.docId);

    // En escritorio, si estaba en Principios/Portada (wide-catalog), regresar al split-pane
    if (['principios', 'portada'].includes(state.activeNav)) {
      state.activeNav = song.section;
      els.navButtons.forEach((b) => b.classList.toggle('active', b.dataset.nav === state.activeNav));
      els.splitBody.classList.remove('wide-catalog');
    }

    recordHistory(song);
    renderReaderSong(song, true);
    renderContent();

    if (updateHash) {
      history.pushState({ docId: song.docId }, '', `#canto/${encodeURIComponent(song.docId)}`);
    }
  }

  function renderReaderSong(song, scrollToTop = true) {
    els.readerView.classList.remove('desktop-empty', 'distraction-free');
    els.readerEmptyState.classList.add('hidden');
    els.readerActiveShell.classList.remove('hidden');

    const titleDisplay = formatDisplayTitle(song.title);
    const kind = sectionLabel(song.section);

    els.readerKicker.textContent = `${kind.toUpperCase()} ${song.displayNumber}`;
    els.readerHeaderTitle.textContent = titleDisplay;
    els.readerNumberBadge.textContent = `${kind} N.º ${song.displayNumber}`;
    els.readerTitle.textContent = titleDisplay;

    if (song.category) {
      els.readerSubtitle.textContent = song.category;
      els.readerSubtitle.classList.remove('hidden');
    } else {
      els.readerSubtitle.classList.add('hidden');
    }

    els.btnReaderFav.textContent = state.favorites.has(song.docId) ? '★' : '☆';

    const stanzas = song.stanzas && song.stanzas.length > 0
      ? song.stanzas
      : [{ numero_estrofa: '', texto: song.lyricsPlain, es_coro: false }];

    els.readerStanzas.innerHTML = stanzas
      .map((st) => {
        const label = st.es_coro
          ? (st.numero_estrofa && st.numero_estrofa.toLowerCase().includes('coro') ? st.numero_estrofa : 'Coro')
          : (st.numero_estrofa ? `Estrofa ${st.numero_estrofa}` : '');
        return `
          <div class="stanza-block ${st.es_coro ? 'coro' : ''}">
            ${label ? `<span class="stanza-label">${escapeHtml(label)}</span>` : ''}
            <div>${escapeHtml(st.texto)}</div>
          </div>
        `;
      })
      .join('');

    els.btnPrevItem.disabled = state.readerIndex <= 0;
    els.btnNextItem.disabled = state.readerIndex < 0 || state.readerIndex >= state.readerList.length - 1;
    if (scrollToTop) els.readerBody.scrollTop = 0;

    syncAudioUi(audioPlayer.getState());
  }

  function closeReader(fromPopstate = false) {
    if (state.presentationMode) togglePresentationMode(false);
    state.readerSong = null;
    state.readerIndex = -1;
    els.readerView.classList.add('desktop-empty');
    els.readerView.classList.remove('distraction-free');
    els.readerActiveShell.classList.add('hidden');
    els.readerEmptyState.classList.remove('hidden');
    renderContent();

    if (!fromPopstate && location.hash) {
      history.pushState({}, '', location.pathname + location.search);
    }
  }

  function stepReader(delta) {
    if (!state.readerSong || !state.readerList.length) return;
    const nextIdx = state.readerIndex + delta;
    if (nextIdx < 0 || nextIdx >= state.readerList.length) return;
    openSongByDocId(state.readerList[nextIdx].docId, false);
  }

  function togglePresentationMode(forceVal = null) {
    const next = forceVal === null ? !state.presentationMode : Boolean(forceVal);
    if (next && !state.readerSong) return;
    state.presentationMode = next;
    els.readerView.classList.toggle('presentation-mode', next);
    els.btnReaderPresent.classList.toggle('active', next);
    if (next) {
      document.documentElement.requestFullscreen?.().catch(() => {});
    } else if (document.fullscreenElement) {
      document.exitFullscreen?.().catch(() => {});
    }
  }

  // =========================================================================
  // Audio UI + Mini-Player + Auto-Caché
  // =========================================================================

  function buildTrackFromSong(song) {
    return {
      docId: song.docId,
      section: song.section,
      title: `${song.displayNumber ? '#' + song.displayNumber + ' · ' : ''}${formatDisplayTitle(song.title)}`,
      subtitle: sectionLabel(song.section),
      audioUrl: song.audioUrl
    };
  }

  function playAdjacentAudioTrack(direction = 1) {
    const current = audioPlayer.getState().track;
    if (!current) return;
    const pool = state.allSongs.filter((s) => Boolean(s.audioUrl));
    if (!pool.length) return;

    let nextSong = null;
    if (audioPlayer.shuffleEnabled && pool.length > 1) {
      const candidates = pool.filter((s) => s.docId !== current.docId);
      nextSong = candidates[Math.floor(Math.random() * candidates.length)];
    } else {
      const idx = pool.findIndex((s) => s.docId === current.docId);
      const nextIdx = (idx + direction + pool.length) % pool.length;
      nextSong = pool[nextIdx];
    }
    if (nextSong) {
      audioPlayer.playTrack(buildTrackFromSong(nextSong));
    }
  }

  function syncAudioUi(aState) {
    els.audioCacheSummary.textContent = `${aState.cachedCount} audios guardados en este dispositivo`;

    // 1. Tarjeta de audio dentro del canto abierto
    const song = state.readerSong;
    if (song && song.audioUrl) {
      els.readerAudioCard.classList.remove('hidden');
      const isThisActive = aState.track && aState.track.docId === song.docId;
      const isCached = audioPlayer.isCached(song.audioUrl);
      const isCachingNow = aState.cachingUrl === song.audioUrl;

      els.btnSongPlay.textContent = isThisActive && aState.isPlaying ? '⏸' : '▶';
      els.btnSongRepeat.classList.toggle('active', aState.repeatMode !== 'off');
      els.btnSongRepeat.textContent = aState.repeatMode === 'one' ? '🔂' : '🔁';

      if (isCachingNow) {
        els.btnSongCache.textContent = '⏳';
        els.btnSongCache.title = 'Guardando en caché…';
      } else if (isCached) {
        els.btnSongCache.textContent = '✓';
        els.btnSongCache.classList.add('active');
        els.btnSongCache.title = 'Guardado sin internet (toca para quitar de caché)';
      } else {
        els.btnSongCache.textContent = '⬇';
        els.btnSongCache.classList.remove('active');
        els.btnSongCache.title = 'Guardar audio sin internet';
      }

      if (isThisActive) {
        const dur = aState.duration || song.audioDurationSec || 0;
        const pct = dur > 0 ? Math.min(100, (aState.currentTime / dur) * 100) : 0;
        els.songAudioSeek.value = String(Math.round(pct));
        els.songAudioTime.textContent = `${formatTime(aState.currentTime)} / ${formatTime(dur)}`;
        if (aState.isBuffering) {
          els.songAudioStatus.textContent = 'Cargando melodía…';
        } else if (aState.isOfflineSource || isCached) {
          els.songAudioStatus.textContent = aState.isPlaying
            ? 'Reproduciendo · Guardado offline'
            : 'Listo sin internet (caché)';
        } else {
          els.songAudioStatus.textContent = aState.isPlaying ? 'Reproduciendo audio' : 'En pausa';
        }

        if (aState.errorMessage) {
          els.readerAudioError.textContent = aState.errorMessage;
          els.readerAudioError.classList.remove('hidden');
        } else {
          els.readerAudioError.classList.add('hidden');
        }
      } else {
        els.songAudioSeek.value = '0';
        els.songAudioTime.textContent = `0:00 / ${formatTime(song.audioDurationSec || 0)}`;
        els.songAudioStatus.textContent = isCached
          ? 'Audio guardado sin conexión'
          : 'Escuchar melodía (se guarda en caché al reproducir)';
        els.readerAudioError.classList.add('hidden');
      }
    } else {
      els.readerAudioCard.classList.add('hidden');
      els.readerAudioError.classList.add('hidden');
    }

    // 2. Mini-Player persistente inferior
    if (aState.track) {
      els.miniPlayer.classList.remove('hidden');
      document.documentElement.style.setProperty('--mini-player-h', '72px');
      els.miniTitle.textContent = aState.track.title;
      els.miniSubtitle.textContent = aState.isBuffering
        ? 'Cargando…'
        : `${formatTime(aState.currentTime)} / ${formatTime(aState.duration)}${aState.isOfflineSource ? ' · Offline' : ''}`;
      els.btnMiniPlay.textContent = aState.isPlaying ? '⏸' : '▶';
      els.btnMiniRepeat.classList.toggle('active', aState.repeatMode !== 'off');
      els.btnMiniRepeat.textContent = aState.repeatMode === 'one' ? '🔂' : '🔁';
      els.btnMiniShuffle.classList.toggle('active', aState.shuffleEnabled);
      const pct = aState.duration > 0 ? Math.min(100, (aState.currentTime / aState.duration) * 100) : 0;
      els.miniProgressFill.style.width = `${pct}%`;
    } else {
      els.miniPlayer.classList.add('hidden');
      document.documentElement.style.setProperty('--mini-player-h', '0px');
    }
  }

  // =========================================================================
  // Visor de Historias / Avisos de la Iglesia
  // =========================================================================

  function openStoryViewer(index) {
    if (!state.announcements.length || index < 0 || index >= state.announcements.length) return;
    state.storyIndex = index;
    els.storyModal.classList.remove('hidden');
    renderActiveStory();
  }

  function closeStoryViewer() {
    clearTimeout(state.storyTimer);
    state.storyIndex = -1;
    els.storyMediaWrap.innerHTML = '';
    els.storyModal.classList.add('hidden');
  }

  function renderActiveStory() {
    clearTimeout(state.storyTimer);
    const story = state.announcements[state.storyIndex];
    if (!story) {
      closeStoryViewer();
      return;
    }

    els.storyProgressBars.innerHTML = state.announcements
      .map((_, i) => {
        const cls = i < state.storyIndex ? 'done' : '';
        const activeStyle =
          i === state.storyIndex
            ? `width:100%;transition:width ${story.slideDurationSec}s linear;`
            : '';
        return `<div class="story-pbar ${cls}"><div class="story-pbar-fill" style="${i === state.storyIndex ? 'width:0%' : ''}" data-pbar="${i}"></div></div>`;
      })
      .join('');

    requestAnimationFrame(() => {
      const bar = els.storyProgressBars.querySelector(`[data-pbar="${state.storyIndex}"]`);
      if (bar) {
        bar.style.transition = `width ${story.slideDurationSec}s linear`;
        bar.style.width = '100%';
      }
    });

    const bg1 = safeHexColor(story.backgroundColor, '#172A46');
    const bg2 = safeHexColor(story.backgroundGradientEnd, bg1);
    const txtColor = safeHexColor(story.textColor, '#FFFFFF');
    els.storyStage.style.background = `linear-gradient(155deg, ${bg1}, ${bg2})`;
    els.storyStage.style.color = txtColor;

    els.storyViewerTitle.textContent = story.title || 'Avisos EBP';
    els.storyViewerTime.textContent = story.createdAtMillis
      ? new Date(story.createdAtMillis).toLocaleDateString('es-MX', { day: 'numeric', month: 'short' })
      : 'Iglesia El Buen Pastor';

    const mediaUrl = safeHttpUrl(story.mediaUrl);
    if (story.mediaType === 'image' && mediaUrl) {
      els.storyMediaWrap.innerHTML = `
        <img src="${escapeHtml(mediaUrl)}" alt="${escapeHtml(story.title || 'Aviso')}" />
        ${story.text ? `<p style="margin:12px 0 0;font-size:15px;line-height:1.45;">${escapeHtml(story.text)}</p>` : ''}
      `;
    } else if (story.mediaType === 'video' && mediaUrl) {
      els.storyMediaWrap.innerHTML = `
        <video src="${escapeHtml(mediaUrl)}" controls autoplay playsinline></video>
        ${story.text ? `<p style="margin:10px 0 0;font-size:14px;">${escapeHtml(story.text)}</p>` : ''}
      `;
    } else {
      const fontFamily = story.fontStyle === 'serif' ? 'var(--font-serif)' : 'var(--font-ui)';
      const fontWeight = story.fontStyle === 'bold' ? '800' : '500';
      els.storyMediaWrap.innerHTML = `
        <div class="story-text-body" style="font-family:${fontFamily};font-weight:${fontWeight};color:${txtColor};">
          ${escapeHtml(story.text || story.title)}
        </div>
      `;
    }

    const attUrl = safeHttpUrl(story.attachmentUrl);
    if (attUrl) {
      els.storyFooter.classList.remove('hidden');
      els.storyFooter.innerHTML = `
        <a class="story-attachment-link" href="${escapeHtml(attUrl)}" target="_blank" rel="noopener noreferrer">
          📎 ${escapeHtml(story.attachmentName || 'Ver archivo adjunto')}${story.attachmentSizeLabel ? ` (${escapeHtml(story.attachmentSizeLabel)})` : ''}
        </a>
      `;
    } else {
      els.storyFooter.classList.add('hidden');
      els.storyFooter.innerHTML = '';
    }

    if (story.mediaType !== 'video') {
      state.storyTimer = setTimeout(() => {
        if (state.storyIndex + 1 < state.announcements.length) {
          state.storyIndex += 1;
          renderActiveStory();
        } else {
          closeStoryViewer();
        }
      }, story.slideDurationSec * 1000);
    }
  }

  // =========================================================================
  // Compositor para Compartir (Imagen PNG personalizada / Texto)
  // =========================================================================

  function loadImageCached(src) {
    if (!src) return Promise.resolve(null);
    if (imageCache.has(src)) return imageCache.get(src);
    const p = new Promise((resolve) => {
      const img = new Image();
      img.crossOrigin = 'anonymous';
      img.onload = () => resolve(img);
      img.onerror = () => resolve(null);
      img.src = src;
    });
    imageCache.set(src, p);
    return p;
  }

  function getSelectedStanzasForShare() {
    const song = state.readerSong;
    if (!song) return [];
    const list = song.stanzas && song.stanzas.length > 0
      ? song.stanzas
      : [{ numero_estrofa: '', texto: song.lyricsPlain, es_coro: false }];
    if (state.shareSelectedStanzas.size === 0) return list;
    return list.filter((_, idx) => state.shareSelectedStanzas.has(idx));
  }

  function buildSharePlainText() {
    const song = state.readerSong;
    if (!song) return '';
    const blocks = getSelectedStanzasForShare().map((st) => {
      const head = st.es_coro ? 'CORO:' : (st.numero_estrofa ? `${st.numero_estrofa}.` : '');
      return head ? `${head}\n${st.texto}` : st.texto;
    });
    return `*${sectionLabel(song.section)} ${song.displayNumber} — ${formatDisplayTitle(song.title)}*\n\n${blocks.join('\n\n')}\n\n— ${FOOTER_LEGEND}`;
  }

  function wrapCanvasText(ctx, text, maxWidth) {
    const lines = [];
    for (const para of String(text || '').split('\n')) {
      const words = para.split(' ');
      let current = '';
      for (const word of words) {
        const test = current ? `${current} ${word}` : word;
        if (ctx.measureText(test).width > maxWidth && current) {
          lines.push(current);
          current = word;
        } else {
          current = test;
        }
      }
      lines.push(current);
    }
    return lines;
  }

  async function renderShareCardImage() {
    const song = state.readerSong;
    if (!song) return;
    const bg = SHARE_BACKGROUNDS.find((b) => b.id === state.shareBgId) || SHARE_BACKGROUNDS[0];
    const stanzas = getSelectedStanzasForShare();

    const W = 1080;
    const padX = 86;
    const contentW = W - padX * 2;
    const measureCanvas = document.createElement('canvas');
    const mctx = measureCanvas.getContext('2d');

    mctx.font = '700 44px Lora, Georgia, serif';
    const titleLines = wrapCanvasText(mctx, formatDisplayTitle(song.title), contentW);

    const fontSize = stanzas.length > 5 ? 28 : 34;
    const lineH = Math.round(fontSize * 1.52);
    mctx.font = `400 ${fontSize}px Lora, Georgia, serif`;

    const renderedBlocks = stanzas.map((st) => ({
      isCoro: st.es_coro,
      label: st.es_coro ? 'CORO' : (st.numero_estrofa ? `ESTROFA ${st.numero_estrofa}` : ''),
      lines: wrapCanvasText(mctx, st.texto, contentW - (st.es_coro ? 44 : 0))
    }));

    let bodyH = 0;
    for (const b of renderedBlocks) {
      bodyH += (b.label ? 30 : 0) + b.lines.length * lineH + (b.isCoro ? 52 : 28);
    }

    const H = Math.max(1080, Math.min(2600, 310 + titleLines.length * 56 + bodyH + 140));
    const canvas = document.createElement('canvas');
    canvas.width = W;
    canvas.height = H;
    const ctx = canvas.getContext('2d');

    const grad = ctx.createLinearGradient(0, 0, 0, H);
    grad.addColorStop(0, bg.top);
    grad.addColorStop(1, bg.bottom);
    ctx.fillStyle = grad;
    ctx.fillRect(0, 0, W, H);

    if (bg.imgSrc) {
      const bgImg = await loadImageCached(bg.imgSrc);
      if (bgImg) {
        const scale = Math.max(W / bgImg.width, H / bgImg.height);
        const dw = bgImg.width * scale;
        const dh = bgImg.height * scale;
        ctx.drawImage(bgImg, (W - dw) / 2, (H - dh) / 2, dw, dh);
      }
      if (bg.overlay) {
        ctx.fillStyle = bg.overlay;
        ctx.fillRect(0, 0, W, H);
      }
    }

    // Header badge + logo
    const logo = await loadImageCached('./assets/logo_ebp.png');
    if (logo) {
      ctx.save();
      ctx.beginPath();
      ctx.roundRect(padX, 68, 72, 72, 18);
      ctx.clip();
      ctx.drawImage(logo, padX, 68, 72, 72);
      ctx.restore();
    }

    ctx.fillStyle = bg.accent;
    ctx.font = '800 24px "Plus Jakarta Sans", system-ui, sans-serif';
    ctx.fillText(`${sectionLabel(song.section).toUpperCase()} N.º ${song.displayNumber}`, padX + 92, 102);

    ctx.fillStyle = bg.secondaryText;
    ctx.font = '600 21px "Plus Jakarta Sans", system-ui, sans-serif';
    ctx.fillText('HIMNARIO EBP', padX + 92, 132);

    // Title
    let y = 205;
    ctx.fillStyle = bg.primaryText;
    ctx.font = '700 44px Lora, Georgia, serif';
    for (const line of titleLines) {
      ctx.fillText(line, padX, y);
      y += 56;
    }

    y += 16;
    ctx.fillStyle = bg.accent;
    ctx.fillRect(padX, y, 110, 4);
    y += 42;

    // Stanzas
    for (const b of renderedBlocks) {
      const blockH = (b.label ? 30 : 0) + b.lines.length * lineH + (b.isCoro ? 34 : 0);
      if (y + blockH > H - 120) break;

      if (b.isCoro) {
        ctx.fillStyle = bg.coroBg;
        ctx.beginPath();
        ctx.roundRect(padX - 8, y - 24, contentW + 16, blockH + 14, 18);
        ctx.fill();
        ctx.fillStyle = bg.accent;
        ctx.fillRect(padX - 8, y - 24, 6, blockH + 14);
      }

      const tx = b.isCoro ? padX + 20 : padX;
      if (b.label) {
        ctx.fillStyle = bg.accent;
        ctx.font = '800 18px "Plus Jakarta Sans", system-ui, sans-serif';
        ctx.fillText(b.label, tx, y);
        y += 30;
      }

      ctx.fillStyle = bg.primaryText;
      ctx.font = `400 ${fontSize}px Lora, Georgia, serif`;
      for (const line of b.lines) {
        ctx.fillText(line, tx, y);
        y += lineH;
      }
      y += b.isCoro ? 38 : 26;
    }

    // Footer
    ctx.fillStyle = bg.secondaryText;
    ctx.font = '600 19px "Plus Jakarta Sans", system-ui, sans-serif';
    ctx.fillText(FOOTER_LEGEND, padX, H - 56);

    canvas.toBlob((blob) => {
      if (!blob) return;
      state.shareBlob = blob;
      if (state.sharePreviewUrl) URL.revokeObjectURL(state.sharePreviewUrl);
      state.sharePreviewUrl = URL.createObjectURL(blob);
      els.sharePreviewImg.src = state.sharePreviewUrl;
    }, 'image/png');
  }

  function openShareSheet() {
    if (!state.readerSong) return;
    state.shareSelectedStanzas = new Set();
    els.shareSheetTitle.textContent = `Compartir ${sectionLabel(state.readerSong.section)} ${state.readerSong.displayNumber}`;
    els.shareSheet.classList.remove('hidden');
    renderShareControls();
  }

  function closeShareSheet() {
    els.shareSheet.classList.add('hidden');
  }

  function renderShareControls() {
    const isImg = state.shareFormat === 'image';
    els.shareModeImage.classList.toggle('active', isImg);
    els.shareModeText.classList.toggle('active', !isImg);
    els.shareImagePane.classList.toggle('hidden', !isImg);
    els.shareTextPane.classList.toggle('hidden', isImg);

    els.shareBgList.innerHTML = SHARE_BACKGROUNDS.map(
      (b) => `<button class="swatch-btn ${state.shareBgId === b.id ? 'active' : ''}" type="button" data-share-bg="${b.id}">${escapeHtml(b.label)}</button>`
    ).join('');

    const stanzas = state.readerSong?.stanzas || [];
    if (stanzas.length > 1) {
      els.shareStanzaWrap.classList.remove('hidden');
      const allSelected = state.shareSelectedStanzas.size === 0;
      els.shareStanzaList.innerHTML =
        `<button class="jump-chip ${allSelected ? 'active' : ''}" type="button" data-stanza-idx="all">Todas</button>` +
        stanzas
          .map((st, idx) => {
            const label = st.es_coro ? 'Coro' : `Est. ${st.numero_estrofa || idx + 1}`;
            const active = state.shareSelectedStanzas.has(idx);
            return `<button class="jump-chip ${active ? 'active' : ''}" type="button" data-stanza-idx="${idx}">${escapeHtml(label)}</button>`;
          })
          .join('');
    } else {
      els.shareStanzaWrap.classList.add('hidden');
    }

    els.shareTextPreview.textContent = buildSharePlainText();
    if (isImg) renderShareCardImage();
  }

  // =========================================================================
  // Sincronización Firebase + Service Worker
  // =========================================================================

  async function runFirebaseSync(force = false) {
    if (state.isSyncing) return;
    if (navigator.onLine === false) {
      updateHeaderSubtitles();
      if (force) showToast('Sin conexión a internet. Mostrando catálogo local.');
      return;
    }

    state.isSyncing = true;
    updateHeaderSubtitles();
    try {
      const res = await window.HimnarioSync.syncFromFirebase({ force });
      if (res && res.meta) state.meta = res.meta;
      if (res && Array.isArray(res.announcements)) state.announcements = res.announcements;
      if (res && res.catalog) {
        setCatalogData(res.catalog);
      }
      renderContent();
      if (force) {
        showToast(
          res.status === 'updated'
            ? `Catálogo actualizado (v${state.meta.catalogVersion}).`
            : `Todo está al día (v${state.meta.catalogVersion}).`
        );
      }
    } catch (err) {
      if (force) showToast('No se pudo sincronizar ahora; conservando datos locales.');
    } finally {
      state.isSyncing = false;
      updateHeaderSubtitles();
    }
  }

  function registerServiceWorker() {
    if ('serviceWorker' in navigator) {
      navigator.serviceWorker.register('./sw.js').catch(() => {});
    }
  }

  // =========================================================================
  // Eventos e Interacciones (Móvil + Atajos de Escritorio)
  // =========================================================================

  function wireEvents() {
    els.brandHomeTrigger.addEventListener('click', () => setActiveNav('inicio'));
    els.btnDesktopSync.addEventListener('click', () => runFirebaseSync(true));
    els.btnMobileSync.addEventListener('click', () => runFirebaseSync(true));
    els.btnForceSyncSheet.addEventListener('click', () => {
      els.themeSheet.classList.add('hidden');
      runFirebaseSync(true);
    });

    els.btnTheme.addEventListener('click', () => els.themeSheet.classList.remove('hidden'));
    els.btnDesktopTheme.addEventListener('click', () => els.themeSheet.classList.remove('hidden'));
    els.btnReaderTheme.addEventListener('click', () => els.themeSheet.classList.remove('hidden'));
    els.btnCloseTheme.addEventListener('click', () => els.themeSheet.classList.add('hidden'));
    els.themeSheet.addEventListener('click', (e) => {
      if (e.target === els.themeSheet) els.themeSheet.classList.add('hidden');
    });

    els.btnPortada.addEventListener('click', () => setActiveNav('portada'));

    els.themeModeBtns.forEach((btn) => {
      btn.addEventListener('click', () => {
        state.themeMode = btn.dataset.themeMode;
        try {
          localStorage.setItem(STORAGE_KEYS.THEME_MODE, state.themeMode);
        } catch (_) {}
        applyTheme();
      });
    });

    els.paletteList.addEventListener('click', (e) => {
      const card = e.target.closest('[data-select-palette]');
      if (!card) return;
      state.palette = card.dataset.selectPalette;
      try {
        localStorage.setItem(STORAGE_KEYS.PALETTE, state.palette);
      } catch (_) {}
      applyTheme();
    });

    els.alignButtons.forEach((btn) => {
      btn.addEventListener('click', () => setTextAlign(btn.dataset.align));
    });

    els.btnFontDec.addEventListener('click', () => changeFontSize(-2));
    els.btnFontInc.addEventListener('click', () => changeFontSize(2));
    els.btnThemeFontDec.addEventListener('click', () => changeFontSize(-2));
    els.btnThemeFontInc.addEventListener('click', () => changeFontSize(2));
    els.btnWakeLock.addEventListener('click', toggleWakeLock);

    els.navButtons.forEach((btn) => {
      btn.addEventListener('click', () => setActiveNav(btn.dataset.nav));
    });

    els.searchInput.addEventListener('input', (e) => {
      state.query = e.target.value;
      els.btnClearSearch.classList.toggle('hidden', state.query.length === 0);
      renderContent();
    });

    els.btnClearSearch.addEventListener('click', () => {
      state.query = '';
      els.searchInput.value = '';
      els.btnClearSearch.classList.add('hidden');
      renderContent();
      els.searchInput.focus();
    });

    // Delegación de clics en el catálogo/inicio
    els.contentArea.addEventListener('click', (e) => {
      const favBtn = e.target.closest('[data-toggle-fav]');
      if (favBtn) {
        toggleFavorite(favBtn.dataset.toggleFav, e);
        return;
      }
      const storyBtn = e.target.closest('[data-open-story]');
      if (storyBtn) {
        openStoryViewer(parseInt(storyBtn.dataset.openStory, 10));
        return;
      }
      const jumpBtn = e.target.closest('[data-jump-nav]');
      if (jumpBtn) {
        setActiveNav(jumpBtn.dataset.jumpNav);
        return;
      }
      const songCard = e.target.closest('[data-open-song]');
      if (songCard) {
        openSongByDocId(songCard.dataset.openSong, true);
      }
    });

    els.contentArea.addEventListener('keydown', (e) => {
      if (e.key === 'Enter') {
        const songCard = e.target.closest('[data-open-song]');
        if (songCard) openSongByDocId(songCard.dataset.openSong, true);
      }
    });

    // Controles del Lector
    els.btnReaderBack.addEventListener('click', () => {
      if (state.presentationMode) {
        togglePresentationMode(false);
      } else {
        closeReader(false);
      }
    });

    els.btnReaderFav.addEventListener('click', () => {
      if (state.readerSong) toggleFavorite(state.readerSong.docId);
    });

    els.btnReaderPresent.addEventListener('click', () => togglePresentationMode());
    els.btnReaderShare.addEventListener('click', openShareSheet);
    els.btnPrevItem.addEventListener('click', () => stepReader(-1));
    els.btnNextItem.addEventListener('click', () => stepReader(1));

    els.readerBody.addEventListener('click', (e) => {
      if (isDesktopViewport() || e.target.closest('button, input, a')) return;
      els.readerView.classList.toggle('distraction-free');
    });

    // Controles de Audio
    audioPlayer.subscribe(syncAudioUi);
    audioPlayer.onAutoAdvance = () => playAdjacentAudioTrack(1);
    audioPlayer.onNextPrev = (dir) => playAdjacentAudioTrack(dir);

    els.btnSongPlay.addEventListener('click', () => {
      if (!state.readerSong || !state.readerSong.audioUrl) return;
      audioPlayer.playTrack(buildTrackFromSong(state.readerSong));
    });

    els.songAudioSeek.addEventListener('input', (e) => {
      const aState = audioPlayer.getState();
      if (!state.readerSong || !aState.track || aState.track.docId !== state.readerSong.docId) return;
      const pct = Number(e.target.value) / 100;
      if (aState.duration > 0) audioPlayer.seekTo(aState.duration * pct);
    });

    els.btnSongRepeat.addEventListener('click', () => audioPlayer.cycleRepeatMode());
    els.btnSongCache.addEventListener('click', async () => {
      if (!state.readerSong || !state.readerSong.audioUrl) return;
      const url = state.readerSong.audioUrl;
      if (audioPlayer.isCached(url)) {
        await audioPlayer.deleteCachedAudio(url);
        showToast('Audio eliminado de la caché offline.');
      } else {
        const ok = await audioPlayer.cacheAudioInBackground(url, { silent: false });
        showToast(ok ? 'Audio guardado para escuchar sin internet.' : 'No se pudo guardar en caché ahora.');
      }
      renderContent();
    });

    els.btnMiniOpen.addEventListener('click', () => {
      const track = audioPlayer.getState().track;
      if (track) openSongByDocId(track.docId, true);
    });
    els.btnMiniPlay.addEventListener('click', () => audioPlayer.togglePlayPause());
    els.btnMiniPrev.addEventListener('click', () => playAdjacentAudioTrack(-1));
    els.btnMiniNext.addEventListener('click', () => playAdjacentAudioTrack(1));
    els.btnMiniRepeat.addEventListener('click', () => audioPlayer.cycleRepeatMode());
    els.btnMiniShuffle.addEventListener('click', () => audioPlayer.toggleShuffle());
    els.btnMiniClose.addEventListener('click', () => audioPlayer.stop());

    // Historias
    els.btnCloseStory.addEventListener('click', closeStoryViewer);
    els.btnStoryPrev.addEventListener('click', () => {
      if (state.storyIndex > 0) {
        state.storyIndex -= 1;
        renderActiveStory();
      }
    });
    els.btnStoryNext.addEventListener('click', () => {
      if (state.storyIndex + 1 < state.announcements.length) {
        state.storyIndex += 1;
        renderActiveStory();
      } else {
        closeStoryViewer();
      }
    });
    els.storyModal.addEventListener('click', (e) => {
      if (e.target === els.storyModal) closeStoryViewer();
    });

    // Compartir
    els.btnCloseShare.addEventListener('click', closeShareSheet);
    els.shareSheet.addEventListener('click', (e) => {
      if (e.target === els.shareSheet) closeShareSheet();
    });
    els.shareModeImage.addEventListener('click', () => {
      state.shareFormat = 'image';
      renderShareControls();
    });
    els.shareModeText.addEventListener('click', () => {
      state.shareFormat = 'text';
      renderShareControls();
    });
    els.shareBgList.addEventListener('click', (e) => {
      const btn = e.target.closest('[data-share-bg]');
      if (!btn) return;
      state.shareBgId = btn.dataset.shareBg;
      try {
        localStorage.setItem(STORAGE_KEYS.SHARE_BG, state.shareBgId);
      } catch (_) {}
      renderShareControls();
    });
    els.shareStanzaList.addEventListener('click', (e) => {
      const btn = e.target.closest('[data-stanza-idx]');
      if (!btn) return;
      const val = btn.dataset.stanzaIdx;
      if (val === 'all') {
        state.shareSelectedStanzas = new Set();
      } else {
        const idx = parseInt(val, 10);
        if (state.shareSelectedStanzas.has(idx)) state.shareSelectedStanzas.delete(idx);
        else state.shareSelectedStanzas.add(idx);
      }
      renderShareControls();
    });
    els.btnDownloadImg.addEventListener('click', () => {
      if (!state.shareBlob || !state.readerSong) return;
      const a = document.createElement('a');
      a.href = URL.createObjectURL(state.shareBlob);
      a.download = `himnario-ebp-${state.readerSong.displayNumber || 'canto'}.png`;
      a.click();
      showToast('Imagen descargada.');
    });
    els.btnSendImg.addEventListener('click', async () => {
      if (!state.shareBlob || !state.readerSong) return;
      const file = new File([state.shareBlob], `himnario-ebp-${state.readerSong.displayNumber || 'canto'}.png`, {
        type: 'image/png'
      });
      if (navigator.canShare && navigator.canShare({ files: [file] })) {
        try {
          await navigator.share({ files: [file], title: formatDisplayTitle(state.readerSong.title) });
          return;
        } catch (_) {}
      }
      els.btnDownloadImg.click();
    });
    els.btnCopyText.addEventListener('click', async () => {
      const txt = buildSharePlainText();
      try {
        await navigator.clipboard.writeText(txt);
        showToast('Letra copiada al portapapeles.');
      } catch (_) {
        showToast('No se pudo copiar automáticamente.');
      }
    });
    els.btnSendWaText.addEventListener('click', () => {
      const txt = encodeURIComponent(buildSharePlainText());
      window.open(`https://wa.me/?text=${txt}`, '_blank', 'noopener,noreferrer');
    });

    // Instalación PWA (Móvil y Escritorio)
    window.addEventListener('beforeinstallprompt', (e) => {
      e.preventDefault();
      state.deferredPrompt = e;
      els.btnInstall.classList.remove('hidden');
      els.btnDesktopInstall.classList.remove('hidden');
    });

    const handleInstallClick = async () => {
      if (!state.deferredPrompt) return;
      state.deferredPrompt.prompt();
      await state.deferredPrompt.userChoice;
      state.deferredPrompt = null;
      els.btnInstall.classList.add('hidden');
      els.btnDesktopInstall.classList.add('hidden');
    };
    els.btnInstall.addEventListener('click', handleInstallClick);
    els.btnDesktopInstall.addEventListener('click', handleInstallClick);

    window.addEventListener('appinstalled', () => {
      els.btnInstall.classList.add('hidden');
      els.btnDesktopInstall.classList.add('hidden');
      showToast('Himnario EBP instalado en tu dispositivo.');
    });

    window.addEventListener('online', () => {
      updateHeaderSubtitles();
      runFirebaseSync(false);
    });
    window.addEventListener('offline', updateHeaderSubtitles);

    if (window.matchMedia) {
      window.matchMedia('(prefers-color-scheme: dark)').addEventListener('change', () => {
        if (state.themeMode === 'system') applyTheme();
      });
    }

    document.addEventListener('fullscreenchange', () => {
      if (!document.fullscreenElement && state.presentationMode) {
        state.presentationMode = false;
        els.readerView.classList.remove('presentation-mode');
        els.btnReaderPresent.classList.remove('active');
      }
    });

    // Atajos de teclado para Escritorio
    document.addEventListener('keydown', (e) => {
      const inInput =
        document.activeElement &&
        ['INPUT', 'TEXTAREA'].includes(document.activeElement.tagName);

      if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'k') {
        e.preventDefault();
        if (['principios', 'portada'].includes(state.activeNav)) setActiveNav('inicio');
        els.searchInput.focus();
        els.searchInput.select();
        return;
      }

      if (e.key === 'Escape') {
        if (!els.storyModal.classList.contains('hidden')) closeStoryViewer();
        else if (!els.shareSheet.classList.contains('hidden')) closeShareSheet();
        else if (!els.themeSheet.classList.contains('hidden')) els.themeSheet.classList.add('hidden');
        else if (state.presentationMode) togglePresentationMode(false);
        else if (inInput && state.query) {
          state.query = '';
          els.searchInput.value = '';
          els.btnClearSearch.classList.add('hidden');
          renderContent();
        }
        return;
      }

      if (!els.storyModal.classList.contains('hidden')) {
        if (e.key === 'ArrowRight') els.btnStoryNext.click();
        if (e.key === 'ArrowLeft') els.btnStoryPrev.click();
        return;
      }

      if (inInput) return;

      if (e.key === '/') {
        e.preventDefault();
        if (['principios', 'portada'].includes(state.activeNav)) setActiveNav('inicio');
        els.searchInput.focus();
      } else if (e.key === 'ArrowRight' && state.readerSong) {
        stepReader(1);
      } else if (e.key === 'ArrowLeft' && state.readerSong) {
        stepReader(-1);
      } else if ((e.key === 'f' || e.key === 'F') && state.readerSong) {
        e.preventDefault();
        togglePresentationMode();
      } else if (e.key === ' ' && audioPlayer.getState().track) {
        e.preventDefault();
        audioPlayer.togglePlayPause();
      } else if (e.key === '+' || e.key === '=') {
        changeFontSize(2);
      } else if (e.key === '-') {
        changeFontSize(-2);
      }
    });

    window.addEventListener('popstate', applyHashRoute);
  }

  function applyHashRoute() {
    const hash = decodeURIComponent(location.hash || '');
    if (hash.startsWith('#canto/')) {
      const raw = hash.slice('#canto/'.length);
      if (state.songByDocId.has(raw)) {
        openSongByDocId(raw, false);
        return;
      }
      const byNum = state.hymns.find((h) => h.displayNumber === raw || String(h.numberBase) === raw);
      if (byNum) {
        openSongByDocId(byNum.docId, false);
        return;
      }
    } else if (hash.startsWith('#estribillo/')) {
      const raw = hash.slice('#estribillo/'.length);
      const byNum = state.refrains.find((r) => r.displayNumber === raw || String(r.numberBase) === raw);
      if (byNum) {
        openSongByDocId(byNum.docId, false);
        return;
      }
    } else if (hash.startsWith('#seccion/')) {
      const sec = hash.slice('#seccion/'.length);
      if (['inicio', 'hymns', 'choruses', 'refrains', 'favoritos', 'historial', 'principios', 'portada'].includes(sec)) {
        setActiveNav(sec);
        return;
      }
    } else if (hash === '#portada') {
      setActiveNav('portada');
      return;
    } else if (!isDesktopViewport() && state.readerSong) {
      closeReader(true);
    }
  }

  // =========================================================================
  // Inicialización Instantánea (Offline-First + Sync en Segundo Plano)
  // =========================================================================

  async function init() {
    loadPreferences();
    wireEvents();
    registerServiceWorker();

    // 1. Cargar en paralelo: caché IndexedDB + copia estática base (Principios/Portada + respaldo offline)
    const [localCache, staticData] = await Promise.all([
      window.HimnarioSync.loadLocalCache().catch(() => null),
      fetch('./himnario.json')
        .then((r) => (r.ok ? r.json() : null))
        .catch(() => null)
    ]);

    state.staticBundle = staticData;

    if (localCache && localCache.meta) {
      state.meta = localCache.meta;
    }
    if (localCache && Array.isArray(localCache.announcements)) {
      state.announcements = localCache.announcements;
    }

    if (localCache && localCache.catalog && localCache.catalog.hymns?.length > 0) {
      setCatalogData(localCache.catalog);
    } else if (staticData) {
      setCatalogData(window.HimnarioSync.convertStaticBundle(staticData));
    }

    if (state.allSongs.length > 0) {
      renderContent();
      applyHashRoute();
    }

    // 2. Sincronizar silenciosamente con Firebase Firestore (trae los 655 audios, coritos e historias vigentes)
    runFirebaseSync(false).then(() => {
      if (state.allSongs.length === 0) {
        els.loadingState.innerHTML =
          '<p>Conéctate a internet la primera vez para descargar el catálogo del himnario.</p>';
      } else {
        applyHashRoute();
      }
    });
  }

  init();
})();
