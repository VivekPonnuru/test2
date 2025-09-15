package com.progressrail.lts.events.ms.crud.jpa.repository;

import com.progressrail.lts.events.ms.crud.jpa.entity.WorkItemType;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.CrudRepository;

import java.util.List;
import java.util.UUID;

public interface WorkItemTypeRepository extends CrudRepository<WorkItemType, Long> , JpaSpecificationExecutor<WorkItemType> {
    WorkItemType findByUuid(UUID uuid);

    WorkItemType findByWorkItemCode(String workItemCode);

    List<WorkItemType> findAllByStatusAndDeleted(String status, Boolean deleted);
}
