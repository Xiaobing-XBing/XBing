// SPDX-License-Identifier: GPL-3.0-or-later

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.Key;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.cert.Certificate;
import java.security.cert.X509Certificate;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * 离线生成并签名 XBing 更新清单。
 *
 * 构建签名 APK 后运行；它只读取签名密钥、签名清单并写本地文件，不上传任何内容。
 * 签名密钥与构建 APK 使用同一组环境变量，密码不会写入清单、签名文件或日志。
 */
public final class UpdateManifestTool {
    private static final String MANIFEST_NAME = "update-manifest.json";
    private static final String SIGNATURE_NAME = "update-manifest.json.sig";
    private static final int MAX_MANIFEST_BYTES = 256 * 1024;
    private static final Set<String> OPTIONS =
        Set.of("apk", "version-name", "version-code", "notes-file", "out-dir");

    public static void main(String[] args) {
        if (args.length == 1 && "--help".equals(args[0])) {
            printUsage();
            return;
        }
        try {
            run(parseOptions(args));
        } catch (Exception failure) {
            String message = failure.getMessage();
            System.err.println("生成更新清单失败：" + (message == null ? failure.getClass().getSimpleName() : message));
            System.exit(1);
        }
    }

    private static void run(Map<String, String> options) throws Exception {
        Path apk = Path.of(value(options, "apk")).toAbsolutePath().normalize();
        if (!Files.isRegularFile(apk)) throw new IllegalArgumentException("APK 不存在：" + apk);
        String apkFile = apk.getFileName().toString();
        if (!apkFile.matches("[0-9A-Za-z][0-9A-Za-z._+\\-]*\\.apk") || apkFile.contains("..")) {
            throw new IllegalArgumentException("APK 文件名不合法：" + apkFile);
        }

        String versionName = value(options, "version-name");
        if (!versionName.matches("[0-9A-Za-z][0-9A-Za-z._+-]*")
            || versionName.toLowerCase(java.util.Locale.ROOT).startsWith("v")) {
            throw new IllegalArgumentException("version-name 不合法：" + versionName);
        }
        int versionCode;
        try {
            versionCode = Integer.parseInt(value(options, "version-code"));
        } catch (NumberFormatException failure) {
            throw new IllegalArgumentException("version-code 必须是正整数");
        }
        if (versionCode <= 0) throw new IllegalArgumentException("version-code 必须是正整数");

        Path notesPath = Path.of(value(options, "notes-file")).toAbsolutePath().normalize();
        if (!Files.isRegularFile(notesPath)) throw new IllegalArgumentException("更新说明文件不存在：" + notesPath);
        String releaseNotes = Files.readString(notesPath, StandardCharsets.UTF_8);
        String apkSha256 = sha256Hex(Files.newInputStream(apk));

        String storeFile = requiredEnv("ETA_RELEASE_STORE_FILE");
        String storePassword = requiredEnv("ETA_RELEASE_STORE_PASSWORD");
        String keyPassword = requiredEnv("ETA_RELEASE_KEY_PASSWORD");
        String keyAlias = System.getenv("ETA_RELEASE_KEY_ALIAS");
        if (keyAlias == null || keyAlias.isBlank()) keyAlias = "xiaobing";

        KeyStore keyStore = KeyStore.getInstance("PKCS12");
        Path keystorePath = Path.of(storeFile).toAbsolutePath().normalize();
        try (InputStream input = Files.newInputStream(keystorePath)) {
            keyStore.load(input, storePassword.toCharArray());
        }
        Key key = keyStore.getKey(keyAlias, keyPassword.toCharArray());
        if (!(key instanceof PrivateKey privateKey)) {
            throw new IllegalArgumentException("签名密钥条目不是私钥：" + keyAlias);
        }
        Certificate certificate = keyStore.getCertificate(keyAlias);
        if (!(certificate instanceof X509Certificate x509Certificate)) {
            throw new IllegalArgumentException("找不到签名证书：" + keyAlias);
        }
        String signerSha256 = sha256Hex(x509Certificate.getEncoded());
        String signatureAlgorithm = signatureAlgorithm(privateKey.getAlgorithm());

        String manifest = "{\n"
            + "  \"schemaVersion\": 1,\n"
            + "  \"versionName\": " + jsonString(versionName) + ",\n"
            + "  \"versionCode\": " + versionCode + ",\n"
            + "  \"apkFile\": " + jsonString(apkFile) + ",\n"
            + "  \"apkSha256\": " + jsonString(apkSha256) + ",\n"
            + "  \"signerSha256\": " + jsonString(signerSha256) + ",\n"
            + "  \"releaseNotes\": " + jsonString(releaseNotes) + "\n"
            + "}\n";
        byte[] manifestBytes = manifest.getBytes(StandardCharsets.UTF_8);
        if (manifestBytes.length > MAX_MANIFEST_BYTES) {
            throw new IllegalArgumentException("更新说明过长，生成的清单超过 256 KiB");
        }

        Signature signer = Signature.getInstance(signatureAlgorithm);
        signer.initSign(privateKey);
        signer.update(manifestBytes);
        String signatureBase64 = Base64.getEncoder().encodeToString(signer.sign());

        Path outDir = options.containsKey("out-dir")
            ? Path.of(options.get("out-dir")).toAbsolutePath().normalize()
            : apk.getParent();
        Files.createDirectories(outDir);
        Path manifestPath = outDir.resolve(MANIFEST_NAME);
        Path signaturePath = outDir.resolve(SIGNATURE_NAME);
        Files.write(manifestPath, manifestBytes);
        Files.writeString(signaturePath, signatureBase64 + "\n", StandardCharsets.UTF_8);

        System.out.println("已生成更新清单：" + manifestPath);
        System.out.println("已生成清单签名：" + signaturePath);
        System.out.println("APK SHA-256：" + apkSha256);
        System.out.println("签名证书 SHA-256：" + signerSha256);
    }

