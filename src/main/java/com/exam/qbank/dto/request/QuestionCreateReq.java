import lombok.Data;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

@Data
public class QuestionCreateReq {
    @NotBlank
    private String type;
    @NotBlank
    private String stem;
    @NotBlank
    private String referenceAnswer;
    @NotNull
    private Integer totalScore;
    @NotEmpty
    private List<RubricItemReq> rubric;

    // ✅ 1. static静态内部类；✅2. 内部类单独加@Data；✅3.字段名改为order（匹配contract‑v0.1入参JSON）
    @Data
    public static class RubricItemReq {
        @NotBlank
        private String description;
        @NotNull
        private Integer score;
        @NotNull
        private Integer order;
    }
}
