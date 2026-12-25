import subprocess, sys, tempfile, pathlib

NAME = "example.kdbx"


def unlock(d):
    d.tap("password_text_view")
    d.type("example-password")
    d.key("KEYCODE_BACK")
    d.tap("activity_password_open_button")
    d.find("^Example entry$", wait=60)


def main(d):
    # a file made by another KeePass program, to prove that existing files open
    subprocess.run([sys.executable, "-m", "pip", "install", "-q", "pykeepass==4.1.1.post1"], check=True)
    code = ("import sys; from pykeepass import create_database; "
            "k = create_database(sys.argv[1], password='example-password'); "
            "k.add_entry(k.root_group, 'Example entry', 'someone', 'not-a-secret'); k.save()")
    with tempfile.TemporaryDirectory() as t:
        f = pathlib.Path(t) / NAME
        subprocess.run([sys.executable, "-c", code, str(f)], check=True)
        d.push(f, NAME)
    d.tap("open_database_button")
    d.pick(NAME)
    unlock(d)
    d.shot("vault-open")
    if "android.permission.INTERNET" in d.sh(f"dumpsys package {d.package}"):
        raise AssertionError("Next Vault has internet access")


def kept(d):
    d.tap("^" + NAME)
    unlock(d)


def arabic(d):
    d.find("فتح خزنة موجودة")
