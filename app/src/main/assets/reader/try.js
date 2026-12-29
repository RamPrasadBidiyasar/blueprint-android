/* Small simulators: "@try name" in a lesson runs Try.name on its figure. Each keeps to one idea. */
var Try = (function () {
  'use strict';

  function head(f, u, title, lead) {
    u.html('figcaption', '', f, 'Try it · ' + title);
    u.html('p', 'lead', f, lead);
  }
  /** A labelled slider. show(v) formats the value; change() runs on every move. */
  function slider(f, u, name, min, max, step, value, show, change) {
    var l = u.html('label', '', f), top = u.html('span', '', l), out;
    u.html('b', '', top, name);
    out = u.html('output', '', top, show(value));
    var i = u.html('input', '', l);
    i.type = 'range'; i.min = min; i.max = max; i.step = step; i.value = value;
    i.setAttribute('aria-label', name);
    i.oninput = function () { out.textContent = show(+i.value); change(); };
    return { get: function () { return +i.value; }, set: function (v) { i.value = v; out.textContent = show(+i.value); }, limit: function (m) { i.max = m; if (+i.value > m) i.value = m; out.textContent = show(+i.value); } };
  }
  function buttons(f, u, defs) {
    var b = u.html('div', 'btns', f);
    return defs.map(function (d) { var x = u.html('button', '', b, d[0]); x.onclick = d[1]; return x; });
  }
  function verdict(f, u) {
    var big = u.html('p', 'big', f), say = u.html('p', 'verdict', f);
    return function (n, s, tone) {
      big.textContent = n; big.className = 'big ' + (tone || '');
      u.rich(say, s);
    };
  }
  function n(v) { return v >= 1e9 ? r(v / 1e9) + 'B' : v >= 1e6 ? r(v / 1e6) + 'M' : v >= 1e4 ? r(v / 1e3) + 'K' : v >= 10 ? Math.round(v).toLocaleString('en') : r(v); }
  function r(v) { return String(Math.round(v * 10) / 10); }
  function bytes(v) { var s = ['B', 'KB', 'MB', 'GB', 'TB', 'PB'], i = 0; while (v >= 1000 && i < 5) { v /= 1000; i++; } return r(v) + ' ' + s[i]; }

  function fanout(f, u) {
    head(f, u, 'one slow call', 'Each service is slow only 1% of the time. Add calls and watch how many page loads are slow.');
    var set = verdict(f, u);
    function go() {
      var k = s.get(), p = 100 * (1 - Math.pow(0.99, k));
      set(r(p) + '%', k === 1 ? 'of page loads are slow. With one call, 1% stays 1%.'
        : 'of page loads wait for at least one slow call. The page is only as fast as its slowest call.', p > 30 ? 'bad' : '');
    }
    var s = slider(f, u, 'Calls per page', 1, 100, 1, 1, String, go);
    go();
  }

  function estimate(f, u) {
    head(f, u, 'size a system', 'Move the sliders. Watch which number forces a design decision.');
    var set = verdict(f, u), log = function (v) { return Math.pow(10, v); };
    function go() {
      var perDay = log(users.get()) * acts.get(), avg = perDay / 86400, peak = avg * 3, disk = perDay * log(size.get()) * 365;
      set(n(peak) + '/s', 'at peak (average ' + n(avg) + '/s, times 3). Storage grows by **' + bytes(disk) + ' a year**. ' +
        (peak < 1000 ? 'One good database can handle this. Say so, and move on.' : peak < 20000 ? 'Plan for a cache and read replicas.' : 'One machine will not do it. Talk about sharding.'));
    }
    var users = slider(f, u, 'Daily users', 4, 9, 0.25, 6, function (v) { return n(log(v)); }, go);
    var acts = slider(f, u, 'Requests per user a day', 1, 100, 1, 10, String, go);
    var size = slider(f, u, 'Data per request', 2, 6, 0.25, 3, function (v) { return bytes(log(v)); }, go);
    go();
  }

  function queue(f, u) {
    head(f, u, 'how busy is too busy?', 'A server needs 10 ms for each request. Make it busier and watch the total time.');
    var set = verdict(f, u), svg = u.el('svg', { viewBox: '0 0 340 130' }, f), d = 'M';
    function X(p) { return 10 + p * 3.2; }
    function Y(p) { return Math.max(6, 118 - 100 / (100 - p) * 2.24); }
    for (var p = 0; p <= 98; p++) d += (p ? 'L' : '') + X(p) + ' ' + Y(p);
    u.el('path', { d: 'M10 118H330', stroke: 'var(--line)', 'stroke-width': 1.5 }, svg);
    u.el('path', { d: d, fill: 'none', stroke: 'var(--ink)', 'stroke-width': 2 }, svg);
    var dot = u.el('circle', { r: 7, fill: 'var(--info)' }, svg);
    function go() {
      var v = s.get(), t = 10 / (1 - v / 100);
      dot.setAttribute('cx', X(v)); dot.setAttribute('cy', Y(v));
      dot.setAttribute('fill', v >= 85 ? 'var(--bad)' : 'var(--info)');
      set(Math.round(t) + ' ms', v < 70 ? 'on average. There is room for a spike.' : v < 85 ? 'on average. Still fine, but the curve has started to bend.'
        : 'on average, and only 10 ms of that is work. The rest is waiting in line.', v >= 85 ? 'bad' : '');
    }
    var s = slider(f, u, 'Server busy', 10, 98, 1, 50, function (v) { return v + '%'; }, go);
    go();
  }

  function nines(f, u) {
    head(f, u, 'chain or backup?', 'Every box is up 99.9% of the time. Chain them, then give each one a backup.');
    var set = verdict(f, u), spare = false;
    function go() {
      var one = spare ? 1 - 0.001 * 0.001 : 0.999, all = Math.pow(one, s.get()), min = (1 - all) * 365 * 24 * 60;
      set((all * 100).toFixed(spare ? 4 : 2) + '%', 'up, which is about **' + (min > 120 ? r(min / 60) + ' hours' : min >= 1 ? Math.round(min) + ' minutes' : 'under a minute') + '** down a year. ' +
        (spare ? 'A backup helps this much only if the two fail for different reasons.' : 'Each extra box in the chain adds its own downtime.'), spare ? 'good' : s.get() > 4 ? 'bad' : '');
    }
    var s = slider(f, u, 'Boxes in the chain', 1, 20, 1, 3, String, go);
    var b = buttons(f, u, [['Give each box a backup', function () { spare = !spare; b.textContent = spare ? 'Remove the backups' : 'Give each box a backup'; go(); }]])[0];
    go();
  }

  function hitrate(f, u) {
    head(f, u, 'what the database feels', '10,000 reads arrive each second. The cache answers some and the database gets the rest.');
    var set = verdict(f, u);
    function go() {
      var h = s.get(), db = Math.round(10000 * (100 - h) / 100), avg = h / 100 * 1 + (100 - h) / 100 * 20;
      set(db.toLocaleString('en') + '/s', 'reach the database. The average read takes ' + r(avg) + ' ms. ' +
        (h === 0 ? 'This is what happens when the cache restarts.' : h >= 99 ? 'From 99% down to 98% would **double** the database load.' : h >= 90 ? 'Going from 90% to 95% cuts the load in half.' : 'The database is doing most of the work.'), db > 4000 ? 'bad' : db <= 1000 ? 'good' : '');
    }
    var s = slider(f, u, 'Cache hit rate', 0, 99, 1, 90, function (v) { return v + '%'; }, go);
    go();
  }

  function ring(f, u) {
    head(f, u, 'add and remove a node', 'Dots are keys. Each key belongs to the next node clockwise. Change the nodes and count the keys that move.');
    var set = verdict(f, u), svg = u.el('svg', { viewBox: '0 0 340 220' }, f), names = 'ABCDEF', color = ['var(--ink)', 'var(--info)', 'var(--good)', 'var(--amber)', 'var(--violet)', 'var(--bad)'];
    var keys = [], on = [0, 1, 2], spots = [[0.02, 0.36, 0.71], [0.2, 0.55, 0.87], [0.1, 0.47, 0.79], [0.28, 0.62, 0.94], [0.15, 0.41, 0.67], [0.07, 0.31, 0.83]];
    for (var i = 0; i < 60; i++) keys.push((i * 0.6180339 + 0.013) % 1);
    function owner(k) { var best = 2, o = 0; on.forEach(function (s) { spots[s].forEach(function (p) { var d = (p - k + 1) % 1; if (d < best) { best = d; o = s; } }); }); return o; }
    function at(p, rad) { var a = p * 2 * Math.PI - Math.PI / 2; return [170 + rad * Math.cos(a), 110 + rad * Math.sin(a)]; }
    var before = keys.map(owner);
    function go(msg) {
      var now = keys.map(owner), moved = 0, modMoved = 0;
      svg.textContent = '';
      u.el('circle', { cx: 170, cy: 110, r: 82, fill: 'none', stroke: 'var(--line)', 'stroke-width': 2 }, svg);
      keys.forEach(function (k, i) {
        var p = at(k, 82), m = now[i] !== before[i];
        if (m) { moved++; u.el('circle', { cx: p[0], cy: p[1], r: 7.5, fill: 'none', stroke: color[now[i]], 'stroke-width': 1.5 }, svg); }
        u.el('circle', { cx: p[0], cy: p[1], r: 4, fill: color[now[i]] }, svg);
      });
      on.forEach(function (s) { spots[s].forEach(function (p) { var q = at(p, 102); u.el('circle', { cx: q[0], cy: q[1], r: 11, fill: color[s] }, svg); var t = u.el('text', { x: q[0], y: q[1] + 4.5 }, svg, names[s]); t.style.fill = 'var(--bg)'; }); });
      if (msg) {
        var was = on.length + (msg === 'add' ? -1 : 1);
        for (var j = 0; j < 60; j++) if (j % was !== j % on.length) modMoved++;
        set(moved + ' of 60 keys', 'moved (ringed). With plain `hash % N`, **' + modMoved + ' of 60** would have moved, and a cache would be almost empty.', 'good');
      } else set(on.length + ' nodes', 'Each node sits at three places on the ring. Those are its virtual nodes. They spread the keys more evenly.');
      before = now;
      b[0].disabled = on.length === 6; b[1].disabled = on.length === 2;
    }
    var b = buttons(f, u, [['Add a node', function () { on.push(on.length); go('add'); }], ['Remove a node', function () { on.pop(); go('cut'); }]]);
    go();
  }

  function quorum(f, u) {
    head(f, u, 'do the reads see the write?', 'Three or five copies of the data. A write waits for W of them and a read asks R of them.');
    var set = verdict(f, u), box = u.html('div', '', f);
    function row(name, from, count, N, cls) { var d = u.html('div', 'row', box); u.html('span', '', d, name); var c = u.html('div', 'cells', d); for (var i = 0; i < N; i++) u.html('i', i >= from && i < from + count ? cls : '', c, 'copy ' + (i + 1)); }
    function go() {
      var N = copies.get(); w.limit(N); rd.limit(N);
      var W = w.get(), R = rd.get(), o = W + R - N;
      box.textContent = '';
      row('Write reached', 0, W, N, 'info'); row('Read asks (worst case)', N - R, R, N, o > 0 ? 'good' : 'bad');
      set(W + ' + ' + R + (o > 0 ? ' > ' : W + R === N ? ' = ' : ' < ') + N, (o > 0 ? 'At least ' + o + (o > 1 ? ' copies' : ' copy') + ' in every read has the new value.' : 'The read can miss every copy that has the new value. It may return old data.') +
        ' Writes still work with ' + (N - W) + ' down, reads with ' + (N - R) + ' down.', o > 0 ? 'good' : 'bad');
    }
    var copies = slider(f, u, 'Copies (N)', 3, 5, 2, 3, String, go), w = slider(f, u, 'Write waits for (W)', 1, 5, 1, 2, String, go), rd = slider(f, u, 'Read asks (R)', 1, 5, 1, 1, String, go);
    go();
  }

  function partitions(f, u) {
    head(f, u, 'add consumers', 'One consumer group reads a topic. Each partition goes to exactly one consumer.');
    var set = verdict(f, u), box = u.html('div', '', f);
    function go() {
      var P = p.get(), K = c.get();
      box.textContent = '';
      for (var i = 0; i < K; i++) {
        var d = u.html('div', 'row', box), cells = u.html('div', 'cells', d), any = false;
        u.html('i', i < P ? 'ink' : 'gone', cells, 'consumer ' + (i + 1));
        for (var j = i; j < P; j += K) { u.html('i', 'info', cells, 'P' + j); any = true; }
        if (!any) u.html('i', 'gone', cells, 'idle');
      }
      var most = Math.ceil(P / K);
      set(Math.min(P, K) + '× speed', K > P ? (K - P) + ' consumer' + (K - P > 1 ? 's have' : ' has') + ' nothing to do. More consumers will not help. You need more partitions.'
        : K === P ? 'Every consumer has one partition. This is the limit for this topic.' : 'The busiest consumer reads ' + most + ' partitions. You can still add consumers.', K > P ? 'bad' : K === P ? 'good' : '');
    }
    var p = slider(f, u, 'Partitions', 1, 8, 1, 4, String, go), c = slider(f, u, 'Consumers', 1, 8, 1, 2, String, go);
    go();
  }

  function retries(f, u) {
    head(f, u, 'how retries multiply', 'The last service in a chain is failing. Every layer above it tries again.');
    var set = verdict(f, u);
    function go() {
      var t = Math.pow(k.get(), l.get());
      set(n(t) + ' calls', t === 1 ? 'hit the failing service for one user click.' : 'can hit the failing service for **one** user click. If only one layer retried, it would be ' + k.get() + '.', t > 20 ? 'bad' : '');
    }
    var l = slider(f, u, 'Layers that retry', 1, 5, 1, 1, String, go), k = slider(f, u, 'Tries at each layer', 1, 4, 1, 3, String, go);
    go();
  }

  function bucket(f, u) {
    head(f, u, 'empty the bucket', 'The bucket holds 8 tokens and gets 1 back each second. Every request takes one.');
    var set = verdict(f, u), row = u.html('div', 'cells', u.html('div', 'row', f)), left = 8, ok = 0, no = 0, timer = null;
    function paint() { row.textContent = ''; for (var i = 0; i < 8; i++) u.html('i', i < left ? 'ink' : 'gone', row, i < left ? '●' : '○'); }
    function say() { set(ok + ' allowed, ' + no + ' refused', left === 0 ? 'The bucket is empty. The next request gets **429 Too Many Requests** until a token drips in.' : no ? 'Tokens are coming back. After a burst you continue at the refill rate.' : 'Send a burst. The first 8 go straight through.', left === 0 ? 'bad' : ''); }
    function tick() { if (left < 8) { left++; paint(); say(); } else { clearInterval(timer); timer = null; } }
    function take(k) { while (k--) { if (left) { left--; ok++; } else no++; } paint(); say(); if (!timer) timer = setInterval(tick, 1000); }
    buttons(f, u, [['Send 1', function () { take(1); }], ['Send 5', function () { take(5); }], ['Send 20', function () { take(20); }]]);
    paint(); say();
  }

  function pool(f, u) {
    head(f, u, 'a slow dependency', 'Your service has 100 threads. Each request holds one thread while it waits for another service.');
    var set = verdict(f, u);
    function go() {
      var need = rate.get() * ms.get() / 1000, t = Math.round(need);
      set(t + ' threads', need > 100 ? 'are needed, and you have 100. Requests pile up, and **every** endpoint of your service stops, even those that never call the slow one.'
        : 'are busy at any moment: ' + rate.get() + ' × ' + ms.get() / 1000 + ' s. ' + (need > 70 ? 'One small slowdown will use them all.' : 'You have room.'), need > 100 ? 'bad' : '');
    }
    var rate = slider(f, u, 'Requests a second', 50, 1000, 50, 200, String, go), ms = slider(f, u, 'Dependency answers in', 10, 2000, 10, 50, function (v) { return v + ' ms'; }, go);
    go();
  }

  return { fanout: fanout, estimate: estimate, queue: queue, nines: nines, hitrate: hitrate, ring: ring, quorum: quorum, partitions: partitions, retries: retries, bucket: bucket, pool: pool };
})();
