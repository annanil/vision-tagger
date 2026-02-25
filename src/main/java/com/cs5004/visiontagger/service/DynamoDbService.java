package com.cs5004.visiontagger.service;

import com.cs5004.visiontagger.model.DetectionResult;
import java.util.*;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;

@Service
@Slf4j
public class DynamoDbService {

  private final DynamoDbClient dynamoDbClient;
  private static final String TABLE_NAME = "visiontagger-results";

  public DynamoDbService(DynamoDbClient dynamoDbClient) {
    this.dynamoDbClient = dynamoDbClient;
  }

  public void save(DetectionResult result) {
    String userId = result.getImage().getUploaderId();
    String imageId = result.getImage().getId();

    List<AttributeValue> labelList = result.getLabels().stream()
        .map(label -> AttributeValue.fromM(Map.of(
            "name", AttributeValue.fromS(label.getName()),
            "confidence",AttributeValue.fromN(
                String.valueOf(label.getConfidence())
            )
        )))
        .collect(Collectors.toList());

    Map<String, AttributeValue> item = new HashMap<>();
    item.put("userId", AttributeValue.fromS(userId));
    item.put("imageId", AttributeValue.fromS(imageId));
    item.put("storagePath", AttributeValue.fromS(result.getImage().getStoragePath()));
    item.put("description", AttributeValue.fromS(result.getImage().getDescription()));
    item.put("detectedAt", AttributeValue.fromS(result.getDetectedAt().toString()));
    item.put("labels", AttributeValue.fromL(labelList));

    dynamoDbClient.putItem(PutItemRequest.builder()
        .tableName(TABLE_NAME)
        .item(item)
        .build());

    log.info("Saved to DynamoDB: {}/{}", userId, imageId);
  }

  public List<Map<String, AttributeValue>> getResultsByUser(String userId) {
    QueryRequest request = QueryRequest.builder()
        .tableName(TABLE_NAME)
        .keyConditionExpression("userId = :uid")
        .expressionAttributeValues(Map.of(
            ":uid", AttributeValue.fromS(userId)
        ))
        .build();

    List<Map<String, AttributeValue>> items = dynamoDbClient.query((request)).items();
    log.info("Found {} results for user: {}", items.size(), userId);
    return items;
  }
}
