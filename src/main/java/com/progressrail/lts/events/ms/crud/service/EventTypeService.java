package com.progressrail.lts.events.ms.crud.service;

import com.progressrail.lts.events.common.dto.*;
import com.progressrail.lts.events.ms.crud.jpa.entity.EventType;
import com.progressrail.lts.events.ms.crud.jpa.entity.EventTypeParameters;
import com.progressrail.lts.events.ms.crud.jpa.entity.WorkItemType;
import com.progressrail.lts.events.ms.crud.jpa.entity.WorkItemTypeParameters;
import com.progressrail.lts.events.ms.crud.jpa.repository.*;
import com.progressrail.lts.events.ms.crud.service.exception.ValidationException;
import com.progressrail.lts.events.ms.support.*;
import lombok.NonNull;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.criteria.CriteriaBuilder;
import javax.persistence.criteria.CriteriaQuery;
import javax.persistence.criteria.Predicate;
import javax.persistence.criteria.Root;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import static com.progressrail.lts.events.ms.support.EventServiceConstants.*;
import static com.progressrail.lts.events.ms.support.EventTypeSupport.buildEventTypeMasterDto;
import static com.progressrail.lts.events.ms.support.EventTypeSupport.validateEventTypeFields;
import static com.progressrail.lts.events.ms.support.EventsSupport.isValidUUID;
import static com.progressrail.lts.events.ms.support.WorkItemTypeParameterSupport.validateWorkItemTypeParameterFields;
import static com.progressrail.lts.events.ms.support.WorkItemTypeSupport.mapWorkItemTypeDtoToWorkItemType;
import static com.progressrail.lts.events.ms.support.WorkItemTypeSupport.validateWorkItemTypeFields;

@Service
public class EventTypeService {

    @Autowired
    private EventTypeRepository eventTypeRepository;

    @Autowired
    private EventSupport eventSupport;

    @Autowired
    private EventTypeSupport eventTypeSupport;

    @Autowired
    private WorkItemTypeRepository workItemTypeRepository;

    @Autowired
    private WorkItemTypeParameterSupport workItemTypeParameterSupport;

    @Autowired
    private WorkItemTypeParametersRepository workItemTypeParametersRepository;

    @Autowired
    private WorkItemTypeSupport workItemTypeSupport;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private EventTypeParametersRepository eventTypeParametersRepository;

    @Autowired
    private ShoppingTypeRepository shoppingTypeRepository;

    @Autowired
    private EventTypeParametersSupport eventTypeParametersSupport;

    public List<EventTypeDto> getAll() {
        List<EventTypeDto> eventTypeDtos = new ArrayList<>();
        eventTypeRepository.findAllByStatusAndDeleted(StatusList.Active.name(), false).forEach(eventType -> {
            if(StringUtils.equals(eventType.getStatus(), StatusList.Active.name()) && !eventType.getDeleted()) {
                eventTypeDtos.add(eventTypeSupport.mapEventTypeToEventTypeDto(eventType));
            }
        });

        return eventTypeDtos;
    }

    public List<EventTypeDto> getAllEventTypesOnSearch(String searchTerm){
        List<EventType> eventTypeList;

        eventTypeList = eventTypeRepository.findAll((Specification<EventType>) (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Search on eventTypeCode
            if (StringUtils.isNotBlank(searchTerm)) {
                predicates.add(criteriaBuilder.or(
                                criteriaBuilder.like(criteriaBuilder.upper(root.get("eventTypeCode")), "%" +
                                        searchTerm.toUpperCase() + "%")
                        )
                );
            }
            // Search on status Active
            predicates.add(criteriaBuilder.and(criteriaBuilder.equal(root.get("status"), StatusList.Active.name())));

            // Search on deleted
            predicates.add(criteriaBuilder.and(criteriaBuilder.isFalse(root.get("deleted"))));
            return criteriaBuilder.and(predicates.toArray(new Predicate[predicates.size()]));
        }, Sort.by(Sort.Direction.ASC,"eventTypeCode"));
        if (CollectionUtils.isNotEmpty(eventTypeList)) {
            return eventTypeList.stream().map(eventType -> eventTypeSupport.mapEventTypeToEventTypeDto(eventType)).collect(Collectors.toList());
        }
        return Collections.emptyList();
    }

