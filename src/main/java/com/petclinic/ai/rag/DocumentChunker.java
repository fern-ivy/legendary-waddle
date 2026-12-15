package com.petclinic.ai.rag;

import com.petclinic.ai.config.AiProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Markdown 文档切片器。
 *
 * <p>按标题层级优先切分，超长段落再按 {@code chunk.size} 与 {@code chunk.overlap}
 * 做滑窗切分，保证每个 chunk 语义相对完整、长度适中（默认 400 字、重叠 50 字）。</p>
 */
@Component
public class DocumentChunker {

    private final AiProperties props;

    public DocumentChunker(AiProperties props) {
        this.props = props;
    }

    /**
     * 将一篇 Markdown 文档切成若干 chunk。
     *
     * @param title 文档标题（作为上下文前缀）
     * @param body  正文
     */
    public List<Chunk> chunk(String title, String body) {
        List<Chunk> out = new ArrayList<>();
        // 先按标题行切分
        String[] lines = body.split("\\r?\\n");
        StringBuilder currentHeading = new StringBuilder(title);
        StringBuilder buffer = new StringBuilder();
        for (String line : lines) {
            if (line.matches("^#{1,4}\\s+.*")) {
                flush(buffer, currentHeading, title, out);
                currentHeading = new StringBuilder(title + " · " + line.replaceAll("^#+\\s*", ""));
            } else if (!line.isBlank()) {
                buffer.append(line.trim()).append('\n');
            }
        }
        flush(buffer, currentHeading, title, out);
        return out;
    }

    private void flush(StringBuilder buffer, StringBuilder heading, String title, List<Chunk> out) {
        if (buffer.length() == 0) return;
        String text = buffer.toString().trim();
        buffer.setLength(0);
        int size = props.getChunk().getSize();
        int overlap = props.getChunk().getOverlap();
        if (text.length() <= size) {
            out.add(new Chunk(title, heading.toString(), text));
            return;
        }
        // 滑窗切分
        int start = 0;
        while (start < text.length()) {
            int end = Math.min(text.length(), start + size);
            String seg = text.substring(start, end);
            out.add(new Chunk(title, heading.toString(), seg));
            if (end >= text.length()) break;
            start = end - overlap;
        }
    }

    /** 切片结构 */
    public record Chunk(String docTitle, String heading, String text) {
    }
}
