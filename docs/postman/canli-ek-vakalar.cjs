'use strict';

const { randomUUID } = require('node:crypto');

const validNumber = /^[1-9]\d{9}$/;
const errorNames = { 400: 'Bad Request', 404: 'Not Found', 409: 'Conflict', 422: 'Unprocessable Entity' };
const openingBalance = 1000;
const money = (actual, expected) => typeof actual === 'number' && Math.abs(actual - expected) <= 0.001;
const datePart = value => typeof value === 'string' && /^\d{4}-\d{2}-\d{2}T/.test(value)
    ? value.slice(0, 10) : null;
const entry = (type, status, amount, balanceAfter) => ({ type, status, amount, balanceAfter });

class BlockedScenario extends Error {}
class AccessFailure extends Error {}

async function runAcceptance({ request }) {
    const rows = [];
    const blocked = [];
    const runOwner = 'BIL002-Kabul-' + randomUUID().slice(0, 8);
    const created = new Set();
    let scenario;
    let requirements;
    let step;
    let interrupted = null;

    const assert = (row, check, passed) => row.assertions.push({ check, passed: Boolean(passed) });
    const balanceIs = (expected, status = 'ACTIVE') => data => money(data?.balance, expected)
        && data?.status === status;

    async function call(method, route, status, check, verify, payload) {
        const { row, data, isJson } = await request(method, route, status, payload);
        row.id = scenario + '.' + ++step;
        row.requirements = requirements;
        rows.push(row);
        if (row.transportError || (row.actualHttp >= 300 && row.actualHttp < 400)
            || [401, 403, 429, 502, 503, 504].includes(row.actualHttp)) throw new AccessFailure();
        if (status >= 400) {
            assert(row, 'JSON error', isJson && data?.status === status && data.error === errorNames[status]
                && typeof data.message === 'string' && data.message.length > 0
                && data.path === route && datePart(data.timestamp));
        }
        if (verify) assert(row, check, isJson && verify(data));
        return { row, data };
    }

    function requireSuccess({ row, data }) {
        if (row.assertions.some(result => !result.passed)) {
            throw new BlockedScenario('scenario precondition unconfirmed');
        }
        return data;
    }

    async function create(balance = openingBalance, type = 'STANDARD') {
        const ownerName = runOwner + '-' + scenario + '-' + step;
        const payload = { ownerName, accountType: type };
        if (balance !== null) payload.initialBalance = balance;
        const result = await call('POST', '/api/accounts', 201, 'new ACTIVE account and opening balance',
            data => validNumber.test(data?.accountNumber) && data?.ownerName === ownerName
                && data?.accountType === type && balanceIs(balance ?? 0)(data)
                && datePart(data.createdAt) && datePart(data.updatedAt), payload);
        const data = requireSuccess(result);
        assert(result.row, 'account number unique among acceptance fixtures', !created.has(data.accountNumber));
        requireSuccess(result);
        created.add(data.accountNumber);
        return { number: data.accountNumber, date: datePart(data.createdAt) };
    }

    function read(account, balance, status = 'ACTIVE') {
        return call('GET', '/api/accounts/' + account.number, 200, 'balance and account state',
            data => data?.accountNumber === account.number && balanceIs(balance, status)(data));
    }

    function history(account, expected) {
        return call('GET', '/api/accounts/' + account.number + '/transactions', 200,
            'history entries in reverse time order and expected values',
            data => Array.isArray(data) && data.length === expected.length
                && data.every((row, index) => row.accountNumber === account.number
                    && row.type === expected[index].type && row.status === expected[index].status
                    && money(row.amount, expected[index].amount) && money(row.balanceAfter, expected[index].balanceAfter)
                    && datePart(row.timestamp) && (index === 0 || data[index - 1].timestamp >= row.timestamp)));
    }

    function mutate(account, operation, status, payload, balance, state) {
        return call('POST', '/api/accounts/' + account.number + '/' + operation, status,
            'operation response balance and account state',
            status < 300 ? data => data?.accountNumber === account.number && balanceIs(balance, state)(data) : null,
            payload);
    }

    function transfer(source, target, amount, status) {
        return call('POST', '/api/transactions/transfer', status, 'transfer confirmation',
            status < 300 ? data => data?.fromAccount === source.number && data?.toAccount === target.number
                && money(data?.amount, amount) && typeof data?.message === 'string' : null,
            { fromAccount: source.number, toAccount: target.number, amount });
    }

    async function depositLimit(type, limit) {
        const account = await create(openingBalance, type);
        const balance = openingBalance + limit;
        requireSuccess(await mutate(account, 'deposit', 200, { amount: limit }, balance));
        await mutate(account, 'deposit', 422, { amount: limit + 0.01 });
        await read(account, balance);
        await history(account, [entry('DEPOSIT', 'FAILED', limit + 0.01, balance),
            entry('DEPOSIT', 'SUCCESS', limit, balance)]);
    }

    async function withdrawalLimit(type, first, remainder) {
        const initial = type === 'STANDARD' ? 10000 : 30000;
        const account = await create(initial, type);
        const firstResult = await mutate(account, 'withdraw', 200, { amount: first }, initial - first);
        const firstDate = datePart(requireSuccess(firstResult).updatedAt);
        if (firstDate !== account.date) throw new BlockedScenario('server-local date changed');
        const over = await mutate(account, 'withdraw', 422, { amount: remainder + 0.01 });
        const afterOver = await read(account, initial - first);
        requireSuccess(afterOver);
        if (datePart(afterOver.data.updatedAt) !== firstDate) throw new BlockedScenario('server-local date changed');
        const exact = await mutate(account, 'withdraw', 200, { amount: remainder }, initial - first - remainder);
        const readBack = await read(account, initial - first - remainder);
        if ((datePart(exact.data?.timestamp) || datePart(readBack.data?.updatedAt)) !== firstDate) {
            throw new BlockedScenario('server-local date changed');
        }
        const past = await history(account, [
            entry('WITHDRAWAL', 'SUCCESS', remainder, initial - first - remainder),
            entry('WITHDRAWAL', 'FAILED', remainder + 0.01, initial - first),
            entry('WITHDRAWAL', 'SUCCESS', first, initial - first)
        ]);
        assert(past.row, 'withdrawal history is from same server-local day',
            Array.isArray(past.data) && past.data.length > 0
                && past.data.every(row => datePart(row.timestamp) === firstDate)
                && (datePart(over.data?.timestamp) ?? firstDate) === firstDate);
        assert(past.row, 'successful withdrawal reaches the inclusive limit regardless of FAILED attempts',
            Array.isArray(past.data) && money(past.data.filter(row => row.type === 'WITHDRAWAL'
                && row.status === 'SUCCESS').reduce((sum, row) => sum + row.amount, 0), first + remainder));
    }

    async function transferRejected(inactiveState, isTarget) {
        const source = await create(openingBalance);
        const target = await create(isTarget && inactiveState === 'CLOSED' ? 0 : 500);
        const inactive = isTarget ? target : source;
        if (inactiveState === 'CLOSED') {
            requireSuccess(await mutate(inactive, 'close', 200, undefined, 0, 'CLOSED'));
        } else {
            requireSuccess(await mutate(inactive, 'freeze', 200, undefined, openingBalance, 'FROZEN'));
        }
        await transfer(source, target, 100, 409);
        await read(source, openingBalance, isTarget ? 'ACTIVE' : inactiveState);
        await read(target, inactiveState === 'CLOSED' ? 0 : 500, isTarget ? inactiveState : 'ACTIVE');
        await history(source, []);
        await history(target, []);
    }

    const cases = [
        ['CK-01', ['R-1.3', 'R-1.5', 'R-1.6', 'R-1.7', 'R-9.4'], async () => {
            const account = await create(null);
            await read(account, 0);
            await history(account, []);
        }],
        ['CK-02', ['R-1.2', 'G-3', '§7'], async () => {
            await call('POST', '/api/accounts', 400, null, null,
                { ownerName: runOwner, accountType: 'standard' });
            await call('POST', '/api/accounts', 400, null, null, '{"ownerName":');
        }],
        ['CK-03', ['R-2.4', 'R-2.5', 'R-2.6', 'R-2.7', 'G-4', '§3', '§6'],
            () => depositLimit('STANDARD', 10000)],
        ['CK-04', ['R-2.4', 'R-2.5', 'R-2.6', 'R-2.7', 'G-4', '§3', '§6'],
            () => depositLimit('PREMIUM', 50000)],
        ['CK-05', ['R-3.4', 'R-3.6', 'R-3.7'], async () => {
            const account = await create();
            await mutate(account, 'withdraw', 200, { amount: openingBalance }, 0);
            await read(account, 0);
            await history(account, [entry('WITHDRAWAL', 'SUCCESS', openingBalance, 0)]);
        }],
        ['CK-06', ['R-3.5', 'R-3.6', 'R-3.7', 'R-3.8', 'G-4', 'G-6', '§3', '§6'],
            () => withdrawalLimit('STANDARD', 2000, 3000)],
        ['CK-07', ['R-3.5', 'R-3.6', 'R-3.7', 'R-3.8', 'G-4', 'G-6', '§3', '§6'],
            () => withdrawalLimit('PREMIUM', 8000, 12000)],
        ['CK-08', ['R-3.2', 'R-3.8', 'G-4', '§6'], async () => {
            const account = await create();
            await mutate(account, 'withdraw', 400, { amount: 0 });
            await read(account, openingBalance);
            await history(account, [entry('WITHDRAWAL', 'FAILED', 0, openingBalance)]);
        }],
        ['CK-09', ['R-5.2', 'R-7.1', 'R-7.2', 'R-7.3', 'R-9.4', '§4.2', '§6'], async () => {
            const account = await create(0);
            requireSuccess(await mutate(account, 'freeze', 200, undefined, 0, 'FROZEN'));
            await read(account, 0, 'FROZEN');
            await history(account, []);
            await mutate(account, 'close', 200, undefined, 0, 'CLOSED');
            await read(account, 0, 'CLOSED');
            await history(account, []);
        }],
        ['CK-10', ['R-7.2', 'G-4', '§4.2', '§6'], async () => {
            const account = await create(0.01);
            requireSuccess(await mutate(account, 'freeze', 200, undefined, 0.01, 'FROZEN'));
            await mutate(account, 'close', 409);
            await read(account, 0.01, 'FROZEN');
            await history(account, []);
        }],
        ['CK-11', ['R-5.1', 'R-6.1', 'R-7.1', 'R-7.4', 'G-4', '§4.2', '§6'], async () => {
            const account = await create(0);
            requireSuccess(await mutate(account, 'close', 200, undefined, 0, 'CLOSED'));
            for (const operation of ['freeze', 'unfreeze', 'close']) {
                await mutate(account, operation, 409);
                requireSuccess(await read(account, 0, 'CLOSED'));
            }
            await history(account, []);
        }],
        ['CK-12', ['R-4.3', 'G-4', 'G-5', '§4.3'], () => transferRejected('CLOSED', true)],
        ['CK-13', ['R-4.3', 'G-4', 'G-5', '§4.3'], () => transferRejected('FROZEN', false)],
        ['CK-14', ['R-4.8', 'R-3.5', '§3'], async () => {
            const source = await create(12000);
            const target = await create(0);
            requireSuccess(await transfer(source, target, 6000, 200));
            await mutate(source, 'withdraw', 200, { amount: 5000 }, 1000);
            await read(source, 1000);
            await history(source, [entry('WITHDRAWAL', 'SUCCESS', 5000, 1000),
                entry('TRANSFER', 'SUCCESS', 6000, 6000)]);
        }],
        ['CK-15', ['R-8.2', 'R-8.3', 'R-8.4', 'R-8.5'], async () => {
            const account = await create(openingBalance, 'PREMIUM');
            await mutate(account, 'interest', 200, undefined, 1004.17);
            await history(account, [entry('INTEREST', 'SUCCESS', 4.17, 1004.17)]);
        }],
        ['CK-16', ['R-2.1', 'R-3.1', 'G-3', '§7'], async () => {
            const list = requireSuccess(await call('GET', '/api/accounts', 200,
                'account list available', Array.isArray));
            const numbers = new Set(list.map(account => account.accountNumber));
            const candidate = Array.from({ length: 200 }, (_, index) => String(9999999999 - index))
                .find(number => !numbers.has(number));
            if (!candidate) throw new BlockedScenario('no unused fixture number found');
            const absent = { number: candidate };
            await mutate(absent, 'deposit', 404, { amount: 1 });
            await mutate(absent, 'withdraw', 404, { amount: 1 });
        }]
    ];

    for (const [id, rules, execute] of cases) {
        scenario = id;
        requirements = rules;
        step = 0;
        try {
            await execute();
        } catch (error) {
            if (error instanceof AccessFailure) {
                interrupted = 'acceptance_transport_or_access_error';
                break;
            }
            if (!(error instanceof BlockedScenario)) throw error;
            blocked.push({ id, lastStep: step, reason: error.message });
        }
    }
    return { tool: 'Node.js HTTP client', version: process.version, plannedCases: cases.length,
        interrupted, blocked, rows };
}

module.exports = { runAcceptance };
