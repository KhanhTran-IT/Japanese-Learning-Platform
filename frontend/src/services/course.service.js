import api from './api'

/**
 * Public Course Service
 * Gọi các API public cho danh sách và chi tiết khóa học.
 */
export const CourseService = {
  /**
   * GET /api/v1/courses
   * Lấy danh sách khóa học PUBLISHED với filter & pagination.
   * @param {Object} params - { keyword, level, courseType, page, size }
   * level có thể là một giá trị ("N5") hoặc nhiều giá trị phân tách bằng dấu phẩy ("N5,N4").
   */
  getCourses(params = {}) {
    return api.get('/v1/courses', { params })
  },

  /**
   * GET /api/v1/courses/:slug
   * Lấy chi tiết khóa học theo slug (metadata + section summaries).
   */
  getCourseBySlug(slug) {
    return api.get(`/v1/courses/${slug}`)
  },

  /**
   * GET /api/v1/courses/:slug/curriculum
   * Lấy danh sách metadata bài học phân trang giới hạn cho khóa học.
   * @param {string} slug
   * @param {Object} params - { page, size }
   */
  getCourseCurriculum(slug, params = {}) {
    return api.get(`/v1/courses/${slug}/curriculum`, { params })
  },

  /**
   * POST /api/v1/courses/:courseId/enroll
   * Ghi danh vào khóa học miễn phí.
   */
  enrollFreeCourse(courseId) {
    return api.post(`/v1/courses/${courseId}/enroll`)
  }
}

export default CourseService
