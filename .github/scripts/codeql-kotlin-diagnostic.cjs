/* SPDX-License-Identifier: AGPL-3.0-or-later */
/* Diagnostic draft only: no production changes and no scan output uploads. */
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const crypto = require('node:crypto');
const { spawnSync } = require('node:child_process');

const BASE = '7a9aa33eaa4b1411030b2c128770c29c8c83d37a';
const BLOB = '082003c8720609754a15116fc40ba947c6298cd5';
const BRANCH = 'ci/codeql-kotlin-extraction-diagnostic';
const CLI_VERSION = '2.27.7';
const IDS = ['org.jetbrains.kotlin.android', 'org.jetbrains.kotlin.plugin.compose'];
const DIAGNOSTIC_FILES = [
  '.github/scripts/codeql-kotlin-diagnostic.cjs',
  '.github/workflows/codeql-kotlin-compatibility-diagnostic.yml',
];

function prepare(source) {
  let transformed = source;
  for (const id of IDS) {
    const escaped = id.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
    const declaration = new RegExp(`^([ \\t]*id\\("${escaped}"\\) version ")([^"\\r\\n]+)(" apply false[ \\t]*)$`, 'gm');
    const matches = [...source.matchAll(declaration)];
    assert.equal(matches.length, 1, `Missing/ambiguous ${id} declaration`);
    assert.equal(matches[0][2], '2.5.0', `Unexpected ${id} declaration`);
    transformed = transformed.replace(declaration, (_, prefix, version, suffix) => prefix + '2.4.21' + suffix);
  }
  return transformed;
}

function blobHash(buffer) {
  return crypto.createHash('sha1').update(`blob ${buffer.length}\0`).update(buffer).digest('hex');
}

function validateEnvironment(env) {
  assert.equal(env.GITHUB_ACTIONS, 'true');
  assert.equal(env.GITHUB_EVENT_NAME, 'pull_request');
  assert.equal(env.GITHUB_REPOSITORY, 'AnkiQuest/Micro_Review_for_AnkiDroid');
  assert.equal(env.CODEQL_KOTLIN_SCAN_ONLY, '1');
  assert.equal(env.DIAGNOSTIC_BASE, BASE);
  assert.equal(env.DIAGNOSTIC_HEAD, BRANCH);
  assert.equal(env.CODEQL_VERSION, CLI_VERSION);
  assert.ok(path.isAbsolute(env.CODEQL_PATH));
  assert.ok(path.isAbsolute(env.RUNNER_TEMP));
  assert.ok(path.isAbsolute(env.GITHUB_WORKSPACE));
}

function validateChanges(changes) {
  assert.deepEqual([...changes].sort(), DIAGNOSTIC_FILES);
}

function extractionCount(bqrs) {
  const rows = bqrs['#select']?.tuples;
  assert.ok(Array.isArray(rows) && rows.length === 1 && rows[0].length === 1);
  const count = rows[0][0];
  assert.ok(Number.isSafeInteger(count) && count > 0, 'No Kotlin app-source methods extracted');
  return count;
}

function validateSarif(sarif) {
  assert.equal(sarif.version, '2.1.0');
  assert.ok(sarif.runs?.length > 0);
  for (const run of sarif.runs) {
    assert.equal(run.tool.driver.name, 'CodeQL');
    assert.ok(Array.isArray(run.results));
    assert.ok(run.tool.driver.rules?.length > 0 || run.tool.extensions?.some(extension => extension.rules?.length > 0));
    assert.ok(!run.invocations?.some(invocation => invocation.executionSuccessful === false));
  }
}

function command(exe, args, cwd, capture = false) {
  const result = spawnSync(exe, args, { cwd, encoding: 'utf8', stdio: capture ? ['ignore', 'pipe', 'inherit'] : 'inherit' });
  if (result.error) {
    throw result.error;
  }
  assert.equal(result.status, 0, `Command failed: ${path.basename(exe)} ${args[0]}`);
  return result.stdout;
}

function readJson(file) {
  return JSON.parse(fs.readFileSync(file, 'utf8'));
}

function runDiagnostic(env) {
  validateEnvironment(env);
  const root = env.GITHUB_WORKSPACE;
  const changes = command('git', ['diff', '--name-only', '-z', BASE, 'HEAD'], root, true).split('\0').filter(Boolean);
  validateChanges(changes);
  const gradle = path.join(root, 'build.gradle.kts');
  const original = fs.readFileSync(gradle);
  assert.equal(blobHash(original), BLOB);

  const temp = fs.mkdtempSync(path.join(env.RUNNER_TEMP, 'micro-codeql-diagnostic-'));
  const database = path.join(temp, 'db');
  const sarifFile = path.join(temp, 'scan.sarif');
  const probe = path.join(temp, 'probe');
  const bqrsFile = path.join(temp, 'probe.bqrs');
  const probeResult = path.join(temp, 'probe.json');
  const codeql = (args) => command(env.CODEQL_PATH, args, root);

  // The committed app and ordinary CI are untouched; restore the runner worktree afterward.
  fs.writeFileSync(gradle, prepare(original.toString('utf8')), 'utf8');
  try {
    codeql(['database', 'create', database, '--language=java-kotlin', `--source-root=${root}`, '--command=./gradlew --no-daemon --no-build-cache --rerun-tasks :app:assembleDebug']);
    codeql(['database', 'analyze', database, 'codeql/java-queries:codeql-suites/java-code-scanning.qls', '--format=sarifv2.1.0', `--output=${sarifFile}`]);
    validateSarif(readJson(sarifFile));

    // Verify that the Java/Kotlin database has real Kotlin app-source methods, not just Java or generated stubs.
    fs.mkdirSync(probe);
    fs.writeFileSync(path.join(probe, 'qlpack.yml'), 'name: ankiquest/diagnostic-probe\nversion: 0.0.1\ndependencies:\n  codeql/java-all: 9.3.6\n');
    fs.writeFileSync(path.join(probe, 'probe.ql'), 'import java\nfrom int n\nwhere n = count(Method m | m.fromSource() and m.getFile().getAbsolutePath().matches("%/app/src/main/%.kt"))\nselect n\n');
    codeql(['pack', 'install', probe]);
    codeql(['query', 'run', `--database=${database}`, `--output=${bqrsFile}`, path.join(probe, 'probe.ql')]);
    codeql(['bqrs', 'decode', '--format=json', `--output=${probeResult}`, bqrsFile]);
    const methods = extractionCount(readJson(probeResult));
    console.log(`CodeQL standard security suite completed; extracted ${methods} Kotlin app-source methods. No scan findings or databases uploaded.`);
  } finally {
    fs.writeFileSync(gradle, original);
    assert.equal(blobHash(fs.readFileSync(gradle)), BLOB);
  }
}

if (require.main === module) {
  runDiagnostic(process.env);
}

module.exports = { prepare, blobHash, validateEnvironment, validateChanges, extractionCount, validateSarif };
