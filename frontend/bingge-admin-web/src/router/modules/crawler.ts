import type { RouteRecordRaw } from 'vue-router'
import Layout from '@/layout/index.vue'

const crawlerRoutes: RouteRecordRaw = {
  path: '/crawler',
  component: Layout,
  redirect: '/crawler/tasks',
  name: 'ModuleCrawler',
  meta: { title: '爬虫管理', icon: 'Connection' },
  children: [
    {
      path: 'tasks',
      name: 'CrawlerTaskList',
      component: () => import('@/views/modules/crawler/task/index.vue'),
      meta: { title: '任务列表', icon: 'List' }
    },
    {
      path: 'results',
      name: 'CrawlerResultList',
      component: () => import('@/views/modules/crawler/result/index.vue'),
      meta: { title: '任务结果', icon: 'Document' }
    },
    {
      path: 'tasks/create',
      name: 'CrawlerTaskCreate',
      component: () => import('@/views/modules/crawler/task/create.vue'),
      meta: { title: '新增任务', activeMenu: '/crawler/tasks', hidden: true }
    },
    {
      path: 'tasks/:taskId(\\d+)',
      name: 'CrawlerTaskDetail',
      component: () => import('@/views/modules/crawler/task/detail.vue'),
      meta: { title: '任务详情', activeMenu: '/crawler/tasks', hidden: true }
    }
  ]
}

export default crawlerRoutes
