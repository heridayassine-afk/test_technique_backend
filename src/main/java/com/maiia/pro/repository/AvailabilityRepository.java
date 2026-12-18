package com.maiia.pro.repository;

import com.maiia.pro.entity.Availability;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.ListCrudRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AvailabilityRepository extends ListCrudRepository<Availability, Integer> {
    List<Availability> findByPractitionerId(Integer practitionerId);

    /**
     * Deletes all availabilities of a practitioner in a single statement
     * (a derived deleteBy method would load then delete each row).
     */
    @Modifying
    @Query("delete from Availability a where a.practitionerId = :practitionerId")
    void deleteByPractitionerId(@Param("practitionerId") Integer practitionerId);
}
