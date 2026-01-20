package com.fickle.langchanin4j.controller;

import com.fickle.langchanin4j.config.AiConfig;
import dev.langchain4j.community.model.dashscope.QwenStreamingChatModel;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.chat.response.StreamingChatResponseHandler;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

/**
 * @author Administrator
 * @apiNote com.fickle.langchanin4j.controller
 */
@RestController
@RequestMapping("ai")
public class ChatController {

    private final QwenStreamingChatModel queryModel;
    private final AiConfig.Assistant assistant;
    private final AiConfig.AssistantUnique assistantUniqueStoreFunctionCallEmbedding;

    public ChatController(QwenStreamingChatModel queryModel, AiConfig.Assistant assistant, AiConfig.AssistantUnique assistantUniqueStoreFunctionCallEmbedding) {
        this.queryModel = queryModel;
        this.assistant = assistant;
        this.assistantUniqueStoreFunctionCallEmbedding = assistantUniqueStoreFunctionCallEmbedding;
    }

    /**
     * stream对话
     *
     * @param message 消息
     * @return 流式结果
     */
    @RequestMapping(value = "/stream", produces = {"text/stream;charset=UTF-8"})
    public Flux<String> stream(@RequestParam("message") String message) {
        return Flux.create(fluxSink ->
                queryModel.chat(message, new StreamingChatResponseHandler() {
                    @Override
                    public void onCompleteResponse(ChatResponse chatResponse) {
                        fluxSink.complete();
                    }

                    @Override
                    public void onError(Throwable throwable) {
                        fluxSink.error(throwable);
                    }
                })
        );
    }

    @RequestMapping(value = "/memory/chat")
    public String memoryChat(@RequestParam("message") String message) {
        return assistant.chat(message);
    }

    @RequestMapping(value = "/memory/streamChat", produces = {"text/stream;charset=UTF-8"})
    public Flux<String> memoryStreamChat(@RequestParam("message") String message) {
        return Flux.create(fluxSink ->
                assistant.stream(message)
                        .onPartialResponse(fluxSink::next)
                        .onCompleteResponse(c -> fluxSink.complete())
                        .onError(fluxSink::error)
        );
    }

    @RequestMapping(value = "/memoryId/chat")
    public String memoryIdChat(@RequestParam("message") String message,
                               @RequestParam("userId") Integer userId) {
        return assistantUniqueStoreFunctionCallEmbedding.chat(userId, message);
    }

    @RequestMapping(value = "/memoryId/streamChat", produces = {"text/stream;charset=UTF-8"})
    public Flux<String> memoryIdStreamChat(@RequestParam("message") String message,
                                           @RequestParam("userId") Integer userId) {
        return Flux.create(fluxSink ->
                assistantUniqueStoreFunctionCallEmbedding.stream(userId, message)
                        .onPartialResponse(fluxSink::next)
                        .onCompleteResponse(c -> fluxSink.complete())
                        .onError(fluxSink::error)
        );
    }


}
