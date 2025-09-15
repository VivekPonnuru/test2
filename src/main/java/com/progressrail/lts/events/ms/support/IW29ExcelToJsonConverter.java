package com.progressrail.lts.events.ms.support;

import com.progressrail.lts.events.common.dto.EventImportDto;
import com.progressrail.lts.events.common.dto.EventsExcelImportDto;
import com.progressrail.lts.events.ms.crud.service.exception.ValidationException;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.codehaus.plexus.util.StringUtils;

import java.io.InputStream;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;

import static com.progressrail.lts.events.ms.support.EventServiceConstants.*;
import static com.progressrail.lts.events.ms.support.ExcelSupport.*;
import static com.progressrail.lts.events.ms.support.EventsSupport.mapEventsExcelImportDtoToEventImportDto;
import static com.progressrail.lts.events.ms.support.ExcelSupport.isSheetEmpty;

public class IW29ExcelToJsonConverter {

    private Map<String, Object> createConfigMap() {

        Map<String, Object> configMap = new HashMap<>();

        Map<String, Object> columns = new HashMap<>();
        columns.put("SORT FIELD", createColumnMap(1, -1));
        columns.put("NOTIFICATION", createColumnMap(1, -1));
        columns.put("NOTIF.DATE", createColumnMap(1, -1));
        columns.put("DESCRIPTION", createColumnMap(1, -1));
        columns.put("LONG TEXT", createColumnMap(1, 0));
        columns.put("CREATED ON", createColumnMap(1, -1));
        columns.put("USER STATUS", createColumnMap(1, -1));
        columns.put("SUBDIVISION", createColumnMap(1, -1));
        columns.put("TRAIN ID", createColumnMap(1, -1));
        columns.put("MAIN WORKCTR", createColumnMap(1, -1));
        columns.put("COMPLETN DATE", createColumnMap(1, -1));
        columns.put("EQUIPMENT", createColumnMap(1, -1));
        columns.put("DEFECT CODE TYPE", createColumnMap(1, -1));
        columns.put("DEFECT CD", createColumnMap(1, -1));
        columns.put("EXCLUDE FROM FLY", createColumnMap(1, -1));
        configMap.put("columns", columns);
        configMap.put("startrow", 1);

        Map<String, Object> output = new HashMap<>();
        output.put("guid", null);
        output.put("assetGUID", (Function<Map<String, Object>, String>) i -> {
            Object sortField = i.get("SORT FIELD");
            if(ObjectUtils.isNotEmpty(sortField)) {
                if(sortField.toString().contains("KCSM")) {
                    return "KCSM" + Integer.parseInt(sortField.toString().substring(4));
                } else {
                    List<String> assetUid = Arrays.stream(StringUtils.split(sortField.toString(), " ")).toList();
                    return assetUid.get(0) + Integer.parseInt(assetUid.get(1));
                }
            }
            return null;
        });
        output.put("organizationGUID", (Function<Map<String, Object>, String>) i -> "CP");
        output.put("incidentType", (Function<Map<String, Object>, String>) i -> {
            List<String> set = new  ArrayList<String>( Arrays.asList("ISOL","PART","DEAD"));
            if(i.get("USER STATUS") != null &&
                    i.get("DEFECT CODE TYPE") != null &&
                    i.get("EXCLUDE FROM FLY") != null &&set.contains(i.get("USER STATUS").toString()) && StringUtils.equalsIgnoreCase(i.get("DEFECT CODE TYPE").toString(),"R") && StringUtils.equalsIgnoreCase(i.get("EXCLUDE FROM FLY").toString(),"#NA"))
                return ROAD_FAIL_EVENT_TYPE_CODE;
            else
                return  MISC_EVENT_TYPE_CODE;
        });
        output.put("severity", null);
        output.put("incidentCode",null);
        output.put("repairCode", null);
        output.put("noDefectFound", null);
        output.put("oemResponsibility", null);
        output.put("causeCode", null);
        output.put("reportedDefectLevel", (Function<Map<String, Object>, Object>) i -> ObjectUtils.isNotEmpty(i.get("USER STATUS"))?i.get("USER STATUS").toString():null);
        output.put("kwHours", null);
        output.put("mileage", null);
        output.put("incidentDescription", (Function<Map<String, Object>, Object>) i -> ObjectUtils.isNotEmpty(i.get("DESCRIPTION"))?i.get("DESCRIPTION"):null);
        output.put("incidentLocation", (Function<Map<String, Object>, String>) i -> {
            StringBuilder stringBuilder = new StringBuilder();
            if (ObjectUtils.isNotEmpty(i.get("SUBDIVISION")))
                stringBuilder.append(i.get("SUBDIVISION").toString());
            if (ObjectUtils.isNotEmpty(i.get("TRAIN ID")))
                stringBuilder.append(":"+i.get("TRAIN ID").toString());
            return String.valueOf(stringBuilder);
        });
        output.put("repairDescription",null);
        output.put("repairLocation", null);
        output.put("repairLocationDescription", null);
        output.put("shoppingGUID", null);
        output.put("createdDate", (Function<Map<String, Object>, LocalDateTime>) i -> LocalDateTime.now().atZone(ZoneId.of("America/Chicago")).withZoneSameInstant(ZoneId.of("UTC"))
                .toLocalDateTime());
        output.put("updatedDate", null);
        output.put("incidentDate", (Function<Map<String, Object>, LocalDateTime>) i ->{
            if(ObjectUtils.isNotEmpty(i.get("NOTIF.DATE"))) {

                String dateStr = i.get("NOTIF.DATE").toString();
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM/dd/yyyy");
                LocalDate notifDate = LocalDate.parse(dateStr, formatter);
                LocalTime time = LocalTime.of(1, 0);
                LocalDateTime combinedDateTime = LocalDateTime.of(notifDate, time);
                ZonedDateTime zonedDateTime = combinedDateTime.atZone(ZoneId.of("America/Chicago"));
                ZonedDateTime utcDateTime = zonedDateTime.withZoneSameInstant(ZoneId.of("UTC"));
                return  utcDateTime.toLocalDateTime();

            }
            return null;
        });

        output.put("arrivalDate", (Function<Map<String, Object>, LocalDateTime>) i ->{

            if(ObjectUtils.isNotEmpty(i.get("COMPLETN DATE"))) {

                String dateStr = i.get("COMPLETN DATE").toString();
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM/dd/yyyy");
                LocalDate date = LocalDate.parse(dateStr, formatter);
                LocalTime time = LocalTime.of(1, 0);
                LocalDateTime combinedDateTime = LocalDateTime.of(date, time);
                ZonedDateTime zonedDateTime = combinedDateTime.atZone(ZoneId.of("America/Chicago"));
                ZonedDateTime utcDateTime = zonedDateTime.withZoneSameInstant(ZoneId.of("UTC"));
                return  utcDateTime.toLocalDateTime();
            }
            return null;
        });

        output.put("workStartDate", (Function<Map<String, Object>, LocalDateTime>) i ->{
            if(ObjectUtils.isNotEmpty(i.get("COMPLETN DATE"))) {

                String dateStr = i.get("COMPLETN DATE").toString();
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM/dd/yyyy");
                LocalDate date = LocalDate.parse(dateStr, formatter);
                LocalTime time = LocalTime.of(1, 0);
                LocalDateTime combinedDateTime = LocalDateTime.of(date, time);
                ZonedDateTime zonedDateTime = combinedDateTime.atZone(ZoneId.of("America/Chicago"));
                ZonedDateTime utcDateTime = zonedDateTime.withZoneSameInstant(ZoneId.of("UTC"));
                return  utcDateTime.toLocalDateTime();
            }
            return null;
        });
        output.put("releaseDate", (Function<Map<String, Object>, LocalDateTime>) i ->{
            if(ObjectUtils.isNotEmpty(i.get("COMPLETN DATE"))) {
                String dateStr = i.get("COMPLETN DATE").toString();
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM/dd/yyyy");
                LocalDate date = LocalDate.parse(dateStr, formatter);
                LocalTime time = LocalTime.of(1, 0);
                LocalDateTime combinedDateTime = LocalDateTime.of(date, time);
                ZonedDateTime zonedDateTime = combinedDateTime.atZone(ZoneId.of("America/Chicago"));
                ZonedDateTime utcDateTime = zonedDateTime.withZoneSameInstant(ZoneId.of("UTC"));
                return  utcDateTime.toLocalDateTime();
            }
            return null;
        });
        output.put("createdByUser", (Function<Map<String, Object>, String>) i -> "CPKCImport");
        output.put("updatedByUser", null);
        output.put("closedByUser", (Function<Map<String, Object>, String>) i ->
                ObjectUtils.isNotEmpty(i.get("COMPLETN DATE"))?
                        "CPKCImport" : null);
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
            if (workbook.getNumberOfSheets() > 1) {
                sheet = workbook.getSheetAt(1);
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
        }
        catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private static Object getCellValue(Cell cell) {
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