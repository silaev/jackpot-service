# HTTP API for small jackpot service

#### Prerequisite

- Java 21

#### Build

`./mvnw clean install`

#### Extra steps

Run Kafka and Postgres locally and then set spring.kafka.bootstrap-servers and spring.datasource in
[application.yml](src/main/resources/application.yml)

#### Run

`./mvnw clean spring-boot:run`

### Architectural design decisions

#### Partition key
    • Use jackpotId as the Kafka partition key.
    • This ensures that all bets related to the same jackpot are written to the same Kafka partition, which guarantees ordering per jackpot.
    • Kafka guarantees strict ordering within a single partition, not across partitions.
    • By assigning one consumer per partition, each jackpot’s bets are processed in sequence, ensuring fairness in jackpot evaluation.

#### Producer
    • Use transaction outbox pattern. Then a request POST /api/v1/bet comes then in one single transaction (atomically)
    commit Bet entity and Bet outbox entity.
    • Then in a separate process via @Scheduled read bet outbox table in portion. Here is used 'FOR UPDATE SKIP LOCKED'. 
    • In a prod system better to separate readers per jackpotId (outbox table might be partitioned).
    Also use distributed database lock to process in a single thread per jackpotId.
    • While reading outbox table, send messages to Kafka sequentially with ask to preserve order. Kafka producer is set to idempotent mode.

### Consumer
	• Kafka stores data in a partitioned log. Each partition is read sequentially by exactly one consumer in a consumer group at any given time.
	• Multiple consumers in the same group can read from multiple partitions in parallel, but each partition is assigned to only one consumer — ensuring order within that partition.
	• The jackpot consumer leverages this to process bets sequentially per jackpotId, ensuring a fair and consistent jackpot progression.
	• The consumer manually acknowledges messages after successful processing, using the Acknowledgment API for controlled offset commits.
    • By design, jackpotService#processBatch(validBetsOrdered) is single-threaded to preserve deterministic and ordered jackpot processing per partition.

### DLQ Handling
    • If processing fails (e.g., due to an invalid bet or transient error), the record is sent to a Dead Letter Queue (DLQ) topic
	• DLQ consumption is to handle by a separate consumer group - like jackpot-dlq-processor-group

### Database schema design notes
    • Jackpot configuration consists of 3 related tables: jackpot, fixed_jackpot, and variable_jackpot.
    • For simplicity, current_pool is stored within the main jackpot table and represents the live balance.
    • In production, consider splitting current_pool into a separate "balance" table for better performance and scalability — this isolates frequent updates from rarely changed configuration data.
    • While the current BetEntity directly references JackpotEntity, in production consider:
        • Storing only jackpotId in Bet
        • Using additionlal DTO projections.

### Reward check
    • The endpoint GET /api/v1/reward/bet/{betExternalId} returns the reward details if the bet has won.
    • If the bet has lost, the service returns HTTP 404 Not Found, indicating that no reward exists for that bet.

#### Examples

0. Insert into jackpot table + fixed_jackpot or variable_jackpot a jackpot pool records
1. submit bet
curl --request POST \
--url http://localhost:8080/api/v1/bet \
--header 'Content-Type: application/json' \
--data '{
"betId": "c16219f4-9008-40ce-9824-a3badbcf8383",
"userId": "c2bb78d9-6714-4a1e-8f32-2e4c9918b2c3",
"jackpotId": 2,
"betAmount": 50.45
}'
   
2. check reward
curl --request GET \
--url http://localhost:8080/api/v1/reward/bet/9b54680b-c509-43c4-a639-d2eb5852c9be \

#### License

[The MIT License (MIT)](https://github.com/silaev/wms/blob/master/LICENSE/)

#### Copyright

Copyright (c) 2025 Konstantin Silaev <silaev256@gmail.com>
