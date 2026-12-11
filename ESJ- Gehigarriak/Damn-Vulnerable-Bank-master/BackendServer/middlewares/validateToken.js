const { users } = require('../models');
const Response = require('../lib/Response');
const status = require('../lib/statusCodes');
const { credentialVersion, readToken } = require('../lib/tokens');
const { encryptResponse } = require('./crypt');

async function validateUserToken(req, res, next) {
    const match = /^Bearer ([^\s]+)$/i.exec(req.get('Authorization') || '');
    let claims;
    try {
        if (match) claims = readToken(match[1]);
    } catch {
        // Invalid or expired credentials have the same response.
    }
    if (!claims || typeof claims.exp !== 'number' || !/^\d+$/.test(claims.sub)) {
        return res.json(encryptResponse(new Response(status.INVALID_TOKEN, { message: 'Sign in again.' })));
    }
    try {
        const user = await users.findOne({ where: { account_number: Number(claims.sub) } });
        if (!user || credentialVersion(user) !== claims.version) {
            return res.json(encryptResponse(new Response(status.INVALID_TOKEN, { message: 'Sign in again.' })));
        }
        req.user = user;
        req.account_number = user.account_number;
        next();
    } catch (error) {
        next(error);
    }
}

function validateAdminToken(req, res, next) {
    return validateUserToken(req, res, () => {
        if (req.user.is_admin) return next();
        return res.json(encryptResponse(new Response(status.FORBIDDEN, { message: 'Administrator required.' })));
    });
}

module.exports = { validateAdminToken, validateUserToken };
