import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createTestingPinia } from '@pinia/testing'
import StudentDashboardPage from './StudentDashboardPage.vue'
import { StudentService } from '@/services/student.service'
import { QuizService } from '@/services/quiz.service'

const mockPush = vi.fn()
vi.mock('vue-router', () => ({
  useRouter: () => ({
    push: mockPush
  })
}))

vi.mock('@/services/student.service', () => ({
  StudentService: {
    getDashboardProgress: vi.fn(),
    getMyCourses: vi.fn()
  }
}))

vi.mock('@/services/quiz.service', () => ({
  QuizService: {
    getMyQuizAttempts: vi.fn()
  }
}))

const createDeferred = () => {
  let resolve
  let reject
  const promise = new Promise((res, rej) => {
    resolve = res
    reject = rej
  })
  return { promise, resolve, reject }
}

const mountDashboard = () =>
  mount(StudentDashboardPage, {
    global: {
      stubs: {
        'router-link': {
          template: '<a><slot /></a>'
        }
      },
      plugins: [
        createTestingPinia({
          initialState: {
            auth: { user: { fullName: 'Test User' } }
          }
        })
      ]
    }
  })

describe('StudentDashboardPage.vue', () => {
  beforeEach(() => {
    vi.clearAllMocks()

    StudentService.getDashboardProgress.mockResolvedValue({
      data: {
        code: 1000,
        result: {
          totalEnrolledCourses: 2,
          totalCompletedLessons: 10,
          overallProgressPercent: 50
        }
      }
    })

    StudentService.getMyCourses.mockResolvedValue({
      data: {
        code: 1000,
        result: [
          { courseId: 1, courseName: 'Course 1', lastLessonId: 5, progressPercent: 20 },
          { courseId: 2, courseName: 'Course 2', slug: 'course-2', progressPercent: 0 }
        ]
      }
    })

    QuizService.getMyQuizAttempts.mockResolvedValue({
      data: {
        code: 1000,
        result: []
      }
    })
  })

  it('renders correctly, forwards AbortSignals, and displays data', async () => {
    const wrapper = mountDashboard()

    expect(wrapper.text()).toContain('Đang tải dữ liệu học tập...')

    await flushPromises()

    expect(wrapper.text()).not.toContain('Đang tải dữ liệu học tập...')
    expect(StudentService.getDashboardProgress).toHaveBeenCalledWith(
      expect.objectContaining({ signal: expect.any(AbortSignal) })
    )
    expect(StudentService.getMyCourses).toHaveBeenCalledWith(
      undefined,
      expect.objectContaining({ signal: expect.any(AbortSignal) })
    )
    expect(QuizService.getMyQuizAttempts).toHaveBeenCalledWith(
      undefined,
      expect.objectContaining({ signal: expect.any(AbortSignal) })
    )

    expect(wrapper.text()).toContain('Course 1')
    expect(wrapper.text()).toContain('Course 2')
  })

  it('navigates to last lesson when course is clicked', async () => {
    const wrapper = mountDashboard()
    await flushPromises()

    const courses = wrapper.findAll('.cursor-pointer')
    await courses[0].trigger('click')

    expect(mockPush).toHaveBeenCalledWith('/student/lessons/5')
  })

  it('navigates to course detail when course is clicked but no last lesson', async () => {
    const wrapper = mountDashboard()
    await flushPromises()

    const courses = wrapper.findAll('.cursor-pointer.group')
    await courses[1].trigger('click')

    expect(mockPush).toHaveBeenCalledWith('/courses/course-2')
  })

  it('isolates partial failures so healthy sections still render when another fails', async () => {
    StudentService.getDashboardProgress.mockRejectedValueOnce(new Error('Progress service unavailable'))
    QuizService.getMyQuizAttempts.mockResolvedValueOnce({
      data: {
        code: 1000,
        result: [
          { attemptId: 99, quizId: 7, quizTitle: 'Kanji N5 Quiz', score: 90, passed: true, submittedAt: '2026-12-01T10:00:00Z' }
        ]
      }
    })

    const wrapper = mountDashboard()
    await flushPromises()

    // Progress shows section error + retry
    expect(wrapper.find('[data-testid="progress-error"]').exists()).toBe(true)
    expect(wrapper.find('[data-testid="progress-error"]').text()).toContain('Progress service unavailable')

    // Courses and quiz attempts remain healthy
    expect(wrapper.find('[data-testid="courses-list"]').exists()).toBe(true)
    expect(wrapper.text()).toContain('Course 1')
    expect(wrapper.find('[data-testid="attempts-list"]').exists()).toBe(true)
    expect(wrapper.text()).toContain('Kanji N5 Quiz')
  })

  it('handles non-success API response codes (code !== 1000) as section errors instead of empty states', async () => {
    StudentService.getMyCourses.mockResolvedValueOnce({
      data: {
        code: 5000,
        message: 'Không thể truy vấn khóa học lúc này'
      }
    })

    const wrapper = mountDashboard()
    await flushPromises()

    expect(wrapper.find('[data-testid="courses-empty"]').exists()).toBe(false)
    expect(wrapper.find('[data-testid="courses-error"]').exists()).toBe(true)
    expect(wrapper.find('[data-testid="courses-error"]').text()).toContain('Không thể truy vấn khóa học lúc này')
    expect(wrapper.find('[data-testid="progress-stats"]').exists()).toBe(true)
  })

  it('retries only the failed section when section retry button is clicked', async () => {
    QuizService.getMyQuizAttempts
      .mockRejectedValueOnce(new Error('Quiz timeout'))
      .mockResolvedValueOnce({
        data: {
          code: 1000,
          result: [
            { attemptId: 10, quizId: 3, quizTitle: 'Grammar Retry Quiz', score: 85, passed: true }
          ]
        }
      })

    const wrapper = mountDashboard()
    await flushPromises()

    expect(wrapper.find('[data-testid="attempts-error"]').exists()).toBe(true)
    expect(StudentService.getDashboardProgress).toHaveBeenCalledTimes(1)
    expect(StudentService.getMyCourses).toHaveBeenCalledTimes(1)
    expect(QuizService.getMyQuizAttempts).toHaveBeenCalledTimes(1)

    await wrapper.find('[data-testid="attempts-retry"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-testid="attempts-error"]').exists()).toBe(false)
    expect(wrapper.find('[data-testid="attempts-list"]').exists()).toBe(true)
    expect(wrapper.text()).toContain('Grammar Retry Quiz')
    // Other sections were not re-fetched
    expect(StudentService.getDashboardProgress).toHaveBeenCalledTimes(1)
    expect(StudentService.getMyCourses).toHaveBeenCalledTimes(1)
    expect(QuizService.getMyQuizAttempts).toHaveBeenCalledTimes(2)
  })

  it('prevents out-of-order stale responses and late errors from overwriting newer data', async () => {
    const staleReq = createDeferred()
    const freshReq = createDeferred()
    const capturedSignals = []

    StudentService.getMyCourses
      .mockImplementationOnce((_, cfg) => {
        capturedSignals.push(cfg.signal)
        return staleReq.promise
      })
      .mockImplementationOnce((_, cfg) => {
        capturedSignals.push(cfg.signal)
        return freshReq.promise
      })

    const wrapper = mountDashboard()
    expect(capturedSignals[0].aborted).toBe(false)

    // Trigger a newer courses request before the first one finishes
    const secondCall = wrapper.vm.loadCourses()
    expect(capturedSignals[0].aborted).toBe(true)
    expect(capturedSignals[1].aborted).toBe(false)

    // Newer request resolves FIRST
    freshReq.resolve({
      data: {
        code: 1000,
        result: [{ courseId: 202, courseName: 'Fresh Course', progressPercent: 80 }]
      }
    })
    await secondCall
    await flushPromises()

    expect(wrapper.find('[data-testid="courses-loading"]').exists()).toBe(false)
    expect(wrapper.text()).toContain('Fresh Course')

    // Stale request resolves SECOND (simulating a transport that ignored abort signal)
    staleReq.resolve({
      data: {
        code: 1000,
        result: [{ courseId: 101, courseName: 'Stale Old Course', progressPercent: 10 }]
      }
    })
    await flushPromises()

    expect(wrapper.text()).toContain('Fresh Course')
    expect(wrapper.text()).not.toContain('Stale Old Course')
    expect(wrapper.find('[data-testid="courses-error"]').exists()).toBe(false)
    expect(wrapper.find('[data-testid="courses-loading"]').exists()).toBe(false)

    // Also verify a stale rejection cannot overwrite fresh progress data
    const staleProgress = createDeferred()
    const freshProgress = createDeferred()
    StudentService.getDashboardProgress
      .mockImplementationOnce(() => staleProgress.promise)
      .mockImplementationOnce(() => freshProgress.promise)

    const p1 = wrapper.vm.loadProgress()
    const p2 = wrapper.vm.loadProgress()
    freshProgress.resolve({
      data: {
        code: 1000,
        result: { totalEnrolledCourses: 5, totalCompletedLessons: 25, overallProgressPercent: 75 }
      }
    })
    await p2
    await flushPromises()

    staleProgress.reject(new Error('Stale progress failure'))
    await p1
    await flushPromises()

    expect(wrapper.find('[data-testid="progress-error"]').exists()).toBe(false)
    expect(wrapper.find('[data-testid="progress-stats"]').text()).toContain('75%')
  })

  it('aborts in-flight requests and ignores late responses on unmount', async () => {
    const pendingProgress = createDeferred()
    const pendingCourses = createDeferred()
    const pendingAttempts = createDeferred()

    const capturedSignals = []
    StudentService.getDashboardProgress.mockImplementationOnce((cfg) => {
      capturedSignals.push(cfg.signal)
      return pendingProgress.promise
    })
    StudentService.getMyCourses.mockImplementationOnce((_, cfg) => {
      capturedSignals.push(cfg.signal)
      return pendingCourses.promise
    })
    QuizService.getMyQuizAttempts.mockImplementationOnce((_, cfg) => {
      capturedSignals.push(cfg.signal)
      return pendingAttempts.promise
    })

    const wrapper = mountDashboard()
    expect(capturedSignals).toHaveLength(3)
    expect(capturedSignals.every((s) => s.aborted === false)).toBe(true)

    wrapper.unmount()

    expect(capturedSignals.every((s) => s.aborted === true)).toBe(true)

    // Late resolutions/rejections after unmount should not throw
    pendingProgress.resolve({ data: { code: 1000, result: { totalEnrolledCourses: 99 } } })
    pendingCourses.reject(new Error('Network error after unmount'))
    pendingAttempts.resolve({ data: { code: 5000, message: 'Late error' } })
    await flushPromises()
  })

  it('renders successful empty states cleanly when all endpoints return empty data', async () => {
    StudentService.getDashboardProgress.mockResolvedValueOnce({
      data: {
        code: 1000,
        result: {
          totalEnrolledCourses: 0,
          totalCompletedLessons: 0,
          overallProgressPercent: 0
        }
      }
    })
    StudentService.getMyCourses.mockResolvedValueOnce({
      data: { code: 1000, result: [] }
    })
    QuizService.getMyQuizAttempts.mockResolvedValueOnce({
      data: { code: 1000, result: [] }
    })

    const wrapper = mountDashboard()
    await flushPromises()

    expect(wrapper.find('[data-testid="progress-error"]').exists()).toBe(false)
    expect(wrapper.find('[data-testid="courses-error"]').exists()).toBe(false)
    expect(wrapper.find('[data-testid="attempts-error"]').exists()).toBe(false)

    expect(wrapper.find('[data-testid="progress-stats"]').text()).toContain('0%')
    expect(wrapper.find('[data-testid="courses-empty"]').exists()).toBe(true)
    expect(wrapper.find('[data-testid="courses-empty"]').text()).toContain('Chưa có khóa học nào')
    expect(wrapper.find('[data-testid="attempts-empty"]').exists()).toBe(true)
    expect(wrapper.find('[data-testid="attempts-empty"]').text()).toContain('Bạn chưa làm bài quiz nào.')
  })
})
