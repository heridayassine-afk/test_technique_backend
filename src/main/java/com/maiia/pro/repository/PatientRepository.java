package com.maiia.pro.repository;

import com.maiia.pro.entity.Patient;
import org.springframework.data.repository.ListCrudRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PatientRepository extends ListCrudRepository<Patient, Integer> {
}
