package com.petclinic.ai.service;

import com.petclinic.ai.config.AiProperties;
import com.petclinic.ai.dto.KnowledgeImportResult;
import com.petclinic.ai.rag.DocumentChunker;
import com.petclinic.ai.rag.DocumentChunker.Chunk;
import com.petclinic.ai.rag.KnowledgeBase;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * 知识导入服务：把知识文档切片并加载到知识库。
 *
 * <p>加载通道（按优先级）：</p>
 * <ol>
 *   <li>外部目录 {@code petclinic.ai.knowledge-dir}（便于线上热更新，不重新打包）；</li>
 *   <li>classpath 内置 {@code knowledge/*.md}（打 jar 自带，开箱即用）。</li>
 * </ol>
 */
@Slf4j
@Service
public class KnowledgeImportService {

    private final AiProperties props;
    private final DocumentChunker chunker;
    private final KnowledgeBase knowledgeBase;

    public KnowledgeImportService(AiProperties props, DocumentChunker chunker, KnowledgeBase knowledgeBase) {
        this.props = props;
        this.chunker = chunker;
        this.knowledgeBase = knowledgeBase;
    }

    /** 扫描知识文档，切片并导入 */
    public KnowledgeImportResult importAll() {
        KnowledgeImportResult result = new KnowledgeImportResult();
        List<Chunk> all = new ArrayList<>();
        int docs = 0;

        // 1) 外部目录（覆盖 classpath，支持热更新）
        Path dir = Paths.get(props.getKnowledgeDir());
        if (Files.isDirectory(dir)) {
            try (Stream<Path> paths = Files.list(dir)) {
                for (Path p : paths.filter(f -> f.toString().endsWith(".md")).toList()) {
                    String title = p.getFileName().toString().replace(".md", "");
                    all.addAll(chunker.chunk(title, Files.readString(p)));
                    docs++;
                }
            } catch (IOException e) {
                log.error("[知识库] 读取外部知识目录失败", e);
            }
        }

        // 2) classpath 内置（jar 自带，兜底）
        if (docs == 0) {
            try {
                Resource[] resources = new PathMatchingResourcePatternResolver()
                        .getResources("classpath:knowledge/*.md");
                for (Resource r : resources) {
                    String title = r.getFilename() == null ? "doc" : r.getFilename().replace(".md", "");
                    String body = new String(r.getInputStream().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
                    all.addAll(chunker.chunk(title, body));
                    docs++;
                }
            } catch (IOException e) {
                log.error("[知识库] 读取 classpath 知识库失败", e);
            }
        }

        if (all.isEmpty()) {
            log.warn("[知识库] 未找到任何知识文档，降级规则引擎仍可用");
            result.setDocuments(0);
            result.setChunks(0);
            result.setStored(0);
            result.setDegraded(true);
            return result;
        }

        int stored = knowledgeBase.importAll(all);
        result.setDocuments(docs);
        result.setChunks(all.size());
        result.setStored(stored);
        result.setDegraded(stored == 0);
        log.info("[知识库] 导入完成：{} 篇文档，{} 个切片，入库 {} 个", docs, all.size(), stored);
        return result;
    }

    /** 应用启动后异步导入（不阻塞启动） */
    public void init() {
        new Thread(() -> {
            try {
                importAll();
            } catch (Exception e) {
                log.warn("[知识库] 启动导入失败：{}", e.getMessage());
            }
        }, "ai-knowledge-init").start();
    }
}
