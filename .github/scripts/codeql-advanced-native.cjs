/* SPDX-License-Identifier: AGPL-3.0-or-later */
/* Local native analysis; this script never uploads scan results or databases. */
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const crypto = require('node:crypto');
const { spawnSync } = require('node:child_process');
const manifest = require('./codeql-advanced-query-manifest.json');

const REPO = 'AnkiQuest/Micro_Review_for_AnkiDroid';
const BASE = '7a9aa33eaa4b1411030b2c128770c29c8c83d37a';
const BRANCH = 'ci/codeql-non-jvm-preflight';
const CLI_VERSION = '2.27.7';
const IDS = ['org.jetbrains.kotlin.android', 'org.jetbrains.kotlin.plugin.compose'];
const PREFLIGHT_FILES = [
  '.github/scripts/codeql-advanced-native.cjs',
  '.github/scripts/codeql-advanced-query-manifest.json',
  '.github/workflows/codeql-non-jvm-preflight.yml',
];

function prepare(source) {
  let transformed = source;
  for (const id of IDS) {
    const escaped = id.replaceAll('.', '\\.');
    const declaration = new RegExp(`^([ \\t]*id\\("${escaped}"\\) version ")([^"\\r\\n]+)(" apply false[ \\t]*)$`, 'gm');
    const matches = [...source.matchAll(declaration)];
    assert.equal(matches.length, 1, `Missing/ambiguous ${id} declaration`);
    assert.equal(matches[0][2], '2.5.0', `Unexpected ${id} declaration`);
    transformed = transformed.replace(declaration, (_, prefix, version, suffix) => prefix + '2.4.21' + suffix);
  }
  return transformed;
}

function digest(buffer) {
  return crypto.createHash('sha256').update(buffer).digest('hex');
}

function validateEnvironment(env) {
  assert.equal(env.GITHUB_ACTIONS, 'true');
  assert.equal(env.GITHUB_REPOSITORY, REPO);
  assert.equal(env.CODEQL_VERSION, CLI_VERSION);
  assert.ok(path.isAbsolute(env.CODEQL_PATH));
  assert.ok(path.isAbsolute(env.RUNNER_TEMP));
  assert.ok(path.isAbsolute(env.GITHUB_WORKSPACE));
  assert.ok(/^[0-9a-f]{40}$/.test(env.GITHUB_SHA));
  assert.ok(Object.hasOwn(manifest, env.CODEQL_SCAN_LANGUAGE));
  assert.ok(['0', '1'].includes(env.CODEQL_PREFLIGHT));
  if (env.CODEQL_PREFLIGHT === '1') {
    assert.equal(env.GITHUB_EVENT_NAME, 'pull_request');
    assert.equal(env.DIAGNOSTIC_BASE, BASE);
    assert.equal(env.DIAGNOSTIC_HEAD, BRANCH);
    assert.ok(['python', 'actions'].includes(env.CODEQL_SCAN_LANGUAGE));
  } else {
    assert.ok(['pull_request', 'push', 'schedule', 'workflow_dispatch'].includes(env.GITHUB_EVENT_NAME));
  }
}

function validateChanges(changes) {
  assert.deepEqual([...changes].sort(), PREFLIGHT_FILES);
}

function validateSarif(sarif, language) {
  assert.equal(sarif.version, '2.1.0');
  assert.ok(sarif.runs?.length > 0);
  for (const run of sarif.runs) {
    assert.equal(run.tool.driver.name, 'CodeQL');
    assert.ok(Array.isArray(run.results));
    assert.ok(run.tool.driver.rules?.length > 0 || run.tool.extensions?.some(extension => extension.rules?.length > 0));
    assert.ok(!run.invocations?.some(invocation => invocation.executionSuccessful === false));
    assert.ok(run.automationDetails?.id?.startsWith(`/language:${language}`), 'Missing intended SARIF category');
  }
}

function command(exe, args, cwd, capture = false) {
  const result = spawnSync(exe, args, { cwd, encoding: 'utf8', stdio: capture ? ['ignore', 'pipe', 'inherit'] : 'inherit' });
  if (result.error) throw result.error;
  assert.equal(result.status, 0, `Command failed: ${path.basename(exe)} ${args[0]}`);
  return result.stdout;
}

function readJson(file) {
  return JSON.parse(fs.readFileSync(file, 'utf8'));
}

function listBqrs(dir, prefix = '') {
  return fs.readdirSync(dir, { withFileTypes: true }).flatMap(entry => {
    const relative = prefix + entry.name;
    if (entry.isDirectory()) return listBqrs(path.join(dir, entry.name), relative + '/');
    return entry.isFile() && entry.name.endsWith('.bqrs') ? [relative] : [];
  });
}

function verifySuite(database, language) {
  const scan = manifest[language];
  const results = path.join(database, 'results', 'codeql', scan.pack);
  assert.deepEqual(listBqrs(results).sort(), [...scan.paths].sort(),
    `Mismatch in exact ${language} security-suite query set`);
  console.log(`Matched all ${scan.paths.length} standard suite queries for ${language}; pack ${scan.pack}@${scan.version}.`);
  return path.join(results, scan.extractionDiagnostic);
}

