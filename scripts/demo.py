"""Start only the isolated local demonstration. Requires Python 3.9+ and Compose v2."""
import argparse
import base64
import os
from pathlib import Path
import secrets
import subprocess
import sys

from demo_data import ACCOUNTS, URL, seed, verify

ROOT = Path(__file__).resolve().parents[1]
ENV = ROOT / ".env.demo"
READY = ROOT / ".env.demo.ready"
PROJECT = "portal-colab-demo"


def credentials():
    if not ENV.exists():
        if READY.exists():
            sys.exit("Credenciais ausentes. Restaure .env.demo antes de continuar.")
        values = {
            "POSTGRES_PASSWORD": secrets.token_hex(24),
            "PORTAL_JWT_SECRET": base64.b64encode(secrets.token_bytes(32)).decode(),
            "PORTAL_ADMIN_EMAIL": ACCOUNTS["ADMIN"],
            "PORTAL_ADMIN_PASSWORD": secrets.token_hex(20),
            **{"DEMO_" + role: email.split("@")[0] + "-portal"
               for role, email in ACCOUNTS.items()}
        }
        with os.fdopen(os.open(ENV, os.O_WRONLY | os.O_CREAT | os.O_EXCL, 0o600), "w") as output:
            for key, value in values.items():
                output.write(f"{key}={value}\n")
    values = dict(line.split("=", 1) for line in ENV.read_text().splitlines() if line)
    keys = {"POSTGRES_PASSWORD", "PORTAL_JWT_SECRET", "PORTAL_ADMIN_EMAIL",
            "PORTAL_ADMIN_PASSWORD", *("DEMO_" + role for role in ACCOUNTS)}
    if set(values) != keys or not all(values.values()):
        sys.exit("Configuração incompleta ou inválida. Confira .env.demo.")
    return values


def compose(config, *args):
    env = {**os.environ, **config}
    if READY.exists():
        env.update(PORTAL_ADMIN_EMAIL="", PORTAL_ADMIN_PASSWORD="")
    subprocess.run(["docker", "compose", "--project-name", PROJECT, "--env-file", str(ENV),
                    "-f", "compose.yaml", "-f", "compose.apps.yaml", *args],
                   cwd=ROOT, env=env, check=True)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("action", nargs="?", default="up",
                        choices=["up", "down", "reset", "check", "accounts"])
    parser.add_argument("--confirm", action="store_true")
    parser.add_argument("--no-build", action="store_true")
    args = parser.parse_args()
    if args.action != "up" and not ENV.exists():
        sys.exit("Não há configuração local da demonstração.")
    config = credentials()
    if args.action == "reset":
        if not args.confirm:
            sys.exit("O reset apaga apenas o projeto portal-colab-demo. Para confirmar, acrescente --confirm.")
        compose(config, "down", "-v")
        READY.unlink(missing_ok=True)
        ENV.unlink()
        return
    if args.action == "down":
        compose(config, "down")
        return
    if args.action == "check":
        verify(config)
        return
    if args.action == "up":
        compose(config, "up", "--no-build" if args.no_build else "--build",
                "-d", "--wait", "--wait-timeout", "360")
        if not READY.exists():
            seed(config)
            verify(config)
            READY.touch()
    print("Portal Colab", URL)
    for role, email in ACCOUNTS.items():
        password = config["DEMO_" + role] if sys.stdout.isatty() else "(consulte .env.demo)"
        print(f"{role:14} {email:28} {password}")


if __name__ == "__main__":
    main()
