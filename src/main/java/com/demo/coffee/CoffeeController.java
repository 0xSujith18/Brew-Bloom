package com.demo.coffee;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/coffee")
public class CoffeeController {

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
        mood = normalize(mood, "sleepy");
        temperature = normalize(temperature, "any");
        strength = normalize(strength, "medium");
        milk = normalize(milk, "regular");
        taste = normalize(taste, "balanced");

        if (!aiConfigured) {
            return fallbackRecommendation(mood, temperature, strength, milk, taste);
        }

        try {
            return chatClient.prompt()
                    .system("""
                        You are Coffee Barista, a funny and creative Bengaluru coffee expert.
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
        } catch (Exception exception) {
            return fallbackRecommendation(mood, temperature, strength, milk, taste);
        }
    }

    private String normalize(String value, String defaultValue) {
        return value == null || value.isBlank() ? defaultValue : value.trim().toLowerCase();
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
