import axios from 'axios'
import { ElMessage } from 'element-plus'

const http = axios.create({
  baseURL: '/api',
  timeout: 20000,
})

http.interceptors.request.use((config) => {
  const token = localStorage.getItem('gx_token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

http.interceptors.response.use(
  (response) => {
    const body = response.data
    if (body && body.code === 200) {
      return body.data
    }
    const msg = (body && body.msg) || '请求失败'
    if (body && body.code === 401) {
      localStorage.removeItem('gx_token')
      localStorage.removeItem('gx_user')
      ElMessage.warning(msg)
      if (!location.hash.includes('/login')) {
        location.hash = '#/login'
      }
    } else {
      ElMessage.error(msg)
    }
    return Promise.reject(new Error(msg))
  },
  (error) => {
    ElMessage.error(error.message?.includes('timeout') ? '请求超时，请检查后端服务' : '网络异常，请稍后重试')
    return Promise.reject(error)
  },
)

/** 基础元数据 */
export const getCities = () => http.get('/cities')
export const getTags = () => http.get('/tags')

/** 景点 */
export const getSpots = (params) => http.get('/spots', { params })
export const getSpotDetail = (id) => http.get(`/spots/${id}`)
export const getHotSpots = (params) => http.get('/spots/hot', { params })
export const getSeasons = () => http.get('/spots/seasons')

/** 统计 */
export const getOverview = () => http.get('/stats/overview')

/** 认证 */
export const login = (data) => http.post('/auth/login', data)
export const register = (data) => http.post('/auth/register', data)
export const getMe = () => http.get('/auth/me')

/** 收藏 */
export const getFavorites = () => http.get('/favorites')
export const toggleFavorite = (spotId) => http.post(`/favorites/${spotId}`)
export const removeFavorite = (spotId) => http.delete(`/favorites/${spotId}`)

/** 线路 */
export const getOfficialRoutes = () => http.get('/routes', { params: { official: true } })
export const getMyRoutes = () => http.get('/routes/mine')
export const getRouteDetail = (id) => http.get(`/routes/${id}`)
export const saveRoute = (data) => http.post('/routes', data)
export const updateRoute = (id, data) => http.put(`/routes/${id}`, data)
export const deleteRoute = (id) => http.delete(`/routes/${id}`)

/** 评论 */
export const getComments = (spotId) => http.get('/comments', { params: { spotId } })
export const addComment = (data) => http.post('/comments', data)

/** 后台管理 */
export const adminOverview = () => http.get('/admin/stats/overview')
export const adminRank = (params) => http.get('/admin/stats/rank', { params })
export const adminSpots = (params) => http.get('/admin/spots', { params })
export const adminSaveSpot = (data) => http.post('/admin/spots', data)
export const adminDeleteSpot = (id) => http.delete(`/admin/spots/${id}`)
export const adminSpotStatus = (id, status) =>
  http.put(`/admin/spots/${id}/status`, null, { params: { status } })
export const adminRoutes = () => http.get('/admin/routes')
export const adminSaveRoute = (data) => http.post('/admin/routes', data)
export const adminDeleteRoute = (id) => http.delete(`/admin/routes/${id}`)
export const adminUsers = (params) => http.get('/admin/users', { params })
export const adminUserStatus = (id, status) =>
  http.put(`/admin/users/${id}/status`, null, { params: { status } })
export const adminComments = (params) => http.get('/admin/comments', { params })
export const adminCommentStatus = (id, status) =>
  http.put(`/admin/comments/${id}/status`, null, { params: { status } })
export const adminDeleteComment = (id) => http.delete(`/admin/comments/${id}`)

export default http
