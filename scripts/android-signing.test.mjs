// Throwaway keys in a temp dir. The end-to-end test needs sops, age, keytool and the
// Android SDK; NMCC_REQUIRE_SIGNING_TOOLS=1 (CI) turns its skip into a failure.
import assert from 'node:assert/strict'
import { spawnSync } from 'node:child_process'
import { generateKeyPairSync } from 'node:crypto'
import { existsSync, mkdirSync, mkdtempSync, readFileSync, rmSync, statSync, writeFileSync } from 'node:fs'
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

const PQ_SHAPED = `age1pq1${'q'.repeat(1952)}`

test('rekey accepts a post-quantum backup key only', () => withRoot((root) => {
  const result = signing(root, ['rekey', RECIPIENT])
  assert.equal(result.status, 1)
  assert.match(result.stderr, /age1pq1/)
  assert.match(signing(root, ['rekey', PQ_SHAPED]).stderr, /nothing to rekey/)
}))

test('play-export refuses an output inside the repository', () => withRoot((root) => {
  const input = join(root, 'input')
  writeFileSync(input, '')
  for (const dir of [root, join(import.meta.dirname, '..'), import.meta.dirname]) {
    const result = signing(root, ['play-export', input, input, join(dir, 'out.zip')])
    assert.equal(result.status, 1)
    assert.match(result.stderr, /inside the repository/)
  }
}))

const has = (command, args) => spawnSync(command, args).status === 0

const VERSION = readFileSync(join(import.meta.dirname, '../android/app/build.gradle.kts'), 'utf8')
  .match(/versionName = "([^"]+)"/)[1]

test('check-tag accepts only the tag of versionName', () => withRoot((root) => {
  assert.equal(signing(root, ['check-tag'], { GITHUB_REF: `refs/tags/v${VERSION}` }).status, 0)
  for (const ref of [`refs/heads/v${VERSION}`, `refs/tags/v${VERSION}-rc1`, '']) {
    const result = signing(root, ['check-tag'], { GITHUB_REF: ref })
    assert.equal(result.status, 1)
    assert.match(result.stderr, /does not match versionName/)
  }
}))

const noJdk = !(has('keytool', ['-help']) && has('jarsigner', ['-help']) && has('jar', ['--version']))
  && !process.env.NMCC_REQUIRE_SIGNING_TOOLS && 'keytool, jarsigner or jar missing'

test('ci-sign signs with the key of the environment and checks its certificate', { skip: noJdk }, () => withRoot((root) => {
  const password = 'throwaway-password'
  const keystore = join(root, 'upload.p12')
  const keytool = (...args) => spawnSync('keytool', [
    ...args, '-keystore', keystore, '-alias', 'upload', '-storepass', password,
  ], { encoding: 'utf8' })
  assert.equal(keytool('-genkeypair', '-storetype', 'PKCS12', '-keyalg', 'RSA', '-keysize', '2048', '-dname', 'CN=test').status, 0)
  const digest = keytool('-J-Duser.language=en', '-list', '-v').stdout
    .match(/SHA256: ((?:[0-9A-F]{2}:){31}[0-9A-F]{2})/)[1].replaceAll(':', '').toLowerCase()

  writeFileSync(join(root, 'entry'), 'x')
  const input = join(root, 'unsigned.aab')
  assert.equal(spawnSync('jar', ['--create', '--file', input, '-C', root, 'entry']).status, 0)
  const output = join(root, 'signed.aab')
  const env = {
    GITHUB_REF: `refs/tags/v${VERSION}`,
    NMCC_EXPECTED_CERT_SHA256: digest,
    ANDROID_UPLOAD_KEYSTORE_BASE64: readFileSync(keystore).toString('base64'),
    ANDROID_UPLOAD_STORE_PASSWORD: password,
    ANDROID_UPLOAD_KEY_ALIAS: 'upload',
    ANDROID_UPLOAD_KEY_PASSWORD: password,
  }

  const signed = signing(root, ['ci-sign', input, output], env)
  assert.equal(signed.status, 0, signed.stdout + signed.stderr)
  assert.ok(existsSync(output))
  assert.ok(!`${signed.stdout}${signed.stderr}`.includes(password))

  const wrong = signing(root, ['ci-sign', input, output], { ...env, NMCC_EXPECTED_CERT_SHA256: '0'.repeat(64) })
  assert.equal(wrong.status, 1)
  assert.match(wrong.stderr, /expected 0{64}/)
  assert.ok(!existsSync(output))
}))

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

