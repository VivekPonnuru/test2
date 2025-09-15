package com.progressrail.lts.events.ms.support;

import com.progressrail.lts.events.common.dto.EventImportDto;
import com.progressrail.lts.events.common.dto.EventsExcelImportDto;
import com.progressrail.lts.events.ms.crud.service.exception.ValidationException;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.codehaus.plexus.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;

import static com.progressrail.lts.events.ms.support.EventServiceConstants.*;
import static com.progressrail.lts.events.ms.support.ExcelSupport.*;
import static com.progressrail.lts.events.ms.support.EventsSupport.mapEventsExcelImportDtoToEventImportDto;

public class UpExcelToJsonConverter {

    private Map<String, Object> createConfigMap() {

        Map<String, Object> configMap = new HashMap<>();
        
        Map<String, Object> columns = new HashMap<>();
        columns.put("LOCOMOTIVE ID", createColumnMap(2, -1));
        columns.put("PHYS RESR ID", createColumnMap(2, 0));
        columns.put("MODEL #", createColumnMap(2, 0));
        columns.put("MODEL YEAR", createColumnMap(2, 0));
        columns.put("CURRENT TIER", createColumnMap(2, 0));
        columns.put("MODEL AT DEFECT", createColumnMap(2, 0));
        columns.put("TIER AT DEFECT", createColumnMap(2, 0));
        columns.put("REPEATER", createColumnMap(2, 0));
        columns.put("REPEATER COUNT", createColumnMap(2, 0));
        columns.put("FAILURE TRAIN ID", createColumnMap(2, -1));
        columns.put("OCCURRENCE TIMESTAMP", createColumnMap(2, -1));
        columns.put("OCCURRENCE LOCATION", createColumnMap(2, -1));
        columns.put("ENGINEER NAME", createColumnMap(2, 0));
        columns.put("CREATED USERID", createColumnMap(2, 0));
        columns.put("CREATED BY", createColumnMap(2, 0));
        columns.put("SOURCE", createColumnMap(2, 0));
        columns.put("CREW MESSAGE", createColumnMap(2, 0));
        columns.put("INITIAL COMMENTS", createColumnMap(2, -1));
        columns.put("SUPPLEMENTAL CMTS", createColumnMap(2, 0));
        columns.put("ROAD FAILURE", createColumnMap(2, -1));
        columns.put("DEFAULT RF", createColumnMap(2, 0));
        columns.put("REPORTING", createColumnMap(2, 0));
        columns.put("SEVERITY COLOR", createColumnMap(2, 0));
        columns.put("TRAIL ONLY", createColumnMap(2, 0));
        columns.put("LOST TIME", createColumnMap(2, 0));
        columns.put("POWER LEVEL", createColumnMap(2, -1));
        columns.put("DEFECT STATUS", createColumnMap(2, -1));
        columns.put("CLOSED TIMESTAMP", createColumnMap(2, -1));
        columns.put("REPORTING LOCATION", createColumnMap(2, -1));
        columns.put("DEFECT ID", createColumnMap(2, -1));
        columns.put("FUNCTION", createColumnMap(2, 0));
        columns.put("BEHAVIOR", createColumnMap(2, 0));
        columns.put("ALERT ID", createColumnMap(2, 0));
        columns.put("FAULT CODE", createColumnMap(2, 0));
        columns.put("REGION", createColumnMap(2, 0));
        columns.put("SERVICE UNIT", createColumnMap(2, 0));
        columns.put("SUBDIVISION", createColumnMap(2, 0));
        columns.put("SOFTWARE EM2000 INSTALLED VERSION", createColumnMap(2, 0));
        columns.put("SOFTWARE EMDEC RCVR INSTALLED PART NUMBER", createColumnMap(2, 0));
        columns.put("SOFTWARE EMDEC SNDR INSTALLED PART NUMBER", createColumnMap(2, 0));
        columns.put("SOFTWARE FIRE INSTALLED VERSION", createColumnMap(2, 0));
        columns.put("SOFTWARE SMART DISPLAY VERSION INSTALLED", createColumnMap(2, 0));
        columns.put("SOFTWARE CIO INSTALLED VERSION", createColumnMap(2, 0));
        columns.put("SOFTWARE SMART DISPLAY CONFIG FILE INSTA", createColumnMap(2, 0));
        columns.put("ROOT CAUSE", createColumnMap(2, -1));
        columns.put("CLOSE RESN", createColumnMap(2, -1));
        columns.put("COMPONENT", createColumnMap(2, -1));
        columns.put("POSITION", createColumnMap(2, 0));
        columns.put("CONDITION", createColumnMap(2, -1));
        columns.put("CLOSE RESN1", createColumnMap(2, -1));
        columns.put("COMPONENT1", createColumnMap(2, -1));
        columns.put("POSITION1", createColumnMap(2, 0));
        columns.put("CONDITION1", createColumnMap(2, -1));
        columns.put("CLOSE RESN2", createColumnMap(2, -1));
        columns.put("COMPONENT2", createColumnMap(2, -1));
        columns.put("POSITION2", createColumnMap(2, 0));
        columns.put("CONDITION2", createColumnMap(2, -1));
        columns.put("CLOSE RESN3", createColumnMap(2, -1));
        columns.put("COMPONENT3", createColumnMap(2, -1));
        columns.put("POSITION3", createColumnMap(2, 0));
        columns.put("CONDITION3", createColumnMap(2, -1));
        columns.put("CLOSE RESN4", createColumnMap(2, -1));
        columns.put("COMPONENT4", createColumnMap(2, -1));
        columns.put("POSITION4", createColumnMap(2, 0));
        columns.put("CONDITION4", createColumnMap(2, -1));
        columns.put("CLOSE RESN5", createColumnMap(2, -1));
        columns.put("COMPONENT5", createColumnMap(2, -1));
        columns.put("POSITION5", createColumnMap(2, 0));
        columns.put("CONDITION5", createColumnMap(2, -1));

        configMap.put("columns", columns);


        configMap.put("startrow", 2);

        Map<String, Object> output = new HashMap<>();
        output.put("guid", null);
        output.put("assetGUID", (Function<Map<String, Object>, String>) i ->
                objectToString(i.get("LOCOMOTIVE ID")).replaceAll("\\s+","").toUpperCase());
        output.put("organizationGUID", (Function<Map<String, Object>, String>) i -> "UP");
        output.put("incidentType", (Function<Map<String, Object>, String>) i -> StringUtils.equals(objectToString(i.get("ROAD FAILURE")),"RF") ? ROAD_FAIL_EVENT_TYPE_CODE : MISC_EVENT_TYPE_CODE);
        output.put("severity", null);
        output.put("incidentCode", (Function<Map<String, Object>, Object>) i -> StringUtils.equals(objectToString(i.get("POWER LEVEL")),"0%")?"DIC":"NO DIC");
        output.put("repairCode", null);
        output.put("noDefectFound", null);
        output.put("oemResponsibility", null);
        output.put("causeCode", null);
        output.put("reportedDefectLevel", (Function<Map<String, Object>, Object>) i -> StringUtils.equals(objectToString(i.get("ROAD FAILURE")), "RF")?"RF":"RX");
        output.put("kwHours", null);
        output.put("mileage", null);
        output.put("incidentDescription", (Function<Map<String, Object>, Object>) i -> i.get("INITIAL COMMENTS"));
        output.put("incidentLocation", (Function<Map<String, Object>, String>) i ->
                StringUtils.isNotBlank(objectToString(i.get("FAILURE TRAIN ID"))) ? objectToString(i.get("FAILURE TRAIN ID")):objectToString(i.get("OCCURRENCE LOCATION")));
        output.put("repairDescription", (Function<Map<String, Object>, Object>) i -> {
            if (ObjectUtils.isNotEmpty(i.get("CLOSED TIMESTAMP"))) {
                if (objectToString(i.get("DEFECT STATUS")).equals("Cancelled")) {
                    return "Defect Cancelled";
                } else {
                    StringBuilder result = new StringBuilder();
                    List<String> entries = new ArrayList<>();

                    if (ObjectUtils.isNotEmpty(i.get("ROOT CAUSE")) && StringUtils.isNotBlank(i.get("ROOT CAUSE").toString())) {
                        entries.add("Root Cause: " + i.get("ROOT CAUSE"));
                    }
                    if (ObjectUtils.isNotEmpty(i.get("CLOSE RESN")) && StringUtils.isNotBlank(i.get("CLOSE RESN").toString())) {
                        entries.add("Close Resn: " + i.get("CLOSE RESN"));
                    }
                    if (ObjectUtils.isNotEmpty(i.get("COMPONENT")) && StringUtils.isNotBlank(i.get("COMPONENT").toString())) {
                        entries.add("Component: " + i.get("COMPONENT"));
                    }
                    if (ObjectUtils.isNotEmpty(i.get("CONDITION")) && StringUtils.isNotBlank(i.get("CONDITION").toString())) {
                        entries.add("Condition: " + i.get("CONDITION"));
                    }
                    if (ObjectUtils.isNotEmpty(i.get("CLOSE RESN1")) && StringUtils.isNotBlank(i.get("CLOSE RESN1").toString())) {
                        entries.add("Close Resn1: " + i.get("CLOSE RESN1"));
                    }
                    if (ObjectUtils.isNotEmpty(i.get("COMPONENT1")) && StringUtils.isNotBlank(i.get("COMPONENT1").toString())) {
                        entries.add("Component1: " + i.get("COMPONENT1"));
                    }
                    if (ObjectUtils.isNotEmpty(i.get("CONDITION1")) && StringUtils.isNotBlank(i.get("CONDITION1").toString())) {
                        entries.add("Condition1: " + i.get("CONDITION1"));
                    }
                    if (ObjectUtils.isNotEmpty(i.get("CLOSE RESN2")) && StringUtils.isNotBlank(i.get("CLOSE RESN2").toString())) {
                        entries.add("Close Resn2: " + i.get("CLOSE RESN2"));
                    }
                    if (ObjectUtils.isNotEmpty(i.get("COMPONENT2")) && StringUtils.isNotBlank(i.get("COMPONENT2").toString())) {
                        entries.add("Component2: " + i.get("COMPONENT2"));
                    }
                    if (ObjectUtils.isNotEmpty(i.get("CONDITION2")) && StringUtils.isNotBlank(i.get("CONDITION2").toString())) {
                        entries.add("Condition2: " + i.get("CONDITION2"));
                    }
                    if (ObjectUtils.isNotEmpty(i.get("CLOSE RESN3")) && StringUtils.isNotBlank(i.get("CLOSE RESN3").toString())) {
                        entries.add("Close Resn3: " + i.get("CLOSE RESN3"));
                    }
                    if (ObjectUtils.isNotEmpty(i.get("COMPONENT3")) && StringUtils.isNotBlank(i.get("COMPONENT3").toString())) {
                        entries.add("Component3: " + i.get("COMPONENT3"));
                    }
                    if (ObjectUtils.isNotEmpty(i.get("CONDITION3")) && StringUtils.isNotBlank(i.get("CONDITION3").toString())) {
                        entries.add("Condition3: " + i.get("CONDITION3"));
                    }
                    if (ObjectUtils.isNotEmpty(i.get("CLOSE RESN4")) && StringUtils.isNotBlank(i.get("CLOSE RESN4").toString())) {
                        entries.add("Close Resn4: " + i.get("CLOSE RESN4"));
                    }
                    if (ObjectUtils.isNotEmpty(i.get("COMPONENT4")) && StringUtils.isNotBlank(i.get("COMPONENT4").toString())) {
                        entries.add("Component4: " + i.get("COMPONENT4"));
                    }
                    if (ObjectUtils.isNotEmpty(i.get("CONDITION4")) && StringUtils.isNotBlank(i.get("CONDITION4").toString())) {
                        entries.add("Condition4: " + i.get("CONDITION4"));
                    }
                    if (ObjectUtils.isNotEmpty(i.get("CLOSE RESN5")) && StringUtils.isNotBlank(i.get("CLOSE RESN5").toString())) {
                        entries.add("Close Resn5: " + i.get("CLOSE RESN5"));
                    }
                    if (ObjectUtils.isNotEmpty(i.get("COMPONENT5")) && StringUtils.isNotBlank(i.get("COMPONENT5").toString())) {
                        entries.add("Component5: " + i.get("COMPONENT5"));
                    }
                    if (ObjectUtils.isNotEmpty(i.get("CONDITION5")) && StringUtils.isNotBlank(i.get("CONDITION5").toString())) {
                        entries.add("Condition5: " + i.get("CONDITION5"));
                    }

                    result.append(String.join(", ", entries));



                    return result.toString().trim();
                }
            }
            return "";
        });

        output.put("repairLocation", (Function<Map<String, Object>, Object>) i -> ObjectUtils.isNotEmpty(i.get("CLOSED TIMESTAMP"))?i.get("REPORTING LOCATION"):null);
        output.put("repairLocationDescription", (Function<Map<String, Object>, Object>) i -> ObjectUtils.isNotEmpty(i.get("CLOSED TIMESTAMP"))?i.get("REPORTING LOCATION"):null);
        output.put("shoppingGUID", null);
        output.put("createdDate", (Function<Map<String, Object>, LocalDateTime>) i -> LocalDateTime.now());
        output.put("updatedDate", null);
        output.put("incidentDate", (Function<Map<String, Object>, LocalDateTime>) i ->{
            if(ObjectUtils.isNotEmpty(i.get("OCCURRENCE TIMESTAMP"))) {
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM/dd/yyyy HH:mm");

                LocalDateTime dateTime = LocalDateTime.parse(objectToString(i.get("OCCURRENCE TIMESTAMP")), formatter);
                return  dateTime.atZone(ZoneId.of("America/Chicago")).withZoneSameInstant(ZoneId.of("UTC"))
                        .toLocalDateTime();
            }
            return null;
        });


        output.put("arrivalDate", (Function<Map<String, Object>, LocalDateTime>) i ->{
            if(ObjectUtils.isNotEmpty(i.get("CLOSED TIMESTAMP"))) {
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM/dd/yyyy HH:mm");

                LocalDateTime dateTime = LocalDateTime.parse(objectToString(i.get("CLOSED TIMESTAMP")), formatter);

                return  dateTime.atZone(ZoneId.of("America/Chicago")).withZoneSameInstant(ZoneId.of("UTC"))
                        .toLocalDateTime();
            }
            return null;
        });

        output.put("workStartDate", (Function<Map<String, Object>, LocalDateTime>) i ->{
            if(ObjectUtils.isNotEmpty(i.get("CLOSED TIMESTAMP"))) {
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM/dd/yyyy HH:mm");

                LocalDateTime dateTime = LocalDateTime.parse(objectToString(i.get("CLOSED TIMESTAMP")), formatter);

                return dateTime.atZone(ZoneId.of("America/Chicago")).withZoneSameInstant(ZoneId.of("UTC"))
                        .toLocalDateTime();
            }
            return null;
        });
        output.put("releaseDate", (Function<Map<String, Object>, LocalDateTime>) i ->{
            if(ObjectUtils.isNotEmpty(i.get("CLOSED TIMESTAMP"))) {
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM/dd/yyyy HH:mm");

                LocalDateTime dateTime = LocalDateTime.parse(objectToString(i.get("CLOSED TIMESTAMP")), formatter);

                return dateTime.atZone(ZoneId.of("America/Chicago")).withZoneSameInstant(ZoneId.of("UTC"))
                        .toLocalDateTime();
            }
            return null;
        });
        output.put("createdByUser", (Function<Map<String, Object>, String>) i -> "UPImport");
        output.put("updatedByUser", null);
        output.put("closedByUser", (Function<Map<String, Object>, String>) i ->
                ObjectUtils.isNotEmpty(i.get("CLOSED TIMESTAMP")) ?
                        "UPImport" : null);
        output.put("recordHash", null);
        output.put("deleted", null);
        output.put("originalRemoteId", null);
        output.put("customAttributes", null);
        configMap.put("output", output);

        return configMap;
    }

