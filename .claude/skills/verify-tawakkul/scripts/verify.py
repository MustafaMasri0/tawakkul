#!/usr/bin/env python3
import argparse
import base64
import datetime
import hashlib
import json
import os
import pathlib
import shutil
import signal
import socket
import sqlite3
import subprocess
import sys
import tempfile
import time

ROOT = pathlib.Path(__file__).resolve().parents[4]
SCRIPTS = pathlib.Path(__file__).resolve().parent
CAPTURES = ROOT / "captures"
SCRATCH = CAPTURES / ".verify"
STATE = SCRATCH / "state.json"
APK = ROOT / "app/build/outputs/apk/debug/app-debug.apk"
PACKAGE = "com.tawakkul.tawakkul"
ACTIVITY = f"{PACKAGE}/com.tawakkul.MainActivity"
AVD = "tawakkul-verify"
IMAGE = "system-images/android-34/google_apis/x86_64"
WINDOWS = os.name == "nt"
READER_TITLES = ("Open contents", "افتح الفهرس")
LAUNCH_LOCK_PORT = 47560
DEVICES = {
    "phone": {"width": 1080, "height": 2400, "density": 420, "orientation": "portrait"},
    "tablet": {"width": 2560, "height": 1600, "density": 320, "orientation": "landscape"},
}


class Failed(Exception):
    pass


class Rejected(Failed):
    pass


def run(command, **options):
    return subprocess.run(command, stdin=subprocess.DEVNULL, **options)


def sdk():
    for name in ("ANDROID_HOME", "ANDROID_SDK_ROOT"):
        if os.environ.get(name):
            return pathlib.Path(os.environ[name])
    properties = ROOT / "local.properties"
    if properties.exists():
        for line in properties.read_text().splitlines():
            if line.startswith("sdk.dir="):
                return pathlib.Path(line[8:].replace("\\:", ":").replace("\\\\", "/"))
    raise Failed("no Android SDK: set ANDROID_HOME or sdk.dir in local.properties")


def tool(path):
    return str(sdk() / (path + (".exe" if WINDOWS else "")))


def java(name):
    home = os.environ.get("JAVA_HOME")
    found = shutil.which(name, path=os.path.join(home, "bin")) if home else shutil.which(name)
    if not found:
        raise Failed(f"no {name} in " + (f"JAVA_HOME ({home})" if home else "PATH: install JDK 21"))
    return found


def state():
    if not STATE.exists():
        raise Failed("nothing is launched from this checkout: run launch first")
    return json.loads(STATE.read_text())


def adb(*arguments, check=True, timeout=60):
    command = [tool("platform-tools/adb"), "-s", f"emulator-{state()['port']}", *arguments]
    result = run(command, capture_output=True, timeout=timeout)
    if check and result.returncode:
        raise Failed((result.stderr or result.stdout).decode("utf8", "replace").strip())
    return result.stdout


def shell(command, **options):
    return adb("shell", command, **options).decode("utf8", "replace").strip()


def driver(*arguments, timeout=60):
    command = "CLASSPATH=/data/local/tmp/verify-driver.jar app_process / Driver " + " ".join(map(str, arguments))
    reply = shell(command, timeout=timeout)
    line = next((line for line in reply.splitlines() if line.startswith("DRIVER ")), None)
    if line is None:
        raise Failed("the driver did not answer: " + reply[-600:])
    answer = json.loads(line[7:])
    if "error" in answer:
        raise Failed(answer["error"])
    return answer["ok"]


def driver_wait(command, label, seconds):
    return driver(command, encoded(label), seconds * 1000, timeout=seconds + 60)


def encoded(text):
    return base64.b64encode(text.encode()).decode()


