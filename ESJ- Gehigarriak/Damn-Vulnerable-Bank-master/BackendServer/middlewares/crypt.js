const Response = require('../lib/Response');
const status = require('../lib/statusCodes');

// The API sends JSON over TLS. Legacy middleware names are retained for existing routes.
function encryptResponse(response) {
    return { status: response.status, data: response.data };
}

function decryptRequest(req, res, next) {
    if (!req.body || typeof req.body !== 'object' || Array.isArray(req.body)) {
        return res.json(encryptResponse(new Response(status.BAD_INPUT, { message: 'Send a JSON object.' })));
    }
    next();
}

module.exports = { encryptResponse, decryptRequest };
