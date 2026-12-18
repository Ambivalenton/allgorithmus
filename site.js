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

  // Linienverlauf durch die Öpen‑V-Funktionen: Pfad aus den echten Positionen der Überschriften.
  const route = document.querySelector('.route');
  const routeState = { top: 0, height: 0, stops: [] };
  function measureRoute() {
    if (!route) return;
    const box = route.parentElement;
    if (!route.offsetParent) return; // auf schmalen Bildschirmen ausgeblendet
    const width = box.offsetWidth;
    const height = box.offsetHeight;
    routeState.top = box.getBoundingClientRect().top + scrollY;
    routeState.height = height;
    const points = [...box.querySelectorAll('.feature')].map((feature) => {
      const copy = feature.querySelector('.feature-copy');
      const title = copy.querySelector('h3');
      // offsetLeft/offsetTop ignorieren die Auftrittsbewegung und messen die Ruhelage;
      // Bezug ist jeweils die Funktionszeile (.feature), weil sie positioniert ist.
      return {
        x: Math.max(14, feature.offsetLeft + copy.offsetLeft - 38),
        y: feature.offsetTop + title.offsetTop + title.offsetHeight / 2
      };
    });
    if (!points.length) return;
    let d = `M${points[0].x} 0L${points[0].x} ${points[0].y}`;
    for (let i = 1; i < points.length; i++) {
      const a = points[i - 1];
      const b = points[i];
      const mid = (a.y + b.y) / 2;
      d += `C${a.x} ${mid} ${b.x} ${mid} ${b.x} ${b.y}`;
    }
    d += `L${points[points.length - 1].x} ${height}`;
    route.querySelectorAll('svg').forEach((svg) => {
      svg.setAttribute('viewBox', `0 0 ${width} ${height}`);
      svg.querySelector('path').setAttribute('d', d);
    });
    route.querySelector('linearGradient')?.setAttribute('y2', height);
    // Vorhandene Stationen wiederverwenden, damit sie beim Nachladen von Bildern nicht neu aufleuchten.
    routeState.stops = points.map(({ x, y }, i) => {
      let stop = routeState.stops[i]?.stop;
      if (!stop) {
        stop = document.createElement('span');
        stop.className = 'stop';
        route.append(stop);
      }
      stop.style.translate = `${x}px ${y}px`;
      return { stop, y };
    });
  }
  function drawRoute(y) {
    if (!route || !routeState.height) return;
    const h = routeState.height;
    const progress = still() ? 1 : Math.min(1, Math.max(0, (y + viewport * 0.62 - routeState.top) / h));
    const shift = (1 - progress) * h;
    route.querySelector('.route-mask').style.transform = `translate3d(0, ${(-shift).toFixed(1)}px, 0)`;
    route.querySelector('.route-inner').style.transform = `translate3d(0, ${shift.toFixed(1)}px, 0)`;
    for (const { stop, y: at } of routeState.stops) stop.classList.toggle('on', progress * h >= at - 4);
  }

  function measure() {
    measureRoute();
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
    drawRoute(y);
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

  // ---------- Nebel-Knöpfe reagieren auf Finger und Maus ----------
  // Leichte Berührung: Licht sammelt sich an der Stelle, eine Welle läuft nach außen, die Haut lehnt sich hin.
  // Ein Klick lässt den ganzen Tropfen wie Wackelpudding nachschwingen, ausgehend vom Berührungspunkt.
  document.querySelectorAll('.nebula-btn').forEach((btn) => {
    const skin = btn.querySelector('.cloud i');
    const rim = btn.querySelector('.cloud i:nth-child(2)');
    if (!skin) return;
    const spot = document.createElement('b');
    spot.className = 'spot';
    skin.append(spot);
    const place = (event) => {
      const box = btn.getBoundingClientRect();
      const x = event.clientX - box.left;
      const y = event.clientY - box.top;
      spot.style.transform = `translate(${x.toFixed(1)}px, ${y.toFixed(1)}px)`;
      btn.style.transformOrigin = `${x.toFixed(0)}px ${y.toFixed(0)}px`;
      // Die Haut neigt sich ein paar Pixel zum Finger.
      const lean = `${((x / box.width - 0.5) * 5).toFixed(1)}px ${((y / box.height - 0.5) * 4).toFixed(1)}px`;
      skin.style.translate = lean;
      if (rim) rim.style.translate = lean;
      return [x, y];
    };
    const release = () => {
      btn.classList.remove('touched');
      skin.style.translate = '';
      if (rim) rim.style.translate = '';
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
      const wave = document.createElement('b');
      wave.className = 'wave';
      wave.style.left = `${x.toFixed(1)}px`;
      wave.style.top = `${y.toFixed(1)}px`;
      skin.append(wave);
      wave.addEventListener('animationend', () => wave.remove(), { once: true });
    });
    btn.addEventListener('click', () => {
      if (still()) return;
      btn.classList.remove('splash');
      void btn.offsetWidth; // Animation neu starten, auch bei schnellen Doppelklicks
      btn.classList.add('splash');
    });
    btn.addEventListener('animationend', (event) => {
      if (event.animationName === 'jelly') btn.classList.remove('splash');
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
        live.textContent = `Energie ${number(energy)} mal Fokus ${number(focus)} ergibt ${number(energy * focus)} Schub.`;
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
