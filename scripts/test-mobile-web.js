const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');
const script = fs.readFileSync('app/src/main/assets/mobile-web.js', 'utf8')
  .replace('__PROFILE_URL__', JSON.stringify('https://example.test/usuarios/edit'));

function element(tag, attrs = {}) {
  return {
    tag, children: [], parentNode: null, ...attrs,
    setAttribute(key, value) { this[key] = value; },
    removeAttribute(key) { delete this[key]; },
    appendChild(child) { child.parentNode = this; this.children.push(child); },
    insertBefore(child, before) {
      child.parentNode = this;
      this.children.splice(this.children.indexOf(before), 0, child);
    },
    removeChild(child) { this.children.splice(this.children.indexOf(child), 1); child.parentNode = null; },
    querySelectorAll() { return this.children.flatMap(x => x.tag === 'a' ? [x] : x.children.filter(y => y.tag === 'a')); }
  };
}
function run(logged) {
  const nav = element('ul');
  const row = element('li');
  row.appendChild(element('a', {textContent: logged ? 'Logout' : 'Login',
    pathname: logged ? '/usuarios/sign_out' : '/usuarios/sign_in', href: 'https://example.test/usuarios/sign_out'}));
  nav.appendChild(row);
  const doc = {
    querySelector: () => nav, querySelectorAll: () => [],
    createElement: tag => element(tag),
    getElementById: id => nav.children.find(x => x.id === id) || null,
    addEventListener() {}
  };
  const ctx = {window: {}, document: doc};
  const first = vm.runInNewContext(script, ctx);
  const second = vm.runInNewContext(script, ctx);
  assert.equal(first, logged ? 1 : 0);
  assert.equal(second, first);
  assert.equal(nav.children.filter(x => x.id === 'appml-mobile-profile').length, logged ? 1 : 0);
  assert.equal(nav.children.filter(x => x.id === 'appml-mobile-bible').length, logged ? 1 : 0);
  assert.equal(nav.children.some(x => x.id === 'appml-mobile-notifications'), false);
}
run(false);
run(true);
console.log('Mobile web integration tests passed');
