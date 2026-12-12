package com.example.demo.controller;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.demo.domain.RegisterForm;
import com.example.demo.domain.User;
import com.example.demo.service.DeletionService;
import com.example.demo.service.UserService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Controller
public class AuthController {

    private final UserService userService;
    private final DeletionService deletionService;

    public AuthController(UserService userService, DeletionService deletionService) {

        this.userService = userService;
        this.deletionService = deletionService;
    }

    @GetMapping("/register")
    public String registerPage(Model model) {
        model.addAttribute("registerForm", new RegisterForm());
        return "register";
    }

    @PostMapping("/register")
    public String register(@ModelAttribute RegisterForm registerForm, Model model) {
        try {
            userService.registerUser(registerForm);
            return "redirect:/login";
        } catch (RuntimeException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("registerForm", registerForm);
            return "register";
        }
    }

    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    @GetMapping("/profile")
    public String profile(Authentication authentication, Model model) {
        String email = authentication.getName();
        User user = userService.findByEmail(email);
        model.addAttribute("user", user);
        return "profile";
    }

    @GetMapping("/profile/edit")
    public String showEditProfilePage(Authentication authentication, Model model) {
        if (authentication == null) {
            return "redirect:/login";
        }
        User user = userService.findByEmail(authentication.getName());
        if (user == null) {
            return "redirect:/login";
        }

        model.addAttribute("user", user);
        return "edit-profile";
    }

    @PostMapping("/profile/edit")
    public String processProfileUpdate(
            @RequestParam("firstName") String firstName,
            @RequestParam("lastName") String lastName,
            @RequestParam(value = "profileImage", required = false) MultipartFile profileImage,
            Authentication authentication) {

        if (authentication == null) {
            return "redirect:/login";
        }

        User user = userService.findByEmail(authentication.getName());
        if (user == null) {
            return "redirect:/login";
        }

        user.setFirstName(firstName);
        user.setLastName(lastName);

        if (profileImage != null && !profileImage.isEmpty()) {
            String uploadDir = System.getProperty("user.dir") + "/uploads/profiles/";
            File folder = new File(uploadDir);
            if (!folder.exists()) {
                folder.mkdirs();
            }

            String uniqueFilename = UUID.randomUUID().toString() + "_" + profileImage.getOriginalFilename();
            try {
                profileImage.transferTo(new File(uploadDir + uniqueFilename));

                user.setProfileImageUrl("/uploads/profiles/" + uniqueFilename);
            } catch (IOException e) {
                throw new RuntimeException("Failed to upload profile picture", e);
            }
        }

        userService.save(user);

        return "redirect:/profile";
    }

    @PostMapping("/profile/delete")
    public String deleteAccount(
            @RequestParam("password") String password,
            Authentication authentication,
            HttpServletRequest request,
            HttpServletResponse response,
            RedirectAttributes redirectAttributes) {

        if (authentication == null) {
            return "redirect:/login";
        }

        try {
            deletionService.deleteAccount(
                    authentication.getName(), password);

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "deleteError", e.getMessage());

            return "redirect:/profile";
        }

        // Logout after account deletion
        new SecurityContextLogoutHandler()
                .logout(request, response, authentication);

        return "redirect:/login?deleted";
    }
}
