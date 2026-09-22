package com.klef.ms.sdp.submission.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.klef.ms.sdp.submission.entity.Submission;
import java.util.List;


@Repository
public interface SubmissionRepository extends JpaRepository<Submission, Long>{

	List<Submission> findByStudentId(Long studentId);

    List<Submission> findByExamId(Long examId);

    Optional<Submission> findByStudentIdAndExamId(Long studentId, Long examId);
}
