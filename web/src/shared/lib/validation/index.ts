import { z } from 'zod'

// 表单使用解释执行的校验路径，避免浏览器 CSP 阻止 Zod 的动态代码探测。
z.config({ jitless: true })

export { z }
