package com.petclinic.ai.rag;

import com.petclinic.ai.config.AiProperties;
import com.petclinic.ai.rag.DocumentChunker.Chunk;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 知识库（检索层）。
 *
 * <p>负责：</p>
 * <ul>
 *   <li>加载 / 导入知识文档（Markdown → 切片 → 入库 / 内存）；</li>
 *   <li>根据问题检索最相关的知识片段（Top-K）。</li>
 * </ul>
 *
 * <p><b>两层实现</b>：</p>
 * <ul>
 *   <li>PgVector 可用时走向量语义检索（{@link VectorStore}）；</li>
 *   <li>不可用时降级为内存关键词匹配检索，保证功能可用。</li>
 * </ul>
 */
@Slf4j
@Component
public class KnowledgeBase {

    private final AiProperties props;
    private final DocumentChunker chunker;
    private final VectorStore vectorStore;

    /** 内存降级索引（PgVector 不可用时的全部切片） */
    private final List<Chunk> memoryIndex = new ArrayList<>();

    public KnowledgeBase(AiProperties props, DocumentChunker chunker, VectorStore vectorStore) {
        this.props = props;
        this.chunker = chunker;
        this.vectorStore = vectorStore;
    }

    /** 从知识目录导入全部 Markdown 文档 */
    public int importAll(java.util.List<Chunk> chunks) {
        memoryIndex.clear();
        memoryIndex.addAll(chunks);
        int stored = 0;
        if (vectorStore.isAvailable()) {
            try {
                vectorStore.store(chunks);
                stored = chunks.size();
            } catch (Exception e) {
                log.warn("[知识库] 向量入库失败，降级为内存检索：{}", e.getMessage());
            }
        } else {
            log.info("[知识库] PgVector 不可用，降级为内存关键词检索（共 {} 切片）", chunks.size());
        }
        return stored;
    }

    /**
     * 检索 Top-K 知识片段。
     *
     * @param query 用户问题
     * @param k     返回条数
     * @return 相关知识片段文本（含来源标题）
     */
    public List<String> retrieve(String query, int k) {
        if (vectorStore.isAvailable()) {
            try {
                List<String> hits = vectorStore.search(query, k, props.getRetrieval().getMinScore());
                if (!hits.isEmpty()) return hits;
            } catch (Exception e) {
                log.warn("[知识库] 向量检索失败，回退关键词检索：{}", e.getMessage());
            }
        }
        return keywordSearch(query, k);
    }

    /** 内存关键词匹配降级检索 */
    private List<String> keywordSearch(String query, int k) {
        if (memoryIndex.isEmpty()) return List.of();
        List<Chunk> ranked = new ArrayList<>(memoryIndex);
        ranked.sort((a, b) -> Double.compare(score(b, query), score(a, query)));
        List<String> out = new ArrayList<>();
        for (int i = 0; i < Math.min(k, ranked.size()); i++) {
            Chunk c = ranked.get(i);
            if (score(c, query) <= 0) continue;
            out.add("【来源：" + c.docTitle() + " · " + c.heading() + "】\n" + c.text());
        }
        return out;
    }

    private double score(Chunk c, String query) {
        String text = c.text();
        double s = 0;
        for (String term : query.split("\\s+")) {
            if (term.length() >= 2 && text.contains(term)) s += 2;
        }
        // 单字命中也加分
        for (char ch : query.toCharArray()) {
            if (text.indexOf(ch) >= 0) s += 0.2;
        }
        return s;
    }

    public boolean hasKnowledge() {
        return !memoryIndex.isEmpty();
    }

    public int memorySize() {
        return memoryIndex.size();
    }
}
