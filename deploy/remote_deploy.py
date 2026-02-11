#!/usr/bin/env python3
'''Remote deploy helper for this repo.

This script:
1) Connects to a Debian 12 server via SSH.
2) Installs runtime dependencies (nginx, openvpn, easy-rsa, docker, JRE...).
3) Runs MySQL 5.7.44 via Docker and enables remote access (port 3306).
4) Uploads backend jar and frontend dist.
5) Configures systemd + nginx and starts services.

Security note: avoid passing secrets on the command line if possible.
'''

from __future__ import annotations

import argparse
import base64
import json
import posixpath
import secrets
import shlex
import sys
import time
import zipfile
from pathlib import Path

import paramiko


for _stream in (sys.stdout, sys.stderr):
    try:
        _stream.reconfigure(errors='replace')
    except Exception:
        pass


def _generate_totp_secret() -> str:
    raw = secrets.token_bytes(10)
    return base64.b32encode(raw).decode('ascii').rstrip('=')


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
    log_command: bool = True,
    timeout: int | None = None,
) -> tuple[int, str, str]:
    if log_command:
        print(f'[remote] $ {command}')

    stdin, stdout, stderr = client.exec_command(command, timeout=timeout)
    exit_code = stdout.channel.recv_exit_status()
    out = stdout.read().decode('utf-8', errors='replace')
    err = stderr.read().decode('utf-8', errors='replace')
    if out:
        print(out, end='')
    if err:
        print(err, end='', file=sys.stderr)
    if check and exit_code != 0:
        cmd_for_error = command if log_command else '<redacted>'
        raise RuntimeError(f'Remote command failed (exit={exit_code}): {cmd_for_error}')
    return exit_code, out, err


def _sftp_mkdirs(sftp: paramiko.SFTPClient, remote_dir: str) -> None:
    parts: list[str] = []
    head = remote_dir
    while head not in ('/', ''):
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
    parser = argparse.ArgumentParser(description='Deploy openvpn-admin to a Debian 12 server')
    parser.add_argument('--host', required=True)
    parser.add_argument('--port', type=int, default=22)
    parser.add_argument('--user', default='root')
    parser.add_argument('--password', required=True)
    parser.add_argument('--base-url', default='')
    parser.add_argument('--db-password', required=True)
    parser.add_argument('--jar', default=str(Path('.artifacts/openvpn-admin.jar')))
    parser.add_argument('--frontend-zip', default=str(Path('.artifacts/frontend-dist.zip')))
    parser.add_argument('--app-user', default='vpnadmin')
    parser.add_argument('--mysql-container', default='mysql57')
    parser.add_argument('--docker-mirror', default='https://mirror.ccs.tencentyun.com')
    parser.add_argument('--enable-ufw', action='store_true')
    parser.add_argument('--mock-pki', action='store_true')
    return parser.parse_args()


