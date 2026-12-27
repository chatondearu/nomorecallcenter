// Android release signing (ADR-015): `setup <backup-age-public-key>` once, then `release`
// (GitHub APK, app signing key). For Google Play, `upload-key` and `play-export` once, then
// `bundle` (AAB). `rekey` moves the secrets to post-quantum age keys.
// CI (Play AAB only, no sops): `check-tag`, then `ci-sign`.
// No secret is ever printed or passed in argv; plaintext only lives in a private temp dir.
import { spawnSync } from 'node:child_process'
import { randomBytes } from 'node:crypto'
import { existsSync, lstatSync, mkdirSync, mkdtempSync, readdirSync, readFileSync, realpathSync, renameSync, rmSync, writeFileSync } from 'node:fs'
import { homedir, tmpdir } from 'node:os'
import { dirname, join, relative, resolve, sep } from 'node:path'

const REPO = join(import.meta.dirname, '..')
// NMCC_SIGNING_ROOT: the tests keep their throwaway secrets out of the repository.
const ROOT = realpathSync(process.env.NMCC_SIGNING_ROOT || REPO)
const SECRETS = 'secrets/android-signing.sops.yaml'
// `prefix` names the entries of each key in the secrets file.
const APP_KEY = { alias: 'nmcc', prefix: '', name: 'No More Call Center' }
const UPLOAD_KEY = { alias: 'upload', prefix: 'upload_', name: 'No More Call Center upload' }
// X25519 (`age1…`) or post-quantum (`age1pq1…`, the `age-keygen` default since age 1.4).
const AGE_RECIPIENT = /^age1(?:[02-9ac-hj-np-z]{58}|pq1[02-9ac-hj-np-z]{1952})$/
const PQ_RECIPIENT = /^age1pq1[02-9ac-hj-np-z]{1952}$/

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

/** With a handler, Ctrl-C stops the child and lets `catch` / `finally` clean up. */
function holdSignals() {
  for (const signal of ['SIGINT', 'SIGTERM', 'SIGHUP']) process.on(signal, () => {})
}

const sopsConfig = (recipients) =>
  `creation_rules:\n  - path_regex: ^secrets/.*\\.sops\\.yaml$\n    age: ${recipients.join(',')}\n`

