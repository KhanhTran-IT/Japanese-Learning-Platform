import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { reactive, nextTick } from 'vue'
import { mount, flushPromises } from '@vue/test-utils'
import LessonLearningPage from './LessonLearningPage.vue'
import { LearningService } from '@/services/learning.service'
import { QuizService } from '@/services/quiz.service'

const mockRoute = reactive({
  params: { id: '1' }
})

// Mock vue-router
vi.mock('vue-router', () => ({
  useRoute: () => mockRoute,
  useRouter: () => ({
    push: vi.fn()
  })
}))

// Mock LearningService
vi.mock('@/services/learning.service', () => ({
  LearningService: {
    getLessonDetail: vi.fn(),
    updateProgress: vi.fn(),
    completeLesson: vi.fn(),
    getLessonResources: vi.fn(),
    getLessonCurriculum: vi.fn()
  }
}))

vi.mock('@/services/quiz.service', () => ({
  QuizService: {
    getLessonQuizzes: vi.fn()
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

// Mock Sidebar component because it's rendering too many things that we don't need to test here
const LearningCurriculumSidebarStub = {
  template: '<div class="sidebar-stub"></div>'
}

describe('LessonLearningPage.vue', () => {
  const mountedWrappers = []
  const mountPage = (options = {}) => {
    const wrapper = mount(LessonLearningPage, options)
    mountedWrappers.push(wrapper)
    return wrapper
  }

  afterEach(() => {
    while (mountedWrappers.length > 0) {
      mountedWrappers.pop().unmount()
    }
  })

  beforeEach(() => {
    vi.clearAllMocks()
    mockRoute.params.id = '1'
    
    LearningService.getLessonDetail.mockResolvedValue({
      data: {
        code: 1000,
        result: {
          id: 1,
          title: 'Test Lesson',
          content: 'Test content',
          durationMinutes: 10,
          isCompleted: false,
          watchedPercent: 0
        }
      }
    })
    
    LearningService.completeLesson.mockResolvedValue({
      data: {
        code: 1000,
        result: null
      }
    })
    
    LearningService.getLessonResources.mockResolvedValue({
      data: {
        code: 1000,
        result: []
      }
    })

    LearningService.getLessonCurriculum.mockResolvedValue({
      data: {
        code: 1000,
        result: {
          courseId: 1,
          courseTitle: 'Test Course',
          sections: [],
          previousLessonId: null,
          nextLessonId: null
        }
      }
    })

    QuizService.getLessonQuizzes.mockResolvedValue({
      data: {
        code: 1000,
        result: []
      }
    })
  })

  it('renders lesson detail correctly', async () => {
    const wrapper = mountPage({
      global: {
        stubs: {
          'router-link': true,
          'LearningCurriculumSidebar': LearningCurriculumSidebarStub
        }
      }
    })

    await flushPromises()

    // Title is rendered
    expect(wrapper.find('h1').text()).toContain('Test Lesson')
    
    // Content tab is active by default
    const contentTab = wrapper.findAll('button').find(b => b.text().includes('Nội dung'))
    expect(contentTab.classes()).toContain('border-stitch-accent')
    
    // Content is rendered
    expect(wrapper.text()).toContain('Test content')
  })

  it('updates state when lesson is marked as completed', async () => {
    const wrapper = mountPage({
      global: {
        stubs: {
          'router-link': true,
          'LearningCurriculumSidebar': LearningCurriculumSidebarStub
        }
      }
    })

    await flushPromises()

    // Switch to progress tab
    const progressTabBtn = wrapper.findAll('button').find(b => b.text().includes('Tiến độ'))
    await progressTabBtn.trigger('click')

    // Find and click complete button
    const buttons = wrapper.findAll('button')
    const completeBtn = buttons.find(b => b.text().includes('Đánh dấu xong bài học'))
    await completeBtn.trigger('click')
    
    await flushPromises()

    expect(LearningService.completeLesson).toHaveBeenCalledWith(1)
    
    // Check if state is updated
    const completedBtnAfter = wrapper.findAll('button').find(b => b.text().includes('Đã hoàn thành'))
    expect(completedBtnAfter.exists()).toBe(true)
    expect(completedBtnAfter.attributes('disabled')).toBeDefined()
  })

  it('displays error if lesson detail fetch fails', async () => {
    LearningService.getLessonDetail.mockRejectedValue({
      response: {
        data: { message: 'Bạn chưa ghi danh khóa học này' },
        status: 403
      }
    })

    const wrapper = mountPage({
      global: {
        stubs: {
          'router-link': true,
          'LearningCurriculumSidebar': LearningCurriculumSidebarStub
        }
      }
    })

    await flushPromises()

    expect(wrapper.text()).toContain('Không thể truy cập')
    expect(wrapper.text()).toContain('Bạn chưa ghi danh khóa học này')
  })

  it('requests bounded curriculum page and handles page-change and retry events from sidebar', async () => {
    LearningService.getLessonCurriculum
      .mockResolvedValueOnce({
        data: {
          code: 1000,
          result: {
            courseId: 1,
            courseTitle: 'Large Course',
            currentLessonId: 1,
            previousLessonId: null,
            nextLessonId: 2,
            currentPage: 0,
            pageSize: 50,
            totalPages: 3,
            totalElements: 120,
            sections: [{ id: 10, title: 'Sec 1', sortOrder: 1, lessons: [{ id: 1, title: 'L1', durationMinutes: 5, isPreview: true, isCompleted: false }] }]
          }
        }
      })
      .mockRejectedValueOnce(new Error('Network error'))
      .mockResolvedValueOnce({
        data: {
          code: 1000,
          result: {
            courseId: 1,
            courseTitle: 'Large Course',
            currentLessonId: 1,
            previousLessonId: null,
            nextLessonId: 2,
            currentPage: 1,
            pageSize: 50,
            totalPages: 3,
            totalElements: 120,
            sections: [{ id: 11, title: 'Sec 2', sortOrder: 2, lessons: [{ id: 51, title: 'L51', durationMinutes: 5, isPreview: false, isCompleted: false }] }]
          }
        }
      })

    const wrapper = mountPage({
      global: {
        stubs: {
          'router-link': true,
          'LearningCurriculumSidebar': {
            props: ['curriculum', 'currentLessonId', 'isLoading', 'errorMsg'],
            emits: ['page-change', 'retry'],
            template: `
              <div class="sidebar-stub">
                <span data-testid="stub-page">{{ curriculum?.currentPage }}</span>
                <span data-testid="stub-error">{{ errorMsg }}</span>
                <button data-testid="stub-next" @click="$emit('page-change', 1)">Next</button>
                <button data-testid="stub-retry" @click="$emit('retry')">Retry</button>
              </div>
            `
          }
        }
      }
    })

    await flushPromises()
    expect(LearningService.getLessonCurriculum).toHaveBeenCalledWith(
      1,
      { size: 50 },
      expect.objectContaining({ signal: expect.any(AbortSignal) })
    )
    expect(wrapper.find('[data-testid="stub-page"]').text()).toBe('0')

    // Trigger page change -> fails first
    await wrapper.find('[data-testid="stub-next"]').trigger('click')
    await flushPromises()
    expect(LearningService.getLessonCurriculum).toHaveBeenLastCalledWith(
      1,
      { page: 1, size: 50 },
      expect.objectContaining({ signal: expect.any(AbortSignal) })
    )
    expect(wrapper.find('[data-testid="stub-error"]').text()).toContain('Không thể tải chương trình học')

    // Retry -> succeeds
    await wrapper.find('[data-testid="stub-retry"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-testid="stub-page"]').text()).toBe('1')
  })

  it('ignores out-of-order stale lesson detail, resources, curriculum, and quiz responses during rapid navigation', async () => {
    const lesson1Detail = createDeferred()
    const lesson2Detail = createDeferred()
    const lesson1Resources = createDeferred()
    const lesson2Resources = createDeferred()
    const lesson1Curriculum = createDeferred()
    const lesson2Curriculum = createDeferred()
    const lesson1Quizzes = createDeferred()
    const lesson2Quizzes = createDeferred()

    const capturedSignals = []

    LearningService.getLessonDetail.mockImplementation((id, cfg) => {
      capturedSignals.push({ type: 'detail', id, signal: cfg?.signal })
      return Number(id) === 1 ? lesson1Detail.promise : lesson2Detail.promise
    })
    LearningService.getLessonResources.mockImplementation((id, _params, cfg) => {
      capturedSignals.push({ type: 'resources', id, signal: cfg?.signal })
      return Number(id) === 1 ? lesson1Resources.promise : lesson2Resources.promise
    })
    LearningService.getLessonCurriculum.mockImplementation((id, _params, cfg) => {
      capturedSignals.push({ type: 'curriculum', id, signal: cfg?.signal })
      return Number(id) === 1 ? lesson1Curriculum.promise : lesson2Curriculum.promise
    })
    QuizService.getLessonQuizzes.mockImplementation((id, cfg) => {
      capturedSignals.push({ type: 'quizzes', id, signal: cfg?.signal })
      return Number(id) === 1 ? lesson1Quizzes.promise : lesson2Quizzes.promise
    })

    const wrapper = mountPage({
      global: {
        stubs: {
          'router-link': true,
          'LearningCurriculumSidebar': {
            props: ['curriculum', 'currentLessonId', 'isLoading', 'errorMsg'],
            template: '<div class="sidebar-stub" data-testid="sidebar-course">{{ curriculum?.courseTitle }}</div>'
          }
        }
      }
    })

    // Lesson 1 detail resolves first so secondary requests for lesson 1 start
    lesson1Detail.resolve({
      data: {
        code: 1000,
        result: { id: 1, title: 'Lesson 1 Title', content: 'Lesson 1 Content', durationMinutes: 5, watchedPercent: 10, isCompleted: false }
      }
    })
    await flushPromises()

    // Rapidly navigate to Lesson 2 before Lesson 1 secondary requests finish
    mockRoute.params.id = '2'
    await nextTick()

    // Lesson 1 in-flight signals must be aborted
    expect(capturedSignals.filter(s => Number(s.id) === 1).every(s => s.signal?.aborted)).toBe(true)

    // Lesson 2 resolves first (faster network response)
    lesson2Detail.resolve({
      data: {
        code: 1000,
        result: { id: 2, title: 'Lesson 2 Title', content: 'Lesson 2 Content', durationMinutes: 12, watchedPercent: 50, isCompleted: false }
      }
    })
    await flushPromises()

    lesson2Resources.resolve({ data: { code: 1000, result: [{ id: 200, title: 'Doc 2', fileUrl: 'https://example.com/2.pdf', resourceType: 'PDF' }] } })
    lesson2Curriculum.resolve({ data: { code: 1000, result: { courseId: 1, courseTitle: 'Course 2', sections: [], currentPage: 0, totalPages: 1 } } })
    lesson2Quizzes.resolve({ data: { code: 1000, result: [{ id: 22, title: 'Quiz 2', totalQuestions: 5, passScorePercentage: 80 }] } })
    await flushPromises()

    // Now stale Lesson 1 responses resolve/reject out of order — MUST be ignored
    lesson1Resources.resolve({ data: { code: 1000, result: [{ id: 100, title: 'Stale Doc 1', fileUrl: 'https://example.com/1.pdf', resourceType: 'PDF' }] } })
    lesson1Curriculum.resolve({ data: { code: 1000, result: { courseId: 1, courseTitle: 'Stale Course 1', sections: [] } } })
    lesson1Quizzes.reject(new Error('Stale quiz error'))
    await flushPromises()

    expect(wrapper.find('h1').text()).toContain('Lesson 2 Title')
    expect(wrapper.text()).toContain('Lesson 2 Content')
    expect(wrapper.text()).toContain('Doc 2')
    expect(wrapper.text()).not.toContain('Stale Doc 1')
    expect(wrapper.find('[data-testid="sidebar-course"]').text()).toBe('Course 2')
    expect(wrapper.text()).toContain('Quiz 2')
    expect(wrapper.text()).not.toContain('Không thể tải danh sách bài tập.')
    wrapper.unmount()
  })

  it('ignores stale lesson detail error when rapid navigation succeeds and aborts requests on unmount', async () => {
    const lesson1Detail = createDeferred()
    const lesson2Detail = createDeferred()
    const lesson2Resources = createDeferred()
    const activeSignals = []

    LearningService.getLessonDetail.mockImplementation((id, cfg) => {
      activeSignals.push({ type: 'detail', id, signal: cfg?.signal })
      return Number(id) === 1 ? lesson1Detail.promise : lesson2Detail.promise
    })
    LearningService.getLessonResources.mockImplementation((id, _params, cfg) => {
      activeSignals.push({ type: 'resources', id, signal: cfg?.signal })
      return lesson2Resources.promise
    })

    const wrapper = mountPage({
      global: {
        stubs: {
          'router-link': true,
          'LearningCurriculumSidebar': LearningCurriculumSidebarStub
        }
      }
    })

    // Navigate rapidly to lesson 2 while lesson 1 detail is still pending
    mockRoute.params.id = '2'
    await nextTick()

    // Lesson 2 succeeds
    lesson2Detail.resolve({
      data: {
        code: 1000,
        result: { id: 2, title: 'Fresh Lesson 2', content: 'Fresh Content 2', durationMinutes: 8, watchedPercent: 0, isCompleted: false }
      }
    })
    await flushPromises()

    // Stale lesson 1 request rejects with 403 AFTER lesson 2 succeeded — must be ignored
    lesson1Detail.reject({
      response: { status: 403, data: { message: 'Stale 403 error' } }
    })
    await flushPromises()

    expect(wrapper.find('h1').text()).toContain('Fresh Lesson 2')
    expect(wrapper.text()).not.toContain('Stale 403 error')
    expect(wrapper.text()).not.toContain('Không thể truy cập')

    // Unmount aborts all remaining tracked signals (including in-flight lesson 2 resources)
    wrapper.unmount()
    expect(activeSignals.length).toBeGreaterThanOrEqual(3)
    expect(activeSignals.every(entry => entry.signal?.aborted)).toBe(true)
  })

  it('paginates lesson resources and navigates across resource pages', async () => {
    const page0 = Object.assign(
      [{ id: 101, title: 'Resource Page 0', resourceType: 'PDF', fileUrl: 'https://example.com/0.pdf', fileSize: 1024 }],
      { currentPage: 0, pageSize: 20, totalPages: 2, totalElements: 25 }
    )
    const page1 = Object.assign(
      [{ id: 102, title: 'Resource Page 1', resourceType: 'PDF', fileUrl: 'https://example.com/1.pdf', fileSize: 2048 }],
      { currentPage: 1, pageSize: 20, totalPages: 2, totalElements: 25 }
    )

    LearningService.getLessonResources
      .mockResolvedValueOnce({ data: { code: 1000, result: page0 } })
      .mockResolvedValueOnce({ data: { code: 1000, result: page1 } })

    const wrapper = mountPage({
      global: {
        stubs: {
          'router-link': true,
          'LearningCurriculumSidebar': LearningCurriculumSidebarStub
        }
      }
    })

    await flushPromises()
    expect(LearningService.getLessonResources).toHaveBeenCalledWith(
      1,
      { page: 0, size: 20 },
      expect.objectContaining({ signal: expect.any(AbortSignal) })
    )
    expect(wrapper.text()).toContain('Resource Page 0')
    expect(wrapper.find('[data-testid="lesson-resources-pagination"]').exists()).toBe(true)
    expect(wrapper.text()).toContain('Trang 1 / 2')

    await wrapper.find('[data-testid="lesson-resources-next-btn"]').trigger('click')
    await flushPromises()

    expect(LearningService.getLessonResources).toHaveBeenLastCalledWith(
      1,
      { page: 1, size: 20 },
      expect.objectContaining({ signal: expect.any(AbortSignal) })
    )
    expect(wrapper.text()).toContain('Resource Page 1')
    expect(wrapper.text()).toContain('Trang 2 / 2')
  })
})
