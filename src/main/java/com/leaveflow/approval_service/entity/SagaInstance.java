package com.leaveflow.approval_service.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import com.leaveflow.approval_service.exception.InvalidSagaTransitionException;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "saga_instances")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SagaInstance {
	@Id
	@GeneratedValue(strategy=GenerationType.IDENTITY)
	private Long id;
	@Column(name = "leave_request_id", nullable = false, unique = true)
    private Long leaveRequestId;

    @Column(name = "employee_id", nullable = false)
    private Long employeeId;

    @Column(name = "manager_id")
    private Long managerId;
    
    // Pas de setter : l'état ne change que par escalader(), approuver() ou refuser().
    @Setter(AccessLevel.NONE)
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EtatSaga etat;
    
    	@Column(name="nombre_jours", nullable=false)
    private Integer nombreJours;
    	
    	@Version
    	private Long Version;
    	
    	@Column(name="commentaire_manager",length = 500)
    	private String commentaireManager;
    	
    	@Column(name = "commentaire_rh", length = 500)
    	private String commentaireRh;
    	
    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;

    /** Accord du manager au-delà du seuil : la saga passe au niveau RH. */
    public void escalader(String commentaire) {
        if (etat != EtatSaga.EN_ATTENTE_MANAGER) {
            throw new InvalidSagaTransitionException(id, etat);
        }
        this.commentaireManager = commentaire;
        this.etat = EtatSaga.EN_ATTENTE_RH;
    }

    /** Accord final, depuis l'un des deux niveaux d'attente. */
    public void approuver(String commentaire) {
        enregistrerCommentaire(commentaire);
        this.etat = EtatSaga.APPROUVEE;
    }

    /** Refus final, depuis l'un des deux niveaux d'attente. */
    public void refuser(String commentaire) {
        enregistrerCommentaire(commentaire);
        this.etat = EtatSaga.REFUSEE;
    }

    /** Range le commentaire selon le niveau courant ; rejette tout état qui n'est pas en attente. */
    private void enregistrerCommentaire(String commentaire) {
        switch (etat) {
            case EN_ATTENTE_MANAGER -> this.commentaireManager = commentaire;
            case EN_ATTENTE_RH -> this.commentaireRh = commentaire;
            default -> throw new InvalidSagaTransitionException(id, etat);
        }
    }
}
