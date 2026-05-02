package com.nebula.cipher.service;

import com.nebula.cipher.dao.PlayerDAO;
import com.nebula.cipher.model.Player;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Service
public class PlayerService implements UserDetailsService {

    @Autowired
    private PlayerDAO playerDAO;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // Requis par Spring Security pour l'authentification
    @Override
    public UserDetails loadUserByUsername(String username)
            throws UsernameNotFoundException {
        Player player = playerDAO.findByUsername(username)
            .orElseThrow(() ->
                new UsernameNotFoundException("Joueur introuvable : " + username));

        return new User(
            player.getUsername(),
            player.getPassword(),
            Collections.singletonList(
                new SimpleGrantedAuthority(player.getRole()))
        );
    }

    @Transactional
    public Player register(String username, String rawPassword) {
        if (playerDAO.existsByUsername(username)) {
            throw new RuntimeException("Ce nom d'utilisateur est déjà pris.");
        }
        Player player = new Player(username, passwordEncoder.encode(rawPassword));
        return playerDAO.save(player);
    }

    public Optional<Player> findByUsername(String username) {
        return playerDAO.findByUsername(username);
    }

    public boolean isUsernameTaken(String username) {
        return playerDAO.existsByUsername(username);
    }

    public List<Player> getLeaderboard() {
        return playerDAO.findTop10ByScore();
    }

    @Transactional
    public void updatePlayer(Player player) {
        playerDAO.save(player);
    }
}
