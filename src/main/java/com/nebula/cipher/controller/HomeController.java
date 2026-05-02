package com.nebula.cipher.controller;

import com.nebula.cipher.model.Player;
import com.nebula.cipher.model.SavedGame;
import com.nebula.cipher.service.GameService;
import com.nebula.cipher.service.PlayerService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.Optional;

@Controller
public class HomeController {

    @Autowired
    private PlayerService playerService;

    @Autowired
    private GameService gameService;

    @GetMapping("/")
    public String root() {
        return "redirect:/home";
    }

    @GetMapping("/home")
    public String home(@AuthenticationPrincipal UserDetails userDetails,
                       Model model) {
        Player player = playerService.findByUsername(userDetails.getUsername())
            .orElseThrow();

        Optional<SavedGame> saved = gameService.getActiveGame(player);

        model.addAttribute("player",       player);
        model.addAttribute("hasSavedGame", saved.isPresent());
        model.addAttribute("savedGame",    saved.orElse(null));
        model.addAttribute("leaderboard",  playerService.getLeaderboard());
        model.addAttribute("levelNames",   GameService.LEVEL_NAMES);
        return "home";
    }
}
