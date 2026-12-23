// @vitest-environment happy-dom
import { mount } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'
import AccountFields from './AccountFields.vue'

const values = { name: '', email: 'camille@example.org', password: '' }
// The icon leans on Nuxt auto-imports, and is not what is tested here.
const global = { stubs: { NmccIcon: true } }

describe('AccountFields', () => {
  it('locks a bound e-mail and ties each error to its field', () => {
    const fields = mount(AccountFields, {
      props: { ...values, boundEmail: true, errors: { password: 'Trop court.' } },
      global,
      attachTo: document.body,
    })
    const input = (name: string) => document.querySelector<HTMLInputElement>(`input[name="${name}"]`)!
    const describedBy = (name: string) => document.getElementById(input(name).getAttribute('aria-describedby')!)!.textContent

    expect(input('email').readOnly).toBe(true)
    expect(describedBy('email')).toContain('liée à cette adresse')
    expect(input('name').readOnly).toBe(false)
    expect(input('password').getAttribute('aria-invalid')).toBe('true')
    expect(describedBy('password')).toContain('Trop court.')
    expect(input('email').getAttribute('aria-invalid')).toBeNull()
    fields.unmount()
  })

  it('shows and hides the password', async () => {
    const fields = mount(AccountFields, { props: values, global, attachTo: document.body })
    const password = () => document.querySelector<HTMLInputElement>('input[name="password"]')!.type

    expect(password()).toBe('password')
    document.querySelector<HTMLButtonElement>('button[aria-label="Afficher le mot de passe"]')!.click()
    await fields.vm.$nextTick()
    expect(password()).toBe('text')
    fields.unmount()
  })
})
