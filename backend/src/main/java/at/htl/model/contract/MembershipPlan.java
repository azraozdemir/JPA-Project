package at.htl.model.contract;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

/**
 * Tarif, z. B. Basic oder Premium. Tabelle {@code gymflow.membership_plan}.
 * Sobald ein Tarif von einem Vertrag oder einer Zahlung verwendet wird, ist er unveränderlich;
 * Preisänderungen erfolgen über einen neuen Tarif (Prüfung im Service, #11).
 */
@Entity
public class MembershipPlan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String name;

    @NotNull
    @Positive
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal monthlyPrice;

    private String description;

    @Column(nullable = false)
    private boolean active = true;

    protected MembershipPlan() {
    }

    public MembershipPlan(String name, BigDecimal monthlyPrice, String description) {
        this.name = name;
        this.monthlyPrice = monthlyPrice;
        this.description = description;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public BigDecimal getMonthlyPrice() {
        return monthlyPrice;
    }

    public void setMonthlyPrice(BigDecimal monthlyPrice) {
        this.monthlyPrice = monthlyPrice;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
