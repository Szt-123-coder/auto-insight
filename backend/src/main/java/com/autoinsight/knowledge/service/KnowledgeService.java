package com.autoinsight.knowledge.service;

import com.autoinsight.common.BizException;
import com.autoinsight.common.ErrorCode;
import com.autoinsight.common.UserContext;
import com.autoinsight.config.AppProperties;
import com.autoinsight.knowledge.dto.SourceChunk;
import com.autoinsight.knowledge.entity.KbDocument;
import com.autoinsight.knowledge.mapper.KbDocumentMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class KnowledgeService {

    private static final Set<String> ALLOWED_EXT = Set.of("txt", "md", "pdf");

    private final KbDocumentMapper documentMapper;
    private final DocumentIngestService ingestService;
    private final VectorStore vectorStore;
    private final AppProperties props;

    public KbDocument upload(MultipartFile file, String title) throws IOException {
        String fileName = file.getOriginalFilename();
        String ext = StringUtils.getFilenameExtension(fileName);
        if (file.isEmpty() || ext == null || !ALLOWED_EXT.contains(ext.toLowerCase())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "仅支持 txt / md / pdf 文件");
        }
        KbDocument doc = new KbDocument();
        doc.setTitle(StringUtils.hasText(title) ? title : StringUtils.stripFilenameExtension(fileName));
        doc.setFileName(fileName);
        doc.setFileSize(file.getSize());
        doc.setStatus(KbDocument.PROCESSING);
        doc.setCreatedBy(UserContext.get());
        documentMapper.insert(doc);
        // 先读出字节再交给异步线程：请求结束后 MultipartFile 的临时文件会被清理
        ingestService.ingest(doc, file.getBytes());
        return doc;
    }

    public List<KbDocument> list() {
        return documentMapper.selectAll();
    }

    public void delete(Long id) {
        KbDocument doc = documentMapper.selectById(id);
        if (doc == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        // 先删向量再删元数据：即使第二步失败，也不会出现"列表里没有、检索却还能命中"的脏数据
        vectorStore.delete("docId == '" + id + "'");
        documentMapper.deleteById(id);
    }

    /** 语义检索：返回与问题最相关的若干切片 */
    public List<Document> search(String question) {
        return vectorStore.similaritySearch(SearchRequest.builder()
                .query(question)
                .topK(props.knowledge().topK())
                .similarityThreshold(props.knowledge().similarityThreshold())
                .build());
    }

    public static SourceChunk toSource(Document d) {
        String text = d.getText() == null ? "" : d.getText();
        Object docId = d.getMetadata().get("docId");
        return new SourceChunk(
                docId == null ? null : Long.valueOf(docId.toString()),
                String.valueOf(d.getMetadata().getOrDefault("title", "")),
                text.length() > 200 ? text.substring(0, 200) + "…" : text,
                d.getScore());
    }
}
