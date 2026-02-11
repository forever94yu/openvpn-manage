# 运维手册

## 常用命令

```bash
sudo systemctl status vpn-admin-backend.service
sudo journalctl -u vpn-admin-backend.service -f

sudo systemctl list-timers | grep vpn-admin
sudo systemctl start vpn-admin-rotate.service
sudo systemctl start vpn-admin-expiry.service
sudo systemctl start vpn-admin-token-cleanup.service
```

## 常见发布后问题

### 前端页面未更新

1. 先执行浏览器强制刷新：`Ctrl+F5`。
2. 确认服务器前端资源已更新：

```bash
ls -1 /opt/vpn-admin/frontend/dist/assets | grep UsersView
```

3. 检查 Nginx 静态目录与配置是否正确：

```bash
sudo nginx -t
sudo systemctl reload nginx
```

### 下载配置未直接触发下载

排查顺序：

1. 在管理台“用户管理”页面点击“下载配置”，应直接下载 `.ovpn` 文件。
2. 若未生效，先强刷页面（`Ctrl+F5`）。
3. 检查接口：`POST /api/users/{id}/download-token` 是否返回 `url` 与 `token`。
4. 检查下载接口：`GET /api/download/{token}` 是否返回 `Content-Disposition: attachment`。
5. 确认一次性令牌在 60 秒内使用，且只可使用一次。

## 端口与防火墙

默认部署涉及的端口如下（如你修改了端口/协议，请同步调整防火墙与配置文件）：

| 端口 | 协议 | 是否需要对公网开放 | 用途 |
| --- | --- | --- | --- |
| 22 | TCP | 视情况 | SSH 运维登录/部署 |
| 80 | TCP | 推荐开放 | HTTP（HTTPS 跳转 + Let's Encrypt HTTP-01 证书签发） |
| 443 | TCP | 必须 | Web 管理台（HTTPS） |
| 1194 | UDP | 必须 | OpenVPN 服务端口（默认 UDP/1194） |
| 8080 | TCP | 不建议 | 后端 Spring Boot 端口（建议仅本机访问，由 Nginx 反向代理） |
| 3306 | TCP | 不建议 | MySQL 端口（建议仅本机访问；如需远程管理请限制来源 IP） |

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

常用检查命令：

```bash
sudo ufw status verbose
sudo ss -lntup | egrep ':80|:443|:8080|:3306'
sudo ss -lnup | egrep ':1194'
```

## 紧急吊销流程

1. 在管理台执行用户吊销（推荐）。
2. 若后台不可用，直接在服务器执行：

```bash
cd /opt/vpn-admin/pki/easy-rsa
./easyrsa --batch revoke <CERT_CN>
./easyrsa gen-crl
cp pki/crl.pem /etc/openvpn/server/crl.pem
systemctl restart openvpn-server@server
```

3. 记录人工吊销信息到审计系统。

## 备份策略

每日备份三类数据：

- MySQL：`openvpn_admin`
- PKI：`/opt/vpn-admin/pki`
- OpenVPN：`/etc/openvpn/server`

示例：

```bash
mysqldump -u root -p openvpn_admin > /backup/mysql/openvpn_admin-$(date +%F).sql
tar czf /backup/pki/pki-$(date +%F).tar.gz /opt/vpn-admin/pki
tar czf /backup/openvpn/openvpn-$(date +%F).tar.gz /etc/openvpn/server
```

保留 30 天并同步到异机对象存储。

## 安全巡检

每周至少一次：

- 检查失败登录与锁定次数。
- 检查一次性下载链接异常访问。
- 检查证书吊销列表 CRL 是否更新。
- 检查 Debian 安全更新与 CVE 公告。
