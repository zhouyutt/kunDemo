package global.kun.demo;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import global.kun.sdk.KunClient;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;

public final class Main {
  private static final ObjectMapper OM = new ObjectMapper();

  public static void main(String[] args) throws Exception {
    if (args.length == 0 || "--help".equals(args[0]) || "-h".equals(args[0])) {
      System.out.println("""
          Kun API Demo (uses kun-api-sdk)

          Usage:
            ./mvnw -q exec:java -pl kun-api-demo -Dexec.args="GET /path"
            ./mvnw -q exec:java -pl kun-api-demo -Dexec.args="POST /path {\\\"key\\\":\\\"value\\\"}"
            (body from file: set env KUN_BODY_FILE=/path/to/body.json)

          Environment (or use KunClient.builder().appKey(...).customerNo(...)...):
            KUN_APP_KEY, KUN_CUSTOMER_NO, KUN_PRIVATE_KEY_PEM or KUN_PRIVATE_KEY_PATH
            KUN_ENV (sandbox|prod) or KUN_API_BASE_URL, KUN_API_VERSION
          """);
      return;
    }

    if (args.length < 2) {
      throw new IllegalArgumentException("Need: <METHOD> <PATH> [JSON_BODY]");
    }

    String method = args[0].trim().toUpperCase();
    String path = args[1].trim();
    KunClient client = KunClient.fromEnv();
    String resp;

    String bodyFile = System.getenv("KUN_BODY_FILE");
    if (bodyFile != null && !bodyFile.isEmpty()) {
      Path p = Path.of(bodyFile.trim());
      if (Files.exists(p) && Files.isRegularFile(p)) {
        String rawJson = Files.readString(p);
        if (!rawJson.contains("enterpriseInfo") || !rawJson.contains("directorInfo") || !rawJson.contains("shareholdersInfo")) {
          System.err.println("[ERROR] Body file missing required keys (enterpriseInfo/directorInfo/shareholdersInfo). First 400 chars:");
          System.err.println(rawJson.length() > 400 ? rawJson.substring(0, 400) + "..." : rawJson);
          throw new IllegalStateException("Invalid body: required keys not found");
        }
        // 调试：把即将发送的 body 写入 payloads/.last-sent-body.json 便于比对
        try {
          Path debugPath = p.getParent().resolve(".last-sent-body.json");
          Files.writeString(debugPath, rawJson);
          System.err.println("[DEBUG] Written body to " + debugPath + " (" + rawJson.length() + " chars)");
        } catch (Exception ignored) { }
        resp = client.callWithRawBody(method, path, rawJson);
      } else {
        resp = client.call(method, path, null);
      }
    } else if (args.length >= 3) {
      String bodyArg = String.join(" ", Arrays.copyOfRange(args, 2, args.length)).trim();
      if (!bodyArg.isEmpty()) {
        Path asPath = Path.of(bodyArg);
        if (Files.exists(asPath) && Files.isRegularFile(asPath)) {
          resp = client.callWithRawBody(method, path, Files.readString(asPath));
        } else {
          Map<String, Object> body = OM.readValue(bodyArg, new TypeReference<Map<String, Object>>() {});
          resp = client.call(method, path, body);
        }
      } else {
        resp = client.call(method, path, null);
      }
    } else {
      resp = client.call(method, path, null);
    }
    System.out.println(resp);
  }
}
