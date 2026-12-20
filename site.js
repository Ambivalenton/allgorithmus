// Ambivalenton – das einzige Skript der Website.
// Beim Antippen eines Nebelknopfs läuft ein kleiner Lichtring vom Finger nach außen, wie in der App.
// Sonst ändert sich nichts: keine Farbwechsel, kein Nachleuchten. Ohne Skript bleibt alles bedienbar.
(() => {
  const still = matchMedia('(prefers-reduced-motion: reduce)');
  document.querySelectorAll('.nebula-btn').forEach((btn) => {
    btn.addEventListener('pointerdown', (event) => {
      if (still.matches) return;
      const box = btn.getBoundingClientRect();
      const ring = document.createElement('b');
      ring.className = 'ripple';
      ring.style.left = `${(event.clientX - box.left).toFixed(1)}px`;
      ring.style.top = `${(event.clientY - box.top).toFixed(1)}px`;
      btn.append(ring);
      ring.addEventListener('animationend', () => ring.remove(), { once: true });
    });
  });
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
