#!/usr/bin/env sh
# 极简 gradlew：委托给环境里的 gradle（CI 由 setup-gradle 提供）
set -e
exec gradle "$@"
