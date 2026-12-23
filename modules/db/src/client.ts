import process from 'node:process'
import { drizzle } from 'drizzle-orm/postgres-js'
import postgres from 'postgres'
import * as schema from './schema/index.js'

const connectionString = process.env.DATABASE_URL
  || 'postgresql://nmcc:nmcc@localhost:5432/nmcc'

const client = postgres(connectionString, { prepare: false })

export const db = drizzle(client, { schema })

// Its own single connection: callers waiting for the lock queue here and never
// drain the pool that the task holding the lock needs for its queries.
const lockClient = postgres(connectionString, { max: 1, prepare: false })

/** Runs `task` alone, across processes, inside a transaction holding an advisory lock. */
export async function withFirstUserLock<T>(task: () => Promise<T>): Promise<T> {
  let result!: T
  await lockClient.begin(async (tx) => {
    await tx`select pg_advisory_xact_lock(hashtext('nmcc:first-user'))`
    result = await task()
  })
  return result
}

export { client }
