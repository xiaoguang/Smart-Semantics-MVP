import { channel as transport } from './transport.js'
export function readRows(endpoint, values) {
  return transport({ url: endpoint, method: 'get', params: values })
}
