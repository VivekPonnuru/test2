package com.progressrail.lts.events.ms.support;

import com.progressrail.lts.events.common.dto.EventImportDto;
import com.progressrail.lts.events.ms.crud.service.exception.ValidationException;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DateUtil;
import org.springframework.web.multipart.MultipartFile;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.IOException;
import java.io.InputStream;
import static com.progressrail.lts.events.ms.support.ExcelSupport.*;
import static com.progressrail.lts.events.ms.support.EventServiceConstants.*;

public class ExcelFileUpload {

    public static boolean isValidFile(MultipartFile multipartFile){
        return Objects.equals(multipartFile.getContentType(), "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
    }

    public static boolean isValidFileUP(MultipartFile multipartFile){
        return (Objects.equals(multipartFile.getContentType(), "application/vnd.ms-excel")) || (Objects.equals(multipartFile.getContentType(), "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
    }

    public static List<EventImportDto> getCustomersDataFromExcel(InputStream inputStream) throws IOException, ParseException {


        List<EventImportDto> eventImportDtos = new ArrayList<>();
        try {
            XSSFWorkbook workbook = new XSSFWorkbook(inputStream);
            XSSFSheet sheet = workbook.getSheetAt(0);
            if(isSheetEmpty(sheet)) {
                throw new ValidationException(EMPTY_EXCEL_FILE);
            }
            int rowIndex = 0;
            if(!checkHeadersMatching(sheet.getRow(0)))
                throw new ValidationException(EXCEL_HEADERS_IMPROPER_FORMAT);
            for (Row row : sheet) {
                if (rowIndex == 0) {
                    rowIndex++;
                    continue;
                }
                if(isRowEmpty(row)) break;

                int cellIndex = 0;
                EventImportDto eventImportDto = new EventImportDto();
                while (cellIndex < 16) {

                    // If the cell is empty or null
                    Cell cell = row.getCell(cellIndex);
                    if(ObjectUtils.isEmpty(cell)) {
                        cellIndex++;
                        continue;
                    }

                    switch (cellIndex) {
                        case 0->{
                            if(StringUtils.isNotBlank(handleCellValue(cell))) {
                                eventImportDto.setUnitId(handleCellValue(cell).replaceAll("\\s+","").toUpperCase());
                            }
                            else {
                                return eventImportDtos;
                            }
                        }
                        case 1-> eventImportDto.setEventTypeCode(handleCellValue(cell));


                        case 2->{
                            eventImportDto.setRrDefectLevel(handleCellValue(cell));
                        }
                        case 3->{
                            eventImportDto.setRrFailCode(handleCellValue(cell));
                        }
                        case 4->{
                            eventImportDto.setFailureDescription(handleCellValue(cell));
                        }
                        case 5->{
                            eventImportDto.setTimezone(handleCellValue(cell));
                        }
                        case 6-> {
                            if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell) ) {
                                Date date = cell.getDateCellValue();
                                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
                                String formattedDate = sdf.format(date);
                                eventImportDto.setFailureDateTime(convertToUTCDate((formattedDate),(StringUtils.isNotBlank(eventImportDto.getTimezone())?eventImportDto.getTimezone():DEFAULT_TIMEZONE),false));
                            }
                            else if (ObjectUtils.isNotEmpty(cell.getStringCellValue())) {
                                eventImportDto.setFailureDateTime(convertToUTCDate((cell.getStringCellValue()),(StringUtils.isNotBlank(eventImportDto.getTimezone())?eventImportDto.getTimezone():DEFAULT_TIMEZONE),false));
                            }
                            else {
                                eventImportDto.setFailureDateTime(null);
                            }
                        }
                        case 7-> {
                            eventImportDto.setFailureLocation(handleCellValue(cell));
                        }
                        case 8-> eventImportDto.setCreatedUserId(handleCellValue(cell));

                        case 9-> {
                            if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell) ) {
                                Date date = cell.getDateCellValue();
                                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
                                String formattedDate = sdf.format(date);
                                eventImportDto.setReleaseDateTime(convertToUTCDate((formattedDate),(StringUtils.isNotBlank(eventImportDto.getTimezone())?eventImportDto.getTimezone():DEFAULT_TIMEZONE),true));
                            }
                            else if (ObjectUtils.isNotEmpty(cell.getStringCellValue())) {
                                eventImportDto.setReleaseDateTime(convertToUTCDate((cell.getStringCellValue()),(StringUtils.isNotBlank(eventImportDto.getTimezone())?eventImportDto.getTimezone():DEFAULT_TIMEZONE),true));
                            }
                            else {
                                eventImportDto.setReleaseDateTime(null);
                            }
                        }
                        case 10->eventImportDto.setRepairLocation(handleCellValue(cell));

                        case 11-> eventImportDto.setRepairDescription(handleCellValue(cell));
                        case 12 -> eventImportDto.setReleaseUserId(handleCellValue(cell));
                        case 13 -> eventImportDto.setComment(handleCellValue(cell));
                        case 14 -> eventImportDto.setFailureTag(handleCellValue(cell));
                        case 15 -> eventImportDto.setRrUniqueIdentifier(handleCellValue(cell));
                    }
                    cellIndex++;
                }
                eventImportDtos.add(eventImportDto);
            }

        } catch (IOException e) {
            e.getStackTrace();
        }
        return eventImportDtos;
    }
    private static String handleCellValue(Cell cell){
        if (ObjectUtils.isNotEmpty(cell)) {
            if (cell.getCellType() == CellType.STRING) {
                return  cell.getStringCellValue();
            } else if (cell.getCellType() == CellType.NUMERIC) {
                return String.valueOf((int) cell.getNumericCellValue()); // Assuming the numeric value should be an integer
            } else {
                return EMPTY_STRING;
            }
        } else {
            return EMPTY_STRING;
        }

    }

    private static Date convertToUTCDate(String dateString,String timeZone,boolean releaseDateFlag) throws ParseException {

        TimeZone convertedTimeZone = TimeZone.getTimeZone(timeZone);

        Date utcDate = convertToUTCDate(dateString, convertedTimeZone,releaseDateFlag);
        return utcDate;
    }

    private static boolean checkHeadersMatching(Row row){
        List<String> headers = new ArrayList<>();
        for (int col = 0; col<row.getPhysicalNumberOfCells(); col++){
            String cellValue  = handleCellValue(row.getCell(col));
            if(StringUtils.isNotBlank(cellValue)){
                headers.add(cellValue.replaceAll("\\s+", " ").trim().toUpperCase());
            }
        }
        if(!headers.containsAll(IMPORT_EVENTS_HEADERS_LIST)){
            return false;
        }
        return true;
    }
    public static Date convertToUTCDate(String dateString, TimeZone timeZone,boolean releaseDateFlag) throws ParseException {
        // List of patterns we want to support
                String[] patterns = {
                "yyyy-MM-dd HH.mm.ss",
                "yyyy-MM-dd"
        };

        Date parsedDate = null;

        for (String pattern : patterns) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat(pattern);
                sdf.setLenient(false);
                sdf.setTimeZone(timeZone);
                parsedDate = sdf.parse(dateString);
                break;
            } catch (ParseException ignored) {
                if(releaseDateFlag) {
                    SimpleDateFormat sdf = new SimpleDateFormat(pattern);
                    sdf.setTimeZone(timeZone);
                    parsedDate = sdf.parse(INVALID_DEFAULT_RELEASEDATE);
                }
            }
        }

        if (parsedDate == null) {
            return null;
        }

        // Convert parsed date to UTC
        SimpleDateFormat utcFormat = new SimpleDateFormat(DATE_TIME_FORMAT);
        utcFormat.setTimeZone(TimeZone.getTimeZone("UTC"));
        String utcDateString = utcFormat.format(parsedDate);

        return utcFormat.parse(utcDateString);
    }

}