import { expect, test } from '@playwright/test'
import { readFileSync } from 'node:fs'

const department = { id: 'ui-department', name: '计算机学院', status: 1, sort: 10 }
const otherDepartment = { id: 'ui-department-other', name: '法学院', status: 1, sort: 20 }
const major = {
  id: 'ui-major',
  name: '计算机科学与技术',
  code: '0812',
  courseNo: '081200',
  departmentId: department.id,
  departmentName: department.name,
  status: 1,
  sort: 10
}
const otherMajor = {
  id: 'ui-major-other',
  name: '法学',
  code: '0301',
  courseNo: '030100',
  departmentId: otherDepartment.id,
  departmentName: otherDepartment.name,
  status: 1,
  sort: 20
}
const classes = [
  { id: 'ui-class-01', majorId: major.id, majorName: major.name, classNumber: '01', status: 1, sortOrder: 10 },
  { id: 'ui-class-02', majorId: major.id, majorName: major.name, classNumber: '02', status: 1, sortOrder: 20 },
  { id: 'ui-class-other-01', majorId: otherMajor.id, majorName: otherMajor.name, classNumber: '01', status: 1, sortOrder: 10 },
  { id: 'ui-class-other-02', majorId: otherMajor.id, majorName: otherMajor.name, classNumber: '02', status: 1, sortOrder: 20 }
]
const assessmentMethods = [
  { id: 'ui-assessment-exam', name: '考试（平时成绩 + 期末考试）', status: 1, sortOrder: 10 },
  { id: 'ui-assessment-process', name: '考查（过程性评价）', status: 1, sortOrder: 20 }
]
const courseCategories = [
  { id: 'ui-category-core', name: '专业核心课', status: 1, sortOrder: 20 }
]
const announcementTypes = [
  { id: 'ui-announcement-system', name: '系统通知', status: 1, sortOrder: 10 }
]
const course = {
  id: 'ui-course',
  name: 'UI 自动化测试课程',
  courseNo: major.courseNo,
  majorCode: major.code,
  classId: classes[0].id,
  classNumber: classes[0].classNumber,
  semester: '2026 秋季',
  departmentId: department.id,
  status: 'PUBLISHED',
  categoryId: courseCategories[0].id,
  assessmentMethod: assessmentMethods[0].name,
  joinCode: 'ABCD2345',
  teacherId: 'ui-teacher',
  teacherName: '测试教师'
}

const pageCases = [
  { path: 'pages/login', title: '登录页' },
  { path: 'pages/home', title: '学习概览', role: 'student' },
  { path: 'pages/courses', title: '课程', role: 'student' },
  { path: 'pages/course-detail', title: '课程空间', role: 'teacher', query: 'courseId=ui-course' },
  { path: 'pages/course-edit', title: '编辑课程', role: 'teacher', query: 'courseId=ui-edit-course' },
  { path: 'pages/course-members', title: '课程成员', role: 'teacher', query: 'courseId=ui-course' },
  { path: 'pages/course-applications', title: '加入申请', role: 'teacher', query: 'courseId=ui-course' },
  { path: 'pages/quiz-list', title: '测验', role: 'student', query: 'courseId=ui-course' },
  { path: 'pages/quiz-attempt', title: '开始测验', role: 'student', query: 'quizId=ui-quiz&attemptId=ui-attempt' },
  { path: 'pages/question-bank', title: '题库', role: 'teacher', query: 'courseId=ui-course' },
  { path: 'pages/question-generator', title: 'AI 出题', role: 'teacher', query: 'courseId=ui-course' },
  { path: 'pages/discussion-list', title: '课程讨论', role: 'student', query: 'courseId=ui-course' },
  { path: 'pages/discussion-detail', title: '研讨空间', role: 'student', query: 'discussionId=ui-discussion' },
  { path: 'pages/vote-list', title: '课程投票', role: 'teacher', query: 'courseId=ui-course' },
  { path: 'pages/vote-detail', title: '参与投票', role: 'student', query: 'voteId=ui-vote' },
  { path: 'pages/materials', title: '课程资料', role: 'student', query: 'courseId=ui-course' },
  { path: 'pages/notifications', title: '通知中心', role: 'student' },
  { path: 'pages/profile', title: '我的空间', role: 'student' },
  { path: 'pages/admin', title: '管理工作台', role: 'admin' },
  { path: 'pages/admin-users', title: '用户与角色', role: 'admin' },
  { path: 'pages/admin-tools', title: '审核与系统管理', role: 'admin' }
]

function currentUser(role) {
  return {
    id: `ui-${role}`,
    account: `ui-${role}`,
    name: '自动化检查',
    roles: [role],
    permissions: role === 'teacher' ? [
      'menu.courses', 'menu.assessment', 'menu.question-bank', 'menu.discussion',
      'menu.votes', 'menu.materials', 'menu.ai', 'menu.notifications',
      'course.read', 'course.create', 'course.manage', 'course.review', 'course.archive',
      'course.applications.manage', 'course.members.read', 'course.members.manage',
      'assessment.read', 'assessment.manage', 'assessment.grade',
      'question-bank.read', 'question-bank.manage',
      'discussion.read', 'discussion.manage', 'discussion.moderate',
      'vote.read', 'vote.manage', 'material.read', 'material.manage',
      'notification.read', 'notification.manage', 'ai.use', 'ai.teach'
    ] : role === 'student' ? [
      'menu.courses', 'menu.assessment', 'menu.discussion', 'menu.votes',
      'menu.materials', 'menu.ai', 'menu.notifications',
      'course.read', 'course.join', 'assessment.read', 'assessment.take',
      'discussion.read', 'discussion.participate', 'vote.read', 'vote.participate',
      'material.read', 'material.download', 'material.preview',
      'notification.read', 'feedback.submit', 'ai.use'
    ] : [],
    status: 1,
    department: department.name,
    departmentId: department.id,
    majorId: role === 'student' ? major.id : null,
    major: role === 'student' ? major.name : null,
    classId: role === 'student' ? classes[0].id : null,
    classNumber: role === 'student' ? '01' : null,
    className: role === 'student' ? `${major.name} 01班` : null,
    title: role === 'teacher' ? '讲师' : null
  }
}

