# WMS 前端国际化设计报告

## 运行时语言

WMS 复用了 MOM 的 Pinia Locale 状态、Vue I18n、按 Owner 调用、位置参数和浏览器偏好机制。当前界面文案属于 System，`useLocale()` 提供统一的翻译和切换入口，迁入的数量、引用选择组件继续使用 `tForOwner('system', key)`。消息键集中维护，路由标题、导航、主题选项、表单、状态和操作提示从同一套词典读取。

登录前，或者语言目录暂时无法读取时，前端依靠内置中英文词典启动。登录后以 WMS 已启用的语言目录为可选项，优先使用已保存且仍可用的偏好，其次使用后端默认语言。请求的 `Accept-Language` 始终携带实际选择的语言标签。内置界面支持简体中文和英文，其他语言的界面回退到对应可用词典，当前非中文语言统一回退英文。管理页仍可按服务器支持的语言编写和保存译文。

MOM 的动态运行时依赖按 Owner 获取 Bundle 和 SSE 失效通知。WMS 当前 Postman 与服务端只公开语言目录及消息管理接口，因此数据库译文用于管理和后端运行时，界面词典由前端源文件提供。管理页面保存译文后更新当前消息聚合，下次读取可见。若要让框架中的远程词典驱动前端界面，需要单独提供受支持的运行时读取契约。

## Axios 与认证

开发环境使用同源 `/api`，由 Vite 转发到 `WMS_API_TARGET`，默认是 `http://127.0.0.1:1900`。生产由网关转发 `/api/**`，转发时去掉 `/api`，SPA 路由仍回退到 `index.html`。

Axios 统一设置超时、`Authorization`、`Accept-Language`，并解包 `Result<T>` 的 `code/message/data`。Pinia 会话沿用 MOM 的标签页恢复方式，将访问令牌和到期时间保存在 `sessionStorage`。WMS 一次性刷新凭据只存在当前页面内存，页面重新加载后可沿用尚未过期的访问令牌，期满需重新登录。持有刷新凭据时，访问令牌临近过期会合并并发刷新请求。业务写入发出后遇到网络故障、服务端错误或无效响应，保留错误提示并要求重新读取核对。后端按 `i18n:locale:write` 和 `i18n:message:write` 决定写权限，前端显示实际返回的拒绝信息。

## 管理接口

| 功能       | HTTP 路径                                                               | 要点                                                     |
| ---------- | ----------------------------------------------------------------------- | -------------------------------------------------------- |
| 语言列表   | `POST /i18n/locales/page`                                               | 数据库按名称、标签过滤并分页；完整选项由 GET 读取        |
| 语言详情   | `GET /i18n/locales/{id}`                                                | 雪花 ID 全程作为字符串                                   |
| 新建语言   | `POST /i18n/locales`                                                    | 提交语言标签、显示名称、状态、默认设置与排序             |
| 修改语言   | `PUT /i18n/locales/{id}`                                                | 将详情的字符串 `version` 原样作为 `expectedVersion` 提交 |
| 软删除语言 | `DELETE /i18n/locales/{id}`                                             | 在查询参数提交 `expectedVersion`，默认语言需先切换       |
| 消息列表   | `POST /i18n/messages/page`                                              | 数据库按消息键和使用场景过滤并分页                       |
| 消息详情   | `GET /i18n/messages/{messageKey}`                                       | 返回消息聚合、版本及所有译文                             |
| 新建消息   | `POST /i18n/messages`                                                   | 提交小写消息键、`context` 和启用状态                     |
| 修改消息   | `PUT /i18n/messages/{messageKey}`                                       | 消息键稳定，使用聚合版本更新                             |
| 查重       | `POST /i18n/messages/{messageKey}/translations/{localeCode}/duplicates` | 显示同语言、同译文的其他消息键，用户可确认继续           |
| 保存译文   | `PUT /i18n/messages/{messageKey}/translations/{localeCode}`             | 提交原始纯文本和消息聚合版本，采用响应中的新版本         |

译文以纯文本显示。位置参数形如 `{0}`、`{1}`，跨语言参数集合由后端聚合校验。409 版本过期后要求重新读取详情，通过新增、修改与删除页面可看到服务端反馈。技术依据见 [WMS System Postman 集合](../../server/wms-system/WMS-System.postman_collection.json)。

## 验证

- `pnpm check` 运行 ESLint、Prettier、TypeScript 和 Steiger。`pnpm build` 生成 Vite 生产产物。
- 用临时 PostgreSQL 应用仓库迁移脚本，启动当前 WMS 后端，通过 Vite 代理验证了 Postman 的 11 个管理操作。验证覆盖语言 ID 字符串精度、删除后业务错误、消息版本递增及旧版本 409。部分业务失败以 HTTP 200 返回，前端仍按 `Result.code` 判定。
- Chrome 验证了未登录跳转、界面和页面标题语言切换、真实登录、消息创建、重复译文提示与确认保存，以及语言列表加载。
- 本次接入沿用迁入的测试文件，未新增单元测试。
