"""Validates the GitHub Actions workflows: YAML syntax, structure and step wiring.

Checks that go beyond "it parses":
  * every job has runs-on and at least one step with a name or uses
  * run: steps are strings, not None (a classic YAML indentation bug)
  * the release workflow actually consumes all four signing secrets
  * the release workflow cleans up the keystore
  * tag trigger is present
"""
from __future__ import annotations

import pathlib
import sys

import yaml

ROOT = pathlib.Path(__file__).resolve().parents[1] / ".github" / "workflows"


def load(path: pathlib.Path):
    with path.open(encoding="utf-8") as handle:
        return yaml.safe_load(handle)


def check_common(path: pathlib.Path, data: dict, problems: list[str]) -> None:
    name = path.name
    if not data:
        problems.append(f"{name}: empty document")
        return
    if "on" not in data and True not in data:
        problems.append(f"{name}: no trigger ('on')")
    jobs = data.get("jobs")
    if not isinstance(jobs, dict) or not jobs:
        problems.append(f"{name}: no jobs")
        return
    for job_name, job in jobs.items():
        if not isinstance(job, dict):
            problems.append(f"{name}:{job_name}: job is not a mapping")
            continue
        if "runs-on" not in job:
            problems.append(f"{name}:{job_name}: missing runs-on")
        steps = job.get("steps")
        if not isinstance(steps, list) or not steps:
            problems.append(f"{name}:{job_name}: no steps")
            continue
        for index, step in enumerate(steps):
            label = f"{name}:{job_name}:step{index + 1}"
            if not isinstance(step, dict):
                problems.append(f"{label}: step is not a mapping")
                continue
            if "uses" not in step and "run" not in step:
                problems.append(f"{label}: neither uses nor run")
            if "run" in step:
                if not isinstance(step["run"], str) or not step["run"].strip():
                    problems.append(f"{label}: run is empty")
                if "name" not in step:
                    problems.append(f"{label}: run step without a name")


def main() -> int:
    problems: list[str] = []
    parsed: dict[str, dict] = {}

    for path in sorted(ROOT.glob("*.yml")):
        try:
            data = load(path)
        except yaml.YAMLError as error:
            problems.append(f"{path.name}: YAML error: {error}")
            continue
        parsed[path.name] = data
        check_common(path, data, problems)
        jobs = (data or {}).get("jobs") or {}
        print(f"{path.name}: OK · jobs={list(jobs)} · steps={sum(len(j.get('steps') or []) for j in jobs.values())}")

    release = parsed.get("release.yml")
    if release:
        text = str(release)
        for secret in (
            "SIGNING_KEYSTORE_BASE64",
            "SIGNING_STORE_PASSWORD",
            "SIGNING_KEY_ALIAS",
            "SIGNING_KEY_PASSWORD",
        ):
            if secret not in text:
                problems.append(f"release.yml: never uses secret {secret}")
        if "rm -f release.jks" not in text:
            problems.append("release.yml: does not delete the decoded keystore")
        triggers = release.get("on") or release.get(True)
        if not triggers or "push" not in triggers or "tags" not in (triggers.get("push") or {}):
            problems.append("release.yml: no tag trigger")
        print("release.yml: secrets + cleanup + tag trigger verified")

    pages = parsed.get("pages.yml")
    if pages:
        perms = pages.get("permissions") or {}
        for key in ("pages", "id-token"):
            if key not in perms:
                problems.append(f"pages.yml: missing permission {key}")
        print("pages.yml: pages/id-token permissions verified")

    print()
    if problems:
        print("PROBLEMS:")
        for problem in problems:
            print(" -", problem)
        return 1
    print("All workflows valid.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
