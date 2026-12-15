/* global document, performance, window */
import assert from 'node:assert/strict'
import { randomUUID } from 'node:crypto'
import { mkdir, writeFile } from 'node:fs/promises'
import process from 'node:process'
import console from 'node:console'
import { URL } from 'node:url'
import { chromium } from 'playwright'

const origin = new URL(process.env.WMS_E2E_ORIGIN || 'https://localhost')
const username = process.env.WMS_E2E_ADMIN_USERNAME
const password = process.env.WMS_E2E_ADMIN_PASSWORD
assert(
  process.env.WMS_E2E_ISOLATED === 'yes' &&
    ['localhost', '127.0.0.1'].includes(origin.hostname) &&
    origin.protocol === 'https:' &&
    username &&
    password,
  '请指定隔离环境、本机 HTTPS 地址和验收管理员',
)

const api = (path) => new URL('/api' + path, origin).href
const pageUrl = (path) => new URL(path, origin).href
const categoryUrl = '/masterdata/uom-categories'
const evidence = 'test-results/production-e2e'
const u2Evidence = 'test-results/ux-u2'
const uxEvidence = 'test-results/ux-u3-u5'
const suffix = randomUUID().slice(0, 8)
const matches = (response, path, method) =>
  new URL(response.url()).pathname === '/api' + path && response.request().method() === method

async function success(response) {
  assert(response.ok(), 'HTTP ' + response.status())
  const body = await response.json()
  assert.equal(body.code, 'success')
  return body.data
}

async function submit(page, control, path, method) {
  const [response] = await Promise.all([
    page.waitForResponse((candidate) => matches(candidate, path, method)),
    control.click(),
  ])
  return response
}

async function login(page, user, secret) {
  await page.locator('#login-username').fill(user)
  await page.locator('#login-password').fill(secret)
  const [response] = await Promise.all([
    page.waitForResponse((candidate) => matches(candidate, '/auth/login', 'POST')),
    page.locator('#login-password').press('Enter'),
  ])
  assert(response.headers()['cache-control'].includes('no-store'))
  return success(response)
}

