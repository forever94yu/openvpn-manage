# OpenVPN 管理系统（Debian 12，前后端分离）

本项目实现：

- Spring Boot 2.7 + MySQL 后端 API
- Vue3 + TypeScript + Element Plus 前端管理台
- OpenVPN / Easy-RSA 证书生命周期管理（支持 mock/真实模式）
- 月度轮换、过期吊销、一次性下载令牌直下（60 秒有效且一次性）、审计日志
- 管理员登录：密码 + TOTP 二次验证
- Apple 风石墨黑主题（`#1D1D1F`）且禁用蓝/紫主视觉

## 目录结构

- `src/main/java`：后端代码
- `frontend`：前端 SPA
- `deploy`：Nginx/systemd/安装脚本
- `docs`：部署与运维手册

## 快速开始（开发）

### 后端

1. 准备 MySQL 数据库：`openvpn_admin`
2. 配置数据库连接（修改 `src/main/resources/application.yml` 或设置 `SPRING_DATASOURCE_*` 环境变量）
3. 配置安全相关环境变量（必填；生产环境请使用强随机值）：

   - `APP_INTERNAL_TOKEN`（内部运维任务 token）
   - `APP_JWT_SECRET`（Base64 编码；建议至少 32 bytes）
   - `APP_AES_KEY`（用于加密敏感字段；建议长度 ≥ 32）
   - `APP_TOKEN_PEPPER`（用于 token 哈希加盐）
   - `APP_BOOTSTRAP_PASSWORD`（首个管理员密码）
   - `APP_BOOTSTRAP_TOTP_SECRET`（首个管理员 TOTP Secret）

   示例（仅供本地开发，生产环境务必替换为随机值）：

   ```bash
   export APP_INTERNAL_TOKEN=dev-change-me
   export APP_JWT_SECRET=base64-change-me
   export APP_AES_KEY=dev-change-me-32-bytes-secret-key-123456
   export APP_TOKEN_PEPPER=dev-change-me-token-pepper
   export APP_BOOTSTRAP_PASSWORD=ChangeMe!123
   export APP_BOOTSTRAP_TOTP_SECRET=JBSWY3DPEHPK3PXP
   ```

4. 启动：

```bash
mvn spring-boot:run
```

首个管理员账号（可通过环境变量修改）：

- 用户名：`APP_BOOTSTRAP_USERNAME`（默认 `admin`）
- 密码：`APP_BOOTSTRAP_PASSWORD`
- TOTP Secret：`APP_BOOTSTRAP_TOTP_SECRET`

### 前端

```bash
cd frontend
npm install
npm run dev
```

开发代理默认可通过 `/api` 转发后端。

## 生产部署

安全提示：服务在 `prod` 环境下会校验上述安全变量，缺失会拒绝启动。生产环境请在
`/etc/vpn-admin/backend.env` 中配置完整的强随机密钥。

内部运维任务（systemd timers）接口：

- `POST /internal/tasks/rotate`
- `POST /internal/tasks/expiry`
- `POST /internal/tasks/token-cleanup`

调用要求：必须从本机回环地址访问，并携带请求头 `X-Internal-Token: ${APP_INTERNAL_TOKEN}`。

### 增量更新（已部署服务器）

已完成首套部署后，推荐使用 `deploy/remote_update.py` 进行增量发布（上传后端 jar、替换前端 dist、重启后端、重载 Nginx）。

```bash
# 1) 重新构建后端并更新制品
mvn clean package -DskipTests
cp target/openvpn-admin-1.0.0.jar .artifacts/openvpn-admin.jar

# 2) 重新构建前端
npm --prefix frontend install
npm --prefix frontend run build

# 3) 生成前端制品 zip（Linux/macOS）
cd frontend/dist && zip -r ../../.artifacts/frontend-dist.zip .
```

若在 Windows 上打包前端 zip，建议使用 Python 生成（避免路径分隔符导致 Debian `unzip` 失败）：

```bash
python -c "import zipfile,pathlib; d=pathlib.Path('frontend/dist'); z=zipfile.ZipFile('.artifacts/frontend-dist.zip','w',zipfile.ZIP_DEFLATED); [z.write(str(p), str(p.relative_to(d)).replace('\\\\','/')) for p in d.rglob('*') if p.is_file()]; z.close()"
```

然后执行增量发布：

```bash
python deploy/remote_update.py --host <SERVER_IP> --port 22 --user root
```

发布完成后建议在浏览器执行一次强制刷新（`Ctrl+F5`）。

## 端口清单（防火墙放行）

以下为默认部署端口（如你修改了端口，请同步调整防火墙与配置）：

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

参考：

- `docs/DEPLOYMENT.md`
- `docs/OPERATIONS.md`

## 关键接口

- 认证：`/api/auth/login`、`/api/auth/2fa/verify`
- 仪表盘：`/api/dashboard/summary`
- 用户：`/api/users`
- 下载：`/api/users/{id}/download-token`、`/api/download/{token}`（后台“用户管理”点击“下载配置”会直接下载，无需复制链接）
- 审计：`/api/audit-logs`
- 内部任务：`/internal/tasks/*`（仅限本机 + `X-Internal-Token`）

OpenAPI 文档：`/swagger-ui.html`
