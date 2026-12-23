import { handleAuth } from '../../lib/auth'

export default defineEventHandler(event => handleAuth(toWebRequest(event)))