    public EventTypeDto getByUuid(@NonNull final String uuid) {
        return eventTypeSupport.mapEventTypeToEventTypeDto(eventTypeRepository.findByUuid(eventSupport.getUuidFromString(uuid)));
    }

    public EventTypeDto createEventType(final EventTypeDto eventTypeDto) {
        return eventTypeSupport.mapEventTypeToEventTypeDto(eventTypeRepository.save(eventTypeSupport.mapEventTypeDtoToEventType(eventTypeDto)));
    }

    public EventTypeDto updateByUuid(@NonNull final String uuid, EventTypeDto eventTypeDto) {
        EventType eventType = eventTypeRepository.findByUuid(eventSupport.getUuidFromString(uuid));
        eventTypeSupport.mapEventTypeDtoToEventType(eventType, eventTypeDto);

        return eventTypeSupport.mapEventTypeToEventTypeDto(eventTypeRepository.save(eventType));
    }

    public EventTypeDto deleteByUuid(@NonNull final String uuid) {
        EventType eventType  = eventTypeRepository.findByUuid(eventSupport.getUuidFromString(uuid));
        eventType.setDeleted(true);
        eventType.setStatus(StatusList.InActive.name());
        return eventTypeSupport.mapEventTypeToEventTypeDto(eventTypeRepository.save(eventType));
    }

    /**
     * Get EventType By Selectable And Status OrderBy Severity Asc
     *
     * @return List of EventTypeDto
     */
    public List<EventTypeDto> getEventTypeBySelectableAndStatus() {
        List<EventType> eventTypeList = eventTypeRepository.findBySelectableAndStatusOrderBySeverityAsc(true,
                StatusList.Active.name());
        if (CollectionUtils.isNotEmpty(eventTypeList)) {
            return eventTypeList.stream().map(eventType -> eventTypeSupport.mapEventTypeToEventTypeDto(eventType)).collect(Collectors.toList());
        }
        return Collections.emptyList();
    }

    /** Get All EventTypes
     *
     * @param searchTerm searchTerm
     * @param page page
     * @param size size
     * @return EventTypeDto
     */
    public Page<EventTypeDto> getAllEventTypes(String searchTerm, Integer page, Integer size, List<UUID> workItemTypeUuids) {
        Page<EventType> pageableEventTypes = findEventTypeByPageCriteria(searchTerm, page, size, workItemTypeUuids);
        LinkedHashSet<EventTypeDto> eventTypeDto = pageableEventTypes.getContent().stream()
                .map(modification -> eventTypeSupport.mapEventTypeToEventTypeDto(modification))
                .collect(Collectors.toCollection(LinkedHashSet::new));
        return new PageImpl<>(eventTypeDto.stream().toList(), pageableEventTypes.getPageable(), pageableEventTypes.getTotalElements());
    }

