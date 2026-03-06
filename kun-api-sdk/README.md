# kun-api-sdk

加签与请求封装 SDK，打成独立 JAR，使用方只需传入 **App-Key**、**Customer-No** 以及私钥等参数即可调用 Kun 开放 API。

## 构建 JAR

在项目根目录执行：

```bash
./mvnw -q clean install -pl kun-api-sdk
```

生成的 JAR 位于：`kun-api-sdk/target/kun-api-sdk-0.1.0.jar`。

## 依赖

本模块依赖 OkHttp、Jackson，使用方需在各自项目中声明（或通过传递依赖引入）：

- `com.squareup.okhttp3:okhttp`
- `com.fasterxml.jackson.core:jackson-databind`
- `com.fasterxml.jackson.datatype:jackson-datatype-jsr310`

## 使用方式

### 1. 依赖 SDK

**Maven：**

```xml
<dependency>
  <groupId>global.kun</groupId>
  <artifactId>kun-api-sdk</artifactId>
  <version>0.1.0</version>
</dependency>
```

**Gradle：**

```groovy
implementation 'global.kun:kun-api-sdk:0.1.0'
```

若未发布到仓库，可先本地安装：在 KunDemo 根目录执行 `./mvnw -q install -pl kun-api-sdk`，再在业务项目中引用上述坐标。

### 2. 构造客户端并传参（App-Key、Customer-No）

```java
import global.kun.sdk.KunClient;

import java.util.Map;

// 方式一：Builder 显式传参
KunClient client = KunClient.builder()
    .appKey("app_10024784")
    .customerNo("10024784")
    .privateKeyPath("/path/to/private_key.pem")
    // 或 .privateKeyPem("MIIEvgIBADANBgkq...") 
    .baseUrl("https://sandbox.kun.global")
    .apiVersion("2")
    .build();

// 方式二：从环境变量加载（KUN_APP_KEY, KUN_CUSTOMER_NO, KUN_PRIVATE_KEY_PEM 或 KUN_PRIVATE_KEY_PATH, KUN_ENV 或 KUN_API_BASE_URL, KUN_API_VERSION）
KunClient client = KunClient.fromEnv();

// 发起请求
Map<String, Object> body = Map.of(
    "email", "demo@example.com",
    "requestNo", "REQ-001"
);
String resp = client.post("/rest/v2.0/customer/register", body);

// GET 请求（无 body）
String result = client.get("/rest/v2.0/xxx");
```

签名逻辑在 SDK 内部完成（业务参数 + customerNo + timestamp 按字母序拼接后 RSA-SHA256 签名），无需业务方处理。
