package com.autoinsight.knowledge.service;

import com.autoinsight.knowledge.entity.KbDocument;
import com.autoinsight.knowledge.mapper.KbDocumentMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.TextReader;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 文档入库：解析 → 切片 → 向量化 → 写入 Redis 向量库。
 * <p>
 * 向量化要调用外部 embedding 接口，大文档耗时可达数十秒，所以放到独立线程池异步执行，
 * 上传接口立即返回，前端轮询文档状态。注意 @Async 必须放在单独的 Bean 上，
 * 同类内部调用不会经过代理，异步会失效。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentIngestService {

    private final VectorStore vectorStore;
    private final KbDocumentMapper documentMapper;

    /** chunkSize 按 token 计；中文约 1 字 ≈ 1~2 token，500 token 大约一段完整的排查步骤 */
    private final TokenTextSplitter splitter = TokenTextSplitter.builder()
            .withChunkSize(500)
            .withMinChunkSizeChars(100)
            .withKeepSeparator(true)
            .build();

    @Async("bizExecutor")
    public void ingest(KbDocument doc, byte[] content) {
        try {
            List<Document> raw = read(doc.getFileName(), content);
            List<Document> chunks = splitter.apply(raw);
            // 每个切片带上文档元数据：检索后用于展示来源，删除文档时用于按 docId 过滤
            chunks.forEach(c -> {
                c.getMetadata().put("docId", String.valueOf(doc.getId()));
                c.getMetadata().put("title", doc.getTitle());
            });
            vectorStore.add(chunks);
            documentMapper.updateStatus(doc.getId(), KbDocument.READY, chunks.size(), null);
            log.info("文档入库完成 id={} chunks={}", doc.getId(), chunks.size());
        } catch (Exception e) {
            log.error("文档入库失败 id={}", doc.getId(), e);
            String msg = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            documentMapper.updateStatus(doc.getId(), KbDocument.FAILED, 0, msg.length() > 500 ? msg.substring(0, 500) : msg);
        }
    }

    private List<Document> read(String fileName, byte[] content) {
        Resource resource = new ByteArrayResource(content) {
            @Override
            public String getFilename() {
                return fileName;
            }
        };
        if (fileName.toLowerCase().endsWith(".pdf")) {
            return new PagePdfDocumentReader(resource).get();
        }
        return new TextReader(resource).get();
    }
}
