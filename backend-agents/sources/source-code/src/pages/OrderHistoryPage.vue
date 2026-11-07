<template><div /></template>
<script>
import SharedListMixin from '../mixins/SharedListMixin.js'

export default {
  name: 'OrderHistoryPage',
  mixins: [SharedListMixin],
  data() {
    return { url: { list: '/order/list' } }
  },
}
</script>
