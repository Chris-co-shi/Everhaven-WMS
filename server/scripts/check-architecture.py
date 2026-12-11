#!/usr/bin/env python3
"""WMS 最小架构门禁。标准库实现；不是 Java AST 或 Maven 依赖解析器。"""
import argparse
import re
import tempfile
from pathlib import Path
from xml.etree import ElementTree as ET

NS = {"m": "http://maven.apache.org/POM/4.0.0"}
GROUP = "com.everhaven.wms"
BASE = "server/wms-bootstrap/src/main/java/com/everhaven/wms/"
SYSTEM = "server/wms-system/src/main/java/com/everhaven/wms/system/i18n/"
WORK = BASE + "i18n/SpringI18nUnitOfWork.java"
STORE = BASE + "i18n/JpaI18nManagementStore.java"
MESSAGE_REPO = SYSTEM + "repository/I18nMessageRepository.java"
TRANSLATION_REPO = SYSTEM + "repository/I18nTranslationRepository.java"
MESSAGE_ENTITY = SYSTEM + "entity/I18nMessageEntity.java"
BASE_CONFIG = "server/wms-bootstrap/src/main/resources/application.yml"

# 擦除注释、字符串及文本块，保留换行；不把注释掉的 @Entity 或 SQL 文本误判为代码。
JAVA_NON_CODE = re.compile(
    r'"""(?:\\[\s\S]|(?!""")[\s\S])*"""|"(?:\\.|[^"\\])*"'
    r"|'(?:\\.|[^'\\])*'|//[^\n]*|/\*[\s\S]*?\*/"
)
JDBC = re.compile(
    r"\borg\.springframework\.jdbc\.(?:core|object|datasource)\."
    r"|\bjava\.sql\.(?:Connection|Statement|PreparedStatement|CallableStatement|DriverManager|ResultSet)\b"
    r"|\b(?:JdbcTemplate|NamedParameterJdbcTemplate|JdbcClient|JdbcOperations|NamedParameterJdbcOperations"
    r"|JdbcDaoSupport|ConnectionCallback|PreparedStatement|CallableStatement|DriverManager|ResultSet"
    r"|RowMapper|ResultSetExtractor|DataSourceUtils)\b"
)
# 不是文件级任意 JDBC 白名单：仅消去目前获准的 import、字段、构造和隔离级别调用。
WORK_EXCEPTIONS = (
    r"import\s+org\.springframework\.jdbc\.core\.ConnectionCallback\s*;",
    r"import\s+org\.springframework\.jdbc\.core\.JdbcTemplate\s*;",
    r"import\s+java\.sql\.Connection\s*;",
    r"private\s+final\s+JdbcTemplate\s+jdbc\s*;",
    r"this\.jdbc\s*=\s*new\s+JdbcTemplate\s*\(\s*dataSource\s*\)\s*;",
    r"jdbc\s*\.\s*execute\s*\(\s*\(\s*ConnectionCallback\s*<\s*Integer\s*>\s*\)"
    r"\s*Connection\s*::\s*getTransactionIsolation\s*\)",
)
ENTITY = re.compile(r"@\s*(?:jakarta\.persistence\.)?Entity\b")
SETTER = re.compile(r"@\s*(?:lombok\.)?(?:Setter|Data)\b")
STATE_SETTER = re.compile(
    r"\bpublic\s+(?:final\s+)?[\w.$<>, ?\[\]]+\s+"
    r"set(?:Id|Revision|Version|Digest|CreatedBy|CreatedAt|UpdatedBy|UpdatedAt)\s*\("
)
DTO = re.compile(r"\bcom\.everhaven\.wms\.(?:[\w$]+\.)*dto\b")
AGGREGATE_WRITE = re.compile(
    r"(?:\.|::)\s*(?:insertNewMessage|advanceRevision|updateTranslationText|deleteStoredTranslations)\b"
)
OSIV = re.compile(r"^\s*(?:spring\.jpa\.)?open-in-view\s*[:=]\s*([^#\r\n]+)", re.M)


