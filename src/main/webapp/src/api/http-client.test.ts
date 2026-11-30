import { afterEach, describe, expect, it, vi } from 'vitest'
import { apiUrl, HttpApiClient } from './http-client'

afterEach(() => {
  vi.unstubAllGlobals()
})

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

describe('HttpApiClient void calls', () => {
  it('treats 204 No Content as success for calls that carry no response body', async () => {
    const fetchMock = vi
      .fn<typeof fetch>()
      .mockImplementation(() => Promise.resolve(new Response(null, { status: 204 })))
    vi.stubGlobal('fetch', fetchMock)
    const client = new HttpApiClient()

    await expect(client.history.clear('source-a')).resolves.toBeUndefined()
    await expect(client.script.recordRun('source-a', 'run-1', 12)).resolves.toBeUndefined()

    expect(
      fetchMock.mock.calls.map(([url, init]) => [url, init?.method, init?.body]),
    ).toEqual([
      [apiUrl('/api/history/source-a'), 'DELETE', undefined],
      [
        apiUrl('/api/sql/script/history'),
        'POST',
        JSON.stringify({ sourceId: 'source-a', scriptId: 'run-1', durationMs: 12 }),
      ],
    ])
  })
})
