/* Create: Cobbleworks wiki: navigation, live search, the ball database and the Calibrator simulator. No dependencies. */
(function () {
  'use strict';
  var $ = function (s, r) { return (r || document).querySelector(s); };
  var $$ = function (s, r) { return Array.prototype.slice.call((r || document).querySelectorAll(s)); };
  var esc = function (s) { return String(s).replace(/[&<>"]/g, function (c) { return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[c]; }); };

  // English text by default; the Russian pages bring window.CW_TEXT. {0}, {1}... are the values after the text.
  function t(s) {
    var a = arguments, w = window.CW_TEXT || {};
    return (w[s] == null ? s : w[s]).replace(/\{(\d)\}/g, function (m, i) { return a[+i + 1]; });
  }

  // ---------------------------------------------------------------- language switch: stay at the same section or ball
  $$('.langs a').forEach(function (a) { a.addEventListener('click', function () { a.href = a.getAttribute('href').split('#')[0] + location.hash; }); });

  // ---------------------------------------------------------------- mobile navigation
  var navBtn = $('#navbtn');
  if (navBtn) {
    navBtn.addEventListener('click', function () {
      var open = document.body.classList.toggle('nav-open');
      navBtn.setAttribute('aria-expanded', open ? 'true' : 'false');
    });
    document.addEventListener('click', function (e) {
      if (document.body.classList.contains('nav-open') && !e.target.closest('.side') && e.target !== navBtn) {
        document.body.classList.remove('nav-open'); navBtn.setAttribute('aria-expanded', 'false');
      }
    });
  }

  // ---------------------------------------------------------------- live search
  var input = $('#q'), box = $('#results'), INDEX = window.CW_SEARCH || [];
  var norm = function (s) { return s.toLowerCase().normalize('NFD').replace(/[̀-ͯ]/g, ''); };
  INDEX.forEach(function (e) { e._t = norm(e.t + ' ' + (e.s || '')); e._x = norm(e.x || ''); });
  var sel = -1, hits = [];
  // Russian words change their endings: "калибратора" also finds "калибратор", with a lower score
  var END = /(?:иями|ями|ами|ого|его|ому|ему|ыми|ими|ах|ях|ов|ев|еи|ои|ыи|ии|ая|яя|ое|ее|ые|ие|ых|их|ую|юю|ам|ям|ом|ем|ут|ют|ет|ит|ат|ть|а|я|ы|и|о|е|у|ю|ь)$/;
  function stem(w) { var s = /[а-я]/.test(w) ? w.replace(END, '') : w; return s.length >= 3 ? s : w; }
  function snippet(text, terms) {
    var n = norm(text), at = -1;
    for (var i = 0; i < terms.length && at < 0; i++) { at = n.indexOf(terms[i]); if (at < 0) at = n.indexOf(stem(terms[i])); }
    var start = Math.max(0, at - 50), s = (start ? '…' : '') + text.slice(start, start + 150) + (text.length > start + 150 ? '…' : '');
    var out = esc(s);
    terms.forEach(function (w) {
      if (w.length < 2) return;
      var letters = stem(w).replace(/[.*+?^${}()|[\]\\]/g, '\\$&').replace(/и/g, '[ий]').replace(/е/g, '[её]');
      out = out.replace(new RegExp('(' + letters + ')(?![^<]*>)', 'ig'), '<mark>$1</mark>');
    });
    return out;
  }
  function search(q) {
    var terms = norm(q).split(/\s+/).filter(Boolean);
    if (!terms.length) return [];
    var res = [];
    INDEX.forEach(function (e) {
      var score = 0;
      for (var i = 0; i < terms.length; i++) {
        var w = terms[i], inT = e._t.indexOf(w), inX = e._x.indexOf(w), s = stem(w);
        if (inT < 0 && inX < 0) { // only the ending differs
          inT = e._t.indexOf(s); inX = e._x.indexOf(s);
          if (inT < 0 && inX < 0) return;
          score += inT >= 0 ? 12 : 2;
          continue;
        }
        score += inT >= 0 ? (inT === 0 ? 30 : 18) : 0;
        score += inX >= 0 ? 4 : 0;
      }
      if (e.k === 'ball') score += 6;
      res.push({ e: e, score: score });
    });
    res.sort(function (a, b) { return b.score - a.score; });
    return res.slice(0, 14).map(function (r) { r.terms = terms; return r; });
  }
  function render() {
    if (!hits.length) { box.innerHTML = '<div class="none">' + t('Nothing found. Try “calibrator”, “patina” or a ball name.') + '</div>'; return; }
    box.innerHTML = hits.map(function (h, i) {
      var e = h.e;
      return '<a href="' + esc(e.u) + '"' + (i === sel ? ' class="sel"' : '') + ' data-i="' + i + '"><span class="pg">' + esc(e.p) + '</span><b>' +
        esc(e.s ? e.s : e.t) + '</b><small>' + snippet(e.x || e.t, h.terms) + '</small></a>';
    }).join('');
  }
  if (input && box) {
    input.addEventListener('input', function () {
      var q = input.value.trim();
      if (!q) { box.classList.remove('open'); return; }
      hits = search(q); sel = hits.length ? 0 : -1; render(); box.classList.add('open');
    });
    input.addEventListener('keydown', function (e) {
      if (!box.classList.contains('open')) return;
      if (e.key === 'ArrowDown') { sel = Math.min(hits.length - 1, sel + 1); render(); e.preventDefault(); }
      else if (e.key === 'ArrowUp') { sel = Math.max(0, sel - 1); render(); e.preventDefault(); }
      else if (e.key === 'Enter' && hits[sel]) { location.href = hits[sel].e.u; box.classList.remove('open'); document.body.classList.remove('nav-open'); }
      else if (e.key === 'Escape') { box.classList.remove('open'); input.blur(); }
    });
    box.addEventListener('click', function () { box.classList.remove('open'); document.body.classList.remove('nav-open'); });
    document.addEventListener('click', function (e) { if (!e.target.closest('.search')) box.classList.remove('open'); });
    document.addEventListener('keydown', function (e) {
      if (e.key === '/' && document.activeElement.tagName !== 'INPUT' && document.activeElement.tagName !== 'SELECT') {
        e.preventDefault(); if (window.innerWidth <= 920) document.body.classList.add('nav-open'); input.focus();
      }
    });
  }

  // ---------------------------------------------------------------- ball database
  var BALLS = window.CW_BALLS || [];
  var db = $('#balldb');
  if (db && BALLS.length) {
    var state = { tier: 'all', era: 'all', win: 'all', q: '' };
    var grid = $('#ballgrid'), count = $('#ballcount'), dlg = $('#balldlg'), dbody = $('#balldlg .body');
    function card(b) {
      var c = b.cal[0];
      return '<button class="ball" data-id="' + b.id + '" aria-label="' + esc(b.name) + '"><span class="in">' +
        '<span class="slot lg"><img class="px" src="' + b.icon + '" alt="" loading="lazy"></span>' +
        '<b>' + esc(b.name) + '</b><span class="meta"><span class="chip t-' + b.tier + '">' + esc(b.tierName) + '</span>' +
        (b.elite ? '<span class="chip elite">' + t('Elite') + '</span>' : b.ancient ? '<span class="chip ancient">' + t('Ancient') + '</span>' : '<span class="chip modern">' + t('Modern') + '</span>') + '</span>' +
        '<span class="rpm"><span>' + t('{0} RPM', c.min + '–' + c.max) + '</span><em>×' + (b.dupe ? c.yield[0] + '–' + c.yield[3] : '1') + '</em></span></span></button>';
    }
    function apply() {
      var q = state.q.toLowerCase();
      var list = BALLS.filter(function (b) {
        if (state.tier !== 'all' && b.tier !== state.tier) return false;
        if (state.era === 'modern' && (b.ancient)) return false;
        if (state.era === 'ancient' && !b.ancient) return false;
        if (state.era === 'elite' && !b.elite) return false;
        if (state.win !== 'all' && !b.cal.some(function (c) { return c.window === state.win; })) return false;
        if (q && (b.name + ' ' + b.workshop + ' ' + b.lidNames + ' ' + b.mechName).toLowerCase().indexOf(q) < 0) return false;
        return true;
      });
      count.textContent = t('{0} of {1} Poké Balls', list.length, BALLS.length);
      grid.innerHTML = list.length ? list.map(card).join('') : '<div class="empty">' + t('No ball matches these filters.') + '</div>';
    }
    $$('.seg[data-f]', db).forEach(function (seg) {
      seg.addEventListener('click', function (e) {
        var b = e.target.closest('button'); if (!b) return;
        $$('button', seg).forEach(function (x) { x.classList.toggle('on', x === b); x.setAttribute('aria-pressed', x === b ? 'true' : 'false'); });
        state[seg.getAttribute('data-f')] = b.getAttribute('data-v'); apply();
      });
    });
    var bq = $('#ballq');
    bq.addEventListener('input', function () { state.q = bq.value.trim(); apply(); });
    function open(id, push) {
      var b = BALLS.filter(function (x) { return x.id === id; })[0];
      if (!b) return;
      dbody.innerHTML = b.html;
      if (!dlg.open) { if (dlg.showModal) dlg.showModal(); else dlg.setAttribute('open', ''); }
      dlg.querySelector('.in').scrollTop = 0;
      if (push !== false && location.hash !== '#' + id) history.replaceState(null, '', '#' + id);
      $$('.vswitch button', dbody).forEach(function (btn) {
        btn.addEventListener('click', function () {
          var v = btn.getAttribute('data-v');
          $$('.vswitch button', dbody).forEach(function (x) { x.classList.toggle('on', x === btn); });
          $$('[data-variant]', dbody).forEach(function (p) { p.hidden = p.getAttribute('data-variant') !== v; });
        });
      });
    }
    function close() { if (dlg.open) { if (dlg.close) dlg.close(); else dlg.removeAttribute('open'); } history.replaceState(null, '', location.pathname + location.search); }
    grid.addEventListener('click', function (e) { var b = e.target.closest('.ball'); if (b) open(b.getAttribute('data-id')); });
    $('#balldlg .close').addEventListener('click', close);
    dlg.addEventListener('click', function (e) { if (e.target === dlg) close(); });
    dlg.addEventListener('cancel', function () { history.replaceState(null, '', location.pathname + location.search); });
    window.addEventListener('hashchange', function () { var id = location.hash.slice(1); if (id) open(id, false); });
    apply();
    if (location.hash.length > 1) open(location.hash.slice(1), false);
  }

  // ---------------------------------------------------------------- Calibrator simulator
  var sim = $('#sim');
  if (sim && BALLS.length && window.CW_CAL) {
    var CAL = window.CW_CAL, W = window.CW_WINDOWS;
    var sBall = $('#simball'), sRpm = $('#simrpm'), sNum = $('#simrpmn'), sDie = $('#simdie'), sEn = $('#simen'), out = $('#simout'), bar = $('#simbar');
    sBall.innerHTML = BALLS.map(function (b) {
      return b.cal.map(function (c, i) {
        return '<option value="' + b.id + '|' + i + '">' + esc(b.name) + (b.cal.length > 1 ? ' (' + esc(c.variant) + ')' : '') + '</option>';
      }).join('');
    }).join('');
    sBall.value = 'poke_ball|0';
    function classify(rpm, w) {
      var s = Math.abs(rpm);
      if (s < 0.5) return 'stopped'; if (s < w.min) return 'below'; if (s > w.max) return 'over';
      if (w.exactMin <= w.exactMax && s >= w.exactMin && s <= w.exactMax) return 'exact'; return 'in';
    }
    function pct(v) { return (Math.round(v * 1000) / 10) + '%'; }
    function update(src) {
      if (src === 'n') sRpm.value = sNum.value; else sNum.value = sRpm.value;
      var parts = sBall.value.split('|'), b = BALLS.filter(function (x) { return x.id === parts[0]; })[0], c = b.cal[+parts[1]], w = W[c.window];
      var rpm = +sRpm.value, st = classify(rpm, w), ro = $('#simrpmo');
      if (ro) ro.textContent = t('{0} RPM', rpm);
      var levers = (sDie.checked ? 1 : 0) + (sEn.checked ? 1 : 0) + (st === 'exact' ? 1 : 0);
      var n = Math.max(1, Math.min(CAL.levers, c.zeroScrapLevers)), l = Math.min(levers, n);
      var scrap = (c.elite || !c.scrap) ? 0 : (l === n ? 0 : c.scrapChance * (1 - l / n));
      var yieldN = c.dupe ? c.yield[Math.min(levers, CAL.levers)] : 1;
      var heavy = w.min >= CAL.heavyFrom, impact = heavy ? CAL.stressHeavy : CAL.stressLight;
      var label = { stopped: t('Not turning'), below: t('Below the window: waiting'), in: t('In the window'), exact: t('In the exact window (lever 3)'),
        over: c.overspeed === 'destroy' ? t('Too fast: the ball shatters!') : t('Too fast: ball not taken') }[st];
      var running = st === 'in' || st === 'exact';
      out.innerHTML = '<div class="status ' + st + '">' + label + '</div>' +
        '<dl class="kv"><dt>' + t('Window') + '</dt><dd>' + t('{0}: {1}–{2} RPM, exact {3}–{4}', esc(w.name), w.min, w.max, w.exactMin, w.exactMax) + '</dd>' +
        '<dt>' + t('Levers') + '</dt><dd>' + t('{0} of {1}', levers, CAL.levers) + '</dd>' +
        '<dt>' + t('Scrap chance') + '</dt><dd>' + (running ? pct(scrap) + (scrap === 0 && !c.elite ? ' ' + t('(zero from {0} levers)', n) : '') : '—') + (c.elite ? ' ' + t('· elite, never fails') : '') + '</dd>' +
        '<dt>' + t('Yield') + '</dt><dd>' + (running ? '×' + yieldN + (c.dupe ? '' : ' ' + t('(never duplicated)')) : '—') + '</dd>' +
        '<dt>' + t('Time') + '</dt><dd>' + t('{0} s per ball', c.time / 20) + '</dd>' +
        '<dt>' + t('Stress') + '</dt><dd>' + t('{0}: {1} SU per RPM → {2} SU', running ? (heavy ? t('heavy') : t('light')) : t('light (idle)'), running ? impact : CAL.stressLight, Math.round((running ? impact : CAL.stressLight) * rpm)) + '</dd>' +
        (st === 'over' && c.overspeed === 'destroy' ? '<dt>' + t('Result') + '</dt><dd>' + t('{0} after {1} s', esc(c.scrapName || t('scrap')), CAL.destroyTime / 20) + '</dd>' : '') + '</dl>';
      var p = function (v) { return (v / 256 * 100) + '%'; };
      bar.innerHTML = '<div class="w" style="left:' + p(w.min) + ';width:calc(' + p(w.max - w.min) + ')"></div>' +
        '<div class="x" style="left:' + p(w.exactMin) + ';width:calc(' + p(Math.max(1, w.exactMax - w.exactMin)) + ')"></div>' +
        '<div class="needle" style="left:calc(' + p(rpm) + ' - 1px)"></div>' +
        [0, 32, 64, 128, 192, 256].map(function (v) { return '<span class="tick" style="left:' + p(v) + '">' + v + '</span>'; }).join('');
    }
    [sBall, sDie, sEn].forEach(function (e) { e.addEventListener('change', function () { update(); }); });
    sRpm.addEventListener('input', function () { update(); });
    sNum.addEventListener('input', function () { update('n'); });
    update();
  }

  // ---------- clips: play only on the screen; a click, Space or Enter pauses. Reduced motion keeps the normal controls.
  if ('IntersectionObserver' in window && !matchMedia('(prefers-reduced-motion: reduce)').matches) {
    var seen = new IntersectionObserver(function (list) {
      list.forEach(function (e) {
        var v = e.target; v.onScreen = e.isIntersecting;
        if (!e.isIntersecting) v.pause();
        else if (!v.stopped) start(v);
      });
    }, { threshold: 0.25 });
    // autoplay refused by the browser: give the controls back
    var start = function (v) { var p = v.play(); if (p) p.catch(function (x) { if (x.name === 'NotAllowedError') v.controls = true; }); };
    var toggle = function (v) { if (v.controls) return; v.stopped = !v.paused; if (v.stopped) v.pause(); else start(v); };
    document.querySelectorAll('video.clip').forEach(function (v) {
      v.controls = false; v.muted = true; v.tabIndex = 0; v.title = t('Click to pause or play');
      v.addEventListener('click', function () { toggle(v); });
      v.addEventListener('keydown', function (e) { if (e.key === ' ' || e.key === 'Enter') { e.preventDefault(); toggle(v); } });
      seen.observe(v);
    });
  }
})();
