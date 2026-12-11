const express = require('express');
const path = require('node:path');
const app = express();

app.disable('x-powered-by');
const proxy = process.env.BANK_TRUST_PROXY;
if (proxy) app.set('trust proxy', proxy);
app.use((req, res, next) => {
    res.set({ 'Cache-Control': 'no-store', 'X-Content-Type-Options': 'nosniff' });
    if (process.env.NODE_ENV === 'production' && !req.secure) {
        return res.status(403).json({ status: { code: 403, message: 'HTTPS required' } });
    }
    next();
});
app.use(express.json({ limit: '16kb' }));
app.get('/', (req, res) => res.json({
    application: 'Damn Vulnerable Bank', client: 'Android', health: '/api/health/check',
}));
if (process.env.NODE_ENV !== 'production') {
    app.use('/preview', express.static(path.join(__dirname, 'preview'), {
        setHeaders: res => res.setHeader('Content-Security-Policy',
            "default-src 'self'; object-src 'none'; base-uri 'none'; frame-ancestors 'none'"),
    }));
}
app.use('/api', require('./routes'));
app.use((error, req, res, next) => {
    if (res.headersSent) return next(error);
    const code = error.status === 413 ? 413 : error.status === 400 ? 400 : 500;
    if (code === 500) console.error('Request failed:', error.name);
    const message = code === 500 ? 'Internal server error.' : 'Invalid request body.';
    return res.status(code).json({ status: { code, message }, data: { message } });
});
module.exports = app;
