import apiClient from './api.js'

const chatService = {
  // Khách hàng (/shop)
  async getMyConversation() {
    const res = await apiClient.get('/chat/my-conversation')
    return res.data
  },

  async sendCustomerMessage(payload) {
    const res = await apiClient.post('/chat/my-conversation/messages', payload)
    return res.data
  },

  // CSKH (/cskh-chat)
  async getStaffConversations() {
    const res = await apiClient.get('/chat/conversations')
    return res.data || []
  },

  async getConversationMessages(conversationId) {
    const res = await apiClient.get(`/chat/conversations/${conversationId}/messages`)
    return res.data
  },

  async replyAsStaff(conversationId, content) {
    const res = await apiClient.post(`/chat/conversations/${conversationId}/reply`, { content })
    return res.data
  },

  async updateConversationMode(conversationId, payload) {
    const res = await apiClient.patch(`/chat/conversations/${conversationId}/mode`, payload)
    return res.data
  },

  async getTemplates(activeOnly = false) {
    const res = await apiClient.get('/chat/templates', { params: { activeOnly } })
    return res.data || []
  },

  async createTemplate(payload) {
    const res = await apiClient.post('/chat/templates', payload)
    return res.data
  },

  async updateTemplate(id, payload) {
    const res = await apiClient.put(`/chat/templates/${id}`, payload)
    return res.data
  },

  async deleteTemplate(id) {
    await apiClient.delete(`/chat/templates/${id}`)
  },

  async sendTypingStatus(conversationId, typing) {
    if (!conversationId) return
    await apiClient.post(`/chat/conversations/${conversationId}/typing`, { typing: Boolean(typing) })
  }
}

export default chatService
