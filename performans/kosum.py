"""Run one bounded JMeter scenario and reconcile its fresh API fixtures."""

import argparse
import csv
import hashlib
import json
import os
import re
import subprocess
import sys
import urllib.error
import urllib.request
from collections import Counter
from datetime import datetime, timezone
from decimal import Decimal
from pathlib import Path
from uuid import uuid4


PLAN = Path(__file__).resolve().with_name("bankaccount-yuk-testi.jmx")
ROOT = PLAN.parents[1]
LAB_HOST = "lab.mykucukkara.com"
LAB = "https://" + LAB_HOST
NUMBER = re.compile(r"[1-9]\d{9}")
COLUMNS = {"timeStamp", "elapsed", "label", "responseCode", "threadName", "success",
           "bytes", "sentBytes", "grpThreads", "allThreads", "Latency", "Connect", "responseMessage", "failureMessage"}


class RunError(Exception):
    pass


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        return None


class Api:
    def __init__(self, base):
        self.base = base
        self.client = urllib.request.build_opener(urllib.request.ProxyHandler({}), NoRedirect())
        self.calls = Counter()

    def get(self, route):
        return self.call("GET", route, 200)

    def call(self, method, route, expected, body=None):
        data = json.dumps(body).encode() if body is not None else None
        request = urllib.request.Request(
            self.base + route, data=data, method=method,
            headers={"Accept": "application/json", "Content-Type": "application/json",
                     "User-Agent": "BIL002-functional-setup/1.0"},
        )
        try:
            with self.client.open(request, timeout=15) as response:
                self.calls[f"HTTP_{response.status}"] += 1
                if response.status != expected or response.headers.get_content_type() != "application/json":
                    raise RunError("setup_or_reconciliation_contract_failed")
                return json.load(response, parse_float=Decimal)
        except urllib.error.HTTPError as error:
            raise RunError(f"api_http_{error.code}") from None
        except (OSError, ValueError, urllib.error.URLError):
            raise RunError("api_transport_or_json_error") from None

    def create(self, initial):
        account = self.call("POST", "/api/accounts", 201, {
            "ownerName": "BIL002-JMeter-" + uuid4().hex[:8],
            "accountType": "STANDARD", "initialBalance": initial,
        })
        number = account.get("accountNumber", "")
        if (not NUMBER.fullmatch(number) or account.get("status") != "ACTIVE"
                or account.get("balance") != initial or self.get(f"/api/accounts/{number}/transactions") != []):
            raise RunError("fixture_precondition_failed")
        return number


def address(local):
    private = os.environ.pop("BIL002_LAB_ACCESS", "").strip()
    if local:
        return "http://127.0.0.1:8081", "", ""
    token = private.removeprefix(LAB + "/s/").rstrip("/")
    if not re.fullmatch(r"[A-Za-z0-9._~-]{6,128}", token):
        raise RunError("protected_lab_access_missing_or_invalid")
    prefix = "/s/" + token
    return LAB + prefix, prefix, token


def profile(scenario, local):
    if local:
        return dict(threads=2, ramp=1, duration=10, iterations=2, pacingMs=400,
                    amount=10 if scenario == "deposit" else 5)
    if scenario == "deposit":
        return dict(threads=50, ramp=12, duration=60, iterations=28, pacingMs=2250, amount=10)
    return dict(threads=16, ramp=8, duration=40, iterations=20, pacingMs=2200, amount=5)


