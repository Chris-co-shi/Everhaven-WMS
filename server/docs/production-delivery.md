# WMS 生产交付与恢复

浏览器访问 Nginx HTTPS。Nginx 提供 Vue 静态文件并将同源 `/api/` 代理到回环地址的 Spring Boot，转发时去掉一层 `/api/`。WMS 连接 PostgreSQL。以下命令以仓库根目录为起点，部署样例面向同机 Linux Nginx 与 Spring Boot。

## 构建和构件

- Java 25、Maven 3.9.16、Node 24.24.0、pnpm 10.33.0、PostgreSQL 18.4。Nginx 需启用 HTTPS 模块。Linux 服务样例使用 systemd。
- Spring Boot 4.1.3。Framework BOM、Core、I18n 当前解析为 `0.0.1-SNAPSHOT`。仓库内 Maven 设置声明 GitHub Packages，账号和只读凭据由环境提供。本地已有 Framework 安装时可通过 `-Dmaven.repo.local=/显式路径` 指定库。记录实际 JAR 和 POM 的 SHA-256 以及可取得的仓库时间戳。远端 SNAPSHOT 可变。后续发布 Framework 不可变正式版后，WMS 独立变更版本并重跑契约和真实集成，才具备固定构件输入。
- CI 的可信分支运行后端完整回归、前端及生产浏览器验证。外部 PR 运行无私有包凭据的 Web 检查。PR 使用目标提交的 OpenAPI，main 推送使用事件中的前一提交，手动运行可传完整 `base_sha`。摘要会标明未比较的情况。

先在隔离 PostgreSQL 初始化测试库，设置 `WMS_AUTH_TEST_JDBC_URL`、`WMS_AUTH_TEST_JDBC_USER`、`WMS_AUTH_TEST_JDBC_PASSWORD`。构建环境的 `GITHUB_ACTOR` 和 `GITHUB_TOKEN` 用于读取 Framework 构件。

```bash
revision=$(git rev-parse HEAD)
mvn -B -ntp -s server/.mvn/framework-settings.xml -f server/pom.xml \
  -Dwms.build.revision="$revision" clean verify
(
  cd web
  pnpm install --frozen-lockfile
  pnpm test
  pnpm api:check-live
  pnpm check
  VITE_WMS_BUILD_VERSION="$revision" pnpm build
)
```

产物为 `server/wms-bootstrap/target/wms-bootstrap-1.0.0.jar` 和 `web/dist/`。发布记录保存提交、产物 SHA-256、Framework 构件、SQL 版本和审批。依赖风险与实际验收见 [Web 基础工程进度](../../web/docs/architecture/web-foundation-progress.md)。

## PostgreSQL 初始化和升级

迁移连接使用维护者账户和显式目标。令 `PGHOST`、`PGPORT`、`PGDATABASE`、`PGUSER`、`PGOPTIONS='-c search_path=wms'` 指向目标，由 `PGPASSFILE` （权限 0600）或受控服务配置提供凭据。事先创建目标库和 schema，并让迁移角色拥有 schema。运行角色只需要连接数据库、使用 schema、读写 WMS 表及访问所需序列。以下命令中的数据库名和角色名按目标环境替换。

```sql
GRANT CONNECT ON DATABASE wms TO wms_runtime;
GRANT USAGE ON SCHEMA wms TO wms_runtime;
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA wms TO wms_runtime;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA wms TO wms_runtime;
```

