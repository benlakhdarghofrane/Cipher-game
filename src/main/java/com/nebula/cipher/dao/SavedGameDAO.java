package com.nebula.cipher.dao;

import com.nebula.cipher.model.Player;
import com.nebula.cipher.model.SavedGame;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * DAO SavedGame — accès base de données via EntityManager.
 */
@Repository
public class SavedGameDAO {

    @PersistenceContext
    private EntityManager em;

    public Optional<SavedGame> findById(Long id) {
        return Optional.ofNullable(em.find(SavedGame.class, id));
    }

    public Optional<SavedGame> findActiveByPlayer(Player player) {
        try {
            SavedGame g = em.createQuery(
                "SELECT g FROM SavedGame g WHERE g.player = :p AND g.status = 'IN_PROGRESS'",
                SavedGame.class)
                .setParameter("p", player)
                .getSingleResult();
            return Optional.of(g);
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    public boolean hasActiveGame(Player player) {
        Long count = em.createQuery(
            "SELECT COUNT(g) FROM SavedGame g WHERE g.player = :p AND g.status = 'IN_PROGRESS'",
            Long.class)
            .setParameter("p", player)
            .getSingleResult();
        return count > 0;
    }

    public List<SavedGame> findAllByPlayer(Player player) {
        return em.createQuery(
            "SELECT g FROM SavedGame g WHERE g.player = :p ORDER BY g.savedAt DESC",
            SavedGame.class)
            .setParameter("p", player)
            .getResultList();
    }

    @Transactional
    public SavedGame save(SavedGame game) {
        if (game.getId() == null) {
            em.persist(game);
            return game;
        } else {
            return em.merge(game);
        }
    }
}
