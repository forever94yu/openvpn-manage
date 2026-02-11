#!/usr/bin/env bash
# 部署脚本：在系统环境安装并初始化服务。
set -euo pipefail

# 判断条件并执行分支。
if [[ "$(id -u)" -ne 0 ]]; then
  echo "Please run as root"
  exit 1
fi

DOMAIN="${1:-admin.example.com}"
APP_USER="vpnadmin"
BASE_DIR="/opt/vpn-admin"

apt-get update
apt-get install -y openvpn easy-rsa nginx mysql-server certbot python3-certbot-nginx fail2ban ufw curl unzip git

# 判断条件并执行分支。
if ! id -u "${APP_USER}" >/dev/null 2>&1; then
  useradd --system --create-home --shell /usr/sbin/nologin "${APP_USER}"
fi

mkdir -p "${BASE_DIR}/backend" "${BASE_DIR}/frontend" "${BASE_DIR}/pki"
mkdir -p /etc/vpn-admin /var/log/vpn-admin
chown -R "${APP_USER}:${APP_USER}" "${BASE_DIR}" /var/log/vpn-admin

# 判断条件并执行分支。
if ! command -v java >/dev/null 2>&1; then
  apt-get install -y openjdk-17-jre
fi

# 判断条件并执行分支。
if ! command -v node >/dev/null 2>&1; then
  curl -fsSL https://deb.nodesource.com/setup_20.x | bash -
  apt-get install -y nodejs
fi

# 判断条件并执行分支。
if ! command -v mvn >/dev/null 2>&1; then
  apt-get install -y maven
fi

# 判断条件并执行分支。
if ! command -v javac >/dev/null 2>&1; then
  apt-get install -y openjdk-17-jdk
fi

cat > /etc/vpn-admin/backend.env <<'EOF'
SPRING_PROFILES_ACTIVE=prod
APP_JWT_SECRET=CHANGE_ME_BASE64_32BYTE_SECRET
APP_AES_KEY=CHANGE_ME_32_BYTE_AES_KEY
APP_TOKEN_PEPPER=CHANGE_ME_TOKEN_PEPPER
APP_INTERNAL_TOKEN=CHANGE_ME_INTERNAL_TOKEN
APP_BOOTSTRAP_USERNAME=admin
APP_BOOTSTRAP_PASSWORD=ChangeMe!123
APP_BOOTSTRAP_TOTP_SECRET=JBSWY3DPEHPK3PXP
APP_MOCK_PKI=false
APP_VPN_SERVER_HOST=vpn.example.com
APP_VPN_SERVER_PORT=1194
APP_VPN_PROTOCOL=udp
APP_EASYRSA_DIR=/opt/vpn-admin/pki/easy-rsa
APP_PKI_DIR=/opt/vpn-admin/pki/easy-rsa/pki
APP_OPENVPN_DIR=/etc/openvpn/server
APP_TLS_CRYPT_KEY_PATH=/etc/openvpn/server/tls-crypt.key
APP_DOWNLOAD_BASE_URL=https://admin.example.com
SPRING_DATASOURCE_URL=jdbc:mysql://127.0.0.1:3306/openvpn_admin?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=UTC
SPRING_DATASOURCE_USERNAME=root
SPRING_DATASOURCE_PASSWORD=CHANGE_ME_DB_PASSWORD
EOF
chmod 600 /etc/vpn-admin/backend.env

ufw allow 22/tcp
ufw allow 80/tcp
ufw allow 443/tcp
ufw allow 1194/udp
ufw --force enable

systemctl enable fail2ban
systemctl restart fail2ban

echo "Debian base dependencies installed."
echo "Next steps:"
echo "1) Build backend jar and deploy to ${BASE_DIR}/backend/openvpn-admin.jar"
echo "2) Build frontend dist and deploy to ${BASE_DIR}/frontend/dist"
echo "3) Configure nginx with deploy/nginx/admin.example.com.conf"
echo "4) Request certificate: certbot --nginx -d ${DOMAIN}"
