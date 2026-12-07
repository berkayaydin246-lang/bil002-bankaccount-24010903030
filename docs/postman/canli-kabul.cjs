'use strict';

const fs = require('node:fs');
const path = require('node:path');
const { createHash } = require('node:crypto');
const http = require('node:http');
const https = require('node:https');
const { setTimeout: pause } = require('node:timers/promises');
const { runAcceptance } = require('./canli-ek-vakalar.cjs');

const host = 'https://lab.mykucukkara.com';
const accountNumber = /^[1-9]\d{9}$/;
const gatewayStatuses = new Set([301, 302, 303, 307, 308, 401, 403, 429, 502, 503, 504]);
const accountPath = /^\/api\/accounts\/[1-9]\d{9}(?:\/(deposit|withdraw|freeze|unfreeze|close|interest|transactions))?$/;
const transactionPath = /^\/api\/transactions\/[1-9]\d{9}$/;
const headers = { Accept: 'application/json' };
const folder = __dirname;
const root = path.join(folder, '..', '..');
const collectionPath = path.join(folder, 'bankaccount.postman_collection.json');
const local = process.argv[2] === '--local-check';
const acceptanceOnly = process.argv[2] === '--acceptance-only';
const delay = local ? 35 : 650;
const mode = local ? 'yerel-prova' : 'canli';
const privateAccess = local ? '' : process.env.BIL002_LAB_ACCESS?.trim() || '';
delete process.env.BIL002_LAB_ACCESS;

function baseAddress() {
    if (local) return { base: 'http://localhost:8081', token: '' };
    const token = privateAccess.startsWith(host + '/s/')
        ? privateAccess.slice(host.length + 3).replace(/\/$/, '')
        : privateAccess;
    if (!/^[A-Za-z0-9._~-]{6,128}$/.test(token)) stop('credential_missing_or_invalid');
    return { base: host + '/s/' + token, token };
}

function stop(code) {
    const error = new Error(code);
    error.safeCode = code;
    throw error;
}

function endpoint(method, route) {
    if (route === '/api/accounts' && ['GET', 'POST'].includes(method)) return method + ' ' + route;
    if (route === '/api/transactions/transfer' && method === 'POST') return method + ' ' + route;
    if (transactionPath.test(route) && method === 'GET') return 'GET /api/transactions/{no}';
    const match = accountPath.exec(route);
    if (!match) return null;
    const operation = match[1];
    if ((!operation || operation === 'transactions') ? method !== 'GET' : method !== 'POST') return null;
    return method + ' /api/accounts/{no}' + (operation ? '/' + operation : '');
}

function verifyScope(base, method, url) {
    if (!url.startsWith(base + '/')) stop('request_outside_lab_scope');
    const key = endpoint(method, url.slice(base.length));
    if (!key) stop('undocumented_endpoint');
    return key;
}

function amount(value) {
    return typeof value === 'number' && Number.isFinite(value) ? value : null;
}

function enumValue(value, known) {
    return known.includes(value) ? value : null;
}

function snapshot(data, key, code, hasBody) {
    if (data === undefined) return { shape: hasBody ? 'non_json' : 'empty' };
    if (Array.isArray(data)) {
        if (key === 'GET /api/accounts') return { shape: 'array', entries: data.length };
        return {
            shape: 'array', entries: data.length,
            transactions: data.slice(0, 12).map(row => ({
                type: enumValue(row?.type, ['WITHDRAWAL', 'DEPOSIT', 'TRANSFER', 'INTEREST']),
                status: enumValue(row?.status, ['FAILED', 'SUCCESS']),
                amount: amount(row?.amount),
                balanceAfter: amount(row?.balanceAfter)
            }))
        };
    }
    if (!data || typeof data !== 'object') return { shape: 'json_scalar' };
    if (code >= 400) {
        const errorPath = typeof data.path === 'string' ? data.path : '';
        return { shape: 'json_error', status: amount(data.status),
            errorPathKind: errorPath.startsWith('/api/') ? 'api_path'
                : errorPath.startsWith('/s/') ? 'proxied_path' : 'missing_or_other' };
    }
    if (key === 'POST /api/transactions/transfer') return { shape: 'transfer', amount: amount(data.amount) };
    return {
        shape: 'account',
        balance: amount(data.balance),
        status: enumValue(data.status, ['ACTIVE', 'FROZEN', 'CLOSED']),
        accountType: enumValue(data.accountType, ['STANDARD', 'PREMIUM']),
        validAccountNumber: typeof data.accountNumber === 'string' && accountNumber.test(data.accountNumber)
    };
}

