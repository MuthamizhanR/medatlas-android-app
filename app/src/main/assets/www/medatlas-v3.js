/* ==========================================================================
   MedAtlas OS v3.5 — Persistent Data Sync, Forest Focus Garden, FSRS Cards,
   Native Haptics, Gesture Video Studio & Samsung Notes S-Pen PDF Studio
   ========================================================================== */
(() => {
  const bridge = () => window.AndroidBridge || window.MedAtlasNative || {};
  const haptic = (type = 'tick') => {
    try { const b = bridge(); if (typeof b.haptic === 'function') b.haptic(type); } catch (_) {}
  };

  /* ------------------------------------------------------------------------
     0. PERSISTENT DATA FOLDER SYNC (Survives Updates & Reinstalls)
     ------------------------------------------------------------------------ */
  const DataStore = {
    save(key, obj) {
      const json = JSON.stringify(obj);
      try { localStorage.setItem(key, json); } catch (_) {}
      try {
        const b = bridge();
        if (typeof b.saveDataFile === 'function') b.saveDataFile(`${key}.json`, json);
      } catch (_) {}
    },
    load(key, fallback) {
      try {
        const local = localStorage.getItem(key);
        if (local) return JSON.parse(local);
      } catch (_) {}
      try {
        const b = bridge();
        if (typeof b.loadDataFile === 'function') {
          const disk = b.loadDataFile(`${key}.json`);
          if (disk) {
            localStorage.setItem(key, disk);
            return JSON.parse(disk);
          }
        }
      } catch (_) {}
      return fallback;
    }
  };

  /* ------------------------------------------------------------------------
     1. ANIMATED BOOT / LOADING SCREEN
     ------------------------------------------------------------------------ */
  function mountBootSplash() {
    if (document.getElementById('ma-boot-splash')) return;
    const splash = document.createElement('div');
    splash.id = 'ma-boot-splash';
    splash.innerHTML = `
      <div class="ma-boot-logo-wrap">
        <div class="ma-boot-ring"></div>
        <svg width="86" height="86" viewBox="0 0 108 108" fill="none">
          <defs>
            <linearGradient id="maGrad" x1="28" y1="22" x2="80" y2="86" gradientUnits="userSpaceOnUse">
              <stop offset="0%" stop-color="#38BDF8"/>
              <stop offset="100%" stop-color="#2DD4BF"/>
            </linearGradient>
          </defs>
          <path d="M54 14L86 32.5V69.5L54 88L22 69.5V32.5L54 14Z" stroke="url(#maGrad)" stroke-width="2.5" fill="rgba(20,20,31,0.85)"/>
          <path d="M48 31H60V45H74V57H60V71H48V57H34V45H48V31Z" fill="url(#maGrad)" opacity="0.92"/>
          <path class="ma-boot-ecg" d="M26 51H41L45 40L51 62L57 37L62 56L66 51H82" stroke="#0a0a14" stroke-width="3.2" stroke-linecap="round" stroke-linejoin="round"/>
        </svg>
      </div>
      <div class="ma-boot-title">MEDATLAS OS</div>
      <div class="ma-boot-sub">Clinical Intelligence · v3.5</div>
      <div class="ma-boot-bar-track"><div class="ma-boot-bar-fill" id="ma-boot-fill"></div></div>
    `;
    document.body.appendChild(splash);
    const fill = splash.querySelector('#ma-boot-fill');
    requestAnimationFrame(() => { fill.style.width = '45%'; });
    setTimeout(() => { fill.style.width = '84%'; }, 280);
    setTimeout(() => { fill.style.width = '100%'; }, 600);
    setTimeout(() => {
      splash.classList.add('ma-boot-exit');
      haptic('confirm');
      setTimeout(() => splash.remove(), 550);
    }, 860);
  }

  /* ------------------------------------------------------------------------
     2. GLOBAL NATIVE HAPTICS
     ------------------------------------------------------------------------ */
  document.addEventListener('click', (e) => {
    if (e.target.closest('button, .pill, .os-btn, [data-view], .q-opt, .ma-chip')) haptic('tick');
  }, { passive: true });

  /* ------------------------------------------------------------------------
     3. PROCEDURAL WEB AUDIO AMBIENT ENGINE (Rain / Brown Noise)
     ------------------------------------------------------------------------ */
  let audioCtx = null, noiseNode = null, gainNode = null;
  function setAmbientSound(mode) {
    try {
      if (noiseNode) { noiseNode.stop(); noiseNode.disconnect(); noiseNode = null; }
      if (mode === 'off') return;
      const AC = window.AudioContext || window.webkitAudioContext;
      if (!audioCtx) audioCtx = new AC();
      if (audioCtx.state === 'suspended') audioCtx.resume();
      const bufferSize = audioCtx.sampleRate * 3;
      const buffer = audioCtx.createBuffer(1, bufferSize, audioCtx.sampleRate);
      const data = buffer.getChannelData(0);
      let lastOut = 0;
      for (let i = 0; i < bufferSize; i++) {
        const white = Math.random() * 2 - 1;
        if (mode === 'brown') {
          data[i] = (lastOut + 0.02 * white) / 1.02;
          lastOut = data[i];
          data[i] *= 2.8;
        } else {
          // Soft rain: filtered pink-ish noise
          data[i] = (lastOut * 0.72 + white * 0.28) * 0.55;
          lastOut = data[i];
        }
      }
      noiseNode = audioCtx.createBufferSource();
      noiseNode.buffer = buffer;
      noiseNode.loop = true;
      gainNode = audioCtx.createGain();
      gainNode.gain.value = 0.14;
      noiseNode.connect(gainNode).connect(audioCtx.destination);
      noiseNode.start();
    } catch (_) {}
  }

  /* ------------------------------------------------------------------------
     4. FOREST-STYLE BOTANICAL FOCUS GARDEN
     ------------------------------------------------------------------------ */
  const SPECIES = [
    { id: 'cedar',  name: 'Clinical Cedar',  emoji: '🌲', leaf: '#2ecc71', leaf2: '#1e8449', glow: 'rgba(46,204,113,0.45)' },
    { id: 'sakura', name: 'Sakura Synapse',  emoji: '🌸', leaf: '#f48fb1', leaf2: '#d81b60', glow: 'rgba(244,143,177,0.45)' },
    { id: 'ginkgo', name: 'Ginkgo Focus',    emoji: '🌿', leaf: '#f4d03f', leaf2: '#d4ac0d', glow: 'rgba(244,208,63,0.45)' },
    { id: 'cypress',name: 'Emerald Cypress', emoji: '🌴', leaf: '#2dd4bf', leaf2: '#117a65', glow: 'rgba(45,212,191,0.45)' }
  ];

  function renderTreeSvg(progress, sp) {
    // progress: 0..1
    const stage = progress < 0.2 ? 0 : progress < 0.45 ? 1 : progress < 0.75 ? 2 : 3;
    const trunkH = 22 + progress * 46;
    const trunkY = 122 - trunkH;
    const canopyScale = Math.max(0.25, progress);
    return `
      <svg class="ma-forest-tree-svg" viewBox="0 0 150 150" fill="none">
        <!-- Rich soil mound -->
        <ellipse cx="75" cy="126" rx="46" ry="11" fill="#1e293b" stroke="${sp.leaf2}" stroke-opacity="0.35"/>
        <ellipse cx="75" cy="124" rx="34" ry="7" fill="#2d241c"/>
        ${stage === 0 ? `
          <!-- Sprouting Seed -->
          <ellipse cx="75" cy="120" rx="7" ry="5" fill="#d4ac0d"/>
          <path d="M75 118 Q75 104 66 99" stroke="${sp.leaf}" stroke-width="3.2" stroke-linecap="round"/>
          <path d="M75 118 Q76 106 85 101" stroke="${sp.leaf}" stroke-width="3.2" stroke-linecap="round"/>
        ` : `
          <!-- Growing Trunk -->
          <path d="M75 123 L75 ${trunkY}" stroke="#8d6e63" stroke-width="${4 + progress * 5}" stroke-linecap="round"/>
          ${stage >= 2 ? `
            <path d="M75 ${trunkY + 24} L${75 - 16 * canopyScale} ${trunkY + 10}" stroke="#8d6e63" stroke-width="3.5" stroke-linecap="round"/>
            <path d="M75 ${trunkY + 18} L${75 + 17 * canopyScale} ${trunkY + 5}" stroke="#8d6e63" stroke-width="3.5" stroke-linecap="round"/>
          ` : ''}
          <!-- Lush Layered Canopy -->
          <circle cx="75" cy="${trunkY - 6}" r="${18 + 20 * canopyScale}" fill="${sp.leaf2}" opacity="0.92"/>
          <circle cx="${75 - 16 * canopyScale}" cy="${trunkY + 4}" r="${12 + 13 * canopyScale}" fill="${sp.leaf}" opacity="0.9"/>
          <circle cx="${75 + 16 * canopyScale}" cy="${trunkY + 4}" r="${12 + 13 * canopyScale}" fill="${sp.leaf}" opacity="0.9"/>
          <circle cx="75" cy="${trunkY - 14 * canopyScale}" r="${11 + 14 * canopyScale}" fill="${sp.leaf}" opacity="0.95"/>
          ${stage === 3 ? `
            <!-- Full-bloom golden clinical sparks -->
            <circle cx="48" cy="46" r="2.8" fill="#fef08a"/>
            <circle cx="104" cy="52" r="2.4" fill="#fef08a"/>
            <circle cx="76" cy="24" r="3" fill="#fef08a"/>
          ` : ''}
        `}
      </svg>
    `;
  }

  let openForestModal = () => {};
  function mountForestFocus() {
    const todayKey = new Date().toISOString().slice(0, 10);
    let garden = DataStore.load('medatlas_forest_garden', { date: todayKey, trees: [], totalMins: 0 });
    if (garden.date !== todayKey) garden = { date: todayKey, trees: [], totalMins: 0 };

    let durationMins = 25, remainingSec = 25 * 60, timerId = null, speciesIdx = 0, soundMode = 'off';

    // Corner Floating Forest Pill
    const pill = document.createElement('button');
    pill.id = 'ma-forest-pill';
    pill.innerHTML = `
      <span class="ma-tree-badge" id="ma-pill-emoji">🌱</span>
      <span class="ma-pill-time" id="ma-pill-time">25:00</span>
      <span class="ma-pill-trees" id="ma-pill-trees">🌲 ${garden.trees.length}</span>
    `;
    document.body.appendChild(pill);

    // Forest Studio Modal
    const modal = document.createElement('div');
    modal.id = 'ma-forest-modal';
    modal.className = 'ma-modal-backdrop';
    modal.innerHTML = `
      <div class="ma-modal-card">
        <div class="ma-forest-header">
          <h3>🌲 MedAtlas Focus Forest</h3>
          <button class="ma-chip" id="ma-forest-close">✕</button>
        </div>
        <div class="ma-forest-stage">
          <svg class="ma-forest-ring-svg" width="224" height="224" viewBox="0 0 224 224">
            <circle cx="112" cy="112" r="100" stroke="rgba(154,165,180,0.14)" stroke-width="8" fill="none"/>
            <circle id="ma-ring-prog" cx="112" cy="112" r="100" stroke="#2ecc71" stroke-width="8" stroke-linecap="round"
              fill="none" stroke-dasharray="628.3" stroke-dashoffset="628.3" style="transition:stroke-dashoffset .6s ease;"/>
          </svg>
          <div id="ma-tree-holder"></div>
        </div>
        <div class="ma-forest-clock" id="ma-forest-clock">25:00</div>
        <div class="ma-forest-stage-label" id="ma-forest-stage-lbl">Plant a seed · Stay focused to grow your tree</div>

        <div class="ma-forest-row" id="ma-dur-row">
          ${[15, 25, 50, 90].map(m => `<button class="ma-chip ${m === 25 ? 'active' : ''}" data-dur="${m}">${m}m</button>`).join('')}
        </div>
        <div class="ma-forest-row" id="ma-sp-row">
          ${SPECIES.map((s, i) => `<button class="ma-chip ${i === 0 ? 'active' : ''}" data-sp="${i}">${s.emoji} ${s.name.split(' ')[0]}</button>`).join('')}
        </div>
        <div class="ma-forest-row" id="ma-snd-row">
          <button class="ma-chip active" data-snd="off">🔕 Silent</button>
          <button class="ma-chip" data-snd="rain">🌧️ Rain</button>
          <button class="ma-chip" data-snd="brown">🌊 Brown Noise</button>
        </div>
        <button class="ma-forest-cta" id="ma-forest-toggle">🌱 Plant Tree & Focus</button>

        <div class="ma-garden-plot">
          <div style="display:flex;justify-content:space-between;font-size:12px;color:var(--ma-dim);font-weight:700;">
            <span>TODAY'S CLINICAL FOREST</span>
            <span id="ma-garden-stats" style="color:#a7f3d0;">${garden.trees.length} trees · ${garden.totalMins}m</span>
          </div>
          <div class="ma-garden-trees" id="ma-garden-trees"></div>
        </div>
      </div>
    `;
    document.body.appendChild(modal);

    const fmt = (s) => `${String(Math.floor(s / 60)).padStart(2, '0')}:${String(s % 60).padStart(2, '0')}`;
    const ringEl = modal.querySelector('#ma-ring-prog');
    const treeHolder = modal.querySelector('#ma-tree-holder');
    const clockEl = modal.querySelector('#ma-forest-clock');
    const stageLbl = modal.querySelector('#ma-forest-stage-lbl');
    const toggleBtn = modal.querySelector('#ma-forest-toggle');
    const gardenTreesEl = modal.querySelector('#ma-garden-trees');
    const gardenStatsEl = modal.querySelector('#ma-garden-stats');

    const updateUI = () => {
      const sp = SPECIES[speciesIdx];
      const total = durationMins * 60;
      const prog = Math.max(0, Math.min(1, (total - remainingSec) / total));
      const tStr = fmt(remainingSec);
      clockEl.textContent = tStr;
      pill.querySelector('#ma-pill-time').textContent = tStr;
      pill.querySelector('#ma-pill-emoji').textContent = timerId ? sp.emoji : '🌱';
      pill.querySelector('#ma-pill-trees').textContent = `${sp.emoji} ${garden.trees.length}`;
      pill.classList.toggle('running', Boolean(timerId));

      ringEl.style.stroke = sp.leaf;
      ringEl.style.strokeDashoffset = String(628.3 * (1 - prog));
      treeHolder.innerHTML = renderTreeSvg(timerId ? Math.max(0.08, prog) : 0.05, sp);

      if (!timerId) stageLbl.textContent = `Ready to plant ${sp.name} (${durationMins} min)`;
      else if (prog < 0.25) stageLbl.textContent = '🌱 Sprouting — stay in deep focus...';
      else if (prog < 0.65) stageLbl.textContent = '🌿 Growing strong — keep pushing!';
      else stageLbl.textContent = '🌳 Almost full bloom — finish strong!';

      gardenStatsEl.textContent = `${garden.trees.length} trees · ${garden.totalMins}m focused`;
      gardenTreesEl.innerHTML = garden.trees.length
        ? garden.trees.map(t => `<span title="${t.mins}m ${t.species}">${t.emoji}</span>`).join('')
        : '<span style="font-size:12px;color:var(--ma-dim);">Complete a session to plant your first tree today.</span>';
    };

    toggleBtn.addEventListener('click', () => {
      if (timerId) {
        clearInterval(timerId); timerId = null;
        setAmbientSound('off');
        remainingSec = durationMins * 60;
        toggleBtn.textContent = '🌱 Plant Tree & Focus';
        toggleBtn.classList.remove('stop');
        haptic('error');
        updateUI();
        return;
      }
      haptic('confirm');
      setAmbientSound(soundMode);
      toggleBtn.textContent = '✕ Give Up Session';
      toggleBtn.classList.add('stop');
      timerId = setInterval(() => {
        if (remainingSec > 1) {
          remainingSec--;
          updateUI();
        } else {
          clearInterval(timerId); timerId = null;
          setAmbientSound('off');
          const sp = SPECIES[speciesIdx];
          garden.trees.push({ emoji: sp.emoji, species: sp.name, mins: durationMins, at: Date.now() });
          garden.totalMins += durationMins;
          DataStore.save('medatlas_forest_garden', garden);
          remainingSec = durationMins * 60;
          toggleBtn.textContent = '🌱 Plant Another Tree';
          toggleBtn.classList.remove('stop');
          haptic('heavy');
          updateUI();
          stageLbl.textContent = `🎉 ${sp.name} planted in your Clinical Forest!`;
        }
      }, 1000);
      updateUI();
    });

    modal.querySelector('#ma-dur-row').addEventListener('click', (e) => {
      const b = e.target.closest('[data-dur]');
      if (!b || timerId) return;
      durationMins = Number(b.dataset.dur);
      remainingSec = durationMins * 60;
      modal.querySelectorAll('#ma-dur-row .ma-chip').forEach(x => x.classList.remove('active'));
      b.classList.add('active');
      updateUI();
    });
    modal.querySelector('#ma-sp-row').addEventListener('click', (e) => {
      const b = e.target.closest('[data-sp]');
      if (!b) return;
      speciesIdx = Number(b.dataset.sp);
      modal.querySelectorAll('#ma-sp-row .ma-chip').forEach(x => x.classList.remove('active'));
      b.classList.add('active');
      updateUI();
    });
    modal.querySelector('#ma-snd-row').addEventListener('click', (e) => {
      const b = e.target.closest('[data-snd]');
      if (!b) return;
      soundMode = b.dataset.snd;
      modal.querySelectorAll('#ma-snd-row .ma-chip').forEach(x => x.classList.remove('active'));
      b.classList.add('active');
      if (timerId) setAmbientSound(soundMode);
    });

    openForestModal = () => { modal.classList.add('open'); updateUI(); };
    pill.addEventListener('click', openForestModal);
    modal.querySelector('#ma-forest-close').addEventListener('click', () => modal.classList.remove('open'));
    modal.addEventListener('click', (e) => { if (e.target === modal) modal.classList.remove('open'); });
    updateUI();
  }

  /* ------------------------------------------------------------------------
     5. FSRS SPACED-REPETITION FLASHCARD STUDIO
     ------------------------------------------------------------------------ */
  let openFsrsModal = () => {};
  function mountFsrsStudio() {
    let cards = DataStore.load('medatlas_fsrs_cards', [
      { id: 'c1', front: 'Classic Triad of Normal Pressure Hydrocephalus (NPH)?', back: 'Wet (urinary incontinence), Wobbly (magnetic gait), Wacky (dementia)', due: 0, reps: 0 },
      { id: 'c2', front: 'Drug of choice for Acute Severe Hyperkalemia (cardiac membrane stabilization)?', back: 'IV Calcium Gluconate 10% (protects myocardium within 1–3 min)', due: 0, reps: 0 }
    ]);

    const modal = document.createElement('div');
    modal.id = 'ma-fsrs-modal';
    modal.className = 'ma-modal-backdrop';
    modal.innerHTML = `
      <div class="ma-modal-card">
        <div class="ma-forest-header">
          <h3>🧠 FSRS Active-Recall Deck</h3>
          <button class="ma-chip" id="ma-fsrs-close">✕</button>
        </div>
        <div id="ma-fsrs-count" style="font-size:12px;color:var(--ma-dim);"></div>
        <div class="ma-fsrs-card" id="ma-fsrs-card"></div>
        <div class="ma-fsrs-rate-row" id="ma-fsrs-rates" style="display:none;">
          <button class="ma-fsrs-btn" data-grade="1" style="border-color:#c0392b;color:#f5b7b1;">Again · 1m</button>
          <button class="ma-fsrs-btn" data-grade="2" style="border-color:#d4ac0d;color:#f9e79f;">Hard · 10m</button>
          <button class="ma-fsrs-btn" data-grade="3" style="border-color:#1e8449;color:#a9dfbf;">Good · 1d</button>
          <button class="ma-fsrs-btn" data-grade="4" style="border-color:#1a5276;color:#aed6f1;">Easy · 4d</button>
        </div>
        <div style="margin-top:14px;display:flex;gap:8px;">
          <button class="ma-chip" id="ma-fsrs-add" style="flex:1;">+ New Clinical Pearl Card</button>
        </div>
      </div>
    `;
    document.body.appendChild(modal);

    let activeCard = null, revealed = false;
    const cardEl = modal.querySelector('#ma-fsrs-card');
    const ratesEl = modal.querySelector('#ma-fsrs-rates');
    const countEl = modal.querySelector('#ma-fsrs-count');

    const renderDeck = () => {
      const now = Date.now();
      const due = cards.filter(c => (c.due || 0) <= now);
      countEl.textContent = `${due.length} due now · ${cards.length} total cards (saved in MedAtlasData)`;
      activeCard = due[0] || cards[0] || null;
      revealed = false;
      ratesEl.style.display = 'none';
      if (!activeCard) {
        cardEl.innerHTML = `<div style="color:var(--ma-dim);">No flashcards yet. Tap + New Clinical Pearl Card!</div>`;
        return;
      }
      cardEl.innerHTML = `
        <div style="font-size:11px;text-transform:uppercase;letter-spacing:.12em;color:#76d7c4;">Question · Tap to reveal</div>
        <div style="font-size:16px;font-weight:700;color:#fff;">${activeCard.front}</div>
      `;
    };

    cardEl.addEventListener('click', () => {
      if (!activeCard || revealed) return;
      revealed = true;
      haptic('confirm');
      cardEl.innerHTML = `
        <div style="font-size:13px;color:var(--ma-dim);">${activeCard.front}</div>
        <div style="width:40px;height:1px;background:var(--ma-line);"></div>
        <div style="font-size:15.5px;font-weight:700;color:#a7f3d0;">${activeCard.back}</div>
      `;
      ratesEl.style.display = 'grid';
    });

    ratesEl.addEventListener('click', (e) => {
      const btn = e.target.closest('[data-grade]');
      if (!btn || !activeCard) return;
      const g = Number(btn.dataset.grade);
      const mins = g === 1 ? 1 : g === 2 ? 10 : g === 3 ? 1440 : 5760;
      activeCard.due = Date.now() + mins * 60000;
      activeCard.reps = (activeCard.reps || 0) + 1;
      DataStore.save('medatlas_fsrs_cards', cards);
      haptic('confirm');
      renderDeck();
    });

    modal.querySelector('#ma-fsrs-add').addEventListener('click', () => {
      const front = prompt('Flashcard Front (Clinical Vignette / Question):');
      if (!front) return;
      const back = prompt('Flashcard Back (High-Yield Answer):');
      if (!back) return;
      cards.unshift({ id: `c_${Date.now()}`, front, back, due: 0, reps: 0 });
      DataStore.save('medatlas_fsrs_cards', cards);
      renderDeck();
    });

    openFsrsModal = () => { modal.classList.add('open'); renderDeck(); };
    modal.querySelector('#ma-fsrs-close').addEventListener('click', () => modal.classList.remove('open'));
    modal.addEventListener('click', (e) => { if (e.target === modal) modal.classList.remove('open'); });
  }

  /* ------------------------------------------------------------------------
     6. QUICK-COMMAND PALETTE (⌘)
     ------------------------------------------------------------------------ */
  function mountCommandPalette() {
    const fab = document.createElement('button');
    fab.id = 'ma-cmd-fab';
    fab.title = 'MedAtlas Command Palette';
    fab.textContent = '⌘';
    document.body.appendChild(fab);

    const modal = document.createElement('div');
    modal.id = 'ma-cmd-modal';
    modal.className = 'ma-modal-backdrop';
    modal.innerHTML = `
      <div class="ma-modal-card" style="padding:14px;">
        <input class="ma-cmd-input" id="ma-cmd-search" placeholder="Jump to Forest Focus, FSRS Deck, S-Pen PDF, Videos, QBank..." />
        <div id="ma-cmd-list"></div>
      </div>
    `;
    document.body.appendChild(modal);

    const actions = [
      { label: '🌲 Open Focus Forest Garden', run: () => openForestModal() },
      { label: '🧠 Open FSRS Active-Recall Flashcards', run: () => openFsrsModal() },
      { label: '✍️ Open Samsung-Notes S-Pen PDF Studio', run: () => document.querySelector('[data-view="pdf"]')?.click() },
      { label: '🎬 Open Video Lecture Studio', run: () => document.querySelector('[data-view="videos"], [data-view="video"]')?.click() },
      { label: '⚡ Switch to QBank / MCQs', run: () => document.querySelector('[data-view="qbank"], [data-view="home"]')?.click() },
      { label: '🕸️ Open Knowledge Graph', run: () => document.querySelector('[data-view="graph"]')?.click() },
      { label: '📺 Enter Picture-in-Picture (PiP)', run: () => { const b = bridge(); if (b.enterPip) b.enterPip(); } },
      { label: '💾 Show Persistent Data Folder Path', run: () => { const b = bridge(); alert('Persistent Data Folder:\n' + (b.getDataDirPath ? b.getDataDirPath() : 'IndexedDB / localStorage')); } }
    ];

    const listEl = modal.querySelector('#ma-cmd-list');
    const searchEl = modal.querySelector('#ma-cmd-search');
    const renderList = (q = '') => {
      const needle = q.trim().toLowerCase();
      listEl.innerHTML = '';
      actions.filter(a => a.label.toLowerCase().includes(needle)).forEach(a => {
        const btn = document.createElement('button');
        btn.className = 'ma-cmd-item';
        btn.innerHTML = `<span>${a.label}</span><span style="opacity:.4">↵</span>`;
        btn.onclick = () => { modal.classList.remove('open'); haptic('confirm'); a.run(); };
        listEl.appendChild(btn);
      });
    };
    searchEl.addEventListener('input', () => renderList(searchEl.value));
    fab.addEventListener('click', () => {
      modal.classList.toggle('open');
      if (modal.classList.contains('open')) { renderList(''); searchEl.value = ''; searchEl.focus(); }
    });
    modal.addEventListener('click', (e) => { if (e.target === modal) modal.classList.remove('open'); });
    document.addEventListener('keydown', (e) => {
      if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'k') { e.preventDefault(); fab.click(); }
    });
  }

  /* ------------------------------------------------------------------------
     7. FLAGSHIP GESTURE VIDEO STUDIO (Direct MP4/WebM)
     ------------------------------------------------------------------------ */
  function enhanceVideo(video) {
    if (!video || video.dataset.maEnhanced) return;
    video.dataset.maEnhanced = '1';
    const parent = video.parentElement;
    if (!parent) return;
    parent.classList.add('ma-vid-shell');

    const toast = document.createElement('div');
    toast.className = 'ma-vid-toast';
    parent.appendChild(toast);
    let toastTimer = null;
    const showToast = (msg) => {
      toast.textContent = msg;
      toast.classList.add('show');
      clearTimeout(toastTimer);
      toastTimer = setTimeout(() => toast.classList.remove('show'), 900);
    };

    const hud = document.createElement('div');
    hud.className = 'ma-vid-hud-bar';
    const speeds = [0.75, 1, 1.25, 1.5, 1.75, 2, 2.5, 3];
    let speedIdx = 1, loopA = null, loopB = null;
    hud.innerHTML = `
      <div style="display:flex;gap:5px;align-items:center;">
        <button class="ma-vid-chip" data-act="back">-10s</button>
        <button class="ma-vid-chip" data-act="fwd">+10s</button>
        <button class="ma-vid-chip" data-act="speed">1.0x</button>
        <button class="ma-vid-chip" data-act="ab">A-B</button>
      </div>
      <div style="display:flex;gap:5px;align-items:center;">
        <button class="ma-vid-chip" data-act="snap">📸 Bookmark</button>
        <button class="ma-vid-chip" data-act="pip">📺 PiP</button>
      </div>
    `;
    parent.appendChild(hud);

    video.addEventListener('timeupdate', () => {
      if (loopA !== null && loopB !== null && video.currentTime >= loopB) video.currentTime = loopA;
    });

    hud.addEventListener('click', (e) => {
      const btn = e.target.closest('[data-act]');
      if (!btn) return;
      const b = bridge(), act = btn.dataset.act;
      if (act === 'back') { video.currentTime = Math.max(0, video.currentTime - 10); showToast('⏪ -10s'); }
      if (act === 'fwd')  { video.currentTime = Math.min(video.duration || 99999, video.currentTime + 10); showToast('⏩ +10s'); }
      if (act === 'speed') {
        speedIdx = (speedIdx + 1) % speeds.length;
        video.playbackRate = speeds[speedIdx];
        btn.textContent = `${speeds[speedIdx]}x`;
        showToast(`⚡ ${speeds[speedIdx]}x`);
      }
      if (act === 'ab') {
        if (loopA === null) { loopA = video.currentTime; btn.textContent = 'A✓ → B'; btn.classList.add('active'); showToast('Loop A set'); }
        else if (loopB === null) { loopB = Math.max(loopA + 1, video.currentTime); btn.textContent = 'A-B ON'; showToast('🔁 A-B Active'); }
        else { loopA = loopB = null; btn.textContent = 'A-B'; btn.classList.remove('active'); showToast('Loop Off'); }
      }
      if (act === 'pip') {
        if (b.enterPip) b.enterPip();
        else if (document.pictureInPictureEnabled) video.requestPictureInPicture().catch(() => {});
      }
      if (act === 'snap') {
        const ts = `${Math.floor(video.currentTime / 60)}:${String(Math.floor(video.currentTime % 60)).padStart(2, '0')}`;
        const saved = DataStore.load('medatlas_video_bookmarks', []);
        saved.unshift({ time: ts, seconds: video.currentTime, created: Date.now() });
        DataStore.save('medatlas_video_bookmarks', saved.slice(0, 80));
        haptic('confirm');
        showToast(`📸 Saved @ ${ts}`);
      }
    });

    const gest = document.createElement('div');
    gest.className = 'ma-vid-gesture-layer';
    parent.appendChild(gest);

    let lastTap = 0, startY = 0, mode = null, startVal = 0.5;
    gest.addEventListener('pointerdown', (e) => {
      const now = Date.now(), rect = gest.getBoundingClientRect(), b = bridge();
      const isLeft = (e.clientX - rect.left) < rect.width / 2;
      if (now - lastTap < 280) {
        if (isLeft) { video.currentTime = Math.max(0, video.currentTime - 10); showToast('⏪ -10s'); }
        else { video.currentTime = Math.min(video.duration || 99999, video.currentTime + 10); showToast('⏩ +10s'); }
        haptic('confirm');
        lastTap = 0;
        return;
      }
      lastTap = now;
      startY = e.clientY;
      mode = isLeft ? 'bright' : 'vol';
      startVal = isLeft ? (b.getBrightness ? b.getBrightness() : 0.5) : (b.getVolume ? b.getVolume() : 50);
    });
    gest.addEventListener('pointermove', (e) => {
      if (!mode) return;
      const dy = startY - e.clientY, b = bridge();
      if (Math.abs(dy) < 18) return;
      if (mode === 'bright' && b.setBrightness) {
        const next = Math.max(0.05, Math.min(1, startVal + dy / 260));
        b.setBrightness(next);
        showToast(`☀️ Brightness ${Math.round(next * 100)}%`);
      } else if (mode === 'vol' && b.adjustVolume) {
        const next = Math.max(0, Math.min(100, Math.round(startVal + dy / 2.6)));
        b.adjustVolume(next);
        showToast(`🔊 Volume ${next}%`);
      }
    });
    const endGest = () => { mode = null; };
    gest.addEventListener('pointerup', endGest);
    gest.addEventListener('pointercancel', endGest);
  }

  /* ------------------------------------------------------------------------
     8. SAMSUNG NOTES–STYLE S-PEN PDF STUDIO (Smooth Quadratic Bezier Ink)
     ------------------------------------------------------------------------ */
  function mountSPenPdfStudio() {
    const dock = document.createElement('div');
    dock.id = 'ma-spen-dock';
    dock.innerHTML = `
      <button class="ma-spen-btn active" data-tool="fountain">✒️ Pen</button>
      <button class="ma-spen-btn" data-tool="highlighter">🖍️ Highlight</button>
      <button class="ma-spen-btn" data-tool="arrow">↗️ Arrow</button>
      <button class="ma-spen-btn" data-tool="rect">▭ Box</button>
      <button class="ma-spen-btn" data-tool="text">T Text</button>
      <button class="ma-spen-btn" data-tool="sticky">📝 Sticky</button>
      <button class="ma-spen-btn" data-tool="eraser">🧽 Eraser</button>
      <span class="ma-swatch active" data-color="#2dd4bf" style="background:#2dd4bf"></span>
      <span class="ma-swatch" data-color="#f4d03f" style="background:#f4d03f"></span>
      <span class="ma-swatch" data-color="#e74c3c" style="background:#e74c3c"></span>
      <span class="ma-swatch" data-color="#38bdf8" style="background:#38bdf8"></span>
      <span class="ma-swatch" data-color="#ffffff" style="background:#ffffff"></span>
      <input id="ma-spen-size" type="range" min="1" max="18" value="3" style="width:60px;accent-color:#2dd4bf;" />
      <button class="ma-spen-btn" data-act="undo">↶</button>
      <button class="ma-spen-btn" data-act="export">💾 PNG</button>
    `;
    document.body.appendChild(dock);

    let tool = 'fountain', color = '#2dd4bf', size = 3;
    const history = [];

    dock.addEventListener('click', (e) => {
      const t = e.target.closest('[data-tool]');
      if (t) {
        tool = t.dataset.tool;
        dock.querySelectorAll('[data-tool]').forEach(b => b.classList.remove('active'));
        t.classList.add('active');
        haptic('tick');
      }
      const sw = e.target.closest('.ma-swatch');
      if (sw) {
        color = sw.dataset.color;
        dock.querySelectorAll('.ma-swatch').forEach(s => s.classList.remove('active'));
        sw.classList.add('active');
        haptic('tick');
      }
      const act = e.target.closest('[data-act]');
      if (act) {
        const canvas = document.querySelector('#view-pdf:not([hidden]) canvas, #splitPdfCanvas');
        if (!canvas) return;
        const ctx = canvas.getContext('2d');
        if (act.dataset.act === 'undo' && history.length) {
          ctx.putImageData(history.pop(), 0, 0);
          haptic('tick');
        }
        if (act.dataset.act === 'export') {
          const a = document.createElement('a');
          a.href = canvas.toDataURL('image/png');
          a.download = `MedAtlas-SPen-${Date.now()}.png`;
          a.click();
          haptic('confirm');
        }
      }
    });
    dock.querySelector('#ma-spen-size').addEventListener('input', (e) => { size = Number(e.target.value); });

    setInterval(() => {
      const pdfView = document.getElementById('view-pdf');
      dock.classList.toggle('visible', Boolean(pdfView && !pdfView.hidden));
    }, 400);

    function bindCanvas(canvas) {
      if (!canvas || canvas.dataset.maSpenBound) return;
      canvas.dataset.maSpenBound = '1';
      let drawing = false, startPt = null, prevPt = null, midPt = null, snapshot = null;

      canvas.addEventListener('pointerdown', (e) => {
        // Hardware Palm Rejection: S-Pen draws automatically; finger touch only draws when Annotate mode is ON
        if (e.pointerType === 'touch' && !canvas.classList.contains('drawing')) return;
        const rect = canvas.getBoundingClientRect();
        if (canvas.width !== Math.round(rect.width) || canvas.height !== Math.round(rect.height)) {
          canvas.width = Math.max(1, Math.round(rect.width));
          canvas.height = Math.max(1, Math.round(rect.height));
        }
        const x = e.clientX - rect.left, y = e.clientY - rect.top;

        if (tool === 'sticky' || tool === 'text') {
          const el = document.createElement('div');
          el.className = tool === 'sticky' ? 'ma-sticky-note' : 'ma-text-box';
          el.contentEditable = 'true';
          el.textContent = tool === 'sticky' ? 'Clinical pearl...' : 'Label...';
          el.style.left = `${x}px`;
          el.style.top = `${y}px`;
          canvas.parentElement.appendChild(el);
          el.focus();
          haptic('confirm');
          return;
        }

        const ctx = canvas.getContext('2d');
        history.push(ctx.getImageData(0, 0, canvas.width, canvas.height));
        if (history.length > 35) history.shift();
        snapshot = ctx.getImageData(0, 0, canvas.width, canvas.height);

        drawing = true;
        startPt = { x, y };
        prevPt = { x, y };
        midPt = { x, y };
        canvas.setPointerCapture(e.pointerId);
      });

      canvas.addEventListener('pointermove', (e) => {
        if (!drawing) return;
        const rect = canvas.getBoundingClientRect();
        const x = e.clientX - rect.left, y = e.clientY - rect.top;
        const ctx = canvas.getContext('2d');
        const pressure = e.pointerType === 'pen' ? Math.max(0.25, e.pressure || 0.55) : 0.7;

        if (tool === 'arrow' || tool === 'rect') {
          ctx.putImageData(snapshot, 0, 0);
          ctx.save();
          ctx.strokeStyle = color;
          ctx.lineWidth = size;
          ctx.lineCap = 'round';
          ctx.beginPath();
          if (tool === 'rect') ctx.strokeRect(startPt.x, startPt.y, x - startPt.x, y - startPt.y);
          else {
            ctx.moveTo(startPt.x, startPt.y);
            ctx.lineTo(x, y);
            const ang = Math.atan2(y - startPt.y, x - startPt.x);
            ctx.lineTo(x - 14 * Math.cos(ang - 0.5), y - 14 * Math.sin(ang - 0.5));
            ctx.moveTo(x, y);
            ctx.lineTo(x - 14 * Math.cos(ang + 0.5), y - 14 * Math.sin(ang + 0.5));
            ctx.stroke();
          }
          ctx.restore();
          return;
        }

        // Smooth Quadratic Bezier curve interpolation (Samsung Notes feel)
        const newMid = { x: (prevPt.x + x) / 2, y: (prevPt.y + y) / 2 };
        ctx.save();
        ctx.lineCap = 'round';
        ctx.lineJoin = 'round';
        if (tool === 'eraser') {
          ctx.globalCompositeOperation = 'destination-out';
          ctx.lineWidth = size * 5.2;
        } else if (tool === 'highlighter') {
          ctx.globalCompositeOperation = 'multiply';
          ctx.strokeStyle = color;
          ctx.globalAlpha = 0.28;
          ctx.lineWidth = size * 4.8;
        } else {
          ctx.strokeStyle = color;
          ctx.lineWidth = Math.max(1, size * (0.55 + pressure * 1.15));
        }
        ctx.beginPath();
        ctx.moveTo(midPt.x, midPt.y);
        ctx.quadraticCurveTo(prevPt.x, prevPt.y, newMid.x, newMid.y);
        ctx.stroke();
        ctx.restore();
        prevPt = { x, y };
        midPt = newMid;
      });

      const stop = () => { drawing = false; };
      canvas.addEventListener('pointerup', stop);
      canvas.addEventListener('pointercancel', stop);
    }

    const scan = () => {
      document.querySelectorAll('.pdf-annot-canvas, #splitPdfCanvas').forEach(bindCanvas);
      document.querySelectorAll('video').forEach(enhanceVideo);
    };
    scan();
    new MutationObserver(scan).observe(document.body, { childList: true, subtree: true });
  }

  /* ------------------------------------------------------------------------
     BOOT
     ------------------------------------------------------------------------ */
  const init = () => {
    mountBootSplash();
    mountForestFocus();
    mountFsrsStudio();
    mountCommandPalette();
    mountSPenPdfStudio();
  };
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', init);
  else init();
})();
