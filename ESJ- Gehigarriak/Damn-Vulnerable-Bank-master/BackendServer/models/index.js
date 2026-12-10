const fs = require('node:fs');
const path = require('node:path');
const { Sequelize, DataTypes } = require('sequelize');

const mysql = process.env.BANK_DB_DIALECT === 'mysql' || process.env.NODE_ENV === 'production';
if (mysql && !process.env.BANK_DB_PASSWORD) {
    throw new Error('Set BANK_DB_PASSWORD for the MySQL connection.');
}
const sequelize = mysql
    ? new Sequelize(process.env.BANK_DB_NAME || 'dvba', process.env.BANK_DB_USER || 'bank', process.env.BANK_DB_PASSWORD, {
        dialect: 'mysql',
        host: process.env.BANK_DB_HOST || '127.0.0.1',
        port: Number(process.env.BANK_DB_PORT || 3306),
        logging: false,
    })
    : new Sequelize({
        dialect: 'sqlite',
        storage: process.env.BANK_SQLITE_PATH || path.resolve(__dirname, '../bank-local.sqlite3'),
        logging: false,
    });

const models = { sequelize, Sequelize };
for (const filename of fs.readdirSync(__dirname)) {
    if (filename === 'index.js' || !filename.endsWith('.js')) continue;
    const model = require(path.join(__dirname, filename))(sequelize, DataTypes);
    models[model.name] = model;
}

module.exports = models;
