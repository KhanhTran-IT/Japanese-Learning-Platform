import api from './api'

/**
 * Student Service
 * Quản lý thông tin tiến độ học tập và khóa học đã ghi danh của học viên.
 */
export const StudentService = {
  /**
   * GET /api/users/me/progress
   * Trả về tổng quan tiến độ: totalEnrolledCourses, totalCompletedLessons, overallProgressPercent
   * @param {Object} [config] - Optional Axios request config (e.g. { signal })
   */
  getDashboardProgress(config) {
    return config !== undefined
      ? api.get('/users/me/progress', config)
      : api.get('/users/me/progress')
  },

  /**
   * GET /api/users/me/courses (unpaginated, bounded) or GET /api/users/me/courses/paged (paginated)
   * Trả về danh sách khóa học đã ghi danh kèm tiến độ từng khóa.
   * Khi truyền params ({ page, size }), tự động gọi endpoint phân trang và adapt PageResponse
   * để giữ tương thích ngược với các component hiện tại dùng mảng.
   * @param {Object} [params] - { page: 0, size: 20 }
   * @param {Object} [config] - Optional Axios request config (e.g. { signal })
   */
  async getMyCourses(params, config) {
    if (params === undefined) {
      return config !== undefined
        ? api.get('/users/me/courses', config)
        : api.get('/users/me/courses')
    }

    const safePage = (typeof params.page === 'number' && Number.isInteger(params.page) && params.page >= 0)
      ? params.page
      : 0
    const safeSize = (typeof params.size === 'number' && Number.isInteger(params.size) && params.size > 0)
      ? Math.min(params.size, 100)
      : 20

    const requestConfig = config !== undefined
      ? { ...config, params: { page: safePage, size: safeSize } }
      : { params: { page: safePage, size: safeSize } }

    const response = await api.get('/users/me/courses/paged', requestConfig)

    if (response?.data?.result && !Array.isArray(response.data.result) && Array.isArray(response.data.result.data)) {
      const pageData = response.data.result
      const items = [...pageData.data]
      items.currentPage = pageData.currentPage
      items.pageSize = pageData.pageSize
      items.totalPages = pageData.totalPages
      items.totalElements = pageData.totalElements
      items.data = pageData.data
      response.data.result = items
    }
    return response
  },

  /**
   * GET /api/users/me/activities
   * Trả về lịch sử hoạt động học tập có phân trang
   * @param {Object} [params] - { page: 0, size: 10 }
   */
  async getMyActivities(params) {
    const safePage = (params && typeof params.page === 'number' && Number.isInteger(params.page) && params.page >= 0)
      ? params.page
      : 0
    const safeSize = (params && typeof params.size === 'number' && Number.isInteger(params.size) && params.size > 0)
      ? Math.min(params.size, 100)
      : 10

    const queryParams = params !== undefined ? { page: safePage, size: safeSize } : undefined
    const response = queryParams !== undefined
      ? await api.get('/users/me/activities', { params: queryParams })
      : await api.get('/users/me/activities')

    if (response?.data?.result && !Array.isArray(response.data.result) && Array.isArray(response.data.result.data)) {
      const pageData = response.data.result
      const items = [...pageData.data]
      items.currentPage = pageData.currentPage
      items.pageSize = pageData.pageSize
      items.totalPages = pageData.totalPages
      items.totalElements = pageData.totalElements
      items.data = pageData.data
      response.data.result = items
    }
    return response
  }
}

export default StudentService