def code_only(source):
    return JAVA_NON_CODE.sub(lambda m: re.sub(r"[^\n]", " ", m.group()), source)


def check(root):
    """返回 (规则编号, 仓库相对路径, 原因)，不输出源码或配置值。"""
    errors = []

    def fail(rule, path, reason):
        errors.append((rule, path, reason))

    def xml(path):
        return ET.parse(root / path).getroot()

    def value(node, tag, default=""):
        return (node.findtext("m:" + tag, default=default, namespaces=NS) or "").strip()

    def deps(pom):
        # 仅实际直接依赖，包括 profile；不把 dependencyManagement 或插件依赖误判为业务依赖。
        return pom.findall("m:dependencies/m:dependency", NS) + pom.findall(
            "m:profiles/m:profile/m:dependencies/m:dependency", NS
        )

    parent_path = "server/pom.xml"
    try:
        parent = xml(parent_path)
        modules = [x.text.strip() for x in parent.findall("m:modules/m:module", NS) if x.text]
    except (OSError, ET.ParseError):
        fail("ARCH-01", parent_path, "无法解析父 POM")
        return errors
    if not modules:
        fail("ARCH-01", parent_path, "父 POM 未声明模块")
    for module in [""] + modules:
        path = parent_path if not module else "server/" + module + "/pom.xml"
        try:
            pom = parent if not module else xml(path)
        except (OSError, ET.ParseError):
            fail("ARCH-01", path, "无法解析模块 POM")
            continue
        name = value(pom, "artifactId")
        for dep in deps(pom):
            group = value(dep, "groupId")
            if group in ("$" + "{project.groupId}", "$" + "{pom.groupId}"):
                group = GROUP
            artifact = value(dep, "artifactId")
            if group == GROUP:
                if (not module or name == "wms-common" or artifact == "wms-bootstrap"
                        or (name == "wms-api" and artifact not in ("wms-common", "wms-api"))):
                    fail("ARCH-01", path, "禁止的 WMS 模块依赖方向")
            common_or_parent = not module or name == "wms-common"
            if common_or_parent and (
                (group == "org.springframework.boot" and
                 (artifact.startswith("spring-boot-starter-web") or artifact == "spring-boot-starter-data-jpa"))
                or (group == "com.everhaven" and artifact == "everhaven-i18n")
            ):
                fail("ARCH-02", path, "Common 或父 POM 不得引入 Web/JPA Starter 或 I18n")
            if group == "org.postgresql" and artifact == "postgresql":
                if name != "wms-bootstrap" or value(dep, "scope") != "runtime":
                    fail("ARCH-02", path, "PostgreSQL Driver 只能在 Bootstrap 声明 runtime")

    sources = sorted((root / "server").glob("*/src/main/java/**/*.java"))
    if not sources:
        fail("ARCH-03", "server", "未找到生产 Java 源码，检查范围异常")
    seen = set()
    for file in sources:
        path = file.relative_to(root).as_posix()
        seen.add(path)
        code = code_only(file.read_text(encoding="utf-8"))
        jdbc_code = code
        if path == WORK:
            for pattern in WORK_EXCEPTIONS:
                # 每个获准片段最多消去一次；新增同形态调用也需重新审查。
                jdbc_code = re.sub(pattern, " ", jdbc_code, count=1)
            if re.search(r"\bjdbc\b", jdbc_code):
                fail("ARCH-03", path, "隔离级别 JDBC 例外之外的调用")
        if JDBC.search(jdbc_code):
            fail("ARCH-03", path, "生产代码使用未批准 JDBC 持久化类型")
        if ENTITY.search(code):
            if SETTER.search(code) or STATE_SETTER.search(code):
                fail("ARCH-04", path, "Entity 暴露自动 Setter/Data 或持久化状态 setter")
            if DTO.search(code):
                fail("ARCH-05", path, "Entity 直接引用 HTTP DTO")
        if path == MESSAGE_ENTITY:
            if not re.search(r"@\s*(?:org\.hibernate\.annotations\.)?Immutable\b", code) or re.search(
                r"@\s*(?:jakarta\.persistence\.)?Version\b", code
            ):
                fail("ARCH-06", path, "消息实体必须只读，聚合版本仅由 CAS 推进")
        if path in (MESSAGE_REPO, TRANSLATION_REPO):
            if not re.search(r"\bextends\s+Repository\s*<", code) or re.search(
                r"\b(?:JpaRepository|CrudRepository|ListCrudRepository|PagingAndSortingRepository)\b", code
            ):
                fail("ARCH-06", path, "聚合 Repository 不得继承通用 CRUD 接口")
            if path == MESSAGE_REPO and re.search(r"\b(?:save\w*|delete\w*)\s*\(", code):
                fail("ARCH-06", path, "消息 Repository 不得暴露普通保存或删除")
        if path != STORE and AGGREGATE_WRITE.search(code):
            fail("ARCH-06", path, "聚合 CAS 或译文写命令只能在 ManagementStore 调用")
        if path not in (STORE, WORK, TRANSLATION_REPO) and re.search(
            r"\bI18nTranslationRepository\b", code
        ):
            fail("ARCH-06", path, "译文 Repository 仅供聚合 Store 和工作单元装配")
        if path == WORK and re.search(r"\btranslations\s*(?:\.|::)\s*(?:save\w*|flush|delete\w*)\b", code):
            fail("ARCH-06", path, "工作单元不得直接保存或删除译文")
    for path in (WORK, STORE, MESSAGE_REPO, TRANSLATION_REPO, MESSAGE_ENTITY):
        if path not in seen:
            fail("ARCH-06", path, "既定聚合边界文件缺失，需评审门禁与重构")

    config_seen = False
    for file in sorted((root / "server").glob("*/src/main/resources/application*")):
        if file.suffix not in (".yml", ".yaml", ".properties"):
            continue
        path = file.relative_to(root).as_posix()
        values = OSIV.findall(file.read_text(encoding="utf-8"))
        for setting in values:
            if setting.strip().strip("\"'").lower() != "false":
                fail("ARCH-06", path, "应用配置的 OSIV 必须显式关闭")
        if path == BASE_CONFIG:
            config_seen = bool(values)
    if not config_seen:
        fail("ARCH-06", BASE_CONFIG, "基础配置缺少显式 OSIV 设置")
    return sorted(set(errors))


