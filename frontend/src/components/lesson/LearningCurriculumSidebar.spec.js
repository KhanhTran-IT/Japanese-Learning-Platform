import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount } from '@vue/test-utils'
import LearningCurriculumSidebar from './LearningCurriculumSidebar.vue'

const pushMock = vi.fn()
vi.mock('vue-router', () => ({
  useRouter: () => ({
    push: pushMock
  })
}))

describe('LearningCurriculumSidebar.vue', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('renders loading state', () => {
    const wrapper = mount(LearningCurriculumSidebar, {
      props: { isLoading: true }
    })
    expect(wrapper.text()).toContain('Đang tải chương trình...')
  })

  it('renders error state and emits retry when clicking retry button', async () => {
    const wrapper = mount(LearningCurriculumSidebar, {
      props: { errorMsg: 'Lỗi tải dữ liệu' }
    })
    expect(wrapper.text()).toContain('Lỗi tải dữ liệu')

    await wrapper.find('[data-testid="curriculum-retry-btn"]').trigger('click')
    expect(wrapper.emitted('retry')).toHaveLength(1)
  })

  it('renders empty state when curriculum has no sections', () => {
    const wrapper = mount(LearningCurriculumSidebar, {
      props: {
        curriculum: { courseTitle: 'Empty Course', sections: [], currentPage: 0, totalPages: 0 }
      }
    })
    expect(wrapper.text()).toContain('Không có dữ liệu chương trình học.')
    expect(wrapper.find('[data-testid="curriculum-pagination"]').exists()).toBe(false)
  })

  it('renders pagination controls when totalPages > 1 and emits page-change events', async () => {
    const wrapper = mount(LearningCurriculumSidebar, {
      props: {
        currentLessonId: 10,
        curriculum: {
          courseTitle: 'Large N3 Course',
          currentPage: 1,
          pageSize: 50,
          totalPages: 4,
          totalElements: 180,
          sections: [
            {
              id: 5,
              title: 'Kanji N3',
              sortOrder: 5,
              lessons: [
                { id: 10, title: 'Lesson 10', durationMinutes: 12, isPreview: false, isCompleted: false },
                { id: 11, title: 'Lesson 11', durationMinutes: 8, isPreview: true, isCompleted: true }
              ]
            }
          ]
        }
      }
    })

    expect(wrapper.text()).toContain('Chương 5: Kanji N3')
    expect(wrapper.text()).toContain('Trang 2 / 4')

    const prevBtn = wrapper.find('[data-testid="curriculum-prev-page-btn"]')
    const nextBtn = wrapper.find('[data-testid="curriculum-next-page-btn"]')
    expect(prevBtn.attributes('disabled')).toBeUndefined()
    expect(nextBtn.attributes('disabled')).toBeUndefined()

    await prevBtn.trigger('click')
    await nextBtn.trigger('click')

    expect(wrapper.emitted('page-change')).toEqual([[0], [2]])
  })

  it('navigates when clicking a different lesson', async () => {
    const wrapper = mount(LearningCurriculumSidebar, {
      props: {
        currentLessonId: 10,
        curriculum: {
          courseTitle: 'Course',
          currentPage: 0,
          totalPages: 1,
          sections: [
            {
              id: 1,
              title: 'Intro',
              sortOrder: 1,
              lessons: [{ id: 11, title: 'Lesson 11', durationMinutes: 5, isPreview: false, isCompleted: false }]
            }
          ]
        }
      }
    })

    await wrapper.find('a').trigger('click')
    expect(pushMock).toHaveBeenCalledWith('/student/lessons/11')
  })
})
