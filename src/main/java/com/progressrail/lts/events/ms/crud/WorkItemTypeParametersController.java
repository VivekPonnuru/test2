package com.progressrail.lts.events.ms.crud;

import com.progressrail.lts.events.common.api.WorkItemTypeParametersControllerOperations;
import com.progressrail.lts.events.common.dto.WorkItemTypeParametersDto;
import com.progressrail.lts.events.ms.crud.service.WorkItemTypeParametersService;
import lombok.NonNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping(value = {"/workitemtypeparameters", "/noAuth/workitemtypeparameters"})
public class WorkItemTypeParametersController implements WorkItemTypeParametersControllerOperations {

    private final WorkItemTypeParametersService workItemTypeParametersService;

    @Autowired
    public WorkItemTypeParametersController(@NonNull final WorkItemTypeParametersService workItemTypeParametersService) {
        this.workItemTypeParametersService = workItemTypeParametersService;
    }

    @Override
    public List<WorkItemTypeParametersDto> getAll() {

        List<WorkItemTypeParametersDto> workItemTypeParametersDtos = this.workItemTypeParametersService.getAll();

        return workItemTypeParametersDtos;
    }
    @GetMapping("/getAllWorkItemTypeParameters")
    public ResponseEntity<Page<WorkItemTypeParametersDto>> getAllWorkItemTypeParameters(@RequestParam(required = false) String searchTerm,
                                                                     @RequestParam Integer page,
                                                                     @RequestParam Integer size, @RequestParam(required = false) List<UUID> workItemTypeUuids) {
        return ResponseEntity.ok(workItemTypeParametersService.getAllWorkItemTypeParameters(searchTerm, page, size, workItemTypeUuids));
    }

    @Override
    public ResponseEntity<WorkItemTypeParametersDto> getByUuid(@PathVariable final String uuid) {

        WorkItemTypeParametersDto workItemTypeParametersDto = WorkItemTypeParametersDto.builder().build();
        try {
            workItemTypeParametersDto = this.workItemTypeParametersService.getByUuid(uuid);
        } catch(Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST.value()).body(workItemTypeParametersDto);
        }

        return ResponseEntity.ok(workItemTypeParametersDto);
    }

    @PostMapping("/create")
    public ResponseEntity<WorkItemTypeParametersDto> create(@RequestBody WorkItemTypeParametersDto workItemTypeParametersDto) {

        WorkItemTypeParametersDto createdWorkItemTypeParameter = this.workItemTypeParametersService.createWorkItemTypeParameters(workItemTypeParametersDto);

        return ResponseEntity.ok(createdWorkItemTypeParameter);
    }

    @PutMapping("/{uuid}")
    public ResponseEntity<WorkItemTypeParametersDto> updateByUuid(@PathVariable final String uuid, @RequestBody WorkItemTypeParametersDto workItemTypeParametersDto) {

        WorkItemTypeParametersDto updatedWorkItemTypeParameter = this.workItemTypeParametersService.updateByUuid(uuid, workItemTypeParametersDto);

        return ResponseEntity.ok(updatedWorkItemTypeParameter);
    }

    @DeleteMapping("/{uuid}")
    public ResponseEntity<WorkItemTypeParametersDto> deleteByUuid(@PathVariable final String uuid) {

        WorkItemTypeParametersDto deletedWorkItemTypeParameter = this.workItemTypeParametersService.deleteByUuid(uuid);

        return ResponseEntity.ok(deletedWorkItemTypeParameter);
    }

    @GetMapping("/eventType/{eventTypeUuid}/{workItemTypeParameter}")
    public Set<String> getWorkItemTypeValuesByEventTypeUuid(@PathVariable final UUID eventTypeUuid, @PathVariable final String workItemTypeParameter) {

        Set<String> workItemTypeValues = this.workItemTypeParametersService.getWorkItemTypeValuesByEventTypeUuid(eventTypeUuid, workItemTypeParameter);

        return workItemTypeValues;
    }

    @GetMapping("/eventType/getWorkItemTypeValues")
    public Set<String> getWorkItemTypeValuesByEventTypeAndWorkItemTypeParameters(@RequestParam("eventTypeUuid") UUID eventTypeUuid,
                                                                                 @RequestParam("workItemTypeParameters") String[] workItemTypeParameters) {

        Set<String> workItemTypeValues = this.workItemTypeParametersService.getWorkItemTypeValuesByEventTypeAndWorkItemTypeParameters(eventTypeUuid, workItemTypeParameters);

        return workItemTypeValues;
    }

    @GetMapping("/eventType/getWorkItemTypeValues/v2")
    public Map<String, Set<String>> getWorkItemTypeValuesByEventTypeAndWorkItemTypeParametersV2(@RequestParam("eventTypeUuid") UUID[] eventTypeUuids,
                                                                                 @RequestParam("workItemTypeParameters") String[] workItemTypeParameters) {

        return this.workItemTypeParametersService.getWorkItemTypeValuesByEventTypeAndWorkItemTypeParametersV2(eventTypeUuids, workItemTypeParameters);
    }

    @GetMapping("/get-color-codes")
    public ResponseEntity<List<WorkItemTypeParametersDto>> getEventTypeParametersForColorCodes() {
        return ResponseEntity.ok(this.workItemTypeParametersService.getWorkItemTypeParametersForColorCodes());
    }

    @GetMapping("/workItemType/{workItemTypeUuid}/{workItemTypeParameter}")
    public Set<String> getWorkItemTypeValuesByWorkItemTypeUuid(@PathVariable final UUID workItemTypeUuid, @PathVariable final String workItemTypeParameter) {

        Set<String> workItemTypeValues = this.workItemTypeParametersService.getWorkItemTypeValuesByWorkItemTypeUuid(workItemTypeUuid, workItemTypeParameter);

        return workItemTypeValues;
    }

    @PostMapping("/workItemType/{workItemTypeParameter}")
    public Map<String, Set<String>> getWorkItemTypeValuesByWorkItemTypeUuidV2(@RequestBody final Set<UUID> workItemTypeUuids, @PathVariable final String workItemTypeParameter) {

        return this.workItemTypeParametersService.getWorkItemTypeValuesByWorkItemTypeUuids(workItemTypeUuids, workItemTypeParameter);
    }

    @GetMapping("/workItemType/{workItemTypeUuid}")
    public List<WorkItemTypeParametersDto> getWorkItemTypeParametersByWorkItemTypeUid(@PathVariable final String workItemTypeUuid) {
        return workItemTypeParametersService.getWorkItemTypeParametersByWorkItemTypeUid(workItemTypeUuid);
    }

    @GetMapping("/workItemTypes")
    public Set<String> getWorkItemTypeValuesByWorkItemTypeUuids(@RequestParam final List<UUID> workItemTypeUuids, @RequestParam final String workItemTypeParameter) {
        return this.workItemTypeParametersService.getWorkItemTypeValuesByWorkItemTypeUuids(workItemTypeUuids, workItemTypeParameter);
    }
}