import { createApp } from 'vue'
import App from './App.vue'
import router from './router'
import { initAuth } from './stores/auth.js'
import reveal from './utils/reveal.js'
import permission from './directives/permission.js'
import './assets/main.css'

async function bootstrap() {
  await initAuth()
  const app = createApp(App)
  app.directive('reveal', reveal)
  app.directive('permission', permission)
  app.use(router)
  await router.isReady()
  app.mount('#app')
}

bootstrap()