function withPrivateDir(callback) {
  holdSignals()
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
      writeFileSync(config, sopsConfig([own[0], backup]), { flag: 'wx' })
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

/** Re-encrypts every secret to the post-quantum keys of the key file and a new backup key. */
function rekey(backup) {
  if (!PQ_RECIPIENT.test(backup ?? '')) {
    throw new Error('usage: pnpm android:signing:rekey <new backup age public key, age1pq1...>')
  }
  const config = join(ROOT, '.sops.yaml')
  const dir = join(ROOT, 'secrets')
  const secrets = existsSync(dir)
    ? readdirSync(dir).filter(name => name.endsWith('.sops.yaml')).map(name => `secrets/${name}`)
    : []
  if (!existsSync(config) || !secrets.length) throw new Error('nothing to rekey: run setup first (doc/android-release.md)')
  if (!existsSync(keyFile)) throw new Error(`no age key at ${keyFile}`)
  // Older identities stay in the file to decrypt, but are not recipients any more.
  const own = run('age-keygen', ['-y', keyFile]).trim().split('\n').filter(key => PQ_RECIPIENT.test(key))
  if (!own.length) throw new Error(`no post-quantum key in ${keyFile}: age-keygen -pq >> ${keyFile}`)
  if (own.includes(backup)) throw new Error('the backup key must differ from the workstation key')

  // Ctrl-C stops sops and reaches the `catch` instead of leaving files half rekeyed.
  holdSignals()
  const originals = [config, ...secrets.map(file => join(ROOT, file))].map(file => [file, readFileSync(file)])
  try {
    writeFileSync(config, sopsConfig([...own, backup]))
    for (const file of secrets) {
      run('sops', ['--config', config, 'updatekeys', '--yes', file])
      // A new data key: the old recipients cannot open what is written from now on.
      run('sops', ['--config', config, 'rotate', '--in-place', file])
      decrypt(file)
    }
  }
  catch (error) {
    for (const [file, content] of originals) writeFileSync(file, content)
    throw error
  }

  console.log(`Rekeyed ${secrets.join(', ')}`)
  console.log(`Recipients:\n${own.map(key => `  ${key} (this workstation)`).join('\n')}\n  ${backup} (backup)`)
  console.log('Commit .sops.yaml and secrets/.')
}

// PEPK prompts through `System.console()`, which is null without a terminal, and argv is
// public. This reads the passwords from stdin and adds them to PEPK's arguments inside the JVM.
const PEPK_LAUNCHER = `public class PepkLauncher {
  public static void main(String[] args) throws Exception {
    var in = new java.io.BufferedReader(new java.io.InputStreamReader(System.in, "UTF-8"));
    var all = new java.util.ArrayList<>(java.util.List.of(args));
    all.add("--keystore-pass=" + in.readLine());
    all.add("--key-pass=" + in.readLine());
    Class.forName("com.google.wireless.android.vending.developer.signing.tools.extern.export.ExportEncryptedPrivateKeyTool")
        .getMethod("main", String[].class)
        .invoke(null, (Object) all.toArray(new String[0]));
  }
}
`

/** Exports the app signing key, encrypted for Play App Signing, with Google's PEPK tool. */
function playExport(...args) {
  if (args.length !== 3) {
    throw new Error('usage: pnpm android:signing:play-export <encryption_public_key.pem> <pepk.jar> <out.zip>')
  }
  // pnpm runs scripts from the package root: paths are relative to where the user typed them.
  const [publicKey, jar, out] = args.map(path => resolve(process.env.INIT_CWD || '.', path))
  for (const file of [publicKey, jar]) {
    if (!existsSync(file)) throw new Error(`no file at ${file}`)
  }
  if (lstatSync(out, { throwIfNoEntry: false })) throw new Error(`${out} already exists, not overwriting it`)
  const parent = realpathSync(dirname(out))
  for (const repo of [realpathSync(REPO), ROOT]) {
    const path = relative(repo, parent)
    if (path !== '..' && !path.startsWith(`..${sep}`)) throw new Error(`${out} is inside the repository`)
  }
  const secrets = join(ROOT, SECRETS)
  if (!existsSync(secrets)) throw new Error(`${secrets} is missing: run setup first (doc/android-release.md)`)

  withPrivateDir((dir) => {
    const data = decrypt(secrets)
    if (!data.keystore_base64) throw new Error(`no app signing key in ${SECRETS} (doc/android-release.md)`)
    const keystore = join(dir, 'app.p12')
    writeFileSync(keystore, Buffer.from(data.keystore_base64, 'base64'), { mode: 0o600 })
    const launcher = join(dir, 'PepkLauncher.java')
    writeFileSync(launcher, PEPK_LAUNCHER)
    const result = spawnSync('java', [
      '-cp', jar, launcher, `--keystore=${keystore}`, `--alias=${APP_KEY.alias}`, `--output=${out}`,
      '--include-cert', '--rsa-aes-encryption', `--encryption-key-path=${publicKey}`,
    ], { cwd: dir, encoding: 'utf8', input: `${data.store_password}\n${data.key_password}\n` })
    const report = `${result.stdout ?? ''}${result.stderr ?? ''}`
      .replaceAll(data.store_password, '***').replaceAll(data.key_password, '***')
    process.stderr.write(report)
    if (result.error || result.status !== 0 || !existsSync(out)) {
      rmSync(out, { force: true })
      if (result.error?.code === 'ENOENT') throw new Error('java not found: run inside `nix develop`')
      throw new Error(`PEPK failed (${result.error?.code ?? result.signal ?? `exit ${result.status}`})`)
    }
  })

  console.log(`Wrote ${out}`)
  console.log('Upload it in the Play Console, then delete it.')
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
  const [digest] = certificates(aab)
  if (!digest) throw new Error(`${aab} is not signed`)
  console.log(`Signed AAB: ${aab}`)
  console.log(`Upload certificate SHA-256: ${digest}`)
}

/** SHA-256 of the certificates that signed a bundle. */
function certificates(aab) {
  // apksigner does not read bundles; keytool reads the JAR signature. English for the label.
  const report = run('keytool', ['-J-Duser.language=en', '-printcert', '-jarfile', aab])
  return [...report.matchAll(/SHA256: ((?:[0-9A-F]{2}:){31}[0-9A-F]{2})/g)]
    .map(match => match[1].replaceAll(':', '').toLowerCase())
}

/** CI: the pushed tag must be `v<versionName>`. */
function checkTag() {
  const gradle = readFileSync(join(REPO, 'android/app/build.gradle.kts'), 'utf8')
  const version = gradle.match(/^\s*versionName = "([^"]+)"/m)?.[1]
  if (!version) throw new Error('no versionName in android/app/build.gradle.kts')
  if (process.env.GITHUB_REF !== `refs/tags/v${version}`) {
    throw new Error(`${process.env.GITHUB_REF || 'no ref'} does not match versionName ${version} (expected the tag v${version})`)
  }
}

