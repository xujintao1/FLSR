package com.hr.service;

import org.apache.poi.xwpf.usermodel.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class OfferTemplateService {

    @Value("${file.upload-path:/app/uploads}")
    private String uploadDir;

    // 使用模板管理中的offer模板
    private static final String TEMPLATE_FILENAME = "offer_template.docx";

    /**
     * 上传Offer模板
     */
    public String uploadTemplate(MultipartFile file) throws IOException {
        Path uploadPath = Paths.get(uploadDir, "templates");
        if (!Files.exists(uploadPath)) {
            Files.createDirectories(uploadPath);
        }

        Path templatePath = uploadPath.resolve(TEMPLATE_FILENAME);
        file.transferTo(templatePath.toFile());

        return templatePath.toString();
    }

    // 保存上传的原始文件名
    private static String originalFilename = "offer_template.docx";

    /**
     * 检查模板是否存在
     */
    public boolean templateExists() {
        Path templatePath = Paths.get(uploadDir, "templates", TEMPLATE_FILENAME);
        return Files.exists(templatePath);
    }

    /**
     * 获取模板信息
     */
    public Map<String, Object> getTemplateInfo() {
        Map<String, Object> info = new java.util.HashMap<>();
        Path templatePath = Paths.get(uploadDir, "templates", TEMPLATE_FILENAME);
        info.put("exists", Files.exists(templatePath));
        info.put("filename", originalFilename);
        return info;
    }

    /**
     * 获取模板文件字节
     */
    public byte[] getTemplateBytes() throws IOException {
        Path templatePath = Paths.get(uploadDir, "templates", TEMPLATE_FILENAME);
        if (!Files.exists(templatePath)) {
            throw new FileNotFoundException("模板文件不存在");
        }
        return Files.readAllBytes(templatePath);
    }

    /**
     * 设置原始文件名
     */
    public void setOriginalFilename(String filename) {
        originalFilename = filename;
    }

    /**
     * 获取原始文件名
     */
    public String getOriginalFilename() {
        return originalFilename;
    }

    /**
     * 根据模板生成Word文件
     */
    public byte[] generateWord(Map<String, String> data) throws IOException {
        Path templatePath = Paths.get(uploadDir, "templates", TEMPLATE_FILENAME);
        System.out.println("[OFFER] 模板路径: " + templatePath);
        if (!Files.exists(templatePath)) {
            throw new FileNotFoundException("模板文件不存在，请先上传模板");
        }
        System.out.println("[OFFER] 模板文件存在，开始处理");
        System.out.println("[OFFER] 接收数据: " + data.keySet());

        try (FileInputStream fis = new FileInputStream(templatePath.toFile());
             XWPFDocument document = new XWPFDocument(fis);
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {

            System.out.println("[OFFER] 段落数量: " + document.getParagraphs().size());
            System.out.println("[OFFER] 表格数量: " + document.getTables().size());
            
            // 替换段落中的占位符
            for (XWPFParagraph paragraph : document.getParagraphs()) {
                String pText = paragraph.getText();
                if (pText != null && !pText.isEmpty()) {
                    System.out.println("[OFFER] 段落内容: " + pText.substring(0, Math.min(50, pText.length())));
                }
                replacePlaceholders(paragraph, data);
            }

            // 替换表格中的占位符
            for (XWPFTable table : document.getTables()) {
                for (XWPFTableRow row : table.getRows()) {
                    for (XWPFTableCell cell : row.getTableCells()) {
                        for (XWPFParagraph paragraph : cell.getParagraphs()) {
                            replacePlaceholders(paragraph, data);
                        }
                    }
                }
            }

            document.write(baos);
            return baos.toByteArray();
        }
    }

    /**
     * 替换段落中的占位符 - 保留每个run的格式
     */
    private void replacePlaceholders(XWPFParagraph paragraph, Map<String, String> data) {
        List<XWPFRun> runs = paragraph.getRuns();
        if (runs == null || runs.isEmpty()) return;
        
        // 收集所有run的信息：文本、格式
        List<RunInfo> runInfos = new java.util.ArrayList<>();
        StringBuilder fullText = new StringBuilder();
        
        for (XWPFRun run : runs) {
            String runText = run.getText(0);
            if (runText != null) {
                RunInfo info = new RunInfo();
                info.text = runText;
                info.startPos = fullText.length();
                info.endPos = fullText.length() + runText.length();
                info.fontFamily = run.getFontFamily();
                info.fontSize = run.getFontSize();
                info.isBold = run.isBold();
                info.isItalic = run.isItalic();
                info.underline = run.getUnderline();
                info.color = run.getColor();
                runInfos.add(info);
                fullText.append(runText);
            }
        }
        
        String text = fullText.toString();
        if (text == null || text.isEmpty()) return;
        
        // 标准化文本
        text = normalizeUnderscores(text);
        
        // 检查是否有占位符
        boolean hasPlaceholder = false;
        for (String key : data.keySet()) {
            if (text.contains("{{" + key + "}}")) {
                hasPlaceholder = true;
                break;
            }
        }
        if (!hasPlaceholder) return;
        
        // 找出哪些位置有下划线格式
        boolean[] hasUnderline = new boolean[text.length()];
        for (RunInfo info : runInfos) {
            for (int i = info.startPos; i < info.endPos && i < text.length(); i++) {
                if (info.underline != null && info.underline != UnderlinePatterns.NONE) {
                    hasUnderline[i] = true;
                }
            }
        }
        
        // 先找出所有占位符在原始文本中的位置和是否有下划线
        java.util.List<PlaceholderInfo> placeholders = new java.util.ArrayList<>();
        for (Map.Entry<String, String> entry : data.entrySet()) {
            String placeholder = "{{" + entry.getKey() + "}}";
            String value = entry.getValue() != null ? entry.getValue() : "";
            
            int idx = text.indexOf(placeholder);
            while (idx >= 0) {
                PlaceholderInfo pi = new PlaceholderInfo();
                pi.originalStart = idx;
                pi.originalEnd = idx + placeholder.length();
                pi.placeholder = placeholder;
                pi.value = value;
                // 检查占位符位置是否有下划线
                pi.needUnderline = idx < hasUnderline.length && hasUnderline[idx];
                placeholders.add(pi);
                idx = text.indexOf(placeholder, idx + placeholder.length());
            }
        }
        
        // 按原始位置排序
        placeholders.sort((a, b) -> Integer.compare(a.originalStart, b.originalStart));
        
        // 计算替换后每个占位符值的新位置
        int offset = 0;
        java.util.List<int[]> underlineRanges = new java.util.ArrayList<>();
        for (PlaceholderInfo pi : placeholders) {
            int newStart = pi.originalStart + offset;
            int newEnd = newStart + pi.value.length();
            if (pi.needUnderline && pi.value.length() > 0) {
                underlineRanges.add(new int[]{newStart, newEnd});
            }
            // 更新偏移量：新值长度 - 原占位符长度
            offset += pi.value.length() - pi.placeholder.length();
        }
        
        // 执行替换
        String replacedText = text;
        for (Map.Entry<String, String> entry : data.entrySet()) {
            String placeholder = "{{" + entry.getKey() + "}}";
            String value = entry.getValue() != null ? entry.getValue() : "";
            replacedText = replacedText.replace(placeholder, value);
        }
        
        // 清除原有runs
        int runsSize = paragraph.getRuns().size();
        for (int i = runsSize - 1; i >= 0; i--) {
            paragraph.removeRun(i);
        }
        
        // 获取默认格式（从第一个run）
        RunInfo defaultFormat = runInfos.isEmpty() ? new RunInfo() : runInfos.get(0);
        
        // 创建新的runs，分段处理下划线
        if (underlineRanges.isEmpty()) {
            // 没有下划线，直接创建一个run（处理换行）
            setTextWithLineBreaks(paragraph, replacedText, defaultFormat);
        } else {
            // 有下划线，需要分段创建runs
            int lastEnd = 0;
            for (int[] range : underlineRanges) {
                int start = range[0];
                int end = range[1];
                
                // 下划线前的文本
                if (start > lastEnd) {
                    setTextWithLineBreaks(paragraph, replacedText.substring(lastEnd, start), defaultFormat);
                }
                
                // 有下划线的文本
                if (end > start) {
                    XWPFRun run = paragraph.createRun();
                    run.setText(replacedText.substring(start, end));
                    applyFormat(run, defaultFormat);
                    run.setUnderline(UnderlinePatterns.SINGLE);
                }
                
                lastEnd = end;
            }
            
            // 剩余文本
            if (lastEnd < replacedText.length()) {
                setTextWithLineBreaks(paragraph, replacedText.substring(lastEnd), defaultFormat);
            }
        }
    }
    
    /**
     * 设置文本并处理换行符
     */
    private void setTextWithLineBreaks(XWPFParagraph paragraph, String text, RunInfo format) {
        if (text == null || text.isEmpty()) return;
        
        String[] lines = text.split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            XWPFRun run = paragraph.createRun();
            run.setText(lines[i]);
            applyFormat(run, format);
            if (i < lines.length - 1) {
                run.addBreak();
            }
        }
    }
    
    /**
     * 占位符信息类
     */
    private static class PlaceholderInfo {
        int originalStart;
        int originalEnd;
        String placeholder;
        String value;
        boolean needUnderline;
    }
    
    /**
     * 应用格式到run
     */
    private void applyFormat(XWPFRun run, RunInfo format) {
        if (format.fontFamily != null) {
            run.setFontFamily(format.fontFamily);
        }
        if (format.fontSize > 0) {
            run.setFontSize(format.fontSize);
        }
        run.setBold(format.isBold);
        run.setItalic(format.isItalic);
        if (format.color != null) {
            run.setColor(format.color);
        }
    }
    
    /**
     * Run信息类
     */
    private static class RunInfo {
        String text;
        int startPos;
        int endPos;
        String fontFamily;
        int fontSize = -1;
        boolean isBold;
        boolean isItalic;
        UnderlinePatterns underline;
        String color;
    }
    
    /**
     * 将字符串转换为十六进制用于调试
     */
    private String stringToHex(String text) {
        StringBuilder hex = new StringBuilder();
        for (char c : text.toCharArray()) {
            hex.append(String.format("U+%04X ", (int) c));
        }
        return hex.toString();
    }
    
    /**
     * 标准化文本 - 统一各种特殊字符
     */
    private String normalizeUnderscores(String text) {
        if (text == null) return null;
        // 将全角下划线、其他Unicode下划线字符统一转换为标准下划线
        text = text
            .replace('＿', '_')  // 全角下划线 U+FF3F
            .replace('‗', '_')   // 双下划线 U+2017
            .replace('⎯', '_')   // 水平线 U+23AF
            .replace('―', '_')   // 破折号 U+2015
            .replace('─', '_');  // 制表符横线 U+2500
        
        // 将全角大括号转换为半角大括号
        text = text
            .replace('｛', '{')  // 全角左大括号
            .replace('｝', '}')  // 全角右大括号
            .replace('「', '{')  // 中文左引号
            .replace('」', '}'); // 中文右引号
        
        return text;
    }

    /**
     * 根据模板生成PDF文件
     */
    public byte[] generatePdf(Map<String, String> data) throws IOException {
        // 先生成Word，然后转换为简单的PDF
        byte[] wordBytes = generateWord(data);
        
        // 由于Word转PDF需要额外的库支持，这里返回Word内容
        // 实际生产环境建议使用LibreOffice或其他工具转换
        return wordBytes;
    }

    /**
     * 获取支持的占位符列表
     */
    public String[] getSupportedPlaceholders() {
        return new String[]{
            "姓名", "性别", "联系电话", 
            "项目名称", "项目_名称", "招聘部门", "招聘_部门", "招聘岗位", "招聘_岗位",
            "开户银行", "开户_银行", "办理人及电话", "办理人_电话", "办理人", "办理人电话", "办理人_姓名", 
            "办理日期", "办理_日期", "备注"
        };
    }
    
    /**
     * 根据入职办理模板生成Word文件
     */
    public byte[] generateOnboardingWord(Map<String, String> data) throws IOException {
        Path templatePath = Paths.get(uploadDir, "templates", "onboarding_template.docx");
        if (!Files.exists(templatePath)) {
            throw new FileNotFoundException("入职办理模板文件不存在，请先上传模板");
        }

        try (FileInputStream fis = new FileInputStream(templatePath.toFile());
             XWPFDocument document = new XWPFDocument(fis);
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {

            // 替换段落中的占位符
            for (XWPFParagraph paragraph : document.getParagraphs()) {
                replacePlaceholders(paragraph, data);
            }

            // 替换表格中的占位符
            for (XWPFTable table : document.getTables()) {
                for (XWPFTableRow row : table.getRows()) {
                    for (XWPFTableCell cell : row.getTableCells()) {
                        for (XWPFParagraph paragraph : cell.getParagraphs()) {
                            replacePlaceholders(paragraph, data);
                        }
                    }
                }
            }

            document.write(baos);
            return baos.toByteArray();
        }
    }
}
