package com.gym.frontend;

import com.gym.frontend.GymApi.Account;
import jakarta.servlet.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.*;

import static org.springframework.http.HttpMethod.*;
import static org.springframework.http.HttpStatus.*;

@Controller
public class GymController {
    private final GymApi api;

    public GymController(GymApi api) { this.api = api; }

    @ModelAttribute("csrf")
    String token(HttpServletRequest request, HttpServletResponse response, HttpSession session) {
        response.setHeader("Cache-Control", "no-store");
        var token = (String) session.getAttribute("csrf");
        if ("POST".equals(request.getMethod()) && (token == null || !token.equals(request.getParameter("csrf")))) {
            throw new ResponseStatusException(FORBIDDEN);
        }
        if (token == null) {
            token = UUID.randomUUID().toString();
            session.setAttribute("csrf", token);
        }
        return token;
    }

    @GetMapping("/")
    String home(@SessionAttribute(required = false) Account account, Model model,
                @RequestParam(defaultValue = "sessions") String tab,
                @RequestParam Map<String, String> params) {
        if (account == null) return "home";
        var profile = api.get(account, account.path());
        model.addAttribute("profile", profile);
        model.addAttribute("trainer", account.trainer());
        model.addAttribute("username", account.username());
        model.addAttribute("people", profile.path(account.trainer() ? "trainees" : "trainers"));
        model.addAttribute("tab", tab);
        switch (tab) {
            case "sessions" -> {
                var filters = new LinkedHashMap<String, String>();
                for (String key : List.of("fromDate", "toDate", "name", "trainingType")) {
                    String value = params.getOrDefault(key, "").trim();
                    if (value.isEmpty() || (account.trainer() && key.equals("trainingType"))) continue;
                    String nameKey = account.trainer() ? "traineeName" : "trainerName";
                    filters.put(key.equals("name") ? nameKey : key, value);
                }
                model.addAttribute("filters", params);
                model.addAttribute("trainings", api.trainings(account, filters));
                model.addAttribute("today", LocalDate.now().toString());
            }
            case "people" -> {
                if (!account.trainer()) model.addAttribute("available", api.get(account, account.path() + "/available-trainers"));
            }
            case "types" -> model.addAttribute("types", api.get(account, "/training-types"));
            case "profile", "new" -> { }
            default -> throw new ResponseStatusException(BAD_REQUEST);
        }
        model.addAttribute("calls", api.calls());
        return "dashboard";
    }

    @PostMapping("/login")
    String login(@RequestParam String username, @RequestParam String password,
                 HttpServletRequest request, RedirectAttributes flash) {
        if (username.contains(":") || username.isBlank()) throw new ResponseStatusException(BAD_REQUEST);
        var account = new Account("trainees", username.trim(), password);
        api.get(account, "/auth/login");
        try {
            api.get(account, account.path());
        } catch (RestClientResponseException error) {
            if (error.getStatusCode().value() != 404) throw error;
            account = new Account("trainers", account.username(), password);
            api.get(account, account.path());
        }
        request.changeSessionId();
        request.getSession().setAttribute("account", account);
        return done(flash, "sessions", "Signed in successfully.");
    }

    @PostMapping("/register")
    String register(@RequestParam String role, @RequestParam Map<String, String> form, RedirectAttributes flash) {
        validateRole(role);
        var data = names(form);
        if (role.equals("trainers")) {
            String id = form.getOrDefault("specialization", "");
            if (!id.matches("[1-9][0-9]{0,8}")) return problem(flash, "Select a training type.");
            data.put("specializationId", Long.valueOf(id));
        } else {
            addDetails(data, form);
        }
        var credentials = api.send(null, POST, "/" + role, data);
        flash.addFlashAttribute("credentials", credentials);
        return done(flash, "sessions", "Account created. Save your sign-in details.");
    }

    @PostMapping("/profile")
    String profile(@SessionAttribute Account account, @RequestParam Map<String, String> form, RedirectAttributes flash) {
        var data = names(form);
        if (!account.trainer()) addDetails(data, form);
        data.put("isActive", api.get(account, account.path()).path("isActive").asBoolean());
        api.send(account, PUT, account.path(), data);
        return done(flash, "profile", "Profile saved.");
    }

    @PostMapping("/status")
    String status(@SessionAttribute Account account, @RequestParam boolean active, RedirectAttributes flash) {
        api.send(account, PATCH, account.path() + "/status", Map.of("isActive", active));
        return done(flash, "profile", active ? "Profile activated." : "Profile deactivated.");
    }

