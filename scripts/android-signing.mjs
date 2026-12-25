// Android release signing (ADR-015): `setup <backup-age-public-key>` once, then `release`
// (GitHub APK, app signing key). For Google Play, `upload-key` once, then `bundle` (AAB).
// No secret is ever printed or passed in argv; plaintext only lives in a private temp dir.
import { spawnSync } from 'node:child_process'
import { randomBytes } from 'node:crypto'
import { existsSync, mkdirSync, mkdtempSync, readdirSync, readFileSync, realpathSync, renameSync, rmSync, writeFileSync } from 'node:fs'
import { homedir, tmpdir } from 'node:os'
import { join } from 'node:path'

const REPO = join(import.meta.dirname, '..')
// NMCC_SIGNING_ROOT: the tests keep their throwaway secrets out of the repository.
const ROOT = realpathSync(process.env.NMCC_SIGNING_ROOT || REPO)
const SECRETS = 'secrets/android-signing.sops.yaml'
// `prefix` names the entries of each key in the secrets file.
const APP_KEY = { alias: 'nmcc', prefix: '', name: 'No More Call Center' }
const UPLOAD_KEY = { alias: 'upload', prefix: 'upload_', name: 'No More Call Center upload' }
// X25519 (`age1…`) or post-quantum (`age1pq1…`, the `age-keygen` default since age 1.4).
const AGE_RECIPIENT = /^age1(?:[02-9ac-hj-np-z]{58}|pq1[02-9ac-hj-np-z]{1952})$/

const keyFile = process.env.SOPS_AGE_KEY_FILE || join(homedir(), '.config/sops/age/keys.txt')
// sops looks elsewhere by default on macOS: give it the same file everywhere.
if (existsSync(keyFile)) process.env.SOPS_AGE_KEY_FILE = keyFile

/** Runs a tool; returns its stdout unless `stdio` sends it to the terminal. */
function run(command, args, options = {}) {
  const result = spawnSync(command, args, {
    cwd: ROOT,
    encoding: 'utf8',
    stdio: ['ignore', 'pipe', 'inherit'],
    ...options,
  })
  if (result.error?.code === 'ENOENT') throw new Error(`${command} not found: run inside \`nix develop\``)
  if (result.error) throw result.error
  if (result.status !== 0) throw new Error(`${command} failed (${result.signal ?? `exit ${result.status}`})`)
  return result.stdout
}

function withPrivateDir(callback) {
  // With a handler, Ctrl-C stops the child and lets `finally` remove the plaintext.
  for (const signal of ['SIGINT', 'SIGTERM', 'SIGHUP']) process.on(signal, () => {})
  const dir = mkdtempSync(join(process.env.XDG_RUNTIME_DIR || tmpdir(), 'nmcc-signing-'))
  try {
    return callback(dir)
  }
  finally {
    rmSync(dir, { recursive: true, force: true })
  }
}

/** A new key, as the entries the secrets file holds for it. */
function newKey(dir, { alias, prefix, name }) {
  const keystore = join(dir, `${alias}.p12`)
  const password = randomBytes(32).toString('base64url')
  run('keytool', [
    '-genkeypair', '-keystore', keystore, '-storetype', 'PKCS12', '-alias', alias,
    '-keyalg', 'RSA', '-keysize', '4096', '-validity', '10950',
    '-dname', `CN=${name}`, '-storepass:env', 'NMCC_STORE_PASSWORD',
  ], { env: { ...process.env, NMCC_STORE_PASSWORD: password } })

  // PKCS12 has one password for the store and the key.
  return {
    [`${prefix}keystore_base64`]: readFileSync(keystore).toString('base64'),
    [`${prefix}store_password`]: password,
    [`${prefix}key_alias`]: alias,
    [`${prefix}key_password`]: password,
  }
}

function encrypt(dir, config, entries) {
  const plain = join(dir, 'plain.yaml')
  writeFileSync(plain, Object.entries(entries)
    .map(([key, value]) => `${key}: ${JSON.stringify(value)}\n`).join(''), { mode: 0o600 })
  return run('sops', [
    '--config', config, 'encrypt', '--filename-override', SECRETS,
    '--input-type', 'yaml', '--output-type', 'yaml', plain,
  ])
}

const decrypt = (file) => JSON.parse(run('sops', ['decrypt', '--output-type', 'json', file]))

function setup(backup) {
  const secrets = join(ROOT, SECRETS)
  const config = join(ROOT, '.sops.yaml')
  for (const file of [secrets, config]) {
    if (existsSync(file)) throw new Error(`${file} already exists, not overwriting it`)
  }
  if (!AGE_RECIPIENT.test(backup ?? '')) {
    throw new Error('usage: pnpm android:signing:setup <backup age public key, age1...>')
  }
  if (!existsSync(keyFile)) throw new Error(`no age key at ${keyFile}: age-keygen -o ${keyFile}`)
  const own = run('age-keygen', ['-y', keyFile]).trim().split('\n')
  if (own.length !== 1) throw new Error(`${keyFile} holds ${own.length} keys: set SOPS_AGE_KEY_FILE to a file with one`)
  if (own[0] === backup) throw new Error('the backup key must differ from the workstation key')

  let created = false
  withPrivateDir((dir) => {
    const entries = newKey(dir, APP_KEY)
    try {
      writeFileSync(config, `creation_rules:\n  - path_regex: ^secrets/.*\\.sops\\.yaml$\n    age: ${own[0]},${backup}\n`, { flag: 'wx' })
      created = true
      const encrypted = encrypt(dir, config, entries)
      mkdirSync(join(ROOT, 'secrets'), { recursive: true })
      writeFileSync(secrets, encrypted, { flag: 'wx' })
      // A file this workstation cannot read back is worthless: fail now, not at release time.
      decrypt(secrets)
    }
    catch (error) {
      if (created) {
        rmSync(config, { force: true })
        rmSync(secrets, { force: true })
      }
      throw error
    }
  })

  console.log(`Wrote .sops.yaml and ${SECRETS}`)
  console.log(`Recipients:\n  ${own[0]} (this workstation)\n  ${backup} (backup)`)
  console.log('Commit both files.')
}

