package com.fickle.langchanin4j.service;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.loader.ClassPathDocumentLoader;
import dev.langchain4j.data.document.parser.TextDocumentParser;
import dev.langchain4j.data.document.splitter.DocumentByRegexSplitter;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingSearchRequest;
import dev.langchain4j.store.embedding.EmbeddingSearchResult;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @author Administrator
 * @date 2026/1/20
 * @apiNote 提供Embedding服务，这里是手动执行的部分
 *          在AiConfig中配置了通过AiService创建代理从而自动执行向量数据库相关操作的Bean
 */
@Service
public class EmbeddingService {

    private EmbeddingStore<TextSegment> embeddingStore;

    private EmbeddingModel embeddingModel;

    // 此处默认加载InMemoryEmbeddingStore，需修改
    public EmbeddingService(InMemoryEmbeddingStore<TextSegment> embeddingStore, EmbeddingModel embeddingModel) {
        this.embeddingStore = embeddingStore;
        this.embeddingModel = embeddingModel;
    }

    /**
     * 初始化时将部分预加载数据放入向量数据库
     */
    @PostConstruct
    public void init() {
        TextSegment reserveSegment = TextSegment.from("""
                预订航班：
                - 通过我们的网站或移动应用程序预定。
                - 预定时需要全额付款。
                - 确保个人信息（姓名、ID等）的准确性，因为更正可能会产生 25 的费用。
                """);
        TextSegment cancelSegment = TextSegment.from("""
                取消预订：
                - 最晚在航班起飞前 48 小时取消。
                - 取消费用：经济舱 75 美元，豪华经济舱 50 美元，商务舱 25 美元。
                - 退款将在 7 个工作日内处理。
                """);

        embeddingStore.add(embeddingModel.embed(reserveSegment).content(), reserveSegment);
        embeddingStore.add(embeddingModel.embed(cancelSegment).content(), cancelSegment);

        parseResource();
    }

    /**
     * 解析本地文件并存入向量数据库
     */
    private void parseResource() {
        Document document = ClassPathDocumentLoader.loadDocument("rag/test.txt", TextDocumentParser.class.getClassLoader());
        // 文本拆分（已有分割器，见官方文档），作用：1、大文本拆分 2、拆分语义单元
        //DocumentBySentenceSplitter 按照自然语言进行语句分割
        DocumentByRegexSplitter splitter = new DocumentByRegexSplitter(
                "\\n\\d+\\.", // 匹配 1. 格式
                "\n",               // 替换上述匹配的内容为 \n
                80,                 // 分割后每段的最大字符数，过小会破坏连贯性，过大会导致相关性降低，按场景设置
                20                  // 段间允许重叠的字符数，为了保证每一段的连贯性。一般是每段最大字符的10%-20%
        );
        List<TextSegment> split = splitter.split(document);
        // 将向量化后的数据存入向量数据库
        embeddingStore.addAll(embeddingModel.embedAll(split).content(), split);
    }

    /**
     * 查询
     *
     * @param query 目标内容
     */
    public void query(String query) {
        EmbeddingSearchRequest searchRequest = EmbeddingSearchRequest.builder()
                .queryEmbedding(embeddingModel.embed(query).content())
                //.maxResults(1) // 截断获取结果top n
                //.minScore(0.6) // 相似度结果最小分数过滤
                .build();

        EmbeddingSearchResult<TextSegment> result = embeddingStore.search(searchRequest);

        result.matches().forEach(match -> {
            System.out.println(match.embedded().text());
            System.out.println(match.score());
        });
    }

}
