package com.maiia.pro.repository;

import com.maiia.pro.entity.TimeSlot;
import org.springframework.data.repository.ListCrudRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TimeSlotRepository extends ListCrudRepository<TimeSlot, Integer> {
    List<TimeSlot> findByPractitionerId(Integer practitionerId);
}
