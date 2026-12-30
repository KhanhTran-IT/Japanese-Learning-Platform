import api from './api'

/**
 * Learning Service
 * Quản lý bài học, tài nguyên học tập và tiến độ của học viên trong khóa học.
 */
export const LearningService = {
  /**
   * Lấy chi tiết bài học để học
   * GET /api/v1/lessons/{id}
   * @param {number|string} id
   * @param {Object} [config] - Optional Axios request config (e.g. { signal })
   */
  getLessonDetail(id, config) {
    return api.get(`/v1/lessons/${id}`, config)
  },

  /**
   * Cập nhật tiến độ bài học
   * POST /api/v1/lessons/{id}/progress
   * @param {number|string} id
   * @param {Object} req - { watchedPercent: Number, isCompleted: Boolean }
   */
  updateProgress(id, req) {
    return api.post(`/v1/lessons/${id}/progress`, req)
  },

  /**
   * Đánh dấu hoàn thành bài học
   * POST /api/v1/lessons/{id}/complete
   * @param {number|string} id
   */
  completeLesson(id) {
    return api.post(`/v1/lessons/${id}/complete`)
  },

  /**
   * Lấy danh sách tài liệu đính kèm bài học (hỗ trợ phân trang & tương thích ngược)
   * GET /api/v1/lessons/{lessonId}/resources
   * @param {number|string} lessonId
   * @param {Object} [paramsOrConfig] - { page, size } hoặc Axios request config (e.g. { signal })
   * @param {Object} [config] - Optional Axios request config khi truyền params ở tham số thứ 2
   */
  async getLessonResources(lessonId, paramsOrConfig, config) {
    const isPaginationParams = Boolean(
      paramsOrConfig &&
      typeof paramsOrConfig === 'object' &&
      (paramsOrConfig.page !== undefined || paramsOrConfig.size !== undefined)
    )

    let requestConfig
    if (isPaginationParams) {
      requestConfig = { ...(config || {}), params: paramsOrConfig }
    } else {
      requestConfig = paramsOrConfig
    }

    const response = requestConfig !== undefined
      ? await api.get(`/v1/lessons/${lessonId}/resources`, requestConfig)
      : await api.get(`/v1/lessons/${lessonId}/resources`)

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
   * Lấy cây chương trình học phân trang để hiển thị curriculum sidebar
   * GET /api/v1/lessons/{lessonId}/curriculum
   * @param {number|string} lessonId
   * @param {Object} [params] - { page, size }
   * @param {Object} [config] - Optional Axios request config (e.g. { signal })
   */
  getLessonCurriculum(lessonId, params, config) {
    const requestConfig = { ...(config || {}) }
    if (params !== undefined) {
      requestConfig.params = params
    }
    return api.get(
      `/v1/lessons/${lessonId}/curriculum`,
      Object.keys(requestConfig).length > 0 ? requestConfig : undefined
    )
  }
}

export default LearningService