def main() -> int:
    args = _parse_args()

    host = args.host
    port = args.port
    username = args.user
    password = args.password
    db_password = args.db_password
    base_url = args.base_url.strip() or f'http://{host}'

    jar_path = Path(args.jar)
    frontend_zip = Path(args.frontend_zip)
    if not jar_path.exists():
        raise SystemExit(f'Jar not found: {jar_path}')
    if not frontend_zip.exists():
        raise SystemExit(f'Frontend zip not found: {frontend_zip}')

    with zipfile.ZipFile(frontend_zip, 'r') as zf:
        names = set(zf.namelist())
        if 'index.html' not in names:
            raise SystemExit(f'{frontend_zip} does not look like a Vite dist zip')

    print(f'Connecting to {username}@{host}:{port} ...')
    client = _connect(host, port, username, password)
    try:
        _run(client, 'cat /etc/os-release')

        app_user = args.app_user
        base_dir = '/opt/vpn-admin'
        backend_dir = f'{base_dir}/backend'
        frontend_dir = f'{base_dir}/frontend'

        packages = [
            'ca-certificates',
            'curl',
            'gnupg',
            'lsb-release',
            'ufw',
            'fail2ban',
            'nginx',
            'openvpn',
            'easy-rsa',
            'unzip',
            'openjdk-17-jre-headless',
            'docker.io',
        ]

        _run(client, 'DEBIAN_FRONTEND=noninteractive apt-get update', timeout=1800)
        _run(
            client,
            'DEBIAN_FRONTEND=noninteractive apt-get install -y ' + ' '.join(packages),
            timeout=3600,
        )

        _run(client, 'systemctl enable --now docker')

        docker_mirror = args.docker_mirror.strip()
        if docker_mirror:
            daemon_obj = {'registry-mirrors': [docker_mirror]}
            daemon_text = json.dumps(daemon_obj, indent=2) + '\n'
            _run(client, 'mkdir -p /etc/docker')
            _run(
                client,
                'test -f /etc/docker/daemon.json && cp /etc/docker/daemon.json /etc/docker/daemon.json.bak.$(date +%s) || true',
                check=False,
            )
            sftp = client.open_sftp()
            try:
                with sftp.open('/tmp/docker-daemon.json', 'w') as f:
                    f.write(daemon_text)
            finally:
                sftp.close()
            _run(client, 'mv /tmp/docker-daemon.json /etc/docker/daemon.json')
            _run(client, 'systemctl restart docker')
        _run(client, 'systemctl enable --now nginx')
        _run(client, 'systemctl enable --now fail2ban')

        _run(
            client,
            f'id -u {app_user} >/dev/null 2>&1 || useradd --system --create-home --shell /usr/sbin/nologin {app_user}',
        )
        _run(client, f'mkdir -p {backend_dir} {frontend_dir} {base_dir}/pki /etc/vpn-admin /var/log/vpn-admin')
        _run(client, f'chown -R {app_user}:{app_user} {base_dir} /var/log/vpn-admin')

        _run(client, 'mkdir -p /etc/openvpn/server')
        _run(
            client,
            'test -f /etc/openvpn/server/tls-crypt.key || openvpn --genkey --secret /etc/openvpn/server/tls-crypt.key',
        )

        if not args.mock_pki:
            easyrsa_dir = f'{base_dir}/pki/easy-rsa'
            pki_dir = f'{easyrsa_dir}/pki'

            openvpn_server_conf = '''port 1194
proto udp
dev tun

user nobody
group nogroup
persist-key
persist-tun

topology subnet
server 10.8.0.0 255.255.255.0
ifconfig-pool-persist /etc/openvpn/server/ipp.txt

ca /etc/openvpn/server/ca.crt
cert /etc/openvpn/server/server.crt
key /etc/openvpn/server/server.key
dh /etc/openvpn/server/dh.pem

tls-crypt /etc/openvpn/server/tls-crypt.key
crl-verify /etc/openvpn/server/crl.pem

auth SHA512

# OpenVPN 2.5+ negotiated ciphers
data-ciphers AES-256-GCM:AES-128-GCM
data-ciphers-fallback AES-256-CBC

keepalive 10 120
explicit-exit-notify 1

verb 3
'''

            _run(client, f'mkdir -p {easyrsa_dir}')
            _run(
                client,
                f'if [ -d /usr/share/easy-rsa ] && [ ! -f {easyrsa_dir}/easyrsa ]; then cp -a /usr/share/easy-rsa/* {easyrsa_dir}/; fi',
            )
            _run(client, f'chown -R {app_user}:{app_user} {base_dir}/pki')
            _run(client, f'chmod +x {easyrsa_dir}/easyrsa || true', check=False)

            _run(
                client,
                f'if [ ! -f {pki_dir}/ca.crt ]; then runuser -u {app_user} -- bash -lc "cd {easyrsa_dir} && ./easyrsa init-pki"; fi',
            )
            _run(
                client,
                f'if [ ! -f {pki_dir}/ca.crt ]; then runuser -u {app_user} -- bash -lc "cd {easyrsa_dir} && EASYRSA_BATCH=1 EASYRSA_REQ_CN=\'Easy-RSA CA\' ./easyrsa build-ca nopass"; fi',
            )
            _run(
                client,
                f'if [ ! -f {pki_dir}/issued/server.crt ]; then runuser -u {app_user} -- bash -lc "cd {easyrsa_dir} && EASYRSA_BATCH=1 ./easyrsa build-server-full server nopass"; fi',
            )
            _run(
                client,
                f'if [ ! -f {pki_dir}/dh.pem ]; then runuser -u {app_user} -- bash -lc "cd {easyrsa_dir} && ./easyrsa gen-dh"; fi',
            )
            _run(
                client,
                f'if [ ! -f {pki_dir}/crl.pem ]; then runuser -u {app_user} -- bash -lc "cd {easyrsa_dir} && EASYRSA_BATCH=1 ./easyrsa gen-crl"; fi',
            )

            _run(client, f'install -m 0644 -o root -g {app_user} {pki_dir}/ca.crt /etc/openvpn/server/ca.crt')
            _run(client, f'install -m 0644 -o root -g {app_user} {pki_dir}/issued/server.crt /etc/openvpn/server/server.crt')
            _run(client, f'install -m 0640 -o root -g {app_user} {pki_dir}/private/server.key /etc/openvpn/server/server.key')
            _run(client, f'install -m 0644 -o root -g {app_user} {pki_dir}/dh.pem /etc/openvpn/server/dh.pem')
            _run(client, f'install -m 0664 -o root -g {app_user} {pki_dir}/crl.pem /etc/openvpn/server/crl.pem')

            _run(client, f'chgrp {app_user} /etc/openvpn/server/tls-crypt.key', check=False)
            _run(client, 'chmod 0640 /etc/openvpn/server/tls-crypt.key', check=False)

            sftp = client.open_sftp()
            try:
                with sftp.open('/tmp/openvpn-server.conf', 'w') as f:
                    f.write(openvpn_server_conf)
            finally:
                sftp.close()
            _run(client, 'mv /tmp/openvpn-server.conf /etc/openvpn/server/server.conf')

            _run(client, 'sysctl -w net.ipv4.ip_forward=1', check=False)
            _run(
                client,
                "grep -q '^net.ipv4.ip_forward=1' /etc/sysctl.conf || echo 'net.ipv4.ip_forward=1' >> /etc/sysctl.conf",
                check=False,
            )
            _run(client, 'systemctl enable --now openvpn-server@server', check=False)
            _run(client, 'systemctl restart openvpn-server@server', check=False)

        mysql_container = args.mysql_container
        _run(client, f'mkdir -p {base_dir}/mysql')
        _run(client, f'docker rm -f {mysql_container} >/dev/null 2>&1 || true', check=False)

        db_password_q = shlex.quote(db_password)

        print('Pulling mysql:5.7.44 image ...')
        pulled = False
        for attempt in range(1, 4):
            code, _, _ = _run(
                client,
                'docker pull mysql:5.7.44',
                check=False,
                timeout=1800,
            )
            if code == 0:
                pulled = True
                break
            if attempt < 3:
                time.sleep(5)
        if not pulled:
            raise RuntimeError('Failed to pull mysql:5.7.44 image')

        docker_cmd = ' '.join(
            [
                'docker run -d',
                f'--name {mysql_container}',
                '--restart unless-stopped',
                '-p 3306:3306',
                f'-e MYSQL_ROOT_PASSWORD={db_password_q}',
                '-e MYSQL_DATABASE=openvpn_admin',
                '-e MYSQL_USER=vpn_admin',
                f'-e MYSQL_PASSWORD={db_password_q}',
                f'-v {base_dir}/mysql:/var/lib/mysql',
                'mysql:5.7.44',
                '--character-set-server=utf8mb4',
                '--collation-server=utf8mb4_unicode_ci',
            ]
        )
        _run(client, docker_cmd, log_command=False, timeout=1800)

        print('Waiting for MySQL container to be ready ...')
        for _ in range(60):
            code, _, _ = _run(
                client,
                f'docker exec {mysql_container} mysqladmin ping -uroot -p{db_password_q} --silent',
                check=False,
                log_command=False,
            )
            if code == 0:
                break
            time.sleep(2)
        else:
            raise RuntimeError('MySQL container did not become ready in time')

        jwt_secret = base64.b64encode(secrets.token_bytes(32)).decode('ascii')
        aes_key = secrets.token_hex(16)
        internal_token = secrets.token_urlsafe(32)
        token_pepper = secrets.token_urlsafe(32)
        totp_secret = _generate_totp_secret()
        app_mock_pki = 'true' if args.mock_pki else 'false'

        env_text = '\n'.join(
            [
                'SPRING_PROFILES_ACTIVE=prod',
                f'APP_JWT_SECRET={jwt_secret}',
                f'APP_AES_KEY={aes_key}',
                f'APP_TOKEN_PEPPER={token_pepper}',
                f'APP_INTERNAL_TOKEN={internal_token}',
                'APP_BOOTSTRAP_USERNAME=admin',
                f'APP_BOOTSTRAP_PASSWORD={db_password}',
                f'APP_BOOTSTRAP_TOTP_SECRET={totp_secret}',
                f'APP_MOCK_PKI={app_mock_pki}',
                f'APP_VPN_SERVER_HOST={host}',
                'APP_VPN_SERVER_PORT=1194',
                'APP_VPN_PROTOCOL=udp',
                'APP_EASYRSA_DIR=/opt/vpn-admin/pki/easy-rsa',
                'APP_PKI_DIR=/opt/vpn-admin/pki/easy-rsa/pki',
                'APP_OPENVPN_DIR=/etc/openvpn/server',
                'APP_TLS_CRYPT_KEY_PATH=/etc/openvpn/server/tls-crypt.key',
                f'APP_DOWNLOAD_BASE_URL={base_url}',
                'SPRING_DATASOURCE_URL=jdbc:mysql://127.0.0.1:3306/openvpn_admin?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=UTC',
                'SPRING_DATASOURCE_USERNAME=vpn_admin',
                f'SPRING_DATASOURCE_PASSWORD={db_password}',
            ]
        )

        sftp = client.open_sftp()
        try:
            tmp_env = '/tmp/backend.env'
            remote_env = '/etc/vpn-admin/backend.env'
            with sftp.open(tmp_env, 'w') as f:
                f.write(env_text)
            _run(client, f'mv {tmp_env} {remote_env}', log_command=False)
            _run(client, f'chmod 600 {remote_env}')
        finally:
            sftp.close()

        sftp = client.open_sftp()
        try:
            _sftp_put(sftp, jar_path, f'{backend_dir}/openvpn-admin.jar')
            _sftp_put(sftp, frontend_zip, '/tmp/frontend-dist.zip')
        finally:
            sftp.close()

        _run(client, f'chown {app_user}:{app_user} {backend_dir}/openvpn-admin.jar')
        _run(client, f'rm -rf {frontend_dir}/dist && mkdir -p {frontend_dir}/dist')
        _run(client, f'unzip -o /tmp/frontend-dist.zip -d {frontend_dir}/dist >/dev/null')
        _run(client, 'rm -f /tmp/frontend-dist.zip')
        _run(client, f'chown -R {app_user}:{app_user} {frontend_dir}/dist')

        backend_service = f'''[Unit]
Description=OpenVPN Admin Backend Service
After=network.target docker.service
Requires=docker.service

[Service]
Type=simple
User={app_user}
Group={app_user}
WorkingDirectory={backend_dir}
Environment=SPRING_PROFILES_ACTIVE=prod
EnvironmentFile=-/etc/vpn-admin/backend.env
ExecStart=/usr/bin/java -Xms256m -Xmx1024m -jar {backend_dir}/openvpn-admin.jar
SuccessExitStatus=143
Restart=always
RestartSec=5
NoNewPrivileges=true
PrivateTmp=true
ProtectSystem=full
ProtectHome=true
ReadWritePaths=/opt/vpn-admin /etc/openvpn/server /var/log/vpn-admin

[Install]
WantedBy=multi-user.target
'''

        sftp = client.open_sftp()
        try:
            with sftp.open('/tmp/vpn-admin-backend.service', 'w') as f:
                f.write(backend_service)
        finally:
            sftp.close()
        _run(client, 'mv /tmp/vpn-admin-backend.service /etc/systemd/system/vpn-admin-backend.service')

        for unit_name in [
            'vpn-admin-rotate.service',
            'vpn-admin-expiry.service',
            'vpn-admin-token-cleanup.service',
            'vpn-admin-rotate.timer',
            'vpn-admin-expiry.timer',
            'vpn-admin-token-cleanup.timer',
        ]:
            local_unit = Path('deploy/systemd') / unit_name
            sftp = client.open_sftp()
            try:
                _sftp_put(sftp, local_unit, f'/etc/systemd/system/{unit_name}')
            finally:
                sftp.close()

        nginx_conf = f'''server {{
    listen 80;
    listen [::]:80;
    server_name _;

    client_max_body_size 10m;

    root {frontend_dir}/dist;
    index index.html;

    location /api/ {{
        proxy_pass http://127.0.0.1:8080;
        proxy_read_timeout 120s;
        include /etc/nginx/proxy_params;
    }}

    location / {{
        try_files $uri $uri/ /index.html;
    }}
}}
'''

        sftp = client.open_sftp()
        try:
            with sftp.open('/tmp/vpn-admin.conf', 'w') as f:
                f.write(nginx_conf)
        finally:
            sftp.close()
        _run(client, 'mv /tmp/vpn-admin.conf /etc/nginx/sites-available/vpn-admin.conf')
        _run(client, 'ln -sf /etc/nginx/sites-available/vpn-admin.conf /etc/nginx/sites-enabled/vpn-admin.conf')
        _run(client, 'rm -f /etc/nginx/sites-enabled/default', check=False)
        _run(client, 'nginx -t')
        _run(client, 'systemctl reload nginx')

        if args.enable_ufw:
            _run(client, 'ufw allow 22/tcp')
            _run(client, 'ufw allow 80/tcp')
            _run(client, 'ufw allow 443/tcp')
            _run(client, 'ufw allow 3306/tcp')
            _run(client, 'ufw allow 1194/udp')
            _run(client, 'ufw --force enable')

        _run(client, 'systemctl daemon-reload')
        _run(client, 'systemctl enable --now vpn-admin-backend.service')
        _run(client, 'systemctl enable --now vpn-admin-rotate.timer')
        _run(client, 'systemctl enable --now vpn-admin-expiry.timer')
        _run(client, 'systemctl enable --now vpn-admin-token-cleanup.timer')

        _run(client, 'systemctl --no-pager status vpn-admin-backend.service', check=False)
        _run(client, 'curl -fsS http://127.0.0.1:8080/actuator/health || true', check=False)

        print('\nDeployment finished.')
        print(f'- Web URL: {base_url}')
        print('- Admin username: admin')
        print('- Admin password: (same as db password you provided)')
        print(f'- TOTP secret (initial): {totp_secret}')
        return 0
    finally:
        client.close()


if __name__ == '__main__':
    raise SystemExit(main())
