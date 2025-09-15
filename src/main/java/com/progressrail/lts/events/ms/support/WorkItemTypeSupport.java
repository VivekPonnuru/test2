package com.progressrail.lts.events.ms.support;

import com.progressrail.lts.events.common.dto.WorkItemTypeDto;
import com.progressrail.lts.events.ms.crud.jpa.entity.WorkItemType;
import com.progressrail.lts.events.ms.crud.jpa.repository.WorkItemTypeRepository;
import com.progressrail.lts.events.ms.crud.service.exception.ResourceNotFoundException;
import com.progressrail.lts.events.ms.crud.service.exception.ValidationException;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Objects;

import static com.progressrail.lts.events.ms.support.EventServiceConstants.ERROR_WORKITEM_CODE;
import static com.progressrail.lts.events.ms.support.EventServiceConstants.WORK_ITEM_TYPE_NOT_AVAILABLE_FOR_CODE;

@Component
public class WorkItemTypeSupport {

    @Autowired
    private WorkItemTypeRepository workItemTypeRepository;
    /**
     * Map WorkItemType to WorkItemTypeDto
     *
     * @param workItemType WorkItemType
     * @return WorkItemTypeDto
     */
    public WorkItemTypeDto mapWorkItemTypeToWorkItemTypeDto(WorkItemType workItemType) {
        WorkItemTypeDto workItemTypeDto = WorkItemTypeDto.builder().build();
        workItemTypeDto.setUuid(String.valueOf(workItemType.getUuid()));
        workItemTypeDto.setWorkItemCode(workItemType.getWorkItemCode());
        workItemTypeDto.setWorkItemDescription(workItemType.getWorkItemDescription());
        workItemTypeDto.setDisplayOrder(workItemType.getDisplayOrder());
        workItemTypeDto.setShoppingTask(workItemType.getShoppingTask());
        workItemTypeDto.setCreateDuringShopping(workItemType.getCreateDuringShopping());
        workItemTypeDto.setStatus(workItemType.getStatus());
        workItemTypeDto.setIsDeleted(workItemType.getDeleted());
        workItemTypeDto.setCreatedBy(workItemType.getCreatedBy());
        workItemTypeDto.setLastUpdatedBy(workItemType.getLastUpdatedBy());
        workItemTypeDto.setCreatedDate(workItemType.getCreatedDate());
        workItemTypeDto.setLastUpdatedDate(workItemType.getLastUpdatedDate());

        return workItemTypeDto;
    }

    public void mapWorkItemTypeDtoToWorkItemType(WorkItemType workItemType, WorkItemTypeDto workItemTypeDto) {
        workItemType.setWorkItemCode(workItemTypeDto.getWorkItemCode());
        workItemType.setWorkItemDescription(workItemTypeDto.getWorkItemDescription());
        workItemType.setDisplayOrder(workItemTypeDto.getDisplayOrder());
        workItemType.setShoppingTask(workItemTypeDto.getShoppingTask());
        workItemType.setCreateDuringShopping(workItemTypeDto.getCreateDuringShopping());
        workItemType.setDeleted(workItemTypeDto.getIsDeleted());
        workItemType.setCreatedBy(workItemTypeDto.getCreatedBy());
        workItemType.setLastUpdatedBy(workItemTypeDto.getLastUpdatedBy());
    }

    public static WorkItemType mapWorkItemTypeDtoToWorkItemType(WorkItemTypeDto workItemTypeDto) {
        WorkItemType workItemType = new WorkItemType();
        workItemType.setWorkItemCode(workItemTypeDto.getWorkItemCode());
        workItemType.setWorkItemDescription(workItemTypeDto.getWorkItemDescription());
        workItemType.setDisplayOrder(workItemTypeDto.getDisplayOrder());
        workItemType.setShoppingTask(workItemTypeDto.getShoppingTask());
        workItemType.setCreateDuringShopping(workItemTypeDto.getCreateDuringShopping());
        workItemType.setStatus(StatusList.Active.name());
        workItemType.setDeleted(workItemTypeDto.getIsDeleted());
        workItemType.setCreatedBy(workItemTypeDto.getCreatedBy());
        workItemType.setLastUpdatedBy(workItemTypeDto.getLastUpdatedBy());

        return workItemType;
    }

    /**
     * Validate and get WorkItemType by workItemTypeCode
     *
     * @param workItemTypeCode WorkItemTypeCode
     * @return WorkItemType
     */
    public WorkItemType validateAndGetWorkItemTypeByCode(String workItemTypeCode) {
        WorkItemType workItemType = workItemTypeRepository.findByWorkItemCode(workItemTypeCode);
        if(Objects.nonNull(workItemType)) {
            return workItemType;
        }
        throw new ResourceNotFoundException(String.format(WORK_ITEM_TYPE_NOT_AVAILABLE_FOR_CODE, workItemTypeCode));
    }

    public static void validateWorkItemTypeFields(WorkItemTypeDto workItemTypeDto) {
        if (StringUtils.isBlank(workItemTypeDto.getWorkItemCode())) {
            throw new ValidationException(ERROR_WORKITEM_CODE);
        }
    }
}
