import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import QuizTakingPage from './QuizTakingPage.vue'
import { QuizService } from '@/services/quiz.service'

const mockPush = vi.fn()
let onBeforeRouteLeaveCallback = null

vi.mock('vue-router', () => ({
  useRoute: () => ({ params: { quizId: '1' } }),
  useRouter: () => ({ push: mockPush }),
  onBeforeRouteLeave: (cb) => { onBeforeRouteLeaveCallback = cb }
}))

vi.mock('@/services/quiz.service', () => ({
  QuizService: {
    getQuiz: vi.fn(),
    startQuiz: vi.fn(),
    submitQuiz: vi.fn()
  }
}))

describe('QuizTakingPage.vue', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    window.confirm = vi.fn(() => true)
    
    QuizService.getQuiz.mockResolvedValue({
      data: {
        code: 1000,
        result: {
          id: 1,
          title: 'Test Quiz',
          description: 'A mock quiz',
          timeLimitMinutes: 10,
          passingScore: 80,
          maxAttempts: 3,
          questions: [
            { id: 101, content: 'Q1', questionType: 'SINGLE_CHOICE', points: 10, answers: [{id: 1, content: 'A1'}, {id: 2, content: 'A2'}] },
            { id: 102, content: 'Q2', questionType: 'FILL_BLANK', points: 10, answers: [] }
          ]
        }
      }
    })
  })

  it('renders intro phase correctly', async () => {
    const wrapper = mount(QuizTakingPage, { global: { stubs: ['router-link'] } })
    await flushPromises()
    
    expect(wrapper.text()).toContain('Test Quiz')
    expect(wrapper.text()).toContain('2 câu hỏi')
    expect(wrapper.text()).toContain('10 phút')
    expect(wrapper.text()).toContain('Đạt: 80 điểm')
  })

  it('starts quiz and shows first question', async () => {
    QuizService.startQuiz.mockResolvedValue({
      data: { code: 1000, result: { attemptId: 999, startedAt: new Date().toISOString() } }
    })
    
    const wrapper = mount(QuizTakingPage, { global: { stubs: ['router-link'] } })
    await flushPromises()
    
    const startBtn = wrapper.findAll('button').find(b => b.text().includes('Bắt đầu làm bài'))
    await startBtn.trigger('click')
    await flushPromises()
    
    expect(QuizService.startQuiz).toHaveBeenCalledWith('1')
    
    // Quiz phase
    expect(wrapper.text()).toContain('Câu 1 (10 điểm)')
    expect(wrapper.text()).toContain('Q1')
    expect(wrapper.text()).toContain('A1')
  })

  it('submits quiz correctly', async () => {
    QuizService.startQuiz.mockResolvedValue({
      data: { code: 1000, result: { attemptId: 999, startedAt: new Date().toISOString() } }
    })
    QuizService.submitQuiz.mockResolvedValue({
      data: { code: 1000 }
    })
    
    const wrapper = mount(QuizTakingPage, { global: { stubs: ['router-link'] } })
    await flushPromises()
    
    await wrapper.findAll('button').find(b => b.text().includes('Bắt đầu làm bài')).trigger('click')
    await flushPromises()
    
    // Select answer for Q1
    const allButtons = wrapper.findAll('button')
    const a1Button = allButtons.find(b => b.text().includes('A1') || b.html().includes('A1'))
    await a1Button.trigger('click')
    
    // Next question
    await allButtons.find(b => b.text().includes('Câu tiếp theo')).trigger('click')
    
    // Q2
    expect(wrapper.text()).toContain('Q2')
    await wrapper.find('textarea').setValue('My answer')
    
    // Submit
    await wrapper.findAll('button').find(b => b.text().includes('Nộp bài')).trigger('click')
    await flushPromises()
    
    expect(QuizService.submitQuiz).toHaveBeenCalledWith('1', {
      attemptId: 999,
      answers: [
        { questionId: 101, answerId: 1 },
        { questionId: 102, userAnswerText: 'My answer' }
      ]
    })
    expect(mockPush).toHaveBeenCalledWith('/student/quizzes/1/result/999')
  })

  it('supports MULTIPLE_CHOICE checkbox toggle, deselection, progress calculation, navigation, and answerIds payload', async () => {
    QuizService.getQuiz.mockResolvedValue({
      data: {
        code: 1000,
        result: {
          id: 1,
          title: 'Mixed Quiz',
          description: 'Multi-type quiz',
          timeLimitMinutes: 10,
          passingScore: 70,
          maxAttempts: 3,
          questions: [
            {
              id: 201,
              content: 'Select all vowels',
              questionType: 'MULTIPLE_CHOICE',
              points: 20,
              answers: [
                { id: 11, content: 'あ' },
                { id: 12, content: 'か' },
                { id: 13, content: 'い' }
              ]
            },
            {
              id: 202,
              content: 'True or False question',
              questionType: 'TRUE_FALSE',
              points: 10,
              answers: [
                { id: 21, content: 'Đúng' },
                { id: 22, content: 'Sai' }
              ]
            },
            {
              id: 203,
              content: 'Fill in the blank',
              questionType: 'FILL_BLANK',
              points: 10,
              answers: []
            }
          ]
        }
      }
    })
    QuizService.startQuiz.mockResolvedValue({
      data: { code: 1000, result: { attemptId: 888, startedAt: new Date().toISOString() } }
    })
    QuizService.submitQuiz.mockResolvedValue({
      data: { code: 1000 }
    })

    const wrapper = mount(QuizTakingPage, { global: { stubs: ['router-link'] } })
    await flushPromises()

    await wrapper.findAll('button').find(b => b.text().includes('Bắt đầu làm bài')).trigger('click')
    await flushPromises()

    // Q1: MULTIPLE_CHOICE renders checkbox options instead of textarea
    expect(wrapper.text()).toContain('Chọn nhiều')
    expect(wrapper.find('textarea').exists()).toBe(false)
    const checkboxes = wrapper.findAll('button[role="checkbox"]')
    expect(checkboxes).toHaveLength(3)
    expect(wrapper.find('[style*="width: 0%"]').exists()).toBe(true)

    // Toggle first and third options without affecting each other
    await checkboxes[0].trigger('click')
    expect(checkboxes[0].attributes('aria-checked')).toBe('true')
    expect(checkboxes[0].classes()).toContain('border-stitch-primary')
    expect(wrapper.find('[style*="width: 33%"]').exists()).toBe(true)

    await checkboxes[2].trigger('click')
    expect(checkboxes[0].attributes('aria-checked')).toBe('true')
    expect(checkboxes[1].attributes('aria-checked')).toBe('false')
    expect(checkboxes[2].attributes('aria-checked')).toBe('true')
    expect(wrapper.find('[style*="width: 33%"]').exists()).toBe(true)

    // Deselect both options -> progress returns to 0%
    await checkboxes[0].trigger('click')
    expect(checkboxes[0].attributes('aria-checked')).toBe('false')
    expect(checkboxes[2].attributes('aria-checked')).toBe('true')
    expect(wrapper.find('[style*="width: 33%"]').exists()).toBe(true)

    await checkboxes[2].trigger('click')
    expect(checkboxes[2].attributes('aria-checked')).toBe('false')
    expect(wrapper.find('[style*="width: 0%"]').exists()).toBe(true)

    // Re-select options 11 and 13
    await checkboxes[0].trigger('click')
    await checkboxes[2].trigger('click')
    expect(wrapper.find('[style*="width: 33%"]').exists()).toBe(true)

    // Navigate to Q2 (TRUE_FALSE), select option, then go Back to verify Q1 selections persist
    await wrapper.findAll('button').find(b => b.text().includes('Câu tiếp theo')).trigger('click')
    expect(wrapper.text()).toContain('True or False question')
    await wrapper.findAll('button').find(b => b.text().includes('Đúng')).trigger('click')
    expect(wrapper.find('[style*="width: 67%"]').exists()).toBe(true)

    await wrapper.findAll('button').find(b => b.text().includes('Quay lại')).trigger('click')
    const checkboxesAfterBack = wrapper.findAll('button[role="checkbox"]')
    expect(checkboxesAfterBack[0].attributes('aria-checked')).toBe('true')
    expect(checkboxesAfterBack[1].attributes('aria-checked')).toBe('false')
    expect(checkboxesAfterBack[2].attributes('aria-checked')).toBe('true')

    // Navigate forward to Q3 (FILL_BLANK) and fill text answer
    await wrapper.findAll('button').find(b => b.text().includes('Câu tiếp theo')).trigger('click')
    await wrapper.findAll('button').find(b => b.text().includes('Câu tiếp theo')).trigger('click')
    expect(wrapper.text()).toContain('Fill in the blank')
    await wrapper.find('textarea').setValue('nihongo')
    expect(wrapper.find('[style*="width: 100%"]').exists()).toBe(true)

    // Submit and verify serialized payload
    await wrapper.findAll('button').find(b => b.text().includes('Nộp bài')).trigger('click')
    await flushPromises()

    expect(QuizService.submitQuiz).toHaveBeenCalledWith('1', {
      attemptId: 888,
      answers: [
        { questionId: 201, answerIds: [11, 13] },
        { questionId: 202, answerId: 21 },
        { questionId: 203, userAnswerText: 'nihongo' }
      ]
    })
    expect(mockPush).toHaveBeenCalledWith('/student/quizzes/1/result/888')
  })
})
