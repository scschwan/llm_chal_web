package kr.co.dimillion.lcapp.interfaces.web;

import kr.co.dimillion.lcapp.application.*;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class ProjectAnalysisController {

    private static final double ANOMALY_THRESHOLD = 0.5;

    private final ProductRepository productRepository;
    private final ImageRepository imageRepository;
    private final DefectTypeRepository defectTypeRepository;
    private final SearchHistoryRepository searchHistoryRepository;
    private final ResponseHistoryRepository responseHistoryRepository;

    @GetMapping("/project-analysis")
    public String projectAnalysis(Model model,
                                  @RequestParam(required = false) Integer productId,
                                  @RequestParam(defaultValue = "0") int pageNumber,
                                  @RequestParam(defaultValue = "10") int pageSize) {

        List<Product> products = productRepository.findAll();
        model.addAttribute("products", products);
        model.addAttribute("selectedProductId", productId);

        if (productId != null) {
            Product product = productRepository.findById(productId).orElseThrow();
            model.addAttribute("selectedProduct", product);

            LocalDateTime startOfWeek = getStartOfWeek();

            // Overview stats
            long normalImageCount = imageRepository.countByProductAndTypeAndUsed(product, "normal", true);
            long defectImageCount = imageRepository.countByProductAndTypeAndUsed(product, "defect", true);
            long totalSearchCount = searchHistoryRepository.countByProductCode(product.getName());
            long weeklySearchCount = searchHistoryRepository.countByProductCodeAndSearchedAtGreaterThanEqual(product.getName(), startOfWeek);

            model.addAttribute("normalImageCount", normalImageCount);
            model.addAttribute("defectImageCount", defectImageCount);
            model.addAttribute("totalSearchCount", totalSearchCount);
            model.addAttribute("weeklySearchCount", weeklySearchCount);

            // Response analysis
            long totalResponses = responseHistoryRepository.countByProductCode(product.getName());
            long detectedCount = responseHistoryRepository.countByProductCodeAndAnomalyScoreGreaterThanEqual(product.getName(), ANOMALY_THRESHOLD);
            double detectionRate = totalResponses > 0 ? (double) detectedCount / totalResponses * 100.0 : 0.0;

            Double avgAnomaly = responseHistoryRepository.avgAnomalyScoreByProductCode(product.getName());
            Double avgSimilarity = responseHistoryRepository.avgSimilarityScoreByProductCode(product.getName());
            Double avgProcessingTime = responseHistoryRepository.avgProcessingTimeByProductCode(product.getName());
            Double avgFeedbackRating = responseHistoryRepository.avgFeedbackRatingByProductCode(product.getName());

            model.addAttribute("totalResponses", totalResponses);
            model.addAttribute("detectedCount", detectedCount);
            model.addAttribute("detectionRate", String.format("%.1f", detectionRate));
            model.addAttribute("avgAnomaly", avgAnomaly != null ? String.format("%.4f", avgAnomaly) : "-");
            model.addAttribute("avgSimilarity", avgSimilarity != null ? String.format("%.4f", avgSimilarity) : "-");
            model.addAttribute("avgProcessingTime", avgProcessingTime != null ? String.format("%.2f", avgProcessingTime) : "-");
            model.addAttribute("avgFeedbackRating", avgFeedbackRating != null ? String.format("%.1f", avgFeedbackRating) : "-");

            // Weekly response analysis
            long weeklyResponses = responseHistoryRepository.countByProductCodeAndExecutedAtGreaterThanEqual(product.getName(), startOfWeek);
            long weeklyDetected = responseHistoryRepository.countByProductCodeAndExecutedAtGreaterThanEqualAndAnomalyScoreGreaterThanEqual(product.getName(), startOfWeek, ANOMALY_THRESHOLD);
            double weeklyDetectionRate = weeklyResponses > 0 ? (double) weeklyDetected / weeklyResponses * 100.0 : 0.0;

            model.addAttribute("weeklyResponses", weeklyResponses);
            model.addAttribute("weeklyDetected", weeklyDetected);
            model.addAttribute("weeklyDetectionRate", String.format("%.1f", weeklyDetectionRate));

            // Per-defect-type breakdown
            List<DefectType> defectTypes = defectTypeRepository.findByProductAndUsed(product, true);
            List<DefectTypeAnalysis> defectAnalysisList = defectTypes.stream().map(dt -> {
                DefectTypeAnalysis analysis = new DefectTypeAnalysis();
                analysis.setDefectTypeName(dt.getNameKo());
                analysis.setDefectTypeCode(dt.getCode());

                long dtImageCount = imageRepository.countByProductAndTypeAndUsed(product, "defect", true);
                analysis.setImageCount(dtImageCount);

                long dtResponses = responseHistoryRepository.countByProductCodeAndDefectCode(product.getName(), dt.getNameKo());
                long dtDetected = responseHistoryRepository.countByProductCodeAndDefectCodeAndAnomalyScoreGreaterThanEqual(product.getName(), dt.getNameKo(), ANOMALY_THRESHOLD);
                analysis.setTotalResponses(dtResponses);
                analysis.setDetectedCount(dtDetected);
                analysis.setDetectionRate(dtResponses > 0 ? String.format("%.1f", (double) dtDetected / dtResponses * 100.0) : "-");

                Double dtAvgAnomaly = responseHistoryRepository.avgAnomalyScoreByProductCodeAndDefectCode(product.getName(), dt.getNameKo());
                Double dtAvgSimilarity = responseHistoryRepository.avgSimilarityScoreByProductCodeAndDefectCode(product.getName(), dt.getNameKo());
                analysis.setAvgAnomaly(dtAvgAnomaly != null ? String.format("%.4f", dtAvgAnomaly) : "-");
                analysis.setAvgSimilarity(dtAvgSimilarity != null ? String.format("%.4f", dtAvgSimilarity) : "-");

                return analysis;
            }).toList();
            model.addAttribute("defectAnalysisList", defectAnalysisList);

            // Recent response history for this product
            Page<ResponseHistory> responsePage = responseHistoryRepository.findByProductCodeOrderByExecutedAtDesc(
                    product.getName(), PageRequest.of(pageNumber, pageSize));
            model.addAttribute("responsePage", responsePage);
            List<ResponseDto> responses = responsePage.getContent().stream().map(ResponseDto::new).toList();
            model.addAttribute("responses", responses);
        }

        return "project-analysis";
    }

    private static LocalDateTime getStartOfWeek() {
        LocalDate today = LocalDate.now();
        LocalDate lastSunday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY));
        return lastSunday.atStartOfDay();
    }

    @Data
    public static class DefectTypeAnalysis {
        private String defectTypeName;
        private String defectTypeCode;
        private long imageCount;
        private long totalResponses;
        private long detectedCount;
        private String detectionRate;
        private String avgAnomaly;
        private String avgSimilarity;
    }

    @Data
    public static class ResponseDto {
        private LocalDateTime executedAt;
        private String defectName;
        private Double similarityScore;
        private Double anomalyScore;
        private String modelType;
        private Double processingTime;
        private Integer feedbackRating;

        public ResponseDto(ResponseHistory r) {
            this.executedAt = r.getExecutedAt();
            this.defectName = r.getDefectCode();
            this.similarityScore = r.getSimilarityScore();
            this.anomalyScore = r.getAnomalyScore();
            this.modelType = r.getModelType();
            this.processingTime = r.getProcessingTime();
            this.feedbackRating = r.getFeedbackRating();
        }
    }
}
