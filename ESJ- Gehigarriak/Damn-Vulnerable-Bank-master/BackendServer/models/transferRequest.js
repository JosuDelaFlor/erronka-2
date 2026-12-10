module.exports = (sequelize, types) => sequelize.define('transfer_requests', {
    from_account: { type: types.INTEGER, primaryKey: true },
    request_id: { type: types.STRING(36), primaryKey: true },
    to_account: { type: types.INTEGER, allowNull: false },
    amount: { type: types.INTEGER, allowNull: false },
    transaction_id: { type: types.INTEGER, allowNull: false },
}, { timestamps: false });
