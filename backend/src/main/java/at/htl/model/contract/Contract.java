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

/**
 * Vertrag zwischen Mitglied und Tarif (Master von {@link Payment}). Tabelle {@code gymflow.contract}.
 * Welcher Tarif in welchem Monat gilt, steht in den Tarifzeiträumen ({@link PlanPeriod});
 * {@code plan} ist der zuletzt gewählte Tarif.
 * Zahlungen: nur {@code CascadeType.PERSIST}, bewusst ohne {@code orphanRemoval} und ohne {@code REMOVE},
 * damit historische Zahlungen nie verschwinden. Es gibt kein {@code removePayment()}.
 */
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

    /**
     * Neuer Vertrag; der Tarif gilt unbefristet ab dem Monat des Vertragsbeginns.
     */
    public Contract(Member member, MembershipPlan plan, LocalDate startDate) {
        this.member = member;
        this.plan = plan;
        this.startDate = startDate;
        this.planPeriods.add(new PlanPeriod(plan, YearMonth.from(startDate), null));
    }

    /**
     * Fügt eine Zahlung hinzu: setzt beide Seiten der Beziehung und den Tarif des Abrechnungsmonats
     * (nicht den Tarif zum Zahlungsdatum).
     *
     * @throws BusinessException wenn der Abrechnungsmonat außerhalb der Vertragslaufzeit liegt
     */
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

    /**
     * Liefert den Tarifzeitraum, der im angegebenen Monat gilt, oder {@code null}, wenn keiner gilt.
     */
    public PlanPeriod findPlanPeriod(YearMonth month) {
        for (PlanPeriod period : planPeriods) {
            if (period.contains(month)) {
                return period;
            }
        }
        return null;
    }

    /**
     * Aktiv an einem Tag: Vertragsbeginn erreicht und Vertragsende nicht überschritten (oder nicht gesetzt).
     * Gilt auch für gekündigte Verträge bis zu ihrem Enddatum.
     */
    public boolean isActiveOn(LocalDate day) {
        if (day.isBefore(startDate)) {
            return false;
        }
        if (endDate == null) {
            return true;
        }
        return !day.isAfter(endDate);
    }

    /**
     * Aktiv in einem Monat: an mindestens einem Tag des Monats aktiv.
     */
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

    /** Veränderbare Liste der Tarifzeiträume (Tarifwechsel in #12). */
    public List<PlanPeriod> getPlanPeriods() {
        return planPeriods;
    }

    /** Nur lesend; neue Zahlungen über {@link #addPayment(Payment)}. */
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
