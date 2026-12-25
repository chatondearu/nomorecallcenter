// Throwaway keys in a temp dir. The end-to-end test needs sops, age, keytool and the
// Android SDK; NMCC_REQUIRE_SIGNING_TOOLS=1 (CI) turns its skip into a failure.
import assert from 'node:assert/strict'
import { spawnSync } from 'node:child_process'
import { mkdirSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
import { test } from 'node:test'

const SCRIPT = join(import.meta.dirname, 'android-signing.mjs')
const RECIPIENT = `age1${'q'.repeat(58)}`

function signing(root, args, env = {}) {
  return spawnSync(process.execPath, [SCRIPT, ...args], {
    encoding: 'utf8',
    env: { ...process.env, NMCC_SIGNING_ROOT: root, ...env },
  })
}

function withRoot(callback) {
  const root = mkdtempSync(join(tmpdir(), 'nmcc-signing-test-'))
  try {
    callback(root)
  }
  finally {
    rmSync(root, { recursive: true, force: true })
  }
}

test('release without the secrets file fails', () => withRoot((root) => {
  const result = signing(root, ['release'])
  assert.equal(result.status, 1)
  assert.match(result.stderr, /no signed release/)
}))

test('the Play commands need the secrets file', () => withRoot((root) => {
  for (const [command, message] of [['bundle', /no signed release/], ['upload-key', /run setup first/]]) {
    const result = signing(root, [command])
    assert.equal(result.status, 1)
    assert.match(result.stderr, message)
  }
}))

test('setup never overwrites a secrets file', () => withRoot((root) => {
  mkdirSync(join(root, 'secrets'))
  const secrets = join(root, 'secrets/android-signing.sops.yaml')
  writeFileSync(secrets, 'kept')
  const result = signing(root, ['setup', RECIPIENT])
  assert.equal(result.status, 1)
  assert.match(result.stderr, /not overwriting/)
  assert.equal(readFileSync(secrets, 'utf8'), 'kept')
}))

const has = (command, args) => spawnSync(command, args).status === 0
const ready = has('sops', ['--version']) && has('age-keygen', ['--version'])
  && has('keytool', ['-help']) && Boolean(process.env.ANDROID_HOME)
const skip = !ready && !process.env.NMCC_REQUIRE_SIGNING_TOOLS && 'sops, age, keytool or ANDROID_HOME missing'

/** Two new keys and a `setup` run with them. */
function setUp(root, keygenArgs = []) {
  const newKey = (name) => {
    const file = join(root, name)
    assert.equal(spawnSync('age-keygen', [...keygenArgs, '-o', file]).status, 0)
    return { file, recipient: spawnSync('age-keygen', ['-y', file], { encoding: 'utf8' }).stdout.trim() }
  }
  const workstation = newKey('workstation.txt')
  const backup = newKey('backup.txt')

  const setup = signing(root, ['setup', backup.recipient], { SOPS_AGE_KEY_FILE: workstation.file })
  assert.equal(setup.status, 0, setup.stderr)
  const secrets = join(root, 'secrets/android-signing.sops.yaml')
  assert.match(readFileSync(secrets, 'utf8'), /keystore_base64: ENC\[/)
  assert.match(readFileSync(secrets, 'utf8'), /store_password: ENC\[/)
  // XDG_CONFIG_HOME hides the default keys.txt, which sops reads as well.
  return { secrets, backupOnly: { SOPS_AGE_KEY_FILE: backup.file, XDG_CONFIG_HOME: root } }
}

test('setup then release signs the APK, readable with the backup key too', { skip }, () => withRoot((root) => {
  const { backupOnly } = setUp(root)
  const release = signing(root, ['release'], backupOnly)
  assert.equal(release.status, 0, release.stdout + release.stderr)
  assert.match(release.stdout, /Certificate SHA-256: [0-9a-f]{64}/)
}))

test('bundle signs the AAB with the upload key, the app key is kept', { skip }, () => withRoot((root) => {
  const { secrets, backupOnly } = setUp(root)
  const decrypt = () => JSON.parse(spawnSync('sops', ['decrypt', '--output-type', 'json', secrets], {
    encoding: 'utf8',
    env: { ...process.env, ...backupOnly },
  }).stdout)
  const { keystore_base64: appKey } = decrypt()

  const without = signing(root, ['bundle'], backupOnly)
  assert.equal(without.status, 1)
  assert.match(without.stderr, /no upload key/)

  const added = signing(root, ['upload-key'], backupOnly)
  assert.equal(added.status, 0, added.stderr)
  assert.equal(decrypt().keystore_base64, appKey)
  assert.notEqual(decrypt().upload_keystore_base64, appKey)
  const again = signing(root, ['upload-key'], backupOnly)
  assert.match(again.stderr, /already has an upload key/)

  const bundle = signing(root, ['bundle'], backupOnly)
  assert.equal(bundle.status, 0, bundle.stdout + bundle.stderr)
  const upload = bundle.stdout.match(/Upload certificate SHA-256: ([0-9a-f]{64})/)?.[1]
  assert.ok(upload, bundle.stdout)
  const release = signing(root, ['release'], backupOnly)
  assert.equal(release.status, 0, release.stdout + release.stderr)
  assert.doesNotMatch(release.stdout, new RegExp(upload))
}))

test('post-quantum age keys encrypt and decrypt', { skip }, () => withRoot((root) => {
  const { secrets, backupOnly } = setUp(root, ['-pq'])
  const decrypt = spawnSync('sops', ['decrypt', secrets], { env: { ...process.env, ...backupOnly } })
  assert.equal(decrypt.status, 0, String(decrypt.stderr))
}))