def read_samples(path, scenario, token):
    source = path.read_text(encoding="utf-8-sig")
    if token and token in source:
        raise RunError("sensitive_value_in_results")
    if re.search(r"https?://|/s/[A-Za-z0-9._~-]+|\b[1-9]\d{9}\b", source):
        # Standard epoch-millisecond timeStamp has 13 digits. Account identifiers have 10.
        raise RunError("unexpected_identifier_or_url_in_results")
    with path.open(encoding="utf-8-sig", newline="") as stream:
        reader = csv.DictReader(stream)
        if not reader.fieldnames or not COLUMNS.issubset(reader.fieldnames):
            raise RunError("jmeter_csv_columns_missing")
        if set(reader.fieldnames).intersection({"URL", "responseData", "samplerData", "requestHeaders", "responseHeaders"}):
            raise RunError("unsafe_jmeter_csv_columns")
        rows = list(reader)
    expected_labels = {"Yatirma"} if scenario == "deposit" else {"Transfer A-B", "Transfer B-A"}
    if not rows or not {row["label"] for row in rows}.issubset(expected_labels):
        raise RunError("unexpected_or_missing_jmeter_samples")
    if any(row["responseMessage"] not in {"Transport error", "HTTP " + row["responseCode"]}
           or row["failureMessage"] not in {"", "HTTP 200 or JSON response contract not met"} for row in rows):
        raise RunError("unexpected_response_diagnostics_in_results")
    return rows


def metrics(rows):
    elapsed = sorted(int(row["elapsed"]) for row in rows)
    count = len(rows)
    passed = sum(row["success"] == "true" for row in rows)
    first = min(int(row["timeStamp"]) for row in rows)
    last = max(int(row["timeStamp"]) + int(row["elapsed"]) for row in rows)
    seconds = max(last - first, 1) / 1000
    # JMeter uses the legacy percentile estimator, rank = p * (n + 1).
    rank = 0.9 * (count + 1)
    lower = min(max(int(rank), 1), count)
    upper = min(lower + 1, count)
    p90 = elapsed[lower - 1] + (rank - int(rank)) * (elapsed[upper - 1] - elapsed[lower - 1])
    http_codes = Counter(row["responseCode"] for row in rows if re.fullmatch(r"\d{3}", row["responseCode"]))
    transport = count - sum(http_codes.values())
    return {
        "samples": count, "passed": passed, "failed": count - passed,
        "http200": http_codes["200"], "httpErrors": sum(http_codes.values()) - http_codes["200"],
        "assertionFailuresOn200": sum(row["responseCode"] == "200" and row["success"] != "true" for row in rows),
        "transportErrors": transport, "httpCodes": dict(http_codes),
        "possiblyUnconfirmedSamples": transport + sum(v for k, v in http_codes.items() if k.startswith("5")),
        "meanMs": round(sum(elapsed) / count, 3), "p90Ms": round(p90, 3),
        "minMs": elapsed[0], "maxMs": elapsed[-1],
        "throughputPerSecond": round(count / seconds, 4), "errorPercent": round(100 * (count - passed) / count, 4),
        "sampleWindowSeconds": seconds, "peakSampledThreads": max(int(row["grpThreads"]) for row in rows),
    }


def inspect_history(api, account, amount, kind, other=None):
    detail = api.get(f"/api/accounts/{account}")
    history = api.get(f"/api/accounts/{account}/transactions")
    if detail.get("accountNumber") != account or detail.get("status") != "ACTIVE" or not isinstance(history, list):
        raise RunError("reconciliation_account_or_history_invalid")
    accepted, directions, snapshots = [], Counter(), Counter()
    for row in history:
        if (row.get("accountNumber") != account or row.get("type") != kind
                or row.get("status") != "SUCCESS" or row.get("amount") != amount):
            continue
        accepted.append(row)
        snapshots[row["balanceAfter"]] += 1
        if other:
            description = row.get("description", "")
            directions["out" if description == f"Giden transfer -> {other}" else
                       "in" if description == f"Gelen transfer <- {other}" else "unknown"] += 1
    status = Counter(row["status"] for row in history)
    return detail["balance"], {
        "rows": len(history), "matchingSuccess": len(accepted), "otherRows": len(history) - len(accepted),
        "uniqueRecordIds": len({row["id"] for row in history}), "statusCounts": dict(status),
        "balanceAfterDistinct": len(snapshots), "balanceAfterRepeated": sum(n - 1 for n in snapshots.values()),
        "latestBalanceAfter": history[0]["balanceAfter"] if history else None,
        "directions": dict(directions),
    }