def sources():
    digest = hashlib.sha256()
    for command in (["rev-parse", "HEAD"], ["diff", "HEAD"], ["ls-files", "-z", "--others", "--exclude-standard"]):
        paths = [] if command[0] == "rev-parse" else ["--", ".", ":!.claude", ":!.scratch", ":!docs", ":!*.md"]
        output = run(["git", *command, *paths], cwd=ROOT, capture_output=True, check=True).stdout
        digest.update(output)
        if command[0] == "ls-files":
            for name in filter(None, output.decode().split("\0")):
                digest.update((ROOT / name).read_bytes())
    return digest.hexdigest()


def sha256(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def is_free(port):
    try:
        for number in (port, port + 1):
            with socket.socket() as probe:
                probe.bind(("127.0.0.1", number))
        return True
    except OSError:
        return False


def free_port():
    for port in range(5560, 5586, 2):
        if is_free(port):
            return port
    raise Failed("no free emulator port between 5560 and 5585")


def accepts_connections(port):
    with socket.create_connection(("127.0.0.1", port), timeout=1):
        return True


def launch_lock():
    lock = socket.socket()
    try:
        until(lambda: lock.bind(("127.0.0.1", LAUNCH_LOCK_PORT)) is None, 90, "another checkout is launching")
    except Failed:
        lock.close()
        raise
    return lock


def write_avd(device):
    home = SCRATCH / "avd"
    folder = home / f"{AVD}.avd"
    folder.mkdir(parents=True)
    spec = DEVICES[device]
    values = {
        "AvdId": AVD,
        "abi.type": "x86_64",
        "disk.dataPartition.size": "4G",
        "hw.cpu.arch": "x86_64",
        "hw.cpu.ncore": 4,
        "hw.gpu.enabled": "yes",
        "hw.initialOrientation": spec["orientation"],
        "hw.keyboard": "yes",
        "hw.lcd.density": spec["density"],
        "hw.lcd.height": spec["height"],
        "hw.lcd.width": spec["width"],
        "hw.ramSize": 2048 if WINDOWS else 3072,
        "image.sysdir.1": IMAGE + "/",
        "tag.id": "google_apis",
    }
    (folder / "config.ini").write_text("".join(f"{key}={value}\n" for key, value in values.items()))
    (home / f"{AVD}.ini").write_text(f"avd.ini.encoding=UTF-8\npath={folder}\ntarget=android-34\n", encoding="utf8")
    return home


def start_build(log):
    wrapper = [java("java"), "-jar", ROOT / "gradle/wrapper/gradle-wrapper.jar"]
    command = [*wrapper, ":app:assembleDebug", "--console=plain"]
    return subprocess.Popen(command, cwd=ROOT, stdin=subprocess.DEVNULL, stdout=log, stderr=log)


def start_emulator(home, port, log):
    environment = dict(os.environ, ANDROID_AVD_HOME=str(home), ANDROID_HOME=str(sdk()), ANDROID_SDK_ROOT=str(sdk()))
    detached = (
        {
            "creationflags": subprocess.CREATE_NEW_PROCESS_GROUP
            | subprocess.CREATE_NO_WINDOW
            | subprocess.BELOW_NORMAL_PRIORITY_CLASS
        }
        if WINDOWS
        else {"start_new_session": True}
    )
    command = [tool("emulator/emulator"), "-avd", AVD, "-port", str(port), "-no-window", "-no-audio"]
    command += ["-no-boot-anim", "-no-snapshot", "-no-metrics", "-gpu", "host" if WINDOWS else "swiftshader_indirect"]
    return subprocess.Popen(
        command, env=environment, stdin=subprocess.DEVNULL, stdout=log, stderr=log, close_fds=True, **detached
    )


def newest(folder, pattern, version):
    found = sorted((sdk() / folder).glob(pattern), key=version)
    if not found:
        raise Failed(f"nothing in {sdk() / folder}: install it with the Android SDK tools")
    return found[-1]


def build_driver():
    folder = SCRATCH / "driver"
    folder.mkdir(exist_ok=True)
    platform = sdk() / "platforms/android-36/android.jar"
    if not platform.exists():
        platform = newest("platforms", "android-*/android.jar", lambda jar: jar.parts[-2])
    d8 = newest("build-tools", "*/lib/d8.jar", lambda jar: jar.parts[-3])
    jar = folder / "verify-driver.jar"
    compile_java = [java("javac"), "-nowarn", "-XDsuppressNotes", "--release", "11", "-encoding", "UTF-8", "-cp", platform, "-d", folder]
    run([*compile_java, SCRIPTS / "Driver.java"], check=True)
    classes = sorted(folder.glob("*.class"))
    dex = [java("java"), "-cp", d8, "com.android.tools.r8.D8", "--min-api", "34", "--lib", platform, "--output", jar]
    run([*dex, *classes], check=True)
    return jar


def until(ready, seconds, what, alive=None):
    end = time.monotonic() + seconds
    reason = ""
    while time.monotonic() < end:
        if alive and alive.poll() is not None:
            raise Failed(f"{what}: the emulator exited, see {SCRATCH / 'emulator.log'}")
        try:
            if ready():
                return
        except Rejected:
            raise
        except (Failed, OSError, subprocess.TimeoutExpired) as error:
            reason = f" ({error})"
        time.sleep(1)
    raise Failed(f"timed out after {seconds}s: {what}{reason}")


def open_app():
    shell(f"am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n {ACTIVITY}")


def wait_for_reader(seconds):
    titles = []

    def shown():
        titles[:] = [
            node["description"]
            for node in driver("see")
            if node["visible"] and node["description"].endswith(READER_TITLES)
        ]
        return bool(titles)

    until(shown, seconds, "the reader did not open")
    return titles[0]


def install():
    try:
        return b"Success" in adb("install", "-r", str(APK), timeout=180)
    except Failed as error:
        if "INSTALL_FAILED" in str(error) or "INSTALL_PARSE_FAILED" in str(error):
            raise Rejected(f"install: {error}") from error
        raise


def launch(options):
    if STATE.exists():
        raise Failed("this checkout already has an instance: drive it, or run stop first")
    if not (sdk() / IMAGE).exists():
        raise Failed(f"missing {IMAGE}: install it with the Android SDK tools")
    java("java"), java("javac")
    if SCRATCH.exists():
        shutil.rmtree(SCRATCH)
    SCRATCH.mkdir(parents=True)
    started = datetime.datetime.now()
    evidence = CAPTURES / "verify" / started.strftime("%Y%m%d-%H%M%S")
    evidence.mkdir(parents=True)
    before = sources()
    with open(SCRATCH / "gradle.log", "wb") as gradle_log, open(SCRATCH / "emulator.log", "wb") as emulator_log:
        with launch_lock():
            port = free_port()
            emulator = start_emulator(write_avd(options.device), port, emulator_log)
            STATE.write_text(
                json.dumps({"port": port, "pid": emulator.pid, "device": options.device, "evidence": str(evidence)})
            )
            until(lambda: accepts_connections(port), 60, "emulator port", emulator)
        build = start_build(gradle_log)
        try:
            jar = build_driver()
            if build.wait():
                raise Failed(f"the build failed, see {SCRATCH / 'gradle.log'}")
        finally:
            build.kill()
    until(lambda: shell("getprop sys.boot_completed") == "1", 240, "boot", emulator)
    until(lambda: "package:" in shell("pm path android"), 60, "package manager", emulator)
    adb("push", str(jar), "/data/local/tmp/verify-driver.jar")
    until(install, 200, "install", emulator)
    shell("settings put secure immersive_mode_confirmations confirmed")
    details = dict(state(), sources=before, apk=sha256(APK))
    STATE.write_text(json.dumps(details))
    open_app()
    wait_for_reader(60)
    doctor(options)
    print(f"evidence: {evidence}")


def doctor(_options):
    details = state()
    installed = shell("sha256sum $(pm path " + PACKAGE + " | cut -d: -f2)").split()
    checks = {
        "emulator on our port is ours": is_ours(),
        "booted": shell("getprop sys.boot_completed") == "1",
        "installed app is the APK launch built": bool(installed) and installed[0] == details.get("apk"),
        "sources unchanged since launch": sources() == details.get("sources"),
        "app process is running": bool(shell(f"pidof {PACKAGE}", check=False)),
        "app window has focus": PACKAGE in shell("dumpsys window | grep mCurrentFocus"),
        "no crash logged": PACKAGE not in shell("logcat -d -b crash"),
    }
    for name, passed in checks.items():
        print(("ok    " if passed else "FAIL  ") + name)
    if not all(checks.values()):
        raise Failed("not worth driving: fix the FAIL lines, or stop and launch again")


def rows(nodes):
    lines = []
    for node in nodes:
        if not node["visible"]:
            continue
        flags = [name for name in ("clickable", "selected", "focused") if node[name]]
        flags += [] if node["enabled"] else ["disabled"]
        parts = [node["text"], node["description"], node["state"]]
        label = " | ".join(part for part in parts if part)
        lines.append(f"{node['window'] or '-'}: {label}  [{node['bounds']}] {' '.join(flags)}".rstrip())
    return "\n".join(lines)


def query(database, sql):
    with tempfile.TemporaryDirectory() as folder:
        for suffix in ("", "-wal"):
            content = adb("exec-out", f"run-as {PACKAGE} cat databases/{database}{suffix} 2>/dev/null", check=False)
            if content:
                (pathlib.Path(folder) / (database + suffix)).write_bytes(content)
        copy = pathlib.Path(folder) / database
        if not copy.exists():
            raise Failed(f"the app has no {database} yet")
        connection = sqlite3.connect(copy)
        connection.row_factory = sqlite3.Row
        try:
            return [dict(row) for row in connection.execute(sql)]
        except sqlite3.Error as error:
            raise Failed(f"{database}: {error}") from error
        finally:
            connection.close()


def proof(options):
    folder = pathlib.Path(state()["evidence"])
    picture = folder / f"{options.name}.png"
    (folder / f"{options.name}.txt").write_text(rows(driver("see")) + "\n", encoding="utf8")
    picture.write_bytes(adb("exec-out", "screencap", "-p"))
    return f"{picture} and .txt"


def type_text(options):
    if options.text.isascii():
        shell("input text '" + options.text.replace("'", "'\\''").replace(" ", "%s") + "'")
    else:
        driver("text", encoded(options.text))
    return "typed"


def our_emulator():
    details = state()
    pid = details["pid"]
    if WINDOWS:
        script = f"(Get-CimInstance Win32_Process -Filter 'ProcessId={pid}').CommandLine"
        command = ["powershell", "-NoProfile", "-Command", script]
    else:
        command = ["ps", "-ww", "-o", "args=", "-p", str(pid)]
    line = run(command, capture_output=True, text=True).stdout.replace('"', "")
    return pid if f"-avd {AVD} -port {details['port']}" in line else None


def is_ours():
    owned = (SCRATCH / "avd" / f"{AVD}.avd").resolve()
    lines = adb("emu", "avd", "path", timeout=15).decode().splitlines()
    return bool(lines) and pathlib.Path(lines[0].strip()).resolve() == owned


def stop(_options):
    details = state()
    pid = our_emulator()
    if pid and WINDOWS:
        run(["taskkill", "/PID", str(pid), "/T", "/F"], capture_output=True)
    elif pid:
        os.killpg(pid, signal.SIGKILL)
    until(lambda: not our_emulator(), 30, f"emulator pid {pid} is still running")
    if pid:
        until(lambda: is_free(details["port"]), 30, f"port {details['port']} is still in use")
    until(remove_scratch, 30, f"files in {SCRATCH} are still in use")
    print(f"stopped; evidence kept in {details['evidence']}")


def remove_scratch():
    if (SCRATCH / "avd").exists():
        shutil.rmtree(SCRATCH / "avd")
    shutil.rmtree(SCRATCH)
    return True


def restart(_options):
    shell(f"am force-stop {PACKAGE}")
    open_app()
    return wait_for_reader(30)


ACTIONS = {
    "see": lambda options: rows(driver("see")),
    "tap": lambda options: driver("press", encoded(options.label), options.nth, 50),
    "hold": lambda options: driver("press", encoded(options.label), options.nth, 900),
    "at": lambda options: driver("at", options.x, options.y, options.millis),
    "swipe": lambda options: driver("swipe", options.x1, options.y1, options.x2, options.y2),
    "pinch": lambda options: driver("pinch", options.x, options.y, options.start, options.end),
    "type": type_text,
    "key": lambda options: shell("input keyevent " + options.code) or "pressed",
    "wait": lambda options: driver_wait("wait", options.label, options.seconds),
    "gone": lambda options: driver_wait("gone", options.label, options.seconds),
    "db": lambda options: query(options.database, options.sql),
    "restart": restart,
    "adb": lambda options: adb(*options.arguments).decode("utf8", "replace").strip(),
    "proof": proof,
}


def act(options):
    given = {key: value for key, value in vars(options).items() if key not in ("command", "run")}
    entry = [f"$ {options.command} {json.dumps(given, ensure_ascii=False)}"]
    try:
        result = ACTIONS[options.command](options)
        if isinstance(result, dict):
            result = rows([result])
        entry.append(result if isinstance(result, str) else json.dumps(result, ensure_ascii=False))
        print(entry[-1])
    except Failed as error:
        entry.append(f"FAILED {error}")
        raise
    finally:
        with open(pathlib.Path(state()["evidence"]) / "transcript.txt", "a", encoding="utf8") as transcript:
            transcript.write("\n".join(entry) + "\n")


def parser():
    top = argparse.ArgumentParser()
    commands = top.add_subparsers(dest="command", required=True)
    launching = commands.add_parser("launch")
    launching.add_argument("--device", choices=DEVICES, default="phone")
    launching.set_defaults(run=launch)
    commands.add_parser("doctor").set_defaults(run=doctor)
    commands.add_parser("stop").set_defaults(run=stop)
    added = {name: commands.add_parser(name) for name in ACTIONS}
    for name in ("tap", "hold"):
        added[name].add_argument("label")
        added[name].add_argument("--nth", type=int, default=0)
    for name in ("wait", "gone"):
        added[name].add_argument("label")
        added[name].add_argument("--seconds", type=int, default=15)
    for name in ("x", "y"):
        added["at"].add_argument(name, type=int)
        added["pinch"].add_argument(name, type=int)
    added["at"].add_argument("--millis", type=int, default=50)
    for name in ("x1", "y1", "x2", "y2"):
        added["swipe"].add_argument(name, type=int)
    for name in ("start", "end"):
        added["pinch"].add_argument(name, type=int)
    added["type"].add_argument("text")
    added["key"].add_argument("code")
    added["db"].add_argument("database", choices=("user.db", "device.db"))
    added["db"].add_argument("sql")
    added["adb"].add_argument("arguments", nargs=argparse.REMAINDER)
    added["proof"].add_argument("name")
    for command in added.values():
        command.set_defaults(run=act)
    return top


def main():
    sys.stdout.reconfigure(encoding="utf8")
    sys.stderr.reconfigure(encoding="utf8")
    options = parser().parse_args()
    try:
        options.run(options)
    except (Failed, OSError, subprocess.SubprocessError) as error:
        print(f"FAILED {error}", file=sys.stderr)
        if options.command == "launch" and "already has" not in str(error) and STATE.exists():
            print("run stop before launching again", file=sys.stderr)
        raise SystemExit(1) from error


if __name__ == "__main__":
    main()
