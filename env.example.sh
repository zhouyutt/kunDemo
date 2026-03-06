#!/usr/bin/env bash

##
## Kun API Demo 环境变量示例
## 使用方式：
##   1) 复制本文件：
##        cp env.example.sh env.sh
##   2) 编辑 env.sh，按需要修改为自己的信息
##   3) 每次运行 Demo 前：
##        source env.sh
##

##
## 基础环境
##

# sandbox 或 prod（默认 sandbox）
export KUN_ENV="sandbox"

# 如果希望显式覆盖域名，可以打开下面一行：
# export KUN_API_BASE_URL="https://sandbox.kun.global"

##
## 账号信息
##

# 示例 appKey / customerNo（请根据实际账号修改）
export KUN_APP_KEY="app_xxx"
export KUN_CUSTOMER_NO="100xxxxx"
export KUN_API_VERSION="2"

##
## 私钥配置
##

# 私钥不要提交到仓库。建议放到本机路径，并在 env.sh 中配置该绝对路径。
# 例如：
# export KUN_PRIVATE_KEY_PATH="/absolute/path/to/private_key_pkcs8.pem"

# 如果你更喜欢直接写内容，也可以改为：
# export KUN_PRIVATE_KEY_PEM="MIIEvgIBADANBgkq..."

