package at.htl.workloads.contract;

import at.htl.model.contract.Contract;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;

import java.util.Optional;

@ApplicationScoped
public class ContractRepository {

    private final EntityManager em;

    public ContractRepository(EntityManager em) {
        this.em = em;
    }

    public Optional<Contract> findById(Long id) {
        return Optional.ofNullable(em.find(Contract.class, id));
    }

    public Optional<Contract> findByIdWithDetails(Long id) {
        return em.createQuery("""
                        SELECT c FROM Contract c
                        JOIN FETCH c.member
                        JOIN FETCH c.plan
                        LEFT JOIN FETCH c.planPeriods
                        WHERE c.id = :id
                        """, Contract.class)
                .setParameter("id", id)
                .getResultStream()
                .findFirst();
    }

    public void persist(Contract contract) {
        em.persist(contract);
    }
}
