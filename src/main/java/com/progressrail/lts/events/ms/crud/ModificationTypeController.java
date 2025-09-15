package com.progressrail.lts.events.ms.crud;

import com.progressrail.lts.events.common.api.ModificationTypeControllerOperations;
import com.progressrail.lts.events.common.dto.ModificationTypeDto;
import com.progressrail.lts.events.ms.crud.service.ModificationTypeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping(value = {"/modificationType", "/noAuth/modificationType"})
public class ModificationTypeController implements ModificationTypeControllerOperations {

    @Autowired
    private ModificationTypeService modificationTypeService;

    @Override
    public List<ModificationTypeDto> getAll() {
        return modificationTypeService.getAll();
    }

    @GetMapping("/getAllModificationTypes")
    public ResponseEntity<Page<ModificationTypeDto>> getAllModificationTypes(@RequestParam(required = false) String searchTerm,
                                                                          @RequestParam Integer page,
                                                                          @RequestParam Integer size) {
        return ResponseEntity.ok(modificationTypeService.getAllModificationTypes(searchTerm, page, size));
    }

    @Override
    public ResponseEntity<ModificationTypeDto> getByUuid(@PathVariable final String uuid) {
        return ResponseEntity.ok(modificationTypeService.getByUuid(uuid));
    }

    @PostMapping("/create")
    public ResponseEntity<ModificationTypeDto> create(@Valid @RequestBody ModificationTypeDto modificationTypeDto) {
        return ResponseEntity.ok(modificationTypeService.createModificationTypes(modificationTypeDto));
    }

    @PutMapping("/{uuid}")
    public ResponseEntity<ModificationTypeDto> updateByUuid(@PathVariable final String uuid, @Valid @RequestBody ModificationTypeDto modificationTypeDto) {
        return ResponseEntity.ok(modificationTypeService.updateByUuid(uuid, modificationTypeDto));
    }

    @DeleteMapping("/{uuid}")
    public ResponseEntity<ModificationTypeDto> deleteByUuid(@PathVariable final String uuid) {
        return ResponseEntity.ok(modificationTypeService.deleteByUuid(uuid));
    }
}