def reconcile(api, scenario, accounts, initial, amount, rows, stats):
    if scenario == "deposit":
        final, history = inspect_history(api, accounts[0], amount, "DEPOSIT")
        expected = initial + stats["http200"] * amount
        from_history = initial + history["matchingSuccess"] * amount
        return {"initial": initial, "final": final, "expectedFromHttp200": expected,
                "expectedFromHistory": from_history, "differenceFromHttp200": final - expected,
                "differenceFromHistory": final - from_history,
                "matchingRecordsMinusHttp200": history["matchingSuccess"] - stats["http200"], "history": history}
    amounts = Counter(row["label"] for row in rows if row["responseCode"] == "200")
    a_to_b, b_to_a = amounts["Transfer A-B"], amounts["Transfer B-A"]
    expected_a = initial + (b_to_a - a_to_b) * amount
    expected_b = initial + (a_to_b - b_to_a) * amount
    a_final, a_history = inspect_history(api, accounts[0], amount, "TRANSFER", accounts[1])
    b_final, b_history = inspect_history(api, accounts[1], amount, "TRANSFER", accounts[0])
    a_dirs, b_dirs = a_history["directions"], b_history["directions"]
    return {
        "initialTotal": initial * 2, "finalTotal": a_final + b_final,
        "totalDifference": a_final + b_final - initial * 2,
        "http200ByDirection": {"A-to-B": a_to_b, "B-to-A": b_to_a},
        "a": {"initial": initial, "final": a_final, "expectedFromHttp200": expected_a,
              "differenceFromHttp200": a_final - expected_a, "history": a_history},
        "b": {"initial": initial, "final": b_final, "expectedFromHttp200": expected_b,
              "differenceFromHttp200": b_final - expected_b, "history": b_history},
        "pairedDirections": a_dirs.get("out", 0) == b_dirs.get("in", 0)
        and b_dirs.get("out", 0) == a_dirs.get("in", 0),
    }


