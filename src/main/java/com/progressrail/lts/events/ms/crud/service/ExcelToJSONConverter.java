package com.progressrail.lts.events.ms.crud.service;

import com.progressrail.lts.events.common.dto.EventImportDto;
import com.progressrail.lts.events.common.dto.EventsExcelImportDto;
import com.progressrail.lts.events.ms.crud.service.exception.ValidationException;
import com.progressrail.lts.events.ms.support.EventSupport;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.codehaus.plexus.util.StringUtils;

import java.io.InputStream;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.*;
import java.util.function.Function;

import static com.progressrail.lts.events.ms.support.EventServiceConstants.*;
import static com.progressrail.lts.events.ms.support.ExcelSupport.*;
import static com.progressrail.lts.events.ms.support.EventsSupport.mapEventsExcelImportDtoToEventImportDto;

public class ExcelToJSONConverter {

    // Helper method to create a column map with repair lookup
    private Map<String, Object> createColumnMapWithLookup(int row, int col, boolean repairLookup) {
        Map<String, Object> columnMap = createColumnMap(row, col);
        columnMap.put("REPAIR_LOOKUP", repairLookup);
        return columnMap;
    }

    private LocalTime formatLocalTime(String inputTime) {
        String[] timeParts = inputTime.split("\\.");

        int hours = Integer.parseInt(timeParts[0]);
        int minutes = Integer.parseInt(timeParts[1]);
        int seconds = Integer.parseInt(timeParts[2]);

        return LocalTime.of(hours, minutes, seconds);
    }