function count(rows) {
    const assertions = rows.flatMap(row => row.assertions);
    return {
        attempts: rows.length,
        responses: rows.filter(row => row.actualHttp !== null).length,
        passedRequests: rows.filter(row => row.actualHttp !== null && row.assertions.length
            && row.assertions.every(test => test.passed)).length,
        failedRequests: rows.filter(row => row.actualHttp !== null
            && row.assertions.some(test => !test.passed)).length,
        uncheckedResponses: rows.filter(row => row.actualHttp !== null && row.assertions.length === 0).length,
        transportErrors: rows.filter(row => row.actualHttp === null).length,
        assertions: assertions.length,
        passedAssertions: assertions.filter(test => test.passed).length,
        failedAssertions: assertions.filter(test => !test.passed).length
    };
}

async function request(base, method, route, expected, payload) {
    const url = base + route;
    const key = verifyScope(base, method, url);
    const signal = AbortSignal.timeout(12000);
    const options = { method, headers: { ...headers }, agent: false, signal };
    let body;
    if (payload !== undefined) {
        body = typeof payload === 'string' ? payload : JSON.stringify(payload);
        options.headers['Content-Type'] = 'application/json';
        options.headers['Content-Length'] = Buffer.byteLength(body);
    }
    let response;
    let data;
    let transportError;
    let hasBody = false;
    try {
        const client = url.startsWith('https:') ? https : http;
        response = await new Promise((resolve, reject) => {
            const outbound = client.request(url, options, resolve);
            outbound.on('error', reject);
            outbound.end(body);
        });
        response.setEncoding('utf8');
        let raw = '';
        for await (const chunk of response) raw += chunk;
        hasBody = raw.length > 0;
        try { data = JSON.parse(raw); } catch { /* only the shape of non-JSON responses is retained */ }
    } catch (error) {
        transportError = signal.aborted ? 'TimeoutError' : enumValue(error.code,
            ['ENOTFOUND', 'EAI_AGAIN', 'ECONNREFUSED', 'ECONNRESET', 'TimeoutError',
                'CERT_HAS_EXPIRED', 'UNABLE_TO_VERIFY_LEAF_SIGNATURE'])
            || 'connection_error';
    }
    const actualHttp = response?.statusCode ?? null;
    const isJson = /^application\/json(?:;|$)/i.test(response?.headers['content-type'] || '');
    const assertions = actualHttp === null ? [] : [{ check: 'HTTP ' + expected, passed: expected === actualHttp }];
    return {
        row: { endpoint: key, expectedHttp: expected, actualHttp, assertions,
            observation: snapshot(data, key, actualHttp, hasBody), contentTypeJson: isJson, transportError },
        data,
        isJson
    };
}

function definition(item) {
    const id = /^PM-\d{2}/.exec(item.name)?.[0];
    const script = item.event.find(event => event.listen === 'test').script.exec;
    const status = script.find(line => line.includes('to.have.status(')).match(/status\((\d{3})\)/);
    return { id, expected: Number(status[1]) };
}

function loadCollection() {
    const raw = fs.readFileSync(collectionPath);
    const collection = JSON.parse(raw);
    const folders = collection.item.filter(group => !group.name.startsWith('TDD '));
    const items = folders.flatMap(group => group.item.flatMap(scenario => scenario.item));
    if (folders.length !== 7 || items.length !== 74) stop('unexpected_collection_structure');
    const definitions = new Map(items.map(item => {
        const { id, expected } = definition(item);
        const url = typeof item.request.url === 'string' ? item.request.url : item.request.url.raw;
        const route = url.replace(/^\{\{baseUrl\}\}/, '').replace(/\{\{\w+\}\}/g, '1234567890');
        if (!id || !url.startsWith('{{baseUrl}}/') || !endpoint(item.request.method, route)) {
            stop('undocumented_collection_endpoint');
        }
        return [id, { expected }];
    }));
    if (definitions.size !== items.length) stop('duplicate_collection_id');
    return {
        collection, folders: folders.map(group => group.name), definitions,
        hash: createHash('sha256').update(raw.toString('utf8').replace(/\r\n/g, '\n')).digest('hex')
    };
}

