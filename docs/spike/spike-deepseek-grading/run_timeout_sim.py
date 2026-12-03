# -*- coding: utf-8 -*-
"""
SP-01 单独超时模拟（只发 1 次请求）

用途：
  按主审（王麒博 2026-12-01）与复审（钱斓轩 P1）的要求，单独复跑一次客户端超时模拟，
  把「命令、超时设置、实际错误、耗时」落盘为 evidence/timeout_simulation.json。

与 run_sp01.py 的区别（重要）：
  run_sp01.py 会重新发起 21 次正常调用，并覆盖 evidence/raw_runs.csv、raw_responses.jsonl、
  summary.txt —— 会让 2026-11-22 已归档的原始证据丢失。
  本脚本只调用 1 次、超时 0.001 秒，只写 evidence/timeout_simulation.json，不动其它任何文件。

用法（Windows）：
  1) 设置环境变量（新开窗口才需要重设）：
       $env:DEEPSEEK_API_KEY="你的密钥"
  2) 在本文件所在目录执行：
       py run_timeout_sim.py

说明：
  - 密钥只从环境变量读取，不写入任何产出文件。
  - 样本为合成数据，不含真实学生答案。
  - 该次请求因客户端 0.001 秒即断开，服务端可能仍在推理，费用极小但未单独导出账单；
    本结果只用于证明超时路径可被识别，不用于计算延迟指标，也不混入 21 次统计。
"""
import os
import sys
import json
import time
import urllib.request
import urllib.error
from datetime import datetime, timezone
from pathlib import Path

try:
    sys.stdout.reconfigure(encoding="utf-8")
except Exception:
    pass

BASE = Path(__file__).resolve().parent
EVIDENCE = BASE / "evidence"
EVIDENCE.mkdir(parents=True, exist_ok=True)

API_URL = os.environ.get("DEEPSEEK_API_URL", "https://api.deepseek.com/chat/completions")
MODEL = os.environ.get("DEEPSEEK_MODEL", "deepseek-chat")
API_KEY = os.environ.get("DEEPSEEK_API_KEY", "").strip()

PROMPT_VERSION = "SP01-2026-11-22"
TIMEOUT_SECONDS = 0.001

SYSTEM_PROMPT = """你是主观题阅卷助手。只输出一个 JSON 对象，不要输出任何解释、Markdown 或代码块标记。

JSON 结构必须严格如下：
{
  "rubricHits": [
    {"rubricId": "评分点ID", "hit": true 或 false, "score": 该评分点得分}
  ],
  "aiScore": 所有评分点得分之和,
  "aiReason": "简短理由"
}

规则：
1. rubricHits 必须覆盖题目给出的每一个评分点 ID，不多不少、不重复。
2. hit 只能是布尔值；命中(hit=true)时 score 等于该评分点满分，未命中(hit=false)时 score 为 0。
3. aiScore 必须等于所有 score 之和，且在 0 到题目满分之间。
4. aiReason 为字符串。
"""

# 与 run_sp01.py 的 S1 样本一致（10 分简答/2 评分点），合成数据
SAMPLE = {
    "id": "S1",
    "desc": "10分简答题/2个评分点",
    "totalScore": 10,
    "rubric": [
        {"rubricId": "R1", "score": 6, "desc": "写出事务的原子性含义"},
        {"rubricId": "R2", "score": 4, "desc": "举出一个原子性被破坏的例子"},
    ],
    "stem": "简述数据库事务的原子性，并举例说明。",
    "referenceAnswer": "原子性指事务内的操作要么全部成功、要么全部回滚，不允许只执行一部分；例如转账扣款成功但入账失败时，必须整体回滚。",
    "studentAnswer": "原子性就是一个事务里的操作不能只做一半，要么都成功要么都撤销。比如转账时 A 扣了钱 B 没收到，这就破坏了原子性，需要回滚。",
}


def build_user_message(sample):
    return json.dumps({
        "type": "SHORT_ANSWER" if sample["totalScore"] == 10 else "ESSAY",
        "stem": sample["stem"],
        "referenceAnswer": sample["referenceAnswer"],
        "totalScore": sample["totalScore"],
        "rubric": [
            {"rubricId": r["rubricId"], "score": r["score"], "description": r["desc"]}
            for r in sample["rubric"]
        ],
        "studentAnswer": sample["studentAnswer"],
    }, ensure_ascii=False)


