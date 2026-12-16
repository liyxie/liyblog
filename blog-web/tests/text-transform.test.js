import assert from 'node:assert/strict'
import test from 'node:test'
import { transformText } from '../src/views/tools/textTransform.js'

test('将字面量换行替换为实际换行', () => {
    assert.equal(transformText('第一行\\n第二行\\n', ['newline']), '第一行\n第二行\n')
})

test('组合处理按固定顺序执行，并保留字符串内部的转义和大整数', () => {
    const input = "{\\n'文本': '第一行\\n第二行', '列表': [True, False, None, -.5, +2., 9007199254740993,],\\n}"
    const result = transformText(input, ['pretty', 'python', 'newline'])
    assert.equal(result, [
        '{',
        '  "文本": "第一行\\n第二行",',
        '  "列表": [',
        '    true,',
        '    false,',
        '    null,',
        '    -0.5,',
        '    2.0,',
        '    9007199254740993',
        '  ]',
        '}',
    ].join('\n'))
})

test('转换 Python 转义及嵌套对象，保留 JSON 特殊键', () => {
    const input = String.raw`{'__proto__': {'\'': '\x41\U0001f600'}, 'empty': []}`
    assert.equal(transformText(input, ['python']), '{"__proto__":{"\'":"A😀"},"empty":[]}')
})

test('美化标准 JSON，保留字符串内容和空容器', () => {
    assert.equal(transformText('[{},[], "{\\n}"]', ['pretty']), '[\n  {},\n  [],\n  "{\\n}"\n]')
})

test('拒绝任意表达式、非字符串键和无效结构', () => {
    for (const input of ["{'x': f()}", '{1: True}', '{,}', "{'x': 1 2}"]) {
        assert.throws(() => transformText(input, ['python']))
    }
    assert.throws(() => transformText('{"x": 1,}', ['pretty']), /JSON 格式无效/)
})
