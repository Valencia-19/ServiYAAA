package com.upeu.auth.dto;
import jakarta.validation.constraints.*; import lombok.*; import java.math.BigDecimal;
@Getter @Setter @NoArgsConstructor @AllArgsConstructor public class WorkerEmploymentRequest { @NotNull @DecimalMin("0.00") private BigDecimal monthlySalary; @NotBlank private String scheduleStart; @NotBlank private String scheduleEnd; }
