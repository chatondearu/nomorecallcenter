// Android release signing (ADR-015): `setup <backup-age-public-key>` once, then `release`.
// No secret is ever printed or passed in argv; plaintext only lives in a private temp dir.
import { spawnSync } from 'node:child_process'
import { randomBytes } from 'node:crypto'
import { existsSync, mkdirSync, mkdtempSync, readdirSync, readFileSync, realpathSync, rmSync, writeFileSync } from 'node:fs'
import { homedir, tmpdir } from 'node:os'
import { join } from 'node:path'

const REPO = join(import.meta.dirname, '..')
// NMCC_SIGNING_ROOT: the tests keep their throwaway secrets out of the repository.
const ROOT = realpathSync(process.env.NMCC_SIGNING_ROOT || REPO)
const SECRETS = 'secrets/android-signing.sops.yaml'
const ALIAS = 'nmcc'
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
    const keystore = join(dir, 'release.p12')
    const password = randomBytes(32).toString('base64url')
    run('keytool', [
      '-genkeypair', '-keystore', keystore, '-storetype', 'PKCS12', '-alias', ALIAS,
      '-keyalg', 'RSA', '-keysize', '4096', '-validity', '10950',
      '-dname', 'CN=No More Call Center', '-storepass:env', 'NMCC_STORE_PASSWORD',
    ], { env: { ...process.env, NMCC_STORE_PASSWORD: password } })

    const plain = join(dir, 'plain.yaml')
    // PKCS12 has one password for the store and the key.
    writeFileSync(plain, Object.entries({
      keystore_base64: readFileSync(keystore).toString('base64'),
      store_password: password,
      key_alias: ALIAS,
      key_password: password,
    }).map(([key, value]) => `${key}: ${JSON.stringify(value)}\n`).join(''), { mode: 0o600 })

    try {
      writeFileSync(config, `creation_rules:\n  - path_regex: ^secrets/.*\\.sops\\.yaml$\n    age: ${own[0]},${backup}\n`, { flag: 'wx' })
      created = true
      const encrypted = run('sops', [
        '--config', config, 'encrypt', '--filename-override', SECRETS,
        '--input-type', 'yaml', '--output-type', 'yaml', plain,
      ])
      mkdirSync(join(ROOT, 'secrets'), { recursive: true })
      writeFileSync(secrets, encrypted, { flag: 'wx' })
      // A file this workstation cannot read back is worthless: fail now, not at release time.
      run('sops', ['decrypt', '--output-type', 'json', secrets])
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

function findApksigner() {
  const sdk = process.env.ANDROID_HOME || process.env.ANDROID_SDK_ROOT
  const tools = sdk && join(sdk, 'build-tools')
  const version = tools && existsSync(tools)
    && readdirSync(tools).sort((a, b) => a.localeCompare(b, 'en', { numeric: true })).at(-1)
  if (!version) throw new Error('Android build-tools not found: set ANDROID_HOME or run inside `nix develop`')
  return join(tools, version, 'apksigner')
}

function release() {
  const secrets = join(ROOT, SECRETS)
  if (!existsSync(secrets)) throw new Error(`${secrets} is missing: no signed release (doc/android-release.md)`)
  const apksigner = findApksigner()
  const outputs = join(REPO, 'android/app/build/outputs/apk/release')
  // A previous APK must not be mistaken for this build's.
  rmSync(outputs, { recursive: true, force: true })

  withPrivateDir((dir) => {
    const data = JSON.parse(run('sops', ['decrypt', '--output-type', 'json', secrets]))
    const keystore = join(dir, 'release.p12')
    writeFileSync(keystore, Buffer.from(data.keystore_base64, 'base64'), { mode: 0o600 })
    // No Gradle or Kotlin daemon outlives the build with the passwords in its environment.
    run('./gradlew', [
      '--no-daemon', '--no-configuration-cache', '-Pkotlin.compiler.execution.strategy=in-process',
      ':app:assembleRelease',
    ], {
      cwd: join(REPO, 'android'),
      stdio: 'inherit',
      env: {
        ...process.env,
        NMCC_KEYSTORE_FILE: keystore,
        NMCC_KEYSTORE_PASSWORD: data.store_password,
        NMCC_KEY_ALIAS: data.key_alias,
        NMCC_KEY_PASSWORD: data.key_password,
      },
    })
  })

  const apk = join(outputs, 'app-release.apk')
  if (!existsSync(apk)) throw new Error(`no signed APK at ${apk}`)
  const report = run(apksigner, ['verify', '--print-certs', apk])
  const digest = report.match(/certificate SHA-256 digest: ([0-9a-f]{64})/)?.[1]
  if (!digest) throw new Error('apksigner printed no certificate digest')
  console.log(`Signed APK: ${apk}`)
  console.log(`Certificate SHA-256: ${digest}`)
}

const [command, argument] = process.argv.slice(2)
try {
  if (command === 'setup') setup(argument)
  else if (command === 'release') release()
  else throw new Error('usage: android-signing.mjs setup <backup-age-public-key> | release')
}
catch (error) {
  console.error(`[android:signing] ${error.message}`)
  process.exitCode = 1
}