function pageResult(rows = []) {
  return { data: rows, total: rows.length, pageNum: 1, pageSize: 20 }
}

function mockData(method, path, role, query) {
  if (method !== 'GET') {
    if (path === '/courses') return { id: 'ui-created-course' }
    if (method === 'PUT' && path === '/courses/ui-course/join-code') return { joinCode: 'WXYZ6789' }
    if (method === 'POST' && path === '/courses/ui-course/notifications') return { recipientCount: 1 }
    if (method === 'POST' && path === '/votes/ui-vote/ballots') return {}
    if (method === 'POST' && path === '/admin/backups') return { id: 'ui-backup', status: 'PENDING' }
    if (method === 'POST' && path === '/quizzes/ui-quiz/attempts') {
      return {
        attempt: { id: 'ui-attempt', quizId: 'ui-quiz', status: 'IN_PROGRESS', deadlineAt: new Date(Date.now() + 3600000).toISOString() },
        questions: [{ questionId: 'ui-question', type: 'SINGLE', stem: '示例题目', options: [{ id: 'A', content: '选项 A' }], score: 1 }],
        aiEnabled: true
      }
    }
    return {}
  }
  if (path === '/user/captcha') return { captchaKey: 'ui-captcha', captchaImg: '' }
  if (path === '/catalog/DEPARTMENT') return [department, otherDepartment]
  if (path === '/catalog/MAJOR') return [major, otherMajor]
  if (path === '/catalog/CLASS') {
    const majorId = query.get('majorId')
    return classes.filter(item => !majorId || item.majorId === majorId)
  }
  if (path === '/catalog/TITLE') return [{ id: 'ui-title', name: '讲师', status: 1 }]
  if (path === '/catalog/ASSESSMENT_METHOD') return assessmentMethods
  if (path === '/catalog/CATEGORY') return courseCategories
  if (path === '/catalog/SEMESTER') return [{ id: 'ui-semester', name: '2026 秋季', status: 1 }]
  if (path === '/catalog/ANNOUNCEMENT_TYPE') return announcementTypes
  if (path === '/auth/me') {
    const user = currentUser(role || 'student')
    return { user, permissions: user.permissions }
  }
  if (path === '/users/me') return currentUser(role || 'student')
  if (path === '/heartbeat') return { pendingNotifications: [] }
  if (path === '/notifications') {
    return pageResult([{
      id: 'ui-notification',
      type: 'VOTE',
      title: '课程安排投票',
      content: '教师发布了新的课程投票，点击查看并参与。',
      targetUrl: '/pages/vote-list/index?courseId=ui-course',
      read: false,
      createdAt: '2026-12-20T10:00:00'
    }])
  }
  if (path === '/courses/ui-course/members') {
    return pageResult([{ userId: 'ui-student', name: '测试学生', status: 'ACTIVE', joinedAt: '2026-12-19T10:00:00' }])
  }
  if (path === '/quizzes/ui-quiz/results/mine') {
    return [
      {
        attempt: { id: 'attempt-one', attemptNo: 1, totalScore: 8, status: 'GRADED' },
        questions: [{ questionId: 'question-one', stem: '第一题题干', score: 8, maxScore: 10 }]
      },
      {
        attempt: { id: 'attempt-two', attemptNo: 2, totalScore: 10, status: 'GRADED' },
        questions: [{ questionId: 'question-one', stem: '第一题题干', score: 10, maxScore: 10 }]
      }
    ]
  }
  if (path === '/courses') return pageResult([course])
  if (path.startsWith('/courses/')) {
    const segments = path.split('/').filter(Boolean)
    return segments.length === 2
      ? { ...course, id: segments[1], status: segments[1] === 'ui-edit-course' ? 'DRAFT' : course.status }
      : pageResult([])
  }
  if (path.startsWith('/discussions/ui-discussion')) {
    return { id: 'ui-discussion', title: '课程讨论主题', content: '测试内容', status: 'OPEN' }
  }
  if (path.startsWith('/votes/ui-vote')) {
    if (path.endsWith('/ballots/mine')) return []
    if (path.endsWith('/results')) return {
      totalVoters: 1,
      options: [{ optionId: 'ui-vote-option', percentage: 100 }]
    }
    return {
      id: 'ui-vote',
      title: '课程投票',
      status: 'OPEN',
      selectionMode: 'SINGLE',
      options: [{ id: 'ui-vote-option', content: '选项一' }]
    }
  }
  if (path.startsWith('/quizzes/ui-quiz')) {
    return { id: 'ui-quiz', title: '随堂测验', status: 'PUBLISHED', questions: [] }
  }
  if (path.startsWith('/quiz-attempts/')) {
    return {
      attempt: { id: 'ui-attempt', quizId: 'ui-quiz', status: 'IN_PROGRESS', deadlineAt: new Date(Date.now() + 3600000).toISOString() },
      answers: []
    }
  }
  if (path.startsWith('/teacher/quiz-attempts/')) {
    return { attempt: { id: 'ui-attempt', status: 'SUBMITTED' }, student: currentUser('student'), questions: [] }
  }
  if (path === '/admin/roles' || path === '/admin/permissions') return []
  if (/^\/admin\/roles\/[^/]+\/permissions$/.test(path)) return []
  if (path === '/admin/backup-policy') return { enabled: false, cron: '0 0 2 * * *', retentionCount: 7 }
  if (path === '/admin/backups') return pageResult([])
  if (path === '/admin/storage-policy') return { maxFileBytes: 10485760, allowedExtensions: [], retentionDays: 30 }
  if (path === '/admin/settings') return { defaultActivityMinutes: 60, reminderMinutesBefore: 10 }
  if (path === '/settings/activity-defaults') return { defaultActivityMinutes: 60, reminderMinutesBefore: 10 }
  if (path.startsWith('/admin/statistics/overview')) return {}
  return pageResult([])
}

