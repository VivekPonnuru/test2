package com.progressrail.lts.events.ms.crud;

import com.progressrail.lts.events.common.api.ModificationControllerOperations;
import com.progressrail.lts.events.common.dto.ModificationDto;
import com.progressrail.lts.events.common.dto.ModificationEventDto;
import com.progressrail.lts.events.ms.crud.service.ModificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(value = {"/modification", "/noAuth/modification"})
public class ModificationController implements ModificationControllerOperations {

    @Autowired
    private ModificationService modificationService;

    @Override
    public List<ModificationDto> getAll() {
        return modificationService.getAll();
    }

    @Override
    public ResponseEntity<ModificationDto> getByUuid(String uuid) {
        return ResponseEntity.ok(modificationService.getByUuid(uuid));
    }

    @GetMapping("/getAllModifications")
    public ResponseEntity<Page<ModificationEventDto>> getAllModifications(@RequestParam(required = false) String searchTerm,
                                                                          @RequestParam(required = false) String status,
                                                                          @RequestParam(required = false) List<Long> modificationTypes,
                                                                          @RequestParam Integer page,
                                                                          @RequestParam Integer size,
                                                                          @RequestParam(required = false) String sortingOrder) {
        return ResponseEntity.ok(modificationService.getAllModifications(searchTerm, status, modificationTypes, page, size, sortingOrder));
    }

    @PostMapping("/create")
    public ResponseEntity<ModificationDto> create(@RequestBody ModificationDto modificationDto) {
        return ResponseEntity.ok(modificationService.createModification(modificationDto));
    }

    @PutMapping("/{uuid}")
    public ResponseEntity<ModificationDto> updateByUuid(@PathVariable final String uuid, @RequestBody ModificationDto modificationDto) {
        return ResponseEntity.ok(modificationService.updateByUuid(uuid, modificationDto));
    }

    @DeleteMapping("/{uuid}")
    public ResponseEntity<ModificationDto> deleteByUuid(@PathVariable final String uuid) {
        return ResponseEntity.ok(modificationService.deleteByUuid(uuid));
    }

    @GetMapping("/searchByModNumberOrDescription")
    public ResponseEntity<List<ModificationDto>> getModificationByModNumberOrModDescription(@RequestParam("search_term") String searchTerm) {
        return ResponseEntity.ok(modificationService.getModificationByModNumberOrModDescription(searchTerm));
    }

}