    public List<EventImportDto> importExcel2JSON(MultipartFile multipartFile) {

        try {
            Workbook workbook;
            Sheet sheet;
            if(Objects.equals(multipartFile.getContentType(), "application/vnd.ms-excel")) {
                workbook = new HSSFWorkbook(multipartFile.getInputStream());
            } else {
                workbook = new XSSFWorkbook(multipartFile.getInputStream());
            }
            if (workbook.getNumberOfSheets() > 0) {
                sheet = workbook.getSheetAt(0);
            }
            else {
                throw new ValidationException(EMPTY_EXCEL_FILE);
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
            int startRow = (int) configMap.get("startrow");
            Map<String, Object> outputConfig = (Map<String, Object>) configMap.get("output");
            Set<String> stringSet = new HashSet<>(mandatoryColumnsMap.keySet());
            Set<String> headers = new HashSet<>();
            // Validate layout
            for (int col = 0; col < sheet.getRow(1).getLastCellNum(); col++) {
                for (Map.Entry<String, Object> entry : mandatoryColumnsMap.entrySet()) {
                    Map<String, Object> columnConfig = (Map<String, Object>) entry.getValue();
                    Cell cell = sheet.getRow((int) columnConfig.get("row") - 1).getCell(col);
                    if (cell != null) {
                        boolean isCellMatching = false;
                        if ("NUMERIC".equalsIgnoreCase(cell.getCellType().toString())) {
                            headers.add(String.valueOf(cell.getNumericCellValue()).replaceAll("\\s+", " ").trim().toUpperCase());
                            isCellMatching = String.valueOf(cell.getNumericCellValue()).replaceAll("\\s+", " ").trim().toUpperCase().equals(entry.getKey());
                        } else {
                            isCellMatching = cell.getStringCellValue().replaceAll("\\s+", " ").trim().toUpperCase().equals(entry.getKey());
                            headers.add(String.valueOf(cell.getStringCellValue()).replaceAll("\\s+", " ").trim().toUpperCase());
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
                    System.out.println(EXCEL_IMPROPER_FORMAT);
                    throw new ValidationException(EXCEL_IMPROPER_FORMAT);
                }
            }

            List<EventImportDto> list = new ArrayList<>();

            for (int rowNum = startRow; rowNum <= sheet.getLastRowNum(); rowNum++) {
                Row row = sheet.getRow(rowNum);

                if(isRowEmpty(row)) continue;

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
}