/**
 * CI (play-workflow.yml): signs an unsigned AAB with the upload key of the environment, so that
 * Gradle never sees it. No sops, no age key.
 */
function ciSign(...args) {
  if (args.length !== 2) throw new Error('usage: android-signing.mjs ci-sign <unsigned.aab> <signed.aab>')
  const [input, output] = args.map(path => resolve(path))
  checkTag()
  const env = (name) => {
    if (!process.env[name]) throw new Error(`${name} is not set`)
    return process.env[name]
  }
  const expected = env('NMCC_EXPECTED_CERT_SHA256')
  const keystoreBase64 = env('ANDROID_UPLOAD_KEYSTORE_BASE64')
  const alias = env('ANDROID_UPLOAD_KEY_ALIAS')
  env('ANDROID_UPLOAD_STORE_PASSWORD')
  env('ANDROID_UPLOAD_KEY_PASSWORD')
  if (!existsSync(input)) throw new Error(`no file at ${input}`)

  withPrivateDir((dir) => {
    const keystore = join(dir, 'upload.p12')
    writeFileSync(keystore, Buffer.from(keystoreBase64, 'base64'), { mode: 0o600 })
    try {
      run('jarsigner', [
        '-keystore', keystore, '-storepass:env', 'ANDROID_UPLOAD_STORE_PASSWORD',
        '-keypass:env', 'ANDROID_UPLOAD_KEY_PASSWORD',
        '-sigalg', 'SHA256withRSA', '-digestalg', 'SHA-256',
        '-signedjar', output, input, alias,
      ])
      const found = certificates(output)
      if (!found.length || found.some(digest => digest !== expected)) {
        throw new Error(`signing certificate SHA-256 is ${found.join(', ') || 'missing'}, expected ${expected}`)
      }
    }
    catch (error) {
      rmSync(output, { force: true })
      throw error
    }
  })

  console.log(`Signed AAB: ${output}`)
  console.log(`Upload certificate SHA-256: ${expected}`)
}

const [command, ...args] = process.argv.slice(2)
try {
  if (command === 'setup') setup(args[0])
  else if (command === 'rekey') rekey(args[0])
  else if (command === 'play-export') playExport(...args)
  else if (command === 'release') release()
  else if (command === 'upload-key') uploadKey()
  else if (command === 'bundle') bundle()
  else if (command === 'check-tag') checkTag()
  else if (command === 'ci-sign') ciSign(...args)
  else throw new Error('usage: android-signing.mjs setup <backup-age-public-key> | rekey <backup-age1pq1-key> | release | upload-key | bundle | play-export <pem> <pepk.jar> <out.zip> | check-tag | ci-sign <unsigned.aab> <signed.aab>')
}
catch (error) {
  console.error(`[android:signing] ${error.message}`)
  process.exitCode = 1
}
