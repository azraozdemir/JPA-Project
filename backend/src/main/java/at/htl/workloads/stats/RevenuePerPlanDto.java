package at.htl.workloads.stats;

import java.math.BigDecimal;

public record RevenuePerPlanDto(String planName, long contractCount, BigDecimal revenue) {
}