test('rekey moves the secrets to post-quantum recipients, or changes nothing', { skip }, () => withRoot((root) => {
  const { secrets } = setUp(root)
  const config = join(root, '.sops.yaml')
  const keys = join(root, 'workstation.txt')
  const keygen = (...args) => spawnSync('age-keygen', args, { encoding: 'utf8' }).stdout
  const env = { SOPS_AGE_KEY_FILE: keys, XDG_CONFIG_HOME: root }
  const decrypt = (file) => spawnSync('sops', ['decrypt', secrets], {
    encoding: 'utf8',
    env: { ...process.env, ...env, SOPS_AGE_KEY_FILE: file },
  })
  const snapshot = () => [readFileSync(config, 'utf8'), readFileSync(secrets, 'utf8')]
  const plain = decrypt(keys).stdout

  const backup = join(root, 'backup-pq.txt')
  keygen('-pq', '-o', backup)
  const backupKey = keygen('-y', backup).trim()

  const noOwn = signing(root, ['rekey', backupKey], env)
  assert.match(noOwn.stderr, /no post-quantum key/)

  writeFileSync(keys, readFileSync(keys, 'utf8') + keygen('-pq'))
  const own = keygen('-y', keys).trim().split('\n')[1]

  // A second file that sops rejects, after the first one has been rekeyed.
  const broken = join(root, 'secrets/zz.sops.yaml')
  writeFileSync(broken, 'not: encrypted\n')
  const before = snapshot()
  assert.equal(signing(root, ['rekey', backupKey], env).status, 1)
  assert.deepEqual(snapshot(), before)
  rmSync(broken)

  const rekey = signing(root, ['rekey', backupKey], env)
  assert.equal(rekey.status, 0, rekey.stderr)
  assert.doesNotMatch(rekey.stdout + rekey.stderr, /AGE-SECRET-KEY/)
  assert.match(readFileSync(config, 'utf8'), new RegExp(`age: ${own},${backupKey}\n`))
  assert.doesNotMatch(readFileSync(secrets, 'utf8'), new RegExp(before[0].match(/age: (\w+)/)[1]))
  assert.equal(decrypt(keys).stdout, plain)
  assert.equal(decrypt(backup).stdout, plain)
  assert.notEqual(decrypt(join(root, 'backup.txt')).status, 0)
}))

// Stands for `java -jar pepk.jar`: records its arguments and stdin, then writes the output.
const FAKE_JAVA = `#!${process.execPath}
const fs = require('node:fs')
const argv = process.argv.slice(2)
const value = (name) => argv.find(a => a.startsWith(name + '=')).slice(name.length + 1)
const stdin = fs.readFileSync(0, 'utf8')
fs.writeFileSync(process.env.FAKE_LOG, JSON.stringify({ argv, stdin, keystore: fs.existsSync(value('--keystore')) }))
console.log('echo ' + stdin)
fs.writeFileSync(value('--output'), 'zip')
process.exit(Number(process.env.FAKE_STATUS || 0))
`

test('play-export feeds PEPK on stdin and removes the plaintext key', { skip }, () => withRoot((root) => {
  const { backupOnly } = setUp(root)
  const outside = mkdtempSync(join(tmpdir(), 'nmcc-export-test-'))
  try {
    writeFileSync(join(root, 'java'), FAKE_JAVA, { mode: 0o755 })
    const input = join(root, 'input')
    writeFileSync(input, '')
    const log = join(root, 'log.json')
    const out = join(outside, 'out.zip')
    const env = { ...backupOnly, FAKE_LOG: log, PATH: `${root}:${process.env.PATH}` }

    for (const status of ['1', '0']) {
      const result = signing(root, ['play-export', input, input, out], { ...env, FAKE_STATUS: status })
      assert.equal(result.status, Number(status), result.stderr)
      const { argv, stdin, keystore } = JSON.parse(readFileSync(log, 'utf8'))
      const password = stdin.split('\n')[0]
      assert.ok(password.length > 20 && keystore)
      assert.ok(!`${argv.join(' ')}${result.stdout}${result.stderr}`.includes(password))
      assert.ok(argv.includes('--alias=nmcc'))
      const path = argv.find(a => a.startsWith('--keystore=')).slice('--keystore='.length)
      assert.ok(!existsSync(path))
      assert.equal(existsSync(out), status === '0')
    }
  }
  finally {
    rmSync(outside, { recursive: true, force: true })
  }
}))

// Optional: NMCC_PEPK_JAR=<Google's pepk.jar> checks the real tool reads the passwords on stdin.
const pepk = process.env.NMCC_PEPK_JAR
test('the real PEPK exports a throwaway key', { skip: skip || (!pepk && 'NMCC_PEPK_JAR unset') }, () => withRoot((root) => {
  const { backupOnly } = setUp(root)
  const outside = mkdtempSync(join(tmpdir(), 'nmcc-export-test-'))
  try {
    const pem = join(root, 'public.pem')
    const { publicKey } = generateKeyPairSync('rsa', { modulusLength: 4096 })
    writeFileSync(pem, publicKey.export({ type: 'spki', format: 'pem' }))
    const out = join(outside, 'out.zip')
    const result = signing(root, ['play-export', pem, pepk, out], backupOnly)
    assert.equal(result.status, 0, result.stdout + result.stderr)
    assert.ok(statSync(out).size > 1000)
  }
  finally {
    rmSync(outside, { recursive: true, force: true })
  }
}))

test('post-quantum age keys encrypt and decrypt', { skip }, () => withRoot((root) => {
  const { secrets, backupOnly } = setUp(root, ['-pq'])
  const decrypt = spawnSync('sops', ['decrypt', secrets], { env: { ...process.env, ...backupOnly } })
  assert.equal(decrypt.status, 0, String(decrypt.stderr))
}))
