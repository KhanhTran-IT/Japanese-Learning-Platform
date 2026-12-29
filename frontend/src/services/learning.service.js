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
   * Lấy danh sách tài liệu đính kèm bài học
   * GET /api/v1/lessons/{lessonId}/resources
   * @param {number|string} lessonId
   * @param {Object} [config] - Optional Axios request config (e.g. { signal })
   */
  getLessonResources(lessonId, config) {
    return api.get(`/v1/lessons/${lessonId}/resources`, config)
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
