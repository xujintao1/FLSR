package com.hr.service;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.util.Units;
import org.apache.poi.xssf.usermodel.*;
import org.apache.poi.xwpf.usermodel.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Base64;
import java.util.List;
import java.util.Map;

@Service
public class ApplicationFormTemplateService {

    @Value("${file.upload-path:/app/uploads}")
    private String uploadDir;

    private static final String WORD_TEMPLATE_FILENAME = "application_template.docx";
    private static final String EXCEL_TEMPLATE_FILENAME = "application_template.xlsx";

    /**
     * 检查Word模板是否存在
     */
    public boolean templateExists() {
        return wordTemplateExists();
    }
    
    /**
     * 检查Word模板是否存在
     */
    public boolean wordTemplateExists() {
        Path templatePath = Paths.get(uploadDir, "templates", WORD_TEMPLATE_FILENAME);
        return Files.exists(templatePath);
    }
    
    /**
     * 检查Excel模板是否存在
     */
    public boolean excelTemplateExists() {
        Path templatePath = Paths.get(uploadDir, "templates", EXCEL_TEMPLATE_FILENAME);
        return Files.exists(templatePath);
    }

    /**
     * 根据模板生成Word文件（支持签名图片）
     */
    public byte[] generateWord(Map<String, String> data) throws IOException {
        Path templatePath = Paths.get(uploadDir, "templates", WORD_TEMPLATE_FILENAME);
        if (!Files.exists(templatePath)) {
            throw new FileNotFoundException("应聘登记表模板文件不存在，请先上传模板");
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

    /**
     * 替换段落中的占位符（支持签名图片）
     */
    private void replacePlaceholders(XWPFParagraph paragraph, Map<String, String> data) {
        String text = paragraph.getText();
        if (text == null || text.isEmpty()) return;

        // 保存第一个run的格式信息
        XWPFRun firstRun = paragraph.getRuns().isEmpty() ? null : paragraph.getRuns().get(0);
        String fontFamily = null;
        int fontSize = -1;
        boolean isBold = false;
        boolean isItalic = false;
        UnderlinePatterns underlinePattern = null;
        String color = null;
        
        if (firstRun != null) {
            fontFamily = firstRun.getFontFamily();
            fontSize = firstRun.getFontSize();
            isBold = firstRun.isBold();
            isItalic = firstRun.isItalic();
            underlinePattern = firstRun.getUnderline();
            color = firstRun.getColor();
        }

        // 合并所有runs的文本
        StringBuilder fullText = new StringBuilder();
        for (XWPFRun run : paragraph.getRuns()) {
            String runText = run.getText(0);
            if (runText != null) {
                fullText.append(runText);
            }
        }

        String originalText = fullText.toString();
        
        // 检查是否有签名图片占位符
        if (originalText.contains("{{签名图片}}")) {
            String signatureData = data.get("签名图片");
            replaceWithImagePreservingText(paragraph, originalText, signatureData, data, fontFamily, fontSize, isBold, isItalic, underlinePattern, color);
            return;
        }

        boolean hasPlaceholder = false;
        for (String key : data.keySet()) {
            String placeholder = "{{" + key + "}}";
            if (originalText.contains(placeholder)) {
                hasPlaceholder = true;
                break;
            }
        }

        if (!hasPlaceholder) return;

        String replacedText = originalText;
        for (Map.Entry<String, String> entry : data.entrySet()) {
            if ("签名图片".equals(entry.getKey())) continue;
            String placeholder = "{{" + entry.getKey() + "}}";
            String value = entry.getValue() != null ? entry.getValue() : "";
            replacedText = replacedText.replace(placeholder, value);
        }

        // 清除原有runs并创建新的
        int runsSize = paragraph.getRuns().size();
        for (int i = runsSize - 1; i >= 0; i--) {
            paragraph.removeRun(i);
        }

        XWPFRun newRun = paragraph.createRun();
        newRun.setText(replacedText);
        applyRunFormat(newRun, fontFamily, fontSize, isBold, isItalic, underlinePattern, color);
    }

    /**
     * 将签名图片插入到段落中，保留前后文字
     */
    private void replaceWithImagePreservingText(XWPFParagraph paragraph, String originalText, String base64Data, 
            Map<String, String> data, String fontFamily, int fontSize, boolean isBold, boolean isItalic, 
            UnderlinePatterns underlinePattern, String color) {
        try {
            // 清除原有runs
            int runsSize = paragraph.getRuns().size();
            for (int i = runsSize - 1; i >= 0; i--) {
                paragraph.removeRun(i);
            }

            // 分割文本：签名图片前后的内容
            int imgIndex = originalText.indexOf("{{签名图片}}");
            String beforeImg = originalText.substring(0, imgIndex);
            String afterImg = originalText.substring(imgIndex + "{{签名图片}}".length());

            // 替换前后文字中的其他占位符
            for (Map.Entry<String, String> entry : data.entrySet()) {
                if ("签名图片".equals(entry.getKey())) continue;
                String placeholder = "{{" + entry.getKey() + "}}";
                String value = entry.getValue() != null ? entry.getValue() : "";
                beforeImg = beforeImg.replace(placeholder, value);
                afterImg = afterImg.replace(placeholder, value);
            }

            // 添加签名图片前的文字
            if (!beforeImg.isEmpty()) {
                XWPFRun beforeRun = paragraph.createRun();
                beforeRun.setText(beforeImg);
                applyRunFormat(beforeRun, fontFamily, fontSize, isBold, isItalic, underlinePattern, color);
            }

            // 插入签名图片
            if (base64Data != null && base64Data.startsWith("data:image")) {
                String base64Content = base64Data;
                int pictureType = XWPFDocument.PICTURE_TYPE_PNG;
                
                if (base64Data.contains(",")) {
                    String[] parts = base64Data.split(",");
                    String header = parts[0].toLowerCase();
                    base64Content = parts[1];
                    
                    if (header.contains("jpeg") || header.contains("jpg")) {
                        pictureType = XWPFDocument.PICTURE_TYPE_JPEG;
                    } else if (header.contains("gif")) {
                        pictureType = XWPFDocument.PICTURE_TYPE_GIF;
                    }
                }

                byte[] imageBytes = Base64.getDecoder().decode(base64Content);
                XWPFRun imgRun = paragraph.createRun();
                try (ByteArrayInputStream bis = new ByteArrayInputStream(imageBytes)) {
                    imgRun.addPicture(bis, pictureType, "signature.png", 
                        Units.toEMU(150), Units.toEMU(50));
                }
            } else {
                // 没有签名图片时显示占位符
                XWPFRun placeholderRun = paragraph.createRun();
                placeholderRun.setText("[签名]");
                applyRunFormat(placeholderRun, fontFamily, fontSize, isBold, isItalic, underlinePattern, color);
            }

            // 添加签名图片后的文字
            if (!afterImg.isEmpty()) {
                XWPFRun afterRun = paragraph.createRun();
                afterRun.setText(afterImg);
                applyRunFormat(afterRun, fontFamily, fontSize, isBold, isItalic, underlinePattern, color);
            }
        } catch (Exception e) {
            // 处理失败时，回退到简单替换
            int runsSize = paragraph.getRuns().size();
            for (int i = runsSize - 1; i >= 0; i--) {
                paragraph.removeRun(i);
            }
            XWPFRun newRun = paragraph.createRun();
            newRun.setText(originalText.replace("{{签名图片}}", "[签名]"));
            applyRunFormat(newRun, fontFamily, fontSize, isBold, isItalic, underlinePattern, color);
        }
    }

    /**
     * 应用格式到Run
     */
    private void applyRunFormat(XWPFRun run, String fontFamily, int fontSize, boolean isBold, 
            boolean isItalic, UnderlinePatterns underlinePattern, String color) {
        if (fontFamily != null) {
            run.setFontFamily(fontFamily);
        }
        if (fontSize > 0) {
            run.setFontSize(fontSize);
        }
        run.setBold(isBold);
        run.setItalic(isItalic);
        if (underlinePattern != null && underlinePattern != UnderlinePatterns.NONE) {
            run.setUnderline(underlinePattern);
        }
        if (color != null) {
            run.setColor(color);
        }
    }
    
    private static final ObjectMapper objectMapper = new ObjectMapper();
    
    /**
     * 根据模板生成Excel文件（支持签名图片）
     */
    public byte[] generateExcel(Map<String, String> data) throws IOException {
        Path templatePath = Paths.get(uploadDir, "templates", EXCEL_TEMPLATE_FILENAME);
        if (!Files.exists(templatePath)) {
            throw new FileNotFoundException("应聘登记表Excel模板文件不存在，请先上传模板");
        }

        try (FileInputStream fis = new FileInputStream(templatePath.toFile());
             XSSFWorkbook workbook = new XSSFWorkbook(fis);
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {

            // 遍历所有sheet
            for (int i = 0; i < workbook.getNumberOfSheets(); i++) {
                XSSFSheet sheet = workbook.getSheetAt(i);
                // 先填充列表数据（教育经历、工作经历、家庭关系）
                fillListData(sheet, data);
                // 再替换其他占位符
                replaceExcelPlaceholders(sheet, data, workbook);
            }

            workbook.write(baos);
            return baos.toByteArray();
        }
    }
    
    /**
     * 填充列表数据（教育经历、工作经历、家庭关系）
     */
    private void fillListData(XSSFSheet sheet, Map<String, String> data) {
        try {
            // 教育经历
            String eduJson = data.get("教育经历");
            if (eduJson != null && !eduJson.isEmpty() && !"[]".equals(eduJson)) {
                List<Map<String, String>> eduList = objectMapper.readValue(eduJson, new TypeReference<List<Map<String, String>>>(){});
                fillEducationHistory(sheet, eduList);
            }
            
            // 工作经历
            String workJson = data.get("工作经历");
            if (workJson != null && !workJson.isEmpty() && !"[]".equals(workJson)) {
                List<Map<String, String>> workList = objectMapper.readValue(workJson, new TypeReference<List<Map<String, String>>>(){});
                fillWorkHistory(sheet, workList);
            }
            
            // 家庭关系
            String familyJson = data.get("家庭关系");
            if (familyJson != null && !familyJson.isEmpty() && !"[]".equals(familyJson)) {
                List<Map<String, String>> familyList = objectMapper.readValue(familyJson, new TypeReference<List<Map<String, String>>>(){});
                fillFamilyMembers(sheet, familyList);
            }
        } catch (Exception e) {
            // 解析失败忽略
        }
    }
    
    /**
     * 填充教育经历
     */
    private void fillEducationHistory(XSSFSheet sheet, List<Map<String, String>> eduList) {
        // 查找教育经历标题行（包含"教育起止日期"的行）
        int headerRowNum = findRowContaining(sheet, "教育起止日期");
        if (headerRowNum < 0) return;
        
        // 从标题行获取各列的位置
        Row headerRow = sheet.getRow(headerRowNum);
        int periodCol = findColumnContaining(headerRow, "教育起止日期");
        int schoolCol = findColumnContaining(headerRow, "毕业学校");
        int majorCol = findColumnContaining(headerRow, "所学专业");
        int degreeCol = findColumnContaining(headerRow, "学历");
        
        // 从标题行下一行开始填充
        for (int i = 0; i < eduList.size() && i < 5; i++) {
            Map<String, String> edu = eduList.get(i);
            Row row = sheet.getRow(headerRowNum + 1 + i);
            if (row == null) continue;
            
            // 前端使用 period 字段存储起止日期
            String period = edu.get("period") != null ? edu.get("period") : "";
            String school = edu.get("school") != null ? edu.get("school") : "";
            String major = edu.get("major") != null ? edu.get("major") : "";
            // 前端使用 degree 字段存储学历
            String degree = edu.get("degree") != null ? edu.get("degree") : "";
            
            // 填充单元格（根据标题行动态确定列位置）
            if (periodCol >= 0) setCellValue(row, periodCol, period);
            if (schoolCol >= 0) setCellValue(row, schoolCol, school);
            if (majorCol >= 0) setCellValue(row, majorCol, major);
            if (degreeCol >= 0) setCellValue(row, degreeCol, degree);
        }
    }
    
    /**
     * 填充工作经历
     */
    private void fillWorkHistory(XSSFSheet sheet, List<Map<String, String>> workList) {
        // 查找工作经历标题行（包含"工作起止日期"的行）
        int headerRowNum = findRowContaining(sheet, "工作起止日期");
        if (headerRowNum < 0) return;
        
        // 从标题行获取各列的位置
        Row headerRow = sheet.getRow(headerRowNum);
        int periodCol = findColumnContaining(headerRow, "工作起止日期");
        int companyCol = findColumnContaining(headerRow, "工作单位");
        int positionCol = findColumnContaining(headerRow, "部门");
        int referenceCol = findColumnContaining(headerRow, "证明人");
        
        for (int i = 0; i < workList.size() && i < 5; i++) {
            Map<String, String> work = workList.get(i);
            Row row = sheet.getRow(headerRowNum + 1 + i);
            if (row == null) continue;
            
            // 前端使用 period 字段存储起止日期
            String period = work.get("period") != null ? work.get("period") : "";
            String company = work.get("company") != null ? work.get("company") : "";
            String position = work.get("position") != null ? work.get("position") : "";
            // 前端使用 reference 字段存储证明人
            String reference = work.get("reference") != null ? work.get("reference") : "";
            
            if (periodCol >= 0) setCellValue(row, periodCol, period);
            if (companyCol >= 0) setCellValue(row, companyCol, company);
            if (positionCol >= 0) setCellValue(row, positionCol, position);
            if (referenceCol >= 0) setCellValue(row, referenceCol, reference);
        }
    }
    
    /**
     * 填充家庭关系
     */
    private void fillFamilyMembers(XSSFSheet sheet, List<Map<String, String>> familyList) {
        // 查找家庭关系标题行（包含"成员姓名"的行）
        int headerRowNum = findRowContaining(sheet, "成员姓名");
        if (headerRowNum < 0) return;
        
        // 从标题行获取各列的位置
        Row headerRow = sheet.getRow(headerRowNum);
        int nameCol = findColumnContaining(headerRow, "成员姓名");
        int relationCol = findColumnContaining(headerRow, "关系");
        int workCol = findColumnContaining(headerRow, "工作单位");
        int phoneCol = findColumnContaining(headerRow, "联系电话");
        
        for (int i = 0; i < familyList.size() && i < 5; i++) {
            Map<String, String> family = familyList.get(i);
            Row row = sheet.getRow(headerRowNum + 1 + i);
            if (row == null) continue;
            
            String name = family.get("name") != null ? family.get("name") : "";
            String relation = family.get("relation") != null ? family.get("relation") : "";
            String work = family.get("work") != null ? family.get("work") : "";
            String phone = family.get("phone") != null ? family.get("phone") : "";
            
            if (nameCol >= 0) setCellValue(row, nameCol, name);
            if (relationCol >= 0) setCellValue(row, relationCol, relation);
            if (workCol >= 0) setCellValue(row, workCol, work);
            if (phoneCol >= 0) setCellValue(row, phoneCol, phone);
        }
    }
    
    /**
     * 查找行中包含指定文本的列索引（优先精确匹配）
     */
    private int findColumnContaining(Row row, String text) {
        if (row == null) return -1;
        // 第一遍：精确匹配
        for (Cell cell : row) {
            if (cell.getCellType() == CellType.STRING) {
                String value = cell.getStringCellValue();
                if (value != null && value.trim().equals(text)) {
                    return cell.getColumnIndex();
                }
            }
        }
        // 第二遍：包含匹配
        for (Cell cell : row) {
            if (cell.getCellType() == CellType.STRING) {
                String value = cell.getStringCellValue();
                if (value != null && value.contains(text)) {
                    return cell.getColumnIndex();
                }
            }
        }
        return -1;
    }
    
    /**
     * 直接设置单元格值（不检查是否为空）
     */
    private void setCellValue(Row row, int colIndex, String value) {
        if (value == null || value.isEmpty()) return;
        Cell cell = row.getCell(colIndex);
        if (cell == null) {
            cell = row.createCell(colIndex);
        }
        cell.setCellValue(value);
    }
    
    /**
     * 查找包含指定文本的行号
     */
    private int findRowContaining(XSSFSheet sheet, String text) {
        for (int i = 0; i <= sheet.getLastRowNum(); i++) {
            Row row = sheet.getRow(i);
            if (row == null) continue;
            for (Cell cell : row) {
                if (cell.getCellType() == CellType.STRING) {
                    String value = cell.getStringCellValue();
                    if (value != null && value.contains(text)) {
                        return i;
                    }
                }
            }
        }
        return -1;
    }
    
    /**
     * 如果单元格为空或只有空白则填充值
     */
    private void fillCellIfEmpty(Row row, int colIndex, String value) {
        Cell cell = row.getCell(colIndex);
        if (cell == null) {
            cell = row.createCell(colIndex);
        }
        String current = "";
        if (cell.getCellType() == CellType.STRING) {
            current = cell.getStringCellValue();
        }
        if (current == null || current.trim().isEmpty() || "-".equals(current.trim())) {
            cell.setCellValue(value);
        }
    }
    
    /**
     * 替换Excel中的占位符
     */
    private void replaceExcelPlaceholders(XSSFSheet sheet, Map<String, String> data, XSSFWorkbook workbook) {
        for (Row row : sheet) {
            for (Cell cell : row) {
                if (cell.getCellType() == CellType.STRING) {
                    String cellValue = cell.getStringCellValue();
                    if (cellValue == null || cellValue.isEmpty()) continue;
                    
                    String newValue = cellValue;
                    boolean hasChanges = false;
                    
                    // 处理复选框字段（能/不能、有/没有等）
                    newValue = replaceCheckboxFields(newValue, data);
                    if (!newValue.equals(cellValue)) {
                        hasChanges = true;
                    }
                    
                    // 检查是否有占位符
                    if (newValue.contains("{{")) {
                        // 检查是否有签名图片占位符
                        if (newValue.contains("{{签名图片}}")) {
                            String signatureData = data.get("签名图片");
                            // 替换其他占位符
                            for (Map.Entry<String, String> entry : data.entrySet()) {
                                if ("签名图片".equals(entry.getKey())) continue;
                                String placeholder = "{{" + entry.getKey() + "}}";
                                String value = entry.getValue() != null ? entry.getValue() : "";
                                newValue = newValue.replace(placeholder, value);
                            }
                            // 将签名图片占位符替换为空格（图片会覆盖显示）
                            newValue = newValue.replace("{{签名图片}}", "        ");
                            cell.setCellValue(newValue);
                            
                            // 插入签名图片
                            if (signatureData != null && signatureData.startsWith("data:image")) {
                                insertExcelImageAtPlaceholder(sheet, cell, cellValue, signatureData, workbook);
                            }
                            continue;
                        }
                        
                        // 替换复选框占位符（生成 □有 □没有 格式）
                        newValue = replaceCheckboxPlaceholders(newValue, data);
                        
                        // 替换其他占位符
                        for (Map.Entry<String, String> entry : data.entrySet()) {
                            if ("签名图片".equals(entry.getKey())) continue;
                            String placeholder = "{{" + entry.getKey() + "}}";
                            String value = entry.getValue() != null ? entry.getValue() : "";
                            newValue = newValue.replace(placeholder, value);
                        }
                        hasChanges = true;
                    }
                    
                    if (hasChanges) {
                        cell.setCellValue(newValue);
                    }
                }
            }
        }
    }
    
    /**
     * 替换复选框占位符（生成 □有 □没有 或 □能 □不能 格式）
     */
    private String replaceCheckboxPlaceholders(String text, Map<String, String> data) {
        String result = text;
        
        // {{是否有传染病}} -> □有 ☑没有 或 ☑有 □没有
        if (result.contains("{{是否有传染病}}")) {
            String value = data.get("是否有传染病");
            String replacement;
            if ("有".equals(value)) {
                replacement = "☑有 □没有";
            } else {
                replacement = "□有 ☑没有";
            }
            result = result.replace("{{是否有传染病}}", replacement);
        }
        
        // {{是否有重大疾病}} -> □有 ☑没有 或 ☑有 □没有
        if (result.contains("{{是否有重大疾病}}")) {
            String value = data.get("是否有重大疾病");
            String replacement;
            if ("有".equals(value)) {
                replacement = "☑有 □没有";
            } else {
                replacement = "□有 ☑没有";
            }
            result = result.replace("{{是否有重大疾病}}", replacement);
        }
        
        // {{能否接受加班}} -> □能 ☑不能 或 ☑能 □不能
        if (result.contains("{{能否接受加班}}")) {
            String value = data.get("能否接受加班");
            String replacement;
            if ("能".equals(value)) {
                replacement = "☑能 □不能";
            } else {
                replacement = "□能 ☑不能";
            }
            result = result.replace("{{能否接受加班}}", replacement);
        }
        
        // {{能否接受出差}} -> □能 ☑不能 或 ☑能 □不能
        if (result.contains("{{能否接受出差}}")) {
            String value = data.get("能否接受出差");
            String replacement;
            if ("能".equals(value)) {
                replacement = "☑能 □不能";
            } else {
                replacement = "□能 ☑不能";
            }
            result = result.replace("{{能否接受出差}}", replacement);
        }
        
        // {{能否接受调岗}} -> □能 ☑不能 或 ☑能 □不能
        if (result.contains("{{能否接受调岗}}")) {
            String value = data.get("能否接受调岗");
            String replacement;
            if ("能".equals(value)) {
                replacement = "☑能 □不能";
            } else {
                replacement = "□能 ☑不能";
            }
            result = result.replace("{{能否接受调岗}}", replacement);
        }
        
        // {{外语水平}} -> □熟练 □一般 □不会
        if (result.contains("{{外语水平}}")) {
            String value = data.get("外语水平");
            String replacement;
            if ("熟练".equals(value)) {
                replacement = "☑熟练 □一般 □不会";
            } else if ("一般".equals(value)) {
                replacement = "□熟练 ☑一般 □不会";
            } else if ("不会".equals(value)) {
                replacement = "□熟练 □一般 ☑不会";
            } else {
                replacement = "□熟练 □一般 □不会";
            }
            result = result.replace("{{外语水平}}", replacement);
        }
        
        // {{电脑软件技能}} -> □Word □Excel □PPT □AutoCAD
        if (result.contains("{{电脑软件技能}}")) {
            String value = data.get("电脑软件技能");
            StringBuilder sb = new StringBuilder();
            sb.append(value != null && value.contains("Word") ? "☑Word " : "□Word ");
            sb.append(value != null && value.contains("Excel") ? "☑Excel " : "□Excel ");
            sb.append(value != null && value.contains("PPT") ? "☑PPT " : "□PPT ");
            sb.append(value != null && value.contains("AutoCAD") ? "☑AutoCAD" : "□AutoCAD");
            result = result.replace("{{电脑软件技能}}", sb.toString());
        }
        
        // {{是否有亲属在公司任职}} -> □无 □有
        if (result.contains("{{是否有亲属在公司任职}}")) {
            String value = data.get("是否有亲属在公司任职");
            String replacement;
            if ("是".equals(value) || "有".equals(value)) {
                replacement = "□无 ☑有";
            } else {
                replacement = "☑无 □有";
            }
            result = result.replace("{{是否有亲属在公司任职}}", replacement);
        }
        
        return result;
    }
    
    /**
     * 替换复选框字段（支持 □ 和 ☐ 两种未选中符号）
     */
    private String replaceCheckboxFields(String text, Map<String, String> data) {
        String result = text;
        // 先统一将 ☐ (U+2610) 替换为 □ (U+25A1)，方便后续处理
        result = result.replace("☐", "□");
        
        // 能否接受加班
        String canOvertime = data.get("能否接受加班");
        if (canOvertime != null) {
            if ("能".equals(canOvertime)) {
                result = result.replace("□能", "☑能");
            } else if ("不能".equals(canOvertime)) {
                result = result.replace("□不能", "☑不能");
            }
        }
        
        // 能否接受出差
        String canBusinessTrip = data.get("能否接受出差");
        if (canBusinessTrip != null) {
            if ("能".equals(canBusinessTrip)) {
                result = result.replace("□能", "☑能");
            } else if ("不能".equals(canBusinessTrip)) {
                result = result.replace("□不能", "☑不能");
            }
        }
        
        // 能否接受调岗
        String canTransfer = data.get("能否接受调岗");
        if (canTransfer != null) {
            if ("能".equals(canTransfer)) {
                result = result.replace("□能", "☑能");
            } else if ("不能".equals(canTransfer)) {
                result = result.replace("□不能", "☑不能");
            }
        }
        
        // 是否有传染病
        String hasInfectiousDisease = data.get("是否有传染病");
        if (hasInfectiousDisease != null) {
            if ("有".equals(hasInfectiousDisease)) {
                result = result.replace("□有", "☑有");
            } else if ("没有".equals(hasInfectiousDisease)) {
                result = result.replace("□没有", "☑没有");
            }
        }
        
        // 是否有重大疾病
        String hasMajorDisease = data.get("是否有重大疾病");
        if (hasMajorDisease != null) {
            if ("有".equals(hasMajorDisease)) {
                result = result.replace("□有", "☑有");
            } else if ("没有".equals(hasMajorDisease)) {
                result = result.replace("□没有", "☑没有");
            }
        }
        
        // 外语水平
        String foreignLanguage = data.get("外语水平");
        if (foreignLanguage != null) {
            if ("熟练".equals(foreignLanguage)) {
                result = result.replace("□熟练", "☑熟练");
            } else if ("一般".equals(foreignLanguage)) {
                result = result.replace("□一般", "☑一般");
            } else if ("不会".equals(foreignLanguage)) {
                result = result.replace("□不会", "☑不会");
            }
        }
        
        // 电脑软件技能（多选，逗号分隔）
        String computerSkills = data.get("电脑软件技能");
        if (computerSkills != null) {
            if (computerSkills.contains("Word")) {
                result = result.replace("□Word", "☑Word");
            }
            if (computerSkills.contains("Excel")) {
                result = result.replace("□Excel", "☑Excel");
            }
            if (computerSkills.contains("PPT")) {
                result = result.replace("□PPT", "☑PPT");
            }
            if (computerSkills.contains("AutoCAD")) {
                result = result.replace("□AutoCAD", "☑AutoCAD");
            }
        }
        
        // 是否有亲属在公司任职
        String hasRelativeInCompany = data.get("是否有亲属在公司任职");
        if (hasRelativeInCompany != null) {
            if ("是".equals(hasRelativeInCompany) || "有".equals(hasRelativeInCompany)) {
                result = result.replace("□有", "☑有");
            } else {
                result = result.replace("□无", "☑无");
            }
        }
        
        return result;
    }
    
    /**
     * 在Excel单元格的签名图片占位符位置插入图片（不改变原有格式，只替换占位符为图片）
     */
    private void insertExcelImageAtPlaceholder(XSSFSheet sheet, Cell cell, String originalValue, String base64Data, XSSFWorkbook workbook) {
        try {
            String base64Content = base64Data;
            int pictureType = Workbook.PICTURE_TYPE_PNG;
            
            if (base64Data.contains(",")) {
                String[] parts = base64Data.split(",");
                String header = parts[0].toLowerCase();
                base64Content = parts[1];
                
                if (header.contains("jpeg") || header.contains("jpg")) {
                    pictureType = Workbook.PICTURE_TYPE_JPEG;
                }
            }

            byte[] imageBytes = Base64.getDecoder().decode(base64Content);
            int pictureIdx = workbook.addPicture(imageBytes, pictureType);
            
            XSSFDrawing drawing = sheet.createDrawingPatriarch();
            
            // 创建锚点 - 使用绝对定位，不干扰单元格原有布局
            // 图片将浮动在单元格上方，不会改变单元格内容的对齐方式
            XSSFClientAnchor anchor = workbook.getCreationHelper().createClientAnchor();
            // 设置图片起始位置（签名：后面的位置）
            anchor.setCol1(cell.getColumnIndex() + 1);  // 从下一列开始（跳过"签名："）
            anchor.setRow1(cell.getRowIndex());
            anchor.setDx1(0);
            anchor.setDy1(100000);  // 垂直居中偏移
            anchor.setCol2(cell.getColumnIndex() + 3);  // 跨越2列宽度
            anchor.setRow2(cell.getRowIndex() + 1);
            anchor.setDx2(0);
            anchor.setDy2(0);
            anchor.setAnchorType(ClientAnchor.AnchorType.DONT_MOVE_AND_RESIZE);
            
            XSSFPicture picture = drawing.createPicture(anchor, pictureIdx);
            // 不调用resize，保持anchor定义的大小
        } catch (Exception e) {
            // 图片插入失败时不做处理，保留空格占位
        }
    }
}
