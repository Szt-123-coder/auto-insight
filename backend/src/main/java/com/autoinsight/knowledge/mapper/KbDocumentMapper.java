package com.autoinsight.knowledge.mapper;

import com.autoinsight.knowledge.entity.KbDocument;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface KbDocumentMapper {

    int insert(KbDocument doc);

    KbDocument selectById(@Param("id") Long id);

    List<KbDocument> selectAll();

    int updateStatus(@Param("id") Long id,
                     @Param("status") String status,
                     @Param("chunkCount") Integer chunkCount,
                     @Param("errorMsg") String errorMsg);

    int deleteById(@Param("id") Long id);
}
