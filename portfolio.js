// Die bisherigen Links zur Galerie und zum Download öffnen die passende App-Unterseite.
function forwardAllgorithmusLink() {
  const section = window.location.hash;
  if (['#einblicke', '#installation', '#install-titel'].includes(section)) {
    window.location.replace('apps/allgorithmus/' + section);
  }
}

forwardAllgorithmusLink();
window.addEventListener('hashchange', forwardAllgorithmusLink);
