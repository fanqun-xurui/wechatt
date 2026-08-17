import axios from 'axios'

/** Records each visit to a configured public page. */
export async function trackPublicPageView(pageKey) {
  try {
    await axios.post('/api/v1/public/page-views', { pageKey }, { timeout: 3000 })
  } catch {
    // Visitor statistics must never interrupt public services when the reporting endpoint is unavailable.
  }
}
