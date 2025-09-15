package com.progressrail.lts.events.ms.crud.service;

import com.progressrail.lts.events.common.dto.WorkItemTypeDto;
import com.progressrail.lts.events.ms.crud.jpa.entity.WorkItemType;
import com.progressrail.lts.events.ms.crud.jpa.repository.WorkItemTypeRepository;
import com.progressrail.lts.events.ms.support.EventSupport;
import com.progressrail.lts.events.ms.support.StatusList;
import com.progressrail.lts.events.ms.support.WorkItemTypeSupport;
import lombok.NonNull;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import javax.persistence.criteria.CriteriaBuilder;
import javax.persistence.criteria.CriteriaQuery;
import javax.persistence.criteria.Predicate;
import javax.persistence.criteria.Root;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.stream.Collectors;

import static com.progressrail.lts.events.ms.support.WorkItemTypeSupport.mapWorkItemTypeDtoToWorkItemType;

@Service
public class WorkItemTypeService {

    @Autowired
    private WorkItemTypeRepository workItemTypeRepository;

    @Autowired
    private EventSupport eventSupport;

    @Autowired
    private WorkItemTypeSupport workItemTypeSupport;

    public List<WorkItemTypeDto> getAll() {
        List<WorkItemTypeDto> workItemTypeDtos = new ArrayList<>();
        workItemTypeRepository.findAllByStatusAndDeleted(StatusList.Active.name(), false).forEach(x -> workItemTypeDtos.add(workItemTypeSupport.mapWorkItemTypeToWorkItemTypeDto(x)));

        return workItemTypeDtos;
    }

    public WorkItemTypeDto getByUuid(@NonNull final String uuid) {
        return workItemTypeSupport.mapWorkItemTypeToWorkItemTypeDto(workItemTypeRepository.findByUuid(eventSupport.getUuidFromString(uuid)));
    }

    public WorkItemTypeDto createWorkItemType(final WorkItemTypeDto workItemTypeDto) {
        return workItemTypeSupport.mapWorkItemTypeToWorkItemTypeDto(workItemTypeRepository.save(mapWorkItemTypeDtoToWorkItemType(workItemTypeDto)));
    }

    public WorkItemTypeDto updateByUuid(@NonNull final String uuid, WorkItemTypeDto workItemTypeDto) {
        WorkItemType workItemType = workItemTypeRepository.findByUuid(eventSupport.getUuidFromString(uuid));
        workItemTypeSupport.mapWorkItemTypeDtoToWorkItemType(workItemType, workItemTypeDto);

        return workItemTypeSupport.mapWorkItemTypeToWorkItemTypeDto(workItemTypeRepository.save(workItemType));
    }

    public WorkItemTypeDto deleteByUuid(@NonNull final String uuid) {
        WorkItemType workItemType  = workItemTypeRepository.findByUuid(eventSupport.getUuidFromString(uuid));
        workItemType.setDeleted(true);
        workItemType.setStatus(StatusList.InActive.name());
        return workItemTypeSupport.mapWorkItemTypeToWorkItemTypeDto(workItemTypeRepository.save(workItemType));
    }
    /**
     * Get all WorkItemTypes
     *
     * @param searchTerm searchTerm
     * @param page page
     * @param size size
     * @return Page of WorkItemTypeDto
     */
    public Page<WorkItemTypeDto> getAllWorkItemTypes(String searchTerm, Integer page, Integer size) {
        Page<WorkItemType> pageableWorkItemTypes = findWorkItemTypesByPageCriteria(searchTerm, page, size);
        LinkedHashSet<WorkItemTypeDto> workItemTypeDTOs = pageableWorkItemTypes.getContent().stream()
                .map(modification -> workItemTypeSupport.mapWorkItemTypeToWorkItemTypeDto(modification))
                .collect(Collectors.toCollection(LinkedHashSet::new));
        return new PageImpl<>(workItemTypeDTOs.stream().toList(), pageableWorkItemTypes.getPageable(), pageableWorkItemTypes.getTotalElements());
    }

    /** Find WorkItemTypes By PageCriteria
     *
     * @param searchTerm searchTerm
     * @param page page
     * @param size size
     * @return Page of  WorkItemType
     */

    private Page<WorkItemType> findWorkItemTypesByPageCriteria(String searchTerm, Integer page, Integer size) {
        Pageable pageable = PageRequest.of(page,size);
        Page<WorkItemType> pageWorkItemType = workItemTypeRepository.findAll(new Specification<WorkItemType>() {
            @Override
            public Predicate toPredicate(Root<WorkItemType> root, CriteriaQuery<?> query, CriteriaBuilder criteriaBuilder) {
                List<Predicate> predicates = new ArrayList<>();

                // Search on workItemCode, workItemDescription
                if (StringUtils.isNotBlank(searchTerm)) {
                    predicates.add(criteriaBuilder.or(
                            criteriaBuilder.like(criteriaBuilder.upper(root.get("workItemCode")), "%" +
                                    searchTerm.toUpperCase() + "%"),
                            criteriaBuilder.like(criteriaBuilder.upper(root.get("workItemDescription")), "%" +
                                    searchTerm.toUpperCase() + "%"))
                    );
                }

                // Search on status Active
                predicates.add(criteriaBuilder.and(criteriaBuilder.equal(root.get("status"), StatusList.Active.name())));

                // Search on deleted
                predicates.add(criteriaBuilder.and(criteriaBuilder.isFalse(root.get("deleted"))));

                return criteriaBuilder.and(predicates.toArray(new Predicate[predicates.size()]));
            }
        }, pageable);
        pageWorkItemType.getTotalElements();        // get total elements
        pageWorkItemType.getTotalPages();           // get total pages
        pageWorkItemType.getContent();       // get List of WorkItemType
        return pageWorkItemType;
    }
}