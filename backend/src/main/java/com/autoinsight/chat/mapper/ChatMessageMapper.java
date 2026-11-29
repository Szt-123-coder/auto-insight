package com.autoinsight.chat.mapper;

import com.autoinsight.chat.entity.ChatMessage;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface ChatMessageMapper {

    int insert(ChatMessage message);

    /** 按时间正序返回会话的全部消息 */
    List<ChatMessage> selectByConversation(@Param("conversationId") Long conversationId);

    /** 取最近 N 条（倒序），用于拼接多轮上下文 */
    List<ChatMessage> selectRecent(@Param("conversationId") Long conversationId, @Param("limit") int limit);
}
