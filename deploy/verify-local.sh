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
bash server/scripts/apply-sql.sh > "$scratch/sql.log"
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
export POSTGRES_URL="jdbc:postgresql://127.0.0.1:$PGPORT/$PGDATABASE?currentSchema=public&connectTimeout=5"
export POSTGRES_USERNAME=$PGUSER POSTGRES_PASSWORD=$PGPASSWORD
export WMS_ID_WORKER_ID=1 WMS_ID_DATA_CENTER_ID=0 WMS_JWT_SECRET
WMS_JWT_SECRET=$(openssl rand -base64 32)
export WMS_BOOTSTRAP_ADMIN_USERNAME=wms_e2e_admin WMS_BOOTSTRAP_ADMIN_DISPLAY_NAME='WMS E2E Admin'
export WMS_BOOTSTRAP_ADMIN_TEMPORARY_PASSWORD="Aa7!$(openssl rand -hex 16)"
java -jar "$jar" --spring.main.web-application-type=none --wms.auth.provision-admin=true \
  > "$scratch/provision.log" 2>&1
WMS_E2E_ADMIN_USERNAME=$WMS_BOOTSTRAP_ADMIN_USERNAME
temporary=$WMS_BOOTSTRAP_ADMIN_TEMPORARY_PASSWORD
unset WMS_BOOTSTRAP_ADMIN_USERNAME WMS_BOOTSTRAP_ADMIN_TEMPORARY_PASSWORD WMS_BOOTSTRAP_ADMIN_DISPLAY_NAME

java -jar "$jar" > "$scratch/application.log" 2>&1 &
app_pid=$!
curl --noproxy '*' -fs --retry 25 --retry-connrefused --retry-delay 1 --max-time 3 \
  "http://127.0.0.1:$WMS_MANAGEMENT_PORT/actuator/health/readiness"

export WMS_E2E_ORIGIN="https://localhost:$https_port" WMS_E2E_SELF_SIGNED=yes
export WMS_E2E_ADMIN_USERNAME WMS_E2E_ADMIN_PASSWORD="Aa7!$(openssl rand -hex 16)"
curl --noproxy '*' -fsS --cacert "$scratch/tls.crt" -H 'Content-Type: application/json' \
  --data-binary @- "$WMS_E2E_ORIGIN/api/auth/password/complete" > /dev/null <<JSON
{"username":"$WMS_E2E_ADMIN_USERNAME","temporaryPassword":"$temporary","newPassword":"$WMS_E2E_ADMIN_PASSWORD"}
JSON
unset temporary
cd "$repo/web"
pnpm test:e2e
