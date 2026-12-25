/**
 * Himnario EBP — Reproductor de audio .m4a/.mp3 con Auto-Caché Offline (Cache Storage API)
 * Guarda cada audio automáticamente la primera vez que se reproduce para ahorrar datos
 * y permitir reproducción sin internet, con respaldo transparente si el servidor no habilita CORS.
 */
(function (global) {
  'use strict';

  const AUDIO_CACHE_NAME = 'himnario-ebp-audio-v1';
  const AUDIO_INDEX_KEY = 'ebp_cached_audio_urls_v1';

  class WebHymnAudioPlayer {
    constructor() {
      this.audio = new Audio();
      this.audio.preload = 'metadata';
      this.currentBlobUrl = null;
      this.listeners = new Set();
      this.cachedUrls = new Set();
      this.activeTrack = null;
      this.repeatMode = 'off'; // 'off' | 'one' | 'all'
      this.shuffleEnabled = false;
      this.isBuffering = false;
      this.isPlaying = false;
      this.isOfflineSource = false;
      this.cachingUrl = null;
      this.errorMessage = null;
      this.onAutoAdvance = null;
      this.onNextPrev = null;

      this._loadCachedIndex();
      this._wireAudioEvents();
      this._syncCacheStorageIndex();
    }

    _loadCachedIndex() {
      try {
        const raw = JSON.parse(localStorage.getItem(AUDIO_INDEX_KEY) || '[]');
        if (Array.isArray(raw)) {
          raw.forEach((u) => this.cachedUrls.add(String(u)));
        }
      } catch (_) {}
    }

    _saveCachedIndex() {
      try {
        localStorage.setItem(AUDIO_INDEX_KEY, JSON.stringify(Array.from(this.cachedUrls)));
      } catch (_) {}
    }

    async _syncCacheStorageIndex() {
      if (!('caches' in global)) return;
      try {
        const cache = await caches.open(AUDIO_CACHE_NAME);
        const keys = await cache.keys();
        this.cachedUrls.clear();
        keys.forEach((req) => this.cachedUrls.add(req.url));
        this._saveCachedIndex();
        this.emit();
      } catch (_) {}
    }

    subscribe(fn) {
      this.listeners.add(fn);
      fn(this.getState());
      return () => this.listeners.delete(fn);
    }

    getState() {
      const duration = Number.isFinite(this.audio.duration) ? this.audio.duration : 0;
      const currentTime = Number.isFinite(this.audio.currentTime) ? this.audio.currentTime : 0;
      return {
        track: this.activeTrack,
        isPlaying: this.isPlaying,
        isBuffering: this.isBuffering,
        isOfflineSource: this.isOfflineSource,
        cachingUrl: this.cachingUrl,
        repeatMode: this.repeatMode,
        shuffleEnabled: this.shuffleEnabled,
        duration,
        currentTime,
        errorMessage: this.errorMessage,
        cachedCount: this.cachedUrls.size
      };
    }

    emit() {
      const snapshot = this.getState();
      this.listeners.forEach((fn) => {
        try {
          fn(snapshot);
        } catch (_) {}
      });
    }

    isCached(url) {
      return Boolean(url && this.cachedUrls.has(String(url).trim()));
    }

    _revokeBlob() {
      if (this.currentBlobUrl) {
        try {
          URL.revokeObjectURL(this.currentBlobUrl);
        } catch (_) {}
        this.currentBlobUrl = null;
      }
    }

    _wireAudioEvents() {
      this.audio.addEventListener('playing', () => {
        this.isBuffering = false;
        this.isPlaying = true;
        this.errorMessage = null;
        this._updateMediaSession();
        this.emit();
      });

      this.audio.addEventListener('pause', () => {
        this.isPlaying = false;
        this.emit();
      });

      this.audio.addEventListener('waiting', () => {
        this.isBuffering = true;
        this.emit();
      });

      this.audio.addEventListener('canplay', () => {
        this.isBuffering = false;
        this.emit();
      });

      this.audio.addEventListener('timeupdate', () => {
        this.emit();
      });

      this.audio.addEventListener('loadedmetadata', () => {
        this.emit();
      });

      this.audio.addEventListener('ended', () => {
        this.isPlaying = false;
        if (this.repeatMode === 'one') {
          this.audio.currentTime = 0;
          this.audio.play().catch(() => {});
        } else if (this.repeatMode === 'all' && typeof this.onAutoAdvance === 'function') {
          this.onAutoAdvance();
        } else {
          this.emit();
        }
      });

      this.audio.addEventListener('error', () => {
        this.isBuffering = false;
        this.isPlaying = false;
        if (this.activeTrack) {
          this.errorMessage =
            navigator.onLine === false
              ? 'Sin conexión. Reproduce o guarda este canto con internet una vez para escucharlo offline.'
              : 'No se pudo reproducir el audio. Verifica tu conexión o intenta de nuevo.';
        }
        this.emit();
      });
    }

    _updateMediaSession() {
      if (!('mediaSession' in navigator) || !this.activeTrack) return;
      try {
        navigator.mediaSession.metadata = new MediaMetadata({
          title: this.activeTrack.title || 'Himnario EBP',
          artist: this.activeTrack.subtitle || 'Himnario Cantar de Cantares',
          album: 'Iglesia El Buen Pastor',
          artwork: [
            { src: './assets/icon-192.png', sizes: '192x192', type: 'image/png' },
            { src: './assets/icon-512.png', sizes: '512x512', type: 'image/png' }
          ]
        });
        navigator.mediaSession.setActionHandler('play', () => this.togglePlayPause());
        navigator.mediaSession.setActionHandler('pause', () => this.togglePlayPause());
        navigator.mediaSession.setActionHandler('previoustrack', () => {
          if (typeof this.onNextPrev === 'function') this.onNextPrev(-1);
        });
        navigator.mediaSession.setActionHandler('nexttrack', () => {
          if (typeof this.onNextPrev === 'function') this.onNextPrev(1);
        });
      } catch (_) {}
    }

    async _getCachedResponse(url) {
      if (!('caches' in global)) return null;
      try {
        const cache = await caches.open(AUDIO_CACHE_NAME);
        return await cache.match(url);
      } catch (_) {
        return null;
      }
    }

    async cacheAudioInBackground(url, { silent = true } = {}) {
      const cleanUrl = String(url || '').trim();
      if (!cleanUrl || !/^https:\/\//i.test(cleanUrl) || !('caches' in global)) return false;
      if (this.cachedUrls.has(cleanUrl)) return true;

      if (!silent) {
        this.cachingUrl = cleanUrl;
        this.emit();
      }
      try {
        // Intento 1: CORS estándar (permite leer el blob offline limpiamente)
        const res = await fetch(cleanUrl, { mode: 'cors', credentials: 'omit' });
        if (res && res.ok) {
          const cache = await caches.open(AUDIO_CACHE_NAME);
          await cache.put(cleanUrl, res.clone());
          this.cachedUrls.add(cleanUrl);
          this._saveCachedIndex();
          if (this.activeTrack && this.activeTrack.audioUrl === cleanUrl) {
            this.isOfflineSource = true;
          }
          if (!silent) this.cachingUrl = null;
          this.emit();
          return true;
        }
      } catch (_) {
        // Intento 2: respuesta opaca para Service Worker si el servidor no expone CORS
        try {
          const opaqueRes = await fetch(cleanUrl, { mode: 'no-cors', credentials: 'omit' });
          if (opaqueRes) {
            const cache = await caches.open(AUDIO_CACHE_NAME);
            await cache.put(cleanUrl, opaqueRes);
            this.cachedUrls.add(cleanUrl);
            this._saveCachedIndex();
            if (!silent) this.cachingUrl = null;
            this.emit();
            return true;
          }
        } catch (_) {}
      }
      if (!silent) {
        this.cachingUrl = null;
        this.emit();
      }
      return false;
    }

    async deleteCachedAudio(url) {
      const cleanUrl = String(url || '').trim();
      if (!cleanUrl || !('caches' in global)) return;
      try {
        const cache = await caches.open(AUDIO_CACHE_NAME);
        await cache.delete(cleanUrl);
        this.cachedUrls.delete(cleanUrl);
        this._saveCachedIndex();
        if (this.activeTrack && this.activeTrack.audioUrl === cleanUrl) {
          this.isOfflineSource = false;
        }
        this.emit();
      } catch (_) {}
    }

    async playTrack(track) {
      if (!track || !track.audioUrl) return;
      const cleanUrl = String(track.audioUrl).trim();
      if (!/^https?:\/\//i.test(cleanUrl)) return;

      // Si ya es la pista activa, alternar play/pause
      if (this.activeTrack && this.activeTrack.docId === track.docId && !this.errorMessage) {
        this.togglePlayPause();
        return;
      }

      this.activeTrack = { ...track, audioUrl: cleanUrl };
      this.errorMessage = null;
      this.isBuffering = true;
      this.isPlaying = false;
      this.isOfflineSource = false;
      this.emit();

      this.audio.pause();
      this._revokeBlob();

      // 1. Revisar si ya está guardado en caché local (0 datos móviles, offline real)
      const cachedRes = await this._getCachedResponse(cleanUrl);
      if (cachedRes && cachedRes.type !== 'opaque') {
        try {
          const blob = await cachedRes.blob();
          if (blob.size > 0) {
            this.currentBlobUrl = URL.createObjectURL(blob);
            this.isOfflineSource = true;
            this.audio.src = this.currentBlobUrl;
            this.audio.load();
            await this.audio.play();
            return;
          }
        } catch (_) {}
      }

      // 2. Reproducir directo desde el servidor (o caché opaca vía SW)
      if (navigator.onLine === false && !cachedRes) {
        this.isBuffering = false;
        this.errorMessage = 'Sin conexión. Escucha este audio una vez con internet para guardarlo en caché.';
        this.emit();
        return;
      }

      this.audio.src = cleanUrl;
      this.audio.load();
      try {
        await this.audio.play();
        // Auto-caché silencioso la primera vez que se reproduce (recomendación del servidor de audios)
        if (!this.isCached(cleanUrl)) {
          this.cacheAudioInBackground(cleanUrl, { silent: true });
        }
      } catch (err) {
        if (err && err.name !== 'AbortError') {
          this.isBuffering = false;
          this.isPlaying = false;
          this.errorMessage = 'Toca reproducir nuevamente para iniciar el audio.';
          this.emit();
        }
      }
    }

    togglePlayPause() {
      if (!this.activeTrack) return;
      if (this.audio.paused) {
        this.errorMessage = null;
        if (this.audio.duration && this.audio.currentTime >= this.audio.duration - 0.3) {
          this.audio.currentTime = 0;
        }
        this.audio.play().catch(() => {
          this.playTrack(this.activeTrack);
        });
      } else {
        this.audio.pause();
      }
    }

    seekTo(seconds) {
      if (!Number.isFinite(seconds) || !Number.isFinite(this.audio.duration)) return;
      this.audio.currentTime = Math.max(0, Math.min(this.audio.duration, seconds));
      this.emit();
    }

    cycleRepeatMode() {
      this.repeatMode =
        this.repeatMode === 'off' ? 'one' : this.repeatMode === 'one' ? 'all' : 'off';
      this.emit();
    }

    toggleShuffle() {
      this.shuffleEnabled = !this.shuffleEnabled;
      this.emit();
    }

    stop() {
      this.audio.pause();
      this.audio.removeAttribute('src');
      this.audio.load();
      this._revokeBlob();
      this.activeTrack = null;
      this.isPlaying = false;
      this.isBuffering = false;
      this.isOfflineSource = false;
      this.errorMessage = null;
      this.emit();
    }
  }

  global.WebHymnAudioPlayer = WebHymnAudioPlayer;
})(window);
