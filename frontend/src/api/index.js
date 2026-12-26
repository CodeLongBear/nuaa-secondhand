import request from './request'

export const BASE_URL = import.meta.env.VITE_API_BASE_URL || window.location.origin

// 图片 URL 前缀（后端返回 /uploads/xxx 相对路径）
export const resolveImage = (url) => {
  if (!url) return ''
  if (url.startsWith('http')) return url
  return BASE_URL + url
}

// ============ 用户 ============
export const sendCode = (studentNo) => request.post('/user/code', null, { params: { studentNo } })
export const login = (data) => request.post('/user/login', data)
export const getMe = () => request.get('/user/me')
export const logout = () => request.post('/user/logout')
export const getUserList = (page = 1, size = 20) => request.get('/user/list', { params: { page, size } })
export const getUserDetail = (id) => request.get(`/user/detail/${id}`)
export const getUserGoods = (id, page = 1, size = 20) => request.get(`/user/goods/${id}`, { params: { page, size } })

// ============ 商品 ============
export const getGoodsDetail = (id) => request.get(`/goods/detail/${id}`)
export const getGoodsList = (params) => request.get('/goods/list', { params })
export const publishGoods = (data) => request.post('/goods/publish', data)
export const updateGoods = (data) => request.put('/goods', data)
export const deleteGoods = (id) => request.delete(`/goods/${id}`)
export const offlineGoods = (id) => request.put(`/goods/offline/${id}`)
export const getMyGoods = () => request.get('/goods/my')
export const getHotGoods = () => request.get('/goods/hot')
export const getNearby = (params) => request.get('/goods/nearby', { params })
export const getGoodsUv = (id) => request.get(`/goods/uv/${id}`)
export const getSearchHistory = () => request.get('/goods/search/history')
export const getSearchHot = () => request.get('/goods/search/hot')

// ============ 订单 ============
export const createOrder = (goodsId) => request.post(`/order/${goodsId}`)
export const seckill = (goodsId) => request.post(`/order/seckill/${goodsId}`)
export const getMyOrders = (selling = false, page = 1, size = 20) => request.get('/order/my', { params: { selling, page, size } })
export const updateOrderStatus = (orderId, status) => request.put(`/order/${orderId}/${status}`)

// ============ 关注 / Feed ============
export const follow = (userId, isFollow) => request.put(`/follow/${userId}/${isFollow}`)
export const isFollow = (userId) => request.get(`/follow/isFollow/${userId}`)
export const getFeed = () => request.get('/follow/feed')
export const getCommonFollow = (otherId) => request.get(`/follow/common/${otherId}`)
export const getMyFollows = () => request.get('/follow/myFollows')

// ============ 签到 ============
export const sign = () => request.post('/sign')
export const getSignCount = () => request.get('/sign/count')

// ============ 评论 ============
export const getComments = (goodsId) => request.get(`/comment/goods/${goodsId}`)
export const addComment = (data) => request.post('/comment', null, { params: data })

// ============ 收藏 ============
export const addFavorite = (goodsId) => request.post(`/favorite/${goodsId}`)
export const removeFavorite = (goodsId) => request.delete(`/favorite/${goodsId}`)
export const isFavorite = (goodsId) => request.get(`/favorite/isFavorite/${goodsId}`)
export const getMyFavorites = () => request.get('/favorite/my')

// ============ 评价 ============
export const createReview = (data) => request.post('/review', null, { params: data })
export const getUserReviews = (userId, page = 1, size = 20) => request.get(`/review/user/${userId}`, { params: { page, size } })

// ============ 消息 ============
export const getMessages = (onlyUnread = 0, page = 1, size = 20) => request.get('/message/list', { params: { onlyUnread, page, size } })
export const getUnreadCount = () => request.get('/message/unreadCount')
export const readMessage = (id) => request.put(`/message/read/${id}`)

// ============ 图片上传 ============
export const uploadImage = (file) => {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/upload', formData, { headers: { 'Content-Type': 'multipart/form-data' } })
}

// ============ AI Agent ============
export const recommend = () => request.get('/agent/recommend')
export const consult = (goodsId, question) =>
  request.post(`/agent/consult/${goodsId}`, null, { params: { question } })

// ============ 管理员并发演示 ============
export const concurrentDemo = (goodsId, count) =>
  request.post('/demo/concurrent', null, { params: { goodsId, count } })
export const restoreStock = (goodsId, stock) =>
  request.post('/demo/restore', null, { params: { goodsId, stock } })
export const getDemoRecords = () => request.get('/demo/records')
export const deleteDemoRecord = (id) => request.delete(`/demo/record/${id}`)
export const getDemoOrders = (goodsId) => request.get(`/demo/orders/${goodsId}`)
