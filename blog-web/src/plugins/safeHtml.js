import DOMPurify from 'dompurify'

function render(el, { value }) {
    el.innerHTML = DOMPurify.sanitize(value ?? '', {
        USE_PROFILES: { html: true },
        FORBID_TAGS: ['style', 'form', 'input', 'button', 'textarea', 'select'],
        FORBID_ATTR: ['style'],
    })
}

export const safeHtml = {
    mounted: render,
    updated(el, binding) {
        if (binding.value !== binding.oldValue) render(el, binding)
    },
}
