const { randomInt } = require('node:crypto');
const { sequelize, users } = require('../models');
const initialize = require('../lib/initialize');
const { hashPassword, validPassword } = require('../lib/passwords');

async function createAdmin() {
    const username = process.argv[2]?.trim();
    const password = process.env.BANK_ADMIN_PASSWORD;
    if (!username || username.length > 100 || !validPassword(password, 12)) {
        throw new Error('Provide a username and set BANK_ADMIN_PASSWORD to a password of at least 12 characters.');
    }
    await initialize();
    const existing = await users.findOne({ where: { username } });
    if (existing && !existing.is_admin) throw new Error('This username already belongs to a non-admin account.');

    const hash = await hashPassword(password);
    if (existing) {
        await existing.update({ password: hash });
    } else {
        await users.create({ username, password: hash, is_admin: true, account_number: randomInt(100000, 1000000) });
    }
    console.log('Administrator credentials saved.');
}

createAdmin().catch(error => {
    console.error(error.name === 'Error' ? error.message : 'Could not save the administrator.');
    process.exitCode = 1;
}).finally(() => sequelize.close());
