package com.hr.service;

import org.apache.poi.ss.usermodel.*;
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
import java.util.List;
import java.util.Map;

@Service
public class BackgroundCheckTemplateService {

    @Value("${file.upload-path:/app/uploads}")
    private String uploadDir;

    private static final String WORD_TEMPLATE_FILENAME = "background_template.docx";
    private static final String EXCEL_TEMPLATE_FILENAME = "background_template.xlsx";
    
    private final ObjectMapper objectMapper = new ObjectMapper();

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
     * 根据模板生成Excel文件
     */
    public byte[] generateExcel(Map<String, String> data) throws IOException {
        Path templatePath = Paths.get(uploadDir, "templates", EXCEL_TEMPLATE_FILENAME);
        if (!Files.exists(templatePath)) {
            throw new FileNotFoundException("背景调查模板文件不存在，请先上传模板");
        }

        try (FileInputStream fis = new FileInputStream(templatePath.toFile());
             XSSFWorkbook workbook = new XSSFWorkbook(fis);
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {

            // 处理每个sheet
            for (int i = 0; i < workbook.getNumberOfSheets(); i++) {
                XSSFSheet sheet = workbook.getSheetAt(i);
                
                // 填充循环列表数据
                fillLoopData(sheet, data);
                
                // 替换普通占位符
                replaceExcelPlaceholders(sheet, data);
            }

            workbook.write(baos);
            return baos.toByteArray();
        }
    }

    /**
     * 根据模板生成Word文件
     */
    public byte[] generateWord(Map<String, String> data) throws IOException {
        Path templatePath = Paths.get(uploadDir, "templates", WORD_TEMPLATE_FILENAME);
        if (!Files.exists(templatePath)) {
            throw new FileNotFoundException("背景调查模板文件不存在，请先上传模板");
        }

        try (FileInputStream fis = new FileInputStream(templatePath.toFile());
             XWPFDocument document = new XWPFDocument(fis);
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {

            // 解析联系人和访谈记录数据
            List<Map<String, String>> contactList = null;
            List<Map<String, String>> interviewList = null;
            try {
                String contactsJson = data.get("联系人信息");
                if (contactsJson != null && !contactsJson.isEmpty() && !"[]".equals(contactsJson)) {
                    contactList = objectMapper.readValue(contactsJson, new TypeReference<List<Map<String, String>>>(){});
                }
                String interviewsJson = data.get("访谈记录");
                if (interviewsJson != null && !interviewsJson.isEmpty() && !"[]".equals(interviewsJson)) {
                    interviewList = objectMapper.readValue(interviewsJson, new TypeReference<List<Map<String, String>>>(){});
                }
            } catch (Exception e) {
                e.printStackTrace();
            }

            // 替换段落中的占位符
            for (XWPFParagraph paragraph : document.getParagraphs()) {
                replacePlaceholders(paragraph, data);
            }

            // 替换表格中的占位符并处理循环列表
            for (XWPFTable table : document.getTables()) {
                // 检查是否是联系人表格
                if (isContactsTable(table)) {
                    fillWordContactsTable(table, contactList);
                } else if (isInterviewTable(table)) {
                    // 填充访谈记录表格（支持同一表格多条记录）
                    fillWordInterviewTableMultiple(table, interviewList);
                }
                // 处理普通占位符替换
                processWordTable(table, data);
            }

            document.write(baos);
            return baos.toByteArray();
        }
    }
    
    /**
     * 检查是否是联系人表格
     */
    private boolean isContactsTable(XWPFTable table) {
        if (table.getRows().isEmpty()) return false;
        // 检查所有行，因为表头可能不在第一行（可能有"联系人信息"标题行）
        for (XWPFTableRow row : table.getRows()) {
            String rowText = getRowText(row);
            if (rowText.contains("联系人") && rowText.contains("单位职务") && rowText.contains("工作关系")) {
                return true;
            }
        }
        return false;
    }
    
    /**
     * 检查是否是访谈记录表格
     */
    private boolean isInterviewTable(XWPFTable table) {
        if (table.getRows().isEmpty()) return false;
        for (XWPFTableRow row : table.getRows()) {
            String rowText = getRowText(row);
            if (rowText.contains("被调查人") || rowText.contains("访谈记录")) {
                return true;
            }
        }
        return false;
    }
    
    /**
     * 获取行的所有文本
     */
    private String getRowText(XWPFTableRow row) {
        StringBuilder sb = new StringBuilder();
        for (XWPFTableCell cell : row.getTableCells()) {
            sb.append(cell.getText()).append(" ");
        }
        return sb.toString();
    }
    
    /**
     * 填充Word联系人表格
     */
    private void fillWordContactsTable(XWPFTable table, List<Map<String, String>> contactList) {
        if (contactList == null || contactList.isEmpty()) return;
        
        // 查找包含"联系人"、"单位职务"的表头行（可能不是第一行）
        int headerRowIdx = -1;
        for (int r = 0; r < table.getRows().size(); r++) {
            String rowText = getRowText(table.getRow(r));
            if (rowText.contains("联系人") && rowText.contains("单位职务") && rowText.contains("工作关系")) {
                headerRowIdx = r;
                break;
            }
        }
        
        if (headerRowIdx < 0) return;
        
        // 找到表头行的列索引
        XWPFTableRow headerRow = table.getRow(headerRowIdx);
        int nameCol = -1, positionCol = -1, relationCol = -1, phoneCol = -1;
        
        for (int i = 0; i < headerRow.getTableCells().size(); i++) {
            String cellText = headerRow.getCell(i).getText();
            if (cellText.contains("联系人") && !cellText.contains("信息")) nameCol = i;
            else if (cellText.contains("单位职务")) positionCol = i;
            else if (cellText.contains("工作关系")) relationCol = i;
            else if (cellText.contains("联系方式")) phoneCol = i;
        }
        
        // 从表头行的下一行开始填充数据
        for (int i = 0; i < contactList.size() && headerRowIdx + 1 + i < table.getRows().size(); i++) {
            Map<String, String> contact = contactList.get(i);
            XWPFTableRow dataRow = table.getRow(headerRowIdx + 1 + i);
            
            if (nameCol >= 0 && nameCol < dataRow.getTableCells().size()) {
                setWordCellText(dataRow.getCell(nameCol), contact.get("name"));
            }
            if (positionCol >= 0 && positionCol < dataRow.getTableCells().size()) {
                setWordCellText(dataRow.getCell(positionCol), contact.get("position"));
            }
            if (relationCol >= 0 && relationCol < dataRow.getTableCells().size()) {
                setWordCellText(dataRow.getCell(relationCol), contact.get("relation"));
            }
            if (phoneCol >= 0 && phoneCol < dataRow.getTableCells().size()) {
                setWordCellText(dataRow.getCell(phoneCol), contact.get("phone"));
            }
        }
    }
    
    /**
     * 填充Word访谈记录表格（支持多条记录）
     * 查找表格中所有"姓名"标签，每个对应一条记录
     */
    private void fillWordInterviewTableMultiple(XWPFTable table, List<Map<String, String>> interviewList) {
        if (interviewList == null || interviewList.isEmpty()) return;
        
        // 找到所有"姓名"标签的行索引（每个对应一条记录的开始）
        java.util.List<Integer> recordStartRows = new java.util.ArrayList<>();
        for (int rowIdx = 0; rowIdx < table.getRows().size(); rowIdx++) {
            XWPFTableRow row = table.getRow(rowIdx);
            for (XWPFTableCell cell : row.getTableCells()) {
                String cellText = cell.getText();
                // 查找"姓名"标签（排除"被调查人姓名"）
                if (cellText != null && cellText.contains("姓名") && !cellText.contains("被调查")) {
                    recordStartRows.add(rowIdx);
                    break;
                }
            }
        }
        
        // 为每条记录填充数据
        for (int recordIdx = 0; recordIdx < Math.min(recordStartRows.size(), interviewList.size()); recordIdx++) {
            Map<String, String> record = interviewList.get(recordIdx);
            int startRow = recordStartRows.get(recordIdx);
            int endRow = (recordIdx + 1 < recordStartRows.size()) ? recordStartRows.get(recordIdx + 1) : table.getRows().size();
            
            // 填充这个记录区域的数据
            fillInterviewRecordSection(table, startRow, endRow, record);
        }
    }
    
    /**
     * 填充单个访谈记录区域
     */
    private void fillInterviewRecordSection(XWPFTable table, int startRow, int endRow, Map<String, String> record) {
        for (int rowIdx = startRow; rowIdx < endRow; rowIdx++) {
            XWPFTableRow row = table.getRow(rowIdx);
            for (int i = 0; i < row.getTableCells().size(); i++) {
                XWPFTableCell cell = row.getCell(i);
                String cellText = cell.getText();
                
                // 查找标签单元格，填充右边的值单元格
                if (i + 1 < row.getTableCells().size()) {
                    XWPFTableCell valueCell = row.getCell(i + 1);
                    
                    if (cellText.contains("姓名") && !cellText.contains("被调查")) {
                        setWordCellText(valueCell, record.get("name"));
                    } else if (cellText.contains("固定电话")) {
                        setWordCellText(valueCell, record.get("landline"));
                    } else if (cellText.contains("单位") && !cellText.contains("职务")) {
                        setWordCellText(valueCell, record.get("company"));
                    } else if (cellText.contains("移动电话")) {
                        setWordCellText(valueCell, record.get("mobile"));
                    } else if (cellText.contains("职务") && !cellText.contains("单位")) {
                        setWordCellText(valueCell, record.get("position"));
                    } else if (cellText.contains("与被调查人关系")) {
                        setWordCellText(valueCell, record.get("relation"));
                    } else if (cellText.contains("访谈人") && !cellText.contains("关系") && !cellText.contains("日期")) {
                        setWordCellText(valueCell, record.get("interviewer"));
                    } else if (cellText.contains("访谈日期")) {
                        setWordCellText(valueCell, record.get("interviewDate"));
                    }
                }
                
                // 访谈记录内容区域
                if (cellText.contains("访谈记录") && !cellText.contains("表")) {
                    if (rowIdx + 1 < endRow) {
                        XWPFTableRow nextRow = table.getRow(rowIdx + 1);
                        if (!nextRow.getTableCells().isEmpty()) {
                            setWordCellText(nextRow.getCell(0), record.get("content"));
                        }
                    }
                }
            }
        }
    }
    
    /**
     * 设置Word单元格文本，保留原有格式
     */
    private void setWordCellText(XWPFTableCell cell, String text) {
        if (cell == null || text == null || text.isEmpty()) return;
        
        // 获取第一个段落
        if (cell.getParagraphs().isEmpty()) return;
        XWPFParagraph p = cell.getParagraphs().get(0);
        
        // 保存原有格式信息
        String fontFamily = null;
        int fontSize = -1;
        boolean isBold = false;
        String color = null;
        
        // 从现有run获取格式
        if (!p.getRuns().isEmpty()) {
            XWPFRun firstRun = p.getRuns().get(0);
            fontFamily = firstRun.getFontFamily();
            fontSize = firstRun.getFontSize();
            isBold = firstRun.isBold();
            color = firstRun.getColor();
        }
        
        // 如果没有获取到字号，使用默认值
        if (fontSize <= 0) {
            fontSize = 10; // 默认字号
        }
        if (fontFamily == null || fontFamily.isEmpty()) {
            fontFamily = "宋体"; // 默认字体
        }
        
        // 清除现有内容
        for (int i = p.getRuns().size() - 1; i >= 0; i--) {
            p.removeRun(i);
        }
        
        // 创建新run并应用格式
        XWPFRun newRun = p.createRun();
        newRun.setText(text);
        newRun.setFontFamily(fontFamily);
        newRun.setFontSize(fontSize);
        newRun.setBold(isBold);
        if (color != null) newRun.setColor(color);
    }

    /**
     * 处理Word表格（包括循环列表）
     */
    private void processWordTable(XWPFTable table, Map<String, String> data) {
        for (XWPFTableRow row : table.getRows()) {
            for (XWPFTableCell cell : row.getTableCells()) {
                for (XWPFParagraph paragraph : cell.getParagraphs()) {
                    replacePlaceholders(paragraph, data);
                }
            }
        }
    }

    /**
     * 替换Word段落中的占位符，保留原有格式
     */
    private void replacePlaceholders(XWPFParagraph paragraph, Map<String, String> data) {
        String text = paragraph.getText();
        if (text == null || text.isEmpty()) return;

        for (Map.Entry<String, String> entry : data.entrySet()) {
            String placeholder = "{{" + entry.getKey() + "}}";
            if (text.contains(placeholder)) {
                String value = entry.getValue() != null ? entry.getValue() : "";
                
                // 保存原有格式信息
                String fontFamily = null;
                int fontSize = -1;
                boolean isBold = false;
                boolean isItalic = false;
                String color = null;
                UnderlinePatterns underline = null;
                
                if (!paragraph.getRuns().isEmpty()) {
                    XWPFRun firstRun = paragraph.getRuns().get(0);
                    fontFamily = firstRun.getFontFamily();
                    fontSize = firstRun.getFontSize();
                    isBold = firstRun.isBold();
                    isItalic = firstRun.isItalic();
                    color = firstRun.getColor();
                    underline = firstRun.getUnderline();
                }
                
                // 使用默认值
                if (fontSize <= 0) fontSize = 10;
                if (fontFamily == null || fontFamily.isEmpty()) fontFamily = "宋体";
                
                // 清除所有runs并重新创建
                while (paragraph.getRuns().size() > 0) {
                    paragraph.removeRun(0);
                }
                
                String newText = text.replace(placeholder, value);
                XWPFRun newRun = paragraph.createRun();
                newRun.setText(newText);
                
                // 应用原有格式
                newRun.setFontFamily(fontFamily);
                newRun.setFontSize(fontSize);
                newRun.setBold(isBold);
                newRun.setItalic(isItalic);
                if (color != null) newRun.setColor(color);
                if (underline != null) newRun.setUnderline(underline);
                
                text = newText;
            }
        }
    }

    /**
     * 填充Excel循环列表数据
     */
    private void fillLoopData(XSSFSheet sheet, Map<String, String> data) {
        try {
            // 填充联系人信息
            String contactsJson = data.get("联系人信息");
            if (contactsJson != null && !contactsJson.isEmpty() && !"[]".equals(contactsJson)) {
                List<Map<String, String>> contactList = objectMapper.readValue(contactsJson, new TypeReference<List<Map<String, String>>>(){});
                fillContacts(sheet, contactList);
            }
            
            // 填充访谈记录 - 使用占位符替换方式
            String interviewsJson = data.get("访谈记录");
            if (interviewsJson != null && !interviewsJson.isEmpty() && !"[]".equals(interviewsJson)) {
                List<Map<String, String>> interviewList = objectMapper.readValue(interviewsJson, new TypeReference<List<Map<String, String>>>(){});
                fillInterviewRecordsWithPlaceholders(sheet, interviewList);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * 填充联系人信息
     */
    private void fillContacts(XSSFSheet sheet, List<Map<String, String>> contactList) {
        if (contactList == null || contactList.isEmpty()) return;
        
        // 查找联系人标题行（包含"联系人"且同行包含"单位职务"的行）
        int headerRowNum = -1;
        for (int i = 0; i <= sheet.getLastRowNum(); i++) {
            Row row = sheet.getRow(i);
            if (row == null) continue;
            
            boolean hasContact = false;
            boolean hasPosition = false;
            for (Cell cell : row) {
                if (cell.getCellType() == CellType.STRING) {
                    String value = cell.getStringCellValue();
                    if (value != null) {
                        if (value.contains("联系人") && !value.contains("信息")) hasContact = true;
                        if (value.contains("单位职务")) hasPosition = true;
                    }
                }
            }
            if (hasContact && hasPosition) {
                headerRowNum = i;
                break;
            }
        }
        
        if (headerRowNum < 0) return;
        
        // 从标题行获取各列的位置
        Row headerRow = sheet.getRow(headerRowNum);
        int nameCol = findColumnContaining(headerRow, "联系人");
        int positionCol = findColumnContaining(headerRow, "单位职务");
        int relationCol = findColumnContaining(headerRow, "工作关系");
        int phoneCol = findColumnContaining(headerRow, "联系方式");
        
        // 从标题行下一行开始填充
        for (int i = 0; i < contactList.size() && i < 5; i++) {
            Map<String, String> contact = contactList.get(i);
            int rowNum = headerRowNum + 1 + i;
            Row row = sheet.getRow(rowNum);
            if (row == null) {
                row = sheet.createRow(rowNum);
            }
            
            String name = contact.get("name") != null ? contact.get("name") : "";
            String position = contact.get("position") != null ? contact.get("position") : "";
            String relation = contact.get("relation") != null ? contact.get("relation") : "";
            String phone = contact.get("phone") != null ? contact.get("phone") : "";
            
            if (nameCol >= 0) setCellValueForce(row, nameCol, name);
            if (positionCol >= 0) setCellValueForce(row, positionCol, position);
            if (relationCol >= 0) setCellValueForce(row, relationCol, relation);
            if (phoneCol >= 0) setCellValueForce(row, phoneCol, phone);
        }
    }
    
    /**
     * 强制设置单元格值（即使为空也设置）
     */
    private void setCellValueForce(Row row, int colIndex, String value) {
        Cell cell = row.getCell(colIndex);
        if (cell == null) {
            cell = row.createCell(colIndex);
            // 从上一行复制样式
            if (row.getRowNum() > 0) {
                Row prevRow = row.getSheet().getRow(row.getRowNum() - 1);
                if (prevRow != null) {
                    Cell prevCell = prevRow.getCell(colIndex);
                    if (prevCell != null && prevCell.getCellStyle() != null) {
                        cell.setCellStyle(prevCell.getCellStyle());
                    }
                }
            }
        }
        cell.setCellValue(value != null ? value : "");
    }

    /**
     * 使用占位符方式填充访谈记录
     * 支持占位符格式: {{访谈姓名_1}}, {{访谈姓名_2}} 或 {{访谈姓名1}}, {{访谈姓名2}}
     */
    private void fillInterviewRecordsWithPlaceholders(XSSFSheet sheet, List<Map<String, String>> interviewList) {
        for (int i = 0; i < interviewList.size(); i++) {
            Map<String, String> record = interviewList.get(i);
            int index = i + 1;
            
            // 替换带索引的占位符
            replaceInterviewPlaceholder(sheet, "访谈姓名", index, record.get("name"));
            replaceInterviewPlaceholder(sheet, "访谈固定电话", index, record.get("landline"));
            replaceInterviewPlaceholder(sheet, "访谈单位", index, record.get("company"));
            replaceInterviewPlaceholder(sheet, "访谈移动电话", index, record.get("mobile"));
            replaceInterviewPlaceholder(sheet, "访谈职务", index, record.get("position"));
            replaceInterviewPlaceholder(sheet, "访谈关系", index, record.get("relation"));
            replaceInterviewPlaceholder(sheet, "访谈人", index, record.get("interviewer"));
            replaceInterviewPlaceholder(sheet, "访谈日期", index, record.get("interviewDate"));
            replaceInterviewPlaceholder(sheet, "访谈内容", index, record.get("content"));
        }
    }
    
    /**
     * 替换访谈记录占位符
     */
    private void replaceInterviewPlaceholder(XSSFSheet sheet, String fieldName, int index, String value) {
        if (value == null) value = "";
        
        // 支持多种占位符格式
        String[] placeholders = {
            "{{" + fieldName + "_" + index + "}}",  // {{访谈姓名_1}}
            "{{" + fieldName + index + "}}",        // {{访谈姓名1}}
        };
        
        for (Row row : sheet) {
            for (Cell cell : row) {
                if (cell.getCellType() == CellType.STRING) {
                    String cellValue = cell.getStringCellValue();
                    if (cellValue == null) continue;
                    
                    for (String placeholder : placeholders) {
                        if (cellValue.contains(placeholder)) {
                            cell.setCellValue(cellValue.replace(placeholder, value));
                            return; // 找到并替换后退出
                        }
                    }
                }
            }
        }
    }

    /**
     * 填充单个访谈记录
     */
    private void fillSingleInterviewRecord(XSSFSheet sheet, int startRow, Map<String, String> record) {
        // 在startRow附近查找并填充各字段
        for (int i = startRow; i < startRow + 10 && i <= sheet.getLastRowNum(); i++) {
            Row row = sheet.getRow(i);
            if (row == null) continue;
            
            for (Cell cell : row) {
                if (cell.getCellType() == CellType.STRING) {
                    String value = cell.getStringCellValue();
                    if (value == null) continue;
                    
                    // 查找标签单元格，然后填充其右边的值单元格
                    int colIndex = cell.getColumnIndex();
                    Cell valueCell = row.getCell(colIndex + 1);
                    if (valueCell == null) {
                        valueCell = row.createCell(colIndex + 1);
                    }
                    
                    if (value.contains("姓名") && !value.contains("联系人")) {
                        String name = record.get("name");
                        if (name != null && !name.isEmpty()) {
                            setCellValueIfEmpty(valueCell, name);
                        }
                    } else if (value.contains("固定电话")) {
                        String landline = record.get("landline");
                        if (landline != null && !landline.isEmpty()) {
                            setCellValueIfEmpty(valueCell, landline);
                        }
                    } else if (value.contains("单位") && !value.contains("职务")) {
                        String company = record.get("company");
                        if (company != null && !company.isEmpty()) {
                            setCellValueIfEmpty(valueCell, company);
                        }
                    } else if (value.contains("移动电话")) {
                        String mobile = record.get("mobile");
                        if (mobile != null && !mobile.isEmpty()) {
                            setCellValueIfEmpty(valueCell, mobile);
                        }
                    } else if (value.contains("职务") && !value.contains("单位")) {
                        String position = record.get("position");
                        if (position != null && !position.isEmpty()) {
                            setCellValueIfEmpty(valueCell, position);
                        }
                    } else if (value.contains("与被调查人关系")) {
                        String relation = record.get("relation");
                        if (relation != null && !relation.isEmpty()) {
                            setCellValueIfEmpty(valueCell, relation);
                        }
                    } else if (value.contains("访谈人") && !value.contains("日期")) {
                        String interviewer = record.get("interviewer");
                        if (interviewer != null && !interviewer.isEmpty()) {
                            setCellValueIfEmpty(valueCell, interviewer);
                        }
                    } else if (value.contains("访谈日期")) {
                        String interviewDate = record.get("interviewDate");
                        if (interviewDate != null && !interviewDate.isEmpty()) {
                            setCellValueIfEmpty(valueCell, interviewDate);
                        }
                    } else if (value.contains("访谈记录") && !value.contains("表")) {
                        // 访谈记录内容可能在下一行
                        String content = record.get("content");
                        if (content != null && !content.isEmpty()) {
                            Row nextRow = sheet.getRow(i + 1);
                            if (nextRow != null) {
                                Cell contentCell = nextRow.getCell(colIndex);
                                if (contentCell == null) {
                                    contentCell = nextRow.createCell(colIndex);
                                }
                                setCellValueIfEmpty(contentCell, content);
                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * 设置单元格值（如果为空），保持原有格式
     */
    private void setCellValueIfEmpty(Cell cell, String value) {
        if (cell.getCellType() == CellType.BLANK || 
            (cell.getCellType() == CellType.STRING && 
             (cell.getStringCellValue() == null || cell.getStringCellValue().trim().isEmpty()))) {
            // 保持原有样式，只设置值
            cell.setCellValue(value);
        }
    }
    
    /**
     * 设置单元格值，保持原有格式（用于替换占位符内容的单元格）
     */
    private void setCellValuePreserveStyle(Cell cell, String value) {
        // 直接设置值，POI会自动保持原有的CellStyle
        cell.setCellValue(value);
    }

    /**
     * 替换Excel中的占位符
     */
    private void replaceExcelPlaceholders(XSSFSheet sheet, Map<String, String> data) {
        for (Row row : sheet) {
            for (Cell cell : row) {
                if (cell.getCellType() == CellType.STRING) {
                    String cellValue = cell.getStringCellValue();
                    if (cellValue == null || cellValue.isEmpty()) continue;
                    
                    String newValue = cellValue;
                    boolean hasChanges = false;
                    
                    // 检查是否有占位符
                    if (newValue.contains("{{")) {
                        // 替换占位符
                        for (Map.Entry<String, String> entry : data.entrySet()) {
                            String placeholder = "{{" + entry.getKey() + "}}";
                            String value = entry.getValue() != null ? entry.getValue() : "";
                            if (newValue.contains(placeholder)) {
                                newValue = newValue.replace(placeholder, value);
                                hasChanges = true;
                            }
                        }
                    }
                    
                    if (hasChanges) {
                        cell.setCellValue(newValue);
                    }
                }
            }
        }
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
     * 查找行中包含指定文本的列索引
     */
    private int findColumnContaining(Row row, String text) {
        if (row == null) return -1;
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
     * 直接设置单元格值，保持原有格式
     */
    private void setCellValue(Row row, int colIndex, String value) {
        if (value == null || value.isEmpty()) return;
        Cell cell = row.getCell(colIndex);
        if (cell == null) {
            // 如果单元格不存在，尝试从同列的其他行复制样式
            cell = row.createCell(colIndex);
            // 尝试从上一行获取样式
            if (row.getRowNum() > 0) {
                Row prevRow = row.getSheet().getRow(row.getRowNum() - 1);
                if (prevRow != null) {
                    Cell prevCell = prevRow.getCell(colIndex);
                    if (prevCell != null && prevCell.getCellStyle() != null) {
                        cell.setCellStyle(prevCell.getCellStyle());
                    }
                }
            }
        }
        // 直接设置值，POI会保持原有的CellStyle
        cell.setCellValue(value);
    }
}
