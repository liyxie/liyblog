import assert from 'node:assert/strict'
import test from 'node:test'
import { takeCallbackToken } from '../src/utils/session.js'

test('OAuth 回调读取并清除 token，保留筛选参数、锚点和历史状态', () => {
    const state = { position: 2 }
    const history = {
        state,
        replaceState(nextState, title, url) {
            assert.equal(nextState, state)
            assert.equal(url, '/category?id=7#list')
        },
    }
    assert.equal(takeCallbackToken({ href: 'https://example.test/category?token=a%2Bb&id=7#list' }, history), 'a+b')
})

test('普通文章 URL 中的 token 字样不会触发登录', () => {
    const history = { replaceState: assert.fail }
    assert.equal(takeCallbackToken({ href: 'https://example.test/article/token?keyword=token' }, history), null)
})
