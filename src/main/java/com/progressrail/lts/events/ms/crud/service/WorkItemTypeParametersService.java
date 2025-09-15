package com.progressrail.lts.events.ms.crud.service;

import com.progressrail.lts.events.common.dto.WorkItemTypeParametersDto;
import com.progressrail.lts.events.ms.crud.jpa.entity.EventType;
import com.progressrail.lts.events.ms.crud.jpa.entity.WorkItemType;
import com.progressrail.lts.events.ms.crud.jpa.entity.WorkItemTypeParameters;
import com.progressrail.lts.events.ms.crud.jpa.repository.EventTypeRepository;
import com.progressrail.lts.events.ms.crud.jpa.repository.WorkItemTypeParametersRepository;
import com.progressrail.lts.events.ms.crud.jpa.repository.WorkItemTypeRepository;
import com.progressrail.lts.events.ms.crud.service.exception.ResourceNotFoundException;
import com.progressrail.lts.events.ms.support.EventSupport;
import com.progressrail.lts.events.ms.support.StatusList;
import com.progressrail.lts.events.ms.support.WorkItemTypeParameterSupport;
import lombok.NonNull;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.ObjectUtils;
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
import java.util.*;
import java.util.stream.Collectors;

import static com.progressrail.lts.events.ms.support.EventServiceConstants.*;

@Service
public class WorkItemTypeParametersService {

    @Autowired
    private WorkItemTypeParametersRepository workItemTypeParametersRepository;

    @Autowired
    private EventTypeRepository eventTypeRepository;

    @Autowired
    private EventSupport eventSupport;

    @Autowired
    private WorkItemTypeParameterSupport workItemTypeParameterSupport;

    @Autowired
    private WorkItemTypeRepository workItemTypeRepository;

    public List<WorkItemTypeParametersDto> getAll() {

        List<WorkItemTypeParametersDto> workItemTypeParametersDtos = new ArrayList<>();
        workItemTypeParametersRepository.findAllByStatusAndDeleted(StatusList.Active.name(), false).forEach(x -> workItemTypeParametersDtos.add(workItemTypeParameterSupport.mapWorkItemTypeParametersToWorkItemTypeParametersDto(x)));

        return workItemTypeParametersDtos;
    }

    public WorkItemTypeParametersDto getByUuid(@NonNull final String uuid) {

        WorkItemTypeParametersDto workItemTypeParametersDto = workItemTypeParameterSupport.mapWorkItemTypeParametersToWorkItemTypeParametersDto(
                workItemTypeParametersRepository.findByUuid(eventSupport.getUuidFromString(uuid)));

        return workItemTypeParametersDto;
    }

    public WorkItemTypeParametersDto createWorkItemTypeParameters(final WorkItemTypeParametersDto workItemTypeParametersDto) {

        WorkItemTypeParametersDto createdWorkItemTypeParameter = workItemTypeParameterSupport.mapWorkItemTypeParametersToWorkItemTypeParametersDto(
                workItemTypeParametersRepository.save(workItemTypeParameterSupport.mapWorkItemTypeParametersDtoToWorkItemTypeParameters(
                        workItemTypeParametersDto)));

        return createdWorkItemTypeParameter;
    }

    public WorkItemTypeParametersDto updateByUuid(@NonNull final String uuid, WorkItemTypeParametersDto workItemTypeParametersDto) {

        WorkItemTypeParameters workItemTypeParameters = workItemTypeParametersRepository.findByUuid(eventSupport.getUuidFromString(uuid));
        workItemTypeParameterSupport.mapWorkItemTypeParametersDtoToWorkItemTypeParameters(workItemTypeParameters, workItemTypeParametersDto);
        WorkItemTypeParametersDto updatedWorkItemTypeParameter = workItemTypeParameterSupport.mapWorkItemTypeParametersToWorkItemTypeParametersDto(
                workItemTypeParametersRepository.save(workItemTypeParameters));

        return updatedWorkItemTypeParameter;
    }

    public WorkItemTypeParametersDto deleteByUuid(@NonNull final String uuid) {

        WorkItemTypeParameters workItemTypeParameters = workItemTypeParametersRepository.findByUuid(eventSupport.getUuidFromString(uuid));
        workItemTypeParameters.setDeleted(true);
        workItemTypeParameters.setStatus(StatusList.InActive.name());
        WorkItemTypeParametersDto deletedWorkItemTypeParameter = workItemTypeParameterSupport.mapWorkItemTypeParametersToWorkItemTypeParametersDto(
                workItemTypeParametersRepository.save(workItemTypeParameters));

        return deletedWorkItemTypeParameter;
    }

