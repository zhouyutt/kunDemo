package global.kun.sdk;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

import java.nio.charset.StandardCharsets;
import java.security.PrivateKey;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Kun API client: loads JAR, pass App-Key and Customer-No (and private key, base URL).
 * Handles signing and HTTP for Kun Open API.
 *
 * <pre>
 * KunClient client = KunClient.builder()
 *     .appKey("app_10024784")
 *     .customerNo("10024784")
 *     .privateKeyPath("/path/to/private_key.pem")
 *     .baseUrl("https://sandbox.kun.global")
 *     .apiVersion("2")
 *     .build();
 * String resp = client.post("/rest/v2.0/customer/register", Map.of("email", "a@b.com", "requestNo", "REQ-1"));
 * </pre>
 */
public final class KunClient {
  private static final MediaType JSON = MediaType.get("application/json");

  private final String baseUrl;
  private final String appKey;
  private final String customerNo;
  private final String apiVersion;
  private final KunSigner signer;
  private final OkHttpClient http;
  private final ObjectMapper om;

  private KunClient(Builder b) throws Exception {
    this.baseUrl = Objects.requireNonNull(b.baseUrl, "baseUrl");
    this.appKey = Objects.requireNonNull(b.appKey, "appKey");
    this.customerNo = Objects.requireNonNull(b.customerNo, "customerNo");
    this.apiVersion = b.apiVersion != null && !b.apiVersion.isEmpty() ? b.apiVersion : "2";
    PrivateKey key = PemUtils.loadPkcs8PrivateKey(b.privateKeyPem, b.privateKeyPath);
    this.signer = new RsaSha256Signer(key);
    this.http = new OkHttpClient();
    this.om = new ObjectMapper().registerModule(new JavaTimeModule());
  }

  public static Builder builder() {
    return new Builder();
  }

  /**
   * Build client from environment variables:
   * KUN_APP_KEY, KUN_CUSTOMER_NO, KUN_PRIVATE_KEY_PEM or KUN_PRIVATE_KEY_PATH,
   * KUN_API_BASE_URL or KUN_ENV (sandbox|prod), KUN_API_VERSION (optional).
   */
  public static KunClient fromEnv() throws Exception {
    String appKey = envOrThrow("KUN_APP_KEY");
    String customerNo = envOrThrow("KUN_CUSTOMER_NO");
    String pem = System.getenv("KUN_PRIVATE_KEY_PEM");
    String path = System.getenv("KUN_PRIVATE_KEY_PATH");
    String baseUrl = System.getenv("KUN_API_BASE_URL");
    if (baseUrl == null || baseUrl.trim().isEmpty()) {
      String env = System.getenv("KUN_ENV");
      baseUrl = "prod".equalsIgnoreCase(env != null ? env.trim() : "")
          ? "https://openapi.kun.global"
          : "https://sandbox.kun.global";
    } else {
      baseUrl = baseUrl.trim();
    }
    String apiVersion = System.getenv("KUN_API_VERSION");
    if (apiVersion != null) apiVersion = apiVersion.trim();
    if (apiVersion == null || apiVersion.isEmpty()) apiVersion = "2";

    return builder()
        .appKey(appKey)
        .customerNo(customerNo)
        .privateKeyPem(pem)
        .privateKeyPath(path)
        .baseUrl(baseUrl)
        .apiVersion(apiVersion)
        .build();
  }

  private static String envOrThrow(String key) {
    String v = System.getenv(key);
    if (v == null || v.trim().isEmpty())
      throw new IllegalStateException("Missing env: " + key);
    return v.trim();
  }

  public String post(String path, Map<String, Object> body) throws Exception {
    return call("POST", path, body);
  }

  public String get(String path) throws Exception {
    return call("GET", path, null);
  }

  /**
   * Call API with raw JSON body string (e.g. from file). Use this when body has nested
   * enterpriseInfo/directorInfo/shareholdersInfo so the exact JSON is sent without re-serialization.
   */
  public String callWithRawBody(String method, String path, String jsonBody) throws Exception {
    return callInternal(method, path, jsonBody != null && !jsonBody.isEmpty() ? jsonBody : null);
  }

