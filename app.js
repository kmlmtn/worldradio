/**
 * Dünya Radyo Web — Standalone Browser Radio Player
 * Zero dependencies · Radio Browser Live API · Low Data Mode ·
 * Web Audio Stereo VU Meter · Sleep Timer with Fade-Out · Media Session API · Iframe Ready
 */
(() => {
  'use strict';

  const API_MIRRORS = [
    'https://de1.api.radio-browser.info',
    'https://at1.api.radio-browser.info',
    'https://nl1.api.radio-browser.info',
    'https://fi1.api.radio-browser.info',
  ];

  const STORAGE_KEYS = {
    FAVORITES: 'dunya_radyo_favorites_v1',
    LOW_DATA: 'dunya_radyo_low_data_v1',
    VOLUME: 'dunya_radyo_volume_v1',
    LAST_STATION: 'dunya_radyo_last_station_v1',
  };

  // DOM References
  const el = {
    lowDataToggle: document.getElementById('lowDataToggle'),
    dataRateHint: document.getElementById('dataRateHint'),
    sleepTimerBtn: document.getElementById('sleepTimerBtn'),
    sleepTimerBadge: document.getElementById('sleepTimerBadge'),
    embedModalBtn: document.getElementById('embedModalBtn'),
    onAirBadge: document.getElementById('onAirBadge'),
    onAirText: document.getElementById('onAirText'),
    codecBadge: document.getElementById('codecBadge'),
    bitrateBadge: document.getElementById('bitrateBadge'),
    ecoSavingsBadge: document.getElementById('ecoSavingsBadge'),
    nowPlayingMonogram: document.getElementById('nowPlayingMonogram'),
    nowPlayingImg: document.getElementById('nowPlayingImg'),
    nowPlayingName: document.getElementById('nowPlayingName'),
    nowPlayingMeta: document.getElementById('nowPlayingMeta'),
    streamStatusMsg: document.getElementById('streamStatusMsg'),
    favCurrentBtn: document.getElementById('favCurrentBtn'),
    vuCanvas: document.getElementById('vuCanvas'),
    vuModeLabel: document.getElementById('vuModeLabel'),
    prevBtn: document.getElementById('prevBtn'),
    playPauseBtn: document.getElementById('playPauseBtn'),
    playIcon: document.getElementById('playIcon'),
    pauseIcon: document.getElementById('pauseIcon'),
    loadingSpinner: document.getElementById('loadingSpinner'),
    nextBtn: document.getElementById('nextBtn'),
    muteBtn: document.getElementById('muteBtn'),
    volOnIcon: document.getElementById('volOnIcon'),
    volOffIcon: document.getElementById('volOffIcon'),
    volumeSlider: document.getElementById('volumeSlider'),
    volumePct: document.getElementById('volumePct'),
    sleepActiveBar: document.getElementById('sleepActiveBar'),
    sleepCountdownText: document.getElementById('sleepCountdownText'),
    cancelSleepInlineBtn: document.getElementById('cancelSleepInlineBtn'),
    ecoBanner: document.getElementById('ecoBanner'),
    searchInput: document.getElementById('searchInput'),
    clearSearchBtn: document.getElementById('clearSearchBtn'),
    countrySelect: document.getElementById('countrySelect'),
    categorySelect: document.getElementById('categorySelect'),
    stationCountLabel: document.getElementById('stationCountLabel'),
    refreshStationsBtn: document.getElementById('refreshStationsBtn'),
    stationList: document.getElementById('stationList'),
    sleepModal: document.getElementById('sleepModal'),
    closeSleepModal: document.getElementById('closeSleepModal'),
    customSleepMinutes: document.getElementById('customSleepMinutes'),
    startCustomSleepBtn: document.getElementById('startCustomSleepBtn'),
    stopSleepModalBtn: document.getElementById('stopSleepModalBtn'),
    embedModal: document.getElementById('embedModal'),
    closeEmbedModal: document.getElementById('closeEmbedModal'),
    embedCompactCheck: document.getElementById('embedCompactCheck'),
    embedLowDataCheck: document.getElementById('embedLowDataCheck'),
    embedCodeOutput: document.getElementById('embedCodeOutput'),
    copyEmbedCodeBtn: document.getElementById('copyEmbedCodeBtn'),
    toast: document.getElementById('toast'),
  };

  // Application State
  const state = {
    stations: [],
    favorites: loadJson(STORAGE_KEYS.FAVORITES, []),
    currentStation: loadJson(STORAGE_KEYS.LAST_STATION, null),
    activeMirrorIndex: 0,
    selectedCountry: '',
    selectedTag: '',
    searchQuery: '',
    lowDataMode: loadBool(STORAGE_KEYS.LOW_DATA, false),
    volume: loadNumber(STORAGE_KEYS.VOLUME, 0.8),
    muted: false,
    playbackState: 'idle', // idle | buffering | playing | paused | error
    usingCorsAudio: true,
    corsFallbackAttempted: false,
    sleepEndTimestamp: null,
    sleepIntervalId: null,
    preFadeVolume: 0.8,
    searchDebounceId: null,
    fetchAbortController: null,
  };

  // Dual Audio Elements:
  // corsAudio enables real Web Audio API L/R AnalyserNode spectrum/RMS VU metering.
  // plainAudio provides guaranteed playback fallback for Icecast/Shoutcast streams without CORS headers.
  const corsAudio = new Audio();
  corsAudio.crossOrigin = 'anonymous';
  corsAudio.preload = 'none';

  const plainAudio = new Audio();
  plainAudio.preload = 'none';

  let activeAudio = corsAudio;
  let audioCtx = null;
  let analyserL = null;
  let analyserR = null;
  let timeDataL = null;
  let timeDataR = null;
  let vuLeftLevel = 0;
  let vuRightLevel = 0;
  let vuPeakL = 0;
  let vuPeakR = 0;
  let vuPeakHoldL = 0;
  let vuPeakHoldR = 0;
  let vuPhase = 0;

  // ---------- Utility Storage ----------
  function loadJson(key, fallback) {
    try {
      const raw = localStorage.getItem(key);
      return raw ? JSON.parse(raw) : fallback;
    } catch {
      return fallback;
    }
  }

  function saveJson(key, val) {
    try {
      localStorage.setItem(key, JSON.stringify(val));
    } catch {
      // Ignore storage quota / sandboxed iframe restrictions
    }
  }

  function loadBool(key, fallback) {
    try {
      const raw = localStorage.getItem(key);
      return raw === null ? fallback : raw === 'true';
    } catch {
      return fallback;
    }
  }

  function loadNumber(key, fallback) {
    try {
      const raw = parseFloat(localStorage.getItem(key));
      return Number.isFinite(raw) ? Math.min(1, Math.max(0, raw)) : fallback;
    } catch {
      return fallback;
    }
  }

  let toastTimer = null;
  function showToast(message) {
    el.toast.textContent = message;
    el.toast.classList.remove('hidden');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => el.toast.classList.add('hidden'), 2600);
  }

  // ---------- URL Query Params (Iframe Customization) ----------
  function applyUrlParameters() {
    const params = new URLSearchParams(window.location.search);
    if (params.get('embed') === '1' || window.self !== window.top) {
      document.body.classList.add('embed-mode');
    }
    if (params.get('compact') === '1') {
      document.body.classList.add('compact-mode');
    }
    if (params.get('lowdata') === '1') {
      state.lowDataMode = true;
    }
    const countryParam = params.get('country');
    if (countryParam) {
      state.selectedCountry = countryParam.toUpperCase();
    }
    const tagParam = params.get('tag');
    if (tagParam) {
      state.selectedTag = tagParam.toLowerCase();
    }
  }

  // ---------- Radio Browser API ----------
  async function apiFetch(pathWithQuery, signal) {
    let lastError = null;
    for (let attempt = 0; attempt < API_MIRRORS.length; attempt++) {
      const idx = (state.activeMirrorIndex + attempt) % API_MIRRORS.length;
      const base = API_MIRRORS[idx];
      try {
        const res = await fetch(`${base}${pathWithQuery}`, {
          signal,
          headers: { Accept: 'application/json' },
        });
        if (!res.ok) throw new Error(`HTTP ${res.status}`);
        state.activeMirrorIndex = idx;
        return await res.json();
      } catch (err) {
        if (err.name === 'AbortError') throw err;
        lastError = err;
      }
    }
    throw lastError || new Error('Radyo sunucusuna bağlanılamadı');
  }

  async function fetchStations() {
    if (state.selectedCountry === 'FAV') {
      renderFavoritesOnly();
      return;
    }

    if (state.fetchAbortController) {
      state.fetchAbortController.abort();
    }
    state.fetchAbortController = new AbortController();
    const { signal } = state.fetchAbortController;

    el.stationCountLabel.textContent = 'Canlı istasyonlar yükleniyor...';
    renderSkeletons();

    const params = new URLSearchParams({
      hidebroken: 'true',
      order: 'clickcount',
      reverse: 'true',
      limit: state.lowDataMode ? '28' : '48',
    });

    if (state.selectedCountry && state.selectedCountry.length === 2) {
      params.set('countrycode', state.selectedCountry);
    }
    if (state.selectedTag) {
      params.set('tag', state.selectedTag);
    }
    if (state.searchQuery.trim()) {
      params.set('name', state.searchQuery.trim());
    }
    if (state.lowDataMode) {
      params.set('bitrateMax', '64');
    }

    try {
      let data = await apiFetch(`/json/stations/search?${params.toString()}`, signal);

      // If Low Data Mode filter returned very few results for a niche query, relax bitrateMax and sort lowest bitrate first
      if (state.lowDataMode && Array.isArray(data) && data.length < 4) {
        params.delete('bitrateMax');
        const fallbackData = await apiFetch(`/json/stations/search?${params.toString()}`, signal);
        if (Array.isArray(fallbackData) && fallbackData.length > data.length) {
          data = fallbackData.sort((a, b) => {
            const ba = a.bitrate > 0 ? a.bitrate : 999;
            const bb = b.bitrate > 0 ? b.bitrate : 999;
            return ba - bb;
          });
        }
      }

      const cleaned = (Array.isArray(data) ? data : [])
        .filter((s) => s && (s.url_resolved || s.url) && s.name && s.name.trim().length > 0)
        .map(normalizeStation);

      state.stations = cleaned;
      renderStationList();
    } catch (err) {
      if (err.name === 'AbortError') return;
      el.stationCountLabel.textContent = 'Bağlantı hatası';
      el.stationList.innerHTML = `
        <div class="empty-state">
          <h3>İstasyon listesi alınamadı</h3>
          <p>İnternet bağlantınızı kontrol edip Yenile butonuna dokunun.</p>
        </div>
      `;
    }
  }

  // Curated 120-country global radio catalog (ISO 3166-1 alpha-2 + Turkish labels)
  const COUNTRIES_120 = [
    ['TR', 'Türkiye'],
    ['US', 'Amerika Birleşik Devletleri'],
    ['GB', 'Birleşik Krallık'],
    ['DE', 'Almanya'],
    ['FR', 'Fransa'],
    ['IT', 'İtalya'],
    ['ES', 'İspanya'],
    ['NL', 'Hollanda'],
    ['JP', 'Japonya'],
    ['BR', 'Brezilya'],
    ['CA', 'Kanada'],
    ['AU', 'Avustralya'],
    ['RU', 'Rusya'],
    ['PL', 'Polonya'],
    ['MX', 'Meksika'],
    ['AR', 'Arjantin'],
    ['GR', 'Yunanistan'],
    ['AZ', 'Azerbaycan'],
    ['CH', 'İsviçre'],
    ['AT', 'Avusturya'],
    ['BE', 'Belçika'],
    ['SE', 'İsveç'],
    ['NO', 'Norveç'],
    ['DK', 'Danimarka'],
    ['FI', 'Finlandiya'],
    ['PT', 'Portekiz'],
    ['IE', 'İrlanda'],
    ['CZ', 'Çekya'],
    ['RO', 'Romanya'],
    ['HU', 'Macaristan'],
    ['BG', 'Bulgaristan'],
    ['UA', 'Ukrayna'],
    ['RS', 'Sırbistan'],
    ['HR', 'Hırvatistan'],
    ['BA', 'Bosna-Hersek'],
    ['AL', 'Arnavutluk'],
    ['MK', 'Kuzey Makedonya'],
    ['SI', 'Slovenya'],
    ['SK', 'Slovakya'],
    ['LT', 'Litvanya'],
    ['LV', 'Letonya'],
    ['EE', 'Estonya'],
    ['CY', 'Kıbrıs'],
    ['MT', 'Malta'],
    ['IS', 'İzlanda'],
    ['LU', 'Lüksemburg'],
    ['MD', 'Moldova'],
    ['BY', 'Belarus'],
    ['GE', 'Gürcistan'],
    ['AM', 'Ermenistan'],
    ['KZ', 'Kazakistan'],
    ['UZ', 'Özbekistan'],
    ['KG', 'Kırgızistan'],
    ['TM', 'Türkmenistan'],
    ['TJ', 'Tacikistan'],
    ['IN', 'Hindistan'],
    ['CN', 'Çin'],
    ['KR', 'Güney Kore'],
    ['ID', 'Endonezya'],
    ['TH', 'Tayland'],
    ['VN', 'Vietnam'],
    ['PH', 'Filipinler'],
    ['MY', 'Malezya'],
    ['SG', 'Singapur'],
    ['TW', 'Tayvan'],
    ['HK', 'Hong Kong'],
    ['PK', 'Pakistan'],
    ['BD', 'Bangladeş'],
    ['LK', 'Sri Lanka'],
    ['NP', 'Nepal'],
    ['MN', 'Moğolistan'],
    ['KH', 'Kamboçya'],
    ['SA', 'Suudi Arabistan'],
    ['AE', 'Birleşik Arap Emirlikleri'],
    ['QA', 'Katar'],
    ['KW', 'Kuveyt'],
    ['BH', 'Bahreyn'],
    ['OM', 'Umman'],
    ['JO', 'Ürdün'],
    ['LB', 'Lübnan'],
    ['IQ', 'Irak'],
    ['IR', 'İran'],
    ['IL', 'İsrail'],
    ['EG', 'Mısır'],
    ['MA', 'Fas'],
    ['DZ', 'Cezayir'],
    ['TN', 'Tunus'],
    ['LY', 'Libya'],
    ['ZA', 'Güney Afrika'],
    ['NG', 'Nijerya'],
    ['KE', 'Kenya'],
    ['GH', 'Gana'],
    ['ET', 'Etiyopya'],
    ['TZ', 'Tanzanya'],
    ['UG', 'Uganda'],
    ['SN', 'Senegal'],
    ['CM', 'Kamerun'],
    ['CI', 'Fildişi Sahili'],
    ['CO', 'Kolombiya'],
    ['CL', 'Şili'],
    ['PE', 'Peru'],
    ['VE', 'Venezuela'],
    ['EC', 'Ekvador'],
    ['UY', 'Uruguay'],
    ['PY', 'Paraguay'],
    ['BO', 'Bolivya'],
    ['CR', 'Kosta Rika'],
    ['PA', 'Panama'],
    ['DO', 'Dominik Cumhuriyeti'],
    ['CU', 'Küba'],
    ['GT', 'Guatemala'],
    ['HN', 'Honduras'],
    ['SV', 'El Salvador'],
    ['NI', 'Nikaragua'],
    ['JM', 'Jamaika'],
    ['PR', 'Porto Riko'],
    ['TT', 'Trinidad ve Tobago'],
    ['NZ', 'Yeni Zelanda'],
    ['ME', 'Karadağ'],
    ['XK', 'Kosova'],
  ];

  function populateCountryDropdown() {
    const frag = document.createDocumentFragment();
    COUNTRIES_120.forEach(([code, name]) => {
      const opt = document.createElement('option');
      opt.value = code;
      opt.textContent = name;
      opt.dataset.baseName = name;
      frag.appendChild(opt);
    });
    el.countrySelect.appendChild(frag);
  }

  async function loadCountryStationCounts() {
    if (state.lowDataMode) return;
    try {
      const list = await apiFetch('/json/countries?order=stationcount&reverse=true&limit=250');
      if (!Array.isArray(list)) return;
      const countByCode = new Map();
      list.forEach((c) => {
        const code = (c.iso_3166_1 || '').toUpperCase();
        if (code && code.length === 2 && Number(c.stationcount) > 0) {
          countByCode.set(code, (countByCode.get(code) || 0) + Number(c.stationcount));
        }
      });
      Array.from(el.countrySelect.options).forEach((opt) => {
        const count = countByCode.get(opt.value);
        if (count && opt.dataset.baseName) {
          opt.textContent = `${opt.dataset.baseName} (${count})`;
        }
      });
    } catch {
      // Built-in 120-country dropdown remains fully functional
    }
  }

  function normalizeStation(raw) {
    const tags = (raw.tags || '')
      .split(',')
      .map((t) => t.trim())
      .filter(Boolean)
      .slice(0, 3);
    return {
      id: raw.stationuuid || `${raw.name}-${raw.url}`,
      name: raw.name.trim(),
      streamUrl: (raw.url_resolved || raw.url || '').trim(),
      country: raw.country || 'Uluslararası',
      countryCode: (raw.countrycode || 'GL').toUpperCase(),
      codec: (raw.codec || 'STREAM').toUpperCase(),
      bitrate: Number(raw.bitrate) || 0,
      favicon: (raw.favicon || '').trim(),
      tags,
    };
  }

  function renderFavoritesOnly() {
    let list = [...state.favorites];
    if (state.searchQuery.trim()) {
      const q = state.searchQuery.trim().toLowerCase();
      list = list.filter(
        (s) =>
          s.name.toLowerCase().includes(q) ||
          s.country.toLowerCase().includes(q) ||
          s.tags.some((t) => t.toLowerCase().includes(q))
      );
    }
    if (state.selectedTag) {
      list = list.filter((s) => s.tags.some((t) => t.toLowerCase().includes(state.selectedTag)));
    }
    state.stations = list;
    renderStationList();
  }

  function renderSkeletons() {
    el.stationList.innerHTML = Array.from({ length: 6 })
      .map(
        () => `
      <div class="station-card" style="opacity:0.45;pointer-events:none">
        <div class="card-badge">••</div>
        <div class="card-body">
          <div class="card-title">Yükleniyor...</div>
          <div class="card-meta">Canlı yayın aranıyor</div>
        </div>
      </div>`
      )
      .join('');
  }

  function escapeHtml(str) {
    return String(str)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;');
  }

  function getMonogram(name) {
    const words = name.replace(/[^a-zA-Z0-9ğüşıöçĞÜŞİÖÇ ]/g, '').trim().split(/\s+/);
    if (words.length >= 2) return (words[0][0] + words[1][0]).toUpperCase();
    return name.slice(0, 2).toUpperCase() || 'FM';
  }

  function renderStationList() {
    const count = state.stations.length;
    const modeNote = state.lowDataMode ? ' · Düşük Veri' : '';
    el.stationCountLabel.textContent = `${count} canlı istasyon${modeNote}`;

    if (count === 0) {
      el.stationList.innerHTML = `
        <div class="empty-state">
          <h3>${state.selectedCountry === 'FAV' ? 'Henüz favori istasyon yok' : 'Eşleşen istasyon bulunamadı'}</h3>
          <p>${
            state.selectedCountry === 'FAV'
              ? 'Beğendiğiniz radyoları yıldız ikonuna dokunarak favorilere ekleyebilirsiniz.'
              : 'Farklı bir ülke, kategori veya arama kelimesi deneyebilirsiniz.'
          }</p>
        </div>
      `;
      return;
    }

    const fragment = document.createDocumentFragment();
    state.stations.forEach((station) => {
      const isCurrent = state.currentStation && state.currentStation.id === station.id;
      const isPlayingCurrent = isCurrent && state.playbackState === 'playing';
      const isEcoBitrate = station.bitrate > 0 && station.bitrate <= 64;

      const card = document.createElement('button');
      card.type = 'button';
      card.className = `station-card${isCurrent ? ' active' : ''}`;
      card.setAttribute('role', 'listitem');
      card.dataset.stationId = station.id;

      const badgeHtml =
        !state.lowDataMode && station.favicon && station.favicon.startsWith('https://')
          ? `<img src="${escapeHtml(station.favicon)}" alt="" loading="lazy" onerror="this.remove()" /><span>${escapeHtml(
              getMonogram(station.name)
            )}</span>`
          : `<span>${escapeHtml(station.countryCode || getMonogram(station.name))}</span>`;

      const bitrateLabel = station.bitrate > 0 ? `${station.bitrate}k` : station.codec;
      const tagLabel = station.tags[0] ? ` · ${station.tags[0]}` : '';

      card.innerHTML = `
        <div class="card-badge">${badgeHtml}</div>
        <div class="card-body">
          <div class="card-title">${escapeHtml(station.name)}</div>
          <div class="card-meta">
            <span class="bitrate-pill${isEcoBitrate ? ' eco' : ''}">${escapeHtml(bitrateLabel)}</span>
            <span>${escapeHtml(station.country)}${escapeHtml(tagLabel)}</span>
          </div>
        </div>
        ${
          isPlayingCurrent
            ? '<div class="card-eq" aria-hidden="true"><span></span><span></span><span></span></div>'
            : ''
        }
      `;

      card.addEventListener('click', () => playStation(station));
      fragment.appendChild(card);
    });

    el.stationList.innerHTML = '';
    el.stationList.appendChild(fragment);
  }

  // ---------- Web Audio API & VU Meter Engine ----------
  function initWebAudioGraph() {
    if (audioCtx) {
      if (audioCtx.state === 'suspended') {
        audioCtx.resume().catch(() => {});
      }
      return;
    }
    const AudioContextCtor = window.AudioContext || window.webkitAudioContext;
    if (!AudioContextCtor) return;

    try {
      audioCtx = new AudioContextCtor();
      const source = audioCtx.createMediaElementSource(corsAudio);
      const splitter = audioCtx.createChannelSplitter(2);

      analyserL = audioCtx.createAnalyser();
      analyserR = audioCtx.createAnalyser();
      analyserL.fftSize = 256;
      analyserR.fftSize = 256;
      analyserL.smoothingTimeConstant = 0.72;
      analyserR.smoothingTimeConstant = 0.72;

      timeDataL = new Float32Array(analyserL.fftSize);
      timeDataR = new Float32Array(analyserR.fftSize);

      source.connect(splitter);
      splitter.connect(analyserL, 0);
      splitter.connect(analyserR, 1);
      source.connect(audioCtx.destination);
    } catch {
      audioCtx = null;
    }
  }

  function computeChannelRms(analyser, buffer) {
    if (!analyser || !buffer) return 0;
    analyser.getFloatTimeDomainData(buffer);
    let sumSq = 0;
    for (let i = 0; i < buffer.length; i++) {
      sumSq += buffer[i] * buffer[i];
    }
    const rms = Math.sqrt(sumSq / buffer.length);
    // Map RMS (~0.005..0.55) logarithmically into 0..1 meter deflection
    if (rms < 0.0008) return 0;
    const db = 20 * Math.log10(rms);
    return Math.min(1, Math.max(0, (db + 42) / 42));
  }

  function resizeVuCanvas() {
    const canvas = el.vuCanvas;
    const rect = canvas.getBoundingClientRect();
    if (!rect.width || !rect.height) return;
    const dpr = Math.min(window.devicePixelRatio || 1, 2);
    const targetW = Math.round(rect.width * dpr);
    const targetH = Math.round(rect.height * dpr);
    if (canvas.width !== targetW || canvas.height !== targetH) {
      canvas.width = targetW;
      canvas.height = targetH;
    }
  }

  function drawVuMeter() {
    requestAnimationFrame(drawVuMeter);
    const canvas = el.vuCanvas;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    const w = canvas.width;
    const h = canvas.height;
    const dpr = Math.min(window.devicePixelRatio || 1, 2);

    ctx.clearRect(0, 0, w, h);

    let targetL = 0;
    let targetR = 0;
    const effectiveVol = state.muted ? 0 : activeAudio.volume;

    if (state.playbackState === 'playing') {
      let webAudioSignal = 0;
      if (state.usingCorsAudio && analyserL && analyserR && audioCtx && audioCtx.state === 'running') {
        const l = computeChannelRms(analyserL, timeDataL);
        const r = computeChannelRms(analyserR, timeDataR);
        webAudioSignal = Math.max(l, r);
        if (webAudioSignal > 0.01) {
          targetL = Math.min(1, l * (0.4 + effectiveVol * 0.85));
          targetR = Math.min(1, r * (0.4 + effectiveVol * 0.85));
          el.vuModeLabel.textContent = 'WEBAUDIO L/R';
        }
      }

      // Volume-responsive signal envelope when remote radio lacks CORS headers
      if (webAudioSignal <= 0.01) {
        vuPhase += 0.11;
        const base = effectiveVol * 0.72;
        const modL =
          0.5 +
          0.26 * Math.sin(vuPhase * 1.9) +
          0.16 * Math.sin(vuPhase * 4.3 + 0.8) +
          0.1 * Math.cos(vuPhase * 7.1);
        const modR =
          0.5 +
          0.25 * Math.sin(vuPhase * 1.7 + 1.1) +
          0.17 * Math.sin(vuPhase * 4.7 + 0.3) +
          0.1 * Math.sin(vuPhase * 6.4);
        targetL = Math.min(0.96, Math.max(0, base * (0.45 + modL * 0.78)));
        targetR = Math.min(0.96, Math.max(0, base * (0.45 + modR * 0.78)));
        el.vuModeLabel.textContent = state.muted ? 'SESSİZ' : 'SEVİYE İZLEYİCİ';
      }
    } else if (state.playbackState === 'buffering') {
      vuPhase += 0.08;
      const pulse = 0.08 + 0.06 * Math.sin(vuPhase * 2);
      targetL = pulse;
      targetR = pulse;
      el.vuModeLabel.textContent = 'BAĞLANIYOR';
    } else {
      el.vuModeLabel.textContent = state.playbackState === 'paused' ? 'DURAKLATILDI' : 'BEKLEMEDE';
    }

    // Ballistic attack / smooth release
    vuLeftLevel += (targetL - vuLeftLevel) * (targetL > vuLeftLevel ? 0.38 : 0.16);
    vuRightLevel += (targetR - vuRightLevel) * (targetR > vuRightLevel ? 0.38 : 0.16);

    if (vuLeftLevel >= vuPeakL) {
      vuPeakL = vuLeftLevel;
      vuPeakHoldL = 22;
    } else if (vuPeakHoldL > 0) {
      vuPeakHoldL--;
    } else {
      vuPeakL = Math.max(0, vuPeakL - 0.016);
    }

    if (vuRightLevel >= vuPeakR) {
      vuPeakR = vuRightLevel;
      vuPeakHoldR = 22;
    } else if (vuPeakHoldR > 0) {
      vuPeakHoldR--;
    } else {
      vuPeakR = Math.max(0, vuPeakR - 0.016);
    }

    const labelWidth = 18 * dpr;
    const segments = 24;
    const gap = 3 * dpr;
    const barAreaW = w - labelWidth - 4 * dpr;
    const segW = Math.max(3, (barAreaW - gap * (segments - 1)) / segments);
    const channelH = (h - 10 * dpr) / 2;

    drawChannelRow(ctx, 'L', vuLeftLevel, vuPeakL, 2 * dpr, channelH, labelWidth, segments, segW, gap, dpr);
    drawChannelRow(
      ctx,
      'R',
      vuRightLevel,
      vuPeakR,
      channelH + 8 * dpr,
      channelH,
      labelWidth,
      segments,
      segW,
      gap,
      dpr
    );
  }

  function drawChannelRow(ctx, label, level, peak, y, rowH, labelW, segments, segW, gap, dpr) {
    ctx.fillStyle = '#94A3B8';
    ctx.font = `700 ${10 * dpr}px ui-monospace, SFMono-Regular, monospace`;
    ctx.textBaseline = 'middle';
    ctx.fillText(label, 2 * dpr, y + rowH / 2);

    const activeCount = Math.round(level * segments);
    const peakIndex = Math.min(segments - 1, Math.floor(peak * segments));
    const radius = 2 * dpr;

    for (let i = 0; i < segments; i++) {
      const x = labelW + i * (segW + gap);
      const ratio = i / segments;
      let litColor = '#10B981';
      let dimColor = 'rgba(16, 185, 129, 0.12)';
      if (ratio >= 0.84) {
        litColor = '#EF4444';
        dimColor = 'rgba(239, 68, 68, 0.14)';
      } else if (ratio >= 0.62) {
        litColor = '#F59E0B';
        dimColor = 'rgba(245, 158, 11, 0.14)';
      }

      const isLit = i < activeCount || (peak > 0.04 && i === peakIndex);
      ctx.fillStyle = isLit ? litColor : dimColor;

      ctx.beginPath();
      if (ctx.roundRect) {
        ctx.roundRect(x, y, segW, rowH, radius);
      } else {
        ctx.rect(x, y, segW, rowH);
      }
      ctx.fill();
    }
  }

  // ---------- Audio Playback Controller ----------
  function stopBothAudioElements() {
    [corsAudio, plainAudio].forEach((a) => {
      try {
        a.pause();
        a.removeAttribute('src');
        a.load();
      } catch {
        // ignore
      }
    });
  }

  function syncAudioVolume() {
    const v = state.muted ? 0 : state.volume;
    corsAudio.volume = v;
    plainAudio.volume = v;
    el.volumeSlider.value = String(Math.round(state.volume * 100));
    el.volumePct.textContent = state.muted ? '0%' : `${Math.round(state.volume * 100)}%`;
    el.volOnIcon.classList.toggle('hidden', state.muted || state.volume === 0);
    el.volOffIcon.classList.toggle('hidden', !(state.muted || state.volume === 0));
  }

  function setPlaybackState(nextState, message) {
    state.playbackState = nextState;

    el.onAirBadge.classList.remove('live', 'buffering');
    el.playIcon.classList.add('hidden');
    el.pauseIcon.classList.add('hidden');
    el.loadingSpinner.classList.add('hidden');

    if (nextState === 'playing') {
      el.onAirBadge.classList.add('live');
      el.onAirText.textContent = 'CANLI YAYIN';
      el.pauseIcon.classList.remove('hidden');
      el.streamStatusMsg.textContent = message || 'Arka planda kesintisiz çalıyor';
    } else if (nextState === 'buffering') {
      el.onAirBadge.classList.add('buffering');
      el.onAirText.textContent = 'BAĞLANIYOR';
      el.loadingSpinner.classList.remove('hidden');
      el.streamStatusMsg.textContent = message || 'Canlı akış tamponlanıyor...';
    } else if (nextState === 'paused') {
      el.onAirText.textContent = 'DURAKLATILDI';
      el.playIcon.classList.remove('hidden');
      el.streamStatusMsg.textContent = message || 'Devam etmek için oynat butonuna basın';
    } else if (nextState === 'error') {
      el.onAirText.textContent = 'BAĞLANTI YOK';
      el.playIcon.classList.remove('hidden');
      el.streamStatusMsg.textContent = message || 'İstasyon yayınına ulaşılamadı, başka bir kanal deneyin';
    } else {
      el.onAirText.textContent = 'HAZIR';
      el.playIcon.classList.remove('hidden');
      el.streamStatusMsg.textContent = message || 'Arka planda kesintisiz dinleme desteklenir';
    }

    updateMediaSessionState();
    notifyAndroidHost();
    renderStationList();
  }

  function updateNowPlayingUi(station) {
    if (!station) return;
    el.nowPlayingName.textContent = station.name;
    const tagStr = station.tags.length ? ` · ${station.tags.slice(0, 2).join(', ')}` : '';
    el.nowPlayingMeta.textContent = `${station.country}${tagStr}`;
    el.codecBadge.textContent = station.codec || 'STREAM';
    el.bitrateBadge.textContent = station.bitrate > 0 ? `${station.bitrate} kbps` : 'Canlı';

    const estimatedMbPerHour = station.bitrate > 0 ? Math.max(8, Math.round((station.bitrate * 3600) / 8192)) : 45;
    el.ecoSavingsBadge.textContent = `~${estimatedMbPerHour} MB/sa`;
    el.ecoSavingsBadge.classList.remove('hidden');

    el.nowPlayingMonogram.textContent = getMonogram(station.name);
    if (!state.lowDataMode && station.favicon && station.favicon.startsWith('https://')) {
      el.nowPlayingImg.src = station.favicon;
      el.nowPlayingImg.classList.remove('hidden');
      el.nowPlayingImg.onerror = () => el.nowPlayingImg.classList.add('hidden');
    } else {
      el.nowPlayingImg.classList.add('hidden');
    }

    el.favCurrentBtn.disabled = false;
    updateFavoriteButtonUi();
  }

  function reportStationClick(station) {
    if (!station || !station.id || state.lowDataMode) return;
    const base = API_MIRRORS[state.activeMirrorIndex];
    fetch(`${base}/json/url/${encodeURIComponent(station.id)}`).catch(() => {});
  }

  async function playStation(station, forcePlain = false) {
    if (!station || !station.streamUrl) return;

    state.currentStation = station;
    saveJson(STORAGE_KEYS.LAST_STATION, station);
    updateNowPlayingUi(station);

    stopBothAudioElements();

    if (!forcePlain) {
      state.corsFallbackAttempted = false;
      state.usingCorsAudio = true;
      activeAudio = corsAudio;
      initWebAudioGraph();
    } else {
      state.corsFallbackAttempted = true;
      state.usingCorsAudio = false;
      activeAudio = plainAudio;
    }

    syncAudioVolume();
    setPlaybackState('buffering', forcePlain ? 'Standart akışa bağlanılıyor...' : 'Canlı akışa bağlanılıyor...');

    try {
      activeAudio.src = station.streamUrl;
      activeAudio.load();
      await activeAudio.play();
      updateMediaSessionMetadata(station);
      reportStationClick(station);
    } catch (err) {
      // If CORS-enabled audio failed (e.g. broadcaster doesn't allow CORS), immediately retry plain audio
      if (!forcePlain && !state.corsFallbackAttempted) {
        playStation(station, true);
      } else if (err && err.name === 'NotAllowedError') {
        setPlaybackState('paused', 'Tarayıcı otomatik oynatmayı engelledi — Oynat butonuna dokunun');
      } else {
        setPlaybackState('error', 'Yayın akışı açılamadı, farklı bir istasyon seçin');
      }
    }
  }

  function togglePlayPause() {
    if (!state.currentStation) {
      if (state.stations.length > 0) {
        playStation(state.stations[0]);
      } else {
        showToast('Önce bir istasyon seçin');
      }
      return;
    }

    if (state.playbackState === 'playing' || state.playbackState === 'buffering') {
      activeAudio.pause();
      setPlaybackState('paused');
    } else {
      if (activeAudio.src) {
        if (state.usingCorsAudio && audioCtx && audioCtx.state === 'suspended') {
          audioCtx.resume().catch(() => {});
        }
        setPlaybackState('buffering');
        activeAudio.play().catch(() => playStation(state.currentStation, state.corsFallbackAttempted));
      } else {
        playStation(state.currentStation);
      }
    }
  }

  function playAdjacent(delta) {
    if (!state.stations.length) return;
    const idx = state.currentStation
      ? state.stations.findIndex((s) => s.id === state.currentStation.id)
      : -1;
    const nextIndex = idx === -1 ? 0 : (idx + delta + state.stations.length) % state.stations.length;
    playStation(state.stations[nextIndex]);
  }

  // Bind audio element lifecycle events
  function bindAudioEvents(audioEl, isCorsInstance) {
    audioEl.addEventListener('playing', () => {
      if (activeAudio !== audioEl) return;
      setPlaybackState('playing');
    });
    audioEl.addEventListener('waiting', () => {
      if (activeAudio !== audioEl) return;
      if (state.playbackState === 'playing') {
        setPlaybackState('buffering', 'Akış yeniden tamponlanıyor...');
      }
    });
    audioEl.addEventListener('pause', () => {
      if (activeAudio !== audioEl) return;
      if (state.playbackState === 'playing' || state.playbackState === 'buffering') {
        setPlaybackState('paused');
      }
    });
    audioEl.addEventListener('error', () => {
      if (activeAudio !== audioEl) return;
      if (isCorsInstance && !state.corsFallbackAttempted && state.currentStation) {
        playStation(state.currentStation, true);
      } else {
        setPlaybackState('error', 'Yayın kesildi veya sunucu yanıt vermiyor');
      }
    });
  }

  bindAudioEvents(corsAudio, true);
  bindAudioEvents(plainAudio, false);

  // ---------- Web Media Session API (Background Playback Controls) ----------
  function updateMediaSessionMetadata(station) {
    if (!('mediaSession' in navigator) || !station) return;
    try {
      const artwork =
        !state.lowDataMode && station.favicon && station.favicon.startsWith('https://')
          ? [{ src: station.favicon, sizes: '192x192', type: 'image/png' }]
          : [];
      navigator.mediaSession.metadata = new MediaMetadata({
        title: station.name,
        artist: `${station.country}${station.tags[0] ? ' · ' + station.tags[0] : ''}`,
        album: 'Dünya Radyo Web',
        artwork,
      });
    } catch {
      // Ignore browser quirks
    }
  }

  function updateMediaSessionState() {
    if (!('mediaSession' in navigator)) return;
    try {
      navigator.mediaSession.playbackState =
        state.playbackState === 'playing'
          ? 'playing'
          : state.playbackState === 'paused'
          ? 'paused'
          : 'none';
    } catch {
      // ignore
    }
  }

  function registerMediaSessionHandlers() {
    if (!('mediaSession' in navigator)) return;
    const actions = [
      ['play', () => togglePlayPause()],
      ['pause', () => {
        activeAudio.pause();
        setPlaybackState('paused');
      }],
      ['previoustrack', () => playAdjacent(-1)],
      ['nexttrack', () => playAdjacent(1)],
      ['stop', () => {
        stopBothAudioElements();
        setPlaybackState('idle');
      }],
    ];
    actions.forEach(([action, handler]) => {
      try {
        navigator.mediaSession.setActionHandler(action, handler);
      } catch {
        // unsupported action
      }
    });
  }

  // Optional Bridge to Android Host Preview Shell for MediaPlayback Foreground Service
  function notifyAndroidHost() {
    try {
      if (window.DunyaRadyoBridge && typeof window.DunyaRadyoBridge.onPlaybackStateChanged === 'function') {
        const isPlaying = state.playbackState === 'playing' || state.playbackState === 'buffering';
        const title = state.currentStation ? state.currentStation.name : 'Dünya Radyo';
        const meta = state.currentStation ? state.currentStation.country : '';
        window.DunyaRadyoBridge.onPlaybackStateChanged(isPlaying, title, meta);
      }
    } catch {
      // Running standalone in browser
    }
  }

  // ---------- Low Data Consumption Mode ----------
  function applyLowDataModeUi() {
    el.lowDataToggle.classList.toggle('active-eco', state.lowDataMode);
    el.lowDataToggle.setAttribute('aria-pressed', String(state.lowDataMode));
    el.ecoBanner.classList.toggle('hidden', !state.lowDataMode);
    el.dataRateHint.textContent = state.lowDataMode
      ? 'Düşük Veri Modu · ≤64 kbps'
      : 'Canlı Global Web Yayını';

    if (state.currentStation) {
      updateNowPlayingUi(state.currentStation);
    }
  }

  function toggleLowDataMode() {
    state.lowDataMode = !state.lowDataMode;
    saveJson(STORAGE_KEYS.LOW_DATA, state.lowDataMode);
    applyLowDataModeUi();
    showToast(
      state.lowDataMode
        ? 'Düşük Veri Modu açıldı (≤64 kbps öncelikli)'
        : 'Standart yüksek kalite modu açıldı'
    );
    fetchStations();
  }

  // ---------- Sleep Timer with Smooth 5s Fade-Out ----------
  function formatCountdown(ms) {
    const totalSec = Math.max(0, Math.ceil(ms / 1000));
    const mins = Math.floor(totalSec / 60);
    const secs = totalSec % 60;
    return `${String(mins).padStart(2, '0')}:${String(secs).padStart(2, '0')}`;
  }

  function startSleepTimer(minutes) {
    const mins = Math.min(240, Math.max(1, Number(minutes)));
    if (!Number.isFinite(mins)) return;

    clearSleepTimer(false);
    state.preFadeVolume = state.volume;
    state.sleepEndTimestamp = Date.now() + mins * 60 * 1000;

    el.sleepTimerBtn.classList.add('active-timer');
    el.sleepActiveBar.classList.remove('hidden');
    el.stopSleepModalBtn.classList.remove('hidden');

    tickSleepTimer();
    state.sleepIntervalId = setInterval(tickSleepTimer, 500);
    closeModal(el.sleepModal);
    showToast(`Uyku zamanlayıcısı ${mins} dakikaya ayarlandı`);
  }

  function tickSleepTimer() {
    if (!state.sleepEndTimestamp) return;
    const remaining = state.sleepEndTimestamp - Date.now();

    if (remaining <= 0) {
      activeAudio.pause();
      state.volume = state.preFadeVolume;
      syncAudioVolume();
      clearSleepTimer(false);
      setPlaybackState('paused', 'Uyku zamanlayıcısı tamamlandı — yayın durduruldu');
      showToast('Uyku zamanlayıcısı yayını durdurdu');
      return;
    }

    // Gentle 5-second linear fade-out
    if (remaining <= 5000 && !state.muted) {
      const fadeFactor = Math.max(0, remaining / 5000);
      corsAudio.volume = state.preFadeVolume * fadeFactor;
      plainAudio.volume = state.preFadeVolume * fadeFactor;
    }

    const formatted = formatCountdown(remaining);
    el.sleepTimerBadge.textContent = formatted;
    el.sleepCountdownText.textContent = formatted;
  }

  function clearSleepTimer(showMessage = true) {
    if (state.sleepIntervalId) {
      clearInterval(state.sleepIntervalId);
      state.sleepIntervalId = null;
    }
    state.sleepEndTimestamp = null;
    el.sleepTimerBtn.classList.remove('active-timer');
    el.sleepTimerBadge.textContent = 'Uyku';
    el.sleepActiveBar.classList.add('hidden');
    el.stopSleepModalBtn.classList.add('hidden');
    syncAudioVolume();
    if (showMessage) {
      showToast('Uyku zamanlayıcısı iptal edildi');
    }
  }

  // ---------- Favorites ----------
  function isFavorite(stationId) {
    return state.favorites.some((f) => f.id === stationId);
  }

  function updateFavoriteButtonUi() {
    if (!state.currentStation) return;
    const fav = isFavorite(state.currentStation.id);
    el.favCurrentBtn.classList.toggle('fav-active', fav);
    el.favCurrentBtn.setAttribute('aria-label', fav ? 'Favorilerden çıkar' : 'Favorilere ekle');
  }

  function toggleCurrentFavorite() {
    if (!state.currentStation) return;
    const exists = isFavorite(state.currentStation.id);
    if (exists) {
      state.favorites = state.favorites.filter((f) => f.id !== state.currentStation.id);
      showToast('Favorilerden çıkarıldı');
    } else {
      state.favorites = [state.currentStation, ...state.favorites];
      showToast('Favorilere eklendi');
    }
    saveJson(STORAGE_KEYS.FAVORITES, state.favorites);
    updateFavoriteButtonUi();
    if (state.selectedCountry === 'FAV') {
      renderFavoritesOnly();
    }
  }

  // ---------- Embed Iframe Code Modal ----------
  function buildEmbedCode() {
    const baseUrl =
      window.location.origin.startsWith('http') && !window.location.hostname.endsWith('.local')
        ? `${window.location.origin}${window.location.pathname}`
        : 'https://siteniz.com/dunya-radyo/index.html';

    const params = new URLSearchParams();
    if (el.embedCompactCheck.checked) params.set('embed', '1');
    if (el.embedLowDataCheck.checked) params.set('lowdata', '1');
    if (state.selectedCountry && state.selectedCountry !== 'FAV') {
      params.set('country', state.selectedCountry);
    }
    if (state.selectedTag) {
      params.set('tag', state.selectedTag);
    }

    const query = params.toString();
    const src = query ? `${baseUrl}?${query}` : baseUrl;
    const minHeight = el.embedCompactCheck.checked ? '640px' : '760px';

    return `<iframe\n  src="${src}"\n  title="Dünya Radyo Canlı Oynatıcı"\n  width="100%"\n  style="display:block;width:100%;min-height:${minHeight};height:85vh;border:0;border-radius:16px;overflow:hidden;"\n  allow="autoplay; clipboard-write"\n  loading="lazy"\n></iframe>`;
  }

  function updateEmbedPreviewCode() {
    el.embedCodeOutput.textContent = buildEmbedCode();
  }

  // ---------- Modals ----------
  function openModal(modalEl) {
    modalEl.classList.remove('hidden');
  }

  function closeModal(modalEl) {
    modalEl.classList.add('hidden');
  }

  // ---------- Filter Sync ----------
  function syncFilterUi() {
    el.countrySelect.value = state.selectedCountry;
    el.categorySelect.value = state.selectedTag;
  }

  // ---------- Event Wiring ----------
  function bindUiEvents() {
    el.lowDataToggle.addEventListener('click', toggleLowDataMode);
    el.playPauseBtn.addEventListener('click', togglePlayPause);
    el.prevBtn.addEventListener('click', () => playAdjacent(-1));
    el.nextBtn.addEventListener('click', () => playAdjacent(1));
    el.favCurrentBtn.addEventListener('click', toggleCurrentFavorite);

    el.volumeSlider.addEventListener('input', (e) => {
      state.volume = Number(e.target.value) / 100;
      if (state.volume > 0) state.muted = false;
      state.preFadeVolume = state.volume;
      saveJson(STORAGE_KEYS.VOLUME, state.volume);
      syncAudioVolume();
    });

    el.muteBtn.addEventListener('click', () => {
      state.muted = !state.muted;
      syncAudioVolume();
    });

    // Search
    el.searchInput.addEventListener('input', (e) => {
      state.searchQuery = e.target.value;
      el.clearSearchBtn.classList.toggle('hidden', !state.searchQuery);
      clearTimeout(state.searchDebounceId);
      state.searchDebounceId = setTimeout(fetchStations, 380);
    });

    el.clearSearchBtn.addEventListener('click', () => {
      state.searchQuery = '';
      el.searchInput.value = '';
      el.clearSearchBtn.classList.add('hidden');
      fetchStations();
    });

    // Country & Category Dropdown Menus
    el.countrySelect.addEventListener('change', (e) => {
      state.selectedCountry = e.target.value;
      syncFilterUi();
      fetchStations();
    });

    el.categorySelect.addEventListener('change', (e) => {
      state.selectedTag = e.target.value;
      syncFilterUi();
      fetchStations();
    });

    el.refreshStationsBtn.addEventListener('click', fetchStations);

    // Sleep Timer Modal
    el.sleepTimerBtn.addEventListener('click', () => openModal(el.sleepModal));
    el.closeSleepModal.addEventListener('click', () => closeModal(el.sleepModal));
    el.sleepModal.addEventListener('click', (e) => {
      if (e.target === el.sleepModal) closeModal(el.sleepModal);
    });
    el.sleepModal.querySelectorAll('.preset-btn').forEach((btn) => {
      btn.addEventListener('click', () => startSleepTimer(btn.dataset.minutes));
    });
    el.startCustomSleepBtn.addEventListener('click', () => {
      const val = parseInt(el.customSleepMinutes.value, 10);
      if (!val || val < 1) {
        showToast('Lütfen 1 ile 240 arası bir dakika girin');
        return;
      }
      startSleepTimer(val);
    });
    el.stopSleepModalBtn.addEventListener('click', () => {
      clearSleepTimer(true);
      closeModal(el.sleepModal);
    });
    el.cancelSleepInlineBtn.addEventListener('click', () => clearSleepTimer(true));

    // Embed Modal
    el.embedModalBtn.addEventListener('click', () => {
      updateEmbedPreviewCode();
      openModal(el.embedModal);
    });
    el.closeEmbedModal.addEventListener('click', () => closeModal(el.embedModal));
    el.embedModal.addEventListener('click', (e) => {
      if (e.target === el.embedModal) closeModal(el.embedModal);
    });
    el.embedCompactCheck.addEventListener('change', updateEmbedPreviewCode);
    el.embedLowDataCheck.addEventListener('change', updateEmbedPreviewCode);
    el.copyEmbedCodeBtn.addEventListener('click', async () => {
      const code = el.embedCodeOutput.textContent;
      try {
        await navigator.clipboard.writeText(code);
        showToast('Iframe kodu panoya kopyalandı');
      } catch {
        const ta = document.createElement('textarea');
        ta.value = code;
        document.body.appendChild(ta);
        ta.select();
        document.execCommand('copy');
        ta.remove();
        showToast('Iframe kodu panoya kopyalandı');
      }
    });

    // Keyboard shortcuts (Space to toggle play/pause when not typing)
    document.addEventListener('keydown', (e) => {
      if (e.target && ['INPUT', 'SELECT', 'TEXTAREA'].includes(e.target.tagName)) return;
      if (e.code === 'Space') {
        e.preventDefault();
        togglePlayPause();
      } else if (e.code === 'Escape') {
        closeModal(el.sleepModal);
        closeModal(el.embedModal);
      }
    });

    // Responsive VU Canvas sizing
    if (typeof ResizeObserver !== 'undefined') {
      new ResizeObserver(resizeVuCanvas).observe(el.vuCanvas.parentElement);
    } else {
      window.addEventListener('resize', resizeVuCanvas);
    }
  }

  // ---------- Bootstrap ----------
  function init() {
    populateCountryDropdown();
    applyUrlParameters();
    applyLowDataModeUi();
    syncFilterUi();
    syncAudioVolume();
    registerMediaSessionHandlers();
    bindUiEvents();

    if (state.currentStation) {
      updateNowPlayingUi(state.currentStation);
    }

    resizeVuCanvas();
    requestAnimationFrame(drawVuMeter);

    fetchStations();
    loadCountryStationCounts();
  }

  init();
})();
