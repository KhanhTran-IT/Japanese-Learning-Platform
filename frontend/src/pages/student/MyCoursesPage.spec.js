import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createRouter, createWebHistory } from 'vue-router'
import MyCoursesPage from './MyCoursesPage.vue'
import { StudentService } from '@/services/student.service'
import { OrderService } from '@/services/order.service'

vi.mock('@/services/student.service', () => ({
  StudentService: {
    getMyCourses: vi.fn()
  }
}))

vi.mock('@/services/order.service', () => ({
  OrderService: {
    getMyOrders: vi.fn()
  }
}))

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/student/my-courses', component: MyCoursesPage },
    { path: '/courses', component: { template: '<div>Courses</div>' } },
    { path: '/student/orders', component: { template: '<div>Orders</div>' } },
    { path: '/checkout/:orderId', component: { template: '<div>Checkout</div>' } },
    { path: '/student/lessons/:lessonId', component: { template: '<div>Lesson</div>' } }
  ]
})

describe('MyCoursesPage.vue', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  const mountComponent = async () => {
    const wrapper = mount(MyCoursesPage, {
      global: {
        plugins: [router],
        stubs: {
          MyCourseCard: {
            props: ['course'],
            template: '<div class="mock-course-card">{{ course.title }}</div>'
          }
        }
      }
    })
    await flushPromises()
    return wrapper
  }

  it('shows loading state while fetching courses', async () => {
    StudentService.getMyCourses.mockImplementation(() => new Promise(resolve => setTimeout(resolve, 100)))
    OrderService.getMyOrders.mockResolvedValue({ data: { code: 1000, result: [] } })

    const wrapper = mount(MyCoursesPage, {
      global: {
        plugins: [router]
      }
    })

    expect(wrapper.text()).toContain('Đang tải danh sách khóa học...')
  })

  it('renders error state and retries fetching current page when clicking retry', async () => {
    StudentService.getMyCourses.mockRejectedValueOnce(new Error('Network down'))
    OrderService.getMyOrders.mockResolvedValue({ data: { code: 1000, result: [] } })

    const wrapper = await mountComponent()

    expect(wrapper.text()).toContain('Không thể tải danh sách khóa học')
    const retryBtn = wrapper.findAll('button').find(b => b.text().includes('Thử lại'))
    expect(retryBtn).toBeTruthy()

    const page0 = Object.assign(
      [{ courseId: 1, title: 'N5 Foundation' }],
      { currentPage: 0, pageSize: 12, totalPages: 1, totalElements: 1 }
    )
    StudentService.getMyCourses.mockResolvedValueOnce({
      data: { code: 1000, result: page0 }
    })

    await retryBtn.trigger('click')
    await flushPromises()

    expect(StudentService.getMyCourses).toHaveBeenCalledTimes(2)
    expect(StudentService.getMyCourses).toHaveBeenLastCalledWith({ page: 0, size: 12 })
    expect(wrapper.text()).toContain('N5 Foundation')
  })

  it('renders empty state when student has no enrolled courses', async () => {
    const emptyPage = Object.assign([], { currentPage: 0, pageSize: 12, totalPages: 0, totalElements: 0 })
    StudentService.getMyCourses.mockResolvedValue({ data: { code: 1000, result: emptyPage } })
    OrderService.getMyOrders.mockResolvedValue({ data: { code: 1000, result: [] } })

    const wrapper = await mountComponent()

    expect(wrapper.text()).toContain('Bạn chưa ghi danh khóa học nào')
    expect(wrapper.find('[data-testid="my-courses-pagination"]').exists()).toBe(false)
  })

  it('supports paginated navigation across course pages and uses bounded pending orders query', async () => {
    const page0 = Object.assign(
      [{ courseId: 10, title: 'N5 Page 0' }],
      { currentPage: 0, pageSize: 12, totalPages: 2, totalElements: 13 }
    )
    const page1 = Object.assign(
      [{ courseId: 11, title: 'N4 Page 1' }],
      { currentPage: 1, pageSize: 12, totalPages: 2, totalElements: 13 }
    )

    StudentService.getMyCourses
      .mockResolvedValueOnce({ data: { code: 1000, result: page0 } })
      .mockResolvedValueOnce({ data: { code: 1000, result: page1 } })
      .mockResolvedValueOnce({ data: { code: 1000, result: page0 } })

    OrderService.getMyOrders.mockResolvedValue({
      data: {
        code: 1000,
        result: [
          {
            id: 901,
            orderCode: 'ORD-PEND-901',
            status: 'PENDING',
            items: [{ courseId: 99, courseTitle: 'N3 Intensive' }]
          }
        ]
      }
    })

    const wrapper = await mountComponent()

    expect(StudentService.getMyCourses).toHaveBeenCalledWith({ page: 0, size: 12 })
    expect(OrderService.getMyOrders).toHaveBeenCalledWith({ page: 0, size: 5 })
    expect(wrapper.text()).toContain('Bạn có 1 đơn hàng đang chờ thanh toán')
    expect(wrapper.text()).toContain('N5 Page 0')
    expect(wrapper.text()).toContain('Trang 1 / 2')

    const nextBtn = wrapper.find('[data-testid="my-courses-next-btn"]')
    await nextBtn.trigger('click')
    await flushPromises()

    expect(StudentService.getMyCourses).toHaveBeenCalledWith({ page: 1, size: 12 })
    expect(wrapper.text()).toContain('N4 Page 1')
    expect(wrapper.text()).toContain('Trang 2 / 2')

    const prevBtn = wrapper.find('[data-testid="my-courses-prev-btn"]')
    await prevBtn.trigger('click')
    await flushPromises()

    expect(StudentService.getMyCourses).toHaveBeenLastCalledWith({ page: 0, size: 12 })
    expect(wrapper.text()).toContain('N5 Page 0')
  })
})
