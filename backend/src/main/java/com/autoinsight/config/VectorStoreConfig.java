package com.autoinsight.config;

import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.redis.RedisVectorStore;
import org.springframework.ai.vectorstore.redis.RedisVectorStore.MetadataField;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import redis.clients.jedis.JedisPooled;

/**
 * RAG 向量库：复用项目已有的 Redis（需 Redis Stack，内置 RediSearch 向量索引）。
 * 一个 Redis 同时承担：缓存 / 限流 / 向量检索，部署更简单。
 * <p>
 * 这里手动构建而不用 starter 自动配置，便于控制索引名、前缀和可过滤的元数据字段。
 */
@Configuration
public class VectorStoreConfig {

    @Bean(destroyMethod = "close")
    public JedisPooled jedisPooled(@Value("${spring.data.redis.host}") String host,
                                   @Value("${spring.data.redis.port}") int port) {
        return new JedisPooled(host, port);
    }

    @Bean
    public VectorStore vectorStore(JedisPooled jedis, EmbeddingModel embeddingModel, AppProperties props,
                                   @Value("${spring.ai.openai.embedding.options.dimensions}") int dimensions) {
        return RedisVectorStore.builder(jedis, new FixedDimensionEmbeddingModel(embeddingModel, dimensions))
                .indexName(props.knowledge().indexName())
                .prefix(props.knowledge().prefix())
                // 声明为 tag/text 字段后才能在检索时按元数据过滤，删除文档时也要用到 docId
                .metadataFields(
                        MetadataField.tag("docId"),
                        MetadataField.text("title"))
                .initializeSchema(true)
                .build();
    }

    /**
     * 向量库建索引时要知道向量维度。OpenAI 协议的 EmbeddingModel 对非 OpenAI 官方模型
     * 会在启动时真实调用一次接口来"探测"维度——Key 没配好或网络不通时应用直接起不来。
     * 这里用配置里的维度直接返回，把外部依赖从启动阶段移走。
     */
    static class FixedDimensionEmbeddingModel implements EmbeddingModel {
        private final EmbeddingModel delegate;
        private final int dimensions;

        FixedDimensionEmbeddingModel(EmbeddingModel delegate, int dimensions) {
            this.delegate = delegate;
            this.dimensions = dimensions;
        }

        @Override
        public EmbeddingResponse call(EmbeddingRequest request) {
            return delegate.call(request);
        }

        @Override
        public float[] embed(Document document) {
            return delegate.embed(document);
        }

        @Override
        public int dimensions() {
            return dimensions;
        }
    }
}