def call_once(sample, timeout):
    payload = {
        "model": MODEL,
        "messages": [
            {"role": "system", "content": SYSTEM_PROMPT},
            {"role": "user", "content": build_user_message(sample)},
        ],
        "temperature": 0,
    }
    req = urllib.request.Request(
        API_URL,
        data=json.dumps(payload, ensure_ascii=False).encode("utf-8"),
        headers={
            "Authorization": "Bearer " + API_KEY,
            "Content-Type": "application/json",
        },
        method="POST",
    )
    started = datetime.now(timezone.utc).isoformat()
    t0 = time.perf_counter()
    out = {
        "startedAt": started,
        "elapsedSec": 0.0,
        "httpStatus": "",
        "error": "",
        "detail": "",
        "content": "",
    }
    try:
        with urllib.request.urlopen(req, timeout=timeout) as resp:
            raw = resp.read().decode("utf-8", errors="replace")
            out["elapsedSec"] = round(time.perf_counter() - t0, 3)
            out["httpStatus"] = getattr(resp, "status", 200)
            out["content"] = raw[:200]
            return out
    except urllib.error.HTTPError as e:
        out["elapsedSec"] = round(time.perf_counter() - t0, 3)
        out["httpStatus"] = e.code
        out["error"] = "HTTP_%d" % e.code
        try:
            out["detail"] = e.read().decode("utf-8", errors="replace")[:300]
        except Exception:
            pass
        return out
    except Exception as e:
        out["elapsedSec"] = round(time.perf_counter() - t0, 3)
        name = type(e).__name__
        if "Timeout" in name or "timed out" in str(e).lower():
            out["error"] = "TIMEOUT"
        else:
            out["error"] = "NETWORK_" + name
        out["detail"] = str(e)[:200]
        return out


def main():
    if not API_KEY:
        print("未检测到环境变量 DEEPSEEK_API_KEY，已停止，未发起任何请求。")
        print('设置方法（Windows PowerShell）：$env:DEEPSEEK_API_KEY="你的密钥"')
        return 2

    print("SP-01 单独超时模拟：只发 1 次请求，超时 %.3f 秒" % TIMEOUT_SECONDS)
    print("模型：%s ｜ 提示词版本：%s" % (MODEL, PROMPT_VERSION))
    print("注意：本脚本不会重新跑 21 次实测，也不会改动 raw_runs.csv / summary.txt")

    r = call_once(SAMPLE, TIMEOUT_SECONDS)
    print("结果：error=%s，httpStatus=%s，耗时 %.3f 秒" % (r["error"], r["httpStatus"] or "-", r["elapsedSec"]))

    record = {
        "purpose": "SP-01 单独超时模拟，不混入 21 次正常调用统计",
        "command": "py run_timeout_sim.py",
        "promptVersion": PROMPT_VERSION,
        "model": MODEL,
        "apiUrl": API_URL,
        "sampleId": SAMPLE["id"],
        "sampleDesc": SAMPLE["desc"],
        "timeoutSeconds": TIMEOUT_SECONDS,
        "timeoutImplementation": "urllib.request.urlopen(timeout=...) 的 socket 级客户端超时",
        "startedAt": r["startedAt"],
        "elapsedSec": r["elapsedSec"],
        "httpStatus": r["httpStatus"],
        "error": r["error"],
        "errorDetail": r["detail"],
        "isTimeout": r["error"] == "TIMEOUT",
        "note": "客户端在 0.001 秒即断开，服务端可能仍在推理；该次调用费用极小但未单独导出账单。本结果只证明超时路径可被识别为 TIMEOUT，不用于计算延迟指标，也不混入 21 次统计。",
        "generatedAt": datetime.now(timezone.utc).isoformat(),
    }

    path = EVIDENCE / "timeout_simulation.json"
    with open(path, "w", encoding="utf-8") as f:
        json.dump(record, f, ensure_ascii=False, indent=2)
        f.write("\n")

    print("已写入：%s" % path)
    if r["error"] != "TIMEOUT":
        print("警告：本次未识别为 TIMEOUT（实际 error=%s）。如实记录，不修改结论，请把本文件原样上传。" % r["error"])
    return 0


if __name__ == "__main__":
    sys.exit(main())
