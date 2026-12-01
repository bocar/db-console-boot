import { defineComponent } from 'vue'
import { flushPromises, mount } from '@vue/test-utils'
import { describe, expect, it, vi } from 'vitest'
import { API_CLIENT_KEY, type ApiClient } from '../api/client'
import { fakeApiClient } from '../api/test-support'
import type { HistoryEntry } from '../types'
import { useSqlHistory } from './useSqlHistory'
import { useToast } from './useToast'

const entry = (id: number, sourceId: string): HistoryEntry => ({
  id,
  sourceId,
  sql: `SELECT ${id}`,
  executedAt: '2026-11-13T10:00:00Z',
  durationMs: 3,
  status: 'SUCCEEDED',
  uncommitted: false,
  kind: 'SQL',
})

const ENTRIES: HistoryEntry[] = [entry(1, 'source-a'), entry(2, 'source-b'), entry(3, 'source-a')]

function clientWith(clear: ApiClient['history']['clear']): ApiClient {
  return fakeApiClient({ history: { list: async () => ENTRIES, clear } })
}

/** composable 为模块级单例，且只能在 setup 内取得：每个用例都从空状态开始，并注入本用例的客户端。 */
function mountHistory(clear: ApiClient['history']['clear'] = async () => undefined) {
  useToast().reset()
  let handle: ReturnType<typeof useSqlHistory> | undefined
  const host = defineComponent({
    setup() {
      const history = useSqlHistory()
      history.reset()
      handle = history
      return () => null
    },
  })
  mount(host, { global: { provide: { [API_CLIENT_KEY]: clientWith(clear) } } })
  if (!handle) throw new Error('useSqlHistory 未初始化')
  return handle
}

describe('useSqlHistory', () => {
  it('按数据源筛出当前的历史条目', async () => {
    const history = mountHistory()

    await history.load('source-a')
    await flushPromises()

    expect(history.currentFor('source-a').map((item) => item.id)).toEqual([1, 3])
    expect(history.currentFor('source-b').map((item) => item.id)).toEqual([2])
    expect(history.loadError.value).toBe('')
  })

  it('清空成功：移除该数据源的条目并提示已清空', async () => {
    const clear = vi.fn(async () => undefined)
    const history = mountHistory(clear)
    await history.load('source-a')
    await flushPromises()

    await history.clear('source-a')

    expect(clear).toHaveBeenCalledWith('source-a')
    expect(history.entries.value.map((item) => item.sourceId)).toEqual(['source-b'])
    expect(useToast().message.value).toBe('当前数据源的会话历史已清空。')
  })

  it('清空失败：保留现有条目并提示原因', async () => {
    const clear = vi.fn(async () => {
      throw new Error('网络请求失败')
    })
    const history = mountHistory(clear)
    await history.load('source-a')
    await flushPromises()

    await history.clear('source-a')

    expect(history.entries.value).toHaveLength(ENTRIES.length)
    expect(useToast().message.value).toBe('网络请求失败')
  })
})