const browser = await chromium.launch({ channel: process.env.WMS_E2E_CHROME_CHANNEL })
try {
  await mkdir(evidence, { recursive: true })
  await mkdir(u2Evidence, { recursive: true })
  for (const stage of ['U3', 'U4', 'U5']) {
    await mkdir(uxEvidence + '/' + stage, { recursive: true })
  }
  const context = await browser.newContext({
    ignoreHTTPSErrors: process.env.WMS_E2E_SELF_SIGNED === 'yes',
    viewport: { width: 1366, height: 768 },
  })
  const page = await context.newPage()
  page.setDefaultTimeout(10_000)
  const errors = []
  const timing = {}
  page.on('pageerror', () => errors.push('javascript'))
  await page.addInitScript(() => {
    window.wmsCspViolations = []
    window.addEventListener('securitypolicyviolation', (event) => {
      window.wmsCspViolations.push(
        event.violatedDirective +
          ':' +
          (event.blockedURI.startsWith('http') ? 'url' : event.blockedURI),
      )
    })
  })
  const assertCsp = async () => {
    const violations = await page.evaluate(() => window.wmsCspViolations)
    assert(violations.length === 0, 'CSP 拒绝 ' + [...new Set(violations)].join(', '))
  }
  const navigationTiming = () =>
    page.evaluate(() => {
      const navigation = performance.getEntriesByType('navigation')[0]
      const resources = performance
        .getEntriesByType('resource')
        .filter((entry) => new URL(entry.name).pathname.startsWith('/assets/'))
      return {
        domContentLoadedMs: Math.round(navigation.domContentLoadedEventEnd),
        durationToObservationMs: Math.round(performance.now()),
        assets: resources.map((entry) => ({
          file: new URL(entry.name).pathname,
          transferredBytes: entry.transferSize,
          encodedBytes: entry.encodedBodySize,
          durationMs: Math.round(entry.duration),
        })),
      }
    })

  assert.equal((await context.request.get(api('/auth/me'))).status(), 401)
  const unknown = await context.request.get(api('/unknown'))
  assert.equal(unknown.status(), 401)
  assert(!(unknown.headers()['content-type'] || '').startsWith('text/html'))
  assert.equal((await context.request.get(api('/actuator/health'))).status(), 404)
  assert.equal((await context.request.get(pageUrl('/actuator/metrics'))).status(), 404)
  assert.equal((await context.request.get(pageUrl('/assets/nonexistent.js'))).status(), 404)
  assert.equal((await context.request.post(api('/auth/refresh'))).status(), 403)
  const crossOrigin = await context.request.fetch(api('/auth/login'), {
    method: 'OPTIONS',
    headers: { Origin: 'https://unrelated.invalid', 'Access-Control-Request-Method': 'POST' },
  })
  assert.equal(crossOrigin.headers()['access-control-allow-origin'], undefined)

  const shell = await page.goto(pageUrl(categoryUrl))
  assert(shell.headers()['cache-control'].includes('no-cache'))
  assert(shell.headers()['content-security-policy'].includes("script-src 'self'"))
  assert(!shell.headers()['content-security-policy'].includes("'unsafe-eval'"))
  await page.locator('#login-username').waitFor()
  await assertCsp()
  timing.signIn = await navigationTiming()
  assert(!timing.signIn.assets.some((entry) => entry.file.includes('/data-table-')))
  const auth = await login(page, username, password)
  const headers = { Authorization: 'Bearer ' + auth.accessToken }
  await page.waitForURL((url) => url.pathname === categoryUrl)
  await page.getByRole('heading', { name: /^Unit categories$|^计量单位分类$/ }).waitFor()
  await page.setViewportSize({ width: 1440, height: 900 })
  await page.screenshot({ path: u2Evidence + '/initial-navigation.png' })
  await page.screenshot({ path: uxEvidence + '/U5/initial-navigation-1440.png' })
  await page.setViewportSize({ width: 1366, height: 768 })
  const preferences = api('/system/preferences/me')
  const before = await success(await context.request.get(preferences, { headers }))
  await success(
    await context.request.patch(preferences, {
      headers,
      data: {
        expectedVersion: before.version,
        values: { locale: 'en-US', defaultPageSize: 10 },
        inherit: [],
      },
    }),
  )
  const oldRefresh = (await context.cookies()).find((cookie) => cookie.name === 'WMS_REFRESH')
  assert(oldRefresh?.secure && oldRefresh.httpOnly)
  assert.equal(oldRefresh.sameSite, 'Strict')
  assert.equal(oldRefresh.path, '/api/auth')
  const refreshPromise = page.waitForResponse((response) =>
    matches(response, '/auth/refresh', 'POST'),
  )
  await page.reload()
  const refreshed = await refreshPromise
  const renewed = await success(refreshed)
  assert(refreshed.headers()['cache-control'].includes('no-store'))
  const newRefresh = (await context.cookies()).find((cookie) => cookie.name === 'WMS_REFRESH')
  assert(newRefresh && newRefresh.value !== oldRefresh.value, '刷新凭据应轮换')
  headers.Authorization = 'Bearer ' + renewed.accessToken
  await page.getByRole('heading', { name: 'Unit categories', exact: true }).waitFor()
  // U2：实际标准导航与权限，不依赖前端硬编码的树。
  const menus = await success(await context.request.get(api('/auth/me/menus'), { headers }))
  const masterdata = menus.find((item) => item.code === 'masterdata')
  assert(masterdata)
  const categoryMenu = menus.find((item) => item.routeName === 'uom-categories')
  assert.equal(categoryMenu.parentId, masterdata.id)
  assert.equal(categoryMenu.version, 1)
  assert(!menus.some((item) => item.code === 'system'))
  await page.goto(pageUrl('/'))
  await page.waitForURL((url) => url.pathname === categoryUrl)
  await page.getByRole('heading', { name: 'Unit categories', exact: true }).waitFor()
  const nav = page.locator('#main-navigation')
  const categoryLink = nav.getByRole('link', { name: 'Unit categories', exact: true })
  assert.equal(await categoryLink.getAttribute('aria-current'), 'page')
  const messageLabel = nav
    .getByRole('link', { name: 'Messages and translations' })
    .locator('.app-nav__label')
  assert(await messageLabel.evaluate((element) => element.scrollWidth <= element.clientWidth + 1))
  await page.setViewportSize({ width: 1920, height: 1080 })
  await page.screenshot({ path: u2Evidence + '/navigation-en-1920.png' })
  await page.setViewportSize({ width: 1366, height: 768 })
  await nav.getByRole('link', { name: 'Messages and translations' }).click()
  await page.waitForURL((url) => url.pathname === '/system/messages')
  await page.goBack()
  await page.waitForURL((url) => url.pathname === categoryUrl)
  assert.equal(await categoryLink.getAttribute('aria-current'), 'page')
  await page.goForward()
  await page.waitForURL((url) => url.pathname === '/system/messages')
  await page.goBack()
  await page.waitForURL((url) => url.pathname === categoryUrl)
  const toggle = page.locator('.app-sidebar__toggle')
  await toggle.click()
  await page.locator('.app-shell--collapsed').waitFor()
  await page.screenshot({ path: u2Evidence + '/navigation-collapsed.png' })
  await nav.getByRole('button', { name: 'Master data', exact: true }).press('Enter')
  await page.locator('.app-shell--collapsed').waitFor({ state: 'detached' })
  await toggle.click()
  await page.reload()
  await page.locator('.app-shell--collapsed').waitFor()
  await toggle.click()
  await page.setViewportSize({ width: 800, height: 530 })
  await page.locator('.app-mobile-trigger').click()
  await page.locator('.app-drawer').waitFor()
  await page.screenshot({ path: u2Evidence + '/navigation-narrow.png' })
  await page.locator('.app-drawer').getByRole('link', { name: 'Unit categories' }).click()
  await page.locator('.app-drawer').waitFor({ state: 'hidden' })
  await page.setViewportSize({ width: 1366, height: 768 })
  timing.category = await navigationTiming()
  const assetName = timing.category.assets.find((entry) => entry.file.endsWith('.js')).file
  const asset = await context.request.get(pageUrl(assetName))
  assert(asset.headers()['cache-control'].includes('immutable'))

  const code = 'Stage7-' + suffix
  const dialog = page.getByRole('dialog')
  const action = (name) => dialog.getByRole('button', { name, exact: true })
  const savePath = '/uom-category/save'
  await page.getByRole('button', { name: 'Create', exact: true }).click()
  await page.locator('#category-code').fill(code)
  await page.locator('#category-name').fill('Stage 7 browser fixture')
  await success(await submit(page, action('Save'), savePath, 'POST'))
  await dialog.waitFor({ state: 'hidden' })
  await page
    .getByRole('status')
    .filter({ hasText: 'Saved ' + code })
    .waitFor()
  await page.getByRole('searchbox').fill(code)
  const row = page.locator('.vxe-body--row').filter({ hasText: code })
  await row.waitFor()
  const reference = page.getByRole('combobox', { name: 'Find a category by reference' })
  await reference.fill(code)
  await page.getByRole('option').filter({ hasText: code }).click()
  assert((await reference.inputValue()).includes(code))
  await row.getByRole('button', { name: 'Edit', exact: true }).click()
  await page.locator('#category-name').fill('Stage 7 edited')
  await success(await submit(page, action('Save'), savePath, 'POST'))
  await dialog.waitFor({ state: 'hidden' })
  await row.getByText('Stage 7 edited').waitFor()
  assert.equal(new URL(page.url()).searchParams.get('q'), code)
  await page.reload()
  await row.getByText('Stage 7 edited').waitFor()
  const restored = await page.getByRole('searchbox').inputValue()
  assert.equal(
    restored,
    code,
    '重新加载后分类查询输入应随 URL 筛选值恢复：' +
      (new URL(page.url()).searchParams.get('q') === code ? 'URL 保留筛选' : 'URL 未保留筛选'),
  )
  await page.screenshot({ path: uxEvidence + '/U3/category-query-en.png' })

  const listing = await success(
    await context.request.post(api('/uom-category/page'), {
      headers,
      data: { pageNo: 1, pageSize: 10, params: { keyword: code } },
    }),
  )
  const record = listing.records.find((item) => item.code === code)
  await row.getByRole('button', { name: 'Edit', exact: true }).click()
  await page.locator('#category-name').fill('Retained browser draft')
  await success(
    await context.request.post(api(savePath), {
      headers,
      data: { id: record.id, code, name: 'Concurrent update', revision: record.revision },
    }),
  )
  const conflict = await submit(page, action('Save'), savePath, 'POST')
  assert.equal((await conflict.json()).code, 'UOM_CATEGORY_STALE')
  assert.equal(await page.locator('#category-name').inputValue(), 'Retained browser draft')
  await page.screenshot({ path: evidence + '/category-conflict.png' })
  assert(await action('Save').isDisabled())
  const latestPath = '/uom-category/' + record.id
  const readLatest = action('Read latest values')
  const rejectRead = (route) => route.abort('connectionreset')
  await page.route(api(latestPath), rejectRead)
  await readLatest.click()
  await dialog.getByText('The request failed. Please try again.').waitFor()
  assert.equal(await page.locator('#category-name').inputValue(), 'Retained browser draft')
  assert(await action('Save').isDisabled())
  await page.unroute(api(latestPath), rejectRead)
  await success(await submit(page, readLatest, latestPath, 'GET'))
  await dialog.getByText('Concurrent update', { exact: false }).waitFor()
  await page.setViewportSize({ width: 800, height: 530 })
  await page.screenshot({ path: uxEvidence + '/U4/category-conflict-en-short.png' })
  await action('Keep draft after review').click()
  assert.equal(await page.locator('#category-name').inputValue(), 'Retained browser draft')
  assert(await action('Save').isEnabled())
  await page.setViewportSize({ width: 1366, height: 768 })

  await assertCsp()
  await action('Cancel').click()
  await row.getByText('Concurrent update').waitFor()
  await row.getByRole('button', { name: 'Delete', exact: true }).click()
  await dialog.getByRole('textbox', { name: 'Reason' }).fill('Remove the E2E fixture')
  await success(
    await submit(page, action('Delete'), '/uom-category/' + record.id + '/actions/delete', 'POST'),
  )
  await row.waitFor({ state: 'hidden' })

  // 服务端已确认写入，但浏览器在收到响应前断线。
  await page.getByRole('button', { name: 'Create', exact: true }).click()
  const uncertainCode = 'U4-UNKNOWN-' + suffix
  await page.locator('#category-code').fill(uncertainCode)
  await page.locator('#category-name').fill('Unknown outcome fixture')
  let interceptedWrites = 0
  const loseWriteResponse = async (route) => {
    interceptedWrites++
    await success(await route.fetch())
    await route.abort('connectionreset')
  }
  await page.route(api(savePath), loseWriteResponse)
  await action('Save').click()
  await dialog.getByText(/The write outcome is unknown/).waitFor()
  assert.equal(await page.locator('#category-code').inputValue(), uncertainCode)
  assert(await action('Save').isDisabled())
  assert.equal(interceptedWrites, 1)
  const verified = await success(
    await context.request.post(api('/uom-category/page'), {
      headers,
      data: { pageNo: 1, pageSize: 10, params: { keyword: uncertainCode } },
    }),
  )
  assert.equal(verified.records.filter((item) => item.code === uncertainCode).length, 1)
  await page.screenshot({ path: uxEvidence + '/U4/category-unknown-write-en.png' })
  await page.unroute(api(savePath), loseWriteResponse)
  await action('Check command receipt').click()
  await dialog.waitFor({ state: 'hidden' })
  assert.equal(interceptedWrites, 1)

  const pagingPrefix = 'U3-PAGE-' + suffix
  for (let index = 10; index >= 0; index--) {
    await success(
      await context.request.post(api(savePath), {
        headers,
        data: { code: pagingPrefix + '-' + String(index).padStart(2, '0'), name: 'Page fixture' },
      }),
    )
  }
  await page.getByRole('searchbox').fill(pagingPrefix)
  const pager = page.getByRole('navigation', { name: /11 results/ })
  await pager.waitFor()
  await page.getByRole('button', { name: /Category code.*Sort ascending/ }).click()
  await page
    .locator('.vxe-body--row')
    .first()
    .getByText(pagingPrefix + '-00')
    .waitFor()
  await pager.getByRole('button', { name: 'Next', exact: true }).click()
  const lastPageRow = page.locator('.vxe-body--row').filter({ hasText: pagingPrefix + '-10' })
  await lastPageRow.waitFor()
  await lastPageRow.getByRole('button', { name: 'Delete', exact: true }).click()
  await dialog.getByRole('textbox', { name: 'Reason' }).fill('Remove the last page fixture')
  const [lastPageDelete] = await Promise.all([
    page.waitForResponse(
      (response) =>
        response.request().method() === 'POST' &&
        /^\/api\/uom-category\/\d+\/actions\/delete$/.test(new URL(response.url()).pathname),
    ),
    action('Delete').click(),
  ])
  await success(lastPageDelete)
  const firstPage = page.getByRole('navigation', { name: /10 results/ })
  await firstPage.waitFor()
  assert(await firstPage.getByRole('button', { name: 'Previous', exact: true }).isDisabled())
  await page
    .locator('.vxe-body--row')
    .first()
    .getByText(pagingPrefix + '-00')
    .waitFor()

  await page.goto(pageUrl('/system/messages'))
  await page.locator('.vxe-body--row').first().waitFor()
  assert.equal(
    await page
      .locator('.vxe-header--column')
      .filter({ hasText: /^Version$/ })
      .count(),
    0,
  )
  await page.setViewportSize({ width: 1920, height: 1080 })
  await page.evaluate(
    () =>
      new Promise((resolve) =>
        window.requestAnimationFrame(() => window.requestAnimationFrame(resolve)),
      ),
  )
  await page.screenshot({ path: uxEvidence + '/U3/messages-en-1920.png' })
  await page.setViewportSize({ width: 1366, height: 768 })
  await page
    .locator('.vxe-header--column')
    .filter({ hasText: /^Source text/ })
    .waitFor()
  await page
    .locator('.vxe-header--column')
    .filter({ hasText: /^Translation ·/ })
    .waitFor()
  assert.equal(
    await page
      .locator('.vxe-header--column')
      .filter({ hasText: /^Message key$/i })
      .count(),
    0,
  )
  await page.getByRole('button', { name: 'Technical details', exact: true }).click()
  await page
    .locator('.vxe-header--column')
    .filter({ hasText: /^Message key$/i })
    .waitFor()
  const messageRows = page.locator('.vxe-body--row')
  const firstKey = (await messageRows.first().locator('td').first().innerText()).trim()
  await success(
    await submit(
      page,
      page.getByRole('button', { name: 'Next', exact: true }),
      '/i18n/messages/page',
      'POST',
    ),
  )
  await page.waitForFunction((key) => {
    const cell = document.querySelector('.vxe-body--row td')
    return cell && cell.textContent.trim() !== key
  }, firstKey)
  const searchBox = page.getByRole('searchbox')
  await searchBox.fill('missing.u3.' + suffix)
  await page.getByText('No matching records.', { exact: false }).waitFor()
  await page.getByRole('button', { name: 'Clear search' }).click()
  await messageRows.first().waitFor()
  assert.equal((await messageRows.first().locator('td').first().innerText()).trim(), firstKey)
  assert.equal(new URL(page.url()).searchParams.get('q'), null)

  await page.getByRole('button', { name: 'Create', exact: true }).click()
  const messageKey = 'stage7.verify.' + suffix
  await page.locator('#message-messageKey').fill(messageKey)
  await page.locator('#message-context').fill('Stage 7 browser fixture')
  await success(await submit(page, action('Save'), '/i18n/messages', 'POST'))
  await page.locator('#translation-locale').click()
  await page.getByRole('option', { name: /\(en-US\)$/ }).click()
  await page.locator('#translation-text').fill('Stage 7 release translation')
  await success(
    await submit(
      page,
      action('Save translation'),
      '/i18n/messages/' + messageKey + '/translations/en-US',
      'PUT',
    ),
  )
  const bundleUrl = api('/i18n/runtime/bundle?locale=en-US')
  const bundle = await context.request.get(bundleUrl, { headers })
  assert.equal((await success(bundle)).messages[messageKey], 'Stage 7 release translation')
  assert.match(bundle.headers()['cache-control'], /private/)
  assert.equal(
    (
      await context.request.get(bundleUrl, {
        headers: { ...headers, 'If-None-Match': bundle.headers().etag },
      })
    ).status(),
    304,
  )
  await assertCsp()

  await page.goto(pageUrl('/preferences'))
  async function choosePreference(field, label) {
    await page.locator('#preference-' + field).click()
    await page.getByRole('option', { name: label, exact: true }).click()
  }
  await choosePreference('theme', 'Dark')
  await choosePreference('density', 'Compact')
  await choosePreference('locale', '简体中文')
  await success(
    await submit(
      page,
      page.getByRole('button', { name: 'Save', exact: true }),
      '/system/preferences/me',
      'PATCH',
    ),
  )
  await page.getByRole('button', { name: '恢复全部默认值', exact: true }).waitFor()
  await page.reload()
  await page.waitForFunction(
    () => document.querySelector('#preference-theme')?.textContent?.trim() === '暗色',
  )
  await page.screenshot({ path: evidence + '/preferences.png' })
  await page.screenshot({ path: uxEvidence + '/U5/preferences-zh-dark.png' })
  assert.equal(await page.locator('html').getAttribute('data-density'), 'compact')
  await page.goto(pageUrl('/system/languages'))
  await page.locator('.vxe-body--row').first().waitFor()
  await page.screenshot({ path: uxEvidence + '/U5/languages-zh-dark-compact.png' })
  const longLocaleText = page
    .locator('.everhaven-table-text')
    .getByText('English (United States)', { exact: true })
    .first()
  await longLocaleText.focus()
  assert(await longLocaleText.evaluate((element) => element === document.activeElement))
  assert(await longLocaleText.evaluate((element) => element.scrollWidth > element.clientWidth))

  await page.goto(pageUrl('/system/preferences'))
  await page.locator('#preference-theme').waitFor()
  await page.screenshot({ path: uxEvidence + '/U5/system-preferences-zh-dark-compact.png' })
  await page.goto(pageUrl('/system/users'))
  await page.getByRole('heading', { name: '用户管理', exact: true }).waitFor()
  await page.screenshot({ path: uxEvidence + '/U5/users-zh-dark-compact.png' })
  await mkdir(evidence + '/system-s1', { recursive: true })
  await page.screenshot({ path: evidence + '/system-s1/users.png' })
  await page.goto(pageUrl('/system/enterprise'))
  await page.locator('#enterprise-name').fill('EverHaven 隔离验收企业')
  await page.locator('#enterprise-shortName').fill('EH WMS')
  const savedEnterprise = await success(
    await submit(
      page,
      page.getByRole('button', { name: '保存', exact: true }),
      '/system/enterprise',
      'PUT',
    ),
  )
  assert.equal(savedEnterprise.shortName, 'EH WMS')
  await page.screenshot({ path: evidence + '/system-s1/enterprise.png' })
  await page.goto(pageUrl('/account'))
  await page.getByRole('heading', { name: '个人账户', exact: true }).waitFor()
  await page.screenshot({ path: evidence + '/system-s1/account.png' })
  await page.goto(pageUrl('/system/audit'))
  await page.getByRole('heading', { name: '管理审计', exact: true }).waitFor()
  const enterpriseEvent = page.locator('.vxe-body--row').filter({ hasText: '修改企业档案' })
  await enterpriseEvent.getByText('修改企业档案', { exact: true }).waitFor()
  await enterpriseEvent.getByText('成功', { exact: true }).waitFor()
  await enterpriseEvent.getByText('诊断信息', { exact: true }).click()
  await enterpriseEvent.getByText(/ENTERPRISE_PROFILE_UPDATED/).waitFor()
  await page.screenshot({ path: evidence + '/system-s1/audit.png' })
  for (const [method, route] of [
    ['GET', '/auth/admin/menus'],
    ['POST', '/auth/admin/menus'],
    ['PUT', '/auth/admin/menus/-105'],
  ]) {
    const removed = await context.request.fetch(api(route), { method, headers })
    assert.equal(removed.status(), 403)
  }
  await page.goto(pageUrl('/preferences'))

  await assertCsp()
  await success(
    await submit(
      page,
      page.getByRole('button', { name: '恢复全部默认值', exact: true }),
      '/system/preferences/me/reset',
      'POST',
    ),
  )
  const adminSession = await success(
    await context.request.get(preferences, {
      headers: { Authorization: 'Bearer ' + auth.accessToken },
    }),
  )
  assert.equal(adminSession.overrides.theme ?? null, null)

  const reader = 'stage7_reader_' + suffix
  const temporaryPassword = 'Wms!7-' + randomUUID()
  const newPassword = 'Wms!7-' + randomUUID()
  const readerAccount = await success(
    await context.request.post(api('/auth/admin/users'), {
      headers,
      data: { username: reader, displayName: 'Stage 7 Reader', password: temporaryPassword },
    }),
  )
  await success(
    await context.request.post(api('/auth/password/complete'), {
      data: { username: reader, temporaryPassword, newPassword },
    }),
  )
  const duty = await success(
    await context.request.post(api('/auth/admin/roles'), {
      headers,
      data: {
        code: 'UOM_TASK_' + suffix.toUpperCase(),
        name: 'Unit category maintenance',
        permissionCodes: ['masterdata:uom-categories:write'],
      },
    }),
  )
  const assignment = api('/auth/admin/users/' + readerAccount.id + '/roles/' + duty.id)
  await success(await context.request.put(assignment, { headers }))
  const worker = await browser.newContext({
    ignoreHTTPSErrors: process.env.WMS_E2E_SELF_SIGNED === 'yes',
  })
  try {
    const signedIn = await success(
      await worker.request.post(api('/auth/login'), {
        headers: { 'X-WMS-CSRF': '1' },
        data: { username: reader, password: newPassword },
      }),
    )
    const workerHeaders = { Authorization: 'Bearer ' + signedIn.accessToken }
    await success(
      await worker.request.post(api(savePath), {
        headers: workerHeaders,
        data: { code: 'S1_' + suffix, name: 'S1 authorized category' },
      }),
    )
    await success(await context.request.delete(assignment, { headers }))
    assert.equal(
      (
        await worker.request.post(api(savePath), {
          headers: workerHeaders,
          data: { code: 'S1_BLOCKED_' + suffix, name: 'Revoked authorization' },
        })
      ).status(),
      403,
    )
    const revoked = await success(
      await context.request.post(
        api('/auth/admin/users/' + readerAccount.id + '/sessions/revoke-all'),
        {
          headers,
          data: { commandId: randomUUID(), reason: 'S1 验收撤销' },
        },
      ),
    )
    assert.equal(revoked.revokedCount, 1)
    assert.equal(
      (await worker.request.get(api('/auth/me'), { headers: workerHeaders })).status(),
      401,
    )
  } finally {
    await worker.close()
  }
  await page.goto(pageUrl('/system/roles'))
  await page.getByRole('heading', { name: /^Roles$|^角色管理$/ }).waitFor()
  await page.getByRole('button', { name: 'Unit category maintenance', exact: true }).waitFor()
  await page.screenshot({ path: evidence + '/system-s1/roles.png' })
  await page.setViewportSize({ width: 960, height: 660 })
  await page.goto(pageUrl('/system/sessions?user=' + readerAccount.id))
  await page.getByRole('heading', { name: /^Sessions$|^会话管理$/ }).waitFor()
  await page
    .getByText(/^Ended$|^已结束$/)
    .first()
    .waitFor()
  await page.screenshot({ path: evidence + '/system-s1/sessions.png' })
  await page.setViewportSize({ width: 1366, height: 768 })
  await page.locator('.account-menu__trigger').click()
  await success(
    await submit(
      page,
      page.getByRole('menuitem', { name: /^Sign out$|^退出登录$/ }),
      '/auth/logout',
      'POST',
    ),
  )
  assert.equal((await context.request.get(api('/auth/me'), { headers })).status(), 401)
  assert(!(await context.cookies()).some((cookie) => cookie.name === 'WMS_REFRESH'))
  // 未授权原目标不得在登录后进入，按实际授权菜单回退。
  await page.goto(pageUrl('/system/users'))
  const restricted = await login(page, reader, newPassword)
  const noEntry = page.getByRole('heading', { name: /^No available features$|^暂无可用功能$/ })
  // 直接打开首页时 URL 可先就绪。等已有会话恢复再发起下一次整页导航。
  await page.waitForURL((url) => url.pathname === '/')
  await noEntry.waitFor()
  assert.equal(await page.getByRole('button', { name: /^Create$|^新增$/ }).count(), 0)
  assert.equal(
    await page
      .locator('#main-navigation')
      .getByRole('link', { name: /^Menus$|^菜单管理$/ })
      .count(),
    0,
  )
  await page.goto(pageUrl('/system/menus'))
  await page.waitForURL((url) => url.pathname === '/')
  await noEntry.waitFor()
  await page.goto(pageUrl('/system/users'))
  await page.waitForURL((url) => url.pathname === '/')
  await noEntry.waitFor()
  await page.goto(pageUrl('/'))
  await page.waitForURL((url) => url.pathname === '/')
  await noEntry.waitFor()
  await page.goto(pageUrl(categoryUrl))
  await page.waitForURL((url) => url.pathname === '/')
  await noEntry.waitFor()
  const denied = await context.request.post(api(savePath), {
    headers: { Authorization: 'Bearer ' + restricted.accessToken },
    data: { code, name: 'Forbidden' },
  })
  assert.equal(denied.status(), 403)
  assert.match(denied.headers()['x-request-id'], /^[\da-f-]{36}$/i)
  await assertCsp()
  assert.deepEqual(errors, [])
  await writeFile(
    u2Evidence + '/validation-summary.txt',
    '真实隔离 PostgreSQL、生产 JAR、Nginx HTTPS、Chromium E2E 通过。\n' +
      '已验证标准导航、默认入口、英文长标签、前进后退、折叠及窄窗口、非管理员权限。\n' +
      '截图为 CI 真实运行结果；不是 Chris 本机视觉验收或改造前对照。\n',
  )
  await writeFile(evidence + '/resource-timing.json', JSON.stringify(timing, null, 2) + '\n')
  console.log(browser.version(), '真实 HTTPS、会话、权限、分类、引用、译文、偏好和 CSP 验收通过。')
} catch (error) {
  // 避免输出浏览器动作中的输入值、HTTP 请求体和令牌。
  console.error(
    error.message.split('\n')[0],
    error.stack?.match(/\n\s+at.*production-e2e\.mjs[^\n]*/)?.[0] || '',
  )
  process.exitCode = 1
} finally {
  await browser.close()
}