def self_test():
    """用隔离临时目录验证正例和每项门禁的反例，不改动项目文件。"""
    with tempfile.TemporaryDirectory(prefix="wms-architecture-") as tmp:
        root = Path(tmp)
        def write(path, content):
            file = root / path
            file.parent.mkdir(parents=True, exist_ok=True)
            file.write_text(content, encoding="utf-8")

        def pom(name, body=""):
            return '<project xmlns="http://maven.apache.org/POM/4.0.0"><artifactId>' + name + '</artifactId>' + body + '</project>'

        def dependency(group, artifact, scope=""):
            return "<dependencies><dependency><groupId>" + group + "</groupId><artifactId>" + artifact + "</artifactId>" + ("<scope>" + scope + "</scope>" if scope else "") + "</dependency></dependencies>"

        modules = ("wms-common", "wms-system", "wms-bootstrap")
        write("server/pom.xml", pom("everhaven-wms", "<modules>" + "".join("<module>" + m + "</module>" for m in modules) + "</modules>"))
        for m in modules:
            write("server/" + m + "/pom.xml", pom(m))
        write(WORK, "import org.springframework.jdbc.core.JdbcTemplate; import org.springframework.jdbc.core.ConnectionCallback; import java.sql.Connection; class Work { private final JdbcTemplate jdbc; Work() { this.jdbc = new JdbcTemplate(dataSource); } void probe() { jdbc.execute((ConnectionCallback<Integer>) Connection::getTransactionIsolation); } }")
        write(STORE, "class Store { void write() { messages.advanceRevision(); translations.save(row); } }")
        write(MESSAGE_REPO, "interface I18nMessageRepository extends Repository<Row, Long> {}")
        write(TRANSLATION_REPO, "interface I18nTranslationRepository extends Repository<Row, Long> {}")
        write(MESSAGE_ENTITY, "@Entity @Immutable class I18nMessageEntity {}")
        write(BASE_CONFIG, "spring:\n  jpa:\n    open-in-view: false\n")
        probe = SYSTEM + "entity/Probe.java"
        write(probe, '// @Setter\n@Entity class Probe { String text = "JdbcTemplate"; }')
        ignored = SYSTEM.replace("/src/main/", "/src/test/") + "ProbeTest.java"
        write(ignored, "class ProbeTest { JdbcTemplate jdbc; }")
        baseline = check(root)
        if baseline:
            raise AssertionError("合规样例被拒绝: " + repr(baseline))

        def rejects(rule, path, content):
            file = root / path
            original = file.read_text(encoding="utf-8") if file.exists() else None
            write(path, content)
            try:
                findings = check(root)
                if not any(r == rule and p == path for r, p, _ in findings):
                    raise AssertionError("违规样例未拦截: " + rule + " " + path)
            finally:
                if original is None:
                    file.unlink()
                else:
                    write(path, original)

        common = "server/wms-common/pom.xml"
        system = "server/wms-system/pom.xml"
        rejects("ARCH-01", system, pom("wms-system", dependency(GROUP, "wms-bootstrap")))
        rejects("ARCH-01", common, pom("wms-common", dependency(GROUP, "wms-system")))
        rejects("ARCH-02", common, pom("wms-common", dependency("org.springframework.boot", "spring-boot-starter-data-jpa")))
        rejects("ARCH-02", system, pom("wms-system", dependency("org.postgresql", "postgresql", "runtime")))
        rejects("ARCH-03", probe, "class Probe { JdbcClient jdbc; }")
        rejects("ARCH-03", WORK, (root / WORK).read_text(encoding="utf-8").replace("void probe()", "void forbidden() { jdbc.queryForObject(); } void probe()"))
        rejects("ARCH-04", probe, "@Entity @Setter class Probe {}")
        rejects("ARCH-04", probe, "@Entity class Probe { public void setVersion(long v) {} }")
        rejects("ARCH-05", probe, "import com.everhaven.wms.system.auth.dto.AuthMenuModels; @Entity class Probe {}")
        rejects("ARCH-06", probe, "class Probe { void bypass() { repo.advanceRevision(); } }")
        rejects("ARCH-06", probe, "class Probe { I18nTranslationRepository translations; }")
        rejects("ARCH-06", MESSAGE_REPO, "interface I18nMessageRepository extends JpaRepository<Row, Long> {}")
        rejects("ARCH-06", MESSAGE_ENTITY, "@Entity @Version class I18nMessageEntity {}")
        rejects("ARCH-06", BASE_CONFIG, "spring:\n  jpa:\n    open-in-view: true\n")
        if check(root):
            raise AssertionError("自测恢复后基线不通过")
    print("Architecture self-test: 14 negative cases and compliant fixtures passed")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--self-test", action="store_true", help="在临时目录验证门禁正反例")
    args = parser.parse_args()
    if args.self_test:
        self_test()
        return 0
    root = Path(__file__).resolve().parents[2]
    errors = check(root)
    for rule, path, reason in errors:
        print(f"{rule} {path}: {reason}")
    if errors:
        print(f"Architecture check failed: {len(errors)} violation(s)")
        return 1
    print("Architecture check passed: ARCH-01..ARCH-06")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
