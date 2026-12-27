/* Wiki V2 draft: style and reading size (remembered in the browser), "on this page", back to top. */
(function () {
  'use strict';
  var ru = document.documentElement.lang === 'ru', root = document.documentElement;
  var get = function (k) { try { return localStorage.getItem(k); } catch (e) { return null; } }, put = function (k, v) { try { localStorage.setItem(k, v); } catch (e) { /* private mode */ } };
  // a new colour opens as a circle from the pressed button; without support or with reduced motion it changes at once
  function spread(b, on, change) {
    if (!on || !document.startViewTransition || matchMedia('(prefers-reduced-motion: reduce)').matches) return change();
    var r = b.getBoundingClientRect(), x = r.left + r.width / 2, y = r.top + r.height / 2, far = Math.hypot(Math.max(x, innerWidth - x), Math.max(y, innerHeight - y));
    var v = document.startViewTransition(change); v.finished.catch(function () {});
    v.ready.then(function () { root.animate({ clipPath: ['circle(0 at ' + x + 'px ' + y + 'px)', 'circle(' + far + 'px at ' + x + 'px ' + y + 'px)'] }, { duration: 450, easing: 'ease-out', pseudoElement: '::view-transition-new(root)' }); }).catch(function () {});
  }
  function row(cls, key, attr, list, label) {
    var d = document.createElement('div'); d.className = 'row ' + cls; d.setAttribute('role', 'group'); d.setAttribute('aria-label', label);
    list.forEach(function (o) {
      var b = document.createElement('button'); b.type = 'button'; b.textContent = o[1]; if (o[3]) { var im = document.createElement('img'); im.src = o[3]; im.alt = ''; b.textContent = ''; b.title = o[1]; b.setAttribute('aria-label', o[1]); b.appendChild(im); } if (o[2]) b.setAttribute('aria-label', o[2]);
      b.setAttribute('aria-pressed', root.getAttribute(attr) === o[0]);
      b.addEventListener('click', function () {
        put(key, o[0]); Array.prototype.forEach.call(d.querySelectorAll('button'), function (x) { x.setAttribute('aria-pressed', x === b); });
        spread(b, attr === 'data-style' || attr === 'data-color', function () { root.setAttribute(attr, o[0]); });
      });
      d.appendChild(b);
    });
    return d;
  }
  var side = document.querySelector('.side'), foot = side && side.querySelector('.foot');
  if (side) {
    var set = document.createElement('div'); set.className = 'v2set'; var pop = document.createElement('div'); pop.className = 'v2pop'; pop.id = 'v2pop'; pop.hidden = true;
    pop.appendChild(row('st', 'cw-theme', 'data-style', ru ? [['workshop', '☾ Ночь'], ['paper', '☀ День']] : [['workshop', '☾ Night'], ['paper', '☀ Day']], ru ? 'Тема' : 'Theme'));
    var tex = (ru ? '../' : '') + 'assets/tex/', ball = function (id, r, e) { return [id, ru ? r : e, '', tex + 'cobblemon/' + id + '_ball.png']; };
    var colors = [['brass', ru ? 'Латунь' : 'Brass', '', tex + 'create/brass_ingot.png'], ball('poke', 'Покебол', 'Poké Ball'), ball('great', 'Грейтбол', 'Great Ball'), ball('ultra', 'Ультрабол', 'Ultra Ball'), ball('master', 'Мастербол', 'Master Ball'), ball('love', 'Лавбол', 'Love Ball'), ball('verdant', 'Вердантбол', 'Verdant Ball'), ball('quick', 'Квикбол', 'Quick Ball')];
    var cl = row('cl', 'cw-color', 'data-color', colors, ru ? 'Цвет вики' : 'Wiki colour'), cn = document.createElement('b'); cl.insertBefore(cn, cl.firstChild); pop.appendChild(cl);
    var name = function () { cn.textContent = (ru ? 'Цвет: ' : 'Colour: ') + colors.filter(function (c) { return c[0] === root.getAttribute('data-color'); })[0][1]; }; name();
    new MutationObserver(name).observe(root, { attributes: true, attributeFilter: ['data-color'] });
    pop.appendChild(row('sz', 'cw-size', 'data-size', ru ? [['s', 'A', 'Мелкий текст'], ['m', 'A', 'Обычный текст'], ['l', 'A', 'Крупный текст']] : [['s', 'A', 'Small text'], ['m', 'A', 'Normal text'], ['l', 'A', 'Large text']], ru ? 'Размер текста' : 'Text size'));
    pop.appendChild(row('wd', 'cw-width', 'data-width', ru ? [['n', 'Обычная'], ['w', 'Во весь экран']] : [['n', 'Normal'], ['w', 'Full width']], ru ? 'Ширина страницы' : 'Page width'));
    // two lines stay in the menu: Create: New Age for the whole wiki, and the button that opens the looks
    var na = row('na', 'cw-na', 'data-na', ru ? [['all', 'Не важно', 'Показывать оба варианта рецептов'], ['1', 'Есть', 'Играю с New Age'], ['0', 'Нет', 'Играю без New Age']] : [['all', 'Both', 'Show both kinds of recipes'], ['1', 'Yes', 'I play with New Age'], ['0', 'No', 'I play without New Age']], ru ? 'Мод Create: New Age' : 'The mod Create: New Age'), nl = document.createElement('b'); nl.textContent = ru ? 'Create: New Age в сборке' : 'Create: New Age installed?'; na.insertBefore(nl, na.firstChild);
    var vb = document.createElement('button'); vb.type = 'button'; vb.className = 'v2vb'; vb.setAttribute('aria-expanded', 'false'); vb.setAttribute('aria-controls', 'v2pop'); vb.textContent = ru ? 'Вид: тема, цвет, размер' : 'Look: theme, colour, size';
    var openPop = function (on) { pop.hidden = !on; vb.setAttribute('aria-expanded', on); };
    vb.addEventListener('click', function () { openPop(pop.hidden); });
    document.addEventListener('click', function (e) { if (!pop.hidden && !set.contains(e.target)) openPop(false); });
    document.addEventListener('keydown', function (e) { if (e.key === 'Escape' && !pop.hidden) { openPop(false); vb.focus(); } });
    set.appendChild(pop); set.appendChild(na); set.appendChild(vb); side.insertBefore(set, foot);
  }
  var heads = Array.prototype.slice.call(document.querySelectorAll('.content h2.sec[id]')), main = document.querySelector('.main');
  if (heads.length > 2 && main) {
    var nav = document.createElement('nav'); nav.className = 'v2toc'; nav.setAttribute('aria-label', ru ? 'На этой странице' : 'On this page');
    var t = document.createElement('b'); t.textContent = ru ? 'На этой странице' : 'On this page'; nav.appendChild(t);
    var links = heads.map(function (h) { var a = document.createElement('a'); a.href = '#' + h.id; a.textContent = h.getAttribute('data-title') || h.textContent; nav.appendChild(a); return a; });
    main.appendChild(nav); document.body.classList.add('has-toc');
  }
  var top = document.createElement('button'); top.type = 'button'; top.className = 'v2top'; top.textContent = '↑'; top.setAttribute('aria-label', ru ? 'Наверх' : 'Back to top');
  top.addEventListener('click', function () { window.scrollTo(0, 0); }); document.body.appendChild(top);
  function mark() {
    top.classList.toggle('show', window.scrollY > 900);
    if (!links) return; var on = 0; heads.forEach(function (h, i) { if (!h.hidden && h.getBoundingClientRect().top < 120) on = i; }); links.forEach(function (a, i) { a.classList.toggle('on', i === on); });
  }
  window.addEventListener('scroll', mark, { passive: true }); mark();

  // follow the system until the reader picks a theme
  var light = matchMedia('(prefers-color-scheme: light)');
  if (light.addEventListener) light.addEventListener('change', function () { if (!get('cw-theme')) { var b = document.querySelectorAll('.v2set .st button'); root.setAttribute('data-style', light.matches ? 'paper' : 'workshop'); b[0].setAttribute('aria-pressed', !light.matches); b[1].setAttribute('aria-pressed', light.matches); } });

  var T = ru ? { make: 'Как сделать', use: 'Где нужен', back: '← Назад', close: 'Закрыть', open: 'Открыть на странице', hint: 'Нажмите: рецепты', none: 'На вики нет рецепта: предмет добывают или делают в другом моде.', nouse: 'В рецептах вики не используется.', more: 'Показать ещё', of: 'из', done: 'Пройдено шагов', reset: 'Сбросить', step: 'Шаг пройден', find: 'Найти настройку: брак, чан, рецепт…', shown: 'Настроек найдено', nothing: 'Ничего не нашлось', copied: 'Скопировано', copy: 'Нажмите, чтобы скопировать', want: 'Сколько шаров нужно?', need: 'Понадобится в среднем', time: 'Время одного Калибратора', enamel: 'Варёная эмаль', mb: 'мВ', runs: 'Калибровок', stop: 'Поставьте скорость внутри окна, и здесь появится расчёт.', h: 'ч', m: 'мин', s: 'с', cap: 'Считает по настройкам мода по умолчанию. Из-за брака может понадобиться чуть больше.' }
    : { make: 'How to make', use: 'Used in', back: '← Back', close: 'Close', open: 'Open on its page', hint: 'Click: recipes', none: 'No recipe in this wiki: the item is gathered or comes from another mod.', nouse: 'No recipe in this wiki uses it.', more: 'Show more', of: 'of', done: 'Steps done', reset: 'Reset', step: 'Step done', find: 'Find a setting: scrap, vat, recipe…', shown: 'Settings found', nothing: 'Nothing found', copied: 'Copied', copy: 'Click to copy', want: 'How many balls do you need?', need: 'You need on average', time: 'Time of one Calibrator', enamel: 'Boiled Enamel', mb: 'mB', runs: 'Calibrations', stop: 'Set a speed inside the window to see the numbers.', h: 'h', m: 'min', s: 's', cap: 'Uses the default settings of the mod. Scrap can make it a little more.' };
  function el(tag, cls, txt) { var e = document.createElement(tag); if (cls) e.className = cls; if (txt != null) e.textContent = txt; return e; }
  var has = function (o, k) { return Object.prototype.hasOwnProperty.call(o, k); };

  // ---------- item window: every slot with a recipe opens "how to make" and "used in"
  var PON = window.CW_PONDER || [];
  function scenesOf(n) { var m = DB && /tex\/(.+)\.png$/.exec(DB.i[n] || ''); return m ? PON.filter(function (x) { return x.of.indexOf(m[1]) >= 0; }) : []; }
  var DB = window.CW_ITEMS, dlg, hist = [], tab, tip = el('div', 'v2tip'); tip.setAttribute('aria-hidden', 'true'); document.body.appendChild(tip);
  // recipes that exist twice, with and without New Age: the choice in the menu hides the other one; a recipe without a pair always stays
  function kind(txt) { return /(без|without) New Age/.test(txt) ? 'no' : /(с|with) New Age/.test(txt) ? 'na' : ''; }
  var kinds = {}, pairs = {};
  function kindOf(id) { if (!has(kinds, id)) { var m = /class="arrow[^"]*">[^]*?<\/div>/.exec(DB.r[id][0]); kinds[id] = kind(m ? m[0] : ''); } return kinds[id]; }
  function paired(n) { if (!has(pairs, n)) { var k = (has(DB.m, n) ? DB.m[n] : []).map(kindOf); pairs[n] = k.indexOf('na') >= 0 && k.indexOf('no') >= 0; } return pairs[n]; }
  var gives; function allPaired(id) { if (!gives) { gives = {}; for (var n in DB.m) DB.m[n].forEach(function (x) { (gives[x] = gives[x] || []).push(n); }); } return (gives[id] || []).every(paired); }
  function fits(id, n) { var c = root.getAttribute('data-na'), k = kindOf(id); return !k || c === 'all' || (c === '1') === (k === 'na') || !(n ? paired(n) : allPaired(id)); }
  function mine(ids, n) { return ids.filter(function (id) { return fits(id, n); }); }
  function known(n) { return DB && (has(DB.m, n) || has(DB.u, n)); }
  function wire(box) {
    if (DB) Array.prototype.forEach.call(box.querySelectorAll('.recipe'), function (r) { if (r.closest('#balldlg')) return; /* it has its own switch */ var a = r.querySelector('.arrow'), k = kind(a ? a.textContent : ''), o = k ? Array.prototype.slice.call(r.querySelectorAll('.outs .slot')) : []; if (o.length && o.every(function (z) { return paired(z.getAttribute('data-item') || z.getAttribute('title')); })) r.classList.add('v2k-' + k); });
    Array.prototype.forEach.call(box.querySelectorAll('.slot[title]'), function (s) {
      var n = s.getAttribute('title'); s.setAttribute('data-item', n); s.removeAttribute('title');
      if (!known(n) || s.closest('a, button')) { if (!s.closest('a, button')) s.setAttribute('aria-label', n); return; }
      s.classList.add('v2go'); s.tabIndex = 0; s.setAttribute('role', 'button'); s.setAttribute('aria-label', n + '. ' + T.hint);
      var nm = s.parentNode.classList.contains('item') && s.parentNode.querySelector('.nm'); if (nm && !nm.querySelector('a')) nm.classList.add('v2go');
    });
  }
  function icon(n) { var s = el('span', 'slot lg'), v = DB.i[n]; if (!v) { s.appendChild(el('span', 'abbr', n.split(/\s+/).map(function (w) { return w[0]; }).join('').slice(0, 3))); return s; } if (/\.png$/.test(v)) { var g = el('img', 'px'); g.src = v; g.alt = ''; s.appendChild(g); } else { s.className += ' fluid'; var c = el('i'); c.style.setProperty('--c', v); s.appendChild(c); } return s; }
  function list(box, ids, from) {
    ids.slice(from, from + 12).forEach(function (id) {
      var r = DB.r[id], w = el('div', 'v2rec'); w.innerHTML = r[0]; if (r[2]) { var a = el('a', 'src', T.open + ': ' + r[1]); a.href = r[2]; a.addEventListener('click', function () { dlg.close(); }); w.appendChild(a); } wire(w); w.firstChild.classList.remove('v2k-na', 'v2k-no'); box.appendChild(w);
    });
    if (ids.length > from + 12) { var b = el('button', 'btn ghost', T.more + ' (' + (from + 12) + ' ' + T.of + ' ' + ids.length + ')'); b.type = 'button'; b.addEventListener('click', function () { b.remove(); list(box, ids, from + 12); }); box.appendChild(b); }
  }
  function show(n, which) {
    var m = mine(has(DB.m, n) ? DB.m[n] : [], n), u = mine(has(DB.u, n) ? DB.u[n] : []); tab = which || (m.length ? 'make' : 'use');
    if (!dlg) {
      dlg = el('dialog', 'v2item'); document.body.appendChild(dlg);
      dlg.addEventListener('click', function (e) { if (e.target === dlg) dlg.close(); }); dlg.addEventListener('close', function () { hist = []; tip.classList.remove('on'); });
    }
    dlg.innerHTML = ''; dlg.setAttribute('aria-label', n);
    var top = el('div', 'top'), ttl = el('h2', '', n), x = el('button', 'x', '×'); x.type = 'button'; x.setAttribute('aria-label', T.close); x.addEventListener('click', function () { dlg.close(); });
    top.appendChild(icon(n)); top.appendChild(ttl);
    if (hist.length > 1) { var bk = el('button', 'btn ghost bk', T.back); bk.type = 'button'; bk.addEventListener('click', function () { hist.pop(); var p = hist[hist.length - 1]; show(p[0], p[1]); }); top.appendChild(bk); }
    if (navigator.clipboard) { var ln = el('button', 'btn ghost bk', ru ? 'Ссылка' : 'Link'); ln.type = 'button'; ln.title = ru ? 'Скопировать ссылку на этот предмет' : 'Copy a link to this item'; ln.addEventListener('click', function () { navigator.clipboard.writeText(itemUrl(n)).then(function () { ln.textContent = T.copied; setTimeout(function () { ln.textContent = ru ? 'Ссылка' : 'Link'; }, 1200); }); }); top.appendChild(ln); }
    scenesOf(n).slice(0, 1).forEach(function (sc) { var pb = el('button', 'btn ghost bk', '▶ Ponder'); pb.type = 'button'; pb.title = sc.title; pb.addEventListener('click', function () { dlg.close(); ponder(sc.id); }); top.insertBefore(pb, top.children[2] || null); });
    top.appendChild(x); dlg.appendChild(top);
    var seg = el('div', 'seg'), body = el('div', 'body');
    var tabs = [['make', T.make, m], ['use', T.use, u]]; if (m.length) tabs.push(['chain', ru ? 'Вся цепочка' : 'Whole chain', null]);
    tabs.forEach(function (o) { var b = el('button', tab === o[0] ? 'on' : '', o[1] + (o[2] ? ' · ' + o[2].length : '')); b.type = 'button'; b.setAttribute('aria-pressed', tab === o[0]); b.addEventListener('click', function () { hist[hist.length - 1][1] = o[0]; show(n, o[0]); }); seg.appendChild(b); });
    dlg.appendChild(seg); var ids = tab === 'make' ? m : u; if (tab === 'chain') chainTab(body, n); else if (ids.length) list(body, ids, 0); else body.appendChild(el('p', 'muted', tab === 'make' ? T.none : T.nouse)); dlg.appendChild(body);
    if (!dlg.open) dlg.showModal(); body.scrollTop = 0; dlg.appendChild(tip); tip.classList.remove('on');
  }
  function target(e) { var g = e.target.closest && e.target.closest('.v2go'); if (!g) return null; return g.classList.contains('slot') ? g : g.parentNode.querySelector('.slot'); }
  function openItem(s) { var n = s.getAttribute('data-item'); if (dlg && dlg.open && hist.length && hist[hist.length - 1][0] === n) return; if (!dlg || !dlg.open) hist = []; hist.push([n, null]); show(n); hist[hist.length - 1][1] = tab; }
  if (DB) {
    wire(document);
    // the ball window of wiki.js fills itself later
    var bd = document.querySelector('#balldlg .body'); var ballWin = function () { var bh = bd.querySelector('.dhead'); if (bh && !bd.querySelector('.v2go2')) { var im = bh.querySelector('img'), m = im && /([a-z_]+)\.png$/.exec(im.src); if (m) { var a = el('a', 'btn ghost v2go2', ru ? 'Посчитать партию →' : 'Plan a batch →'); a.href = 'calibrator.html?ball=' + m[1]; bh.parentNode.insertBefore(a, bh.nextSibling); } } if (bh && !bh.v2na) { bh.v2na = 1; var ch = root.getAttribute('data-na'); if (ch !== 'all') Array.prototype.forEach.call(bd.querySelectorAll('.vswitch button'), function (b) { if (kind(b.textContent.toLowerCase().replace('new age', 'New Age')) === (ch === '1' ? 'na' : 'no')) b.click(); }); } wire(bd); }; if (bd) { ballWin(); new MutationObserver(ballWin).observe(bd, { childList: true, subtree: true }); }
    document.addEventListener('click', function (e) { var s = target(e); if (s && s.classList.contains('v2go')) { e.preventDefault(); openItem(s); } });
    document.addEventListener('keydown', function (e) { if ((e.key === 'Enter' || e.key === ' ') && document.activeElement.classList.contains('v2go')) { e.preventDefault(); openItem(document.activeElement); } });
  }
  // the little window over a slot: picture, name, mod, how it is made; it pops out of the slot under the pointer or the keyboard focus
  var MODS = { mc: 'Minecraft', create: 'Create', cobblemon: 'Cobblemon', fm: 'Create: Cobbleworks', newage: 'Create: New Age', msd: 'Cobblemon: Mega Showdown', zamega: 'ZA Mega', raiddens: 'Cobblemon Raid Dens', caps: "Brendon's Bottle Caps" }, over = null;
  function tipFill(s, n) {
    tip.innerHTML = ''; var row = el('div', 'hd'), tx = el('div'), v = DB && has(DB.i, n) ? DB.i[n] : '', any = s.classList.contains('tag'), mod = /tex\/([^\/]+)\//.exec(v);
    row.appendChild(icon(n)); tx.appendChild(el('b', '', n));
    if (s.classList.contains('fluid')) tx.appendChild(el('em', '', ru ? 'Жидкость' : 'Fluid')); else if (mod && MODS[mod[1]] && !/^(люб|any )/i.test(n)) tx.appendChild(el('em', '', MODS[mod[1]]));
    row.appendChild(tx); tip.appendChild(row);
    if (any) tip.appendChild(el('span', '', ru ? 'Подойдёт любой из группы' : 'Any item of the group fits'));
    var m = DB && has(DB.m, n) ? DB.m[n] : [], u = DB && has(DB.u, n) ? DB.u[n] : [], how = [], d = el('div');
    m.forEach(function (id) { var a = /class="arrow">([^<]*)/.exec(DB.r[id][0]); if (!a) return; d.innerHTML = a[1]; var x = d.textContent.trim(); if (how.indexOf(x) < 0) how.push(x); });
    if (how.length) tip.appendChild(el('span', '', (ru ? 'Способ: ' : 'Made with: ') + how.slice(0, 2).join(', ') + (how.length > 2 ? (ru ? ' и ещё ' : ' and ') + (how.length - 2) + (ru ? '' : ' more') : '')));
    if (u.length) tip.appendChild(el('span', '', (ru ? 'Используется в рецептах: ' : 'Recipes that use it: ') + u.length));
    if (s.classList.contains('v2go')) tip.appendChild(el('span', 'go', T.hint));
    if (scenesOf(n).length) tip.appendChild(el('span', 'pon', ru ? 'Клавиша W: сцена Ponder' : 'Press W: Ponder scene'));
  }
  function tipHide() { over = null; tip.classList.remove('on'); }
  function tipShow(s) {
    if (s === over) return; over = s; var host = s.closest('dialog') || document.body; if (tip.parentNode !== host) host.appendChild(tip);
    tip.classList.remove('on'); tipFill(s, s.getAttribute('data-item')); tip.classList.add('on');
    var r = s.getBoundingClientRect(), w = tip.offsetWidth, h = tip.offsetHeight, below = r.top < h + 16, mid = r.left + r.width / 2, x = Math.max(8, Math.min(mid - w / 2, document.documentElement.clientWidth - w - 8));
    tip.style.left = x + 'px'; tip.style.top = (below ? r.bottom + 11 : r.top - h - 11) + 'px'; tip.classList.toggle('below', below); tip.style.setProperty('--ax', Math.max(12, Math.min(w - 12, mid - x)) + 'px');
  }
  if (matchMedia('(hover: hover)').matches) document.addEventListener('mouseover', function (e) { var s = e.target.closest && e.target.closest('.slot[data-item]'); if (s) tipShow(s); else if (over) tipHide(); });
  document.addEventListener('focusin', function (e) { if (e.target.matches('.slot[data-item]') && e.target.matches(':focus-visible')) tipShow(e.target); else if (over) tipHide(); });
  document.addEventListener('scroll', function () { if (over) tipHide(); }, { passive: true, capture: true });
  document.addEventListener('keydown', function (e) { if (e.key === 'Escape' && over) tipHide(); });

  // ---------- the first ball, step by step: ticks are remembered
  var path = document.querySelector('ol.path');
  if (path) {
    var steps = Array.prototype.slice.call(path.children), done = {}; try { done = JSON.parse(get('cw-steps') || '{}') || {}; } catch (e) { done = {}; }
    var bar = el('div', 'v2prog'), lab = el('b'), track = el('span', 'track'), fill = el('i'), rs = el('button', '', T.reset); rs.type = 'button'; track.appendChild(fill); bar.appendChild(lab); bar.appendChild(track); bar.appendChild(rs); lab.setAttribute('aria-live', 'polite');
    path.parentNode.insertBefore(bar, path);
    var paint = function () { var c = 0; steps.forEach(function (li, i) { var on = !!done[i]; if (on) c++; li.classList.toggle('done', on); li.querySelector('.v2tick input').checked = on; }); lab.textContent = T.done + ': ' + c + ' ' + T.of + ' ' + steps.length; fill.style.width = c / steps.length * 100 + '%'; rs.hidden = !c; };
    steps.forEach(function (li, i) { var l = el('label', 'v2tick'), c = el('input'); c.type = 'checkbox'; l.appendChild(c); l.appendChild(document.createTextNode(T.step)); li.firstElementChild.appendChild(l); c.addEventListener('change', function () { if (c.checked) done[i] = 1; else delete done[i]; put('cw-steps', JSON.stringify(done)); paint(); }); });
    rs.addEventListener('click', function () { done = {}; put('cw-steps', '{}'); paint(); }); paint();
  }

  // ---------- settings: filter as you type, click a key to copy it
  var cfg = Array.prototype.slice.call(document.querySelectorAll('table.cfg td.key'));
  if (cfg.length > 20) {
    var first = cfg[0].closest('.tbl'), sec = first; while (sec.previousElementSibling && sec.tagName !== 'H2') sec = sec.previousElementSibling;
    var fb = el('div', 'v2find'), fi = el('input'), fc = el('span'); fi.type = 'search'; fi.placeholder = T.find; fi.setAttribute('aria-label', T.find); fc.setAttribute('aria-live', 'polite'); fb.appendChild(fi); fb.appendChild(fc); sec.parentNode.insertBefore(fb, sec);
    var after = []; for (var e = sec; e; e = e.nextElementSibling) if (!e.matches('.pagenav, footer')) after.push(e);
    var rows = cfg.map(function (k) { var r = k.parentNode; return [r, r.textContent.toLowerCase().replace(/ё/g, 'е')]; });
    fi.addEventListener('input', function () {
      var q = fi.value.toLowerCase().replace(/ё/g, 'е').split(/\s+/).filter(Boolean), n = 0;
      rows.forEach(function (r) { var ok = q.every(function (w) { return r[1].indexOf(w) >= 0; }); r[0].hidden = !ok; if (ok) n++; });
      var keep = false, sub = false; // from the end: a heading stays when a table under it does
      for (var i = after.length - 1; i >= 0; i--) { var x = after[i], t = x.classList.contains('tbl') && x.querySelector('table.cfg'); if (!q.length) { x.hidden = false; continue; }
        if (t) { x.hidden = !x.querySelector('td.key') || !Array.prototype.some.call(x.querySelectorAll('tbody tr'), function (r) { return !r.hidden; }); if (!x.hidden) keep = sub = true; }
        else if (x.tagName === 'H3') { x.hidden = !sub; sub = false; } else if (x.tagName === 'H2') { x.hidden = !keep; keep = sub = false; } else x.hidden = true; }
      Array.prototype.forEach.call(document.querySelectorAll('.v2toc a'), function (a) { var h = document.getElementById(decodeURIComponent(a.hash.slice(1))); a.hidden = !!(h && h.hidden); });
      mark();
      fc.textContent = !q.length ? '' : n ? T.shown + ': ' + n : T.nothing;
    });
    cfg.forEach(function (k) { var c = k.querySelector('small') || k.querySelector('code'), b = k.querySelector('code'); if (!navigator.clipboard) return; b.title = T.copy; b.classList.add('v2copy'); b.tabIndex = 0; b.setAttribute('role', 'button');
      var go = function () { navigator.clipboard.writeText(c.textContent).then(function () { var o = b.textContent; if (o === T.copied) return; b.textContent = T.copied; setTimeout(function () { b.textContent = o; }, 900); }); };
      b.addEventListener('click', go); b.addEventListener('keydown', function (e) { if (e.key === 'Enter') go(); }); });
  }

  // ---------- Calibrator: parts for N balls, from the state of the simulator
  var sim = document.querySelector('#simout'), BALLS = window.CW_BALLS, CAL = window.CW_CAL;
  if (sim && BALLS && CAL) {
    var cb = el('div', 'v2calc'), cl = el('label', '', T.want + ' '), ci = el('input'), co = el('div'); ci.type = 'number'; ci.min = 1; ci.max = 99999; ci.value = 64; cl.appendChild(ci); cb.appendChild(cl); cb.appendChild(co); sim.closest('.in').appendChild(cb);
    var cpicks = {}, copen = false, wantBall = new URLSearchParams(location.search).get('ball'), sb = document.querySelector('#simball');
    var calc = function () {
      var v = document.querySelector('#simball').value.split('|'), b = BALLS.filter(function (x) { return x.id === v[0]; })[0], c = b.cal[+v[1]], st = sim.querySelector('.status'); co.innerHTML = '';
      var ex = st.classList.contains('exact'); if (!ex && !st.classList.contains('in')) { co.appendChild(el('p', 'muted', T.stop)); return; }
      var en = document.querySelector('#simen').checked, lv = (document.querySelector('#simdie').checked ? 1 : 0) + (en ? 1 : 0) + (ex ? 1 : 0);
      var z = Math.max(1, Math.min(CAL.levers, c.zeroScrapLevers)), l = Math.min(lv, z), scrap = c.elite || !c.scrap || l === z ? 0 : c.scrapChance * (1 - l / z), per = (c.dupe ? c.yield[Math.min(lv, CAL.levers)] : 1) * (1 - scrap);
      var want = Math.max(1, Math.min(99999, Math.floor(+ci.value) || 1)), runs = Math.ceil(want / per - 1e-9), sec = Math.round(runs * c.time / 20);
      var d = el('div'); d.innerHTML = b.html; var vs = d.querySelectorAll('[data-variant]'), pick = vs.length > 1 ? vs[+v[1]] : vs[0] || d, rec = pick.querySelector('.recipe');
      var line = el('p'), time = sec >= 3600 ? Math.floor(sec / 3600) + ' ' + T.h + ' ' + Math.round(sec % 3600 / 60) + ' ' + T.m : sec >= 60 ? Math.floor(sec / 60) + ' ' + T.m + ' ' + sec % 60 + ' ' + T.s : sec + ' ' + T.s;
      line.innerHTML = T.runs + ': <b>' + runs + '</b> · ' + T.time + ': <b>' + time + '</b>' + (en ? ' · ' + T.enamel + ': <b>' + runs * 10 + ' ' + T.mb + '</b>' : ''); co.appendChild(line);
      if (rec) {
        // what goes in at the start, and what the steps of a sequenced assembly add (times its loops); equal parts in one line
        var loops = +(/×(\d+)/.exec((rec.querySelector('.arrow') || {}).textContent || '') || [0, 1])[1], sum = [], by = {};
        Array.prototype.forEach.call(rec.querySelectorAll('.ins .item, .steps .item'), function (it) {
          var s = it.querySelector('.slot'), sm = it.querySelector('.nm small'), k = s.querySelector('.n'), fluid = s.classList.contains('fluid'), key = s.getAttribute('title') + (fluid ? '|f' : '');
          var q = (fluid ? +(sm ? sm.textContent : '').replace(/\D/g, '') : k ? +k.textContent : 1) * (it.closest('.steps') ? loops : 1);
          if (!by[key]) { var c = it.cloneNode(true); if (c.querySelector('.slot .n')) c.querySelector('.slot .n').remove(); if (c.querySelector('.nm small')) c.querySelector('.nm small').remove(); c.querySelector('.slot').classList.remove('sm'); sum.push(by[key] = { e: c, q: 0, f: fluid, n: s.getAttribute('title'), k: s.getAttribute('title') }); }
          by[key].q += q;
        });
        co.appendChild(el('h4', '', T.need)); var row = el('div', 'parts');
        sum.forEach(function (o) { o.e.querySelector('.nm').appendChild(el('small', '', o.f ? (o.q * runs).toLocaleString(ru ? 'ru' : 'en') + ' ' + T.mb : '×' + o.q * runs)); row.appendChild(o.e); });
        co.appendChild(row); if (DB) wire(row);
      }
      co.appendChild(el('p', 'muted', T.cap));
      if (rec && DB) { var dc = el('details', 'files'), cx = el('div', 'v2chain'); dc.appendChild(el('summary', '', ru ? 'Вся цепочка до сырья' : 'The whole chain down to raw materials')); dc.appendChild(cx); dc.open = copen; var fill = function () { copen = dc.open; if (dc.open && !cx.firstChild) chain(cx, sum.map(function (o) { return { n: o.n, key: o.k, q: o.q * runs, f: o.f }; }), cpicks); }; dc.addEventListener('toggle', fill); co.appendChild(dc); if (copen) setTimeout(fill); }
    };
    new MutationObserver(calc).observe(sim, { childList: true }); ci.addEventListener('input', calc); calc();
    var simNA = function () { // only the lines of the chosen kind stay in the list of the simulator
      var c = root.getAttribute('data-na'), cur = sb.value; Array.prototype.forEach.call(sb.options, function (o) { var k = kind(o.textContent); o.hidden = o.disabled = c !== 'all' && !!k && (c === '1') !== (k === 'na'); });
      if (sb.selectedOptions[0] && sb.selectedOptions[0].disabled) { var id = cur.split('|')[0] + '|', nx = Array.prototype.filter.call(sb.options, function (o) { return !o.disabled && o.value.indexOf(id) === 0; })[0]; if (nx) { sb.value = nx.value; sb.dispatchEvent(new Event('change')); } }
    }; simNA(); new MutationObserver(function () { cpicks = {}; simNA(); calc(); }).observe(root, { attributes: true, attributeFilter: ['data-na'] });
    if (wantBall && sb.querySelector('option[value^="' + wantBall + '|"]')) { sb.value = sb.querySelector('option[value^="' + wantBall + '|"]').value; simNA(); var wb = BALLS.filter(function (x) { return x.id === wantBall; })[0], rp = document.querySelector('#simrpm'); rp.value = wb.cal[+sb.value.split('|')[1]].max; rp.dispatchEvent(new Event('input')); document.querySelector('#sim').scrollIntoView(); }
  }

  // ---------- links to an item: ?item=<texture id>, the same in both languages; a fluid goes by its name
  function itemKey(n) { var m = /tex\/(.+)\.png$/.exec(DB.i[n] || ''); if (!m) return n; for (var k in DB.i) if (k !== n && DB.i[k] === DB.i[n] && known(k)) return n; return m[1]; }
  function itemUrl(n) { return location.origin + location.pathname.replace(/[^\/]*$/, 'production.html') + '?item=' + encodeURIComponent(itemKey(n)).replace(/%2F/g, '/'); }
  var asked = new URLSearchParams(location.search).get('item');
  if (asked && DB) { var hit = known(asked) ? asked : Object.keys(DB.i).filter(function (k) { return known(k) && DB.i[k].slice(-(asked.length + 9)) === '/tex/' + asked + '.png'; })[0]; if (hit) { hist = [[hit, null]]; show(hit); hist[0][1] = tab; } }

  // ---------- the whole chain down to raw materials
  var lower, parsed = {}, SCRAP = /^(Деформированн|Расколот|Deformed|Splintered)/;
  function fluidQ(txt) { return +(txt || '').replace(/\D/g, '') || 0; }
  function named(n) { if (has(DB.m, n)) return n; if (!lower) { lower = {}; Object.keys(DB.m).forEach(function (k) { lower[k.toLowerCase()] = k; }); } return lower[n.toLowerCase()] || n; }
  function recipe(id) {
    if (parsed[id]) return parsed[id];
    var d = el('div'); d.innerHTML = DB.r[id][0]; var ar = d.querySelector('.arrow'), loops = +(/×(\d+)/.exec(ar ? ar.textContent : '') || [0, 1])[1], R = { m: ar ? (ar.firstChild.textContent || '').replace(/\s*×\d+\s*$/, '').trim() : '', i: [], o: [] };
    R.cal = !!ar && ar.classList.contains('v2cal'); var note = ar && ar.querySelector('.vtag'); if (note) { var nt = note.textContent; R.far = /Slice|Dragons|cookingMode/.test(nt); R.v = nt.split(/\s+·\s+|\s+и\s+|\s+and\s+/).filter(function (z) { return !/=|Slice|Dragons/.test(z); }).join(', ').trim() || (/cookingMode/.test(nt) ? (ru ? 'режим готовки Create' : 'Create cooking mode') : ''); }
    var add = function (list, s, k) {
      if (!s.getAttribute('title')) return; // an empty cell of the crafting grid
      var it = s.closest('.item'), sm = it && it.querySelector('.nm small'), sx = sm ? sm.textContent : '', nn = s.querySelector('.n'), n = s.getAttribute('title'), f = s.classList.contains('fluid'), ch = /(\d+(?:[.,]\d+)?)\s*%/.exec(sx), wet = !f && sx.indexOf(' + ') > 0 ? sx.trim().split(' + ').map(named) : null;
      var q = (f ? fluidQ(sx) : nn ? +nn.textContent : 1) * k * (ch ? +ch[1].replace(',', '.') / 100 : 1), key = n + (wet ? '|' + sx : ''), old = list.filter(function (x) { return x.key === key; })[0];
      if (old) old.q += q; else list.push({ key: key, n: n, q: q, f: f, wet: wet });
    };
    Array.prototype.forEach.call(d.querySelectorAll('.ins .slot'), function (s) { add(R.i, s, 1); }); Array.prototype.forEach.call(d.querySelectorAll('.steps .slot'), function (s) { add(R.i, s, loops); }); Array.prototype.forEach.call(d.querySelectorAll('.outs .slot'), function (s) { add(R.o, s, 1); });
    return parsed[id] = R;
  }
  function ways(n) { // the usual way first: made on purpose, not out of scrap
    if (!has(DB.m, n)) return []; var c = function (id) { var R = recipe(id); return (R.o[0] && R.o[0].n === n ? 0 : 2) + (R.i.some(function (x) { return SCRAP.test(x.n); }) ? 4 : 0) + (R.far ? 8 : 0) - (R.cal ? 16 : 0); };
    return mine(DB.m[n], n).sort(function (a, b) { return c(a) - c(b) || a - b; });
  }
  function raw(n) { var v = DB.i[n] || ''; return !has(DB.m, n) || (/\/tex\//.test(v) && !/\/tex\/(fm|block)\//.test(v)); }
  var num = function (q, f) { q = Math.ceil(q - 1e-6); return f ? q.toLocaleString(ru ? 'ru' : 'en') + ' ' + T.mb : '×' + q.toLocaleString(ru ? 'ru' : 'en'); };
  function chain(box, roots, picks) {
    var total = {}, order = [];
    var spend = function (x, q) { if (!total[x.n]) { total[x.n] = { n: x.n, f: x.f, q: 0 }; order.push(total[x.n]); } total[x.n].q += q; };
    var node = function (x, path, depth) {
      var li = el('li'), root = !depth, wet = x.wet && DB && DB.i[x.wet[0]] !== undefined, w = wet || (raw(x.n) && !root) || path.indexOf(x.key || x.n) >= 0 ? [] : ways(x.n), hd = el('span', 'row'), pic = icon(x.n);
      pic.classList.remove('lg'); pic.title = x.n; hd.appendChild(pic); hd.appendChild(el('b', '', x.n)); hd.appendChild(el('em', '', num(x.q, x.f)));
      if (!w.length && !wet) { spend(x, x.q); hd.appendChild(el('i', 'raw', ru ? 'сырьё' : 'raw')); li.appendChild(hd); return li; }
      var kids, sub = path.concat(x.key || x.n);
      if (wet) { hd.appendChild(el('i', '', ru ? 'Дозатор' : 'Spout')); kids = [{ n: x.wet[0], key: x.wet[0], q: x.q }, { n: x.wet[1], key: x.wet[1], q: x.q * 100, f: true }]; }
      else {
        var id = w.indexOf(picks[x.n]) >= 0 ? picks[x.n] : w[0], R = recipe(id), out = R.o.filter(function (o) { return o.n === x.n; })[0], runs = x.q / (out && out.q || 1);
        if (w.length > 1) { var sel = el('select'); sel.setAttribute('aria-label', (ru ? 'Способ: ' : 'Way: ') + x.n); var lab = w.map(function (k) { return recipe(k).m + (recipe(k).v ? ' (' + recipe(k).v + ')' : ''); }); w.forEach(function (k, j) { var same = lab.filter(function (z) { return z === lab[j]; }).length > 1, o = el('option', '', same ? recipe(k).i.slice(0, 2).map(function (y) { return y.n; }).join(' + ') + ' · ' + lab[j] : lab[j]); o.value = k; if (k === id) { o.selected = true; sel.title = o.textContent; } sel.appendChild(o); }); sel.addEventListener('change', function () { picks[x.n] = +sel.value; chain(box, roots, picks); }); hd.appendChild(sel); }
        else hd.appendChild(el('i', '', R.m + (R.v ? ' (' + R.v + ')' : '')));
        kids = R.i.map(function (y) { return { n: y.n, key: y.key, q: y.q * runs, f: y.f, wet: y.wet }; });
      }
      var dt = el('details'), sm = el('summary'); dt.open = depth < 1; sm.appendChild(hd); dt.appendChild(sm); var ul = el('ul'); kids.forEach(function (k) { ul.appendChild(node(k, sub, depth + 1)); }); dt.appendChild(ul); li.appendChild(dt); return li;
    };
    var tree = el('ul', 'v2tree'); roots.forEach(function (r) { tree.appendChild(node(r, [], roots.length > 1 ? 1 : 0)); });
    box.innerHTML = ''; box.appendChild(el('h4', '', ru ? 'Всего сырья' : 'Raw materials in total')); var row = el('div', 'parts');
    order.sort(function (a, b) { return !!a.f - !!b.f || b.q - a.q; }).forEach(function (o) { var it = el('span', 'item'), nm = el('span', 'nm', o.n), pic = icon(o.n); pic.classList.remove('lg'); pic.title = o.n; nm.appendChild(el('small', '', num(o.q, o.f))); it.appendChild(pic); it.appendChild(nm); row.appendChild(it); });
    box.appendChild(row); box.appendChild(el('h4', '', ru ? 'По шагам' : 'Step by step')); box.appendChild(tree);
    box.appendChild(el('p', 'muted', ru ? 'Числа средние и с запасом: побочные продукты не вычтены. Слитки, листы и предметы других модов считаются сырьём.' : 'Average numbers on the safe side: by-products are not subtracted. Ingots, sheets and items of other mods count as raw.')); wire(box);
  }
  function chainTab(body, n) {
    var l = el('label', 'v2qty', (ru ? 'Сколько нужно? ' : 'How many? ')), i = el('input'), b = el('div', 'v2chain'), fluid = !/\.png$/.test(DB.i[n] || ''), picks = {}; i.type = 'number'; i.min = 1; i.max = 999999; i.value = fluid ? 1000 : 64; l.appendChild(i); if (fluid) l.appendChild(document.createTextNode(' ' + T.mb)); body.appendChild(l); body.appendChild(b);
    var go = function () { chain(b, [{ n: n, key: n, q: Math.max(1, Math.min(999999, Math.floor(+i.value) || 1)), f: fluid }], picks); }; i.addEventListener('input', go); go();
  }

  // ---------- search: items and scenes with pictures, above the pages
  var sin = document.querySelector('.search input'), sbox = document.querySelector('.search .results');
  if (sin && sbox && DB) {
    var low = function (x) { return x.toLowerCase().replace(/ё/g, 'е'); }, allFor = null, names = Object.keys(Object.assign({}, DB.i, DB.m, DB.u)).filter(known);
    var extra = function () {
      var q = low(sin.value.trim()).split(/\s+/).filter(Boolean); if (!q.length || sbox.querySelector('.v2hits')) return;
      var ok = function (x) { x = low(x); return q.every(function (w) { return x.indexOf(w) >= 0; }); }, rank = function (x) { return (low(x).indexOf(q[0]) === 0 ? 0 : 100) + x.length; };
      var it = names.filter(ok).sort(function (a, b) { return rank(a) - rank(b); }), rest = it.length, sc = PON.filter(function (x) { return ok(x.title + ' ponder'); }).slice(0, 3); if (!it.length && !sc.length) return;
      var full = sin.value === allFor; if (!full) it = it.slice(0, 6); var none = sbox.querySelector('.none'); if (none) none.remove(); var bx = el('div', 'v2hits');
      it.forEach(function (n) { var b = el('button'); b.type = 'button'; var ic = icon(n); ic.classList.remove('lg'); b.appendChild(ic); b.appendChild(el('span', '', n)); b.addEventListener('click', function () { document.body.classList.remove('nav-open'); hist = [[n, null]]; show(n); hist[0][1] = tab; }); bx.appendChild(b); });
      if (rest > it.length) { var al = el('button', 'all', (ru ? 'Показать все предметы: ' : 'Show all items: ') + rest); al.type = 'button'; al.addEventListener('click', function (e) { e.stopPropagation(); allFor = sin.value; bx.remove(); extra(); sin.focus(); }); bx.appendChild(al); }
      sc.forEach(function (x) { var b = el('button'); b.type = 'button'; b.appendChild(el('i', 'pl', '▶')); b.appendChild(el('span', '', 'Ponder: ' + x.title)); b.addEventListener('click', function () { document.body.classList.remove('nav-open'); ponder(x.id); }); bx.appendChild(b); });
      sbox.insertBefore(bx, sbox.firstChild);
    };
    new MutationObserver(extra).observe(sbox, { childList: true });
    sin.addEventListener('keydown', function (e) { if (e.key === 'Enter' && sbox.classList.contains('open') && !sbox.querySelector('a.sel')) { var b = sbox.querySelector('.v2hits button'); if (b) b.click(); } });
  }

  // ---------- Ponder: the scenes of the game, with the texts laid over by the page
  function ponder(id, byLink) {
    var P = PON.filter(function (x) { return x.id === id; })[0]; if (!P) return;
    var d = document.querySelector('dialog.v2pon'); if (d) { d.close(); d.remove(); } tipHide();
    d = el('dialog', 'v2pon'); d.setAttribute('aria-label', 'Ponder: ' + P.title);
    var up = (ru ? '../' : '') + 'assets/media/ponder/', head = el('div', 'top'), h = el('h2'), x = el('button', 'x', '×'), stage = el('div', 'stage'), v = el('video'), lay = el('div', 'lay'), bar = el('div', 'bar'), steps = el('ol', 'steps2');
    h.appendChild(el('small', '', 'Ponder')); h.appendChild(document.createTextNode(P.title)); x.type = 'button'; x.setAttribute('aria-label', T.close); x.addEventListener('click', function () { d.close(); }); head.appendChild(h);
    if (navigator.clipboard) { var ln = el('button', 'btn ghost bk', ru ? 'Ссылка' : 'Link'); ln.type = 'button'; ln.addEventListener('click', function () { navigator.clipboard.writeText(location.origin + location.pathname.replace(/[^\/]*$/, 'ponder.html') + '#' + id).then(function () { ln.textContent = T.copied; setTimeout(function () { ln.textContent = ru ? 'Ссылка' : 'Link'; }, 1200); }); }); head.appendChild(ln); }
    head.appendChild(x);
    v.src = up + id + '.mp4'; v.poster = up + id + '.webp'; v.muted = true; v.playsInline = true; v.preload = 'auto'; v.setAttribute('aria-hidden', 'true'); stage.appendChild(v); stage.appendChild(lay);
    var btn = function (txt, name, f) { var b = el('button', '', txt); b.type = 'button'; b.title = name; b.setAttribute('aria-label', name); b.addEventListener('click', f); bar.appendChild(b); return b; };
    var seek = function (s) { v.currentTime = Math.max(0, Math.min(P.dur - .05, s)); draw(); }, step = function (k) { var c = v.currentTime, l = [0].concat(P.keys); if (k > 0) { for (var i = 0; i < l.length; i++) if (l[i] > c + .1) return seek(l[i]); seek(P.dur); } else { for (var j = l.length - 1; j >= 0; j--) if (l[j] < c - 1) return seek(l[j]); seek(0); } };
    var toggle = function () { if (v.ended || v.currentTime > P.dur - .1) v.currentTime = 0; if (v.paused) { var pr = v.play(); if (pr) pr.catch(function () {}); } else v.pause(); };
    btn('⏮', ru ? 'Прошлый шаг' : 'Previous step', function () { step(-1); }); var play = btn('▶', ru ? 'Пуск или пауза' : 'Play or pause', toggle); btn('⏭', ru ? 'Следующий шаг' : 'Next step', function () { step(1); });
    var line = el('input'); line.type = 'range'; line.min = 0; line.max = P.dur; line.step = .05; line.value = 0; line.setAttribute('aria-label', ru ? 'Время сцены' : 'Scene time'); line.addEventListener('input', function () { seek(+line.value); });
    var tr = el('span', 'tr'); P.keys.forEach(function (k) { var m = el('i'); m.style.left = k / P.dur * 100 + '%'; tr.appendChild(m); }); tr.appendChild(line); bar.appendChild(tr);
    var slow = btn('1×', ru ? 'Скорость' : 'Speed', function () { var n = { 1: .5, .5: 1.5, 1.5: 1 }[v.playbackRate]; v.playbackRate = n; slow.textContent = (ru ? String(n).replace('.', ',') : n) + '×'; });
    var boxes = P.texts.map(function (s) {
      var g = el('div', 'tx c-' + s[3].toLowerCase()), ln = el('u'), bx = el('p', '', s[0]), px = s[4], left = px == null ? 34 : Math.min(68, Math.max(px * 100 + 5, 52)); g.appendChild(ln); g.appendChild(bx); g.style.top = (px == null ? 12 : Math.min(84, s[5] * 100)) + '%'; bx.style.left = left + '%'; if (px == null) ln.hidden = true; else { ln.style.left = px * 100 + '%'; ln.style.width = left - px * 100 + '%'; } lay.appendChild(g);
      var li = el('li'), b = el('button', '', s[0]); b.type = 'button'; b.addEventListener('click', function () { seek(s[1] + .35); if (v.paused) toggle(); }); li.appendChild(b); steps.appendChild(li); return [s, g, li];
    });
    var cap = el('p', 'cap'); cap.setAttribute('aria-live', 'polite'); var said = null;
    function draw() { var c = v.currentTime, now = '', last = -99; boxes.forEach(function (o) { var on = c >= o[0][1] && c < o[0][2] + .2; if (on !== o[1].classList.contains('on')) { o[1].classList.toggle('on', on); o[2].classList.toggle('on', on); } if (on) { now = now ? now + '. ' + o[0][0] : o[0][0]; var y = parseFloat(o[1].style.top); o[1].style.marginTop = y - last < 12 ? '9%' : ''; last = y; } }); if (now !== said) { said = now; cap.textContent = now || '\u00a0'; } line.value = c; tr.style.setProperty('--p', c / P.dur * 100 + '%'); }
    function loop() { if (!d.open) return; draw(); if (!v.paused) requestAnimationFrame(loop); }
    v.addEventListener('play', function () { play.textContent = '⏸'; loop(); }); v.addEventListener('pause', function () { play.textContent = '▶'; draw(); }); v.addEventListener('seeked', draw); stage.addEventListener('click', toggle);
    d.addEventListener('keydown', function (e) { if (e.target === line) return; if (e.key === 'ArrowRight') { step(1); e.preventDefault(); } else if (e.key === 'ArrowLeft') { step(-1); e.preventDefault(); } else if (e.key === ' ' && e.target.tagName !== 'BUTTON') { toggle(); e.preventDefault(); } });
    d.addEventListener('click', function (e) { if (e.target === d) d.close(); }); d.addEventListener('close', function () { v.pause(); v.removeAttribute('src'); v.load(); d.remove(); if (location.hash === '#' + id && /ponder\.html$/.test(location.pathname)) history.replaceState(null, '', location.pathname + location.search); });
    d.appendChild(head); var mid = el('div', 'mid'), lf = el('div', 'lf'); lf.appendChild(stage); lf.appendChild(cap); lf.appendChild(bar); mid.appendChild(lf); mid.appendChild(steps); d.appendChild(mid); document.body.appendChild(d); d.showModal(); play.focus();
    if (!byLink || !matchMedia('(prefers-reduced-motion: reduce)').matches) toggle(); draw(); // a click on a scene asks for motion, a link does not
  }
  document.addEventListener('click', function (e) { var b = e.target.closest && e.target.closest('[data-ponder]'); if (b) { e.preventDefault(); ponder(b.getAttribute('data-ponder')); } });
  document.addEventListener('keydown', function (e) { if (e.code !== 'KeyW' || e.ctrlKey || e.metaKey || e.altKey || !over || /^(INPUT|SELECT|TEXTAREA)$/.test(document.activeElement.tagName)) return; var sc = scenesOf(over.getAttribute('data-item'))[0]; if (sc) { if (dlg && dlg.open) dlg.close(); ponder(sc.id); } });
  if (/ponder\.html$/.test(location.pathname)) { var byHash = function () { if (location.hash.length > 1) ponder(location.hash.slice(1), true); }; window.addEventListener('hashchange', byHash); byHash(); }
})();
