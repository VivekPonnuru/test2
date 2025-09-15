package com.progressrail.lts.events.ms.crud;

import com.progressrail.lts.events.ms.crud.service.DynamicQueryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

import static com.progressrail.lts.events.ms.support.EventServiceConstants.*;


@RestController
@RequestMapping(value = {"/dynamicQuery", "/noAuth/dynamicQuery"})
public class DynamicQueryController {

    @Autowired
    private DynamicQueryService dynamicQueryService;

    @PostMapping("/execute")
    public ResponseEntity<Object> executeQuery(HttpServletResponse response, @RequestBody String sqlQuery) throws IOException {
        return ResponseEntity.ok(dynamicQueryService.executeQuery(sqlQuery,response));
    }

    @PostMapping("/generateCSV")
    public ResponseEntity<byte[]> generateCSV(@RequestBody String sqlQuery){

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        headers.setContentDispositionFormData(ATTACHMENT, DYNAMIC_QUERY_REPORT+".csv");

        byte[] csvBytes = dynamicQueryService.executeQueryAndGenerateCSV(sqlQuery).getBytes();

        return new ResponseEntity<>(csvBytes, headers, HttpStatus.OK);
    }
}
