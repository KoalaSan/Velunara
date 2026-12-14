'use strict';

const search = document.getElementById('search');
const query = document.getElementById('query');
const engine = document.getElementById('engine');

function requestAction(action, params = {}) {
  const url = new URL(action, 'https://velunara-search.invalid/');
  url.search = new URLSearchParams(params);
  window.location.assign(url.href);
}

engine.addEventListener('change', () => requestAction('engine', { id: engine.value }));
search.addEventListener('submit', event => {
  event.preventDefault();
  const value = query.value.trim();
  if (value) requestAction('submit', { q: value, id: engine.value });
});
document.getElementById('bookmarks').addEventListener('click', () => requestAction('bookmarks'));
document.getElementById('omnibox').addEventListener('click', () => requestAction('omnibox'));
