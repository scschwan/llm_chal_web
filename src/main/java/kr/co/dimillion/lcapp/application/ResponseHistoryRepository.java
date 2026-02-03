package kr.co.dimillion.lcapp.application;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface ResponseHistoryRepository extends JpaRepository<ResponseHistory, Integer> {
    Page<ResponseHistory> findByOrderByIdDesc(Pageable pageable);

    long countByProductCode(String productCode);
    long countByProductCodeAndAnomalyScoreGreaterThanEqual(String productCode, Double threshold);

    @Query("SELECT AVG(r.anomalyScore) FROM ResponseHistory r WHERE r.productCode = :productCode")
    Double avgAnomalyScoreByProductCode(@Param("productCode") String productCode);

    @Query("SELECT AVG(r.similarityScore) FROM ResponseHistory r WHERE r.productCode = :productCode")
    Double avgSimilarityScoreByProductCode(@Param("productCode") String productCode);

    @Query("SELECT AVG(r.processingTime) FROM ResponseHistory r WHERE r.productCode = :productCode")
    Double avgProcessingTimeByProductCode(@Param("productCode") String productCode);

    long countByProductCodeAndDefectCode(String productCode, String defectCode);
    long countByProductCodeAndDefectCodeAndAnomalyScoreGreaterThanEqual(String productCode, String defectCode, Double threshold);

    @Query("SELECT AVG(r.anomalyScore) FROM ResponseHistory r WHERE r.productCode = :productCode AND r.defectCode = :defectCode")
    Double avgAnomalyScoreByProductCodeAndDefectCode(@Param("productCode") String productCode, @Param("defectCode") String defectCode);

    @Query("SELECT AVG(r.similarityScore) FROM ResponseHistory r WHERE r.productCode = :productCode AND r.defectCode = :defectCode")
    Double avgSimilarityScoreByProductCodeAndDefectCode(@Param("productCode") String productCode, @Param("defectCode") String defectCode);

    Page<ResponseHistory> findByProductCodeOrderByExecutedAtDesc(String productCode, Pageable pageable);

    long countByProductCodeAndExecutedAtGreaterThanEqual(String productCode, LocalDateTime from);
    long countByProductCodeAndExecutedAtGreaterThanEqualAndAnomalyScoreGreaterThanEqual(String productCode, LocalDateTime from, Double threshold);

    @Query("SELECT AVG(r.feedbackRating) FROM ResponseHistory r WHERE r.productCode = :productCode AND r.feedbackRating IS NOT NULL")
    Double avgFeedbackRatingByProductCode(@Param("productCode") String productCode);
}
