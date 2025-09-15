package com.progressrail.lts.events.ms.crud;

import com.progressrail.lts.events.common.dto.TempURLResponseDTO;
import com.progressrail.lts.events.ms.crud.service.DocumentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

import static com.progressrail.lts.events.ms.support.EventServiceConstants.FILE_UPLOAD_SUCCESS_MESSAGE;
import static com.progressrail.lts.events.ms.support.EventServiceConstants.MESSAGE;

@RestController
@RequestMapping(value = {"/document", "/noAuth/document"})
public class DocumentController {

    @Autowired
    private DocumentService documentService;

    @PostMapping("/upload")
    public ResponseEntity<Map<String, String>> upload(@RequestParam("files") MultipartFile[] files,
                                                      @RequestParam Long eventWorkItemId,
                                                      @RequestParam String createdBy) {
        documentService.upload(files, eventWorkItemId, createdBy);
        return ResponseEntity.ok(Map.of(MESSAGE, FILE_UPLOAD_SUCCESS_MESSAGE));
    }

    @GetMapping("/tempUrl")
    public ResponseEntity<List<TempURLResponseDTO>> fetchTempUrlsForEventWorkItem(@RequestParam("eventWorkItemId") String eventWorkItemId) throws Exception {
        return ResponseEntity.ok(documentService.fetchTempUrlsForEventWorkItem(eventWorkItemId));
    }

    @DeleteMapping("/delete")
    public ResponseEntity<HttpStatus> deleteEventWorkItemImage(@RequestParam("itemId") String itemId,
                                                               @RequestParam("name") String name, @RequestParam("lastUpdatedBy") String lastUpdatedBy) {
        documentService.deleteEventWorkItemImage(itemId, name, lastUpdatedBy);
        return new ResponseEntity<>(HttpStatus.OK);
    }
}
