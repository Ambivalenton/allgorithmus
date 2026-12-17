// Die bisherigen Links zur Galerie und zum Download öffnen die passende App-Unterseite.
function forwardLearnautLink() {
  const section = window.location.hash;
  if (['#einblicke', '#installation', '#install-titel'].includes(section)) {
    window.location.replace('apps/learnaut/' + section);
  }
}

forwardLearnautLink();
window.addEventListener('hashchange', forwardLearnautLink);