async function installApiMocks(page, role) {
  const calls = []
  await page.route('**/core/**', async route => {
    const request = route.request()
    const url = new URL(request.url())
    const path = decodeURIComponent(url.pathname.replace(/^\/core/, ''))
    calls.push(`${request.method()} ${path}`)
    if (request.method() === 'OPTIONS') {
      await route.fulfill({
        status: 204,
        headers: {
          'Access-Control-Allow-Origin': '*',
          'Access-Control-Allow-Methods': 'GET,POST,PUT,DELETE,OPTIONS',
          'Access-Control-Allow-Headers': '*'
        }
      })
      return
    }
    await route.fulfill({
      status: 200,
      contentType: 'application/json; charset=utf-8',
      headers: { 'Access-Control-Allow-Origin': '*' },
      body: JSON.stringify({
        code: 200,
        msg: 'ok',
        data: mockData(request.method(), path, await page.evaluate(() => {
          const roles = window.uni?.getStorageSync('currentUser')?.roles
          return roles?.[0]
        }).catch(() => null) || role, url.searchParams)
      })
    })
  })
  return calls
}

async function openPage(page, path, role, query = '') {
  await page.goto('/')
  await page.waitForFunction(() => window.uni && typeof uni.setStorageSync === 'function')
  await page.waitForFunction(() => getCurrentPages().at(-1)?.route === 'pages/login')
  if (role) {
    await page.evaluate(user => {
      uni.setStorageSync('tokenName', 'Authorization')
      uni.setStorageSync('tokenValue', 'mock-session')
      uni.setStorageSync('currentUser', user)
    }, currentUser(role))
    const url = `/${path}${query ? `?${query}` : ''}`
    await page.evaluate(target => new Promise((resolve, reject) => {
      uni.reLaunch({ url: target, success: resolve, fail: reject })
    }), url)
    await page.waitForFunction(expected => getCurrentPages().at(-1)?.route === expected, path)
  }
  await page.waitForTimeout(100)
}

