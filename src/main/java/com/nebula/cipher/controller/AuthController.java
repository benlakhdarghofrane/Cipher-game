package com.nebula.cipher.controller;

import com.nebula.cipher.service.PlayerService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/auth")
public class AuthController {

    @Autowired
    private PlayerService playerService;

    @GetMapping("/login")
    public String loginPage(@RequestParam(required = false) String error,
                            @RequestParam(required = false) String logout,
                            Model model) {
        if (error != null)
            model.addAttribute("error",
                "Identifiants incorrects. Vérifiez username et mot de passe.");
        if (logout != null)
            model.addAttribute("logout",
                "Déconnexion réussie. À bientôt, cosmonaute !");
        return "auth/login";
    }

    @GetMapping("/register")
    public String registerPage(Model model) {
        return "auth/register";
    }

    @PostMapping("/register")
    public String register(@RequestParam String username,
                           @RequestParam String password,
                           @RequestParam String confirmPassword,
                           RedirectAttributes flash) {

        if (username == null || username.trim().length() < 3) {
            flash.addFlashAttribute("error",
                "Le nom d'utilisateur doit contenir au moins 3 caractères.");
            return "redirect:/auth/register";
        }
        if (!password.equals(confirmPassword)) {
            flash.addFlashAttribute("error",
                "Les mots de passe ne correspondent pas.");
            return "redirect:/auth/register";
        }
        if (password.length() < 4) {
            flash.addFlashAttribute("error",
                "Le mot de passe doit contenir au moins 4 caractères.");
            return "redirect:/auth/register";
        }
        if (playerService.isUsernameTaken(username.trim())) {
            flash.addFlashAttribute("error",
                "Ce nom d'utilisateur est déjà utilisé.");
            return "redirect:/auth/register";
        }

        try {
            playerService.register(username.trim(), password);
            flash.addFlashAttribute("success",
                "Compte créé ! Connectez-vous, cosmonaute.");
            return "redirect:/auth/login";
        } catch (Exception e) {
            flash.addFlashAttribute("error",
                "Erreur lors de l'inscription : " + e.getMessage());
            return "redirect:/auth/register";
        }
    }
}
