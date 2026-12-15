#!/usr/bin/env bash
set -euo pipefail

# 只接受回环 PostgreSQL。每次运行创建全新验收库。
if [[ ${WMS_E2E_ISOLATED:-} != yes || ${PGHOST:-} != 127.0.0.1 || -z ${PGUSER:-} || -z ${PGPASSWORD:-} ]]; then
  echo '请指定 WMS_E2E_ISOLATED=yes、PGHOST=127.0.0.1、PGUSER 和 PGPASSWORD。' >&2
  exit 2
fi
cd "$(dirname "$0")/.."
repo=$PWD
umask 077
scratch=$(mktemp -d /tmp/wms-release-check.XXXXXX)
db=wms_e2e_${scratch##*.}
PGDATABASE=$(printf "%s" "$db" | tr "[:upper:]" "[:lower:]")
export PGDATABASE
unset PGSERVICE PGSERVICEFILE
export PGHOSTADDR=127.0.0.1 PGPORT=${PGPORT:-5432}
export SERVER_PORT=${WMS_E2E_APP_PORT:-1900}
export WMS_MANAGEMENT_PORT=${WMS_E2E_MANAGEMENT_PORT:-1901}
https_port=${WMS_E2E_HTTPS_PORT:-19443}
http_port=${WMS_E2E_HTTP_PORT:-19080}
nginx_bin=${WMS_E2E_NGINX_BIN:-nginx}
mime_types=${WMS_E2E_NGINX_MIME_TYPES:-/etc/nginx/mime.types}
jar=$repo/server/wms-bootstrap/target/wms-bootstrap-1.0.0.jar
db_created=false
nginx_started=false
app_pid=
nginx_args=(-p "$scratch/" -e "$scratch/nginx-start.log" -c "$scratch/nginx.conf")

cleanup() {
  local status=$?
  if $nginx_started; then
    local nginx_pid=
    if [[ -s $scratch/nginx.pid ]]; then nginx_pid=$(<"$scratch/nginx.pid"); fi
    if [[ $nginx_pid =~ ^[1-9][0-9]*$ ]] && (( nginx_pid > 1 )); then
      "$nginx_bin" "${nginx_args[@]}" -s quit || status=1
    else
      echo '验收 Nginx 已启动但缺少有效 PID，无法正常停止。' >&2
      status=1
    fi
  fi
  if [[ -n $app_pid ]]; then
    kill "$app_pid" 2>/dev/null || true
    wait "$app_pid" 2>/dev/null || true
  fi
  if $db_created; then dropdb "$PGDATABASE" || status=1; fi
  if [[ -f $scratch/tls.key ]]; then rm "$scratch/tls.key" || status=1; fi
  echo "本机验收诊断目录（私有） $scratch"
  exit "$status"
}
trap cleanup EXIT

createdb "$PGDATABASE"
db_created=true
mkdir -p "$scratch/site/current" "$scratch/site/shared/assets"
cp -R web/dist/assets/. "$scratch/site/shared/assets/"
cp web/dist/index.html web/dist/favicon.ico "$scratch/site/current/"
cp deploy/nginx-security-headers.conf "$scratch/"
openssl req -x509 -newkey rsa:2048 -nodes -days 1 -subj /CN=localhost \
  -addext subjectAltName=DNS:localhost -keyout "$scratch/tls.key" -out "$scratch/tls.crt" \
  > "$scratch/tls.log" 2>&1
sed -e 's/wms.example.invalid/localhost/g' \
  -e "s|listen 80;|listen 127.0.0.1:$http_port;|" \
  -e "s|listen 443 ssl;|listen 127.0.0.1:$https_port ssl;|" \
  -e "s|https://localhost\\\$request_uri|https://localhost:$https_port\$request_uri|" \
  -e "s|/srv/everhaven-wms|$scratch/site|g" \
  -e "s|/etc/nginx/snippets/wms-security-headers.conf|$scratch/nginx-security-headers.conf|g" \
  -e "s|/etc/nginx/tls/wms-fullchain.pem|$scratch/tls.crt|" \
  -e "s|/etc/nginx/tls/wms-key.pem|$scratch/tls.key|" \
  -e "s|/var/log/nginx/|$scratch/|g" \
  -e "s|127.0.0.1:1900/|127.0.0.1:$SERVER_PORT/|" deploy/nginx-wms.conf > "$scratch/site.conf"
# 验收实例不能继承发行版的系统日志及临时目录，始终以当前用户运行。
mkdir -p "$scratch"/{client-body,proxy,fastcgi,uwsgi,scgi}
cat > "$scratch/nginx.conf" <<NGINX
pid $scratch/nginx.pid;
error_log $scratch/nginx-start.log warn;
events {}
http {
  include "$mime_types";
  access_log $scratch/nginx-access.log;
  client_body_temp_path $scratch/client-body;
  proxy_temp_path $scratch/proxy;
  fastcgi_temp_path $scratch/fastcgi;
  uwsgi_temp_path $scratch/uwsgi;
  scgi_temp_path $scratch/scgi;
  include $scratch/site.conf;
}
NGINX
"$nginx_bin" "${nginx_args[@]}" -t
"$nginx_bin" "${nginx_args[@]}"
nginx_started=true

export SPRING_PROFILES_ACTIVE=prod
export POSTGRES_URL="jdbc:postgresql://127.0.0.1:$PGPORT/$PGDATABASE?currentSchema=wms&connectTimeout=5"
export POSTGRES_USERNAME=$PGUSER POSTGRES_PASSWORD=$PGPASSWORD
export WMS_ID_WORKER_ID=1 WMS_ID_DATA_CENTER_ID=0 WMS_JWT_SECRET
WMS_JWT_SECRET=$(openssl rand -base64 32)
java -jar "$jar" --wms.masterdata.units-enabled=true > "$scratch/application.log" 2>&1 &
app_pid=$!
curl --noproxy '*' -fs --retry 25 --retry-connrefused --retry-delay 1 --max-time 3 \
  "http://127.0.0.1:$WMS_MANAGEMENT_PORT/actuator/health/readiness"

# 验收角色只存在于此脚本新建的数据库，覆盖旧分类用例需要的显式授权。
psql -X -q -v ON_ERROR_STOP=1 <<'SQL'
INSERT INTO wms.auth_role (id, code, name, scope, api_managed, created_by, updated_by)
VALUES (2194300000000099000, 'MD_CATALOG_E2E', 'MD Catalog E2E', 'GLOBAL', true, 'TEST', 'TEST');
INSERT INTO wms.auth_role_permission (role_id, permission_id, scope)
SELECT 2194300000000099000, id, scope FROM wms.auth_permission
WHERE code IN ('page:masterdata:units', 'masterdata:uom-categories:read', 'masterdata:uom-categories:write',
               'masterdata:uom-categories:delete');
INSERT INTO wms.auth_user_role (user_id, role_id, granted_by)
SELECT id, 2194300000000099000, 'TEST' FROM wms.auth_user WHERE username = 'admin';
SQL

export WMS_E2E_ORIGIN="https://localhost:$https_port" WMS_E2E_SELF_SIGNED=yes
export WMS_E2E_ADMIN_USERNAME=admin WMS_E2E_ADMIN_PASSWORD=admin
cd "$repo/web"
pnpm test:e2e
