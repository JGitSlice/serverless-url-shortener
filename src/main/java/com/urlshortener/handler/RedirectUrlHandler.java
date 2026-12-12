package com.urlshortener.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;

import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

import java.util.HashMap;
import java.util.Map;

import java.time.Instant;

public class RedirectUrlHandler implements RequestHandler<Map<String, Object>, Map<String, Object>> {

    private static final String TABLE_NAME = "url-shortener";

    private final DynamoDbClient dynamoDb = DynamoDbClient.create();

    @Override
    public Map<String, Object> handleRequest(
            Map<String, Object> event,
            Context context) {

        Map<String, Object> response = new HashMap<>();

        try {
            Map<String, String> pathParameters =
                    (Map<String, String>) event.get("pathParameters");

            String shortCode = pathParameters.get("shortCode");

            Map<String, AttributeValue> key = new HashMap<>();
            key.put("shortCode",
                    AttributeValue.builder().s(shortCode).build());

            GetItemRequest getRequest = GetItemRequest.builder()
                    .tableName(TABLE_NAME)
                    .key(key)
                    .build();

            Map<String, AttributeValue> item =
                    dynamoDb.getItem(getRequest).item();

            if (item == null || item.isEmpty()) {
                response.put("statusCode", 404);
                response.put("body", "Short URL not found");
                return response;
            }

            AttributeValue expirationAttribute = item.get("expiresAt");

            if (expirationAttribute != null) {
                long expiresAt = Long.parseLong(expirationAttribute.n());

                if (Instant.now().getEpochSecond() >= expiresAt) {
                    response.put("statusCode", 410);
                    response.put("body", "Short URL has expired");
                    return response;
                }
            }

            String originalUrl = item.get("originalUrl").s();

            Map<String, AttributeValue> updateKey = new HashMap<>();
            updateKey.put("shortCode",
                    AttributeValue.builder().s(shortCode).build());

            UpdateItemRequest updateRequest = UpdateItemRequest.builder()
                    .tableName(TABLE_NAME)
                    .key(updateKey)
                    .updateExpression("SET clicks = clicks + :increment")
                    .expressionAttributeValues(Map.of(
                            ":increment",
                            AttributeValue.builder().n("1").build()
                    ))
                    .build();

            dynamoDb.updateItem(updateRequest);

            response.put("statusCode", 302);
            response.put("headers", Map.of("Location", originalUrl));
            response.put("body", "");

        } catch (Exception e) {
            context.getLogger().log("Error: " + e.getMessage());

            response.put("statusCode", 500);
            response.put("body", "Internal server error");
        }

        return response;
    }
}
