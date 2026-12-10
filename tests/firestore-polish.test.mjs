import assert from 'node:assert/strict';
import { randomUUID } from 'node:crypto';
import test from 'node:test';

const host = process.env.FIRESTORE_EMULATOR_HOST ?? '127.0.0.1:8191';
if (!/^(localhost|127\.0\.0\.1):\d+$/.test(host)) throw new Error('Use a local Firestore emulator.');
const project = 'demo-ekho';
const database = `projects/${project}/databases/(default)/documents`;
const base = `http://${host}/v1/${database}`;
const id = randomUUID();
const owner = `owner-${id}`;
const follower = `follower-${id}`;
const stranger = `stranger-${id}`;
const poll = `poll-${id}`;

function token(uid) {
    const encode = value => Buffer.from(JSON.stringify(value)).toString('base64url');
    const now = Math.floor(Date.now() / 1000);
    const claims = {
        sub: uid, user_id: uid, aud: project, iss: `https://securetoken.google.com/${project}`,
        iat: now, exp: now + 3600, auth_time: now, firebase: { sign_in_provider: 'custom' },
    };
    return `${encode({ alg: 'none', typ: 'JWT' })}.${encode(claims)}.`;
}

async function request(path, { uid, admin = false, method = 'GET', fields, body } = {}) {
    const auth = admin ? 'owner' : uid && token(uid);
    return fetch(path.startsWith(':') ? base + path : base + '/' + path, {
        method,
        headers: { 'Content-Type': 'application/json', ...(auth && { Authorization: 'Bearer ' + auth }) },
        body: JSON.stringify(fields ? { fields } : body),
    });
}

async function expectStatus(expected, path, options) {
    const response = await request(path, options);
    const body = await response.text();
    assert.equal(response.status, expected, `${options?.method ?? 'GET'} ${path}: ${body}`);
    return JSON.parse(body);
}

const string = stringValue => ({ stringValue });
const boolean = booleanValue => ({ booleanValue });
const integer = value => ({ integerValue: String(value) });
const timestamp = value => ({ timestampValue: new Date(value).toISOString() });
const seed = (path, fields) => expectStatus(200, path, { admin: true, method: 'PATCH', fields });

test('verification poll records and photos follow the post audience', async () => {
    await seed(`posts/${poll}`, { userId: string(owner), isPublic: boolean(false) });
    await seed(`polls/${poll}`, { ownerId: string(owner), status: string('open') });
    await seed(`polls/${poll}/photos/0`, { data: { bytesValue: 'AA==' } });
    await seed(`follows/${follower}_${owner}`, { followerId: string(follower), followingId: string(owner) });
    for (const path of [`polls/${poll}`, `polls/${poll}/photos/0`]) {
        await expectStatus(200, path, { uid: owner });
        await expectStatus(200, path, { uid: follower });
        await expectStatus(403, path, { uid: stranger });
    }
    await seed(`posts/${poll}`, { userId: string(owner), isPublic: boolean(true) });
    await expectStatus(200, `polls/${poll}/photos/0`, { uid: stranger });
});

test('leaderboard exposes the score and protects wallet data and score integrity', async () => {
    const wallet = `gamification/${owner}`;
    const score = `tokenLeaderboard/${owner}`;
    await seed(wallet, { balance: integer(12), lastSpinId: string('private') });
    await expectStatus(403, wallet, { uid: stranger });
    await expectStatus(403, score, { uid: owner, method: 'PATCH', fields: { balance: integer(13) } });
    await expectStatus(200, score, { uid: owner, method: 'PATCH', fields: { balance: integer(12) } });
    const document = await expectStatus(200, score, { uid: stranger });
    assert.deepEqual(document.fields, { balance: integer(12) });
    const result = await expectStatus(200, ':runQuery', {
        uid: stranger, method: 'POST',
        body: { structuredQuery: { from: [{ collectionId: 'tokenLeaderboard' }], orderBy: [{ field: { fieldPath: 'balance' }, direction: 'DESCENDING' }], limit: 10 } },
    });
    assert.ok(result.some(row => row.document?.name === `${database}/${score}`));
});

test('expired public pin photos are denied to visitors', async () => {
    const path = `pins/pin-${id}`;
    const fields = { ownerId: string(owner), visibility: string('PUBLIC') };
    await seed(path, { ...fields, expiresAt: timestamp(Date.now() + 3600000) });
    await seed(path + '/photo/0', { data: { bytesValue: 'AA==' } });
    await expectStatus(200, path + '/photo/0', { uid: stranger });
    await seed(path, { ...fields, expiresAt: timestamp(Date.now() - 3600000) });
    await expectStatus(403, path, { uid: stranger });
    await expectStatus(403, path + '/photo/0', { uid: stranger });
    await expectStatus(200, path + '/photo/0', { uid: owner });
});

