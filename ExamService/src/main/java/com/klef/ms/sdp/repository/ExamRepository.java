package com.klef.ms.sdp.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.klef.ms.sdp.entity.Exam;

@Repository
public interface ExamRepository extends JpaRepository<Exam, Long> 
{

}