import assert from 'node:assert/strict'
import test from 'node:test'
import { createPinia } from 'pinia'
import { useSiteStore } from '../src/store/moudel/site.js'

function openSite() {
  return useSiteStore(createPinia())
}

function mockStorage(t, initial) {
  const original = Object.getOwnPropertyDescriptor(globalThis, 'localStorage')
  const values = new Map([['site', initial]])
  Object.defineProperty(globalThis, 'localStorage', {
    configurable: true,
    value: {
      getItem: key => values.get(key) ?? null,
      setItem: (key, value) => values.set(key, value),
    },
  })
  t.after(() => {
    if (original) Object.defineProperty(globalThis, 'localStorage', original)
    else delete globalThis.localStorage
  })
  return values
}

test('旧版主题偏好可以恢复，切换后只保存主题', t => {
  const values = mockStorage(t, '{"theme":"light","webInfo":{"name":"old"}}')
  const site = openSite()
  assert.equal(site.isDark, false)
  site.toggleTheme()
  assert.deepEqual(JSON.parse(values.get('site')), { theme: 'dark' })
  const refreshed = openSite()
  assert.equal(refreshed.isDark, true)
  refreshed.toggleTheme()
  assert.equal(openSite().getTheme, 'light')
})

test('没有偏好、损坏数据或不支持的主题都使用黑灰夜', t => {
  const values = mockStorage(t)
  for (const value of [null, '{', '{"theme":"other"}']) {
    values.set('site', value)
    assert.equal(openSite().getTheme, 'dark')
  }
})
