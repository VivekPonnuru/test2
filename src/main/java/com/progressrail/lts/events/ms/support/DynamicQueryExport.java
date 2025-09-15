package com.progressrail.lts.events.ms.support;

import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFRichTextString;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.util.ObjectUtils;

import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static com.progressrail.lts.events.ms.support.EventServiceConstants.*;


@Slf4j
public class DynamicQueryExport {
    private XSSFWorkbook workbook;
    private XSSFSheet sheet;
    private List<Map<String, Object>> queryResponse;
    private HttpServletResponse response;
    private List<String> keyList;

    public DynamicQueryExport(List<Map<String, Object>> queryResponse ,HttpServletResponse response){
        this.response = response;
        this.queryResponse = queryResponse;
        workbook = new XSSFWorkbook();

    }

    private void createCell(Row row, int columnCount, Object value, CellStyle style) {
        Cell cell = row.createCell(columnCount);
        if (value instanceof Integer) {
            cell.setCellValue((Integer) value);
        } else if (value instanceof Double) {
            cell.setCellValue((Double) value);
        } else if (value instanceof String) {
            cell.setCellValue(new XSSFRichTextString((String) value));
        }
        cell.setCellStyle(style);
    }

    private void createHeaderRow() {
        try {
            sheet = workbook.createSheet(DYNAMIC_QUERY_REPORT);
        } catch (Exception e) {
            log.info("Dynamic query export createHeaderRow exception: {}", e.getMessage());
        }
        Row row = sheet.createRow(ZERO);
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints(TEN);
        style.setFont(font);
        style.setAlignment(HorizontalAlignment.LEFT);
        int columnCount = ONE;
        keyList = new ArrayList<>();
        createCell(row, ZERO, SERIAL_NUMBER, style);
        for (String keys: queryResponse.get(ZERO).keySet()) {
            createCell(row, columnCount, keys, style);
            keyList.add(keys);
            columnCount++;
        }
    }
    public void writeCellData(){
        int rowCount = ONE;
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setFontHeightInPoints(TEN);
        style.setFont(font);
        for (Map<String, Object> response:queryResponse) {
            Row row = sheet.createRow(rowCount);
            int columnCount = ZERO;
            createCell(row, columnCount++, rowCount, style);
            for(int i=ZERO;i< keyList.size();i++){
                createCell(row,columnCount++, ObjectUtils.isEmpty(response.get(keyList.get(i)))?"":response.get(keyList.get(i)).toString(),style);
            }
            rowCount++;
        }
    }

    public void fetchQueryDetailsFromDb() throws IOException {
        fetchQueryDetailsToExcel();
        createHeaderRow();
        writeCellData();
        ServletOutputStream outputStream = response.getOutputStream();
        workbook.write(outputStream);
        workbook.close();
        outputStream.close();
    }

    public void fetchQueryDetailsToExcel(){
        response.setContentType(CONTENT_TYPE);
        String headerKey = HEADER_KEY_FOR_EXCEL;
        String headerValue = HEADER_VALUE_FOR_EXCEL;
        response.setHeader(headerKey, headerValue);
    }
}