    private Map<String, Object> createConfigMap() {

        Map<String, Object> configMap = new HashMap<>();

        Map<String, Object> columns = new HashMap<>();
        columns.put("LOCO", createColumnMap(4, -1));
        columns.put("MODEL", createColumnMap(4, 0));
        columns.put("MAINT CTRLID", createColumnMap(4, 0));
        columns.put("JOB CODE", createColumnMap(4, -1));
        columns.put("DF CD", createColumnMap(4, 0));
        columns.put("DFCT DESC", createColumnMap(4, 0));
        columns.put("L VL", createColumnMap(4, -1));
        columns.put("RPT DATE", createColumnMap(4, -1));
        columns.put("RPT TIME", createColumnMap(4, -1));
        columns.put("RPT STATION", createColumnMap(4, -1));
        columns.put("RPT CONSIST", createColumnMap(4, -1));
        columns.put("RPR JCD", createColumnMap(4, -1));
        columns.put("RPR DATE", createColumnMap(4, -1));
        columns.put("RPR TIME", createColumnMap(4, -1));
        columns.put("RPR PLACE", createColumnMapWithLookup(4,-1, true));
        columns.put("HOME SHOP", createColumnMap(4, 0));
        columns.put("CURRENT LOCATION", createColumnMap(4, 0));
        columns.put("CURRENT CONSIST", createColumnMap(4, -1));
        columns.put("LOCO QLF", createColumnMap(4, -1));
        columns.put("RPR QLF", createColumnMap(4, -1));
        columns.put("REPORTED", createColumnMap(3, -1));
        columns.put("REPAIRED", createColumnMap(3, -1));
        configMap.put("columns", columns);
        configMap.put("validate", (Function<Map<String, Object>, Boolean>) i ->
                "1234567eE".contains(objectToString(i.get("L VL"))));

        configMap.put("startrow", 4);

        Map<String, Object> output = new HashMap<>();
        output.put("guid", null);
        output.put("assetGUID", (Function<Map<String, Object>, String>) i ->
                objectToString(i.get("LOCO")).replaceAll("\\s+","").toUpperCase());
        output.put("organizationGUID", (Function<Map<String, Object>, String>) i -> "BNSF");
        output.put("incidentType", (Function<Map<String, Object>, String>) i ->
                "1234567".contains(objectToString(i.get("L VL"))) ? ROAD_FAIL_EVENT_TYPE_CODE : MISC_EVENT_TYPE_CODE);
        output.put("severity", null);
        output.put("incidentCode", (Function<Map<String, Object>, Object>) i -> i.get("JOB CODE"));
        output.put("repairCode", null);
        output.put("noDefectFound", null);
        output.put("oemResponsibility", null);
        output.put("causeCode", null);
        output.put("reportedDefectLevel", (Function<Map<String, Object>, Object>) i -> i.get("L VL"));
        output.put("kwHours", null);
        output.put("mileage", null);
        output.put("incidentDescription", (Function<Map<String, Object>, Object>) i -> i.get("REPORTED"));
        output.put("incidentLocation", (Function<Map<String, Object>, String>) i ->
                (ObjectUtils.isNotEmpty(i.get("REPAIRED")) && StringUtils.isNotBlank(objectToString(i.get("RPT CONSIST")))) ? (i.get("RPT STATION") + " : " + i.get("RPT CONSIST")) :
                        (objectToString(i.get("RPT STATION"))));
        output.put("repairDescription", (Function<Map<String, Object>, Object>) i -> {
            String repairedStr = objectToString(i.get("REPAIRED"));
            boolean hasRepairLookup = ObjectUtils.isNotEmpty(i.get("REPAIR_LOOKUP"));
            boolean hasRepairDate = ObjectUtils.isNotEmpty(i.get("RPR DATE"));
            boolean isClosed = ObjectUtils.isNotEmpty(repairedStr) && hasRepairLookup && hasRepairDate;

            if (isClosed) {
                return (StringUtils.equals(repairedStr, ".") || StringUtils.isEmpty(repairedStr)) ? NO_DATA_EXISTS : repairedStr;
            }

            return (hasRepairLookup && hasRepairDate) ? NO_DATA_EXISTS : null;
        });
        output.put("repairLocation", (Function<Map<String, Object>, Object>) i -> i.get("REPAIR_LOOKUP"));
        output.put("repairLocationDescription", (Function<Map<String, Object>, Object>) i -> i.get("RPR PLACE"));
        output.put("shoppingGUID", null);
        output.put("createdDate", (Function<Map<String, Object>, LocalDateTime>) i -> LocalDateTime.now());
        output.put("updatedDate", null);
        output.put("incidentDate", (Function<Map<String, Object>, LocalDateTime>) i ->
                LocalDateTime.of(((LocalDateTime)i.get("RPT DATE")).toLocalDate(),
                                formatLocalTime(objectToString(i.get("RPT TIME"))))
                        .atZone(ZoneId.of("America/Chicago")).withZoneSameInstant(ZoneId.of("UTC"))
                        .toLocalDateTime());
        output.put("arrivalDate", (Function<Map<String, Object>, LocalDateTime>) i ->
                ObjectUtils.isNotEmpty(i.get("RPT DATE")) ?
                        LocalDateTime.of(((LocalDateTime)i.get("RPT DATE")).toLocalDate(),
                                        formatLocalTime(objectToString(i.get("RPT TIME"))))
                                .atZone(ZoneId.of("America/Chicago")).withZoneSameInstant(ZoneId.of("UTC"))
                                .toLocalDateTime() : null);
        output.put("workStartDate", (Function<Map<String, Object>, LocalDateTime>) i ->
                ObjectUtils.isNotEmpty(i.get("RPT DATE")) ?
                        LocalDateTime.of(((LocalDateTime)i.get("RPT DATE")).toLocalDate(),
                                        formatLocalTime(objectToString(i.get("RPT TIME"))))
                                .atZone(ZoneId.of("America/Chicago")).withZoneSameInstant(ZoneId.of("UTC"))
                                .toLocalDateTime() : null);
        output.put("releaseDate", (Function<Map<String, Object>, LocalDateTime>) i ->
                ObjectUtils.isNotEmpty(i.get("RPR DATE")) ?
                        LocalDateTime.of(((LocalDateTime)i.get("RPR DATE")).toLocalDate(),
                                        formatLocalTime(objectToString(i.get("RPR TIME"))))
                                .atZone(ZoneId.of("America/Chicago")).withZoneSameInstant(ZoneId.of("UTC"))
                                .toLocalDateTime() : null);
        output.put("createdByUser", (Function<Map<String, Object>, String>) i -> "BNSFImport");
        output.put("updatedByUser", null);
        output.put("closedByUser", (Function<Map<String, Object>, String>) i ->
                ObjectUtils.isNotEmpty(i.get("RPR DATE")) ?
                        "BNSFImport" : null);
        output.put("recordHash", null);
        output.put("deleted", null);
        output.put("originalRemoteId", null);
        output.put("customAttributes", null);
        configMap.put("output", output);

        return configMap;
    }

    public List<EventImportDto> importExcel2JSON(InputStream excelFile) {
        try (Workbook workbook = new XSSFWorkbook(excelFile)) {
            Sheet sheet;
            if (workbook.getNumberOfSheets() > 0) {
                sheet = workbook.getSheetAt(0);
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
            //Map<String, Integer> locations = (Map<String, Integer>) Config_dict.get("locations");
            Function<Map<String, Object>, Boolean> validate = (Function<Map<String, Object>, Boolean>) configMap.get("validate");
            int startRow = (int) configMap.get("startrow");
            Map<String, Object> outputConfig = (Map<String, Object>) configMap.get("output");
            Set<String> stringSet = new HashSet<>(mandatoryColumnsMap.keySet());
            Set<String> headers = new HashSet<>();
            // Validate layout
            for (int col = 0; col < sheet.getRow(4).getLastCellNum(); col++) {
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

                        if (columnConfig.containsKey("REPAIR_LOOKUP") && (boolean) columnConfig.get("REPAIR_LOOKUP")) {
                            Object cellValue = getCellValue(cell);
                            String value = (cellValue != null) ? cellValue.toString().trim() : null;
                            rowData.put("REPAIR_LOOKUP", StringUtils.isNotBlank(value) ? value : null);
                        }
                    }
                }

                if (validate.apply(rowData)) {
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
