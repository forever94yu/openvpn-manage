#!/usr/bin/env python3
"""Incremental remote update helper.

This script connects to a Debian 12 server via SSH and only performs:

1) Upload backend jar.
2) Upload and extract frontend dist.
3) Restart backend systemd service.
4) (Optional) Reload nginx.

It intentionally does NOT reinstall packages or touch MySQL/OpenVPN/PKI.
"""

from __future__ import annotations

import argparse
import getpass
import os
import posixpath
import sys
from pathlib import Path

import paramiko


for _stream in (sys.stdout, sys.stderr):
    try:
        _stream.reconfigure(errors="replace")
    except Exception:
        pass


def _connect(host: str, port: int, username: str, password: str) -> paramiko.SSHClient:
    client = paramiko.SSHClient()
    client.set_missing_host_key_policy(paramiko.AutoAddPolicy())
    client.connect(hostname=host, port=port, username=username, password=password, timeout=20)
    return client


def _run(
    client: paramiko.SSHClient,
    command: str,
    *,
    check: bool = True,
    timeout: int | None = None,
) -> tuple[int, str, str]:
    print(f"[remote] $ {command}")
    _stdin, stdout, stderr = client.exec_command(command, timeout=timeout)
    exit_code = stdout.channel.recv_exit_status()
    out = stdout.read().decode("utf-8", errors="replace")
    err = stderr.read().decode("utf-8", errors="replace")
    if out:
        print(out, end="")
    if err:
        print(err, end="", file=sys.stderr)
    if check and exit_code != 0:
        raise RuntimeError(f"Remote command failed (exit={exit_code}): {command}")
    return exit_code, out, err


def _sftp_mkdirs(sftp: paramiko.SFTPClient, remote_dir: str) -> None:
    parts: list[str] = []
    head = remote_dir
    while head not in ("/", ""):
        parts.append(head)
        head = posixpath.dirname(head)
    for d in reversed(parts):
        try:
            sftp.stat(d)
        except FileNotFoundError:
            sftp.mkdir(d)


def _sftp_put(sftp: paramiko.SFTPClient, local_path: Path, remote_path: str) -> None:
    _sftp_mkdirs(sftp, posixpath.dirname(remote_path))
    sftp.put(str(local_path), remote_path)


def _parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser(description="Incremental update openvpn-admin on Debian 12")
    parser.add_argument("--host", required=True)
    parser.add_argument("--port", type=int, default=22)
    parser.add_argument("--user", default="root")
    parser.add_argument("--password", default=None, help="SSH password (or set VPN_ADMIN_SSH_PASSWORD)")
    parser.add_argument("--jar", default=str(Path(".artifacts/openvpn-admin.jar")))
    parser.add_argument("--frontend-zip", default=str(Path(".artifacts/frontend-dist.zip")))
    parser.add_argument("--base-dir", default="/opt/vpn-admin")
    parser.add_argument("--app-user", default="vpnadmin")
    parser.add_argument("--service", default="vpn-admin-backend.service")
    parser.add_argument("--no-reload-nginx", action="store_true")
    return parser.parse_args()


def main() -> int:
    args = _parse_args()

    password = args.password or os.environ.get("VPN_ADMIN_SSH_PASSWORD")
    if not password:
        password = getpass.getpass(f"SSH password for {args.user}@{args.host}: ")

    jar_path = Path(args.jar)
    frontend_zip = Path(args.frontend_zip)
    if not jar_path.exists():
        raise SystemExit(f"Jar not found: {jar_path}")
    if not frontend_zip.exists():
        raise SystemExit(f"Frontend zip not found: {frontend_zip}")

    base_dir = args.base_dir.rstrip("/")
    backend_dir = f"{base_dir}/backend"
    frontend_dir = f"{base_dir}/frontend"
    app_user = args.app_user

    print(f"Connecting to {args.user}@{args.host}:{args.port} ...")
    client = _connect(args.host, args.port, args.user, password)
    try:
        sftp = client.open_sftp()
        try:
            _sftp_put(sftp, jar_path, f"{backend_dir}/openvpn-admin.jar")
            _sftp_put(sftp, frontend_zip, "/tmp/frontend-dist.zip")
        finally:
            sftp.close()

        _run(client, f"chown {app_user}:{app_user} {backend_dir}/openvpn-admin.jar")
        _run(client, f"rm -rf {frontend_dir}/dist && mkdir -p {frontend_dir}/dist")
        _run(client, f"unzip -o /tmp/frontend-dist.zip -d {frontend_dir}/dist >/dev/null")
        _run(client, "rm -f /tmp/frontend-dist.zip")
        _run(client, f"chown -R {app_user}:{app_user} {frontend_dir}/dist")

        _run(client, f"systemctl restart {args.service}")
        _run(client, f"systemctl --no-pager status {args.service}", check=False)

        if not args.no_reload_nginx:
            _run(client, "nginx -t")
            _run(client, "systemctl reload nginx")

        print("\nUpdate finished.")
        return 0
    finally:
        client.close()


if __name__ == "__main__":
    raise SystemExit(main())
