package com.tablet.community.core

/**
 * 真实支付接入前的就绪状态说明。
 * V1 内测版仅实现了本地“测试充值 / 测试支付 / 测试结算”，不加载任何支付 SDK，也不发起网络请求。
 */
object PaymentReadiness {
    const val REAL_PAYMENT_ENABLED: Boolean = false

    val missingMerchantParams: List<String> = listOf(
        "商户号 / merchantId 与应用 AppID",
        "API 密钥、商户证书与证书序列号",
        "支付 SDK 依赖与渠道初始化参数",
        "下单接口、异步回调 notifyUrl 与验签服务",
        "退款、对账与订单幂等服务",
        "真实商品 / 充值档位在商户后台的映射"
    )

    const val NOTICE: String =
        "当前为内测测试支付：瓜子充值、原创资源购买与悬赏结算全部在本机模拟入账，不会产生真实扣款、真实收入或真实文件交付。接入真实支付前需完成商户参数配置、服务端签名与回调验签。"
}
