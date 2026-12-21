// Run with jsdom on NODE_PATH. No database or network required.
const {JSDOM} = require('jsdom');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const source = fs.readFileSync('src/main/webapp/assets/js/rental-help.js', 'utf8');
const {window} = new JSDOM('<body></body>', {runScripts: 'dangerously'});
const doc = window.document;
const create = doc.createElement.bind(doc);
let widget;
doc.createElement = name => {
    const el = create(name);
    if (name === 'rentique-help') widget = el;
    return el;
};
const requests = [];
window.fetch = async (url, options) => {
    requests.push([url, options.credentials]);
    return {ok: true, text: async () => url.endsWith('billing') ? '20.00\t100.00' :
        'Fiat 500\t250.00\t3\nDacia Duster\t450.00\t8\nDacia Duster\t470.00\t9'};
};
const script = create('script');
script.dataset.root = '/rentique';
script.textContent = source;
doc.body.append(script);
const $ = selector => widget.shadowRoot.querySelector(selector);
assert.ok(widget.isConnected);
async function ask(question, expected) {
    $('input').value = question;
    $('form').requestSubmit();
    await new Promise(resolve => setImmediate(resolve));
    assert.match($('#log').lastChild.textContent, expected, question);
    assert.equal($('input').disabled, false);
}
(async () => {
    $('#launch').click();
    assert.equal($('#chat').hidden, false);
    await ask('How do I book?', /submit your request/);
    await ask('My status is pending', /reviewing/);
    await ask('Where is my invoice?', /issued/);
    assert.equal($('#log').lastChild.querySelector('a').getAttribute('href'), '/rentique/customer/invoices');
    await ask('Is insurance included?', /agency/);
    await ask('Can I cancel?', /cannot change/);
    assert.equal(requests.length, 0);
    await ask('How much to rent a Dacia Duster?', /450.00 MAD/);
    await ask('And for 3 days?', /1350.00 MAD/);
    await ask('Late by one hour?', /100.00 MAD/);
    assert.deepEqual(requests, ['fleet','fleet','billing'].map(k => ['/rentique/rental-help?topic=' + k, 'omit']));
    $('#lang').click();
    await ask('Comment réserver ?', /choisissez/);
    await ask('Prix Fiat 500 pour 2 jours ?', /500.00 MAD/);
    await ask('Quel est le taux de TVA ?', /20.00 %/);
    await ask('<img src=x onerror=alert(1)>', /agence/);
    assert.equal($('img'), null);
    window.fetch = async () => ({ok:false});
    await ask('Tarifs', /indisponibles/);
    $('input').dispatchEvent(new window.KeyboardEvent('keydown', {key:'Escape', bubbles:true}));
    assert.equal($('#chat').hidden, true);
    console.log('Rental help checks passed');
    window.close();
})().catch(error => { console.error(error); process.exitCode = 1; });
