"""校验 SYS-S1 B-01 唯一获批的三项 OpenAPI 操作移除。"""

import argparse
import json
from collections import Counter
from pathlib import Path

APPROVED_BASE = "0486ffc399ac19be1fa9f097016b23ff0399baad73cd91a20cf1efb513675837"
REMOVAL = "api-path-removed-without-deprecation"
APPROVED_ERRORS = Counter({
    (REMOVAL, "GET", "/auth/admin/menus"): 1,
    (REMOVAL, "POST", "/auth/admin/menus"): 1,
    (REMOVAL, "PUT", "/auth/admin/menus/{id}"): 1,
})


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("base")
    parser.add_argument("oasdiff_status", type=int)
    parser.add_argument("report", type=Path)
    args = parser.parse_args()

    if args.base != APPROVED_BASE or args.oasdiff_status != 1:
        parser.exit(1, "B-01 基线或 oasdiff 退出状态不符合裁定。\n")

    try:
        report = json.loads(args.report.read_text(encoding="utf-8"))
        if not isinstance(report, list):
            raise ValueError("oasdiff 报告必须为 JSON 数组")
        errors = Counter()
        for finding in report:
            if not isinstance(finding, dict) or type(finding.get("level")) is not int:
                raise ValueError("oasdiff 报告缺少有效等级")
            if finding["level"] not in (0, 1, 2, 3):
                raise ValueError("oasdiff 报告含未知等级")
            if finding["level"] == 3:
                errors[(finding["id"], finding["operation"], finding["path"])] += 1
    except (OSError, ValueError, KeyError, TypeError) as error:
        parser.exit(1, f"B-01 无法验证 oasdiff 原始报告：{error}\n")

    if errors != APPROVED_ERRORS:
        parser.exit(1, f"B-01 ERR 与批准的三项移除不一致：{dict(errors)}\n")
    print("B-01 仅核销已批准基线上的三个旧菜单管理操作移除。")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
