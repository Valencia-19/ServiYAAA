package com.upeu.auth.dto;
import jakarta.validation.constraints.*; import lombok.*; import java.time.LocalDate;
@Getter @Setter @NoArgsConstructor @AllArgsConstructor public class WorkerPayrollRequest { @NotNull private LocalDate periodStart; @NotNull private LocalDate periodEnd; @Size(max=100) private String referenceCode; }
