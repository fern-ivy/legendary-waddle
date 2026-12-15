package com.petclinic.ai.rag;

import com.petclinic.ai.config.AiProperties;
import com.petclinic.ai.rag.DocumentChunker.Chunk;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * PgVector 向量存储。
 *
 * <p>直接通过 JDBC 操作 PostgreSQL + pgvector 扩展（无需引入额外 ORM），
 * 表结构：{@code (id bigserial, doc_title text, heading text, content text, embedding vector(dimension))}。</p>
 *
 * <p><b>说明</b>：向量化（Embedding）依赖 DeepSeek embedding 接口，尚未在该版本
 * 落地时（API Key 为空），本类 {@link #isAvailable()} 返回 false，检索自动降级为关键词匹配，
 * 不影响整体功能。接入 DeepSeek embedding 后即可启用真实语义检索。</p>
 */
@Slf4j
@Component
public class VectorStore {

    private final AiProperties props;

    public VectorStore(AiProperties props) {
        this.props = props;
    }

    /** PgVector 是否可用：需配置了连接信息，且 embedding 能力就绪 */
    public boolean isAvailable() {
        AiProperties.PgVector p = props.getPgvector();
        return p.getHost() != null && !p.getHost().isBlank() && props.deepseekReady();
    }

    private Connection connect() throws Exception {
        AiProperties.PgVector p = props.getPgvector();
        String url = "jdbc:postgresql://" + p.getHost() + ":" + p.getPort() + "/" + p.getDatabase();
        return DriverManager.getConnection(url, p.getUser(), p.getPassword());
    }

    /** 建表（幂等） */
    public void ensureTable() {
        if (!isAvailable()) return;
        AiProperties.PgVector p = props.getPgvector();
        try (Connection c = connect(); Statement st = c.createStatement()) {
            st.execute("CREATE EXTENSION IF NOT EXISTS vector");
            st.execute("CREATE TABLE IF NOT EXISTS " + p.getTable() + " ("
                    + "id bigserial primary key, "
                    + "doc_title text, "
                    + "heading text, "
                    + "content text, "
                    + "embedding vector(" + p.getDimension() + "))");
        } catch (Exception e) {
            log.warn("[向量库] 建表失败：{}", e.getMessage());
        }
    }

    /**
     * 写入切片（占位：真实 Embedding 接入后填充向量）。
     * 当前实现仅保存文本，向量列留空，语义检索暂不可用。
     */
    public void store(List<Chunk> chunks) {
        ensureTable();
        AiProperties.PgVector p = props.getPgvector();
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(
                "INSERT INTO " + p.getTable() + " (doc_title, heading, content) VALUES (?, ?, ?)")) {
            for (Chunk ch : chunks) {
                ps.setString(1, ch.docTitle());
                ps.setString(2, ch.heading());
                ps.setString(3, ch.text());
                ps.addBatch();
            }
            ps.executeBatch();
        } catch (Exception e) {
            throw new IllegalStateException("向量写入失败", e);
        }
    }

    /**
     * 语义检索（占位：Embedding 接入后按向量相似度排序）。
     * 当前回退为关键词 LIKE 检索，保证接口可用。
     */
    public List<String> search(String query, int k, double minScore) {
        AiProperties.PgVector p = props.getPgvector();
        List<String> out = new ArrayList<>();
        String like = "%" + query.trim() + "%";
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(
                "SELECT doc_title, heading, content FROM " + p.getTable()
                        + " WHERE content LIKE ? OR heading LIKE ? OR doc_title LIKE ? LIMIT ?")) {
            ps.setString(1, like);
            ps.setString(2, like);
            ps.setString(3, like);
            ps.setInt(4, k);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add("【来源：" + rs.getString(1) + " · " + rs.getString(2) + "】\n" + rs.getString(3));
                }
            }
        } catch (Exception e) {
            throw new IllegalStateException("向量检索失败", e);
        }
        return out;
    }
}