    private static String signatureAlgorithm(String keyAlgorithm) {
        return switch (keyAlgorithm.toUpperCase(java.util.Locale.ROOT)) {
            case "RSA" -> "SHA256withRSA";
            case "EC" -> "SHA256withECDSA";
            default -> throw new IllegalArgumentException("不支持的签名密钥类型：" + keyAlgorithm);
        };
    }

    private static Map<String, String> parseOptions(String[] args) {
        Map<String, String> options = new HashMap<>();
        for (int index = 0; index < args.length; index++) {
            String option = args[index];
            if (!option.startsWith("--") || option.length() == 2) {
                throw new IllegalArgumentException("无法识别的参数：" + option);
            }
            String name = option.substring(2);
            if (!OPTIONS.contains(name)) throw new IllegalArgumentException("未知参数：" + option);
            if (index + 1 >= args.length) throw new IllegalArgumentException("参数缺少值：" + option);
            if (options.put(name, args[++index]) != null) {
                throw new IllegalArgumentException("参数重复：" + option);
            }
        }
        return options;
    }

    private static String value(Map<String, String> options, String name) {
        String value = options.get(name);
        if (value == null || value.isBlank()) throw new IllegalArgumentException("缺少参数：--" + name);
        return value;
    }

    private static String requiredEnv(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) throw new IllegalArgumentException("缺少环境变量：" + name);
        return value;
    }

    private static String sha256Hex(InputStream input) throws Exception {
        try (input) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[8192];
            int read;
            while ((read = input.read(buffer)) >= 0) digest.update(buffer, 0, read);
            return hex(digest.digest());
        }
    }

    private static String sha256Hex(byte[] bytes) throws Exception {
        return hex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }

    private static String hex(byte[] bytes) {
        StringBuilder result = new StringBuilder(bytes.length * 2);
        for (byte value : bytes) result.append(String.format("%02x", value));
        return result.toString();
    }

    private static String jsonString(String value) {
        StringBuilder result = new StringBuilder(value.length() + 16).append('"');
        for (int index = 0; index < value.length(); index++) {
            char character = value.charAt(index);
            switch (character) {
                case '"' -> result.append("\\\"");
                case '\\' -> result.append("\\\\");
                case '\b' -> result.append("\\b");
                case '\f' -> result.append("\\f");
                case '\n' -> result.append("\\n");
                case '\r' -> result.append("\\r");
                case '\t' -> result.append("\\t");
                default -> {
                    if (character < 0x20) result.append(String.format("\\u%04x", (int) character));
                    else result.append(character);
                }
            }
        }
        return result.append('"').toString();
    }

    private static void printUsage() {
        System.out.println("用法：java scripts/release/UpdateManifestTool.java \\");
        System.out.println("  --apk <签名后的 APK 路径> \\");
        System.out.println("  --version-name <例如 0.0.12> \\");
        System.out.println("  --version-code <整数> \\");
        System.out.println("  --notes-file <更新说明 Markdown 文件> \\");
        System.out.println("  [--out-dir <输出目录，默认与 APK 同目录>]");
        System.out.println();
        System.out.println("从环境变量读取 ETA_RELEASE_STORE_FILE、ETA_RELEASE_STORE_PASSWORD、");
        System.out.println("ETA_RELEASE_KEY_ALIAS（默认 xiaobing）、ETA_RELEASE_KEY_PASSWORD。");
        System.out.println("只生成本地清单和签名，不上传 APK 或签名密钥。");
    }
}
