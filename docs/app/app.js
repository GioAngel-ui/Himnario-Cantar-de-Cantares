(() => {
  'use strict';

  const STORAGE_KEYS = {
    FAVS: 'ebp_favorites_v1',
    HISTORY: 'ebp_history_v1',
    FONT_SIZE: 'ebp_font_size_v1',
    THEME: 'ebp_theme_v1'
  };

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
    theme: 'light',
    readerItem: null, // { type: 'canto' | 'estribillo', data: ... }
    deferredPrompt: null,
    vocab: []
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
    offlinePill: document.getElementById('offline-pill')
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
      const savedTheme = localStorage.getItem(STORAGE_KEYS.THEME);
      if (savedTheme === 'dark' || savedTheme === 'light') {
        state.theme = savedTheme;
      }
    } catch (_) {
      // Ignore storage errors in restricted environments
    }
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
    const isDark = state.theme === 'dark';
    document.documentElement.classList.toggle('dark', isDark);
    const icon = isDark ? '☀️' : '🌙';
    els.btnTheme.textContent = icon;
    els.btnReaderTheme.textContent = icon;
    const metaTheme = document.querySelector('meta[name="theme-color"]');
    if (metaTheme) {
      metaTheme.setAttribute('content', isDark ? '#161920' : '#7B2828');
    }
  }

  function toggleTheme() {
    state.theme = state.theme === 'dark' ? 'light' : 'dark';
    try {
      localStorage.setItem(STORAGE_KEYS.THEME, state.theme);
    } catch (_) {}
    applyTheme();
  }

  function updateFavBadge() {
    const count = state.favorites.size;
    els.favBadge.textContent = String(count);
    els.favBadge.classList.toggle('hidden', count === 0);
  }

  function updateFontDisplay() {
    els.fontSizeValue.textContent = String(state.fontSize);
    els.readerStanzas.style.fontSize = `${state.fontSize}px`;
  }

  function changeFontSize(delta) {
    state.fontSize = Math.max(14, Math.min(32, state.fontSize + delta));
    try {
      localStorage.setItem(STORAGE_KEYS.FONT_SIZE, String(state.fontSize));
    } catch (_) {}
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

  async function shareCurrentItem(preferWhatsapp = false) {
    const text = formatShareText();
    if (!text) return;

    if (!preferWhatsapp && navigator.share) {
      try {
        await navigator.share({
          title: 'Himnario EBP',
          text
        });
        return;
      } catch (_) {
        // Fallback to WhatsApp URL if user cancelled or unsupported
      }
    }
    const waUrl = `https://wa.me/?text=${encodeURIComponent(text)}`;
    window.open(waUrl, '_blank', 'noopener,noreferrer');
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
    els.btnTheme.addEventListener('click', toggleTheme);
    els.btnReaderTheme.addEventListener('click', toggleTheme);
    els.btnPortada.addEventListener('click', () => openPortada(true));
    els.btnPortadaBack.addEventListener('click', () => closePortada(false));
    els.btnReaderBack.addEventListener('click', () => closeReader(false));

    els.btnReaderFav.addEventListener('click', () => {
      if (state.readerItem && state.readerItem.type === 'canto') {
        toggleFavorite(String(state.readerItem.data.numero));
      }
    });

    els.btnReaderShare.addEventListener('click', () => shareCurrentItem(false));
    els.btnWhatsapp.addEventListener('click', () => shareCurrentItem(true));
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
