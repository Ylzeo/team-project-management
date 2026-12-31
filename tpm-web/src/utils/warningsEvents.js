const listeners = new Set()

// 任务、项目或成员变更后通知预警铃铛刷新，由布局组件统一订阅。
export function subscribeWarnings(listener) {
  listeners.add(listener)
  return () => listeners.delete(listener)
}

export function notifyWarningsChanged() {
  listeners.forEach((listener) => listener())
}