function collectionRun(base, newman, newmanVersion, source) {
    const environment = JSON.parse(fs.readFileSync(
        path.join(folder, 'bankaccount.canli.example.postman_environment.json'), 'utf8'));
    environment.values.find(entry => entry.key === 'baseUrl').value = base;
    environment.values.find(entry => entry.key === 'runSummary').value = 'false';

    return new Promise(resolve => {
        let interrupted;
        let run;
        let scriptErrors = 0;
        let summaryRequests = 0;
        const sent = new Map();
        const emitter = newman.run({
            collection: source.collection,
            environment,
            folder: source.folders,
            iterationCount: 1,
            delayRequest: delay,
            timeoutRequest: 12000,
            timeoutScript: 3000,
            timeout: 180000,
            ignoreRedirects: true,
            reporters: []
        }, (error, summary) => {
            const rows = (summary?.run.executions || []).flatMap(execution => {
                const id = /^PM-\d{2}/.exec(execution.item.name)?.[0];
                if (!sent.has(id)) return [];
                const key = sent.get(id);
                const expected = source.definitions.get(id).expected;
                const actualHttp = execution.response?.code ?? null;
                const contentTypeJson = /^application\/json(?:;|$)/i.test(
                    execution.response?.headers?.get('Content-Type') || '');
                let body;
                try { body = execution.response?.json(); } catch { /* leave non-JSON responses unset */ }
                const assertions = (execution.assertions || []).filter(test => !test.skipped).map(test => ({
                    check: ['HTTP ' + expected, 'JSON yanıt sözleşmesi', 'JSON hata sözleşmesi']
                        .includes(test.assertion) ? test.assertion : 'Postman assertion',
                    passed: !test.error
                }));
                return [{ id, endpoint: key, expectedHttp: expected, actualHttp, assertions, contentTypeJson,
                    observation: snapshot(body, key, actualHttp, Boolean(execution.response?.stream?.length)) }];
            });
            const seen = new Set(rows.map(row => row.id));
            const skipped = [...source.definitions.keys()].filter(id => !seen.has(id));
            resolve({ tool: 'Newman', version: newmanVersion, collectionSha256Lf: source.hash,
                eligibleItems: source.definitions.size, summaryRequests, skipped,
                coveredEndpoints: [...new Set(rows.filter(row => row.actualHttp !== null).map(row => row.endpoint))],
                interrupted: interrupted
                    || (error ? 'runner_error' : null), scriptErrors, counts: count(rows), rows });
        });
        emitter.on('start', (_, event) => { run = event.run; });
        emitter.on('beforeRequest', (error, event) => {
            if (error) { interrupted = 'runner_error'; run.abort(true); return; }
            const id = /^PM-\d{2}/.exec(event.item.name)?.[0];
            if (!source.definitions.has(id) || sent.has(id)) stop('unexpected_collection_request');
            sent.set(id, verifyScope(base, event.request.method, event.request.url.toString()));
        });
        emitter.on('request', (error, event) => {
            if (event.request?.url?.toString().endsWith('/summary') ||
                /^PM-(7[5-9]|8[01])/.test(event.item.name)) summaryRequests++;
            if (error || gatewayStatuses.has(event.response?.code)) {
                interrupted = error ? 'transport_error' : 'access_or_gateway_error';
                run.abort(true);
            }
        });
        emitter.on('script', error => {
            if (error) { scriptErrors++; interrupted = 'script_error'; run.abort(true); }
        });
    });
}

