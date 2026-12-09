import { createApp } from 'vue'
import App from './App.vue'
import router from './router'
import reveal from './utils/reveal.js'
import './assets/main.css'

const app = createApp(App)

app.directive('reveal', reveal)
app.use(router)

app.mount('#app')

