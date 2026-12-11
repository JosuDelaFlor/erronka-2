const { test } = require('node:test');
const assert = require('node:assert/strict');
const { randomUUID } = require('node:crypto');
const { mkdtemp, rm, rmdir } = require('node:fs/promises');
const { tmpdir } = require('node:os');
const { join } = require('node:path');
const { once } = require('node:events');

test('bank account, role checks, atomic transfers and PDF download', async () => {
    const directory = await mkdtemp(join(tmpdir(), 'bank-test-'));
    process.env.NODE_ENV = 'test';
    process.env.BANK_DB_DIALECT = 'sqlite';
    process.env.BANK_SQLITE_PATH = join(directory, 'test.sqlite3');
    const app = require('../app');
    const initialize = require('../lib/initialize');
    const { sequelize, users, transactions } = require('../models');
    let server;
    const password = 'Example transfer passphrase 51!';
    try {
        await initialize();
        server = app.listen(0, '127.0.0.1');
        await once(server, 'listening');
        const baseUrl = 'http://127.0.0.1:' + server.address().port;
        const preview = await fetch(baseUrl + '/preview/');
        assert.equal(preview.status, 200);
        assert.match(await preview.text(), /Crear cuenta de prueba/);
        const request = (path, body, token) => fetch(baseUrl + '/api/' + path, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json', ...(token && { Authorization: 'Bearer ' + token }) },
            body: JSON.stringify(body || {}),
        });
        const post = async (...args) => (await request(...args)).json();
        for (const username of ['sender', 'recipient', 'staff']) {
            assert.equal((await post('user/register', { username, password })).status.code, 200);
        }
        await users.update({ is_admin: true }, { where: { username: 'staff' } });
        const { password: storedPassword, account_number: sender } = await users.findOne({ where: { username: 'sender' } });
        const { account_number: recipient } = await users.findOne({ where: { username: 'recipient' } });
        assert.match(storedPassword, /^scrypt\$/);
        const login = async username => (await post('user/login', { username, password })).data.accessToken;
        const token = await login('sender');
        const staff = await login('staff');
        assert.equal((await post('beneficiary/pending', {}, token)).status.code, 403);
        assert.equal((await post('beneficiary/add', { account_number: recipient }, token)).status.code, 200);
        const pending = await post('beneficiary/pending', {}, staff);
        assert.equal((await post('beneficiary/approve', { id: pending.data[0].id }, staff)).status.code, 200);

        const transfer = { to_account: recipient, amount: 125, password, request_id: randomUUID() };
        const entries = await Promise.all([
            post('balance/transfer', transfer, token),
            post('balance/transfer', transfer, token),
        ]);
        assert.equal(entries[0].status.code, 200);
        assert.equal(entries[1].status.code, 200);
        assert.equal(entries[0].data.transaction_id, entries[1].data.transaction_id);
        assert.equal(await transactions.count(), 1);
        assert.equal((await users.findOne({ where: { account_number: sender } })).balance, 9875);
        assert.equal((await users.findOne({ where: { account_number: recipient } })).balance, 10125);
        const pdf = await request('transactions/download', {}, token);
        assert.equal(pdf.headers.get('content-type'), 'application/pdf');
        assert.equal(Buffer.from(await pdf.arrayBuffer()).subarray(0, 5).toString(), '%PDF-');

        assert.equal((await post('user/change-password', {
            password, new_password: 'Another password for testing 52!',
        }, token)).status.code, 200);
        assert.equal((await post('balance/view', {}, token)).status.code, 401);
    } finally {
        if (server) await new Promise(resolve => server.close(resolve));
        await sequelize.close();
        await rm(join(directory, 'test.sqlite3'), { force: true });
        await rmdir(directory);
    }
});
