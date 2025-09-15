package com.progressrail.lts.events.ms.crud.jpa.repository;

import com.progressrail.lts.events.ms.crud.jpa.entity.Modification;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.UUID;

public interface ModificationRepository extends CrudRepository<Modification, Long>, JpaSpecificationExecutor<Modification> {
    Modification findByUuid(UUID uuid);

    List<Modification> findByStatus(String status);

    @Query("FROM Modification m where m.modificationNumber = :searchTerm or m.modificationTitle = :searchTerm")
    List<Modification> findBySearchTerm(String searchTerm);

    List<Modification> findAllByUuidInAndStatus(List<UUID> referenceUuids, String status);

    List<Modification> findAllByStatusAndDeleted(String status, Boolean deleted);
}
