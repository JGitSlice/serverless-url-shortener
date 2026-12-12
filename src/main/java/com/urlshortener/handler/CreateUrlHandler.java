package com.urlshortener.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.fasterxml.jackson.databind.ObjectMapper;

import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

public class CreateUrlHandler implements RequestHandler<Map<String, Object>, Map<String, Object>> {

    private static final String TABLE_NAME = "url-shortener";

    private final DynamoDbClient dynamoDb = DynamoDbClient.create();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public Map<String, Object> handleRequest(
            Map<String, Object> event,
            Context context) {

        Map<String, Object> response = new HashMap<>();

        try {
            String body = (String) event.get("body");

            Map<String, Object> request =
                    objectMapper.readValue(body, Map.class);

            String originalUrl = (String) request.get("url");

            if (originalUrl == null || originalUrl.isBlank()) {
                response.put("statusCode", 400);
                response.put("body", "{\"error\":\"URL is required\"}");
                return response;
            }

            try {
                java.net.URI uri = java.net.URI.create(originalUrl);

                if (!("http".equalsIgnoreCase(uri.getScheme())
                        || "https".equalsIgnoreCase(uri.getScheme()))
                        || uri.getHost() == null) {

                    response.put("statusCode", 400);
                    response.put("body", "{\"error\":\"Invalid URL. Use HTTP or HTTPS.\"}");
                    return response;
                }

            } catch (IllegalArgumentException e) {
                response.put("statusCode", 400);
                response.put("body", "{\"error\":\"Invalid URL format\"}");
                return response;
            }

            
            String shortCode = null;
            boolean saved = false;

            for (int attempt = 0; attempt < 5; attempt++) {

                shortCode = UUID.randomUUID()
                        .toString()
                        .substring(0, 7);

                Map<String, AttributeValue> item = new HashMap<>();

                item.put("shortCode",
                        AttributeValue.builder().s(shortCode).build());

                item.put("originalUrl",
                        AttributeValue.builder().s(originalUrl).build());

                item.put("clicks",
                        AttributeValue.builder().n("0").build());
                
                long expiresAt = Instant.now()
                        .plus(30, ChronoUnit.DAYS)
                        .getEpochSecond();

                item.put("expiresAt",
                        AttributeValue.builder()
                                .n(String.valueOf(expiresAt))
                                .build());

                PutItemRequest putRequest = PutItemRequest.builder()
                        .tableName(TABLE_NAME)
                        .item(item)
                        .conditionExpression("attribute_not_exists(shortCode)")
                        .build();

                try {
                    dynamoDb.putItem(putRequest);
                    saved = true;
                    break;

                } catch (ConditionalCheckFailedException e) {
                    // Code already exists. Generate another one.
                }
            }

            if (!saved) {
                throw new RuntimeException("Unable to generate a unique short code");
            }


            Map<String, AttributeValue> item = new HashMap<>();

            item.put("shortCode",
                    AttributeValue.builder().s(shortCode).build());

            item.put("originalUrl",
                    AttributeValue.builder().s(originalUrl).build());

            item.put("clicks",
                    AttributeValue.builder().n("0").build());

            PutItemRequest putRequest = PutItemRequest.builder()
                    .tableName(TABLE_NAME)
                    .item(item)
                    .build();

            dynamoDb.putItem(putRequest);

            String apiBaseUrl = System.getenv("API_BASE_URL");

            response.put("statusCode", 201);
            response.put("body", objectMapper.writeValueAsString(
                    Map.of(
                            "shortCode", shortCode,
                            "shortUrl", apiBaseUrl + "/" + shortCode,
                            "originalUrl", originalUrl
                    )
            ));

        } catch (Exception e) {
            context.getLogger().log("Error: " + e.getMessage());

            response.put("statusCode", 500);
            response.put("body", "{\"error\":\"Unable to shorten URL\"}");
        }

        return response;
    }
}

