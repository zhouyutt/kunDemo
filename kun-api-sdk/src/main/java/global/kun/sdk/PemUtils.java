package global.kun.sdk;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Base64;

final class PemUtils {
  private PemUtils() {}

  static PrivateKey loadPkcs8PrivateKey(String pemOrNull, String pathOrNull) throws Exception {
    String pem;
    if (pemOrNull != null && !pemOrNull.trim().isEmpty()) {
      pem = pemOrNull.trim();
    } else if (pathOrNull != null && !pathOrNull.trim().isEmpty()) {
      pem = Files.readString(Path.of(pathOrNull.trim()), StandardCharsets.UTF_8);
    } else {
      throw new IllegalArgumentException("Either privateKeyPem or privateKeyPath must be set");
    }
    return parsePkcs8Pem(pem);
  }

  private static PrivateKey parsePkcs8Pem(String pem) throws Exception {
    String normalized = pem
        .replace("\r", "")
        .replace("-----BEGIN PRIVATE KEY-----", "")
        .replace("-----END PRIVATE KEY-----", "")
        .replaceAll("\\s+", "");

    byte[] der = Base64.getDecoder().decode(normalized);
    PKCS8EncodedKeySpec spec = new PKCS8EncodedKeySpec(der);
    return KeyFactory.getInstance("RSA").generatePrivate(spec);
  }
}
