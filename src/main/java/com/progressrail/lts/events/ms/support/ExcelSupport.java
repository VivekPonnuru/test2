package com.progressrail.lts.events.ms.support;

import com.progressrail.lts.events.common.dto.EventImportDto;
import com.progressrail.lts.events.ms.crud.jpa.entity.Event;
import com.progressrail.lts.events.ms.crud.jpa.entity.EventType;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.poi.ss.usermodel.*;
import org.springframework.stereotype.Component;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;

@Component
public class ExcelSupport {

    public static boolean isSheetEmpty(Sheet sheet) {
        if (sheet.getPhysicalNumberOfRows() == 0) {
            return true;
        }

        for (Row row : sheet) {
            for (Cell cell : row) {
                if (cell.getCellType() != CellType.BLANK) {
                    return false;
                }
            }
        }

        return true;
    }
    public static boolean isRowEmpty(Row row) {
        if (row == null) {
            return true;
        }
        for (Cell cell : row) {
            if (cell != null && cell.getCellType() != CellType.BLANK) {
                // Check for non-empty values (including String, Numeric, etc.)
                if (cell.getCellType() == CellType.STRING && !cell.getStringCellValue().trim().isEmpty()) {
                    return false;
                } else if
                (cell.getCellType() == CellType.NUMERIC) {
                    return false;
                } else if (cell.getCellType() == CellType.BOOLEAN) {
                    return false;
                }
            }
        }
        return true;
        // All cells are empty or blank
    }

    public static String objectToString(Object object) {
        if(ObjectUtils.isNotEmpty(object)) {
            return object.toString();
        } else {
            return null;
        }
    }

    public static Object getCellValue(Cell cell) {
        if (cell == null) {
            return null;
        }
        switch (cell.getCellType()) {
            case STRING:
                return cell.getStringCellValue();
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    return cell.getLocalDateTimeCellValue();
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

    public static void setProperty(Object obj, String propertyName, Object value) {
        try {
            Field field = obj.getClass().getDeclaredField(propertyName);
            field.setAccessible(true); // In case the field is private
            if(value instanceof LocalDateTime || value instanceof LocalDate) {
                LocalDateTime localDateTime = (LocalDateTime) value;
                field.set(obj, Date.from(localDateTime.atZone(ZoneId.systemDefault()).toInstant()));
            } else {
                field.set(obj, value);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static Map<String, Object> createColumnMap(int row, int col) {
        Map<String, Object> columnMap = new HashMap<>();
        columnMap.put("row", row);
        columnMap.put("col", col);
        return columnMap;
    }

    public Event mapEventsImport(EventImportDto eventImportDto, Map<String, UUID> unitIdMap, Map<String, EventType> eventTypeMap) {
        Event event = new Event();
        event.setAssetUuid(unitIdMap.get(eventImportDto.getUnitId()));
        event.setEventType(eventTypeMap.get(eventImportDto.getEventTypeCode()));
        event.setEventDescription(eventImportDto.getFailureDescription());
        event.setEventDate(eventImportDto.getFailureDateTime());
        event.setEventLocation(eventImportDto.getFailureLocation());
        event.setEventCloseDate(eventImportDto.getReleaseDateTime());

        event.setDeleted(false);
        event.setCreatedBy(eventImportDto.getCreatedUserId());
        event.setCreatedDate(new Date());
        event.setLastUpdatedBy(eventImportDto.getReleaseUserId());
        event.setLastUpdatedDate(event.getCreatedDate());

        if(Objects.nonNull(eventImportDto.getReleaseDateTime()) && StringUtils.isNotBlank(eventImportDto
                .getRepairDescription()) && StringUtils.isNotBlank(eventImportDto.getRepairLocation())) {
            event.setStatus(StatusList.CLOSED.name());
        } else {
            event.setLastUpdatedBy(eventImportDto.getCreatedUserId());
            event.setStatus(StatusList.OPEN.name());
        }

        return event;
    }

}
