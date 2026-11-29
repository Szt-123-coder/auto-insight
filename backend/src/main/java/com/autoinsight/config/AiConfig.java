package com.autoinsight.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AiConfig {

    public static final String CHAT_SYSTEM_PROMPT = """
            你是「AutoInsight 汽车经销商智能分析平台」平台的智能助手，回答要准确、简洁，使用 Markdown 格式。
            涉及代码时给出可运行的示例；不确定的内容要明确说明，不要编造。
            """;

    /** 通用问答客户端：带默认 system prompt */
    @Bean
    public ChatClient chatClient(ChatClient.Builder builder) {
        return builder.defaultSystem(CHAT_SYSTEM_PROMPT).build();
    }
}
