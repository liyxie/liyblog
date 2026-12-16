function replaceNewlines(text, preserveStrings) {
    if (!preserveStrings) return text.replaceAll('\\n', '\n')

    return text.replace(/"(?:\\[\s\S]|[^"\\])*"|'(?:\\[\s\S]|[^'\\])*'|\\n/g, match =>
        match === '\\n' ? '\n' : match
    )
}

const pythonEscapes = {
    '\\': '\\', "'": "'", '"': '"', a: '\x07', b: '\b', f: '\f',
    n: '\n', r: '\r', t: '\t', v: '\v', '\n': '', '\r\n': '',
}

function convertPythonString(token) {
    const value = token.slice(1, -1).replace(
        /\\(?:x[0-9a-fA-F]{2}|u[0-9a-fA-F]{4}|U[0-9a-fA-F]{8}|[0-7]{1,3}|\r\n|[\s\S])/g,
        (escape, offset) => {
            const code = escape.slice(1)
            if (Object.hasOwn(pythonEscapes, code)) return pythonEscapes[code]
            if (/^[0-7]/.test(code)) return String.fromCodePoint(parseInt(code, 8))
            if (/^[xuU]/.test(code) && code.length > 1) {
                const point = parseInt(code.slice(1), 16)
                if (point <= 0x10ffff) return String.fromCodePoint(point)
            }
            if (/^[xuUN]/.test(code)) throw new Error('字符串转义无效，位置 ' + (offset + 2))
            return escape
        }
    )
    return JSON.stringify(value)
}

function pythonObjectToJson(text) {
    const tokenPattern = /\s+|"(?:\\(?:\r\n|[\s\S])|[^"\\\r\n])*"|'(?:\\(?:\r\n|[\s\S])|[^'\\\r\n])*'|[{}\[\]:,]|(?:True|False|None)\b|[+-]?(?:0(?!\d)|[1-9]\d*)(?:\.\d*)?(?:[eE][+-]?\d+)?|[+-]?\.\d+(?:[eE][+-]?\d+)?/gy
    const literals = { True: 'true', False: 'false', None: 'null' }
    const tokens = []
    let offset = 0
    while (offset < text.length) {
        const match = tokenPattern.exec(text)
        if (!match) throw new Error('无法识别位置 ' + (offset + 1) + ' 的 Python 字面量')
        offset = tokenPattern.lastIndex
        const [token] = match
        if (!token.trim()) continue

        if (token.startsWith("'") || token.startsWith('"')) {
            tokens.push(convertPythonString(token))
        } else if (Object.hasOwn(literals, token)) {
            tokens.push(literals[token])
        } else if (/^[+\-.\d]/.test(token)) {
            tokens.push(token.replace(/^\+/, '').replace(/^(-?)\./, '$10.').replace(/\.(?=[eE]|$)/, '.0'))
        } else {
            const last = tokens.at(-1)
            const beforeComma = tokens.at(-2)
            if ((token === '}' || token === ']') && last === ',' && !['{', '[', ':', ','].includes(beforeComma)) {
                tokens.pop()
            }
            tokens.push(token)
        }
    }

    if (tokens[0] !== '{') throw new Error('请输入以大括号包围的 Python 字典')
    const json = tokens.join(' ')
    validateJson(json, 'Python 字典结构无效，请检查括号、逗号和字符串键')
    return tokens.join('')
}

function validateJson(text, message) {
    try {
        JSON.parse(text)
    } catch {
        throw new Error(message)
    }
}

function formatJson(text) {
    validateJson(text, 'JSON 格式无效，请检查引号、括号和逗号')
    // 格式化原始标记，保留超出 JavaScript 安全整数范围的数字。
    const tokens = text.match(/"(?:\\[\s\S]|[^"\\])*"|[{}\[\]:,]|[^\s{}\[\]:,"]+/g)
    let depth = 0
    const newline = () => '\n' + '  '.repeat(depth)
    return tokens.map((token, index) => {
        const previous = tokens[index - 1]
        const next = tokens[index + 1]
        switch (token) {
            case '{':
            case '[':
                depth++
                return token + (next === '}' || next === ']' ? '' : newline())
            case '}':
            case ']':
                depth--
                return (previous === '{' || previous === '[' ? '' : newline()) + token
            case ',':
                return token + newline()
            case ':':
                return ': '
            default:
                return token
        }
    }).join('')
}

export function transformText(text, operations) {
    const python = operations.includes('python')
    const pretty = operations.includes('pretty')
    if (operations.includes('newline')) text = replaceNewlines(text, python || pretty)
    if (python) text = pythonObjectToJson(text)
    if (pretty) text = formatJson(text)
    return text
}
