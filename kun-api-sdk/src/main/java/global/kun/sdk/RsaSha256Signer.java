package global.kun.sdk;

import java.nio.charset.StandardCharsets;
import java.security.PrivateKey;
import java.security.Signature;
import java.util.Base64;

final class RsaSha256Signer implements KunSigner {
  private final PrivateKey privateKey;

  RsaSha256Signer(PrivateKey privateKey) {
    this.privateKey = privateKey;
  }

  @Override
  public String signToBase64(byte[] canonicalBytes) throws Exception {
    Signature sig = Signature.getInstance("SHA256withRSA");
    sig.initSign(privateKey);
    sig.update(canonicalBytes);
    return Base64.getEncoder().encodeToString(sig.sign());
  }

  @Override
  public String algorithm() {
    return "RSA-SHA256";
  }
}
