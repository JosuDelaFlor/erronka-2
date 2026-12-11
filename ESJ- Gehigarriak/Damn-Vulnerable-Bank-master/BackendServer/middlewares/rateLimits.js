const { rateLimit } = require('express-rate-limit');
const Response = require('../lib/Response');
const { encryptResponse } = require('./crypt');

const options = {
    windowMs: 15 * 60 * 1000,
    standardHeaders: 'draft-8',
    legacyHeaders: false,
    handler(req, res) {
        res.status(429).json(encryptResponse(new Response(
            { code: 429, message: 'Too many requests' }, { message: 'Wait and try again.' },
        )));
    },
};

module.exports = {
    limitAuthentication: rateLimit({ ...options, limit: 25 }),
    limitRegistration: rateLimit({ ...options, limit: 15 }),
    limitAuthorization: rateLimit({
        ...options,
        limit: 12,
        keyGenerator: req => String(req.account_number),
        requestWasSuccessful: (req, res) => res.locals.authorized === true,
        skipSuccessfulRequests: true,
    }),
};