    @PostMapping("/password")
    String password(@SessionAttribute Account account, @RequestParam String newPassword,
                    HttpSession session, RedirectAttributes flash) {
        api.send(account, PUT, "/auth/password", Map.of("newPassword", newPassword));
        session.setAttribute("account", new Account(account.role(), account.username(), newPassword));
        return done(flash, "profile", "Password changed.");
    }

    @PostMapping("/delete")
    String delete(@SessionAttribute Account account, @RequestParam String confirm, HttpSession session,
                  RedirectAttributes flash) {
        if (account.trainer() || !account.username().equals(confirm)) throw new ResponseStatusException(FORBIDDEN);
        api.send(account, DELETE, account.path(), null);
        session.invalidate();
        return done(flash, "sessions", "Trainee account deleted.");
    }

    @PostMapping("/trainers")
    String trainers(@SessionAttribute Account account, @RequestParam(required = false) String[] names,
                    RedirectAttributes flash) {
        if (account.trainer()) throw new ResponseStatusException(FORBIDDEN);
        var selected = Arrays.stream(names == null ? new String[0] : names)
                .distinct().map(name -> Map.of("username", name)).toList();
        api.send(account, PUT, account.path() + "/trainers", Map.of("trainers", selected));
        return done(flash, "people", "Trainer list saved.");
    }

    @PostMapping("/training")
    String training(@SessionAttribute Account account, @RequestParam String partner, @RequestParam String name,
                    @RequestParam String date, @RequestParam int duration, RedirectAttributes flash) {
        var profile = api.get(account, account.path());
        var partners = profile.path(account.trainer() ? "trainees" : "trainers");
        boolean assigned = false;
        for (var person : partners) {
            if (person.path("username").asText().equals(partner)) {
                assigned = true;
                break;
            }
        }
        if (!assigned) return problem(flash, "Select a partner currently assigned to you.");
        String user = account.username();
        api.send(account, POST, "/trainings", Map.of(
                "traineeUsername", account.trainer() ? partner : user,
                "trainerUsername", account.trainer() ? user : partner,
                "trainingName", name.trim(), "trainingDate", date, "trainingDuration", duration));
        return done(flash, "sessions", "Training session saved.");
    }

    @PostMapping("/logout")
    String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/";
    }

    private void validateRole(String role) {
        if (!Set.of("trainers", "trainees").contains(role)) throw new ResponseStatusException(BAD_REQUEST);
    }

    private Map<String, Object> names(Map<String, String> form) {
        var fields = new HashMap<String, Object>();
        fields.put("firstName", form.getOrDefault("firstName", "").trim());
        fields.put("lastName", form.getOrDefault("lastName", "").trim());
        return fields;
    }

    private void addDetails(Map<String, Object> data, Map<String, String> form) {
        for (String key : List.of("dateOfBirth", "address")) {
            String value = form.getOrDefault(key, "").trim();
            data.put(key, value.isBlank() ? null : value);
        }
    }

    private String done(RedirectAttributes flash, String tab, String message) {
        flash.addFlashAttribute("notice", message);
        flash.addFlashAttribute("previous", api.calls());
        return "redirect:/?tab=" + tab;
    }

    private String problem(RedirectAttributes flash, String message) {
        flash.addFlashAttribute("error", message);
        flash.addFlashAttribute("previous", api.calls());
        return "redirect:/";
    }

    @ExceptionHandler(RestClientException.class)
    String apiError(RestClientException error, Model model, HttpSession session, HttpServletRequest request,
                    RedirectAttributes flash) {
        String message = "Cannot reach the backend. Check that it is running on port 8080.";
        if (error instanceof RestClientResponseException response) {
            int status = response.getStatusCode().value();
            if (status == 401) session.removeAttribute("account");
            message = switch (status) {
                case 400 -> "Check the form fields and make sure the start date comes before or on the end date.";
                case 401 -> "Invalid username or password. Try again.";
                case 403 -> "You do not have permission to perform this action.";
                case 404 -> "Profile or training type not found. Check your username or specialization.";
                default -> "Request failed (HTTP " + status + ").";
            };
        }
        if ("POST".equals(request.getMethod())) return problem(flash, message);
        model.addAttribute("error", message);
        model.addAttribute("csrf", session.getAttribute("csrf"));
        model.addAttribute("previous", api.calls());
        model.addAttribute("retry", session.getAttribute("account") != null);
        return "home";
    }
}
