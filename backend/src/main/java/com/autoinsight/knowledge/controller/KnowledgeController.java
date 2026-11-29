package com.autoinsight.knowledge.controller;

import com.autoinsight.common.Result;
import com.autoinsight.knowledge.dto.SourceChunk;
import com.autoinsight.knowledge.entity.KbDocument;
import com.autoinsight.knowledge.service.KnowledgeService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/knowledge")
@RequiredArgsConstructor
public class KnowledgeController {

    private final KnowledgeService knowledgeService;

    /** 上传文档，异步切片入库；返回的 status 为 PROCESSING */
    @PostMapping("/documents")
    public Result<KbDocument> upload(@RequestParam("file") MultipartFile file,
                                     @RequestParam(value = "title", required = false) String title) throws IOException {
        return Result.ok(knowledgeService.upload(file, title));
    }

    @GetMapping("/documents")
    public Result<List<KbDocument>> list() {
        return Result.ok(knowledgeService.list());
    }

    @DeleteMapping("/documents/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        knowledgeService.delete(id);
        return Result.ok();
    }

    /** 检索调试接口：只看召回结果，不调用大模型，便于调 topK / 阈值 */
    @GetMapping("/search")
    public Result<List<SourceChunk>> search(@RequestParam String q) {
        return Result.ok(knowledgeService.search(q).stream().map(KnowledgeService::toSource).toList());
    }
}
