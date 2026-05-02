package com.nebula.cipher.dao;

import com.nebula.cipher.model.Player;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * DAO Player — utilise l'EntityManager JPA directement.
 * Pas de Spring Data JPA : on reste sur Spring MVC pur.
 */
@Repository
public class PlayerDAO {

    @PersistenceContext
    private EntityManager em;

    public Optional<Player> findById(Long id) {
        return Optional.ofNullable(em.find(Player.class, id));
    }

    public Optional<Player> findByUsername(String username) {
        try {
            TypedQuery<Player> q = em.createQuery(
                "SELECT p FROM Player p WHERE p.username = :u", Player.class);
            q.setParameter("u", username);
            return Optional.of(q.getSingleResult());
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    public boolean existsByUsername(String username) {
        Long count = em.createQuery(
            "SELECT COUNT(p) FROM Player p WHERE p.username = :u", Long.class)
            .setParameter("u", username)
            .getSingleResult();
        return count > 0;
    }

    @Transactional
    public Player save(Player player) {
        if (player.getId() == null) {
            em.persist(player);
            return player;
        } else {
            return em.merge(player);
        }
    }

    public List<Player> findTop10ByScore() {
        return em.createQuery(
            "SELECT p FROM Player p ORDER BY p.totalScore DESC", Player.class)
            .setMaxResults(10)
            .getResultList();
    }
}
