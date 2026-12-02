import assert from 'node:assert/strict'
import test from 'node:test'
import { effectScope } from 'vue'
import { useArticleList } from '../src/composables/useArticleList.js'

function setup(t, fetchPage) {
  const scope = effectScope()
  t.after(() => scope.stop())
  return scope.run(() => useArticleList(fetchPage, 8))
}

function response(ids, pages = 1) {
  return { data: { records: ids.map(id => ({ id })), pages } }
}

test('an empty filter result stops pagination and clears loading', async t => {
  let calls = 0
  const list = setup(t, async params => {
    calls++
    assert.deepEqual(params, { categoryId: 8, pageNo: 1, pageSize: 8 })
    return response([], 0)
  })
  await list.select({ categoryId: 8 })
  await list.loadNext()

  assert.deepEqual(list.articles.value, [])
  assert.equal(list.pages.value, 0)
  assert.equal(list.loading.value, false)
  assert.equal(list.failed.value, false)
  assert.equal(calls, 1)
})

test('a failed next page can be retried without skipping or duplicating articles', async t => {
  const pageNumbers = []
  const list = setup(t, async ({ pageNo }) => {
    pageNumbers.push(pageNo)
    if (pageNumbers.length === 2) throw new Error('temporarily unavailable')
    return response([pageNo], 2)
  })

  await list.select({ tagId: 9 })
  await list.loadNext()
  assert.equal(list.page.value, 1)
  assert.equal(list.failed.value, true)
  assert.equal(list.loading.value, false)
  assert.deepEqual(list.articles.value, [{ id: 1 }])

  await list.loadNext()
  assert.deepEqual(pageNumbers, [1, 2, 2])
  assert.deepEqual(list.articles.value, [{ id: 1 }, { id: 2 }])
  assert.equal(list.page.value, 2)
  assert.equal(list.failed.value, false)
})

test('a late response for the previous filter cannot replace or append current results', async t => {
  let resolveOld
  const oldPage = new Promise(resolve => { resolveOld = resolve })
  const list = setup(t, ({ tagId }) => tagId === 1 ? oldPage : response([22]))

  const pending = list.select({ tagId: 1 })
  await list.select({ tagId: 2 })
  resolveOld(response([11], 3))
  await pending

  assert.deepEqual(list.articles.value, [{ id: 22 }])
  assert.equal(list.page.value, 1)
  assert.equal(list.pages.value, 1)
  assert.equal(list.failed.value, false)
})