def run_java(java, jmeter, arguments, env, timeout, local_log):
    options = ["-Dfile.encoding=UTF-8", "-Duser.timezone=Europe/Istanbul"]
    if not local_log:
        options += ["-Dlog4j2.configurationFile=" + env["BIL002_LOG_CONFIGURATION"]]
    try:
        process = subprocess.run([str(java), *options, "-jar", str(jmeter), *arguments],
                                 env=env, capture_output=True, timeout=timeout, check=False)
    except (OSError, subprocess.TimeoutExpired):
        raise RunError("jmeter_process_failed_or_timed_out") from None
    if local_log:
        local_log.write_bytes(process.stdout + process.stderr)
    if process.returncode != 0:
        raise RunError("jmeter_nonzero_exit")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("scenario", choices=("deposit", "transfer"))
    parser.add_argument("--jmeter-home", type=Path, required=True)
    parser.add_argument("--local", action="store_true")
    args = parser.parse_args()
    base, prefix, token = address(args.local)
    jmeter = (args.jmeter_home / "bin" / "ApacheJMeter.jar").resolve()
    java = Path(os.environ.get("JAVA_HOME", "")) / "bin" / "java.exe"
    if not jmeter.is_file() or not java.is_file():
        raise RunError("java_or_jmeter_unavailable")
    settings = profile(args.scenario, args.local)
    run_dir = ROOT / "target" / "asama-9" / (
        f"{'yerel' if args.local else 'canli'}-{args.scenario}-"
        + datetime.now(timezone.utc).strftime("%Y%m%d-%H%M%S") + "-" + uuid4().hex[:4]
    )
    run_dir.mkdir(parents=True)
    log_config = run_dir / "no-logging.xml"
    log_config.write_text('<Configuration status="OFF"><Appenders/>'
                          '<Loggers><Root level="OFF"/></Loggers></Configuration>\n', encoding="utf-8")
    stop_file = run_dir / "guard.txt"
    env = {name: value for name, value in os.environ.items()
           if name not in {"BIL002_LAB_ACCESS", "JAVA_TOOL_OPTIONS", "_JAVA_OPTIONS", "JDK_JAVA_OPTIONS",
                           "BIL002_JMETER_PATH_PREFIX", "BIL002_JMETER_STOP_FILE"}}
    env.update(BIL002_JMETER_PATH_PREFIX=prefix, BIL002_JMETER_STOP_FILE=str(stop_file),
               BIL002_LOG_CONFIGURATION=str(log_config))
    print("Run directory:", run_dir.name, flush=True)
    api = Api(base)
    if not isinstance(api.get("/api/accounts"), list):
        raise RunError("api_list_conformance_failed")
    initial = 1000 if args.scenario == "deposit" else 10000
    accounts = [api.create(initial) for _ in range(1 if args.scenario == "deposit" else 2)]
    if len(set(accounts)) != len(accounts):
        raise RunError("ambiguous_account_fixtures")
    if args.scenario == "transfer" and initial < settings["threads"] * settings["iterations"] * settings["amount"]:
        raise RunError("transfer_fixture_balance_too_low")
    setup_calls = sum(api.calls.values())
    csv_path = run_dir / "samples.csv"
    properties = {**settings, "scenario": args.scenario, "accountA": accounts[0],
                  "apiHost": "127.0.0.1" if args.local else LAB_HOST,
                  "apiPort": 8081 if args.local else 443, "apiScheme": "http" if args.local else "https",
                  "httpclient4.retrycount": 0, "jmeter.save.saveservice.output_format": "csv"}
    if len(accounts) == 2:
        properties["accountB"] = accounts[1]
    save_fields = {"url": False, "response_data": False, "response_data.on_error": False,
                   "samplerData": False, "requestHeaders": False, "responseHeaders": False,
                   "response_message": True, "assertion_results_failure_message": True,
                   "thread_counts": True, "connect_time": True, "sent_bytes": True, "print_field_names": True,
                   "timestamp_format": "ms"}
    properties.update({"jmeter.save.saveservice." + name: str(value).lower() for name, value in save_fields.items()})
    started = datetime.now(timezone.utc).isoformat()
    run_java(java, jmeter,
             ["-n", "-t", str(PLAN), "-l", str(csv_path), "-j", str(run_dir / "jmeter.log"),
              *(f"-J{key}={value}" for key, value in properties.items())],
             env, settings["duration"] + 45, run_dir / "process.log" if args.local else None)
    finished = datetime.now(timezone.utc).isoformat()
    guard = stop_file.read_text(encoding="utf-8").strip() if stop_file.exists() else None
    if guard == "invalid_settings":
        raise RunError("jmeter_rejected_settings")
    rows = read_samples(csv_path, args.scenario, token)
    stats = metrics(rows)
    if stats["samples"] > settings["threads"] * settings["iterations"]:
        raise RunError("request_cap_exceeded")
    balance = reconcile(api, args.scenario, accounts, initial, settings["amount"], rows, stats)
    dashboard_env = {name: value for name, value in env.items() if name != "BIL002_JMETER_PATH_PREFIX"}
    dashboard = run_dir / "dashboard"
    run_java(java, jmeter,
             ["-g", str(csv_path), "-o", str(run_dir / "dashboard"), "-j", str(run_dir / "dashboard.log")],
             dashboard_env, 90, run_dir / "dashboard-process.log" if args.local else None)
    if not (dashboard / "index.html").is_file() or not (dashboard / "statistics.json").is_file():
        raise RunError("jmeter_dashboard_missing")
    analysis = {
        "environment": "local" if args.local else "live", "scenario": args.scenario,
        "startedAt": started, "finishedAt": finished, "configuration": settings,
        "planSha256Lf": hashlib.sha256(PLAN.read_text(encoding="utf-8").encode()).hexdigest(),
        "csvSha256": hashlib.sha256(csv_path.read_bytes()).hexdigest(),
        "setupHttpResponses": setup_calls, "verificationHttpResponses": sum(api.calls.values()) - setup_calls,
        "stopReason": guard, "metrics": stats, "reconciliation": balance,
    }
    output = json.dumps(analysis, ensure_ascii=False, indent=2, default=float) + "\n"
    if token and token in output:
        raise RunError("sensitive_value_in_analysis")
    (run_dir / "validation.json").write_text(output, encoding="utf-8")
    print(output, end="")
    return 2 if guard else 0


if __name__ == "__main__":
    try:
        sys.exit(main())
    except RunError as error:
        print(str(error), file=sys.stderr)
        sys.exit(2)
