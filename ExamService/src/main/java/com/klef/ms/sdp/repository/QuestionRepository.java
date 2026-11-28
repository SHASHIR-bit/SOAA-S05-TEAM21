package com.klef.ms.sdp.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.klef.ms.sdp.entity.Question;

@Repository
public interface QuestionRepository extends JpaRepository<Question, Long> 
{
    List<Question> findByExamId(Long examId);

    void deleteByExamId(Long examId);
}