function writeEvidence(data, token) {
    const content = JSON.stringify(data, null, 2) + '\n';
    if ((token && content.includes(token))
        || /lab\.mykucukkara\.com\/s\/[A-Za-z0-9._~-]+|-----BEGIN |Authorization:\s*Bearer /i.test(content)) {
        stop('evidence_contains_sensitive_data');
    }
    const complete = data.postman && !data.postman.interrupted && data.acceptance && !data.acceptance.interrupted;
    const directory = complete && !local
        ? path.join(root, 'docs', 'test-kanitlari')
        : path.join(root, 'target', 'asama-8');
    const name = local ? 'prova.json' : complete ? 'postman-canli-sonuclari.json' : 'canli-kosum-durumu.json';
    fs.mkdirSync(directory, { recursive: true });
    fs.writeFileSync(path.join(directory, name), content, 'utf8');
    process.stdout.write(JSON.stringify({
        mode, probe: data.probe.map(row => ({ http: row.actualHttp, transport: row.transportError,
            passed: row.assertions.length > 0 && row.assertions.every(test => test.passed) })),
        postman: data.postman && { ...data.postman.counts, skipped: data.postman.skipped,
            summaryRequests: data.postman.summaryRequests, interrupted: data.postman.interrupted },
        acceptance: data.acceptance && { ...data.acceptance.counts, interrupted: data.acceptance.interrupted }
    }) + '\n');
}

async function main() {
    const { base, token } = baseAddress();
    const stageRunner = path.join(root, 'target', 'asama-8', 'runner', 'node_modules', 'newman');
    const newmanDir = process.env.BIL002_NEWMAN_DIR
        || (fs.existsSync(stageRunner) ? stageRunner
            : path.join(root, 'target', 'asama-7', 'runner', 'node_modules', 'newman'));
    let newman;
    let newmanVersion;
    try {
        newman = require(newmanDir);
        newmanVersion = require(path.join(newmanDir, 'package.json')).version;
    } catch { stop('newman_dependency_missing'); }
    const source = loadCollection();
    let evidence = { mode, startedAt: new Date().toISOString(), sequentialDelayMs: delay, probe: [] };
    if (acceptanceOnly) {
        evidence = JSON.parse(fs.readFileSync(path.join(root, 'target', 'asama-8', 'canli-kosum-durumu.json'), 'utf8'));
        if (evidence.mode !== mode || evidence.postman?.collectionSha256Lf !== source.hash
            || evidence.postman?.interrupted || evidence.postman?.skipped.length
            || evidence.postman?.counts.responses !== source.definitions.size
            || evidence.acceptance?.interrupted !== 'acceptance_transport_or_access_error'
            || evidence.acceptance?.counts.responses !== 0 || evidence.previousAcceptanceAttempt) {
            stop('resumption_preconditions_unmet');
        }
        evidence.previousAcceptanceAttempt = evidence.acceptance;
        evidence.initialAttemptFinishedAt = evidence.finishedAt;
        evidence.acceptanceResumedAt = new Date().toISOString();
        delete evidence.acceptance;
    }

    let ready = false;
    for (let attempt = 0; attempt < 2; attempt++) {
        const probe = await request(base, 'GET', '/api/accounts', 200);
        const valid = probe.isJson && Array.isArray(probe.data);
        if (probe.row.actualHttp !== null) probe.row.assertions.push({ check: 'JSON account list', passed: valid });
        evidence.probe.push(probe.row);
        ready = probe.row.actualHttp === 200 && valid;
        if (ready || ![502, 504].includes(probe.row.actualHttp) || attempt === 1) break;
        await pause(15000);
    }
    if (ready) {
        if (!acceptanceOnly) evidence.postman = await collectionRun(base, newman, newmanVersion, source);
        if (!evidence.postman.interrupted && evidence.postman.rows.some(row =>
            row.endpoint === 'POST /api/accounts' && row.expectedHttp === 201 && row.actualHttp === 201
                && row.assertions.length === 2 && row.assertions.every(test => test.passed))) {
            const acceptance = await runAcceptance({
                request: async (...args) => { await pause(delay); return request(base, ...args); }
            });
            evidence.acceptance = { ...acceptance, counts: count(acceptance.rows) };
        }
    }
    evidence.finishedAt = new Date().toISOString();
    writeEvidence(evidence, token);
    if (!ready || evidence.postman?.interrupted || !evidence.acceptance || evidence.acceptance.interrupted) {
        process.exitCode = 2;
    } else if (evidence.postman.counts.failedAssertions || evidence.acceptance.counts.failedAssertions) {
        process.exitCode = 1;
    }
}

function fatal(error) {
    const message = local ? error?.stack : error?.safeCode;
    process.stderr.write((message || 'unexpected_runner_error') + '\n');
    process.exit(2);
}

process.on('uncaughtException', fatal);
main().catch(fatal);
