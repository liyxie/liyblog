export function takeCallbackToken(location, history) {
    const url = new URL(location.href)
    if (!url.searchParams.has('token')) return null
    const token = url.searchParams.get('token')
    url.searchParams.delete('token')
    history.replaceState(history.state, '', url.pathname + url.search + url.hash)
    return token || null
}
