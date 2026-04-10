import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  {
    path: '/',
    redirect: '/dashboard'
  },
  {
    path: '/dashboard',
    name: 'Dashboard',
    component: () => import('@/views/DashboardView.vue')
  },
  {
    path: '/candidates',
    name: 'Candidates',
    component: () => import('@/views/CandidatesView.vue')
  },
  {
    path: '/candidate/:id',
    name: 'CandidateDetail',
    component: () => import('@/views/CandidateDetailView.vue')
  },
  {
    path: '/knowledge',
    name: 'Knowledge',
    component: () => import('@/views/KnowledgeView.vue')
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

export default router
