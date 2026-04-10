package lhr.eira.resume.service;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.hwpf.extractor.WordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * 文档解析服务
 * 功能：解析 PDF、Word (.doc/.docx) 文档，提取纯文本内容
 */
@Service
public class DocumentParserService {

    private static final Logger log = LoggerFactory.getLogger(DocumentParserService.class);

    /**
     * 解析文档主方法
     */
    public String parse(MultipartFile file) {
        String filename = file.getOriginalFilename();
        if (filename == null || filename.trim().isEmpty()) {
            throw new IllegalArgumentException("文件名不能为空");
        }

        String lowerFilename = filename.toLowerCase();
        log.info("开始解析文档: {}, 文件大小: {} bytes", filename, file.getSize());

        try {
            if (lowerFilename.endsWith(".pdf")) {
                String result = parsePdf(file.getInputStream());
                log.info("PDF解析完成，提取文本长度: {} 字符", result.length());
                return result;
            } else if (lowerFilename.endsWith(".doc")) {
                String result = parseDoc(file.getInputStream());
                log.info("DOC解析完成，提取文本长度: {} 字符", result.length());
                return result;
            } else if (lowerFilename.endsWith(".docx")) {
                String result = parseDocx(file.getInputStream());
                log.info("DOCX解析完成，提取文本长度: {} 字符", result.length());
                return result;
            } else {
                log.warn("不支持的文件格式: {}", lowerFilename);
                return "";
            }
        } catch (Exception e) {
            log.error("文档解析失败: {}", e.getMessage(), e);
            throw new RuntimeException("文档解析失败: " + e.getMessage(), e);
        }
    }

    /**
     * 使用 PDFBox 解析 PDF
     */
    public String parsePdf(InputStream inputStream) throws IOException {
        try (PDDocument document = PDDocument.load(inputStream)) {
            int pageCount = document.getNumberOfPages();
            log.info("PDF页数: {}", pageCount);

            PDFTextStripper stripper = new PDFTextStripper();
            String text = stripper.getText(document);

            // 检查是否是扫描件（文本为空或只有少量空白字符）
            if (text == null || text.trim().length() < 10) {
                log.warn("PDF可能是扫描件，无法提取文字！PDF页面数: {}", pageCount);
                return "[PDF扫描件-无法提取文字]";
            }

            // 打印前200字符用于调试
            if (text.length() > 200) {
                log.debug("PDF文本预览(前200字符): {}", text.substring(0, 200));
            } else if (text.length() > 0) {
                log.debug("PDF文本内容: {}", text);
            }

            return text;
        }
    }

    /**
     * 解析旧版 Word 文档 (.doc)
     */
    public String parseDoc(InputStream inputStream) throws IOException {
        HWPFDocument document = new HWPFDocument(inputStream);
        WordExtractor extractor = new WordExtractor(document);
        try {
            String text = extractor.getText();
            if (text.length() > 200) {
                log.debug("DOC文本预览(前200字符): {}", text.substring(0, 200));
            }
            return text;
        } finally {
            extractor.close();
            document.close();
        }
    }

    /**
     * 解析新版 Word 文档 (.docx)
     * 完整解析：段落（包括标题样式）+ 表格 + 页眉页脚
     */
    public String parseDocx(InputStream inputStream) throws IOException {
        XWPFDocument document = new XWPFDocument(inputStream);
        try {
            StringBuilder sb = new StringBuilder();

            // 1. 解析所有段落（包括标题样式）
            List<XWPFParagraph> paragraphs = document.getParagraphs();
            log.info("DOCX段落数: {}", paragraphs.size());

            for (XWPFParagraph paragraph : paragraphs) {
                String text = paragraph.getText();
                // 获取段落的样式名称（可能是"标题1"、"标题2"等）
                String style = paragraph.getStyle();
                if (text != null && !text.trim().isEmpty()) {
                    // 标题样式的内容前面加标记，方便AI识别
                    if (style != null && style.contains("标题")) {
                        sb.append("[标题]").append(text).append("[/标题]\n");
                    } else {
                        sb.append(text).append("\n");
                    }
                }
            }

            // 2. 解析所有表格（有些简历信息在表格里）
            log.info("DOCX表格数: {}", document.getTables().size());
            document.getTables().forEach(table -> {
                sb.append("\n[表格内容开始]\n");
                table.getRows().forEach(row -> {
                    row.getTableCells().forEach(cell -> {
                        String cellText = cell.getText();
                        if (cellText != null && !cellText.trim().isEmpty()) {
                            sb.append(cellText).append(" ");
                        }
                    });
                    sb.append("\n");
                });
                sb.append("[表格内容结束]\n");
            });

            // 3. 解析页眉中的内容（有些简历把姓名放页眉里）
            document.getHeaderList().forEach(header -> {
                String headerText = header.getText();
                if (headerText != null && !headerText.trim().isEmpty()) {
                    sb.append("\n[页眉]").append(headerText).append("[/页眉]\n");
                }
            });

            String result = sb.toString();
            log.info("DOCX解析完成，总文本长度: {} 字符", result.length());
            if (result.length() > 200) {
                log.debug("DOCX文本预览(前300字符): {}", result.substring(0, 300));
            }
            return result;
        } finally {
            document.close();
        }
    }

    /**
     * 文本清洗
     */
    public String cleanText(String rawText) {
        if (rawText == null) {
            return "";
        }
        return rawText
                .replaceAll("[ \\t]+", " ")
                .replaceAll("\\n{3,}", "\n\n")
                .trim();
    }
}
