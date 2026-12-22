import { describe, expect, it } from 'vitest'
import { apiErrorMessage } from './apiErrorMessage'

const generic = 'Une erreur est survenue. Réessayez.'

describe('apiErrorMessage', () => {
  it.each([
    [401, 'session a expiré'],
    [403, 'Accès refusé'],
    [404, 'introuvable'],
    [409, 'a changé'],
    [400, 'Demande refusée'],
    [422, 'Demande refusée'],
    [429, 'Trop de tentatives'],
    [500, 'rencontré une erreur'],
    [503, 'rencontré une erreur'],
  ])('gives the sentence of status %i', (statusCode, part) => {
    expect(apiErrorMessage({ name: 'FetchError', statusCode, statusMessage: 'raw' })).toContain(part)
  })

  it('reads the status of the response', () => {
    expect(apiErrorMessage({ response: { status: 404 } })).toContain('introuvable')
  })

  it('names a network failure', () => {
    expect(apiErrorMessage({ name: 'FetchError' })).toContain('ne répond pas')
  })

  it('falls back to the generic sentence, never the server text', () => {
    expect(apiErrorMessage({ statusCode: 418, statusMessage: 'teapot' })).toBe(generic)
    expect(apiErrorMessage(new Error('boom'))).toBe(generic)
    expect(apiErrorMessage(undefined)).toBe(generic)
  })
})
