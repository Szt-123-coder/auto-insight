package com.autoinsight.infra;

/** Redis key 统一管理，避免散落在各处的魔法字符串 */
public final class CacheKeys {
    private CacheKeys() {
    }

    /** 用户会话列表第一页缓存 */
    public static String conversationList(Long userId) {
        return "conv:list:" + userId;
    }

    /** 自然语言查询结果缓存，hash 为问题的 MD5 */
    public static String insightResult(String questionHash) {
        return "insight:result:" + questionHash;
    }

    /** 表结构描述缓存（喂给大模型的 schema） */
    public static final String SCHEMA_DESC = "insight:schema";
}
