import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import LessonLearningPage from './LessonLearningPage.vue'
import { LearningService } from '@/services/learning.service'

// Mock vue-router
vi.mock('vue-router', () => ({
  useRoute: () => ({
    params: { id: '1' }
  }),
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

// Mock Sidebar component because it's rendering too many things that we don't need to test here
const LearningCurriculumSidebarStub = {
  template: '<div class="sidebar-stub"></div>'
}

describe('LessonLearningPage.vue', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    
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
  })

  it('renders lesson detail correctly', async () => {
    const wrapper = mount(LessonLearningPage, {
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
    const wrapper = mount(LessonLearningPage, {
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

    const wrapper = mount(LessonLearningPage, {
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

    const wrapper = mount(LessonLearningPage, {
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
    expect(LearningService.getLessonCurriculum).toHaveBeenCalledWith(1, { size: 50 })
    expect(wrapper.find('[data-testid="stub-page"]').text()).toBe('0')

    // Trigger page change -> fails first
    await wrapper.find('[data-testid="stub-next"]').trigger('click')
    await flushPromises()
    expect(LearningService.getLessonCurriculum).toHaveBeenLastCalledWith(1, { page: 1, size: 50 })
    expect(wrapper.find('[data-testid="stub-error"]').text()).toContain('Không thể tải chương trình học')

    // Retry -> succeeds
    await wrapper.find('[data-testid="stub-retry"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-testid="stub-page"]').text()).toBe('1')
  })
})
