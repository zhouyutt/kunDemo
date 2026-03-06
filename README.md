# Kun API Demo (Java)

本项目为多模块结构：

- **kun-api-sdk**：加签与请求封装的 SDK，可单独打成 JAR，供其他项目依赖；使用方只需传入 **App-Key**、**Customer-No** 及私钥等参数即可调用 Kun 开放 API。
- **kun-api-demo**：基于 SDK 的示例与脚本（子商户注册、账户余额查询等）。

## 要求

- JDK 17+
- （可选）本机 Maven

## 构建 SDK JAR

在项目根目录执行：

```bash
./mvnw -q clean install -pl kun-api-sdk
```

生成的 JAR：`kun-api-sdk/target/kun-api-sdk-0.1.0.jar`。其他项目可通过 Maven/Gradle 依赖 `global.kun:kun-api-sdk:0.1.0` 使用（需先执行 `./mvnw install -pl kun-api-sdk` 安装到本地仓库）。

SDK 使用方式见 **kun-api-sdk/README.md**（Builder 传 App-Key、Customer-No、私钥、baseUrl、apiVersion，或 `KunClient.fromEnv()` 从环境变量加载）。

## 运行 Demo

1) 配置环境变量（推荐复制并编辑 `env.sh`）：

```bash
cp env.example.sh env.sh
# 编辑 env.sh，填入 KUN_APP_KEY、KUN_CUSTOMER_NO、KUN_PRIVATE_KEY_PATH 等
source env.sh
```

2) 执行示例脚本或命令行：

```bash
chmod +x ./mvnw

# 子商户注册
./api-sub-merchant-register.sh

# 资金账户余额查询
./api-account-balance-query.sh
```

或手动指定方法、路径与 body：

```bash
./mvnw -q exec:java -pl kun-api-demo -Dexec.args="POST /rest/v2.0/customer/register {\"email\":\"a@b.com\",\"requestNo\":\"REQ-1\"}"
```

Demo 内部通过 `KunClient.fromEnv()` 加载环境变量并调用 SDK 发起请求。
