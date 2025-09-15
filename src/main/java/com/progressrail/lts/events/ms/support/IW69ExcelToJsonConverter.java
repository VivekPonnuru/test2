package com.progressrail.lts.events.ms.support;

import com.progressrail.lts.events.common.dto.EventImportDto;
import com.progressrail.lts.events.common.dto.EventsExcelImportDto;
import com.progressrail.lts.events.ms.crud.service.exception.ValidationException;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.InputStream;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;

import static com.progressrail.lts.events.ms.support.EventServiceConstants.EMPTY_EXCEL_FILE;
import static com.progressrail.lts.events.ms.support.EventServiceConstants.EXCEL_IMPROPER_FORMAT;
import static com.progressrail.lts.events.ms.support.EventsSupport.mapEventsExcelImportDtoToEventImportDto;
import static com.progressrail.lts.events.ms.support.ExcelSupport.*;

public class IW69ExcelToJsonConverter {

    private Map<String, Object> createConfigMap() {
        Map<String, Object> configMap = new HashMap<>();

        Map<String, Object> columns = new HashMap<>();
        columns.put("FUNCTIONAL LOC.", createColumnMap(1, -1));
        columns.put("EQUIPMENT", createColumnMap(1, -1));
        columns.put("NOTIFICATION", createColumnMap(1, -1));
        columns.put("DESCRIPTION", createColumnMap(1, -1));
        columns.put("CODE GROUP", createColumnMap(1, -1));
        columns.put("OBJ.P. GRP.TXT.", createColumnMap(1, -1));
        columns.put("COMPLETN DATE", createColumnMap(1, -1));
        columns.put("MAIN WORKCTR", createColumnMap(1, -1));
        columns.put("CAUSE CODE TEXT", createColumnMap(1, -1));
        columns.put("CAUSE TEXT", createColumnMap(1, -1));
        columns.put("OBJPARTCODETEXT", createColumnMap(1, -1));
        columns.put("PROB. CODE TEXT", createColumnMap(1, -1));
        columns.put("TEXT", createColumnMap(1, -1));
        configMap.put("columns", columns);
        configMap.put("startrow", 1);

        Map<String, Object> output = new HashMap<>();
        output.put("guid", null);
        output.put("assetGUID", null);
        output.put("organizationGUID", null);
        output.put("incidentType", null);
        output.put("severity", null);
        output.put("incidentCode", (Function<Map<String, Object>, Object>) i -> ObjectUtils.isNotEmpty(i.get("CODE GROUP"))?i.get("CODE GROUP").toString():null);
        output.put("repairCode", null);
        output.put("noDefectFound", null);
        output.put("oemResponsibility", null);
        output.put("causeCode", null);
        output.put("reportedDefectLevel", null);
        output.put("kwHours", null);
        output.put("mileage", null);
        output.put("incidentDescription", null);
        output.put("incidentLocation", null);
        output.put("repairDescription", (Function<Map<String, Object>, Object>) i ->{
            StringBuilder stringBuilder = new StringBuilder();
            List<String> strings = new ArrayList<>();
            if(ObjectUtils.isNotEmpty(i.get("CAUSE CODE TEXT")))
                strings.add(i.get("CAUSE CODE TEXT").toString());
            if(ObjectUtils.isNotEmpty(i.get("CAUSE TEXT")))
                strings.add(i.get("CAUSE TEXT").toString());
            if(ObjectUtils.isNotEmpty(i.get("OBJPARTCODETEXT")))
                strings.add(i.get("OBJPARTCODETEXT").toString());
            if(ObjectUtils.isNotEmpty(i.get("PROB. CODE TEXT")))
                strings.add(i.get("PROB. CODE TEXT").toString());
            if(ObjectUtils.isNotEmpty(i.get("TEXT")))
                strings.add(i.get("TEXT").toString());
            stringBuilder.append(String.join("-", strings));

            return stringBuilder.toString();
        });
        output.put("repairLocation",  (Function<Map<String, Object>, Object>) i -> ObjectUtils.isNotEmpty(i.get("MAIN WORKCTR"))?i.get("MAIN WORKCTR").toString():null);
        output.put("repairLocationDescription", (Function<Map<String, Object>, Object>) i -> ObjectUtils.isNotEmpty(i.get("MAIN WORKCTR"))?i.get("MAIN WORKCTR").toString():null);
        output.put("shoppingGUID", null);
        output.put("createdDate", null);
        output.put("updatedDate", null);
        output.put("incidentDate", null);
        output.put("arrivalDate", null);
        output.put("workStartDate", null);
        output.put("releaseDate", null);
        output.put("createdByUser", null);
        output.put("updatedByUser", null);
        output.put("closedByUser", null);
        output.put("recordHash", null);
        output.put("deleted", null);
        output.put("originalRemoteId", null);
        output.put("customAttributes", null);
        output.put("notificationId", (Function<Map<String, Object>, Object>) i -> ObjectUtils.isNotEmpty(i.get("NOTIFICATION"))?i.get("NOTIFICATION").toString():null);

        configMap.put("output", output);

        return configMap;
    }

