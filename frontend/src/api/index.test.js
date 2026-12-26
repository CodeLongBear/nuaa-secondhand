import { describe, it, expect, vi, beforeEach } from 'vitest'

const requestGet = vi.fn()
vi.mock('./request', () => ({
  default: {
    get: (...args) => requestGet(...args),
    post: vi.fn(),
    put: vi.fn(),
    delete: vi.fn()
  }
}))

import { resolveImage, getGoodsList, getMyOrders, getMessages, getUserList, getUserGoods } from './index'

describe('图片地址解析 resolveImage', () => {
  it('http/https 开头原样返回', () => {
    expect(resolveImage('http://x.com/a.jpg')).toBe('http://x.com/a.jpg')
    expect(resolveImage('https://x.com/a.jpg')).toBe('https://x.com/a.jpg')
  })

  it('空值返回空字符串', () => {
    expect(resolveImage('')).toBe('')
    expect(resolveImage(null)).toBe('')
    expect(resolveImage(undefined)).toBe('')
  })
})

describe('分页参数传递', () => {
  beforeEach(() => {
    requestGet.mockReset()
    requestGet.mockResolvedValue({ data: [], total: 0 })
  })

  it('商品列表：page/size 及搜索条件', async () => {
    await getGoodsList({ page: 2, size: 20, keyword: 'iPad' })
    expect(requestGet).toHaveBeenCalledWith('/goods/list', { params: { page: 2, size: 20, keyword: 'iPad' } })
  })

  it('我的订单：selling/page/size', async () => {
    await getMyOrders(true, 3, 10)
    expect(requestGet).toHaveBeenCalledWith('/order/my', { params: { selling: true, page: 3, size: 10 } })
  })

  it('消息列表：onlyUnread/page/size', async () => {
    await getMessages(1, 1, 20)
    expect(requestGet).toHaveBeenCalledWith('/message/list', { params: { onlyUnread: 1, page: 1, size: 20 } })
  })

  it('用户列表：默认 page=1 size=20', async () => {
    await getUserList()
    expect(requestGet).toHaveBeenCalledWith('/user/list', { params: { page: 1, size: 20 } })
  })

  it('用户商品：id + page/size', async () => {
    await getUserGoods(5, 2, 50)
    expect(requestGet).toHaveBeenCalledWith('/user/goods/5', { params: { page: 2, size: 50 } })
  })
})
