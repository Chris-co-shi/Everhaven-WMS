#!/usr/bin/env bash
set -euo pipefail

# 连接信息使用 libpq 的 PG* 环境变量或 PGSERVICE。由发布记录提供已部署的最后版本。
if [[ -z ${PGSERVICE:-} && ( -z ${PGHOST:-} || -z ${PGDATABASE:-} ) ]]; then
  echo '需显式设置 PGSERVICE，或同时设置 PGHOST 和 PGDATABASE。' >&2
  exit 2
fi
cd "$(dirname "$0")/.."
from=${1:-initial}
to=${2:-latest}
if (( $# > 2 )); then
  echo "用法：$0 [initial|VYYYYMMDD_NN] [latest|VYYYYMMDD_NN]" >&2
  exit 2
fi
export LC_ALL=C
migrations=(
  wms-system/src/main/resources/db/migration/V20261206_01__create_wms_i18n_tables.sql
  wms-system/src/main/resources/db/migration/V20261207_01__create_auth_identity_tables.sql
  wms-system/src/main/resources/db/migration/V20261207_02__use_boolean_auth_user_enabled.sql
  wms-system/src/main/resources/db/migration/V20261207_03__create_auth_admin_rbac_and_audit.sql
  wms-system/src/main/resources/db/migration/V20261208_01__enable_dynamic_global_role_management.sql
  wms-system/src/main/resources/db/migration/V20261209_01__add_auth_login_history.sql
  wms-system/src/main/resources/db/migration/V20261209_02__enable_global_role_updates.sql
  wms-system/src/main/resources/db/migration/V20261209_03__protect_existing_business_writes.sql
  wms-system/src/main/resources/db/migration/V20261209_04__limit_interactive_authentication.sql
  wms-system/src/main/resources/db/migration/V20261209_05__create_auth_refresh_credential.sql
  wms-system/src/main/resources/db/migration/V20261209_06__index_expired_auth_sessions.sql
  wms-system/src/main/resources/db/migration/V20261209_07__align_i18n_identity_columns.sql
  wms-masterdata/src/main/resources/db/migration/V20261209_08__create_uom_category.sql
  wms-system/src/main/resources/db/migration/V20261210_01__system_navigation.sql
  wms-system/src/main/resources/db/migration/V20261210_02__audit_system_navigation.sql
  wms-system/src/main/resources/db/migration/V20261210_03__runtime_i18n_preferences.sql
  wms-system/src/main/resources/db/migration/V20261210_05__design_system_uom.sql
  wms-masterdata/src/main/resources/db/migration/V20261210_06__unique_uom_category_code.sql
  wms-system/src/main/resources/db/migration/V20261211_01__u0_preferences_messages.sql
  wms-system/src/main/resources/db/migration/V20261211_02__u2_navigation.sql
  wms-system/src/main/resources/db/migration/V20261211_03__u4_write_feedback.sql
  wms-system/src/main/resources/db/migration/V20261213_01__last_administrator_message.sql
  wms-system/src/main/resources/db/migration/V20261213_02__administrator_grant_message.sql
  wms-system/src/main/resources/db/migration/V20261213_03__management_sessions.sql
  wms-system/src/main/resources/db/migration/V20261213_04__account_profiles.sql
  wms-system/src/main/resources/db/migration/V20261213_05__enterprise_profile.sql
  wms-system/src/main/resources/db/migration/V20261213_06__enterprise_default_locale.sql
  wms-system/src/main/resources/db/migration/V20261213_07__system_ui_text.sql
  wms-system/src/main/resources/db/migration/V20261213_08__retire_menu_management.sql
  wms-system/src/main/resources/db/migration/V20261213_09__translation_standards.sql
  wms-system/src/main/resources/db/migration/V20261213_10__role_profile_version.sql
)
# V20261210_04 是本地联调账号，生产清单排除。
versions=" initial latest "
for file in "${migrations[@]}"; do
  version=${file##*/}
  versions+="${version%%__*} "
done
if [[ $from = latest || $to = initial || $versions != *" $from "* || $versions != *" $to "* ]] ||
   [[ $from != initial && $to != latest && $from > $to ]]; then
  echo "无效的 SQL 发布区间：$from → $to" >&2
  exit 2
fi
psql -X --no-password -v ON_ERROR_STOP=1 -Atc 'SELECT current_database(), current_user, current_schema()'
for file in "${migrations[@]}"; do
  version=${file##*/}
  version=${version%%__*}
  if [[ $from != initial && ! $version > $from ]] ||
     [[ $to != latest && $version > $to ]]; then
    continue
  fi
  echo "执行 $version"
  case $version in
    V20261210_01|V20261210_03|V20261210_05)
      psql -X --no-password -v ON_ERROR_STOP=1 -f "$file" ;;
    *)
      psql -X --no-password -v ON_ERROR_STOP=1 --single-transaction -f "$file" ;;
  esac
  echo "已提交 $version"
done
