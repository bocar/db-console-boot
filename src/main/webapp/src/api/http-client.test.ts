import { describe, expect, it } from 'vitest'
import { apiUrl } from './http-client'

describe('apiUrl', () => {
  it('resolves API paths next to the console page', () => {
    expect(apiUrl('/api/auth/session', 'https://ops.example.com/dbconsole/')).toBe(
      'https://ops.example.com/dbconsole/api/auth/session',
    )
  })

  it('keeps the host context-path in front of the console path', () => {
    expect(apiUrl('/api/sql/page', 'https://ops.example.com/host/dbconsole/')).toBe(
      'https://ops.example.com/host/dbconsole/api/sql/page',
    )
  })

  it('keeps encoded segments of dynamic routes', () => {
    const sourceId = encodeURIComponent('a/b')

    expect(apiUrl(`/api/sql/${sourceId}/cancel`, 'http://localhost/dbconsole/')).toBe(
      'http://localhost/dbconsole/api/sql/a%2Fb/cancel',
    )
  })
})