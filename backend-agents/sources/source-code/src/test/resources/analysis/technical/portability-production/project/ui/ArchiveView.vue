<template><button @click="refresh">Load records</button></template>
<script>
import { ListBehavior } from './ListBehavior.js'
export default {
  mixins: [ListBehavior],
  data() { return { url: { list: '/records/list' } } },
  methods: {
    refresh() { this.unavailableArchive(1); return this.loadRows(1) }
  }
}
</script>
