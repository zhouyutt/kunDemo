package global.kun.sdk;

/**
 * Signs canonical request bytes with the merchant private key (e.g. SHA256withRSA).
 */
public interface KunSigner {
  String signToBase64(byte[] canonicalBytes) throws Exception;
  String algorithm();
}
