/** Starts the admin dev server for the parity scripts, on a free port. */
import { spawn } from 'node:child_process'
import net from 'node:net'
import path from 'node:path'
import process from 'node:process'
import { fileURLToPath } from 'node:url'

export const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..')

function freePort() {
  return new Promise((resolve) => {
    const server = net.createServer()
    server.listen(0, '127.0.0.1', () => {
      const { port } = server.address()
      server.close(() => resolve(port))
    })
  })
}

export async function startAdmin(env = {}) {
  const port = await freePort()
  const base = `http://127.0.0.1:${port}`
  // Own process group: stopping pnpm alone would leave Nuxt running.
  const child = spawn('pnpm', ['--filter', '@nmcc/admin', 'exec', 'nuxt', 'dev', '--host', '127.0.0.1', '--port', String(port)], {
    cwd: root,
    env: { ...process.env, ...env },
    stdio: ['ignore', 'pipe', 'pipe'],
    detached: true,
  })
  let log = ''
  for (const stream of [child.stdout, child.stderr])
    stream.on('data', chunk => (log = (log + chunk).slice(-4000)))

  const stop = () => {
    try {
      process.kill(-child.pid, 'SIGTERM')
    }
    catch {}
  }
  process.on('exit', stop)

  for (let i = 0; i < 120 && child.exitCode === null; i++) {
    try {
      if ((await fetch(`${base}/login`)).ok)
        return { base, stop }
    }
    catch {}
    await new Promise(resolve => setTimeout(resolve, 1000))
  }
  stop()
  throw new Error(`admin dev server did not answer on ${base}\n${log}`)
}
