package com.progressrail.lts.events.ms.crud;

import com.progressrail.lts.events.common.api.WorkItemTypeControllerOperations;
import com.progressrail.lts.events.common.dto.WorkItemTypeDto;
import com.progressrail.lts.events.ms.crud.service.WorkItemTypeService;
import lombok.NonNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(value = {"/workitemtype", "/noAuth/workitemtype"})
public class WorkItemTypeController implements WorkItemTypeControllerOperations {

    private final WorkItemTypeService workItemTypeService;

    @Autowired
    public WorkItemTypeController(@NonNull final WorkItemTypeService workItemTypeService) {
        this.workItemTypeService = workItemTypeService;
    }

    @Override
    public List<WorkItemTypeDto> getAll() {
        return this.workItemTypeService.getAll();
    }

    @GetMapping("/getAllWorkItemTypes")
    public ResponseEntity<Page<WorkItemTypeDto>> getAllWorkItemTypes(@RequestParam(required = false) String searchTerm,
                                                                        @RequestParam Integer page,
                                                                        @RequestParam Integer size) {
        return ResponseEntity.ok(workItemTypeService.getAllWorkItemTypes(searchTerm, page, size));
    }

    @Override
    public ResponseEntity<WorkItemTypeDto> getByUuid(@PathVariable final String uuid) {
        WorkItemTypeDto workItemTypeDto = WorkItemTypeDto.builder().build();
        try {
            workItemTypeDto = this.workItemTypeService.getByUuid(uuid);
        } catch(Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST.value()).body(workItemTypeDto);
        }

        return ResponseEntity.ok(workItemTypeDto);
    }

    @PostMapping("/create")
    public ResponseEntity<WorkItemTypeDto> create(@RequestBody WorkItemTypeDto workItemTypeDto) {
        return ResponseEntity.ok(this.workItemTypeService.createWorkItemType(workItemTypeDto));
    }

    @PutMapping("/{uuid}")
    public ResponseEntity<WorkItemTypeDto> updateByUuid(@PathVariable final String uuid, @RequestBody WorkItemTypeDto workItemTypeDto) {
        return ResponseEntity.ok(this.workItemTypeService.updateByUuid(uuid, workItemTypeDto));
    }

    @DeleteMapping("/{uuid}")
    public ResponseEntity<WorkItemTypeDto> deleteByUuid(@PathVariable final String uuid) {
        return ResponseEntity.ok(this.workItemTypeService.deleteByUuid(uuid));
    }
}