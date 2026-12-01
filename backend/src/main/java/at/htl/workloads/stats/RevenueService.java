package at.htl.workloads.stats;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.BadRequestException;

import java.time.LocalDate;
import java.util.List;

@ApplicationScoped
public class RevenueService {

    private final RevenueRepository revenueRepository;

    public RevenueService(RevenueRepository revenueRepository) {
        this.revenueRepository = revenueRepository;
    }

    public List<RevenuePerPlanDto> revenuePerPlan(LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new BadRequestException("from darf nicht nach to liegen");
        }
        return revenueRepository.findRevenuePerPlan(from, to);
    }
}
