package com.japaneselearning.module_quiz.repository;

import com.japaneselearning.module_quiz.entity.QuizAttemptAnswer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface QuizAttemptAnswerRepository extends JpaRepository<QuizAttemptAnswer, Long> {

    List<QuizAttemptAnswer> findByAttemptId(Long attemptId);

    @Query("""
            SELECT aa FROM QuizAttemptAnswer aa
            JOIN FETCH aa.question q
            LEFT JOIN FETCH aa.answer a
            WHERE aa.attempt.id = :attemptId
            ORDER BY aa.id ASC
            """)
    List<QuizAttemptAnswer> findByAttemptIdWithDetails(@Param("attemptId") Long attemptId);

    boolean existsByQuestionId(Long questionId);
}
