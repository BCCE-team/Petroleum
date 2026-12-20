"""Find installed JDKs independently of IntelliJ's project/Gradle JVM."""
import os
import re
import shutil
from pathlib import Path

OVERRIDES = {
    17: "PETROLEUM_LEGACY_JAVA_HOME",
    21: "PETROLEUM_MINECRAFT_21_JAVA_HOME",
    25: "PETROLEUM_MODERN_JAVA_HOME",
}


def java_major(home):
    try:
        version = re.search(r'^JAVA_VERSION="(?:1\.)?(\d+)', (home / "release").read_text(), re.M)
        if not version:
            return None
        suffix = ".exe" if os.name == "nt" else ""
        if all((home / "bin" / (bin_name + suffix)).is_file() for bin_name in ("java", "javac")):
            return int(version[1])
    except OSError:
        pass
    return None


def find_jdk(major, env=None):
    env = os.environ if env is None else env
    names = (OVERRIDES[major], f"JAVA_HOME_{major}_X64", f"JAVA_HOME_{major}", "JAVA_HOME")
    homes = []
    for name in names:
        if env.get(name):
            path = Path(env[name]).expanduser().resolve()
            if java_major(path) == major:
                return path
            if name == OVERRIDES[major]:
                raise ValueError(f"{name} is set but is not a JDK {major}: {path}")
    if java := shutil.which("java", path=env.get("PATH")):
        homes.append(Path(java).resolve().parent.parent)
    here = Path.home()
    roots = [
        Path(env.get("GRADLE_USER_HOME") or here / ".gradle") / "jdks",
        here / ".jdks", here / ".sdkman/candidates/java",
        Path("/usr/lib/jvm"), Path("/Library/Java/JavaVirtualMachines"),
    ]
    for key in ("ProgramFiles", "ProgramFiles(x86)"):
        if env.get(key):
            pf = Path(env[key])
            roots += [pf / name for name in ("Java", "Eclipse Adoptium", "Microsoft", "BellSoft", "Zulu", "Amazon Corretto")]
    for root in roots:
        if root.is_dir():
            for child in sorted(root.glob("*")):
                homes.extend((child, child / "Contents/Home"))
                # Gradle toolchain archives may have an extra version directory.
                if root.name == "jdks" and child.is_dir():
                    homes.extend(sorted(p for p in child.glob("*") if p.is_dir()))
    for home in homes:
        if java_major(home) == major:
            return home.resolve()
    raise ValueError(f"JDK {major} not found. Set {OVERRIDES[major]} or JAVA_HOME_{major}_X64.")


def build_environment(family, env=None):
    env = dict(os.environ if env is None else env)
    daemon = 17 if family == "old" else 25
    home = find_jdk(daemon, env)
    if family == "1.21.X":
        env[OVERRIDES[21]] = str(find_jdk(21, env))
    env["JAVA_HOME"] = str(home)
    env["PATH"] = str(home / "bin") + os.pathsep + env.get("PATH", "")
    return env