test.describe('Full registered-page UI smoke', () => {
  test('covers every route registered in pages.json', () => {
    const registered = JSON.parse(readFileSync(new URL('../../src/pages.json', import.meta.url), 'utf8'))
      .pages.map(page => page.path).sort()
    expect(pageCases.map(pageCase => pageCase.path).sort()).toEqual(registered)
  })

  for (const pageCase of pageCases) {
    test(`${pageCase.title} renders for ${pageCase.role || 'anonymous'} users`, async ({ page }) => {
      const runtimeErrors = []
      page.on('pageerror', error => runtimeErrors.push(error.message))
      const calls = await installApiMocks(page, pageCase.role)
      await openPage(page, pageCase.path, pageCase.role, pageCase.query)

      const bodyText = await page.locator('body').innerText()
      expect(bodyText.trim().length).toBeGreaterThan(20)
      expect(calls.length).toBeGreaterThan(0)
      if (pageCase.role) {
        expect(await page.evaluate(() => getCurrentPages().at(-1)?.route)).toBe(pageCase.path)
        if (pageCase.path === 'pages/home') {
          await expect(page.getByRole('button', { name: '回到主界面' })).toHaveCount(0)
        } else {
          await expect(page.getByRole('button', { name: '回到主界面' })).toBeVisible()
        }
        if (['pages/courses', 'pages/notifications', 'pages/profile'].includes(pageCase.path)) {
          await expect(page.getByRole('button', { name: '返回上一级' })).toHaveCount(0)
        } else if (pageCase.path !== 'pages/home') {
          await expect(page.getByRole('button', { name: '返回上一级' })).toBeVisible()
        }
      }
      expect(runtimeErrors).toEqual([])
    })
  }

  test('H5 navigation uses named history routes without hash fragments', async ({ page }) => {
    await installApiMocks(page, 'student')
    await openPage(page, 'pages/home', 'student')

    expect(await page.evaluate(() => window.location.hash)).toBe('')
    expect(await page.evaluate(() => window.location.pathname)).toBe('/pages/home')
    await page.reload()
    await page.waitForFunction(() => getCurrentPages().at(-1)?.route === 'pages/home')
    expect(await page.evaluate(() => window.location.hash)).toBe('')
  })

  test('brand artwork loads and navigation uses the shared icon set', async ({ page }) => {
    await page.setViewportSize({ width: 1440, height: 900 })
    const brandAssetResponse = page.waitForResponse(response =>
      new URL(response.url()).pathname === '/static/zhixu-app-icon.png'
    )
    await installApiMocks(page, 'student')
    await openPage(page, 'pages/home', 'student')

    const brandImage = page.locator('.web-sidebar .web-brand-image')
    await expect(brandImage).toBeVisible()
    expect((await brandAssetResponse).ok()).toBe(true)
    await expect(page.locator('.web-nav-item .nav-icon')).toHaveCount(4)

    await page.setViewportSize({ width: 390, height: 844 })
    await expect(page.locator('uni-tabbar')).toBeVisible()
    await expect(page.locator('.hero-brand-image')).toBeVisible()
  })

  test('AI workbench previews, copies, and adds a selected question to the course bank', async ({ page }) => {
    let submittedQuestion
    page.on('request', request => {
      if (request.method() === 'POST'
          && new URL(request.url()).pathname.endsWith('/core/questions')) {
        submittedQuestion = request.postDataJSON()
      }
    })
    const question = {
      type: 'SINGLE',
      stem: '分数 1/2 与 2/4 的关系是什么？',
      options: ['A. 相等', 'B. 大小不同', 'C. 互为倒数', 'D. 无法比较'],
      answer: ['A'],
      analysis: '将分子和分母同时乘以 2，得到 2/4，因此两个分数相等。'
    }
    await installApiMocks(page, 'teacher')
    await page.route('**/core/ai/courses/ui-course/questions/generate', route => route.fulfill({
      status: 200,
      contentType: 'application/json; charset=utf-8',
      body: JSON.stringify({ code: 200, msg: 'ok', data: { id: 'ai-task-1' } })
    }))
    await page.route('**/core/ai/question-generation-tasks/ai-task-1', route => route.fulfill({
      status: 200,
      contentType: 'application/json; charset=utf-8',
      body: JSON.stringify({
        code: 200,
        msg: 'ok',
        data: {
          id: 'ai-task-1',
          status: 'COMPLETED',
          requestedCount: 2,
          generatedCount: 2,
          answer: JSON.stringify([question, {
            ...question,
            stem: '第二题：约分后的分数如何判断？',
            options: ['A. 只看分子', 'B. 同除公因数', 'C. 只看分母', 'D. 不能约分'],
            answer: ['B']
          }]),
          provider: 'test',
          materialSources: [],
          errorMessage: null
        }
      })
    }))
    await openPage(page, 'pages/question-generator', 'teacher', 'courseId=ui-course')

    await page.getByTestId('ai-question-topic').locator('textarea').fill('分数')
    await page.getByTestId('ai-question-generate').click()
    await expect(page.getByTestId('ai-generated-question')).toHaveCount(2)
    await expect(page.locator('.generated-question').first()).toContainText('D　无法比较')
    await page.evaluate(() => {
      window.__copiedText = ''
      uni.setClipboardData = ({ data, success }) => {
        window.__copiedText = data
        success?.()
      }
    })
    await page.locator('.generated-question').first().locator('.copy-action').click()
    await expect.poll(() => page.evaluate(() => window.__copiedText)).toContain('D. 无法比较')
    await page.locator('.generated-question').nth(1).locator('.add-question-button').click()
    await expect.poll(() => submittedQuestion).toMatchObject({
      courseId: 'ui-course',
      type: 'SINGLE',
      stem: '第二题：约分后的分数如何判断？',
      answer: ['B'],
      analysis: '将分子和分母同时乘以 2，得到 2/4，因此两个分数相等。'
    })
    expect(submittedQuestion.options).toEqual([
      { id: 'A', content: '只看分子' },
      { id: 'B', content: '同除公因数' },
      { id: 'C', content: '只看分母' },
      { id: 'D', content: '不能约分' }
    ])
  })

  test('running AI generation survives leaving and reopening the workbench', async ({ page }) => {
    let statusReads = 0
    await installApiMocks(page, 'teacher')
    await page.route('**/core/ai/courses/ui-course/questions/generate', route => route.fulfill({
      status: 200,
      contentType: 'application/json; charset=utf-8',
      body: JSON.stringify({ code: 200, msg: 'ok', data: { id: 'ai-task-persistent' } })
    }))
    await page.route('**/core/ai/question-generation-tasks/ai-task-persistent', route => {
      statusReads += 1
      return route.fulfill({
        status: 200,
        contentType: 'application/json; charset=utf-8',
        body: JSON.stringify({
          code: 200,
          msg: 'ok',
          data: {
            id: 'ai-task-persistent',
            status: 'RUNNING',
            requestedCount: 4,
            generatedCount: 1,
            answer: '[]',
            provider: 'test',
            materialSources: [],
            errorMessage: null
          }
        })
      })
    })

    await openPage(page, 'pages/question-generator', 'teacher', 'courseId=ui-course')
    await page.getByTestId('ai-question-topic').locator('textarea').fill('分数')
    await page.getByTestId('ai-question-generate').click()
    await expect(page.getByTestId('ai-question-task-status')).toContainText('已生成 1 / 4 道')

    await page.evaluate(() => new Promise((resolve, reject) => uni.reLaunch({
      url: '/pages/courses',
      success: resolve,
      fail: reject
    })))
    await page.evaluate(() => new Promise((resolve, reject) => uni.reLaunch({
      url: '/pages/question-generator?courseId=ui-course',
      success: resolve,
      fail: reject
    })))
    await page.waitForFunction(() => getCurrentPages().at(-1)?.route === 'pages/question-generator')
    await expect(page.getByTestId('ai-question-task-status')).toContainText('已生成 1 / 4 道')
    expect(statusReads).toBeGreaterThanOrEqual(2)
    await page.evaluate(() => new Promise((resolve, reject) => uni.reLaunch({
      url: '/pages/courses',
      success: resolve,
      fail: reject
    })))
  })
})

