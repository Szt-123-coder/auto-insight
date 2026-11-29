package com.autoinsight.chat.mapper;

import com.autoinsight.chat.entity.Conversation;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface ConversationMapper {

    int insert(Conversation conversation);

    Conversation selectById(@Param("id") Long id);

    List<Conversation> selectPageByUser(@Param("userId") Long userId,
                                        @Param("offset") int offset,
                                        @Param("size") int size);

    long countByUser(@Param("userId") Long userId);

    int updateTitle(@Param("id") Long id, @Param("userId") Long userId, @Param("title") String title);

    int touch(@Param("id") Long id);

    int softDelete(@Param("id") Long id, @Param("userId") Long userId);
}
