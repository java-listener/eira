package lhr.eira.knowledge.service;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.hwpf.extractor.WordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * 文档解析服务（知识库专用）
 */
@Service
public class DocumentParserService {

    /**
     * 解析文档
     */
    public String parse(MultipartFile file) {
        String filename = file.getOriginalFilename();
        if (filename == null || filename.trim().isEmpty()) {
            throw new IllegalArgumentException("文件名不能为空");
        }

        String lowerFilename = filename.toLowerCase();

        try {
            if (lowerFilename.endsWith(".pdf")) {
                return parsePdf(file.getInputStream());
            } else if (lowerFilename.endsWith(".doc")) {
                return parseDoc(file.getInputStream());
            } else if (lowerFilename.endsWith(".docx")) {
                return parseDocx(file.getInputStream());
            } else if (lowerFilename.endsWith(".txt")) {
                return parseTxt(file.getInputStream());
            } else {
                return "";
            }
        } catch (Exception e) {
            throw new RuntimeException("文档解析失败: " + e.getMessage(), e);
        }
    }

    /**
     * 解析 PDF
     */
    public String parsePdf(InputStream inputStream) throws IOException {
        try (PDDocument document = PDDocument.load(inputStream)) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(document);
        }
    }

    /**
     * 解析旧版 Word (.doc)
     */
    public String parseDoc(InputStream inputStream) throws IOException {
        HWPFDocument document = new HWPFDocument(inputStream);
        WordExtractor extractor = new WordExtractor(document);
        try {
            return extractor.getText();
        } finally {
            extractor.close();
            document.close();
        }
    }

    /**
     * 解析新版 Word (.docx)
     */
    public String parseDocx(InputStream inputStream) throws IOException {
        XWPFDocument document = new XWPFDocument(inputStream);
        try {
            List<XWPFParagraph> paragraphs = document.getParagraphs();
            StringBuilder sb = new StringBuilder();
            for (XWPFParagraph paragraph : paragraphs) {
                String text = paragraph.getText();
                if (text != null && !text.trim().isEmpty()) {
                    sb.append(text).append("\n");
                }
            }
            return sb.toString();
        } finally {
            document.close();
        }
    }

    /**
     * 解析文本文件
     */
    public String parseTxt(InputStream inputStream) throws IOException {
        return new String(inputStream.readAllBytes());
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
