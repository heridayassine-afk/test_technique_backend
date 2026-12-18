package com.maiia.pro.repository;

import com.maiia.pro.entity.Practitioner;
import org.springframework.data.repository.ListCrudRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PractitionerRepository extends ListCrudRepository<Practitioner, Integer> {
}
