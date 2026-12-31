import http from './http'
import { notifyWarningsChanged } from '../utils/warningsEvents'

function withWarningRefresh(request) {
  return request.then((data) => {
    notifyWarningsChanged()
    return data
  })
}

export const authApi = {
  login: (data) => http.post('/auth/login', data),
  register: (data) => http.post('/auth/register', data),
  me: () => http.get('/auth/me'),
  logout: () => http.post('/auth/logout'),
  changePassword: (data) => http.put('/auth/password', data)
}

export const teamApi = {
  list: () => http.get('/teams'),
  create: (data) => http.post('/teams', data),
  join: (data) => http.post('/teams/join', data),
  detail: (id) => http.get('/teams/' + id),
  update: (id, data) => http.put('/teams/' + id, data),
  dissolve: (id) => withWarningRefresh(http.delete('/teams/' + id)),
  members: (id) => http.get('/teams/' + id + '/members'),
  removeMember: (id, userId) => withWarningRefresh(http.delete('/teams/' + id + '/members/' + userId)),
  transferOwner: (id, userId) => http.post('/teams/' + id + '/transfer-owner', null, { params: { userId } })
}

export const projectApi = {
  list: (teamId) => http.get('/projects', { params: teamId ? { teamId } : {} }),
  create: (data) => http.post('/projects', data),
  detail: (id) => http.get('/projects/' + id),
  update: (id, data) => http.put('/projects/' + id, data),
  remove: (id) => withWarningRefresh(http.delete('/projects/' + id)),
  updateStatus: (id, status) => http.put('/projects/' + id + '/status', null, { params: { status } }),
  members: (id) => http.get('/projects/' + id + '/members'),
  addMember: (id, userId) => http.post('/projects/' + id + '/members', { userId }),
  removeMember: (id, userId) => withWarningRefresh(http.delete('/projects/' + id + '/members/' + userId))
}

export const taskApi = {
  list: (projectId, filters) => http.get('/tasks', { params: Object.assign({ projectId }, filters || {}) }),
  my: (status) => http.get('/tasks/my', { params: status ? { status } : {} }),
  board: (projectId) => http.get('/tasks/board', { params: { projectId } }),
  detail: (id) => http.get('/tasks/' + id),
  create: (data) => withWarningRefresh(http.post('/tasks', data)),
  update: (id, data) => withWarningRefresh(http.put('/tasks/' + id, data)),
  updateStatus: (id, status) => withWarningRefresh(http.put('/tasks/' + id + '/status', null, { params: { status } })),
  assign: (id, assigneeId) => withWarningRefresh(http.put('/tasks/' + id + '/assignee', null, { params: { assigneeId } })),
  remove: (id) => withWarningRefresh(http.delete('/tasks/' + id)),
  history: (id) => http.get('/tasks/' + id + '/history'),
  comments: (id) => http.get('/tasks/' + id + '/comments'),
  addComment: (id, content) => http.post('/tasks/' + id + '/comments', { content }),
  deleteComment: (id, commentId) => http.delete('/tasks/' + id + '/comments/' + commentId)
}

export const statsApi = {
  project: (projectId) => http.get('/stats/project/' + projectId),
  memberLoad: (projectId) => http.get('/stats/project/' + projectId + '/members'),
  team: (teamId) => http.get('/stats/team/' + teamId)
}

export const warningApi = {
  project: (projectId) => http.get('/warnings/project/' + projectId),
  team: (teamId) => http.get('/warnings/team/' + teamId),
  my: () => http.get('/warnings/my')
}

export const adminApi = {

  page: (params) => http.get('/admin/users', { params }),
  setStatus: (id, status) => http.put('/admin/users/' + id + '/status', null, { params: { status } }),
  resetPassword: (id) => http.put('/admin/users/' + id + '/reset-password'),

  roles: () => http.get('/admin/roles'),
  setRole: (id, roleCode) => http.put('/admin/users/' + id + '/role', null, { params: { roleCode } }),

  status: () => http.get('/admin/system/status'),
  configs: () => http.get('/admin/config'),
  updateConfig: (data) => withWarningRefresh(http.put('/admin/config', data))
}