在初次迁移后、每次增加对象后重新核对运行账号授权。新库执行 `bash server/scripts/apply-sql.sh initial`。脚本显式维护 18 项清单，按版本初始化 I18n、Auth/RBAC、主数据、菜单、Preferences、UI 文案、唯一约束。历史 `V20261210_04__init_admin.sql` 专供开发联调。生产首位管理员按 [安全上线与运维](security-operations.md#首位管理员开通与恢复) 开通，同源 HTTP 路径为 `/api/auth/password/complete`。

升级先停止写入、备份，再用发布记录中**已提交的最后版本**执行增量，例如 `bash server/scripts/apply-sql.sh V20261210_05`。脚本按单文件事务运行，带事务的历史脚本保留原边界。任一脚本失败即停止，当前文件回滚。前面已提交的文件仍有效，按最后一条“已提交”记录核对后续跑。全量清单按一次性执行管理。单个脚本的幂等条件以该文件为准，遇部分升级优先核对结构与数据。

从阶段 5 之前升级时，先查 `SELECT code,count(*) FROM wms.uom_category GROUP BY code HAVING count(*) > 1;`（表已存在时）。新增唯一约束会因历史重复编码回滚。重复数据由维护人员结合业务修正后续跑。SQL 完成后再启动 JAR，由 Hibernate 校验结构。

## Nginx、JAR 与原子发布

安装 [站点配置](../../deploy/nginx-wms.conf) 至 Nginx 的 `http` 引入目录，安装 [安全头配置](../../deploy/nginx-security-headers.conf) 至 `/etc/nginx/snippets/wms-security-headers.conf`。替换示例域名、证书路径，保留 `mime.types` 加载。Nginx 覆盖 Host、协议和客户端地址，并清除传入的标准 Forwarded 头。Spring 只信任本机代理。执行 `nginx -t` 再 reload，API 端口和管理端口保留回环绑定。

创建 `wms` 系统用户，安装 [环境变量样例](../../deploy/wms.env.example) 到 `/etc/everhaven-wms/wms.env`，替换占位内容并以 root 和 0600 权限保管。开发 profile 也需显式注入数据库账号和密码，可用 `POSTGRES_URL` 连接开发库。JWT 使用 `openssl rand -base64 32` 生成随机密钥。数据库跨主机时按实际证书配置 JDBC `sslmode=verify-full`。将 [systemd 单元](../../deploy/everhaven-wms.service) 安装到 `/etc/systemd/system/everhaven-wms.service`，按实际 Java 路径调整，再执行 `systemctl daemon-reload`。也可在已安全注入环境变量的服务进程中执行 `java -jar /srv/everhaven-wms/current/wms-bootstrap.jar`。

用唯一发布编号，在同一文件系统新建发布目录，先复制内容哈希资源，再切换入口。命令由发布账号执行，Nginx 和 WMS 账号需要目标读权限。

```bash
(
  set -e
  root=/srv/everhaven-wms
  release="$root/releases/$revision"
  install -d "$root/releases" "$root/shared/assets"
  mkdir "$release"
  rsync -a --ignore-existing web/dist/assets/ "$root/shared/assets/"
  rsync -a --exclude=assets --exclude=.vite web/dist/ "$release/"
  install -m 0644 server/wms-bootstrap/target/wms-bootstrap-1.0.0.jar "$release/wms-bootstrap.jar"
  ln -s "$release" "$root/current.next"
  mv -Tf "$root/current.next" "$root/current"
  systemctl restart everhaven-wms
)
```

`index.html` 需重新验证。哈希资源保留前后兼容版本，长期缓存且不覆盖同名文件。清理旧资源前核对活跃页面、回退版本和访问日志。旧页面缺失异步分块时，记下诊断时间并在确认未提交表单内容后整页刷新。Bundle 通过 ETag 和 `private, no-cache` 校验。认证和个人 API 禁用公共代理缓存，Token 响应为 `no-store`。CSP 允许本站脚本，内嵌样式供组件动态布局使用，内嵌字体供 Vxe 图标使用。生产 dist 不包含 Source Map，Nginx 也拦截 `.map`。

## 发布前后和故障定位

1. 发布前核对同版 JAR/dist、SQL 基线、备份与恢复时限、域名证书和实际环境文件。执行 `nginx -t`，检查无默认账号。
2. 发布后在应用主机访问 `curl -fsS http://127.0.0.1:1901/actuator/health/readiness`，再检查 `/actuator/info` 里的版本和 `/actuator/metrics/http.server.requests`。管理端点不经 Nginx。外部检查首页、深链接、未认证 API 401、认证 Cookie、登录退出及分类读写。
3. 入口异常用 Nginx 请求日志定位状态、上游耗时和 Request ID，再用 `journalctl -u everhaven-wms --since '-15 min'` 查应用。请求日志不含查询串。限制日志目录读取权限。若代理报 502/504，核对回环端口、进程、连接池及数据库可达性。JPA 启动失败优先检查 SQL 版本、角色授权及 schema。认证失败查已有授权/登录审计，技术失败使用 Request ID。前端控制台只记录诊断分类、版本、联网标志和可校验的 Request ID。
4. 回退应用时，将 `current.next` 指向兼容的前版目录后原子替换 `current`，重启并检查 readiness、版本和页面。若旧 JAR 与新 schema 不兼容，按数据库恢复流程切换，评估备份点后的写入损失。

隔离端到端验收需要本机 PostgreSQL、可创建临时库的专用账号、Nginx 和 Playwright。构建上述产物后执行 `cd web && pnpm exec playwright install chromium`，回到根目录并设置 `WMS_E2E_ISOLATED=yes`、`PGHOST=127.0.0.1`、`PGPORT`、`PGUSER`、`PGPASSWORD`，运行 `bash deploy/verify-local.sh`。本机 Chrome 设置 `WMS_E2E_CHROME_CHANNEL=chrome`。其他 Nginx 安装提供 `WMS_E2E_NGINX_BIN` 和 `WMS_E2E_NGINX_MIME_TYPES`。端口冲突时可设 `WMS_E2E_APP_PORT`、`WMS_E2E_MANAGEMENT_PORT`、`WMS_E2E_HTTP_PORT`、`WMS_E2E_HTTPS_PORT`。默认端口为 1900、1901、19080、19443。

## 备份与恢复

用 PostgreSQL 18.4 工具将备份写入受控目录，再在另一个数据库恢复。生产升级前保留发布时点、数据库名、schema、所有者和 ACL 记录。示例以应用专用数据库为范围。DBA 先准备角色和源库备份权限。`wms_owner` 是迁移所有者，`wms_runtime` 是运行账户。恢复操作账号须具备创建目标库及 `SET ROLE wms_owner` 的权限。角色密码独立保管和轮换。

```bash
umask 077
pg_dump -Fc --no-owner --no-privileges -d wms -f wms-before-release.dump
sha256sum wms-before-release.dump
pg_restore --list wms-before-release.dump
createdb --owner=wms_owner wms_restore
pg_restore --exit-on-error --single-transaction --no-owner --no-privileges \
  --role=wms_owner -d wms_restore wms-before-release.dump
```

重新授予运行账号上述 schema、表和序列权限。核对行数、数据库约束、角色及权限数据，再在隔离应用配置中更新 `POSTGRES_URL` 并验证登录、权限和核心读写。备份含敏感认证数据，限制访问、加密保管并定期测试恢复。恢复旧备份的切换由维护人员批准，明确恢复时间点及后续写入的处理。JAR 回退单独管理。