  public String call(String method, String path, Map<String, Object> body) throws Exception {
    String jsonBody = body == null ? null : om.writeValueAsString(body);
    return callInternal(method, path, jsonBody);
  }

  private String callInternal(String method, String path, String jsonBody) throws Exception {
    String url = joinUrl(baseUrl, path);
    String timestamp = String.valueOf(Instant.now().toEpochMilli());
    String sign = buildSign(jsonBody, timestamp);

    RequestBody reqBody = ("POST".equalsIgnoreCase(method) || "PUT".equalsIgnoreCase(method) || "PATCH".equalsIgnoreCase(method))
        ? RequestBody.create(
            (jsonBody != null ? jsonBody : "").getBytes(StandardCharsets.UTF_8),
            JSON)
        : null;

    Request req = new Request.Builder()
        .url(url)
        .method(method.toUpperCase(), reqBody)
        .addHeader("Sign", sign)
        .addHeader("Timestamp", timestamp)
        .addHeader("App-Key", appKey)
        .addHeader("Customer-No", customerNo)
        .addHeader("Api-Version", apiVersion)
        .addHeader("Content-Type", "application/json")
        .build();

    try (Response resp = http.newCall(req).execute()) {
      String respBody = resp.body() == null ? "" : resp.body().string();
      if (!resp.isSuccessful()) {
        return om.writeValueAsString(Map.of("httpStatus", resp.code(), "httpMessage", resp.message(), "body", respBody));
      }
      return respBody;
    }
  }

  private String buildSign(String body, String timestamp) throws Exception {
    Map<String, String> map = new HashMap<>();
    if (body != null && !body.isEmpty()) {
      try {
        String normalized = body.trim();
        if (normalized.startsWith("{") && normalized.endsWith("}")) {
          if (!normalized.contains("\"")) {
            String inner = normalized.substring(1, normalized.length() - 1);
            for (String part : inner.split(",")) {
              String[] kv = part.split(":", 2);
              if (kv.length == 2) {
                String k = kv[0].trim();
                String v = kv[1].trim();
                if (!k.isEmpty()) map.put(k, v);
              }
            }
          } else {
            Map<String, Object> parsed = om.readValue(normalized, new TypeReference<Map<String, Object>>() {});
            for (Map.Entry<String, Object> e : parsed.entrySet()) {
              Object v = e.getValue();
              String str = (v == null) ? "" : (v instanceof Map || v instanceof Iterable) ? om.writeValueAsString(v) : String.valueOf(v);
              map.put(e.getKey(), str);
            }
          }
        }
      } catch (Exception ignored) {
      }
    }
    map.put("customerNo", customerNo == null ? "" : customerNo);
    map.put("timestamp", timestamp == null ? "" : timestamp);

    Map<String, String> sorted = new TreeMap<>(map);
    StringBuilder sb = new StringBuilder();
    for (Map.Entry<String, String> e : sorted.entrySet()) {
      if (e.getValue() != null) {
        if (sb.length() > 0) sb.append("&");
        sb.append(e.getKey()).append("=").append(e.getValue());
      }
    }
    byte[] canonical = sb.toString().getBytes(StandardCharsets.UTF_8);
    return signer.signToBase64(canonical);
  }

  private static String joinUrl(String base, String path) {
    String b = base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
    String p = path.startsWith("/") ? path : "/" + path;
    return b + p;
  }

  public static final class Builder {
    private String appKey;
    private String customerNo;
    private String privateKeyPem;
    private String privateKeyPath;
    private String baseUrl;
    private String apiVersion;

    public Builder appKey(String appKey) {
      this.appKey = appKey;
      return this;
    }

    public Builder customerNo(String customerNo) {
      this.customerNo = customerNo;
      return this;
    }

    public Builder privateKeyPem(String privateKeyPem) {
      this.privateKeyPem = privateKeyPem;
      return this;
    }

    public Builder privateKeyPath(String privateKeyPath) {
      this.privateKeyPath = privateKeyPath;
      return this;
    }

    public Builder baseUrl(String baseUrl) {
      this.baseUrl = baseUrl;
      return this;
    }

    public Builder apiVersion(String apiVersion) {
      this.apiVersion = apiVersion;
      return this;
    }

    public KunClient build() throws Exception {
      return new KunClient(this);
    }
  }
}
