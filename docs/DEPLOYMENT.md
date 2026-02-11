# Debian 12 部署手册

## 1. 服务器准备

```bash
sudo bash deploy/install-debian12.sh admin.example.com
```

完成后修改 `/etc/vpn-admin/backend.env` 中所有 `CHANGE_ME_*`。

## 1.1 端口与防火墙

建议在服务器防火墙（或安全组）放行以下端口（如你修改了端口/协议，请同步调整防火墙与配置）：

| 端口 | 协议 | 是否需要对公网开放 | 用途 |
| --- | --- | --- | --- |
| 22 | TCP | 视情况 | SSH 运维登录/部署 |
| 80 | TCP | 推荐开放 | HTTP（HTTPS 跳转 + Let's Encrypt HTTP-01 证书签发） |
| 443 | TCP | 必须 | Web 管理台（HTTPS） |
| 1194 | UDP | 必须 | OpenVPN 服务端口（默认 UDP/1194） |
| 8080 | TCP | 不建议 | 后端 Spring Boot 端口（建议仅本机访问，由 Nginx 反向代理） |
| 3306 | TCP | 不建议 | MySQL 端口（建议仅本机访问；如需远程管理请限制来源 IP） |

如果你使用 `deploy/install-debian12.sh`，脚本会自动开启 UFW 并放行 `22/tcp`、`80/tcp`、`443/tcp`、`1194/udp`。

UFW 放行示例：

```bash
sudo ufw allow 22/tcp
sudo ufw allow 80/tcp
sudo ufw allow 443/tcp
sudo ufw allow 1194/udp

# 不建议对公网开放（如确实需要，请限制来源 IP）
# sudo ufw allow from <YOUR_IP> to any port 3306 proto tcp
# sudo ufw allow from <YOUR_IP> to any port 8080 proto tcp
```

## 2. MySQL 初始化

```sql
CREATE DATABASE openvpn_admin CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'vpn_admin'@'127.0.0.1' IDENTIFIED BY 'StrongPassword!';
GRANT ALL PRIVILEGES ON openvpn_admin.* TO 'vpn_admin'@'127.0.0.1';
FLUSH PRIVILEGES;
```

然后更新 `/etc/vpn-admin/backend.env` 的数据库连接。

当前兼容目标数据库版本：`MySQL 5.7.44`。

## 3. 构建与发布

### 后端

```bash
mvn clean package -DskipTests
sudo cp target/openvpn-admin-1.0.0.jar /opt/vpn-admin/backend/openvpn-admin.jar
sudo chown vpnadmin:vpnadmin /opt/vpn-admin/backend/openvpn-admin.jar
```

### 前端

```bash
cd frontend
npm install
npm run build
sudo rm -rf /opt/vpn-admin/frontend/dist
sudo cp -r dist /opt/vpn-admin/frontend/dist
sudo chown -R vpnadmin:vpnadmin /opt/vpn-admin/frontend/dist
```

## 3.1 增量发布（推荐）

对于已经部署完成的服务器，建议使用 `deploy/remote_update.py` 进行增量更新。

该脚本会执行：

1. 上传后端 jar 到 `/opt/vpn-admin/backend/openvpn-admin.jar`
2. 上传并替换前端 `dist`
3. 重启 `vpn-admin-backend.service`
4. 校验并重载 Nginx

示例：

```bash
python deploy/remote_update.py --host <SERVER_IP> --port 22 --user root
```

前提制品：

```bash
# 后端
mvn clean package -DskipTests
cp target/openvpn-admin-1.0.0.jar .artifacts/openvpn-admin.jar

# 前端
npm --prefix frontend install
npm --prefix frontend run build
```

Linux/macOS 生成前端 zip：

```bash
cd frontend/dist && zip -r ../../.artifacts/frontend-dist.zip .
```

Windows 生成前端 zip（推荐使用 Python，避免反斜杠路径导致 Debian `unzip` 失败）：

```bash
python -c "import zipfile,pathlib; d=pathlib.Path('frontend/dist'); z=zipfile.ZipFile('.artifacts/frontend-dist.zip','w',zipfile.ZIP_DEFLATED); [z.write(str(p), str(p.relative_to(d)).replace('\\\\','/')) for p in d.rglob('*') if p.is_file()]; z.close()"
```

## 4. Nginx 与 HTTPS

```bash
sudo cp deploy/nginx/admin.example.com.conf /etc/nginx/sites-available/admin.example.com.conf
sudo ln -sf /etc/nginx/sites-available/admin.example.com.conf /etc/nginx/sites-enabled/admin.example.com.conf
sudo nginx -t
sudo systemctl reload nginx
sudo certbot --nginx -d admin.example.com
```

## 5. systemd 服务与定时任务

```bash
sudo cp deploy/systemd/*.service /etc/systemd/system/
sudo cp deploy/systemd/*.timer /etc/systemd/system/
sudo systemctl daemon-reload

sudo systemctl enable --now vpn-admin-backend.service
sudo systemctl enable --now vpn-admin-rotate.timer
sudo systemctl enable --now vpn-admin-expiry.timer
sudo systemctl enable --now vpn-admin-token-cleanup.timer
```

## 6. OpenVPN / Easy-RSA 集成

确保 Easy-RSA 工作目录是：`/opt/vpn-admin/pki/easy-rsa`，并初始化：

```bash
cd /opt/vpn-admin/pki
easyrsa init-pki
./easyrsa build-ca nopass
./easyrsa build-server-full server nopass
./easyrsa gen-crl
```

将 `pki/crl.pem` 同步到 `/etc/openvpn/server/crl.pem`。

## 7. 首次登录

- 默认管理员账号读取自 `/etc/vpn-admin/backend.env`：
  - `APP_BOOTSTRAP_USERNAME`
  - `APP_BOOTSTRAP_PASSWORD`
- TOTP 秘钥：`APP_BOOTSTRAP_TOTP_SECRET`
  - 用 Google Authenticator / 1Password / Aegis 手动录入。

## 8. 验收建议

1. 登录必须二次验证（密码 + TOTP）。
2. 新建用户后在“用户管理”点击“下载配置”可直接下载 `.ovpn` 文件（无需复制链接到新窗口）。
3. 一次性下载链接二次访问失败。
4. 吊销后旧配置不可再连。
5. 定时任务触发后审计日志可追溯。

补充：前端发布后若页面行为未更新，请先执行浏览器强制刷新（`Ctrl+F5`）。
