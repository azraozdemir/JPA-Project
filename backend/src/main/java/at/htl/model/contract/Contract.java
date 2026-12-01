package at.htl.model.contract;

import at.htl.error.BusinessException;
import at.htl.model.member.Member;
import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
public class Contract {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Member member;

    /** Zuletzt gewählter Tarif. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private MembershipPlan plan;

    @ElementCollection
    @CollectionTable(name = "contract_plan_period")
    private List<PlanPeriod> planPeriods = new ArrayList<>();

    @Column(nullable = false)
    private LocalDate startDate;

    private LocalDate endDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ContractStatus status = ContractStatus.ACTIVE;

    @OneToMany(mappedBy = "contract", cascade = CascadeType.PERSIST)
    private List<Payment> payments = new ArrayList<>();

    protected Contract() {
    }

    public Contract(Member member, MembershipPlan plan, LocalDate startDate) {
        this.member = member;
        this.plan = plan;
        this.startDate = startDate;
        this.planPeriods.add(new PlanPeriod(plan, YearMonth.from(startDate), null));
    }

    public void addPayment(Payment payment) {
        YearMonth billingMonth = payment.getBillingMonth();
        if (billingMonth == null) {
            throw new IllegalArgumentException("Abrechnungsmonat fehlt");
        }
        if (!isActiveIn(billingMonth)) {
            throw new BusinessException("Abrechnungsmonat " + billingMonth + " liegt außerhalb der Vertragslaufzeit");
        }
        PlanPeriod period = findPlanPeriod(billingMonth);
        if (period == null) {
            throw new BusinessException("Für " + billingMonth + " ist kein Tarif hinterlegt");
        }
        payment.setContract(this);
        payment.setPlan(period.getPlan());
        payments.add(payment);
    }

    public void changePlan(MembershipPlan newPlan, YearMonth fromMonth) {
        if (status == ContractStatus.CANCELLED) {
            throw new BusinessException("Gekündigter Vertrag kann nicht mehr geändert werden");
        }
        if (isSamePlan(plan, newPlan)) {
            throw new BusinessException("Tarif ist bereits gewählt");
        }
        planPeriods.removeIf(period -> !period.getValidFrom().isBefore(fromMonth));

        PlanPeriod previous = findPlanPeriod(fromMonth.minusMonths(1));
        if (previous != null && isSamePlan(previous.getPlan(), newPlan)) {
            previous.setValidTo(null);
        } else {
            if (previous != null) {
                previous.setValidTo(fromMonth.minusMonths(1));
            }
            planPeriods.add(new PlanPeriod(newPlan, fromMonth, null));
        }
        this.plan = newPlan;
    }

    public void cancel(LocalDate endDate) {
        if (status == ContractStatus.CANCELLED) {
            throw new BusinessException("Vertrag ist bereits gekündigt");
        }
        if (endDate.isBefore(startDate)) {
            throw new BusinessException("Vertragsende " + endDate + " liegt vor dem Vertragsbeginn " + startDate);
        }
        YearMonth endMonth = YearMonth.from(endDate);
        planPeriods.removeIf(period -> period.getValidFrom().isAfter(endMonth));

        PlanPeriod last = null;
        for (PlanPeriod period : planPeriods) {
            if (period.getValidTo() == null || period.getValidTo().isAfter(endMonth)) {
                period.setValidTo(endMonth);
            }
            if (last == null || period.getValidFrom().isAfter(last.getValidFrom())) {
                last = period;
            }
        }
        if (last != null) {
            this.plan = last.getPlan();
        }
        this.endDate = endDate;
        this.status = ContractStatus.CANCELLED;
    }

    private static boolean isSamePlan(MembershipPlan a, MembershipPlan b) {
        if (a == b) {
            return true;
        }
        if (a == null || b == null || a.getId() == null) {
            return false;
        }
        return a.getId().equals(b.getId());
    }

    public PlanPeriod findPlanPeriod(YearMonth month) {
        for (PlanPeriod period : planPeriods) {
            if (period.contains(month)) {
                return period;
            }
        }
        return null;
    }

    public boolean isActiveOn(LocalDate day) {
        if (day.isBefore(startDate)) {
            return false;
        }
        if (endDate == null) {
            return true;
        }
        return !day.isAfter(endDate);
    }

    public boolean isActiveIn(YearMonth month) {
        if (startDate.isAfter(month.atEndOfMonth())) {
            return false;
        }
        if (endDate == null) {
            return true;
        }
        return !endDate.isBefore(month.atDay(1));
    }

    public Long getId() {
        return id;
    }

    public Member getMember() {
        return member;
    }

    public MembershipPlan getPlan() {
        return plan;
    }

    public void setPlan(MembershipPlan plan) {
        this.plan = plan;
    }

    public List<PlanPeriod> getPlanPeriods() {
        return planPeriods;
    }

    public List<Payment> getPayments() {
        return Collections.unmodifiableList(payments);
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public ContractStatus getStatus() {
        return status;
    }

    public void setStatus(ContractStatus status) {
        this.status = status;
    }
}
