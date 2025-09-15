package com.progressrail.lts.events.ms.support;

import com.progressrail.lts.events.common.dto.WorkItemTypeParametersDto;
import com.progressrail.lts.events.ms.crud.jpa.entity.WorkItemTypeParameters;
import com.progressrail.lts.events.ms.crud.jpa.repository.WorkItemTypeRepository;
import com.progressrail.lts.events.ms.crud.service.exception.ValidationException;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Objects;

import static com.progressrail.lts.events.ms.support.EventServiceConstants.ERROR_WORKITEM_TYPE_PARAMETER;

@Component
public class WorkItemTypeParameterSupport {

    @Autowired
    private WorkItemTypeRepository workItemTypeRepository;

    @Autowired
    private WorkItemTypeSupport workItemTypeSupport;

    @Autowired
    private EventsUtils eventsUtils;

    public WorkItemTypeParametersDto mapWorkItemTypeParametersToWorkItemTypeParametersDto(WorkItemTypeParameters workItemTypeParameters) {

        WorkItemTypeParametersDto workItemTypeParametersDto = WorkItemTypeParametersDto.builder().build();
        workItemTypeParametersDto.setUuid(String.valueOf(workItemTypeParameters.getUuid()));
        if (Objects.nonNull(workItemTypeParameters.getWorkItemType())) {
            workItemTypeParametersDto.setWorkItemType(workItemTypeSupport.mapWorkItemTypeToWorkItemTypeDto(workItemTypeParameters.getWorkItemType()));
        }
        workItemTypeParametersDto.setWorkItemTypeParameter(workItemTypeParameters.getWorkItemTypeParameter());
        workItemTypeParametersDto.setWorkItemTypeValue(workItemTypeParameters.getWorkItemTypeValue());
        workItemTypeParametersDto.setStatus(workItemTypeParameters.getStatus());
        workItemTypeParametersDto.setIsDeleted(workItemTypeParameters.getDeleted());
        workItemTypeParametersDto.setCreatedBy(workItemTypeParameters.getCreatedBy());
        workItemTypeParametersDto.setLastUpdatedBy(workItemTypeParameters.getLastUpdatedBy());
        workItemTypeParametersDto.setCreatedDate(workItemTypeParameters.getCreatedDate());
        workItemTypeParametersDto.setLastUpdatedDate(workItemTypeParameters.getLastUpdatedDate());

        return workItemTypeParametersDto;
    }

    public WorkItemTypeParameters mapWorkItemTypeParametersDtoToWorkItemTypeParameters(WorkItemTypeParametersDto workItemTypeParametersDto) {
        WorkItemTypeParameters workItemTypeParameters = new WorkItemTypeParameters();
        if(Objects.nonNull(workItemTypeParametersDto.getWorkItemType())) {
            workItemTypeParameters.setWorkItemType(workItemTypeRepository.findByUuid(eventsUtils.getUuidFromString(workItemTypeParametersDto.getWorkItemType().getUuid())));
        }
        workItemTypeParameters.setWorkItemTypeParameter(workItemTypeParametersDto.getWorkItemTypeParameter());
        workItemTypeParameters.setWorkItemTypeValue(workItemTypeParametersDto.getWorkItemTypeValue());
        workItemTypeParameters.setStatus(StatusList.Active.name());
        workItemTypeParameters.setDeleted(workItemTypeParametersDto.getIsDeleted());
        workItemTypeParameters.setCreatedBy(workItemTypeParametersDto.getCreatedBy());
        workItemTypeParameters.setLastUpdatedBy(workItemTypeParametersDto.getLastUpdatedBy());

        return workItemTypeParameters;
    }

    public void mapWorkItemTypeParametersDtoToWorkItemTypeParameters(WorkItemTypeParameters workItemTypeParameters, WorkItemTypeParametersDto workItemTypeParametersDto) {
        if(Objects.nonNull(workItemTypeParametersDto.getWorkItemType())) {
            workItemTypeParameters.setWorkItemType(workItemTypeRepository.findByUuid(eventsUtils.getUuidFromString(workItemTypeParametersDto.getWorkItemType().getUuid())));
        }
        workItemTypeParameters.setWorkItemTypeParameter(workItemTypeParametersDto.getWorkItemTypeParameter());
        workItemTypeParameters.setWorkItemTypeValue(workItemTypeParametersDto.getWorkItemTypeValue());
        workItemTypeParameters.setDeleted(workItemTypeParametersDto.getIsDeleted());
        workItemTypeParameters.setCreatedBy(workItemTypeParametersDto.getCreatedBy());
        workItemTypeParameters.setLastUpdatedBy(workItemTypeParametersDto.getLastUpdatedBy());
    }

    public static void validateWorkItemTypeParameterFields(WorkItemTypeParametersDto workItemTypeParametersDto) {
        if (StringUtils.isBlank(workItemTypeParametersDto.getWorkItemTypeParameter())) {
            throw new ValidationException(ERROR_WORKITEM_TYPE_PARAMETER);
        }
    }
}
