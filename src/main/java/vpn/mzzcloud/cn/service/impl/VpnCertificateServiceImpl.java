/**
 * 服务实现：处理核心业务逻辑。
 */
package vpn.mzzcloud.cn.service.impl;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vpn.mzzcloud.cn.config.AppProperties;
import vpn.mzzcloud.cn.entity.VpnProfile;
import vpn.mzzcloud.cn.entity.VpnUser;
import vpn.mzzcloud.cn.exception.BadRequestException;
import vpn.mzzcloud.cn.service.VpnCertificateService;
import vpn.mzzcloud.cn.util.CommandExecutor;

import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
public class VpnCertificateServiceImpl implements VpnCertificateService {

    // 配置组件：提供系统运行参数。
    private final AppProperties appProperties;
    // 业务字段数据。
    private final CommandExecutor commandExecutor;

    /**
     * 初始化当前对象所需依赖。
     *
     * @param appProperties 输入参数。
     * @param commandExecutor 输入参数。
     */
    public VpnCertificateServiceImpl(AppProperties appProperties, CommandExecutor commandExecutor) {
        this.appProperties = appProperties;
        this.commandExecutor = commandExecutor;
    }

    /**
     * 判断当前状态。
     *
     * @param user 输入参数。
     *
     * @return 处理结果对象。
     */
    @Override
    @Transactional
    public VpnProfile issueProfile(VpnUser user) {
        if (user.getExpiresAt().isBefore(Instant.now())) {
            throw new BadRequestException("User already expired");
        }

        String certCn = buildCn(user);
        String serialNo = generateSerialNo();
        if (!appProperties.getVpn().isMockPki()) {
            issueByEasyRsa(certCn);
            serialNo = readSerialNo(certCn);
        }

        VpnProfile profile = new VpnProfile();
        profile.setUser(user);
        profile.setIssuedAt(Instant.now());
        profile.setExpiresAt(user.getExpiresAt());
        profile.setSerialNo(serialNo);
        profile.setCertCn(certCn);
        profile.setCurrent(true);
        return profile;
    }

    /**
     * 删除或失效目标数据。
     *
     * @param profile 输入参数。
     * @param reason 操作原因说明。
     */
    @Override
    @Transactional
    public void revokeProfile(VpnProfile profile, String reason) {
        if (!appProperties.getVpn().isMockPki()) {
            revokeByEasyRsa(profile.getCertCn());
            regenerateAndSyncCrl();
        }

        profile.setCurrent(false);
        profile.setRevokedAt(Instant.now());
        profile.setRevocationReason(reason == null ? "UNSPECIFIED" : reason);
    }

    /**
     * 组装并生成结果。
     *
     * @param profile 输入参数。
     *
     * @return 字符串结果。
     */
    @Override
    public String renderOvpnProfile(VpnProfile profile) {
        if (appProperties.getVpn().isMockPki()) {
            return renderMock(profile);
        }

        Path pkiDir = Paths.get(appProperties.getVpn().getPkiDir());
        Path caPath = pkiDir.resolve("ca.crt");
        Path certPath = pkiDir.resolve("issued").resolve(profile.getCertCn() + ".crt");
        Path keyPath = pkiDir.resolve("private").resolve(profile.getCertCn() + ".key");
        Path tlsCryptPath = resolveTlsCryptPath();

        if (!Files.exists(certPath) || !Files.exists(keyPath)) {
            log.warn("Client cert/key missing for cn={}, issuing via easy-rsa", profile.getCertCn());
            issueByEasyRsa(profile.getCertCn());
        }

        String ca = readText(caPath);
        String cert = readText(certPath);
        String key = readText(keyPath);
        String tlsCrypt = readText(tlsCryptPath);

        return baseClientHeader() +
                "<ca>\n" + ca + "\n</ca>\n" +
                "<cert>\n" + cert + "\n</cert>\n" +
                "<key>\n" + key + "\n</key>\n" +
                "<tls-crypt>\n" + tlsCrypt + "\n</tls-crypt>\n";
    }

    /**
     * 处理当前业务逻辑。
     *
     * @param certCn 输入参数。
     */
    @Override
    public void disconnectByCn(String certCn) {
        String commandTemplate = appProperties.getVpn().getDisconnectCommandTemplate();
        if (commandTemplate == null || commandTemplate.trim().isEmpty()) {
            return;
        }

        String command = commandTemplate.replace("{cn}", certCn);
        CommandExecutor.Result result = commandExecutor.run(
                Arrays.asList("/bin/bash", "-lc", command),
                null,
                Duration.ofSeconds(15)
        );
        if (result.getExitCode() != 0) {
            log.warn("Disconnect command failed for cn={}, stderr={}", certCn, result.getStderr());
        }
    }

    // 判断当前状态。
    private void issueByEasyRsa(String certCn) {
        CommandExecutor.Result result = commandExecutor.run(
                Arrays.asList("./easyrsa", "--batch", "build-client-full", certCn, "nopass"),
                appProperties.getVpn().getEasyRsaDir(),
                Duration.ofMinutes(1)
        );
        result.ensureSuccess();
    }

