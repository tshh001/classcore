const routes = Object.freeze({
  login: { path: '/pages/login' },
  home: { path: '/pages/home', tab: true },
  courses: { path: '/pages/courses', tab: true },
  courseDetail: { path: '/pages/course-detail' },
  courseEdit: { path: '/pages/course-edit' },
  courseMembers: { path: '/pages/course-members' },
  courseApplications: { path: '/pages/course-applications' },
  quizList: { path: '/pages/quiz-list' },
  quizAttempt: { path: '/pages/quiz-attempt' },
  questionBank: { path: '/pages/question-bank' },
  questionGenerator: { path: '/pages/question-generator' },
  discussionList: { path: '/pages/discussion-list' },
  discussionDetail: { path: '/pages/discussion-detail' },
  voteList: { path: '/pages/vote-list' },
  voteDetail: { path: '/pages/vote-detail' },
  materials: { path: '/pages/materials' },
  notifications: { path: '/pages/notifications', tab: true },
  profile: { path: '/pages/profile', tab: true },
  admin: { path: '/pages/admin' },
  adminUsers: { path: '/pages/admin-users' },
  adminTools: { path: '/pages/admin-tools' }
})

const routeNamesByPath = new Map(
  Object.entries(routes).map(([name, route]) => [route.path, name])
)

function routeFor(name) {
  const route = routes[name]
  if (!route) throw new Error(`Unknown application route: ${name}`)
  return route
}

function buildUrl(route, params) {
  const query = Object.entries(params || {})
    .filter(([, value]) => value !== undefined && value !== null && value !== '')
    .map(([key, value]) => `${encodeURIComponent(key)}=${encodeURIComponent(value)}`)
    .join('&')
  if (route.tab && query) throw new Error('Tab routes cannot receive query parameters')
  return query ? `${route.path}?${query}` : route.path
}

export function routePath(name) {
  return routeFor(name).path
}

export function navigate(name, params = {}) {
  const route = routeFor(name)
  const url = buildUrl(route, params)
  return route.tab ? uni.switchTab({ url }) : uni.navigateTo({ url })
}

export function navigateBack(fallback = 'home') {
  const pages = getCurrentPages()
  if (pages.length > 1) return uni.navigateBack({ delta: 1 })
  return navigate(fallback)
}

export function relaunch(name, params = {}) {
  return uni.reLaunch({ url: buildUrl(routeFor(name), params) })
}

export function navigateTarget(targetUrl) {
  if (typeof targetUrl !== 'string' || !targetUrl.startsWith('/pages/')) {
    throw new Error('Unsupported in-app destination')
  }

  const queryStart = targetUrl.indexOf('?')
  const targetPath = queryStart < 0 ? targetUrl : targetUrl.slice(0, queryStart)
  const query = queryStart < 0 ? '' : targetUrl.slice(queryStart)
  const canonicalPath = targetPath.endsWith('/index')
    ? targetPath.slice(0, -'/index'.length)
    : targetPath
  const routeName = routeNamesByPath.get(canonicalPath)
  if (!routeName) throw new Error('Unsupported in-app destination')

  const route = routeFor(routeName)
  if (route.tab) {
    if (query) throw new Error('Tab destinations cannot include query parameters')
    return uni.switchTab({ url: route.path })
  }
  return uni.navigateTo({ url: `${route.path}${query}` })
}
