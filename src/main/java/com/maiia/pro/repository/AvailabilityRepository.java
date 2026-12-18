package com.maiia.pro.repository;

import com.maiia.pro.entity.Availability;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.ListCrudRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface AvailabilityRepository extends ListCrudRepository<Availability, Integer> {
    List<Availability> findByPractitionerId(Integer practitionerId);

    Optional<Availability> findByPractitionerIdAndStartDateAndEndDate(Integer practitionerId,
                                                                      LocalDateTime startDate,
                                                                      LocalDateTime endDate);

    /**
     * Deletes one availability and says whether it was still there.
     *
     * @return the number of deleted rows: 1, or 0 if another transaction deleted it first
     */
    @Modifying
    @Query("delete from Availability a where a.id = :id")
    int deleteOne(@Param("id") Integer id);

    /**
     * Deletes all availabilities of a practitioner in a single statement
     * (a derived deleteBy method would load then delete each row).
     */
    @Modifying
    @Query("delete from Availability a where a.practitionerId = :practitionerId")
    void deleteByPractitionerId(@Param("practitionerId") Integer practitionerId);
}
