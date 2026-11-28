/* ==========================================================================
   MedAtlas OS v3.0 — Native Haptics, Boot Screen, Gesture Video & S-Pen PDF
   ========================================================================== */
(() => {
  const native = window.MedAtlasNative || {};
  const haptic = (type = 'tick') => {
    try { if (typeof native.haptic === 'function') native.haptic(type); } catch (_) {}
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
        <svg width="88" height="88" viewBox="0 0 108 108" fill="none">
          <defs>
            <linearGradient id="maGrad" x1="28" y1="22" x2="80" y2="86" gradientUnits="userSpaceOnUse">
              <stop offset="0%" stop-color="#38BDF8"/>
              <stop offset="100%" stop-color="#2DD4BF"/>
            </linearGradient>
          </defs>
          <path d="M54 14L86 32.5V69.5L54 88L22 69.5V32.5L54 14Z" stroke="url(#maGrad)" stroke-width="2.5" fill="rgba(15,23,42,0.75)"/>
          <path d="M48 31H60V45H74V57H60V71H48V57H34V45H48V31Z" fill="url(#maGrad)" opacity="0.92"/>
          <path class="ma-boot-ecg" d="M26 51H41L45 40L51 62L57 37L62 56L66 51H82" stroke="#070812" stroke-width="3.2" stroke-linecap="round" stroke-linejoin="round"/>
        </svg>
      </div>
      <div class="ma-boot-title">MEDATLAS OS</div>
      <div class="ma-boot-sub">Clinical Intelligence · v3.0</div>
      <div class="ma-boot-bar-track"><div class="ma-boot-bar-fill" id="ma-boot-fill"></div></div>
    `;
    document.body.appendChild(splash);
    const fill = splash.querySelector('#ma-boot-fill');
    requestAnimationFrame(() => { fill.style.width = '42%'; });
    setTimeout(() => { fill.style.width = '82%'; }, 320);
    setTimeout(() => { fill.style.width = '100%'; }, 680);
    setTimeout(() => {
      splash.classList.add('ma-boot-exit');
      haptic('confirm');
      setTimeout(() => splash.remove(), 600);
    }, 950);
  }

  /* ------------------------------------------------------------------------
     2. GLOBAL NATIVE HAPTICS ON INTERACTIVE ELEMENTS
     ------------------------------------------------------------------------ */
  document.addEventListener('click', (e) => {
    const el = e.target.closest('button, .pill, .os-btn, [data-view], .q-opt');
    if (el) haptic('tick');
  }, { passive: true });

  /* ------------------------------------------------------------------------
     3. QUICK-COMMAND PALETTE (⌘) + FOCUS POMODORO HUD
     ------------------------------------------------------------------------ */
  function mountCommandAndPomodoro() {
    const fab = document.createElement('button');
    fab.id = 'ma-cmd-fab';
    fab.title = 'MedAtlas Command Palette';
    fab.textContent = '⌘';
    document.body.appendChild(fab);

    const pomo = document.createElement('div');
    pomo.id = 'ma-pomo-pill';
    pomo.innerHTML = `<span class="ma-dot"></span><span id="ma-pomo-time">25:00</span>`;
    document.body.appendChild(pomo);

    let pomoSec = 25 * 60, pomoTimer = null;
    const renderPomo = () => {
      const m = String(Math.floor(pomoSec / 60)).padStart(2, '0');
      const s = String(pomoSec % 60).padStart(2, '0');
      pomo.querySelector('#ma-pomo-time').textContent = `${m}:${s}`;
    };
    pomo.addEventListener('click', () => {
      haptic('confirm');
      if (pomoTimer) {
        clearInterval(pomoTimer);
        pomoTimer = null;
        pomo.style.borderColor = 'rgba(56,189,248,0.22)';
      } else {
        pomo.style.borderColor = '#2dd4bf';
        pomoTimer = setInterval(() => {
          if (pomoSec > 0) { pomoSec--; renderPomo(); }
          else { clearInterval(pomoTimer); pomoTimer = null; haptic('heavy'); pomoSec = 25 * 60; renderPomo(); }
        }, 1000);
      }
    });

    const modal = document.createElement('div');
    modal.id = 'ma-cmd-modal';
    modal.innerHTML = `
      <div class="ma-cmd-card">
        <input class="ma-cmd-input" id="ma-cmd-search" placeholder="Jump to QBank, PDF S-Pen Studio, Video, Graph, Notes..." />
        <div class="ma-cmd-list" id="ma-cmd-list"></div>
      </div>
    `;
    document.body.appendChild(modal);

    const actions = [
      { label: '⚡ Switch to QBank / MCQs', run: () => document.querySelector('[data-view="qbank"], [data-view="home"]')?.click() },
      { label: '✍️ Open Samsung-Notes S-Pen PDF Studio', run: () => document.querySelector('[data-view="pdf"]')?.click() },
      { label: '🎬 Open Video Lecture Studio', run: () => document.querySelector('[data-view="video"], [data-view="videos"]')?.click() },
      { label: '🕸️ Open Knowledge Graph', run: () => document.querySelector('[data-view="graph"]')?.click() },
      { label: '📺 Enter Picture-in-Picture (PiP)', run: () => { if (native.enterPip) native.enterPip(); } },
      { label: '⏱️ Toggle 25-Min Focus Pomodoro', run: () => pomo.click() },
      { label: '🔄 Reset Pomodoro Timer', run: () => { pomoSec = 25 * 60; renderPomo(); } }
    ];

    const listEl = modal.querySelector('#ma-cmd-list');
    const searchEl = modal.querySelector('#ma-cmd-search');
    const renderList = (q = '') => {
      const needle = q.trim().toLowerCase();
      listEl.innerHTML = '';
      actions.filter(a => a.label.toLowerCase().includes(needle)).forEach(a => {
        const btn = document.createElement('button');
        btn.className = 'ma-cmd-item';
        btn.innerHTML = `<span>${a.label}</span><span style="opacity:.45">↵</span>`;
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
      if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'k') {
        e.preventDefault(); fab.click();
      }
    });
  }

  /* ------------------------------------------------------------------------
     4. FLAGSHIP GESTURE VIDEO STUDIO (Double-Tap, Brightness/Vol, A-B, PiP)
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

    // Pro HUD bar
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
        <button class="ma-vid-chip" data-act="snap">📸 Card</button>
        <button class="ma-vid-chip" data-act="pip">📺 PiP</button>
      </div>
    `;
    parent.appendChild(hud);

    video.addEventListener('timeupdate', () => {
      if (loopA !== null && loopB !== null && video.currentTime >= loopB) {
        video.currentTime = loopA;
      }
    });

    hud.addEventListener('click', (e) => {
      const btn = e.target.closest('[data-act]');
      if (!btn) return;
      const act = btn.dataset.act;
      if (act === 'back') { video.currentTime = Math.max(0, video.currentTime - 10); showToast('⏪ -10s'); }
      if (act === 'fwd')  { video.currentTime = Math.min(video.duration || 99999, video.currentTime + 10); showToast('⏩ +10s'); }
      if (act === 'speed') {
        speedIdx = (speedIdx + 1) % speeds.length;
        video.playbackRate = speeds[speedIdx];
        btn.textContent = `${speeds[speedIdx]}x`;
        showToast(`⚡ ${speeds[speedIdx]}x Speed`);
      }
      if (act === 'ab') {
        if (loopA === null) { loopA = video.currentTime; btn.textContent = 'A✓ → B'; btn.classList.add('active'); showToast('Loop A set'); }
        else if (loopB === null) { loopB = Math.max(loopA + 1, video.currentTime); btn.textContent = 'A-B ON'; showToast('🔁 A-B Loop Active'); }
        else { loopA = loopB = null; btn.textContent = 'A-B'; btn.classList.remove('active'); showToast('Loop Off'); }
      }
      if (act === 'pip') {
        if (native.enterPip) native.enterPip();
        else if (document.pictureInPictureEnabled) video.requestPictureInPicture().catch(() => {});
      }
      if (act === 'snap') {
        const ts = `${Math.floor(video.currentTime / 60)}:${String(Math.floor(video.currentTime % 60)).padStart(2, '0')}`;
        const saved = JSON.parse(localStorage.getItem('medatlas_video_bookmarks') || '[]');
        saved.unshift({ time: ts, seconds: video.currentTime, created: Date.now() });
        localStorage.setItem('medatlas_video_bookmarks', JSON.stringify(saved.slice(0, 50)));
        haptic('confirm');
        showToast(`📸 Saved Bookmark @ ${ts}`);
      }
    });

    // Gesture Layer: Double-tap ±10s + Swipe Brightness (Left) / Volume (Right)
    const gest = document.createElement('div');
    gest.className = 'ma-vid-gesture-layer';
    parent.appendChild(gest);

    let lastTap = 0, startY = 0, startX = 0, mode = null, startVal = 0.5;
    gest.addEventListener('pointerdown', (e) => {
      const now = Date.now();
      const rect = gest.getBoundingClientRect();
      const isLeft = (e.clientX - rect.left) < rect.width / 2;
      if (now - lastTap < 280) {
        if (isLeft) { video.currentTime = Math.max(0, video.currentTime - 10); showToast('⏪ -10s'); }
        else { video.currentTime = Math.min(video.duration || 99999, video.currentTime + 10); showToast('⏩ +10s'); }
        haptic('confirm');
        lastTap = 0;
        return;
      }
      lastTap = now;
      startX = e.clientX; startY = e.clientY;
      mode = isLeft ? 'bright' : 'vol';
      startVal = isLeft ? (native.getBrightness ? native.getBrightness() : 0.5) : (native.getVolume ? native.getVolume() : 50);
    });

    gest.addEventListener('pointermove', (e) => {
      if (!mode) return;
      const dy = startY - e.clientY;
      if (Math.abs(dy) < 18) return;
      if (mode === 'bright' && native.setBrightness) {
        const next = Math.max(0.05, Math.min(1, startVal + dy / 260));
        native.setBrightness(next);
        showToast(`☀️ Brightness ${Math.round(next * 100)}%`);
      } else if (mode === 'vol' && native.adjustVolume) {
        const next = Math.max(0, Math.min(100, Math.round(startVal + dy / 2.6)));
        native.adjustVolume(next);
        showToast(`🔊 Volume ${next}%`);
      }
    });

    gest.addEventListener('pointerup', () => { mode = null; });
    gest.addEventListener('pointercancel', () => { mode = null; });
  }

  /* ------------------------------------------------------------------------
     5. SAMSUNG NOTES–STYLE S-PEN PDF STUDIO
     ------------------------------------------------------------------------ */
  function mountSPenPdfStudio() {
    const dock = document.createElement('div');
    dock.id = 'ma-spen-dock';
    dock.innerHTML = `
      <button class="ma-spen-btn active" data-tool="fountain">✒️ Fountain</button>
      <button class="ma-spen-btn" data-tool="highlighter">🖍️ Highlight</button>
      <button class="ma-spen-btn" data-tool="arrow">↗️ Arrow</button>
      <button class="ma-spen-btn" data-tool="rect">▭ Box</button>
      <button class="ma-spen-btn" data-tool="eraser">🧽 Eraser</button>
      <button class="ma-spen-btn" data-tool="sticky">📝 Sticky</button>
      <span class="ma-swatch active" data-color="#38bdf8" style="background:#38bdf8"></span>
      <span class="ma-swatch" data-color="#facc15" style="background:#facc15"></span>
      <span class="ma-swatch" data-color="#f43f5e" style="background:#f43f5e"></span>
      <span class="ma-swatch" data-color="#4ade80" style="background:#4ade80"></span>
      <span class="ma-swatch" data-color="#ffffff" style="background:#ffffff"></span>
      <input id="ma-spen-size" type="range" min="1" max="18" value="3" style="width:64px;accent-color:#38bdf8;" />
      <button class="ma-spen-btn" data-act="undo">↶</button>
      <button class="ma-spen-btn" data-act="export">💾 PNG</button>
    `;
    document.body.appendChild(dock);

    let tool = 'fountain', color = '#38bdf8', size = 3;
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
          a.download = `MedAtlas-SPen-Notes-${Date.now()}.png`;
          a.click();
          haptic('confirm');
        }
      }
    });
    dock.querySelector('#ma-spen-size').addEventListener('input', (e) => { size = Number(e.target.value); });

    // Show/hide S-Pen dock automatically when PDF view is active
    const syncDockVisibility = () => {
      const pdfView = document.getElementById('view-pdf');
      const isPdfOpen = pdfView && !pdfView.hidden;
      dock.classList.toggle('visible', Boolean(isPdfOpen));
    };
    setInterval(syncDockVisibility, 450);

    // Attach S-Pen pressure-sensitive engine with Palm Rejection to PDF canvases
    function bindCanvas(canvas) {
      if (!canvas || canvas.dataset.maSpenBound) return;
      canvas.dataset.maSpenBound = '1';
      let drawing = false, startPt = null, lastPt = null, snapshot = null;

      canvas.addEventListener('pointerdown', (e) => {
        // Hardware Palm Rejection: ignore finger touch if user is using S-Pen (allow pen & mouse)
        if (e.pointerType === 'touch' && !canvas.classList.contains('drawing')) return;
        const rect = canvas.getBoundingClientRect();
        if (canvas.width !== Math.round(rect.width) || canvas.height !== Math.round(rect.height)) {
          canvas.width = Math.max(1, Math.round(rect.width));
          canvas.height = Math.max(1, Math.round(rect.height));
        }
        const x = e.clientX - rect.left, y = e.clientY - rect.top;

        if (tool === 'sticky') {
          const note = document.createElement('div');
          note.className = 'ma-sticky-note';
          note.contentEditable = 'true';
          note.textContent = 'Clinical pearl...';
          note.style.left = `${x}px`;
          note.style.top = `${y}px`;
          canvas.parentElement.appendChild(note);
          note.focus();
          haptic('confirm');
          return;
        }

        const ctx = canvas.getContext('2d');
        history.push(ctx.getImageData(0, 0, canvas.width, canvas.height));
        if (history.length > 30) history.shift();
        snapshot = ctx.getImageData(0, 0, canvas.width, canvas.height);

        drawing = true;
        startPt = { x, y };
        lastPt = { x, y };
        canvas.setPointerCapture(e.pointerId);
      });

      canvas.addEventListener('pointermove', (e) => {
        if (!drawing) return;
        const rect = canvas.getBoundingClientRect();
        const x = e.clientX - rect.left, y = e.clientY - rect.top;
        const ctx = canvas.getContext('2d');
        const pressure = e.pointerType === 'pen' ? Math.max(0.25, e.pressure || 0.5) : 0.7;

        if (tool === 'arrow' || tool === 'rect') {
          ctx.putImageData(snapshot, 0, 0);
          ctx.save();
          ctx.strokeStyle = color;
          ctx.lineWidth = size;
          ctx.lineCap = 'round';
          ctx.beginPath();
          if (tool === 'rect') {
            ctx.strokeRect(startPt.x, startPt.y, x - startPt.x, y - startPt.y);
          } else {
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

        ctx.save();
        ctx.lineCap = 'round';
        ctx.lineJoin = 'round';
        if (tool === 'eraser') {
          ctx.globalCompositeOperation = 'destination-out';
          ctx.lineWidth = size * 5;
        } else if (tool === 'highlighter') {
          ctx.globalCompositeOperation = 'multiply';
          ctx.strokeStyle = color;
          ctx.globalAlpha = 0.32;
          ctx.lineWidth = size * 4.5;
        } else {
          ctx.strokeStyle = color;
          ctx.lineWidth = Math.max(1, size * (0.6 + pressure * 1.1));
        }
        ctx.beginPath();
        ctx.moveTo(lastPt.x, lastPt.y);
        ctx.lineTo(x, y);
        ctx.stroke();
        ctx.restore();
        lastPt = { x, y };
      });

      const stop = () => { drawing = false; };
      canvas.addEventListener('pointerup', stop);
      canvas.addEventListener('pointercancel', stop);
    }

    const scanCanvases = () => {
      document.querySelectorAll('.pdf-annot-canvas, #splitPdfCanvas').forEach(bindCanvas);
      document.querySelectorAll('video').forEach(enhanceVideo);
    };
    scanCanvases();
    new MutationObserver(scanCanvases).observe(document.body, { childList: true, subtree: true });
  }

  /* ------------------------------------------------------------------------
     BOOT
     ------------------------------------------------------------------------ */
  const init = () => {
    mountBootSplash();
    mountCommandAndPomodoro();
    mountSPenPdfStudio();
  };
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', init);
  else init();
})();