    public Set<String> getWorkItemTypeValuesByEventTypeUuid(UUID eventTypeUuid, String workItemTypeParameter) {

        EventType eventType = eventTypeRepository.findByUuid(eventTypeUuid);
        if (Objects.nonNull(eventType)) {
            Set<String> workItemTypeValues = workItemTypeParametersRepository
                    .findAllByWorkItemTypeEqualsAndWorkItemTypeParameterEqualsAndStatusEquals(eventType.getWorkItemType(), workItemTypeParameter, StatusList.Active.name())
                    .stream().map(WorkItemTypeParameters::getWorkItemTypeValue).collect(Collectors.toSet());

            return workItemTypeValues;
        }
        return Collections.emptySet();
    }

    public Set<String> getWorkItemTypeValuesByEventTypeAndWorkItemTypeParameters(UUID eventTypeUuid, String[] workItemTypeParameters) {

        EventType eventType = eventTypeRepository.findByUuid(eventTypeUuid);
        if (Objects.nonNull(eventType)) {
            Set<String> workItemTypeValues = workItemTypeParametersRepository
                    .findAllByWorkItemTypeEqualsAndWorkItemTypeParameterInAndStatusEquals(eventType.getWorkItemType(), workItemTypeParameters, StatusList.Active.name())
                    .stream().map(WorkItemTypeParameters::getWorkItemTypeValue).collect(Collectors.toSet());

            return workItemTypeValues;
        }
        return Collections.emptySet();
    }

    public Set<String> getWorkItemTypeValuesByWorkItemTypeAndWorkItemTypeParameters(UUID workItemTypeUuid, String[] workItemTypeParameters) {

        WorkItemType workItemType = workItemTypeRepository.findByUuid(workItemTypeUuid);
        if (Objects.nonNull(workItemType)) {
            Set<String> workItemTypeValues = workItemTypeParametersRepository
                    .findAllByWorkItemTypeEqualsAndWorkItemTypeParameterInAndStatusEquals(workItemType, workItemTypeParameters, StatusList.Active.name())
                    .stream().map(WorkItemTypeParameters::getWorkItemTypeValue).collect(Collectors.toSet());

            return workItemTypeValues;
        }
        return Collections.emptySet();
    }

    public Map<String, Set<String>> getWorkItemTypeValuesByEventTypeAndWorkItemTypeParametersV2(UUID[] eventTypeUuids, String[] workItemTypeParameters) {
        List<EventType> eventTypes = eventTypeRepository.findAllByUuidInAndStatusAndDeleted(eventTypeUuids, StatusList.Active.name(), false);
        if (CollectionUtils.isNotEmpty(eventTypes)) {
            Set<UUID> workItemTypeUuids = eventTypes.stream().map(eventType -> eventType.getWorkItemType().getUuid()).collect(Collectors.toSet());
            return workItemTypeParametersRepository
                    .findAllByWorkItemType_UuidInAndWorkItemTypeParameterInAndStatusEquals(workItemTypeUuids, workItemTypeParameters, StatusList.Active.name())
                    .stream()
                    .collect(Collectors.groupingBy(
                            WorkItemTypeParameters::getWorkItemTypeParameter,
                            Collectors.mapping(WorkItemTypeParameters::getWorkItemTypeValue, Collectors.toSet())));
        }

        return new HashMap<>();
    }

    /**
     * Get WorkItemTypeParameters For ColorCodes
     *
     * @return List of WorkItemTypeParametersDto
     */
    public List<WorkItemTypeParametersDto> getWorkItemTypeParametersForColorCodes() {
        List<WorkItemTypeParameters> workItemTypeParametersList = workItemTypeParametersRepository.findByWorkItemTypeParameterInAndStatusEquals(List.of(TEXT_COLOR, BACKGROUND_COLOR), StatusList.Active.name());
        if (CollectionUtils.isNotEmpty(workItemTypeParametersList)) {
            return workItemTypeParametersList.stream().map(eventTypeParameter -> workItemTypeParameterSupport.mapWorkItemTypeParametersToWorkItemTypeParametersDto(eventTypeParameter)).collect(Collectors.toList());
        }
        return Collections.emptyList();
    }

    /** Get All WorkItemTypeParameters
     *
     * @param searchTerm searchTerm
     * @param page page
     * @param size size
     * @return WorkItemTypeParametersDto
     */
    public Page<WorkItemTypeParametersDto> getAllWorkItemTypeParameters(String searchTerm, Integer page, Integer size, List<UUID> workItemTypeUuids) {
        Page<WorkItemTypeParameters> pageableWorkItemTypeParameters = findWorkItemTypeParametersByPageCriteria(searchTerm, page, size, workItemTypeUuids);
        LinkedHashSet<WorkItemTypeParametersDto> workItemTypeParametersDTOs = pageableWorkItemTypeParameters.getContent().stream()
                .map(modification -> workItemTypeParameterSupport.mapWorkItemTypeParametersToWorkItemTypeParametersDto(modification))
                .collect(Collectors.toCollection(LinkedHashSet::new));
        return new PageImpl<>(workItemTypeParametersDTOs.stream().toList(), pageableWorkItemTypeParameters.getPageable(), pageableWorkItemTypeParameters.getTotalElements());
    }