function containsSource(value, target) {
  if (typeof value === 'string') {
    // CodeQL may return a path, a file URI, or a location URL with line/column information.
    const normalized = value.replaceAll('\\', '/');
    return normalized === target || normalized.endsWith('/' + target) ||
      normalized.includes('/' + target + ':') || normalized.includes('/' + target + '#');
  }
  if (Array.isArray(value)) return value.some(item => containsSource(item, target));
  if (value && typeof value === 'object') return Object.values(value).some(item => containsSource(item, target));
  return false;
}

function javaProbe(codeql, database, temp) {
  const probe = path.join(temp, 'probe');
  const bqrsFile = path.join(temp, 'probe.bqrs');
  const probeResult = path.join(temp, 'probe.json');
  fs.mkdirSync(probe);
  fs.writeFileSync(path.join(probe, 'qlpack.yml'), 'name: ankiquest/diagnostic-probe\nversion: 0.0.1\ndependencies:\n  codeql/java-all: 9.3.6\n');
  fs.writeFileSync(path.join(probe, 'probe.ql'), 'import java\nfrom int n\nwhere n = count(Method m | m.fromSource() and m.getFile().getAbsolutePath().matches("%/app/src/main/%.kt"))\nselect n\n');
  codeql(['pack', 'install', probe]);
  codeql(['query', 'run', `--database=${database}`, `--output=${bqrsFile}`, path.join(probe, 'probe.ql')]);
  codeql(['bqrs', 'decode', '--format=json', `--output=${probeResult}`, bqrsFile]);
  const rows = readJson(probeResult)['#select']?.tuples;
  assert.ok(Array.isArray(rows) && rows.length === 1 && rows[0].length === 1);
  const methods = rows[0][0];
  assert.ok(Number.isSafeInteger(methods) && methods > 0, 'No Kotlin app-source methods extracted');
  console.log(`Extracted ${methods} Kotlin application-source methods.`);
}

function runNative(env) {
  validateEnvironment(env);
  const root = env.GITHUB_WORKSPACE;
  const language = env.CODEQL_SCAN_LANGUAGE;
  const scan = manifest[language];
  assert.equal(command('git', ['rev-parse', 'HEAD'], root, true).trim(), env.GITHUB_SHA);
  if (env.CODEQL_PREFLIGHT === '1') {
    validateChanges(command('git', ['diff', '--name-only', '-z', BASE, 'HEAD'], root, true).split('\0').filter(Boolean));
  }
  const analysisRoot = path.join(env.RUNNER_TEMP, 'micro-codeql-analysis');
  fs.mkdirSync(analysisRoot, { recursive: true });
  const temp = path.join(analysisRoot, language);
  fs.mkdirSync(temp, { recursive: false });
  const database = path.join(temp, 'db');
  const sarifFile = path.join(temp, 'scan.sarif');
  const codeql = (args) => command(env.CODEQL_PATH, args, root);

  const analyze = () => {
    const suite = `codeql/${scan.pack}@${scan.version}:codeql-suites/${scan.suite}.qls`;
    codeql(['database', 'analyze', database, suite, '--format=sarifv2.1.0',
      `--output=${sarifFile}`, `--sarif-category=/language:${language}`, '--sublanguage-file-coverage']);
    validateSarif(readJson(sarifFile), language);
    const diagnostic = verifySuite(database, language);
    if (language === 'java-kotlin') {
      javaProbe(codeql, database, temp);
    } else {
      const extraction = path.join(temp, 'extraction.json');
      codeql(['bqrs', 'decode', '--format=json', '--entities=all', `--output=${extraction}`, diagnostic]);
      assert.ok(containsSource(readJson(extraction), scan.requiredExtractedPath),
        `Expected repository source was not extracted: ${scan.requiredExtractedPath}`);
      console.log(`Confirmed extraction of ${scan.requiredExtractedPath}.`);
    }
  };
  if (language === 'java-kotlin') {
    const gradle = path.join(root, 'build.gradle.kts');
    const original = fs.readFileSync(gradle);
    const before = digest(original);
    // Scope the workaround to the scanner's ephemeral checkout; never commit this change.
    fs.writeFileSync(gradle, prepare(original.toString('utf8')), 'utf8');
    try {
      codeql(['database', 'create', database, '--language=java-kotlin', `--source-root=${root}`,
        '--command=./gradlew --no-daemon --no-build-cache --rerun-tasks :app:assembleDebug', '--sublanguage-file-coverage']);
      analyze();
    } finally {
      fs.writeFileSync(gradle, original);
      assert.equal(digest(fs.readFileSync(gradle)), before);
    }
  } else {
    // These are the default setup's no-build init/trace/finalize commands, without overlay reuse.
    // Each run creates a complete fresh database from the checkout.
    codeql(['database', 'init', database, `--language=${language}`, `--source-root=${root}`,
      '--build-mode=none', '--calculate-language-specific-baseline', '--sublanguage-file-coverage', '--extractor-include-aliases']);
    codeql(['database', 'trace-command', '--use-build-mode', '--working-dir', root, database]);
    codeql(['database', 'finalize', '--finalize-dataset', '--threads=4', database]);
    analyze();
  }
  assert.equal(command('git', ['diff', '--name-only', '-z'], root, true), '', 'Tracked source must be restored');
  console.log(`Native ${language} scan produced validated local SARIF; script performed no upload.`);
}

if (require.main === module) runNative(process.env);
module.exports = { prepare, validateEnvironment, validateChanges, validateSarif, containsSource, listBqrs, verifySuite };
