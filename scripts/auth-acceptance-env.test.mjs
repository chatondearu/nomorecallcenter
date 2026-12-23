// node scripts/auth-acceptance-env.test.mjs
import assert from 'node:assert/strict'
import { execFileSync } from 'node:child_process'
import fs from 'node:fs'
import os from 'node:os'
import path from 'node:path'
import { test } from 'node:test'

// The script itself wipes compose volumes: run only its `.env` block.
const script = fs.readFileSync(new URL('./auth-acceptance.sh', import.meta.url), 'utf8')
const block = script.match(/^if \[\[ -f \.env \]\]; then\n[\s\S]*?^fi$/m)[0]

test('a variable from the command line wins over .env', (t) => {
  const dir = fs.mkdtempSync(path.join(os.tmpdir(), 'nmcc-env-'))
  t.after(() => fs.rmSync(dir, { recursive: true }))
  fs.writeFileSync(path.join(dir, '.env'), 'API_PORT=3000\nPOSTGRES_PORT=5433\n')

  const out = execFileSync('bash', ['--norc', '-euo', 'pipefail', '-c',`${block}\nbash -c 'echo "$API_PORT $POSTGRES_PORT"'`], {
    cwd: dir,
    // A quoted value must survive the restore.
    env: { PATH: process.env.PATH, API_PORT: '3100', NOTE: 'a "b" $c\nd' },
    encoding: 'utf8',
  })

  assert.equal(out, '3100 5433\n')
})
