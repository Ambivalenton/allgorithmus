// Ambivalenton – Bewegung für die Website.
// Bewegt werden nur transform und opacity. Bei „Bewegung reduzieren“ bleibt alles still und sichtbar.
(() => {
  const reduce = matchMedia('(prefers-reduced-motion: reduce)');
  const finePointer = matchMedia('(hover: hover) and (pointer: fine)');
  const still = () => reduce.matches;
  const number = (value) => value.toLocaleString('de-DE');

  // Alte Links zur Galerie und zum Download führen auf die passende App-Unterseite.
  if (document.body.dataset.page === 'home' && ['#einblicke', '#installation', '#install-titel'].includes(location.hash)) {
    location.replace('apps/allgorithmus/' + location.hash);
    return;
  }

  // ---------- Auftritte: Masken für Zeilen, sanftes Aufsteigen für Blöcke ----------
  document.querySelectorAll('[data-stagger]').forEach((group) => {
    [...group.children].forEach((child, i) => child.style.setProperty('--i', i));
  });
  document.querySelectorAll('.lines').forEach((heading) => {
    heading.querySelectorAll('.line > span').forEach((span, i) => span.style.setProperty('--i', i));
  });
  const onReveal = new Map();
  const revealer = new IntersectionObserver((entries) => {
    for (const entry of entries) {
      if (!entry.isIntersecting) continue;
      entry.target.classList.add('in');
      onReveal.get(entry.target)?.();
      revealer.unobserve(entry.target);
    }
  }, { rootMargin: '0px 0px -10% 0px', threshold: 0.06 });
  document.querySelectorAll('.reveal, .lines, .flap, .curve-box').forEach((el) => revealer.observe(el));

  // ---------- Lichtstimmung des Himmels je Abschnitt ----------
  const moods = [...document.querySelectorAll('.mood')];
  const moodWatch = new IntersectionObserver((entries) => {
    for (const entry of entries) {
      if (!entry.isIntersecting) continue;
      const name = entry.target.dataset.mood;
      moods.forEach((mood) => mood.classList.toggle('on', mood.dataset.name === name));
    }
  }, { rootMargin: '-48% 0px -48% 0px' });
  document.querySelectorAll('[data-mood]').forEach((section) => moodWatch.observe(section));

  // ---------- Scrollschleife: Himmel, Tiefenebenen, Laufzeilen, Rakete ----------
  const skyLayers = [...document.querySelectorAll('[data-sky]')].map((el) => ({
    el, speed: Number(el.dataset.sky), loop: Number(el.dataset.loop) || 0
  }));
  const depthLayers = [...document.querySelectorAll('[data-depth]')].map((el) => ({ el, amount: Number(el.dataset.depth), top: 0, height: 0 }));
  const driftLayers = [...document.querySelectorAll('[data-drift]')].map((el) => ({ el, amount: Number(el.dataset.drift), top: 0, height: 0 }));
  const rocket = document.querySelector('.flight-rocket');
  const trail = document.querySelector('.flight-trail');
  let viewport = innerHeight;
  let range = 1;
  let lastY = scrollY;
  let lean = 0;
  let queued = false;

  function measure() {
    viewport = innerHeight;
    range = Math.max(1, document.documentElement.scrollHeight - viewport);
    const y = scrollY;
    for (const layer of [...depthLayers, ...driftLayers]) {
      // Gemessen wird der unbewegte Elternteil, damit die eigene Verschiebung nicht mitzählt.
      const box = layer.el.parentElement.getBoundingClientRect();
      layer.top = box.top + y;
      layer.height = box.height;
    }
    queue();
  }

  function frame() {
    queued = false;
    const y = scrollY;
    if (!still()) {
      for (const { el, speed, loop } of skyLayers) {
        let shift = y * speed;
        if (loop) shift %= loop;
        else shift = Math.min(shift, viewport * 0.25);
        el.style.transform = `translate3d(0, ${(-shift).toFixed(1)}px, 0)`;
      }
      for (const layer of depthLayers) {
        const offset = (layer.top + layer.height / 2 - y - viewport / 2) / viewport;
        layer.el.style.translate = `0 ${(offset * layer.amount).toFixed(1)}px`;
      }
      for (const layer of driftLayers) {
        const offset = (layer.top + layer.height / 2 - y - viewport / 2) / viewport;
        layer.el.style.transform = `translate3d(${(offset * layer.amount).toFixed(1)}px, 0, 0)`;
      }
    }
    if (rocket && trail) {
      const progress = Math.min(1, Math.max(0, y / range));
      const velocity = y - lastY;
      lastY = y;
      lean += (Math.max(-14, Math.min(14, velocity * 0.5)) - lean) * 0.18;
      rocket.style.transform = `translate3d(${(progress * (document.documentElement.clientWidth - 40)).toFixed(1)}px, 0, 0) rotate(${lean.toFixed(2)}deg)`;
      trail.style.transform = `scaleX(${progress.toFixed(4)})`;
      if (Math.abs(lean) > 0.05) queue();
    }
  }

  function queue() {
    if (!queued) {
      queued = true;
      requestAnimationFrame(frame);
    }
  }

  addEventListener('scroll', queue, { passive: true });
  addEventListener('resize', measure);
  addEventListener('load', measure);
  if ('ResizeObserver' in window) new ResizeObserver(measure).observe(document.body);
  reduce.addEventListener('change', () => {
    if (still()) {
      skyLayers.forEach(({ el }) => { el.style.transform = ''; });
      depthLayers.forEach(({ el }) => { el.style.translate = ''; });
      driftLayers.forEach(({ el }) => { el.style.transform = ''; });
    }
    queue();
  });
  measure();

  // ---------- Nebel-Knöpfe ----------
  // Leichte Berührung: Licht sammelt sich an der Stelle, eine Welle läuft nach außen, der Nebel lehnt
  // sich ein wenig zum Finger. Ein Klick lässt eine helle Wolke aufblühen. Der Knopf selbst bewegt sich
  // nicht, damit der Nebel hinter dem übrigen Inhalt bleibt.
  const buttons = [...document.querySelectorAll('.nebula-btn')];
  buttons.forEach((btn) => {
    const cloud = btn.querySelector('.cloud');
    if (!cloud) return;
    const spot = document.createElement('b');
    spot.className = 'spot';
    cloud.append(spot);
    const place = (event) => {
      const box = btn.getBoundingClientRect();
      // Spot und Welle liegen im Nebel, der größer ist als der Knopf und mittig darüber sitzt.
      const x = event.clientX - box.left + (cloud.offsetWidth - box.width) / 2;
      const y = event.clientY - box.top + (cloud.offsetHeight - box.height) / 2;
      spot.style.transform = `translate(${x.toFixed(1)}px, ${y.toFixed(1)}px)`;
      // Der Nebel neigt sich ein paar Pixel zum Finger.
      const lx = ((event.clientX - box.left) / box.width - 0.5) * 10;
      const ly = ((event.clientY - box.top) / box.height - 0.5) * 6;
      cloud.style.translate = `calc(-50% + ${lx.toFixed(1)}px) calc(-50% + ${ly.toFixed(1)}px)`;
      return [x, y];
    };
    const release = () => {
      btn.classList.remove('touched');
      cloud.style.translate = '';
    };
    btn.addEventListener('pointerenter', (event) => {
      if (still()) return;
      place(event);
      btn.classList.add('touched');
    });
    btn.addEventListener('pointermove', (event) => { if (!still()) place(event); });
    btn.addEventListener('pointerleave', release);
    btn.addEventListener('pointercancel', release);
    btn.addEventListener('pointerup', (event) => { if (event.pointerType !== 'mouse') release(); });
    btn.addEventListener('pointerdown', (event) => {
      if (still()) return;
      const [x, y] = place(event);
      btn.classList.add('touched');
      const ripple = document.createElement('b');
      ripple.className = 'ripple';
      ripple.style.left = `${x.toFixed(1)}px`;
      ripple.style.top = `${y.toFixed(1)}px`;
      cloud.append(ripple);
      ripple.addEventListener('animationend', () => ripple.remove(), { once: true });
    });
    btn.addEventListener('click', () => {
      if (still()) return;
      const nova = document.createElement('b');
      nova.className = 'nova';
      cloud.append(nova);
      setTimeout(() => nova.remove(), 1700);
    });
  });

  // ---------- Neigung der Telefone zur Maus ----------
  const tilts = [...document.querySelectorAll('[data-tilt]')];
  let pointer = null;
  let tiltQueued = false;

  function tiltFrame() {
    tiltQueued = false;
    if (!pointer || still() || !finePointer.matches) return;
    for (const el of tilts) {
      const box = el.getBoundingClientRect();
      if (box.bottom < 0 || box.top > viewport) continue;
      const dx = (pointer.x - (box.left + box.width / 2)) / innerWidth;
      const dy = (pointer.y - (box.top + box.height / 2)) / innerHeight;
      el.style.transform = `perspective(1100px) rotateX(${(-dy * 9).toFixed(2)}deg) rotateY(${(dx * 12).toFixed(2)}deg)`;
      const glare = el.querySelector('.glare');
      if (glare) {
        glare.style.opacity = '1';
        glare.style.transform = `translate(${(dx * -40).toFixed(1)}%, ${(dy * -40).toFixed(1)}%)`;
      }
    }
  }

  addEventListener('pointermove', (event) => {
    if (event.pointerType !== 'mouse') return;
    pointer = { x: event.clientX, y: event.clientY };
    if (!tiltQueued) {
      tiltQueued = true;
      requestAnimationFrame(tiltFrame);
    }
  }, { passive: true });
  document.addEventListener('pointerleave', () => {
    pointer = null;
    for (const el of tilts) {
      el.style.transform = '';
      const glare = el.querySelector('.glare');
      if (glare) glare.style.opacity = '0';
    }
  });

  // ---------- Ein Lauf in drei Zügen: das Telefon wechselt mit dem Text ----------
  const shots = [...document.querySelectorAll('.run-sticky .phone img')];
  const halo = document.querySelector('.run-sticky .halo');
  const stepWatch = new IntersectionObserver((entries) => {
    for (const entry of entries) {
      if (!entry.isIntersecting) continue;
      const step = Number(entry.target.dataset.step);
      shots.forEach((shot, i) => shot.classList.toggle('on', i === step));
      if (halo) halo.style.transform = `translateY(${(step - 1) * 14}%) scale(${1 + step * 0.1})`;
    }
  }, { rootMargin: '-50% 0px -50% 0px' });
  document.querySelectorAll('.run-step').forEach((step) => stepWatch.observe(step));

  // ---------- Rollzähler: jede Ziffer ist ein Streifen von 0 bis 9 ----------
  function build(el, text) {
    el.textContent = '';
    el.dataset.shape = text.replace(/\d/g, '0');
    for (const char of text) {
      if (/\d/.test(char)) {
        const digit = document.createElement('span');
        digit.className = 'digit';
        const strip = document.createElement('span');
        strip.className = 'strip';
        for (let n = 0; n < 10; n++) {
          const cell = document.createElement('span');
          cell.textContent = n;
          strip.append(cell);
        }
        digit.append(strip);
        el.append(digit);
      } else {
        const sep = document.createElement('span');
        sep.className = 'sep';
        sep.textContent = char;
        el.append(sep);
      }
    }
    el.getBoundingClientRect();
  }

  function roll(el, value) {
    const text = number(value);
    if (el.dataset.shape !== text.replace(/\d/g, '0')) build(el, text);
    const digits = text.replace(/\D/g, '');
    el.querySelectorAll('.strip').forEach((strip, i) => {
      strip.style.transform = `translateY(${-Number(digits[i]) * 10}%)`;
    });
  }

  document.querySelectorAll('.odo[data-count]').forEach((el) => {
    const target = Number(el.dataset.count);
    const holder = el.closest('.reveal') || el;
    el.setAttribute('aria-hidden', 'true');
    const label = document.createElement('span');
    label.className = 'visually-hidden';
    label.textContent = number(target);
    el.after(label);
    if (still()) return;
    build(el, number(target));
    onReveal.set(holder, () => setTimeout(() => roll(el, target), 250));
    if (holder.classList.contains('in')) roll(el, target);
  });

  // ---------- Zünd-Demo: Module feuern nacheinander, der Zähler springt mit ----------
  document.querySelectorAll('[data-burn]').forEach((burn) => {
    const mods = [...burn.querySelectorAll('.burn-mods li')];
    const energyEl = burn.querySelector('.factor.e b');
    const focusEl = burn.querySelector('.factor.f b');
    const total = burn.querySelector('.burn-total .odo');
    const button = burn.querySelector('button');
    const label = button.querySelector('.label');
    const live = burn.querySelector('.burn-live');
    const base = { energy: Number(burn.dataset.energy), focus: Number(burn.dataset.focus) };
    let running = false;

    const bump = (el) => {
      el.classList.remove('bump');
      void el.offsetWidth;
      el.classList.add('bump');
      setTimeout(() => el.classList.remove('bump'), 280);
    };
    const show = (energy, focus) => {
      energyEl.textContent = number(energy);
      focusEl.textContent = number(focus);
      roll(total, energy * focus);
    };

    function run(byHand) {
      if (running) return;
      running = true;
      button.disabled = true;
      mods.forEach((mod) => mod.classList.remove('fire', 'done'));
      let energy = base.energy;
      let focus = base.focus;
      show(energy, focus);
      const gap = still() ? 0 : 780;
      mods.forEach((mod, k) => setTimeout(() => {
        mods.forEach((other) => other.classList.remove('fire'));
        if (k > 0) mods[k - 1].classList.add('done');
        mod.classList.add('fire');
        if (mod.dataset.energy) { energy += Number(mod.dataset.energy); bump(energyEl); }
        if (mod.dataset.focus) { focus += Number(mod.dataset.focus); bump(focusEl); }
        if (mod.dataset.times) { focus *= Number(mod.dataset.times); bump(focusEl); }
        show(energy, focus);
        if (byHand && navigator.vibrate) navigator.vibrate(k === mods.length - 1 ? [16, 50, 30] : 12);
      }, gap * (k + 1)));
      setTimeout(() => {
        mods.forEach((mod) => mod.classList.remove('fire'));
        mods.forEach((mod) => mod.classList.add('done'));
        running = false;
        button.disabled = false;
        label.textContent = 'Noch mal zünden';
        live.textContent = `Energie ${number(energy)} mal Multiplikator ${number(focus)} ergibt ${number(energy * focus)} Punkte.`;
      }, gap * (mods.length + 1));
    }

    build(total, number(base.energy * base.focus));
    roll(total, base.energy * base.focus);
    button.addEventListener('click', () => run(true));
    const once = new IntersectionObserver((entries) => {
      if (!entries.some((entry) => entry.isIntersecting)) return;
      once.disconnect();
      setTimeout(() => run(false), 500);
    }, { threshold: 0.7 });
    once.observe(burn);
  });

  // ---------- Fallblatt-Überschrift für Öpen‑V ----------
  document.querySelectorAll('.flap').forEach((flap) => {
    const text = flap.textContent.trim().replace(/\s+/g, ' ');
    flap.textContent = '';
    let i = 0;
    text.split(' ').forEach((word, w) => {
      if (w > 0) {
        const space = document.createElement('span');
        space.className = 'sp';
        flap.append(space);
      }
      const box = document.createElement('span');
      box.style.whiteSpace = 'nowrap';
      box.setAttribute('aria-hidden', 'true');
      for (const char of word) {
        const ch = document.createElement('span');
        ch.className = 'ch';
        ch.textContent = char;
        ch.style.setProperty('--i', i++);
        box.append(ch);
      }
      flap.append(box);
    });
    const spoken = document.createElement('span');
    spoken.className = 'visually-hidden';
    spoken.textContent = text;
    flap.append(spoken);
    if (still()) return;
    flap.classList.add('wait');
    onReveal.set(flap, () => requestAnimationFrame(() => flap.classList.remove('wait')));
  });

  // ---------- Züge im Öpen‑V-Netz ----------
  // Jeder Zug folgt seiner Linie. Die Bahn wird einmal abgetastet und als Transform-Animation abgespielt.
  document.querySelectorAll('.network').forEach((svg) => {
    const lines = [...svg.querySelectorAll('path')];
    svg.querySelectorAll('[data-train]').forEach((train) => {
      const path = lines[Number(train.dataset.train)];
      if (!path || still() || !train.animate) return;
      const length = path.getTotalLength();
      const back = train.hasAttribute('data-back');
      const frames = [];
      for (let i = 0; i <= 60; i++) {
        const point = path.getPointAtLength(length * (back ? 1 - i / 60 : i / 60));
        frames.push({ transform: `translate(${point.x.toFixed(2)}px, ${point.y.toFixed(2)}px)` });
      }
      const duration = Number(train.dataset.dur) || 15000;
      const ride = train.animate(frames, { duration, iterations: Infinity });
      ride.currentTime = duration * (Number(train.dataset.at) || 0);
      train.classList.add('run');
    });
  });

  // ---------- Anzeigetafel: Fallblätter im Zeitraffer ----------
  // Alle zweieinhalb Sekunden vergeht eine Minute. Wer abfährt, verschwindet oben, alle anderen rücken auf.
  // Geänderte Zeichen klappen einzeln um. Das Design lässt sich wechseln; dann klappt die ganze Tafel.
  document.querySelectorAll('[data-board]').forEach((board) => {
    const pool = [
      ['RB46', 'Gelsenkirchen', '2'], ['RB40', 'Essen Hbf', '8'], ['350', 'Hattingen Mitte', 'B1'], ['RE6', 'Minden (Westf)', '7'],
      ['U35', 'Bochum Hustadt', 'U1'], ['365', 'Freiheitstraße', 'B4'], ['S1', 'Solingen Hbf', '3'], ['RE16', 'Iserlohn', '9'],
      ['ICE', 'Berlin Hbf', '5'], ['RE1', 'Hamm (Westf)', '5'], ['U35', 'Herdecke Schloß', 'U2'], ['SB37', 'Ennepetal', 'B3']
    ];
    const widths = [4, 15, 2, 3];
    const rows = [...board.querySelectorAll('.board-rows li')];
    const clock = board.querySelector('.board-clock');
    const pad = (text, width, right) => (right ? text.padStart(width) : text.padEnd(width)).slice(0, width);
    const state = rows.map((row) => [...row.children].map((cell) => cell.textContent.trim()));
    let next = 0;
    let time = 10 * 60 + 42; // Tafeluhr in Minuten
    const cells = rows.map((row) => [...row.children].map((cell, c) => {
      const text = pad(cell.textContent.trim(), widths[c], c > 1);
      cell.textContent = '';
      return [...text].map((char) => {
        const ch = document.createElement('span');
        ch.className = 'ch';
        ch.textContent = char;
        cell.append(ch);
        return ch;
      });
    }));
    const flip = (ch, char, delay, force) => {
      if (!force && ch.textContent === char) return;
      if (still() || !ch.animate) { ch.textContent = char; return; }
      const fold = ch.animate([{ transform: 'rotateX(0deg)' }, { transform: 'rotateX(-90deg)' }], { duration: 110, delay, easing: 'ease-in', fill: 'forwards' });
      fold.onfinish = () => {
        ch.textContent = char;
        fold.cancel();
        ch.animate([{ transform: 'rotateX(90deg)' }, { transform: 'rotateX(0deg)' }], { duration: 190, easing: 'cubic-bezier(.2, 1.5, .4, 1)' });
      };
    };
    const render = (force) => {
      state.forEach((values, r) => values.forEach((value, c) => {
        const text = pad(String(value), widths[c], c > 1);
        cells[r][c].forEach((ch, k) => flip(ch, text[k], r * 70 + c * 40 + k * 24, force));
      }));
    };
    const tick = () => {
      time = (time + 1) % (24 * 60);
      if (clock) clock.textContent = `${String(Math.floor(time / 60)).padStart(2, '0')}:${String(time % 60).padStart(2, '0')}`;
      state.forEach((values) => { values[3] = Math.max(0, Number(values[3]) - 1); });
      if (state[0][3] === 0 && state[0].gone) {
        state.shift();
        const last = Number(state[state.length - 1][3]);
        const [line, to, platform] = pool[next++ % pool.length];
        state.push([line, to, platform, last + 1 + Math.floor(Math.random() * 3)]);
      } else if (state[0][3] === 0) {
        state[0].gone = true;
      }
      render(false);
    };
    let timer = 0;
    let visible = false;
    const run = () => {
      clearInterval(timer);
      timer = 0;
      if (visible && !still() && !document.hidden) timer = setInterval(tick, 2500);
    };
    new IntersectionObserver((entries) => { visible = entries.some((entry) => entry.isIntersecting); run(); }).observe(board);
    document.addEventListener('visibilitychange', run);
    reduce.addEventListener('change', run);

    const buttons = [...document.querySelectorAll('.board-pick button')];
    buttons.forEach((button) => button.addEventListener('click', () => {
      buttons.forEach((other) => other.setAttribute('aria-pressed', String(other === button)));
      const swap = () => {
        board.classList.remove('design-flap', 'design-dots', 'design-ink');
        board.classList.add(`design-${button.dataset.design}`);
      };
      if (still()) { swap(); return; }
      render(true);
      setTimeout(swap, 120);
    }));
  });

  // ---------- Vergrößerte Screenshots ----------
  const viewer = document.querySelector('dialog.viewer');
  if (viewer && typeof viewer.showModal === 'function') {
    const picture = viewer.querySelector('img');
    const caption = viewer.querySelector('h3');
    let lastLink = null;
    document.querySelectorAll('.screen-link').forEach((link) => {
      link.addEventListener('click', (event) => {
        if (event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;
        event.preventDefault();
        lastLink = link;
        caption.textContent = link.dataset.caption;
        picture.alt = link.querySelector('img').alt;
        picture.src = link.href;
        viewer.showModal();
      });
    });
    viewer.addEventListener('click', (event) => { if (event.target === viewer) viewer.close(); });
    viewer.addEventListener('close', () => lastLink?.focus());
  }
})();

// Die APK trägt ihre Version im Namen. Die Knöpfe zeigen deshalb auf die Release-Seite und holen sich,
// wenn GitHub antwortet, den direkten Link zur aktuellen Datei. Ohne Antwort bleibt die Release-Seite.
(() => {
  const keys = document.querySelectorAll('[data-apk]');
  if (!keys.length) return;
  fetch('https://api.github.com/repos/Ambivalenton/allgorithmus/releases/latest', { headers: { Accept: 'application/vnd.github+json' } })
    .then((r) => (r.ok ? r.json() : Promise.reject()))
    .then((release) => {
      const apk = release.assets.find((a) => /^Allgorithmus.*\.apk$/.test(a.name));
      const sum = release.assets.find((a) => /^Allgorithmus.*\.apk\.sha256$/.test(a.name));
      const version = release.tag_name.replace(/^allgorithmus-/, '');
      if (apk) keys.forEach((k) => { k.href = apk.browser_download_url; });
      if (apk) document.querySelectorAll('[data-apk-name]').forEach((n) => { n.textContent = apk.name; });
      if (sum) document.querySelectorAll('[data-apk-sum]').forEach((n) => { n.href = sum.browser_download_url; });
      document.querySelectorAll('[data-version]').forEach((n) => { n.textContent = version; });
    })
    .catch(() => {});
})();