    public Set<String> getWorkItemTypeValuesByWorkItemTypeUuid(UUID workItemTypeUuid, String workItemTypeParameter) {

        Set<String> workItemTypeValues = workItemTypeParametersRepository
                .findAllByWorkItemType_UuidEqualsAndWorkItemTypeParameterEqualsAndStatusEquals(workItemTypeUuid, workItemTypeParameter, StatusList.Active.name())
                .stream().map(WorkItemTypeParameters::getWorkItemTypeValue).collect(Collectors.toSet());

        return workItemTypeValues;
    }

    public Map<String, Set<String>> getWorkItemTypeValuesByWorkItemTypeUuids(Set<UUID> workItemTypeUuids, String workItemTypeParameter) {


        return workItemTypeParametersRepository
                .findAllByWorkItemType_UuidInAndWorkItemTypeParameterEqualsAndStatusEquals(workItemTypeUuids, workItemTypeParameter, StatusList.Active.name())
                .stream().collect(Collectors.groupingBy(parameter -> parameter.getWorkItemType()
                        .getWorkItemCode(), Collectors.mapping(WorkItemTypeParameters::getWorkItemTypeValue, Collectors.toSet())));
    }


    /** Find WorkItemTypeParameters By PageCriteria
     *
     * @param searchTerm searchTerm
     * @param page page
     * @param size size
     * @return WorkItemTypeParameters
     */
    private Page<WorkItemTypeParameters> findWorkItemTypeParametersByPageCriteria(String searchTerm, Integer page, Integer size, List<UUID> workItemTypeUuids) {
        Pageable pageable = PageRequest.of(page,size);
        Page<WorkItemTypeParameters> pageWorkItemTypeParameters = workItemTypeParametersRepository.findAll(new Specification<WorkItemTypeParameters>() {
            @Override
            public Predicate toPredicate(Root<WorkItemTypeParameters> root, CriteriaQuery<?> query, CriteriaBuilder criteriaBuilder) {
                List<Predicate> predicates = new ArrayList<>();

                // Filter by operatorOrganizations
                if (CollectionUtils.isNotEmpty(workItemTypeUuids)) {
                    predicates.add(criteriaBuilder.and(root.join("workItemType").get("uuid").in(workItemTypeUuids)));
                }

                // Search on workItemTypeParameter, workItemTypeValue
                if (StringUtils.isNotBlank(searchTerm)) {
                    predicates.add(criteriaBuilder.or(
                            criteriaBuilder.like(criteriaBuilder.upper(root.get("workItemTypeParameter")), "%" +
                                    searchTerm.toUpperCase() + "%"),
                            criteriaBuilder.like(criteriaBuilder.upper(root.get("workItemTypeValue")), "%" +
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
        pageWorkItemTypeParameters.getTotalElements();        // get total elements
        pageWorkItemTypeParameters.getTotalPages();           // get total pages
        pageWorkItemTypeParameters.getContent();       // get List of WorkItemTypeParameters
        return pageWorkItemTypeParameters;
    }

    public List<WorkItemTypeParametersDto> getWorkItemTypeParametersByWorkItemTypeUid(String workItemTypeUuid) {
        WorkItemType workItemType = workItemTypeRepository.findByUuid(UUID.fromString(workItemTypeUuid));
        if (ObjectUtils.isNotEmpty(workItemType)) {
            List<WorkItemTypeParameters> workItemTypeParameters = workItemTypeParametersRepository.findAllByStatusAndDeletedAndWorkItemType_WorkItemTypeId(StatusList.Active.name(), Boolean.FALSE, workItemType.getWorkItemTypeId());
            if (CollectionUtils.isNotEmpty(workItemTypeParameters)) {
                return workItemTypeParameters.stream().map(workItemTypeParameterSupport::mapWorkItemTypeParametersToWorkItemTypeParametersDto).toList();
            }
            return Collections.emptyList();
        } else {
            throw new ResourceNotFoundException(WORK_ITEM_TYPE_NOT_FOUND);
        }
    }

    public Set<String> getWorkItemTypeValuesByWorkItemTypeUuids(List<UUID> workItemTypeUuids, String workItemTypeParameter) {

        Set<String> workItemTypeValues = workItemTypeParametersRepository
                .findAllByWorkItemType_UuidInAndWorkItemTypeParameterEqualsAndStatusEquals(workItemTypeUuids, workItemTypeParameter, StatusList.Active.name())
                .stream().map(WorkItemTypeParameters::getWorkItemTypeValue).collect(Collectors.toSet());

        return workItemTypeValues;
    }
}