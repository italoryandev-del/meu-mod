package com.regralivro;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class IaService {

    public static CompletableFuture<List<String>> traduzirRegraParaComandos(String regraTexto) {
        return CompletableFuture.supplyAsync(() -> {
            List<String> comandos = new ArrayList<>();
            String apiKey = ConfigManager.INSTANCE.apiKey;
            if (apiKey == null || apiKey.isBlank()) {
                comandos.add("say [ERRO] Chave de API nao configurada!");
                return comandos;
            }

            try {
                String promptSistema = "Você é um interpretador de regras para Minecraft 1.21. "
                        + "Receba o pedido do jogador e devolva APENAS comandos válidos do Minecraft (sem barra no início), "
                        + "um por linha. Não use markdown, não adicione explicações.";

                String url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=" + apiKey;

                JsonObject contentObj = new JsonObject();
                JsonArray parts = new JsonArray();
                JsonObject part1 = new JsonObject();
                part1.addProperty("text", promptSistema + "\nRegra: " + regraTexto);
                parts.add(part1);
                contentObj.add("parts", parts);

                JsonArray contentsArray = new JsonArray();
                contentsArray.add(contentObj);

                JsonObject requestBody = new JsonObject();
                requestBody.add("contents", contentsArray);

                HttpClient client = HttpClient.newHttpClient();
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(requestBody.toString()))
                        .build();

                HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

                JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
                String resposta = json.getAsJsonArray("candidates")
                        .get(0).getAsJsonObject()
                        .getAsJsonObject("content")
                        .getAsJsonArray("parts")
                        .get(0).getAsJsonObject()
                        .get("text").getAsString();

                for (String linha : resposta.split("\n")) {
                    linha = linha.trim().replace("`", "");
                    if (linha.startsWith("/")) {
                        linha = linha.substring(1);
                    }
                    if (!linha.isBlank()) {
                        comandos.add(linha);
                    }
                }
            } catch (Exception e) {
                comandos.add("say [ERRO IA] Falha: " + e.getMessage());
            }

            return comandos;
        });
    }
}