test.describe('Core user journeys', () => {
  test('course AI solves a question from an image without extra text', async ({ page }) => {
    let submittedQuestion
    await installApiMocks(page, 'student')
    await page.route('**/core/ai/answer', async route => {
      submittedQuestion = route.request().postDataJSON()
      await route.fulfill({
        status: 200,
        contentType: 'application/json; charset=utf-8',
        headers: { 'Access-Control-Allow-Origin': '*' },
        body: JSON.stringify({
          code: 200,
          msg: 'ok',
          data: { answer: '已识别题目并生成解题步骤', provider: 'test', materialSources: [] }
        })
      })
    })
    await openPage(page, 'pages/quiz-list', 'student', 'courseId=ui-course')

    await page.getByTestId('course-ai-toggle').click()
    const solveButton = page.getByTestId('course-ai-submit')
    const fileChooserPromise = page.waitForEvent('filechooser')
    await page.getByTestId('course-ai-image').click()
    const fileChooser = await fileChooserPromise
    await fileChooser.setFiles({
      name: 'question.png',
      mimeType: 'image/png',
      buffer: Buffer.from('question image')
    })
    await expect(solveButton).toContainText('拍题求解')
    await solveButton.click()

    await expect.poll(() => submittedQuestion).toMatchObject({
      courseId: 'ui-course',
      question: '',
      imageMimeType: 'image/png'
    })
    expect(submittedQuestion.imageBase64).toBeTruthy()
    await expect(page.getByTestId('course-ai-answer')).toContainText('已识别题目并生成解题步骤')
  })

  test('quiz submission waits for an in-flight autosave', async ({ page }) => {
    const events = []
    await installApiMocks(page, 'student')
    await page.route('**/core/quiz-attempts/ui-attempt/answers', async route => {
      events.push('save-start')
      await new Promise(resolve => setTimeout(resolve, 700))
      events.push('save-end')
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({ code: 200, msg: 'ok', data: {} })
      })
    })
    await page.route('**/core/quiz-attempts/ui-attempt/submit', async route => {
      events.push('submit')
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({ code: 200, msg: 'ok', data: {} })
      })
    })
    await openPage(page, 'pages/quiz-attempt', 'student', 'quizId=ui-quiz&attemptId=ui-attempt')
    await page.evaluate(() => {
      uni.showModal = options => options.success({ confirm: true, cancel: false })
    })

    await page.locator('.option-row').first().click()
    await expect.poll(() => events.includes('save-start')).toBe(true)
    await page.locator('.submit-button').click()
    await expect(page.getByText('已提交，等待成绩公布。')).toBeVisible()

    expect(events).toEqual(['save-start', 'save-end', 'submit'])
  })

  test('registration requests only account credentials and a role', async ({ page }) => {
    const runtimeErrors = []
    let submitted
    page.on('request', request => {
      if (request.method() === 'POST' && new URL(request.url()).pathname.endsWith('/core/user/register')) {
        submitted = request.postDataJSON()
      }
    })
    page.on('pageerror', error => runtimeErrors.push(error.message))
    await installApiMocks(page, null)
    await page.goto('/')
    await page.locator('.mode-tabs > *').nth(1).click()

    await expect(page.locator('.login-card .el-select')).toHaveCount(0)
    await page.getByText('教师', { exact: true }).click()
    const textboxes = page.locator('.login-card').getByRole('textbox')
    await textboxes.nth(0).fill('ui-student')
    await textboxes.nth(1).fill('password123')
    await textboxes.nth(2).fill('1234')
    await page.locator('.login-card .primary-button').click()
    await expect.poll(() => submitted).toBeTruthy()
    expect(submitted).toMatchObject({ roleCode: 'teacher' })
    expect(submitted).not.toHaveProperty('departmentId')
    expect(submitted).not.toHaveProperty('majorId')
    expect(submitted).not.toHaveProperty('classId')
    expect(runtimeErrors).toEqual([])
  })

  test('login and registration submit buttons stay visible with a solid theme background', async ({ page }) => {
    await installApiMocks(page, null)
    await openPage(page, 'pages/login')

    const submit = page.locator('.login-card .primary-button')
    await expect(submit).toBeVisible()
    await expect(submit).toHaveCSS('background-color', 'rgb(93, 120, 148)')

    await page.getByText('创建账号', { exact: true }).click()
    await expect(submit).toBeVisible()
    await expect(submit).toHaveCSS('background-color', 'rgb(93, 120, 148)')
  })

  test('nested pages can return to the previous page or directly to the main screen', async ({ page }) => {
    await installApiMocks(page, 'student')
    await openPage(page, 'pages/courses', 'student')

    const backButton = page.getByRole('button', { name: '返回上一级' })
    const homeButton = page.getByRole('button', { name: '回到主界面' })
    await page.evaluate(() => new Promise((resolve, reject) => uni.navigateTo({
      url: '/pages/course-detail?courseId=ui-course',
      success: resolve,
      fail: reject
    })))
    await page.waitForFunction(() => getCurrentPages().at(-1)?.route === 'pages/course-detail')
    await expect(backButton).toBeVisible()
    await expect(homeButton).toBeVisible()
    await backButton.click()
    await page.waitForFunction(() => getCurrentPages().at(-1)?.route === 'pages/courses')

    await page.evaluate(() => new Promise((resolve, reject) => uni.navigateTo({
      url: '/pages/course-detail?courseId=ui-course',
      success: resolve,
      fail: reject
    })))
    await page.waitForFunction(() => getCurrentPages().at(-1)?.route === 'pages/course-detail')
    await homeButton.click()
    await page.waitForFunction(() => getCurrentPages().at(-1)?.route === 'pages/home')

    await page.evaluate(() => new Promise((resolve, reject) => uni.reLaunch({
      url: '/pages/course-detail?courseId=ui-course',
      success: resolve,
      fail: reject
    })))
    await page.waitForFunction(() => getCurrentPages().at(-1)?.route === 'pages/course-detail')
    await expect(homeButton).toBeVisible()
    await homeButton.click()
    await page.waitForFunction(() => getCurrentPages().at(-1)?.route === 'pages/home')
  })

  test('Enter submits the active login form', async ({ page }) => {
    let submitted
    page.on('request', request => {
      if (request.method() === 'POST' && new URL(request.url()).pathname.endsWith('/core/auth/login')) {
        submitted = request.postDataJSON()
      }
    })
    await installApiMocks(page, null)
    await page.goto('/')
    const textboxes = page.locator('.login-card').getByRole('textbox')
    await textboxes.nth(0).fill('ui-student')
    await textboxes.nth(1).fill('password123')
    await textboxes.nth(2).fill('1234')
    await textboxes.nth(2).press('Enter')
    await expect.poll(() => submitted).toBeTruthy()
    expect(submitted).toMatchObject({ account: 'ui-student', captchaCode: '1234' })
  })

  test('desktop pages keep a compact content width without horizontal overflow', async ({ page }) => {
    await page.setViewportSize({ width: 1440, height: 900 })
    await installApiMocks(page, 'student')
    await openPage(page, 'pages/home', 'student')
    await expect(page.locator('.web-sidebar')).toBeVisible()
    await expect(page.locator('uni-page-head')).toBeHidden()
    await expect(page.locator('uni-page-head ~ .uni-placeholder')).toBeHidden()
    await expect(page.locator('uni-tabbar')).toBeHidden()
    await expect(page.locator('.uni-tabbar-bottom')).toBeHidden()
    const width = await page.locator('.app-shell').evaluate(element => element.getBoundingClientRect().width)
    const sidebarRight = await page.locator('.web-sidebar').evaluate(element => element.getBoundingClientRect().right)
    const mainLeft = await page.locator('.web-main').evaluate(element => element.getBoundingClientRect().left)
    const documentWidth = await page.evaluate(() => document.documentElement.scrollWidth)
    expect(width).toBeLessThanOrEqual(1000)
    expect(mainLeft).toBeGreaterThanOrEqual(sidebarRight)
    expect(documentWidth).toBeLessThanOrEqual(1440)
  })

  test('desktop login uses a split landing layout', async ({ page }) => {
    await page.setViewportSize({ width: 1440, height: 900 })
    await installApiMocks(page, null)
    await openPage(page, 'pages/login')

    await expect(page.locator('.web-guest-panel')).toBeVisible()
    await expect(page.locator('.web-sidebar')).toBeHidden()
    await expect(page.locator('.login-card')).toBeVisible()
    await expect(page.locator('.login-shell > .brand')).toBeHidden()
  })

  test('mobile H5 keeps the compact page without a desktop navigation rail', async ({ page }) => {
    await page.setViewportSize({ width: 390, height: 844 })
    await installApiMocks(page, 'student')
    await openPage(page, 'pages/home', 'student')

    await expect(page.locator('.web-sidebar')).toBeHidden()
    await expect(page.locator('uni-page-head')).toBeVisible()
    await expect(page.locator('uni-tabbar')).toBeVisible()
    const width = await page.locator('.app-shell').evaluate(element => element.getBoundingClientRect().width)
    expect(width).toBeLessThanOrEqual(390)
  })

  test('administrator can add another class to a major', async ({ page }) => {
    let submitted
    page.on('request', request => {
      if (request.method() === 'POST'
          && new URL(request.url()).pathname.endsWith('/core/admin/major-classes')) {
        submitted = request.postDataJSON()
      }
    })
    await installApiMocks(page, 'admin')
    await openPage(page, 'pages/admin-tools', 'admin')
    await page.getByTestId('admin-tool-catalog').click()
    await page.getByTestId('admin-catalog-CLASS').click()
    await page.getByTestId('catalog-major').click()
    await page.locator('.classcore-select-popper').getByText(major.name, { exact: true }).click()
    await page.getByTestId('catalog-class-number').locator('input').fill('03')
    await page.getByTestId('catalog-save').click()
    await expect.poll(() => submitted).toBeTruthy()
    expect(submitted).toMatchObject({ majorId: major.id, classNumber: '03', status: 1 })
  })

  test('teacher creates a course linked to a major class', async ({ page }) => {
    const runtimeErrors = []
    let submitted
    page.on('pageerror', error => runtimeErrors.push(error.message))
    page.on('request', request => {
      if (request.method() === 'POST' && new URL(request.url()).pathname.endsWith('/core/courses')) {
        submitted = request.postDataJSON()
      }
    })
    await installApiMocks(page, 'teacher')
    await openPage(page, 'pages/courses', 'teacher')

    await page.locator('.create-toggle').click()
    const courseTextboxes = page.locator('.create-card').getByRole('textbox')
    await courseTextboxes.nth(0).fill('UI 测试课程')
    const courseSelects = page.locator('.create-card .el-select')
    await expect(courseSelects).toHaveCount(4)
    await courseSelects.nth(0).click()
    await page.locator('.classcore-select-popper').getByText(/081200.*0812.*计算机科学与技术/).click()
    await expect(courseSelects.nth(1)).not.toHaveClass(/is-disabled/)
    await courseSelects.nth(1).click()
    await page.locator('.classcore-select-popper').getByText('02班', { exact: true }).click()
    await courseSelects.nth(2).click()
    await page.locator('.classcore-select-popper').getByText(courseCategories[0].name, { exact: true }).click()
    await courseSelects.nth(3).click()
    await page.locator('.classcore-select-popper').getByText(assessmentMethods[0].name, { exact: true }).click()
    const expectedSemester = await courseTextboxes.nth(1).inputValue()
    expect(expectedSemester).toMatch(/^\d{4} (春季|秋季)$/)
    await page.locator('.create-card .primary-button').click()
    await page.waitForFunction(() => getCurrentPages().at(-1)?.route === 'pages/course-detail')

    expect(submitted).toMatchObject({
      name: 'UI 测试课程',
      courseNo: '081200',
      majorCode: '0812',
      departmentId: department.id,
      classId: classes[1].id,
      categoryId: courseCategories[0].id,
      semester: expectedSemester,
      assessmentMethod: assessmentMethods[0].name
    })
    expect(submitted.courseNo).toHaveLength(6)
    expect(runtimeErrors).toEqual([])
  })

  test('teacher can refresh the generated class join code', async ({ page }) => {
    await installApiMocks(page, 'teacher')
    await openPage(page, 'pages/course-detail', 'teacher', 'courseId=ui-course')

    await expect(page.getByText('ABCD2345', { exact: true })).toBeVisible()
    await page.getByText('重新生成', { exact: true }).click()
    await page.getByText('OK', { exact: true }).click()
    await expect(page.getByText('WXYZ6789', { exact: true })).toBeVisible()
  })

  test('teacher can edit a draft course and save it as a draft', async ({ page }) => {
    const calls = []
    await installApiMocks(page, 'teacher')
    page.on('request', request => {
      if (request.method() === 'PUT' && request.url().includes('/courses/ui-edit-course')) {
        calls.push(request.postDataJSON())
      }
    })
    await openPage(page, 'pages/course-edit', 'teacher', 'courseId=ui-edit-course')
    await page.locator('input').first().fill('修改后的课程名称')
    await page.getByText('保存草稿', { exact: true }).click()

    await expect.poll(() => calls.length).toBe(1)
    expect(calls[0]).toMatchObject({ name: '修改后的课程名称', classId: classes[0].id })
  })

  test('teacher can send a course notice to its members', async ({ page }) => {
    let submitted
    page.on('request', request => {
      if (request.method() === 'POST'
          && new URL(request.url()).pathname.endsWith('/core/courses/ui-course/notifications')) {
        submitted = request.postDataJSON()
      }
    })
    await installApiMocks(page, 'teacher')
    await openPage(page, 'pages/course-detail', 'teacher', 'courseId=ui-course')

    await page.getByText('给课程成员发通知').click()
    await page.locator('.notice-composer input').fill('周五课程安排')
    await page.locator('.notice-composer textarea').fill('本周五调整为线上授课')
    await page.getByText('发送给课程成员').click()

    await expect.poll(() => submitted).toMatchObject({
      title: '周五课程安排',
      content: '本周五调整为线上授课'
    })
  })

  test('course member page loads a student when its pending-count query uses page size one', async ({ page }) => {
    const calls = []
    await installApiMocks(page, 'teacher')
    page.on('request', request => {
      if (request.url().includes('/courses/ui-course/join-applications')) calls.push(request.url())
    })
    await openPage(page, 'pages/course-members', 'teacher', 'courseId=ui-course')

    await expect(page.getByText('测试学生', { exact: true })).toBeVisible()
    expect(calls.some(url => new URL(url).searchParams.get('pageSize') === '1')).toBe(true)
  })

  test('student sees vote notices in My Messages', async ({ page }) => {
    await installApiMocks(page, 'student')
    await openPage(page, 'pages/notifications', 'student')

    await expect(page.getByText('课程安排投票', { exact: true })).toBeVisible()
    await expect(page.getByText('教师发布了新的课程投票，点击查看并参与。')).toBeVisible()
    await page.getByText('课程安排投票', { exact: true }).click()
    await page.waitForFunction(() => getCurrentPages().at(-1)?.route === 'pages/vote-list')
  })

  test('student results render every attempt and score from the backend list response', async ({ page }) => {
    await installApiMocks(page, 'student')
    await openPage(page, 'pages/quiz-attempt', 'student', 'quizId=ui-quiz&results=1')

    await expect(page.locator('.result-card')).toHaveCount(2)
    await expect(page.getByText('第一题题干').first()).toBeVisible()
    await expect(page.locator('.score').nth(0)).toHaveText('8')
    await expect(page.locator('.score').nth(1)).toHaveText('10')
  })

  test('student can select and submit a vote', async ({ page }) => {
    const runtimeErrors = []
    const calls = []
    page.on('pageerror', error => runtimeErrors.push(error.message))
    await installApiMocks(page, 'student')
    page.on('request', request => {
      if (request.url().includes('/votes/ui-vote')) calls.push(`${request.method()} ${request.url()}`)
    })
    await openPage(page, 'pages/vote-detail', 'student', 'voteId=ui-vote')

    await expect(page.locator('.option')).toContainText('选项一')
    await page.locator('.option').click()
    await page.locator('.primary-button').click()
    await expect(page.locator('.total-card')).toContainText('共有 1 人参与')
    expect(calls.some(call => call.startsWith('POST ') && call.includes('/ballots'))).toBe(true)
    expect(runtimeErrors).toEqual([])
  })

  test('home quick action navigates to courses and role-specific tools stay gated', async ({ page }) => {
    const runtimeErrors = []
    page.on('pageerror', error => runtimeErrors.push(error.message))
    await installApiMocks(page, 'student')
    await openPage(page, 'pages/home', 'student')
    await expect(page.locator('.admin-link, .teacher-link')).toHaveCount(0)
    await page.locator('.hero-action').click()
    await page.waitForFunction(() => getCurrentPages().at(-1)?.route === 'pages/courses')
    expect(runtimeErrors).toEqual([])
  })

  test('teacher and admin dashboards expose only their own tools', async ({ page }) => {
    const runtimeErrors = []
    page.on('pageerror', error => runtimeErrors.push(error.message))
    await installApiMocks(page, 'teacher')
    await openPage(page, 'pages/home', 'teacher')
    await expect(page.locator('.teacher-link')).toBeVisible()
    await expect(page.locator('.admin-link')).toHaveCount(0)

    await page.evaluate(user => uni.setStorageSync('currentUser', user), currentUser('admin'))
    await page.evaluate(() => new Promise(resolve => uni.reLaunch({
      url: '/pages/home',
      success: resolve,
      fail: resolve
    })))
    await expect(page.locator('.admin-link')).toBeVisible()
    await expect(page.locator('.teacher-link')).toHaveCount(0)
    expect(runtimeErrors).toEqual([])
  })

  test('profile fields do not masquerade as saved login credentials', async ({ page }) => {
    await installApiMocks(page, 'student')
    await openPage(page, 'pages/profile', 'student')

    const profileInputs = page.locator('.profile-form-card input.uni-input-input')
    const passwordInputs = page.locator('.password-form-card input.uni-input-input')
    await expect(profileInputs).toHaveCount(2)
    await expect(profileInputs.nth(0)).toHaveValue('自动化检查')
    await expect(profileInputs.nth(1)).toHaveValue('')
    await expect(passwordInputs).toHaveCount(2)
    await expect(passwordInputs.nth(0)).toHaveValue('')
    await expect(passwordInputs.nth(1)).toHaveValue('')
    for (const input of await profileInputs.all()) await expect(input).toHaveAttribute('autocomplete', 'off')
    for (const input of await passwordInputs.all()) await expect(input).toHaveAttribute('autocomplete', 'off')
  })

  test('admin dashboard includes course management in the unified workspace', async ({ page }) => {
    await installApiMocks(page, 'admin')
    await openPage(page, 'pages/admin', 'admin')

    await expect(page.locator('.course-management-link')).toContainText('课程教学管理')
  })

  test('administrator publishes an announcement with a dictionary type', async ({ page }) => {
    let submitted
    page.on('request', request => {
      if (request.method() === 'POST'
          && new URL(request.url()).pathname.endsWith('/core/admin/announcements')) {
        submitted = request.postDataJSON()
      }
    })

    await installApiMocks(page, 'admin')
    await openPage(page, 'pages/admin', 'admin')

    await page.getByText('公告', { exact: true }).click()
    await expect(page.locator('.create-card .el-select')).toContainText(announcementTypes[0].name)
    await page.locator('.create-card input.uni-input-input').first().fill('字典公告')
    await page.locator('.create-card textarea').fill('公告正文')
    await page.locator('.create-card .primary-button').click()
    await expect.poll(() => submitted).toBeTruthy()
    expect(submitted).toMatchObject({ title: '字典公告', type: announcementTypes[0].name })
  })

  test('administrator can create and monitor a full backup', async ({ page }) => {
    const calls = []
    await installApiMocks(page, 'admin')
    page.on('request', request => {
      if (request.url().includes('/admin/backups')) calls.push(`${request.method()} ${request.url()}`)
    })
    await openPage(page, 'pages/admin-tools', 'admin')
    await page.getByText('备份恢复', { exact: true }).click()
    await page.getByText('立即创建完整备份', { exact: true }).click()
    await page.getByText('OK', { exact: true }).click()

    await expect(page.getByText('备份任务 · PENDING')).toBeVisible()
    expect(calls.some(call => call.startsWith('POST '))).toBe(true)
  })

  test('teacher controls quiz AI and student sees it only in an enabled attempt', async ({ page }) => {
    await installApiMocks(page, 'teacher')
    await openPage(page, 'pages/quiz-list', 'teacher', 'courseId=ui-course')
    await page.getByText('＋ 创建测验').click()
    await expect(page.getByText('允许学生使用 AI 辅助')).toBeVisible()

    await page.evaluate(() => uni.clearStorageSync())
    await installApiMocks(page, 'student')
    await openPage(page, 'pages/quiz-attempt', 'student', 'quizId=ui-quiz&attemptId=ui-attempt')
    await expect(page.getByText('AI 学习辅助（教师已允许）')).toBeVisible()
  })

  test('administrator does not receive teaching AI entry points', async ({ page }) => {
    await installApiMocks(page, 'admin')
    await openPage(page, 'pages/question-bank', 'admin', 'courseId=ui-course')
    await expect(page.getByText('AI 辅助出题')).toHaveCount(0)
    await page.evaluate(() => new Promise(resolve => uni.reLaunch({
      url: '/pages/quiz-list?courseId=ui-course',
      complete: resolve
    })))
    await page.waitForFunction(() => getCurrentPages().at(-1)?.route === 'pages/quiz-list')
    await expect(page.getByText('课程 AI 助教')).toHaveCount(0)
    await page.getByText('＋ 创建测验').click()
    await expect(page.getByText('允许学生使用 AI 辅助')).toHaveCount(0)
  })

  test('course detail shows teacher name and hides question bank from students', async ({ page }) => {
    await installApiMocks(page, 'student')
    await openPage(page, 'pages/course-detail', 'student', 'courseId=ui-course')

    await expect(page.getByText('测试教师')).toBeVisible()
    await expect(page.getByText('题库', { exact: true })).toHaveCount(0)
  })

  test('student cannot open the question bank route directly', async ({ page }) => {
    await installApiMocks(page, 'student')
    await openPage(page, 'pages/question-bank', 'student', 'courseId=ui-course')

    await page.waitForFunction(() => getCurrentPages().at(-1)?.route === 'pages/courses')
    await expect(page.getByText('题目与试卷。')).toHaveCount(0)
  })

  test('teacher material upload sends the supported ALL visibility value', async ({ page }) => {
    await installApiMocks(page, 'teacher')
    let multipartBody = ''
    await page.route('**/core/courses/ui-course/materials', async route => {
      if (route.request().method() !== 'POST') return route.fallback()
      multipartBody = route.request().postDataBuffer()?.toString('utf8') || ''
      await route.fulfill({
        status: 200,
        contentType: 'application/json; charset=utf-8',
        body: JSON.stringify({ code: 200, msg: 'ok', data: { id: 'uploaded-material' } })
      })
    })
    await openPage(page, 'pages/materials', 'teacher', 'courseId=ui-course')

    const chooserPromise = page.waitForEvent('filechooser')
    await page.getByText('选择文件并上传').click()
    const chooser = await chooserPromise
    await chooser.setFiles({
      name: 'lesson.pdf',
      mimeType: 'application/pdf',
      buffer: Buffer.from('test course material')
    })

    await expect.poll(() => multipartBody).toContain('name="visibility"')
    expect(multipartBody).toContain('\r\n\r\nALL\r\n')
  })
})
