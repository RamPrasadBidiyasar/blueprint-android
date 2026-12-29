/*
 * Draws the figures in a lesson and handles the checks.
 *
 * @flow   boxes on a grid, shown one step at a time
 *           app 1 2 Order service : stateless      id, column (0 to 2), row, label : small print
 *           db 2 3 Orders [db]                     [db] draws a cylinder, [q] a queue
 *           link a>b                               a wire that no step uses
 *           step a>b db | What happens             a>b! red arrow, db! failed box, db+ good box
 * @seq    messages between actors, top to bottom
 *           actor a Client
 *           a>b text | What happens                a>b! text goes wrong, a>b!! text never arrives
 *           note b text | What happens             note b! for trouble
 * @cells  rows of cells, one frame per "-- caption"
 *           Partition 0: m1 m2+ m3!                + good, ! bad, * ink, ^ blue, % faded, _ empty, ~ is a space
 * @bars   Label | size | what to print
 */
var Reader = (function () {
  'use strict';
  var NS = 'http://www.w3.org/2000/svg';
  var C = { on: 'var(--info)', bad: 'var(--bad)' };
  var still = window.matchMedia('(prefers-reduced-motion: reduce)').matches;

  function el(tag, attrs, parent, text) {
    var e = document.createElementNS(NS, tag);
    for (var k in attrs) e.setAttribute(k, attrs[k]);
    if (text != null) e.textContent = text;
    if (parent) parent.appendChild(e);
    return e;
  }
  function html(tag, cls, parent, text) {
    var e = document.createElement(tag);
    if (cls) e.className = cls;
    if (text != null) e.textContent = text;
    if (parent) parent.appendChild(e);
    return e;
  }
  function rich(node, s) {
    node.textContent = s;
    node.innerHTML = node.innerHTML.replace(/\*\*(.+?)\*\*/g, '<b>$1</b>').replace(/`(.+?)`/g, '<code>$1</code>');
  }
  function app() { return window.App || null; }

  /** Caption, dots and Back/Next under a figure. draw(i) shows step i. */
  function stepper(fig, captions, draw, tapTarget) {
    var said = html('p', 'said', fig), nav = html('div', 'nav', fig), at = 0;
    var back = html('button', 'back', nav, ''), dots = html('div', 'dots', nav), next = html('button', 'next', nav, 'Next');
    back.setAttribute('aria-label', 'Previous step');
    captions.forEach(function () { html('i', '', dots); });
    function show(i) {
      at = i;
      draw(i);
      rich(said, captions[i]);
      back.disabled = i === 0;
      next.textContent = i === captions.length - 1 ? 'Again' : 'Next';
      [].forEach.call(dots.children, function (d, j) { d.className = j <= i ? 'f' : ''; });
    }
    function forward() { show(at === captions.length - 1 ? 0 : at + 1); }
    next.onclick = forward;
    back.onclick = function () { if (at) show(at - 1); };
    if (tapTarget) tapTarget.addEventListener('click', forward);
    if (captions.length === 1) nav.hidden = true;
    // Reserve room for the longest caption so the page does not jump between steps.
    var tallest = 0;
    captions.forEach(function (c) { rich(said, c); tallest = Math.max(tallest, said.offsetHeight); });
    said.style.minHeight = tallest + 'px';
    show(0);
  }

  function arrow(svg, x1, y1, x2, y2, color, animate) {
    var a = Math.atan2(y2 - y1, x2 - x1), g = el('g', { 'class': 'arrow' }, svg), h = 8;
    var line = el('line', { x1: x1, y1: y1, x2: x2 - Math.cos(a) * 4, y2: y2 - Math.sin(a) * 4, 'class': 'hot', stroke: color }, g);
    el('path', { d: 'M' + x2 + ' ' + y2 + 'L' + (x2 - h * Math.cos(a - 0.45)) + ' ' + (y2 - h * Math.sin(a - 0.45)) +
      'L' + (x2 - h * Math.cos(a + 0.45)) + ' ' + (y2 - h * Math.sin(a + 0.45)) + 'Z', fill: color }, g);
    if (animate && !still) {
      var len = Math.hypot(x2 - x1, y2 - y1);
      line.style.strokeDasharray = len;
      line.animate([{ strokeDashoffset: len }, { strokeDashoffset: 0 }], { duration: 420, easing: 'ease-out' });
      var dot = el('circle', { r: 4.5, fill: color }, g);
      dot.animate([{ transform: 'translate(' + x1 + 'px,' + y1 + 'px)', opacity: 1 },
        { transform: 'translate(' + x2 + 'px,' + y2 + 'px)', opacity: 1, offset: 0.85 },
        { transform: 'translate(' + x2 + 'px,' + y2 + 'px)', opacity: 0 }], { duration: 620, easing: 'ease-in-out', fill: 'forwards' });
    }
    return g;
  }

  // ---- @flow ----

  function wrapLabel(s, max) {
    if (s.length <= max) return [s];
    var words = s.split(' '), out = [''];
    words.forEach(function (w) {
      var last = out[out.length - 1];
      if (last && (last + ' ' + w).length > max) out.push(w); else out[out.length - 1] = last ? last + ' ' + w : w;
    });
    return out;
  }

  function flow(fig, lines) {
    var nodes = {}, wires = {}, steps = [], maxRow = 0;
    lines.forEach(function (l) {
      var m;
      if ((m = l.match(/^step ([^|]+)\| (.+)$/))) steps.push({ marks: m[1].trim().split(/\s+/), say: m[2] });
      else if ((m = l.match(/^link (.+)$/))) m[1].split(/\s+/).forEach(wire);
      else if ((m = l.match(/^(\w+) ([\d.]+) ([\d.]+) (.+)$/))) {
        var shape = (m[4].match(/\[(db|q)\]/) || [])[1], parts = m[4].replace(/\s*\[(db|q)\]/, '').split(/ : /);
        nodes[m[1]] = { col: +m[2], row: +m[3], label: wrapLabel(parts[0].trim(), 14), sub: parts[1], shape: shape };
        maxRow = Math.max(maxRow, +m[3]);
      } else throw new Error('flow: ' + l);
    });
    function wire(s) {
      var p = s.replace(/[!+]$/, '').split('>');
      if (!nodes[p[0]] || !nodes[p[1]]) throw new Error('flow: unknown box in ' + s);
      wires[p.slice().sort().join('>')] = p;
    }
    steps.forEach(function (s) { s.marks.forEach(function (k) {
      if (k.indexOf('>') > 0) wire(k);
      else if (!nodes[k.replace(/[!+]$/, '')]) throw new Error('flow: unknown box ' + k);
    }); });

    var W = 106, GAP = 82, svg = el('svg', { viewBox: '0 0 340 ' + (maxRow * GAP + 62), role: 'img' });
    fig.appendChild(svg);
    var under = el('g', {}, svg), over = el('g', {}, svg);
    Object.keys(nodes).forEach(function (id) {
      var n = nodes[id], tall = n.label.length + (n.sub ? 1 : 0);
      n.x = 55 + n.col * 115; n.y = 31 + n.row * GAP; n.h = tall > 2 ? 58 : tall > 1 ? 48 : 40; n.w = W;
      var g = n.g = el('g', { 'class': 'node' }, over), x = n.x - W / 2, y = n.y - n.h / 2;
      if (n.shape === 'db') {
        el('path', { 'class': 'box', d: 'M' + x + ' ' + (y + 5) + 'a53 5 0 0 1 106 0v' + (n.h - 10) + 'a53 5 0 0 1 -106 0z' }, g);
        el('path', { 'class': 'det', d: 'M' + x + ' ' + (y + 5) + 'a53 5 0 0 0 106 0' }, g);
      } else {
        el('rect', { 'class': 'box', x: x, y: y, width: W, height: n.h, rx: 3 }, g);
        if (n.shape === 'q') [8, 14, 20].forEach(function (d) { el('path', { 'class': 'det', d: 'M' + (x + W - d) + ' ' + (y + 7) + 'v' + (n.h - 14) }, g); });
      }
      var cx = n.shape === 'q' ? n.x - 10 : n.x, rows = tall, top = n.y - (rows - 1) * 7.5 + 4.5 + (n.shape === 'db' ? 2.5 : 0);
      n.label.forEach(function (t, i) { el('text', { x: cx, y: top + i * 15 }, g, t); });
      if (n.sub) el('text', { x: cx, y: top + n.label.length * 15 - 1, 'class': 'sub' }, g, n.sub);
    });
    /** Where the line from a to b leaves the edge of box a. */
    function edge(a, b) {
      var dx = b.x - a.x, dy = b.y - a.y, k = Math.min(dx ? (a.w / 2 + 3) / Math.abs(dx) : 9, dy ? (a.h / 2 + 3) / Math.abs(dy) : 9);
      return [a.x + dx * k, a.y + dy * k];
    }
    Object.keys(wires).forEach(function (k) {
      var a = nodes[wires[k][0]], b = nodes[wires[k][1]], p = edge(a, b), q = edge(b, a);
      el('line', { x1: p[0], y1: p[1], x2: q[0], y2: q[1], 'class': 'wire', 'data-wire': k }, under);
    });
    var hot = el('g', {}, under), first = true;
    function draw(i) {
      hot.textContent = '';
      Object.keys(nodes).forEach(function (id) { nodes[id].g.setAttribute('class', 'node'); });
      steps[i].marks.forEach(function (k) {
        var tail = k.slice(-1), id = k.replace(/[!+]$/, '');
        if (k.indexOf('>') > 0) {
          var p = id.split('>'), a = nodes[p[0]], b = nodes[p[1]], s = edge(a, b), t = edge(b, a);
          arrow(hot, s[0], s[1], t[0], t[1], tail === '!' ? C.bad : C.on, !first);
          [p[0], p[1]].forEach(function (n) { if (nodes[n].g.getAttribute('class') === 'node') nodes[n].g.setAttribute('class', 'node on'); });
        }
      });
      steps[i].marks.forEach(function (k) {
        if (k.indexOf('>') > 0) return;
        var tail = k.slice(-1);
        nodes[k.replace(/[!+]$/, '')].g.setAttribute('class', 'node ' + (tail === '!' ? 'dead' : tail === '+' ? 'ok' : 'on'));
      });
      first = false;
    }
    stepper(fig, steps.map(function (s) { return s.say; }), draw, svg);
  }

  // ---- @seq ----

  function seq(fig, lines) {
    var actors = [], at = {}, events = [];
    lines.forEach(function (l) {
      var m;
      if ((m = l.match(/^actor (\w+) (.+)$/))) { at[m[1]] = actors.length; actors.push(m[2]); }
      else if ((m = l.match(/^note (\w+)(!?) ([^|]+)\| (.+)$/))) events.push({ note: m[1], bad: m[2], text: m[3].trim(), say: m[4] });
      else if ((m = l.match(/^(\w+)>(\w+)(!{0,2}) ([^|]+)\| (.+)$/))) events.push({ a: m[1], b: m[2], bad: m[3], text: m[4].trim(), say: m[5] });
      else throw new Error('seq: ' + l);
    });
    var n = actors.length, w = Math.min(106, 340 / n - 6), STEP = 44, H = 48 + events.length * STEP + 12;
    function x(id) { if (!(id in at)) throw new Error('seq: unknown actor ' + id); return w / 2 + 1 + at[id] * (338 - w) / (n - 1); }
    var svg = el('svg', { viewBox: '0 0 340 ' + H, role: 'img' });
    fig.appendChild(svg);
    Object.keys(at).forEach(function (id) {
      el('line', { x1: x(id), y1: 32, x2: x(id), y2: H, 'class': 'life' }, svg);
      var g = el('g', { 'class': 'node' }, svg);
      el('rect', { 'class': 'box', x: x(id) - w / 2, y: 1, width: w, height: 30, rx: 3 }, g);
      el('text', { x: x(id), y: 20.5 }, g, actors[at[id]]);
    });
    function label(g, cx, y, text, color) {
      var t = el('text', { x: cx, y: y, 'class': 'msg' }, g, text), half = t.getComputedTextLength() / 2;
      t.setAttribute('x', Math.max(half + 3, Math.min(337 - half, cx)));
      if (color) t.style.fill = color;
    }
    var layer = el('g', {}, svg);
    function draw(i, animate) {
      layer.textContent = '';
      for (var k = 0; k <= i; k++) {
        var e = events[k], y = 48 + k * STEP + 24, g = el('g', { 'class': k < i ? 'past' : '' }, layer), color = e.bad ? C.bad : k === i ? C.on : 'var(--ink)';
        if (e.note) {
          var cx = x(e.note), t = el('text', { x: cx, y: y - 3 }, g, e.text), tw = Math.max(40, t.getComputedTextLength() + 18);
          cx = Math.max(tw / 2 + 1, Math.min(339 - tw / 2, cx));
          t.setAttribute('x', cx);
          if (e.bad) t.style.fill = C.bad;
          g.insertBefore(el('rect', { x: cx - tw / 2, y: y - 20, width: tw, height: 26, rx: 3, fill: e.bad ? 'var(--badbg)' : 'var(--s2)' }), t);
        } else {
          var x1 = x(e.a), x2 = x(e.b), d = x2 > x1 ? 1 : -1, stop = e.bad === '!!' ? x1 + (x2 - x1) * 0.82 : x2 - d * 2;
          arrow(g, x1 + d * 2, y, stop, y, color, k === i && animate);
          if (e.bad === '!!') el('path', { d: 'M' + (stop + d * 6 - 4) + ' ' + (y - 4) + 'l8 8m0 -8l-8 8', 'class': 'hot', stroke: C.bad }, g);
          label(g, (x1 + x2) / 2, y - 8, e.text, e.bad ? C.bad : null);
        }
      }
    }
    var started = false;
    stepper(fig, events.map(function (e) { return e.say; }), function (i) { draw(i, started); started = true; }, svg);
  }

  // ---- @cells ----

  var MARK = { '+': 'good', '!': 'bad', '*': 'ink', '^': 'info', '%': 'gone' };
  function cells(fig, lines) {
    var frames = [];
    lines.forEach(function (l) {
      if (l.indexOf('-- ') === 0) { frames.push({ say: l.slice(3), rows: [] }); return; }
      var cut = l.indexOf(': ');
      if (cut < 0 || !frames.length) throw new Error('cells: ' + l);
      frames[frames.length - 1].rows.push([l.slice(0, cut), l.slice(cut + 2).trim().split(/\s+/)]);
    });
    var body = html('div', '', fig);
    function draw(i) {
      body.textContent = '';
      frames[i].rows.forEach(function (r) {
        var row = html('div', 'row', body);
        html('span', '', row, r[0]);
        var box = html('div', 'cells', row);
        r[1].forEach(function (c) {
          var m = c.length > 1 && MARK[c.slice(-1)], t = (m ? c.slice(0, -1) : c).replace(/~/g, ' ');
          html('i', c === '_' ? 'gap' : m || '', box, c === '_' ? ' ' : t);
        });
      });
    }
    var tallest = 0;
    frames.forEach(function (f, i) { draw(i); tallest = Math.max(tallest, body.offsetHeight); });
    body.style.minHeight = tallest + 'px';
    stepper(fig, frames.map(function (f) { return f.say; }), draw, body);
  }

  // ---- @bars ----

  function bars(fig, lines) {
    var rows = lines.map(function (l) {
      var p = l.split('|').map(function (s) { return s.trim(); });
      if (p.length !== 3 || isNaN(+p[1])) throw new Error('bars: ' + l);
      return p;
    });
    var max = Math.max.apply(null, rows.map(function (r) { return +r[1]; }));
    var fills = rows.map(function (r) {
      var b = html('div', 'bar', fig), p = html('p', '', b);
      html('span', '', p, r[0]);
      html('em', '', p, r[2]);
      var i = html('i', '', html('div', '', b));
      return [i, 100 * r[1] / max + '%'];
    });
    seen(fig, function () { fills.forEach(function (f) { f[0].style.width = f[1]; }); });
  }

  /** Runs fn once, when the figure first scrolls into view. */
  function seen(node, fn) {
    if (!window.IntersectionObserver) { fn(); return; }
    var o = new IntersectionObserver(function (es) { if (es[0].isIntersecting) { o.disconnect(); fn(); } }, { threshold: 0.2 });
    o.observe(node);
  }

  // ---- checks and page ----

  function checks() {
    [].forEach.call(document.querySelectorAll('.q'), function (q) {
      var opts = [].slice.call(q.querySelectorAll('.opt')), after = opts[opts.length - 1].nextSibling;
      for (var i = opts.length - 1; i > 0; i--) { var j = Math.floor(Math.random() * (i + 1)), t = opts[i]; opts[i] = opts[j]; opts[j] = t; }
      opts.forEach(function (o) {
        q.insertBefore(o, after);
        o.onclick = function () {
          if (q.classList.contains('over')) return;
          var ok = o.hasAttribute('data-right'), again = q.querySelector('.reread');
          q.classList.add('over');
          o.classList.add(ok ? 'right' : 'wrong');
          q.querySelector('[data-right]').classList.add('right');
          if (again && !ok) {
            again.hidden = false;
            again.onclick = function () { if (app()) app().open(q.dataset.lesson); };
          }
          if (app()) app().answer(q.dataset.lesson, ok);
        };
      });
    });
  }

  function percent() {
    var room = document.documentElement.scrollHeight - window.innerHeight;
    return room <= 0 ? 100 : Math.min(100, Math.round(100 * window.pageYOffset / room));
  }

  function start() {
    var draw = { flow: flow, seq: seq, cells: cells, bars: bars };
    function page() {
      [].forEach.call(document.querySelectorAll('figure[data-fig]'), function (f) {
        var src = f.querySelector('script');
        draw[f.dataset.fig](f, src.textContent.trim().split('\n'));
        src.remove();
      });
      [].forEach.call(document.querySelectorAll('figure[data-try]'), function (f) { Try[f.dataset.try](f, { el: el, html: html, rich: rich }); });
      checks();
      var done = document.getElementById('done'), undo = document.getElementById('undo');
      if (done) done.onclick = function () { if (app()) app().done(); };
      if (undo) undo.onclick = function () { if (app()) app().undo(); };
      var from = app() ? app().position() : 0;
      if (from > 2) window.scrollTo(0, (document.documentElement.scrollHeight - window.innerHeight) * from / 100);
      var last = -1;
      function tell() { var p = percent(); if (p !== last && app()) app().progress(p); last = p; }
      window.addEventListener('scroll', tell, { passive: true });
      tell();
      document.body.dataset.ready = '1';
    }
    // Labels are measured, so wait for the fonts, but never for long.
    var ran = false;
    function once() { if (!ran) { ran = true; page(); } }
    if (document.fonts && document.fonts.load) {
      Promise.all(['17px Fraunces', '17px JetBrains'].map(function (f) { return document.fonts.load(f); })).then(once, once);
      setTimeout(once, 600);
    } else once();
  }

  return { start: start };
})();
