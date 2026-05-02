package com.nebula.cipher.controller;

import com.nebula.cipher.model.Player;
import com.nebula.cipher.model.SavedGame;
import com.nebula.cipher.service.GameService;
import com.nebula.cipher.service.PlayerService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Controller
@RequestMapping("/game")
public class GameController {

    @Autowired
    private GameService gameService;

    @Autowired
    private PlayerService playerService;

    // Lancer une nouvelle partie
    @PostMapping("/new")
    public String newGame(@RequestParam int level,
                          @AuthenticationPrincipal UserDetails ud,
                          RedirectAttributes flash) {
        Player player = getPlayer(ud);
        if (level > player.getMaxLevelUnlocked()) {
            flash.addFlashAttribute("error",
                "Vous devez d'abord compléter le niveau précédent !");
            return "redirect:/home";
        }
        if (level < 1 || level > 3) {
            flash.addFlashAttribute("error", "Niveau invalide.");
            return "redirect:/home";
        }
        SavedGame game = gameService.newGame(player, level);
        return "redirect:/game/play/" + game.getId();
    }

    // Reprendre une partie sauvegardée
    @GetMapping("/resume")
    public String resume(@AuthenticationPrincipal UserDetails ud,
                         RedirectAttributes flash) {
        Player player = getPlayer(ud);
        Optional<SavedGame> saved = gameService.getActiveGame(player);
        if (saved.isPresent()) {
            return "redirect:/game/play/" + saved.get().getId();
        }
        flash.addFlashAttribute("error", "Aucune partie sauvegardée.");
        return "redirect:/home";
    }

    // Page de jeu
    @GetMapping("/play/{gameId}")
    public String play(@PathVariable Long gameId,
                       @AuthenticationPrincipal UserDetails ud,
                       Model model) {
        Player player = getPlayer(ud);
        Optional<SavedGame> opt = gameService.getActiveGame(player);

        if (opt.isEmpty()) return "redirect:/home";
        SavedGame game = opt.get();

        int codeSize = GameService.LEVEL_CONFIG.get(game.getLevel())[0];

        model.addAttribute("game",           game);
        model.addAttribute("player",         player);
        model.addAttribute("history",        gameService.getAttemptsHistory(game));
        model.addAttribute("symbolKeys",     gameService.getAvailableSymbolKeys(game.getLevel()));
        model.addAttribute("symbolEmoji",    GameService.SYMBOL_EMOJI);
        model.addAttribute("symbolName",     GameService.SYMBOL_NAME);
        model.addAttribute("codeSize",       codeSize);
        model.addAttribute("levelName",      GameService.LEVEL_NAMES.get(game.getLevel()));

        if (!"IN_PROGRESS".equals(game.getStatus())) {
            model.addAttribute("secretEmojis",
                gameService.keysToEmojis(
                    gameService.secretToKeys(game.getSecretCode())));
        }
        return "game/play";
    }

    // Soumettre une tentative (AJAX JSON)
    @PostMapping("/attempt")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> attempt(
            @RequestBody Map<String, Object> body,
            @AuthenticationPrincipal UserDetails ud) {

        Player player = getPlayer(ud);
        Long gameId = Long.valueOf(body.get("gameId").toString());

        @SuppressWarnings("unchecked")
        List<String> keys = (List<String>) body.get("symbols");

        Map<String, Object> result = gameService.playAttempt(gameId, keys, player);
        return ResponseEntity.ok(result);
    }

    // Sauvegarder (AJAX)
    @PostMapping("/save/{gameId}")
    @ResponseBody
    public ResponseEntity<Map<String, String>> save(@PathVariable Long gameId) {
        gameService.saveGame(gameId);
        return ResponseEntity.ok(Map.of("status", "saved"));
    }

    // Quitter (la partie reste sauvegardée)
    @PostMapping("/abandon/{gameId}")
    public String abandon(@PathVariable Long gameId,
                          RedirectAttributes flash) {
        flash.addFlashAttribute("info",
            "Partie sauvegardée. Reprenez-la quand vous voulez.");
        return "redirect:/home";
    }

    private Player getPlayer(UserDetails ud) {
        return playerService.findByUsername(ud.getUsername()).orElseThrow();
    }
}