function uploadKey() {
  const secrets = join(ROOT, SECRETS)
  if (!existsSync(secrets)) throw new Error(`${secrets} is missing: run setup first (doc/android-release.md)`)

  // Written aside and read back first: the file also holds the app signing key.
  const next = join(ROOT, 'secrets/android-signing.next.sops.yaml')
  withPrivateDir((dir) => {
    const data = decrypt(secrets)
    if (data.upload_keystore_base64) throw new Error(`${SECRETS} already has an upload key, not overwriting it`)
    try {
      writeFileSync(next, encrypt(dir, join(ROOT, '.sops.yaml'), { ...data, ...newKey(dir, UPLOAD_KEY) }))
      decrypt(next)
      renameSync(next, secrets)
    }
    finally {
      rmSync(next, { force: true })
    }
  })

  console.log(`Added an upload key to ${SECRETS}`)
  console.log('Commit the file.')
}

function findApksigner() {
  const sdk = process.env.ANDROID_HOME || process.env.ANDROID_SDK_ROOT
  const tools = sdk && join(sdk, 'build-tools')
  const version = tools && existsSync(tools)
    && readdirSync(tools).sort((a, b) => a.localeCompare(b, 'en', { numeric: true })).at(-1)
  if (!version) throw new Error('Android build-tools not found: set ANDROID_HOME or run inside `nix develop`')
  return join(tools, version, 'apksigner')
}

/** Builds `task` signed with `key` and returns the path of the produced file. */
function build({ task, output, key }) {
  const secrets = join(ROOT, SECRETS)
  if (!existsSync(secrets)) throw new Error(`${secrets} is missing: no signed release (doc/android-release.md)`)
  const artifact = join(REPO, 'android/app/build/outputs', output)
  // A previous build must not be mistaken for this one.
  rmSync(artifact, { force: true })

  withPrivateDir((dir) => {
    const data = decrypt(secrets)
    const entry = (name) => data[`${key.prefix}${name}`]
    if (!entry('keystore_base64')) {
      throw new Error(key === UPLOAD_KEY
        ? `no upload key in ${SECRETS}: pnpm android:signing:upload-key`
        : `no app signing key in ${SECRETS} (doc/android-release.md)`)
    }
    const keystore = join(dir, 'release.p12')
    writeFileSync(keystore, Buffer.from(entry('keystore_base64'), 'base64'), { mode: 0o600 })
    // No Gradle or Kotlin daemon outlives the build with the passwords in its environment.
    run('./gradlew', [
      '--no-daemon', '--no-configuration-cache', '-Pkotlin.compiler.execution.strategy=in-process', task,
    ], {
      cwd: join(REPO, 'android'),
      stdio: 'inherit',
      env: {
        ...process.env,
        NMCC_KEYSTORE_FILE: keystore,
        NMCC_KEYSTORE_PASSWORD: entry('store_password'),
        NMCC_KEY_ALIAS: entry('key_alias'),
        NMCC_KEY_PASSWORD: entry('key_password'),
      },
    })
  })

  if (!existsSync(artifact)) throw new Error(`no build output at ${artifact}`)
  return artifact
}

function release() {
  const apksigner = findApksigner()
  const apk = build({ task: ':app:assembleGithubRelease', output: 'apk/github/release/app-github-release.apk', key: APP_KEY })
  const report = run(apksigner, ['verify', '--print-certs', apk])
  const digest = report.match(/certificate SHA-256 digest: ([0-9a-f]{64})/)?.[1]
  if (!digest) throw new Error('apksigner printed no certificate digest')
  console.log(`Signed APK: ${apk}`)
  console.log(`Certificate SHA-256: ${digest}`)
}

function bundle() {
  const aab = build({ task: ':app:bundlePlayRelease', output: 'bundle/playRelease/app-play-release.aab', key: UPLOAD_KEY })
  // apksigner does not read bundles; keytool reads the JAR signature. English for the label.
  const report = run('keytool', ['-J-Duser.language=en', '-printcert', '-jarfile', aab])
  const digest = report.match(/SHA256: ((?:[0-9A-F]{2}:){31}[0-9A-F]{2})/)?.[1]
  if (!digest) throw new Error(`${aab} is not signed`)
  console.log(`Signed AAB: ${aab}`)
  console.log(`Upload certificate SHA-256: ${digest.replaceAll(':', '').toLowerCase()}`)
}

const [command, argument] = process.argv.slice(2)
try {
  if (command === 'setup') setup(argument)
  else if (command === 'release') release()
  else if (command === 'upload-key') uploadKey()
  else if (command === 'bundle') bundle()
  else throw new Error('usage: android-signing.mjs setup <backup-age-public-key> | release | upload-key | bundle')
}
catch (error) {
  console.error(`[android:signing] ${error.message}`)
  process.exitCode = 1
}