test('verification feed queries discover public posts without listing private polls', async () => {
    const id = 'feed-' + randomUUID();
    await seed('follows/' + follower + '_' + owner, { followerId: string(follower), followingId: string(owner) });
    await seed('posts/public-' + id, { userId: string(owner), isPublic: boolean(true), type: string('verification'), createdAt: timestamp(Date.now()) });
    await seed('posts/private-' + id, { userId: string(owner), isPublic: boolean(false), type: string('verification'), createdAt: timestamp(Date.now()) });

    const field = (fieldPath, op, value) => ({ fieldFilter: { field: { fieldPath }, op, value } });
    const query = async filters => expectStatus(200, ':runQuery', {
        uid: follower,
        method: 'POST',
        body: { structuredQuery: {
            from: [{ collectionId: 'posts' }],
            where: { compositeFilter: { op: 'AND', filters: [
                ...filters,
                field('type', 'EQUAL', string('verification')),
                field('createdAt', 'GREATER_THAN_OR_EQUAL', timestamp(Date.now() - 86400000)),
            ] } },
            orderBy: [{ field: { fieldPath: 'createdAt' }, direction: 'DESCENDING' }],
        } },
    });
    const publicResults = await query([field('isPublic', 'EQUAL', boolean(true))]);
    assert.ok(publicResults.some(row => row.document?.name.endsWith('public-' + id)));
    assert.ok(!publicResults.some(row => row.document?.name.endsWith('private-' + id)));

    const followedResults = await query([field('userId', 'IN', { arrayValue: { values: [string(owner)] } })]);
    assert.ok(followedResults.some(row => row.document?.name.endsWith('private-' + id)));
    await expectStatus(403, 'polls', { uid: stranger });
});

test('privacy sync can converge across batches and rejects stale visibility writes', async () => {
    const uid = 'privacy-' + randomUUID();
    const observer = { uid: stranger };
    const profile = 'users/' + uid;
    const posts = Array.from({ length: 501 }, (_, i) => 'posts/' + uid + '-' + i);
    const publicFields = { userId: string(uid), isPublic: boolean(true) };
    const write = (path, fields, mask) => ({
        update: { name: database + '/' + path, fields },
        ...(mask && { updateMask: { fieldPaths: mask } }),
    });
    const commit = (writes, auth) => expectStatus(200, ':commit', {
        ...auth, method: 'POST', body: { writes },
    });

    await seed(profile, { username: string('Explorer'), isPrivate: boolean(false) });
    for (let i = 0; i < posts.length; i += 100) {
        await commit(posts.slice(i, i + 100).map(path => write(path, publicFields)), { admin: true });
    }
    await expectStatus(200, posts.at(-1), observer);
    await commit([write(profile, { isPrivate: boolean(true), privacySyncPending: boolean(true) },
        ['isPrivate', 'privacySyncPending'])], { uid });

    await expectStatus(403, 'posts/' + uid + '-new', { uid, method: 'PATCH', fields: publicFields });
    await expectStatus(200, 'posts/' + uid + '-new', {
        uid, method: 'PATCH', fields: { ...publicFields, isPublic: boolean(false) },
    });
    for (let i = 0; i < posts.length; i += 100) {
        await commit(posts.slice(i, i + 100).map(path => write(path, { isPublic: boolean(false) }, ['isPublic'])), { uid });
    }
    await commit([write(profile, { privacySyncPending: boolean(false) }, ['privacySyncPending'])], { uid });
    await expectStatus(403, posts[0], observer);
    await expectStatus(403, posts.at(-1), observer);
    await expectStatus(200, posts.at(-1), { uid });
});

test('friends-only trails use the approved follow relationship', async () => {
    const trail = 'trails/friends-' + randomUUID();
    await seed(trail, { ownerId: string(owner), visibility: string('friends') });
    await seed('follows/' + follower + '_' + owner, { followerId: string(follower), followingId: string(owner) });
    await expectStatus(200, trail, { uid: follower });
    await expectStatus(403, trail, { uid: stranger });
    const results = await expectStatus(200, ':runQuery', {
        uid: follower, method: 'POST',
        body: { structuredQuery: {
            from: [{ collectionId: 'trails' }],
            where: { compositeFilter: { op: 'AND', filters: [
                { fieldFilter: { field: { fieldPath: 'visibility' }, op: 'EQUAL', value: string('friends') } },
                { fieldFilter: { field: { fieldPath: 'ownerId' }, op: 'IN', value: { arrayValue: { values: [string(owner)] } } } },
            ] } },
        } },
    });
    assert.ok(results.some(row => row.document?.name.endsWith(trail)));
});
