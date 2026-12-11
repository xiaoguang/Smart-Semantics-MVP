import { readRows as requestRows } from './recordClient.js'
export const ListBehavior = {
  methods: {
    loadRows(page) { return requestRows(this.url.list, { code: this.code, page }) }
  }
}
