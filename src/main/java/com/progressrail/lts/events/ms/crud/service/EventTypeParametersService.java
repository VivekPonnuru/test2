package com.progressrail.lts.events.ms.crud.service;

import com.progressrail.lts.events.common.dto.EventTypeParametersDto;
import com.progressrail.lts.events.ms.crud.jpa.entity.EventTypeParameters;
import com.progressrail.lts.events.ms.crud.jpa.repository.EventTypeParametersRepository;
import com.progressrail.lts.events.ms.support.EventSupport;
import com.progressrail.lts.events.ms.support.EventTypeParametersSupport;
import com.progressrail.lts.events.ms.support.StatusList;
import lombok.NonNull;
import org.apache.commons.collections4.CollectionUtils;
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
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.stream.Collectors;

import static com.progressrail.lts.events.ms.support.EventServiceConstants.BACKGROUND_COLOR;
import static com.progressrail.lts.events.ms.support.EventServiceConstants.TEXT_COLOR;

@Service
public class EventTypeParametersService {

    @Autowired
    private EventTypeParametersRepository eventTypeParametersRepository;

    @Autowired
    private EventSupport eventSupport;

    @Autowired
    private EventTypeParametersSupport eventTypeParametersSupport;

    public List<EventTypeParametersDto> getAll() {
        List<EventTypeParametersDto> eventTypeParametersDtos = new ArrayList<>();
        eventTypeParametersRepository.findAllByStatusAndDeleted(StatusList.Active.name(), false).forEach(x -> eventTypeParametersDtos.add(eventTypeParametersSupport
                .mapEventTypeParametersToEventTypeParametersDto(x)));

        return eventTypeParametersDtos;
    }

    public EventTypeParametersDto getByUuid(@NonNull final String uuid) {
        return eventTypeParametersSupport.mapEventTypeParametersToEventTypeParametersDto(eventTypeParametersRepository
                .findByUuid(eventSupport.getUuidFromString(uuid)));
    }

    public EventTypeParametersDto createEventTypeParameters(final EventTypeParametersDto eventTypeParametersDto) {
        return eventTypeParametersSupport.mapEventTypeParametersToEventTypeParametersDto(eventTypeParametersRepository.save(
                eventTypeParametersSupport.mapEventTypeParametersDtoToEventTypeParameters(eventTypeParametersDto)));
    }

    public EventTypeParametersDto updateByUuid(@NonNull final String uuid, EventTypeParametersDto eventTypeParametersDto) {
        EventTypeParameters eventTypeParameters = eventTypeParametersRepository.findByUuid(eventSupport.getUuidFromString(uuid));
        eventTypeParametersSupport.mapEventTypeParametersDtoToEventTypeParameters(eventTypeParameters, eventTypeParametersDto);

        return eventTypeParametersSupport.mapEventTypeParametersToEventTypeParametersDto(eventTypeParametersRepository.save(eventTypeParameters));
    }

    public EventTypeParametersDto deleteByUuid(@NonNull final String uuid) {
        EventTypeParameters eventTypeParameters  = eventTypeParametersRepository.findByUuid(eventSupport.getUuidFromString(uuid));
        eventTypeParameters.setDeleted(true);
        eventTypeParameters.setStatus(StatusList.InActive.name());
        return eventTypeParametersSupport.mapEventTypeParametersToEventTypeParametersDto(eventTypeParametersRepository.save(eventTypeParameters));
    }

    /**
     * Get EventTypeParameters For ColorCodes
     *
     * @return List of EventTypeParametersDto
     */
    public List<EventTypeParametersDto> getEventTypeParametersForColorCodes() {
        List<EventTypeParameters> eventTypeParametersList = eventTypeParametersRepository.findByEventTypeParameterIn(List.of(TEXT_COLOR, BACKGROUND_COLOR));
        if (CollectionUtils.isNotEmpty(eventTypeParametersList)) {
            return eventTypeParametersList.stream().map(eventTypeParameter -> eventTypeParametersSupport.mapEventTypeParametersToEventTypeParametersDto(eventTypeParameter)).collect(Collectors.toList());
        }
        return Collections.emptyList();
    }

    /**
     * Get all EventTypeParameters
     *
     * @param searchTerm searchTerm
     * @param page page
     * @param size size
     * @return Page of EventTypeParametersDto
     */
    public Page<EventTypeParametersDto> getAllEventTypeParameters(String searchTerm, Integer page, Integer size) {
        Page<EventTypeParameters> pageableEventTypeParameters = findEventTypeParametersByPageCriteria(searchTerm, page, size);
        LinkedHashSet<EventTypeParametersDto> eventTypeParametersDto = pageableEventTypeParameters.getContent().stream()
                .map(modification -> eventTypeParametersSupport.mapEventTypeParametersToEventTypeParametersDto(modification))
                .collect(Collectors.toCollection(LinkedHashSet::new));
        return new PageImpl<>(eventTypeParametersDto.stream().toList(), pageableEventTypeParameters.getPageable(), pageableEventTypeParameters.getTotalElements());
    }
    /**
     * Find EventTypeParameters By PageCriteria
     *
     * @param searchTerm searchTerm
     * @param page page
     * @param size size
     * @return Page of EventTypeParameters
     */

    private Page<EventTypeParameters> findEventTypeParametersByPageCriteria(String searchTerm, Integer page, Integer size) {
        Pageable pageable = PageRequest.of(page,size);
        Page<EventTypeParameters> pageEventTypeParameters = eventTypeParametersRepository.findAll(new Specification<EventTypeParameters>() {
            @Override
            public Predicate toPredicate(Root<EventTypeParameters> root, CriteriaQuery<?> query, CriteriaBuilder criteriaBuilder) {
                List<Predicate> predicates = new ArrayList<>();

                // Search on eventTypeParameter, eventTypeValue
                if (StringUtils.isNotBlank(searchTerm)) {
                    predicates.add(criteriaBuilder.or(
                            criteriaBuilder.like(criteriaBuilder.upper(root.get("eventTypeParameter")), "%" +
                                    searchTerm.toUpperCase() + "%"),
                            criteriaBuilder.like(criteriaBuilder.upper(root.get("eventTypeValue")), "%" +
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
        pageEventTypeParameters.getTotalElements();        // get total elements
        pageEventTypeParameters.getTotalPages();           // get total pages
        pageEventTypeParameters.getContent();       // get List of EventTypeParameters
        return pageEventTypeParameters;
    }

}