package com.progressrail.lts.events.ms.crud.jpa.repository;

import com.progressrail.lts.events.ms.crud.jpa.entity.WorkItemType;
import com.progressrail.lts.events.ms.crud.jpa.entity.WorkItemTypeParameters;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.CrudRepository;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface WorkItemTypeParametersRepository extends CrudRepository<WorkItemTypeParameters, Long>, JpaSpecificationExecutor<WorkItemTypeParameters> {

    WorkItemTypeParameters findByUuid(UUID uuid);

    Set<WorkItemTypeParameters> findAllByWorkItemTypeEqualsAndWorkItemTypeParameterEqualsAndStatusEquals(WorkItemType workItemType, String workItemTypeParameter, String status);

    Set<WorkItemTypeParameters> findAllByWorkItemTypeEqualsAndWorkItemTypeParameterInAndStatusEquals(WorkItemType workItemType, String[] workItemTypeParameters, String status);

    WorkItemTypeParameters findByWorkItemTypeAndWorkItemTypeParameterAndStatusEquals(WorkItemType workItemType, String workItemTypeParameter, String status);

    List<WorkItemTypeParameters> findByWorkItemTypeParameterInAndStatusEquals(List<String> workItemTypeParameters, String status);

    List<WorkItemTypeParameters> findByWorkItemTypeParameterEqualsAndStatusEqualsAndDeleted(String workItemTypeParameter, String status, boolean deletedFlag);

    Set<WorkItemTypeParameters> findAllByWorkItemType_UuidEqualsAndWorkItemTypeParameterEqualsAndStatusEquals(UUID workItemTypeUuid, String workItemTypeParameter, String status);

    Set<WorkItemTypeParameters> findAllByWorkItemType_UuidInAndWorkItemTypeParameterEqualsAndStatusEquals(Set<UUID> workItemTypeUuids, String workItemTypeParameter, String status);

    Set<WorkItemTypeParameters> findAllByWorkItemType_UuidInAndWorkItemTypeParameterInAndStatusEquals(Set<UUID> workItemTypeUuids, String[] workItemTypeParameters, String status);

    List<WorkItemTypeParameters> findAllByStatusAndDeleted(String status, Boolean deleted);

    List<WorkItemTypeParameters> findAllByStatusAndDeletedAndWorkItemType_WorkItemTypeId(String status, Boolean deleted, Long workItemTypeId);

    List<WorkItemTypeParameters> findAllByStatusAndDeletedAndWorkItemTypeParameterAndWorkItemType_WorkItemTypeIdIn(String status, Boolean deleted, String workItemTypeParameter, Set<Long> workItemTypeIds);

    Set<WorkItemTypeParameters> findAllByWorkItemType_UuidInAndWorkItemTypeParameterEqualsAndStatusEquals(List<UUID> workItemTypeUuids, String workItemTypeParameter, String status);

    List<WorkItemTypeParameters> findAllByStatusAndDeletedAndWorkItemTypeParameterIn(String status, Boolean deleted, List<String> workItemTypeParameters);

}
