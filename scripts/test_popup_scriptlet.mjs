import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import vm from 'node:vm';

const calls = [];
const popup = {location: {href: 'about:blank'}};
const page = {
  open(...args) { calls.push(args); return popup; },
  addEventListener() {},
  navigator: {},
};
page.self = page;
page.top = page;
const context = vm.createContext({
  window: page,
  location: {hostname: 'login-test.example', href: 'https://login-test.example/'},
  setTimeout() {}, setInterval() {}, console,
});
vm.runInContext(readFileSync(new URL('../app/src/main/assets/web_extensions/velunara_scriptlet_defuser/defuser.js', import.meta.url), 'utf8'), context);

// Common login SDK flows must reach Gecko, which decides whether to show a popup prompt.
for (const args of [[], ['', 'login'], ['about:blank', 'oauth'], ['https://accounts.example/login', '_blank']]) {
  assert.equal(page.open(...args), popup);
  assert.deepEqual(calls.at(-1), args);
}
popup.location.href = 'https://accounts.example/login';
assert.equal(popup.location.href, 'https://accounts.example/login');
console.log('PASS: 4 login popup patterns preserve native window.open');
