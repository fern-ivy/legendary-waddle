# =====================================================
# RabbitMQ 延迟插件说明
# =====================================================
# 需将 rabbitmq_delayed_message_exchange-3.12.0.ez 下载到本目录。
# 下载地址（官方 GitHub Release）：
#   https://github.com/rabbitmq/rabbitmq-delayed-message-exchange/releases
#
# 选择与 RabbitMQ 3.12 匹配的版本，例如：
#   rabbitmq_delayed_message_exchange-3.12.0.ez
#
# docker-compose 会把本目录的 .ez 文件挂载到容器插件目录，
# 并通过 enabled_plugins 启用 x-delayed-message 类型。
#
# 验证点：登录 RabbitMQ 管理页 (http://localhost:15672)，
# Exchange 类型下拉应出现 x-delayed-message。
