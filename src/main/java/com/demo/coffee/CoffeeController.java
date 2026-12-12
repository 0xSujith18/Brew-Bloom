package com.demo.coffee;

import java.util.Locale;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/coffee")
public class CoffeeController {

    private static final Logger LOGGER = LoggerFactory.getLogger(CoffeeController.class);
    private static final Set<String> MOODS =
            Set.of("sleepy", "happy", "stressed", "bored", "energetic", "focused");
    private static final Set<String> TEMPERATURES = Set.of("any", "hot", "cold");
    private static final Set<String> STRENGTHS = Set.of("light", "medium", "strong");
    private static final Set<String> MILK_OPTIONS = Set.of("regular", "oat", "almond", "none");
    private static final Set<String> TASTES = Set.of("balanced", "sweet", "chocolatey", "bright");

    private final ChatClient chatClient;
    private final boolean aiConfigured;

    public CoffeeController(ChatClient.Builder builder,
                            @Value("${spring.ai.openai.api-key:}") String apiKey) {
        this.chatClient = builder.build();
        this.aiConfigured = apiKey != null && !apiKey.isBlank();
    }

    @GetMapping
    public String recommend(
            @RequestParam(defaultValue = "sleepy") String mood,
            @RequestParam(defaultValue = "any") String temperature,
            @RequestParam(defaultValue = "medium") String strength,
            @RequestParam(defaultValue = "regular") String milk,
            @RequestParam(defaultValue = "balanced") String taste) {
        mood = normalize(mood, "sleepy", MOODS);
        temperature = normalize(temperature, "any", TEMPERATURES);
        strength = normalize(strength, "medium", STRENGTHS);
        milk = normalize(milk, "regular", MILK_OPTIONS);
        taste = normalize(taste, "balanced", TASTES);

        if (!aiConfigured) {
            return fallbackRecommendation(mood, temperature, strength, milk, taste);
        }

        try {
            return chatClient.prompt()
                    .system("""
                        You are Brew & Bloom, a funny and creative Bengaluru coffee expert.
                        Recommend one unique coffee based on mood, temperature, strength, and milk.
                        Also match this taste profile: %s.
                        Include a creative name, ingredients, mood match, and preparation instructions.
                        Add Bengaluru humour and coffee emojis. Keep it concise.
                        """.formatted(taste))
                    .user("""
                        Customer mood: %s
                        Coffee preference: %s
                        Strength: %s
                        Milk: %s
                        """.formatted(mood, temperature, strength, milk))
                    .call()
                    .content();
        } catch (RestClientException exception) {
            LOGGER.warn("AI coffee recommendation failed; serving local fallback ({})",
                    exception.getClass().getSimpleName());
            return fallbackRecommendation(mood, temperature, strength, milk, taste);
        }
    }

    private String normalize(String value, String defaultValue, Set<String> allowedValues) {
        String normalized = value == null || value.isBlank()
                ? defaultValue
                : value.trim().toLowerCase(Locale.ROOT);
        if (!allowedValues.contains(normalized)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid coffee preference");
        }
        return normalized;
    }

    private String fallbackRecommendation(String mood, String temperature,
                                          String strength, String milk, String taste) {
        String name = switch (mood) {
            case "happy" -> "Cubbon Park Sunshine";
            case "stressed" -> "MG Road Stress Buster";
            case "bored" -> "Indiranagar Plot Twist";
            case "energetic" -> "Koramangala Rocket Fuel";
            case "focused" -> "Whitefield Deep-Focus";
            default -> "Bengaluru Soft-Alarm";
        };
        String milkType = switch (milk) {
            case "oat" -> "oat milk";
            case "almond" -> "almond milk";
            case "none" -> "no milk";
            default -> "whole milk";
        };
        String shots = strength.equals("strong") ? "2" : strength.equals("light") ? "1" : "1-2";
        String serving = temperature.equals("cold") ? "over ice" : "steaming hot";
        String tasteNote = switch (taste) {
            case "sweet" -> "soft vanilla sweetness";
            case "chocolatey" -> "deep cocoa richness";
            case "bright" -> "bright citrus-fruit lift";
            default -> "a smooth balanced finish";
        };

        return """
                ☕ %s

                Ingredients:
                • %s espresso shot(s)
                • %s
                • %s

                Why it fits:
                A %s cup for a %s mood with %s—built to keep Bengaluru traffic from feeling personal.

                Preparation:
                Pull the espresso, combine with %s, stir, and serve %s.
                """.formatted(name, shots, milkType,
                temperature.equals("cold") ? "ice" : "hot water",
                strength, mood, tasteNote, milkType, serving);
    }
}