    // 删除或失效目标数据。
    private void revokeByEasyRsa(String certCn) {
        Path certPath = Paths.get(appProperties.getVpn().getPkiDir())
                .resolve("issued")
                .resolve(certCn + ".crt");
        if (!Files.exists(certPath)) {
            log.warn("Certificate not found for revoke cn={}, path={}", certCn, certPath);
            return;
        }

        CommandExecutor.Result revokeResult = commandExecutor.run(
                Arrays.asList("./easyrsa", "--batch", "revoke", certCn),
                appProperties.getVpn().getEasyRsaDir(),
                Duration.ofMinutes(1)
        );
        revokeResult.ensureSuccess();
    }

    // 处理当前业务逻辑。
    private void regenerateAndSyncCrl() {
        CommandExecutor.Result crlResult = commandExecutor.run(
                Arrays.asList("./easyrsa", "gen-crl"),
                appProperties.getVpn().getEasyRsaDir(),
                Duration.ofMinutes(1)
        );
        crlResult.ensureSuccess();

        Path sourceCrl = Paths.get(appProperties.getVpn().getPkiDir()).resolve("crl.pem");
        Path targetCrl = Paths.get(appProperties.getVpn().getOpenvpnDir()).resolve("crl.pem");
        try {
            if (!Files.exists(targetCrl)) {
                throw new IllegalStateException("OpenVPN CRL file does not exist: " + targetCrl);
            }
            try (OutputStream out = Files.newOutputStream(targetCrl, StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING)) {
                Files.copy(sourceCrl, out);
            }
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to sync CRL to OpenVPN directory", ex);
        }
    }

    // 处理当前业务逻辑。
    private String readSerialNo(String certCn) {
        Path certPath = Paths.get(appProperties.getVpn().getPkiDir())
                .resolve("issued")
                .resolve(certCn + ".crt");
        CommandExecutor.Result serial = commandExecutor.run(
                Arrays.asList("openssl", "x509", "-in", certPath.toString(), "-noout", "-serial"),
                null,
                Duration.ofSeconds(10)
        );
        serial.ensureSuccess();
        String line = serial.getStdout().trim();
        if (line.startsWith("serial=")) {
            return line.substring("serial=".length());
        }
        return generateSerialNo();
    }

    // 处理当前业务逻辑。
    private Path resolveTlsCryptPath() {
        String configured = appProperties.getVpn().getTlsCryptKeyPath();
        if (configured != null && !configured.trim().isEmpty()) {
            return Paths.get(configured);
        }

        Path openvpnDir = Paths.get(appProperties.getVpn().getOpenvpnDir());
        Path tlsCrypt = openvpnDir.resolve("tls-crypt.key");
        if (Files.exists(tlsCrypt)) {
            return tlsCrypt;
        }
        return openvpnDir.resolve("tc.key");
    }

    // 处理当前业务逻辑。
    private String readText(Path path) {
        try {
            byte[] bytes = Files.readAllBytes(path);
            return new String(bytes, java.nio.charset.StandardCharsets.UTF_8).trim();
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to read file: " + path, ex);
        }
    }

    // 处理当前业务逻辑。
    private String baseClientHeader() {
        String remote = appProperties.getVpn().getServerHost() + " " + appProperties.getVpn().getServerPort();
        return "client\n" +
                "dev tun\n" +
                "proto " + appProperties.getVpn().getProtocol() + "\n" +
                "remote " + remote + "\n" +
                "resolv-retry infinite\n" +
                "nobind\n" +
                "persist-key\n" +
                "persist-tun\n" +
                "remote-cert-tls server\n" +
                "auth SHA512\n" +
                "ignore-unknown-option block-outside-dns\n" +
                "verb 3\n";
    }

    // 组装并生成结果。
    private String renderMock(VpnProfile profile) {
        return baseClientHeader() +
                "<ca>\n" +
                "-----BEGIN CERTIFICATE-----\nMOCK-CA\n-----END CERTIFICATE-----\n" +
                "</ca>\n" +
                "<cert>\n" +
                "# profile=" + profile.getId() + " cn=" + profile.getCertCn() + "\n" +
                "-----BEGIN CERTIFICATE-----\nMOCK-CLIENT-CERT\n-----END CERTIFICATE-----\n" +
                "</cert>\n" +
                "<key>\n" +
                "-----BEGIN PRIVATE KEY-----\nMOCK-CLIENT-KEY\n-----END PRIVATE KEY-----\n" +
                "</key>\n" +
                "<tls-crypt>\n# mock tls-crypt key\n</tls-crypt>\n";
    }

    // 创建并返回处理结果。
    private String generateSerialNo() {
        return UUID.randomUUID().toString().replace("-", "").toUpperCase();
    }

    // 组装并生成结果。
    private String buildCn(VpnUser user) {
        return "u-" + user.getUsername().replaceAll("[^a-zA-Z0-9._-]", "") + "-" + Instant.now().toEpochMilli();
    }
}
