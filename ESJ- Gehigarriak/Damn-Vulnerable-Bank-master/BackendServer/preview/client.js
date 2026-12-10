'use strict';

const element = id => document.getElementById(id);
let token = null;
let admin = false;
let transferAttempt;

function notify(message, error = false) {
    element('message').textContent = message;
    element('message').dataset.error = String(error);
}

function showGuest() {
    token = null;
    admin = false;
    transferAttempt = undefined;
    element('account').hidden = true;
    element('guest').hidden = false;
}

async function api(path, body, download = false) {
    const response = await fetch('/api/' + path, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', ...(token && { Authorization: 'Bearer ' + token }) },
        body: JSON.stringify(body || {}),
    });
    if (download && response.headers.get('Content-Type')?.startsWith('application/pdf')) return response.blob();
    const result = await response.json();
    if (result.status?.code !== 200 || !response.ok) {
        if (result.status?.message === 'Invalid token') showGuest();
        throw new Error(result.data?.message || result.status?.message || 'No se pudo completar la operación.');
    }
    return result.data;
}

async function refresh() {
    const [balance, beneficiaries, history] = await Promise.all([
        api('balance/view'), api('beneficiary/view'), api('transactions/view'),
    ]);
    element('number').textContent = balance.account_number;
    element('balance').textContent = Number(balance.balance).toLocaleString('es-ES');
    const select = element('transfer').elements.to_account;
    select.replaceChildren(new Option('Selecciona una cuenta', ''));
    for (const beneficiary of beneficiaries) {
        if (beneficiary.approved) select.add(new Option(beneficiary.beneficiary_account_number));
    }
    const rows = element('history');
    rows.replaceChildren();
    for (const entry of history) {
        const row = rows.insertRow();
        for (const value of [entry.from_account, entry.to_account, entry.amount]) row.insertCell().textContent = value;
    }
    element('empty').hidden = history.length > 0;
    element('admin').hidden = !admin;
    if (admin) {
        const pending = await api('beneficiary/pending');
        const list = element('pending');
        list.replaceChildren();
        for (const entry of pending) {
            const item = document.createElement('li');
            const button = document.createElement('button');
            button.textContent = 'Aprobar';
            button.addEventListener('click', () => perform(button, async () => {
                await api('beneficiary/approve', { id: entry.id });
                await refresh();
                notify('Beneficiario aprobado.');
            }));
            item.append(entry.account_number + ' → ' + entry.beneficiary_account_number + ' ', button);
            list.append(item);
        }
        if (!pending.length) {
            const item = document.createElement('li');
            item.textContent = 'No hay solicitudes.';
            list.append(item);
        }
    }
}

async function perform(button, action) {
    button.disabled = true;
    notify('');
    try {
        await action();
    } catch (error) {
        notify(error.message, true);
    } finally {
        button.disabled = false;
    }
}

function handleForm(id, action) {
    const form = element(id);
    form.addEventListener('submit', event => {
        event.preventDefault();
        const values = Object.fromEntries(new FormData(form));
        const secret = form.querySelector('input[type="password"]');
        if (secret) secret.value = '';
        perform(event.submitter || form.querySelector('button'), () => action(values, form));
    });
}

handleForm('login', async credentials => {
    const session = await api('user/login', credentials);
    token = session.accessToken;
    admin = session.is_admin;
    await refresh();
    element('guest').hidden = true;
    element('account').hidden = false;
});
handleForm('register', async (credentials, form) => {
    await api('user/register', credentials);
    element('login').elements.username.value = credentials.username;
    form.reset();
    notify('Cuenta creada. Ya puedes iniciar sesión.');
    element('login').elements.password.focus();
});
handleForm('add', async ({ account_number }, form) => {
    await api('beneficiary/add', { account_number: Number(account_number) });
    form.reset();
    notify('Alta solicitada. Requiere aprobación de un administrador.');
});
handleForm('transfer', async (values, form) => {
    const to_account = Number(values.to_account);
    const amount = Number(values.amount);
    if (!transferAttempt || transferAttempt.to_account !== to_account || transferAttempt.amount !== amount) {
        transferAttempt = { to_account, amount, request_id: crypto.randomUUID() };
    }
    await api('balance/transfer', { ...transferAttempt, password: values.password });
    transferAttempt = undefined;
    form.reset();
    await refresh();
    notify('Transferencia completada.');
});
element('logout').addEventListener('click', () => {
    showGuest();
    notify('Sesión cerrada.');
});
element('download').addEventListener('click', event => perform(event.currentTarget, async () => {
    const pdf = await api('transactions/download', {}, true);
    const url = URL.createObjectURL(pdf);
    const link = document.createElement('a');
    link.href = url;
    link.download = 'transactions.pdf';
    link.click();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
}));
fetch('/api/health/check')
    .then(response => { element('health').textContent = response.ok ? 'API conectada' : 'API sin conexión'; })
    .catch(() => { element('health').textContent = 'API sin conexión'; });
