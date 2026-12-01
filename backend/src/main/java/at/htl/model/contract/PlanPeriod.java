package at.htl.model.contract;

import at.htl.util.YearMonthConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Embeddable;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;

import java.time.YearMonth;

/**
 * Zeitraum in ganzen Monaten, in dem ein Tarif für einen Vertrag gilt.
 * {@code validTo} ist einschließlich (letzter gültiger Monat), {@code null} = unbefristet.
 * Gespeichert in der Tabelle {@code gymflow.contract_plan_period}.
 */
@Embeddable
public class PlanPeriod {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private MembershipPlan plan;

    @Convert(converter = YearMonthConverter.class)
    @Column(nullable = false)
    private YearMonth validFrom;

    @Convert(converter = YearMonthConverter.class)
    private YearMonth validTo;

    protected PlanPeriod() {
    }

    public PlanPeriod(MembershipPlan plan, YearMonth validFrom, YearMonth validTo) {
        this.plan = plan;
        this.validFrom = validFrom;
        this.validTo = validTo;
    }

    /**
     * Liegt der Monat in diesem Zeitraum? {@code validFrom} und {@code validTo} gehören dazu.
     */
    public boolean contains(YearMonth month) {
        if (month.isBefore(validFrom)) {
            return false;
        }
        if (validTo == null) {
            return true;
        }
        return !month.isAfter(validTo);
    }

    public MembershipPlan getPlan() {
        return plan;
    }

    public YearMonth getValidFrom() {
        return validFrom;
    }

    public YearMonth getValidTo() {
        return validTo;
    }

    public void setValidTo(YearMonth validTo) {
        this.validTo = validTo;
    }
}
