import { defineStore } from 'pinia'
import { warningApi } from '../api'
import { useAuthStore } from './auth'

export const useWarningStore = defineStore('warnings', {
  state: () => ({
    count: 0,
    requestSeq: 0
  }),
  actions: {
    async refresh() {
      const auth = useAuthStore()
      if (!auth.isLoggedIn || auth.isAdmin) {
        this.clear()
        return
      }
      const seq = ++this.requestSeq
      try {
        const list = await warningApi.my()
        if (seq === this.requestSeq) {
          this.count = (list || []).length
        }
      } catch (e) {
        // 网络抖动时保留上次数量，下一次定时或操作后刷新会自动纠正。
      }
    },
    clear() {
      this.requestSeq += 1
      this.count = 0
    }
  }
})
