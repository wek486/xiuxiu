import request from '@/utils/request'

export const getOptions = () => request({ url: '/xiuxiu/options' })
export const saveRegion = data => request({ url: '/xiuxiu/regions', method: 'post', data })
export const getStaff = () => request({ url: '/xiuxiu/staff' })
export const getWorkers = orderId => request({ url: '/xiuxiu/workers', params: { orderId } })
export const createWorker = data => request({ url: '/xiuxiu/workers', method: 'post', data })
export const updateWorkerPhone = (id, phone) => request({ url: '/xiuxiu/workers/' + id + '/phone', method: 'put', data: { phone } })
export const addStaff = data => request({ url: '/xiuxiu/staff', method: 'post', data })
export const removeStaff = data => request({ url: '/xiuxiu/staff', method: 'delete', data })
export const createOrder = data => request({ url: '/xiuxiu/orders', method: 'post', data })
export const listOrders = params => request({ url: '/xiuxiu/orders', params })
export const orderDetail = id => request({ url: '/xiuxiu/orders/' + id })
export const orderAction = (id, action, data) => request({ url: '/xiuxiu/orders/' + id + '/' + action, method: 'post', data })


export const locateAddress = data => request({ url: '/xiuxiu/addresses/current', method: 'post', data })
export const getCatalog = serviceType => request({ url: '/xiuxiu/catalog', params: { serviceType } })
