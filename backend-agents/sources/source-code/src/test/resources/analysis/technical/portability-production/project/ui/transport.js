import clientFactory from 'axios'
const endpointRoot = '/api'
const client = clientFactory.create({ baseURL: endpointRoot })
export { client as channel }
