"""Print the UDID of an available iPhone simulator on the newest installed iOS runtime.

A plain numbered iPhone comes first, because other models can have two displays or a short screen.
"""

import json
import re
import subprocess
import sys


def runtime_version(key):
    match = re.search(r"iOS-(\d+)(?:-(\d+))?", key)
    if match is None:
        return None
    return (int(match.group(1)), int(match.group(2) or 0))


def model_rank(name):
    match = re.fullmatch(r"iPhone (\d+)", name)
    return int(match.group(1)) if match else 0


def main():
    raw = subprocess.check_output(["xcrun", "simctl", "list", "devices", "available", "-j"])
    devices = json.loads(raw)["devices"]
    candidates = []
    for runtime, items in devices.items():
        version = runtime_version(runtime)
        if version is None or version < (16, 0):
            continue
        for item in items:
            name = item.get("name", "")
            if item.get("isAvailable") and name.startswith("iPhone"):
                candidates.append((version, model_rank(name), name, item["udid"]))
    if not candidates:
        sys.exit("No available iPhone simulator on iOS 16 or newer")
    version, _, name, udid = max(candidates)
    sys.stderr.write(f"Selected {name} on iOS {version[0]}.{version[1]}\n")
    print(udid)


if __name__ == "__main__":
    main()
