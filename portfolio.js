// Die bisherigen Links zur Galerie und zum Download öffnen die passende App-Unterseite.
if (['#einblicke', '#installation', '#install-titel'].includes(window.location.hash)) {
  window.location.replace('apps/learnaut/' + window.location.hash);
}
