package com.progressrail.lts.events.ms.crud.service;

import com.progressrail.lts.events.ms.crud.service.exception.*;
import com.progressrail.lts.events.ms.support.DynamicQueryExport;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.ObjectUtils;

import javax.servlet.http.HttpServletResponse;
import javax.sql.DataSource;

import java.io.IOException;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.*;

import static com.progressrail.lts.events.ms.support.EventServiceConstants.*;

@Service
public class DynamicQueryService {

    @Autowired
    private DataSource dataSource;

    public List<Map<String, Object>> executeQuery(String sqlQuery,HttpServletResponse response) {

        validateQueryString(sqlQuery);

        try {
            List<Map<String, Object>> resultList = new ArrayList<>();
            PreparedStatement preparedStatement=dataSource.getConnection().prepareStatement(sqlQuery);
            ResultSet resultSet=preparedStatement.executeQuery();
            while (resultSet.next()) {
                resultList.add(getValues(resultSet));
            }
            excelGenerateOnQueryResponse(resultList,response);

            return resultList;
        }
        catch (OutOfMemoryError | IOException exception){
            exception.printStackTrace();
           throw new OutOfMemoryException(FETCH_LESS_NUMBER_OF_RECORDS);
        }
        catch(Exception e) {
            e.printStackTrace();
          throw new ServiceNotReachableException(ERROR_OCCURRED_EXPORT);
        }
    }

    public String executeQueryAndGenerateCSV(String sqlQuery) {
        // Validate Query
        validateQueryString(sqlQuery);

        try {
            List<Map<String, String>> resultList = new ArrayList<>();

            PreparedStatement preparedStatement = dataSource.getConnection().prepareStatement(sqlQuery);

            ResultSet resultSet = preparedStatement.executeQuery();
            while (resultSet.next()) {
                resultList.add(getValuesAsString(resultSet));
            }
            return csvGenerateOnQueryResponse(resultList);
        }
        catch (OutOfMemoryError exception){
            exception.printStackTrace();
            throw new OutOfMemoryException(FETCH_LESS_NUMBER_OF_RECORDS);
        }
        catch(Exception e) {
            e.printStackTrace();
            throw new ServiceNotReachableException(ERROR_OCCURRED_EXPORT);
        }
    }

    private String csvGenerateOnQueryResponse(List<Map<String, String>> resultList) {
        StringBuilder csvContent = new StringBuilder();
        if(resultList.isEmpty()) {

        } else {
            Map<String, String> objectMap = resultList.get(0);
            csvContent.append(String.join(",", objectMap.keySet()));
            resultList.forEach(resultMap -> {
                csvContent.append('\n');
                csvContent.append(String.join(",", resultMap.values()));
            });
        }

        return csvContent.toString();
    }

    private void validateQueryString(String sqlQueryString) {
        if(StringUtils.containsAnyIgnoreCase(sqlQueryString, DDL_DML_KEYWORDS)) {
            throw new ValidationException(INVALID_SQL_QUERY);
        }
    }

    private LinkedHashMap<String, Object> getValues(ResultSet resultSet) throws SQLException {
        ResultSetMetaData metadata = resultSet.getMetaData();
        int numberOfCols = metadata.getColumnCount();

        LinkedHashMap<String, Object> resultMap = new LinkedHashMap<>();
        for(int i=1; i <= numberOfCols; i++) {
            resultMap.put(metadata.getColumnName(i), resultSet.getObject(i));
        }

        return resultMap;
    }

    private LinkedHashMap<String, String> getValuesAsString(ResultSet resultSet) throws SQLException {
        ResultSetMetaData metadata = resultSet.getMetaData();
        int numberOfCols = metadata.getColumnCount();

        LinkedHashMap<String, String> resultMap = new LinkedHashMap<>();
        for(int i=1; i <= numberOfCols; i++) {
            resultMap.put(metadata.getColumnName(i), resultSet.getString(i));
        }

        return resultMap;
    }
    private void excelGenerateOnQueryResponse(List<Map<String, Object>> queryResponse, HttpServletResponse response) throws IOException {

        if(ObjectUtils.isEmpty(queryResponse)) {
            throw new NoRecordsFoundException(NO_RECORDS_FOUND);
        }
        DynamicQueryExport generator = new DynamicQueryExport(queryResponse, response);
        generator.fetchQueryDetailsFromDb();
    }
}