    /**
     * Find EventType By PageCriteria
     *
     * @param searchTerm searchTerm
     * @param page page
     * @param size size
     * @return Page of EventType
     */
    private Page<EventType> findEventTypeByPageCriteria(String searchTerm, Integer page, Integer size, List<UUID> workItemTypeUuids) {
        Pageable pageable = PageRequest.of(page,size);
        Page<EventType> pageEventTypes = eventTypeRepository.findAll(new Specification<EventType>() {
            @Override
            public Predicate toPredicate(Root<EventType> root, CriteriaQuery<?> query, CriteriaBuilder criteriaBuilder) {
                List<Predicate> predicates = new ArrayList<>();

                // Filter by workItemType
                if (CollectionUtils.isNotEmpty(workItemTypeUuids)) {
                    predicates.add(criteriaBuilder.and(root.join("workItemType").get("uuid").in(workItemTypeUuids)));
                }

                // Search on eventTypeCode, eventTypeDescription
                if (StringUtils.isNotBlank(searchTerm)) {
                    predicates.add(criteriaBuilder.or(
                            criteriaBuilder.like(criteriaBuilder.upper(root.get("eventTypeCode")), "%" +
                                    searchTerm.toUpperCase() + "%"),
                            criteriaBuilder.like(criteriaBuilder.upper(root.get("eventTypeDescription")), "%" +
                                    searchTerm.toUpperCase() + "%"),
                            criteriaBuilder.like(criteriaBuilder.upper(root.join("workItemType").get("createDuringShopping")), "%" +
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
        pageEventTypes.getTotalElements();        // get total elements
        pageEventTypes.getTotalPages();           // get total pages
        pageEventTypes.getContent();       // get List of EventTypes
        return pageEventTypes;
    }

    @Transactional
    public EventTypeMasterDto createEventTypeMaster(final EventTypeMasterDto eventTypeMasterDto) {
        if (ObjectUtils.isNotEmpty(eventTypeMasterDto.getEventType())) {

            // Validate eventType
            validateEventTypeFields(eventTypeMasterDto.getEventType());

            // Create WorkItemType
            final WorkItemTypeDto workItemTypeDto = createWorkItemType(eventTypeMasterDto);

            // Create EventType
            eventTypeMasterDto.getEventType().setWorkItemType(workItemTypeDto);
            EventType eventType = eventTypeRepository.save(eventTypeSupport.mapEventTypeDtoToEventType(eventTypeMasterDto.getEventType()));
            eventTypeMasterDto.getEventType().setUuid(String.valueOf(eventType.getUuid()));
            eventTypeMasterDto.getEventType().setCreatedDate(eventType.getCreatedDate());
            eventTypeMasterDto.getEventType().setLastUpdatedDate(eventType.getLastUpdatedDate());

            // Create eventType parameters
            if (CollectionUtils.isNotEmpty(eventTypeMasterDto.getEventTypeParameters())) {
                List<EventTypeParameters> savedEventTypeParameters = (List<EventTypeParameters>) eventTypeParametersRepository.saveAll(
                        StreamSupport.stream(eventTypeMasterDto.getEventTypeParameters().spliterator(), false)
                                .map(parametersDto -> {
                                    parametersDto.setEventType(eventTypeSupport.mapEventTypeToEventTypeDto(eventType));
                                    return eventTypeParametersSupport.mapEventTypeParametersDtoToEventTypeParameters(parametersDto);
                                }).collect(Collectors.toList()));

                //map saved entities to DTOs
                List<EventTypeParametersDto> savedEventTypeParametersDto = savedEventTypeParameters.stream()
                        .map(eventTypeParametersSupport::mapEventTypeParametersToEventTypeParametersDto)
                        .collect(Collectors.toList());

                eventTypeMasterDto.setEventTypeParameters(savedEventTypeParametersDto);
            }

            // Create WorkItemTypeParameters
            if (CollectionUtils.isNotEmpty(eventTypeMasterDto.getWorkItemTypeParameters())) {

                List<WorkItemTypeParameters> savedWorkItemTypeParameters = (List<WorkItemTypeParameters>) workItemTypeParametersRepository.saveAll(
                        StreamSupport.stream(eventTypeMasterDto.getWorkItemTypeParameters().spliterator(), false)
                                .map(parametersDto -> {
                                    // Validate WorkItemTypeParameters
                                    validateWorkItemTypeParameterFields(parametersDto);
                                    parametersDto.setWorkItemType(workItemTypeDto);

                                    // Set workItemTypeValue based on hasWorkItemTypeValue flag
                                    if (Boolean.TRUE.equals(parametersDto.getHasWorkItemTypeValue())) {
                                        parametersDto.setWorkItemTypeValue(parametersDto.getWorkItemTypeValue());
                                    } else {
                                        parametersDto.setWorkItemTypeValue(eventTypeMasterDto.getEventType().getUuid());
                                    }

                                    return workItemTypeParameterSupport.mapWorkItemTypeParametersDtoToWorkItemTypeParameters(parametersDto);
                                }).collect(Collectors.toList())
                );

                //map saved entities to DTOs
                List<WorkItemTypeParametersDto> savedWorkItemTypeParametersDto = savedWorkItemTypeParameters.stream()
                        .map(workItemTypeParameterSupport::mapWorkItemTypeParametersToWorkItemTypeParametersDto)
                        .toList();

                eventTypeMasterDto.setWorkItemTypeParameters(savedWorkItemTypeParametersDto);
            }
            return buildEventTypeMasterDto(eventTypeMasterDto);
        } else {
            throw new ValidationException(ERROR_EVENT_TYPE_NULL);
        }
    }

    @Transactional
    public EventTypeMasterDto updateEventTypeMaster(final String uuid, final EventTypeMasterDto eventTypeMasterDto) {
        if (ObjectUtils.isNotEmpty(eventTypeMasterDto.getEventType())) {
            if (!StringUtils.equals(uuid, eventTypeMasterDto.getEventType().getUuid())) {
                throw new ValidationException(PAYLOAD_ID_URL_ID_MISMATCH);
            }

            // validate EventType
            validateEventTypeFields(eventTypeMasterDto.getEventType());

            final WorkItemTypeDto workItemTypeDto = createWorkItemType(eventTypeMasterDto);

            // update EventType
            eventTypeMasterDto.getEventType().setWorkItemType(workItemTypeDto);
            EventType eventTypeById = eventTypeRepository.findByUuid(UUID.fromString(uuid));
            eventTypeSupport.mapEventTypeDtoToEventType(eventTypeById, eventTypeMasterDto.getEventType());
            EventType eventType = eventTypeRepository.save(eventTypeById);

            eventTypeMasterDto.getEventType().setCreatedDate(eventType.getCreatedDate());
            eventTypeMasterDto.getEventType().setLastUpdatedDate(eventType.getLastUpdatedDate());

            if (CollectionUtils.isNotEmpty(eventTypeMasterDto.getEventTypeParameters())) {
                // Update EventTypeParameters
                updateEventTypeParameters(eventTypeMasterDto, eventTypeSupport.mapEventTypeToEventTypeDto(eventType));
            }
            if (CollectionUtils.isNotEmpty(eventTypeMasterDto.getDeletedEventTypeParameters())) {
                deleteEventTypeParameters(eventTypeMasterDto.getDeletedEventTypeParameters());
            }

            if (CollectionUtils.isNotEmpty(eventTypeMasterDto.getWorkItemTypeParameters())) {
                // Update WorkItemTypeParameters
                updateWorkItemTypeParameters(eventTypeMasterDto, workItemTypeDto);
            }

            if (CollectionUtils.isNotEmpty(eventTypeMasterDto.getDeletedWorkItemTypeParameters())) {
                deleteWorkItemTypeParameters(eventTypeMasterDto.getDeletedWorkItemTypeParameters());
            }

            return buildEventTypeMasterDto(eventTypeMasterDto);
        } else {
            throw new ValidationException(ERROR_EVENT_TYPE_NULL);
        }
    }

    public EventTypeMasterDto getEventTypeMasterByUuid(String uuid) {
        EventType eventType = eventTypeRepository.findByUuid(UUID.fromString(uuid));
        if (ObjectUtils.isEmpty(eventType)) {
            throw new ValidationException(String.format(ERROR_EVENT_TYPE_NOT_FOUND, uuid));
        }
        List<WorkItemTypeParameters> byWorkItemTypeParameterIn = workItemTypeParametersRepository.findAllByStatusAndDeletedAndWorkItemType_WorkItemTypeId(StatusList.Active.name(), Boolean.FALSE, eventType.getWorkItemType().getWorkItemTypeId());
        List<WorkItemTypeParametersDto> workItemTypeParametersDtos = byWorkItemTypeParameterIn.stream().
                map(param -> {
                    WorkItemTypeParametersDto dto = workItemTypeParameterSupport.mapWorkItemTypeParametersToWorkItemTypeParametersDto(param);
                    // Check if workItemTypeValue is a valid UUID
                    dto.setHasWorkItemTypeValue(!isValidUUID(param.getWorkItemTypeValue()));
                    return dto;
                }).toList();
        List<EventTypeParametersDto> eventTypeParametersDtos = eventTypeParametersRepository.findAllByStatusAndDeletedAndEventType_EventTypeId(StatusList.Active.name(), Boolean.FALSE, eventType.getEventTypeId())
                .stream().map(eventTypeParametersSupport::mapEventTypeParametersToEventTypeParametersDto).toList();
        return new EventTypeMasterDto(eventTypeSupport.mapEventTypeToEventTypeDto(eventType), workItemTypeParametersDtos, null, eventTypeParametersDtos, null);
    }

    private void updateEventTypeParameters(EventTypeMasterDto eventTypeMasterDto, EventTypeDto eventTypeDto) {
        List<EventTypeParameters> newEventTypeParameters = StreamSupport.stream(
                        eventTypeMasterDto.getEventTypeParameters().spliterator(), false)
                .filter(parametersDto -> ObjectUtils.isEmpty(parametersDto.getUuid()))
                .map(parametersDto -> {
                    parametersDto.setEventType(eventTypeDto);
                    return eventTypeParametersSupport.mapEventTypeParametersDtoToEventTypeParameters(parametersDto);
                }).toList();

        List<EventTypeParameters> savedEventTypeParameters = StreamSupport.stream(
                        eventTypeParametersRepository.saveAll(newEventTypeParameters).spliterator(), false)
                .toList();

        List<EventTypeParametersDto> updatedEventTypeParameters = new ArrayList<>(eventTypeMasterDto.getEventTypeParameters().stream()
                .filter(parametersDto -> ObjectUtils.isNotEmpty(parametersDto.getUuid()))
                .map(parametersDto -> {
                    EventTypeParameters eventTypeParameters = eventTypeParametersRepository.findByUuid(UUID.fromString(parametersDto.getUuid()));
                    eventTypeParametersSupport.mapEventTypeParametersDtoToEventTypeParameters(eventTypeParameters, parametersDto);
                    return eventTypeParametersSupport.mapEventTypeParametersToEventTypeParametersDto(
                            eventTypeParametersRepository.save(eventTypeParameters));
                }).toList());

        updatedEventTypeParameters.addAll(
                savedEventTypeParameters.stream()
                        .map(eventTypeParametersSupport::mapEventTypeParametersToEventTypeParametersDto)
                        .toList());

        eventTypeMasterDto.setEventTypeParameters(updatedEventTypeParameters);
    }

    private void updateWorkItemTypeParameters(final EventTypeMasterDto eventTypeMasterDto, final WorkItemTypeDto workItemTypeDto) {
        List<WorkItemTypeParameters> newWorkItemTypeParameters = StreamSupport.stream(
                        eventTypeMasterDto.getWorkItemTypeParameters().spliterator(), false)
                .filter(parametersDto -> ObjectUtils.isEmpty(parametersDto.getUuid()))
                .map(parametersDto -> {
                    validateWorkItemTypeParameterFields(parametersDto);
                    parametersDto.setWorkItemType(workItemTypeDto);
                    // Set workItemTypeValue based on hasWorkItemTypeValue flag
                    if (Boolean.TRUE.equals(parametersDto.getHasWorkItemTypeValue())) {
                        parametersDto.setWorkItemTypeValue(parametersDto.getWorkItemTypeValue());
                    } else {
                        parametersDto.setWorkItemTypeValue(eventTypeMasterDto.getEventType().getUuid());
                    }
                    return workItemTypeParameterSupport.mapWorkItemTypeParametersDtoToWorkItemTypeParameters(parametersDto);
                }).toList();

        List<WorkItemTypeParameters> savedWorkItemTypeParameters = StreamSupport.stream(
                        workItemTypeParametersRepository.saveAll(newWorkItemTypeParameters).spliterator(), false)
                .toList();

        List<WorkItemTypeParametersDto> updatedWorkItemTypeParameters = new ArrayList<>(eventTypeMasterDto.getWorkItemTypeParameters().stream()
                .filter(parametersDto -> ObjectUtils.isNotEmpty(parametersDto.getUuid()))
                .map(parametersDto -> {
                    WorkItemTypeParameters workItemTypeParameters = workItemTypeParametersRepository.findByUuid(UUID.fromString(parametersDto.getUuid()));
                    workItemTypeParameterSupport.mapWorkItemTypeParametersDtoToWorkItemTypeParameters(workItemTypeParameters, parametersDto);
                    // Retain existing workItemTypeValue if hasWorkItemTypeValue is false
                    if (Boolean.TRUE.equals(parametersDto.getHasWorkItemTypeValue())) {
                        workItemTypeParameters.setWorkItemTypeValue(parametersDto.getWorkItemTypeValue());
                    } else {
                        workItemTypeParameters.setWorkItemTypeValue(eventTypeMasterDto.getEventType().getUuid());
                    }
                    return workItemTypeParameterSupport.mapWorkItemTypeParametersToWorkItemTypeParametersDto(
                            workItemTypeParametersRepository.save(workItemTypeParameters));
                }).toList()
        );

        updatedWorkItemTypeParameters.addAll(
                savedWorkItemTypeParameters.stream()
                        .map(workItemTypeParameterSupport::mapWorkItemTypeParametersToWorkItemTypeParametersDto)
                        .toList());

        eventTypeMasterDto.setWorkItemTypeParameters(updatedWorkItemTypeParameters);
    }

    private void deleteEventTypeParameters(List<UUID> deletedParameters) {
        deletedParameters.forEach(id -> {
            EventTypeParameters parameters = eventTypeParametersRepository.findByUuid(id);
            parameters.setDeleted(true);
            parameters.setStatus(StatusList.InActive.name());
            eventTypeParametersRepository.save(parameters);
        });
    }

    private void deleteWorkItemTypeParameters(List<UUID> deletedParameters) {
        deletedParameters.forEach(id -> {
            WorkItemTypeParameters parameters = workItemTypeParametersRepository.findByUuid(id);
            parameters.setDeleted(true);
            parameters.setStatus(StatusList.InActive.name());
            workItemTypeParametersRepository.save(parameters);
        });
    }

    private WorkItemTypeDto createWorkItemType(final EventTypeMasterDto eventTypeMasterDto) {
        if (ObjectUtils.isNotEmpty(eventTypeMasterDto.getEventType().getWorkItemType())) {
            if (ObjectUtils.isEmpty(eventTypeMasterDto.getEventType().getWorkItemType().getUuid())) {

                // Validate workItem type
                validateWorkItemTypeFields(eventTypeMasterDto.getEventType().getWorkItemType());
                WorkItemType workItemType = workItemTypeRepository.save(mapWorkItemTypeDtoToWorkItemType(eventTypeMasterDto.getEventType().getWorkItemType()));
                eventTypeMasterDto.getEventType().getWorkItemType().setUuid(String.valueOf(workItemType.getUuid()));
                eventTypeMasterDto.getEventType().getWorkItemType().setCreatedDate(workItemType.getCreatedDate());
                eventTypeMasterDto.getEventType().getWorkItemType().setLastUpdatedDate(workItemType.getLastUpdatedDate());
                return eventTypeMasterDto.getEventType().getWorkItemType();
            } else {
                WorkItemType workItemType = workItemTypeRepository.findByUuid(UUID.fromString(eventTypeMasterDto.getEventType().getWorkItemType().getUuid()));
                workItemTypeSupport.mapWorkItemTypeDtoToWorkItemType(workItemType, eventTypeMasterDto.getEventType().getWorkItemType());
                return workItemTypeSupport.mapWorkItemTypeToWorkItemTypeDto(workItemTypeRepository.save(workItemType));
            }
        } else {
            throw new ValidationException(ERROR_WORK_ITEM_TYPE_NULL);
        }
    }

    @Transactional
    public void deleteEventTypeMasterByUuid(String uuid) {
        EventType eventType = eventTypeRepository.findByUuid(UUID.fromString(uuid));
        List<EventTypeParameters> eventTypeParameters = eventTypeParametersRepository.findAllByStatusAndDeletedAndEventType_EventTypeId(StatusList.Active.name(), Boolean.FALSE, eventType.getEventTypeId());

        // Check if the event type is linked to any active events, parameters, or shopping types
        boolean isLinked = Stream.of(
                eventRepository.findAllByStatusAndDeletedAndEventType_EventTypeId(StatusList.Active.name(), Boolean.FALSE, eventType.getEventTypeId()),
                shoppingTypeRepository.findAllByStatusAndDeletedAndEventType_EventTypeId(StatusList.Active.name(), Boolean.FALSE, eventType.getEventTypeId())
        ).anyMatch(list -> !list.isEmpty());

        if (isLinked) {
            throw new ValidationException(EVENT_TYPE_DELETE_ERROR);
        }

        // Delete EventTypeParameter linked to the given eventType
        deleteEventTypeParameters(eventTypeParameters.stream().map(EventTypeParameters::getUuid).toList());

        // Delete WorkItemTypeParameters linked to the given eventType
        workItemTypeParametersRepository.findAllByStatusAndDeletedAndWorkItemType_WorkItemTypeId(
                        StatusList.Active.name(), Boolean.FALSE, eventType.getWorkItemType().getWorkItemTypeId())
                .forEach(param -> {
                    param.setStatus(StatusList.InActive.name());
                    param.setDeleted(true);
                    workItemTypeParametersRepository.save(param);
                });

        // Soft delete the EventType
        eventType.setDeleted(true);
        eventType.setStatus(StatusList.InActive.name());
        eventTypeRepository.save(eventType);
    }

}