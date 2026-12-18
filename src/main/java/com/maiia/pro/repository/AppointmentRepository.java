package com.maiia.pro.repository;

import com.maiia.pro.entity.Appointment;
import org.springframework.data.repository.ListCrudRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AppointmentRepository extends ListCrudRepository<Appointment, Integer> {
    List<Appointment> findByPractitionerId(Integer practitionerId);
}
