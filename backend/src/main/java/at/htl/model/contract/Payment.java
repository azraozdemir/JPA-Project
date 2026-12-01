package at.htl.model.contract;

import at.htl.util.YearMonthConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;

/**
 * Zahlung zu einem Vertrag (Detail von {@link Contract}). Tabelle {@code gymflow.payment}.
 * Gehört zu genau einem Abrechnungsmonat und speichert den Tarif dieses Monats
 * (nicht den Tarif zum Zahlungsdatum). Zahlungen werden nie gelöscht, nur storniert.
 * Anlegen nur über {@link Contract#addPayment(Payment)}.
 */
@Entity
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Positive
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private LocalDate paymentDate;

    @NotNull
    @Convert(converter = YearMonthConverter.class)
    @Column(nullable = false)
    private YearMonth billingMonth;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentMethod method;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentStatus status = PaymentStatus.BOOKED;

    private LocalDateTime cancelledAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Contract contract;

    /** Tarif des Abrechnungsmonats, wird in {@link Contract#addPayment(Payment)} gesetzt. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private MembershipPlan plan;

    protected Payment() {
    }

    public Payment(BigDecimal amount, LocalDate paymentDate, YearMonth billingMonth, PaymentMethod method) {
        this.amount = amount;
        this.paymentDate = paymentDate;
        this.billingMonth = billingMonth;
        this.method = method;
    }

    /**
     * Storniert die Zahlung. Der Datensatz bleibt mit Status {@code CANCELLED} und Zeitpunkt erhalten.
     */
    public void cancel(LocalDateTime cancelledAt) {
        if (status == PaymentStatus.CANCELLED) {
            throw new IllegalStateException("Zahlung ist bereits storniert");
        }
        this.status = PaymentStatus.CANCELLED;
        this.cancelledAt = cancelledAt;
    }

    public boolean isCancelled() {
        return status == PaymentStatus.CANCELLED;
    }

    void setContract(Contract contract) {
        this.contract = contract;
    }

    void setPlan(MembershipPlan plan) {
        this.plan = plan;
    }

    public Long getId() {
        return id;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public LocalDate getPaymentDate() {
        return paymentDate;
    }

    public YearMonth getBillingMonth() {
        return billingMonth;
    }

    public PaymentMethod getMethod() {
        return method;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public LocalDateTime getCancelledAt() {
        return cancelledAt;
    }

    public Contract getContract() {
        return contract;
    }

    public MembershipPlan getPlan() {
        return plan;
    }
}