    public List<EventImportDto> importExcel2JSON(InputStream excelFile) {
        try (Workbook workbook = new XSSFWorkbook(excelFile)) {
            Sheet sheet;
            if (workbook.getNumberOfSheets() > 2) {
                sheet = workbook.getSheetAt(2);
            }
            else {
                throw new ValidationException(EXCEL_IMPROPER_FORMAT);
            }
            if(isSheetEmpty(sheet)) {
                throw new ValidationException(EMPTY_EXCEL_FILE);
            }
            Map<String, Object> configMap = createConfigMap();
            Map<String, Object> columns = (Map<String, Object>) configMap.get("columns");
            Map<String, Object> mandatoryColumnsMap = new HashMap<>();
            columns.keySet().forEach(key -> {
                if((Integer) ((Map<String, Object>) columns.get(key)).get("col") == -1) {
                    mandatoryColumnsMap.put(key, columns.get(key));
                }
            });
            //Map<String, Integer> locations = (Map<String, Integer>) configMap.get("locations");
            // Function<Map<String, Object>, Boolean> validate = (Function<Map<String, Object>, Boolean>) configMap.get("validate");
            int startRow = (int) configMap.get("startrow");
            Map<String, Object> outputConfig = (Map<String, Object>) configMap.get("output");
            Set<String> stringSet = new HashSet<>(mandatoryColumnsMap.keySet());
            Set<String> headers = new HashSet<>();

            // Validate layout
            for (int col = 0; col < sheet.getRow(0).getLastCellNum(); col++) {
                for (Map.Entry<String, Object> entry : mandatoryColumnsMap.entrySet()) {
                    Map<String, Object> columnConfig = (Map<String, Object>) entry.getValue();
                    Cell cell = sheet.getRow((int) columnConfig.get("row") - 1).getCell(col);
                    if (cell != null) {
                        boolean isCellMatching = false;
                        if ("NUMERIC".equalsIgnoreCase(cell.getCellType().toString())) {
                            headers.add(String.valueOf(cell.getNumericCellValue()).replaceAll("\\s+", " ").trim().toUpperCase());
                            isCellMatching = String.valueOf(cell.getNumericCellValue()).replaceAll("\\s+", " ").trim().toUpperCase().equals(entry.getKey());
                        } else {
                            headers.add(String.valueOf(cell.getStringCellValue()).replaceAll("\\s+", " ").trim().toUpperCase());
                            isCellMatching = cell.getStringCellValue().replaceAll("\\s+", " ").trim().toUpperCase().equals(entry.getKey());
                        }
                        if (isCellMatching) {
                            columnConfig.put("col", col + 1);
                        }
                    }
                }
            }
            if(!headers.containsAll(stringSet)){
                throw new ValidationException(EXCEL_IMPROPER_FORMAT);
            }


            for (Map.Entry<String, Object> entry : mandatoryColumnsMap.entrySet()) {
                Map<String, Object> columnConfig = (Map<String, Object>) entry.getValue();
                if ((int) columnConfig.get("col") == -1) {
                    System.out.println("Excel file in improper format");
                    throw new ValidationException(EXCEL_IMPROPER_FORMAT);
                }
            }

            List<EventImportDto> list = new ArrayList<>();

            for (int rowNum = startRow; rowNum <= sheet.getLastRowNum(); rowNum++) {
                Row row = sheet.getRow(rowNum);

                if(isRowEmpty(row)) break;

                Map<String, Object> rowData = new HashMap<>();

                for (Map.Entry<String, Object> entry : mandatoryColumnsMap.entrySet()) {
                    Map<String, Object> columnConfig = (Map<String, Object>) entry.getValue();
                    int col = (int) columnConfig.get("col");
                    if (col > 0) {
                        Cell cell = row.getCell(col - 1);
                        rowData.put(entry.getKey(), getCellValue(cell));

                    }
                }

                EventsExcelImportDto eventsExcelImportDto = new EventsExcelImportDto();
                for (Map.Entry<String, Object> entry : outputConfig.entrySet()) {
                    if (entry.getValue() != null) {
                        if (entry.getValue() instanceof Function) {
                            setProperty(eventsExcelImportDto, entry.getKey(), ((Function) entry.getValue()).apply(rowData));
                        } else {
                            setProperty(eventsExcelImportDto, entry.getKey(), entry.getValue());
                        }
                    }
                }
                list.add(mapEventsExcelImportDtoToEventImportDto(eventsExcelImportDto));
            }
            return list;
        } catch(ValidationException ve) {
            ve.printStackTrace();
            throw new ValidationException(ve.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private Object getCellValue(Cell cell) {
        if (cell == null) {
            return null;
        }
        switch (cell.getCellType()) {
            case STRING:
                return cell.getStringCellValue();
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM/dd/yyyy");
                    return formatter.format(cell.getLocalDateTimeCellValue());
                } else {
                    return cell.getNumericCellValue();
                }
            case BOOLEAN:
                return cell.getBooleanCellValue();
            case FORMULA:
                return cell.getCellFormula();
            default:
                return null;
        }
    }
}