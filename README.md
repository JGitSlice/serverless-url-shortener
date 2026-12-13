# Serverless URL Shortener

A serverless URL shortening application built using **Java 17 and AWS services**. It allows users to convert long URLs into short links and automatically redirects visitors to the original URLs while tracking clicks.

## Architecture

**AWS Services:**
- **Amazon API Gateway (HTTP API):** Exposes the REST API endpoints.
- **AWS Lambda:** Handles URL creation and redirection using Java.
- **Amazon DynamoDB:** Stores short codes, original URLs, and click counts.
- **AWS IAM:** Provides secure, least-privilege access to DynamoDB.
- **Amazon CloudWatch:** Supports Lambda execution logging.

## Architecture

![URL Shortener Architecture](screenshots/URL%20Shortner%20Architecture.png)

## Features

- Generate unique short URLs.
- Validate submitted URLs (HTTP and HTTPS).
- Store URL mappings in DynamoDB.
- Redirect users to original URLs using HTTP 302.
- Track the number of clicks for each short URL.
- Handle invalid URLs and non-existent short codes.
- Protect short-code generation against collisions using conditional writes.
- Use IAM least-privilege permissions.
- Automatically expire short URLs after 60 minutes.
- Return HTTP 410 (Gone) when a short URL has expired.
- DynamoDB TTL automatically removes expired URL records asynchronously.
  
## Technology Stack

| Technology | Purpose |
|---|---|
| Java 17 | Backend development |
| Maven | Build and dependency management |
| AWS Lambda | Serverless compute |
| Amazon API Gateway | HTTP API |
| Amazon DynamoDB | NoSQL database |
| AWS IAM | Access control |
| Amazon CloudWatch | Logging |

## Architecture Workflow

1. A user submits a long URL through the API Gateway endpoint.
2. API Gateway invokes the Create URL Lambda function.
3. The Lambda function validates the URL and generates a unique short code.
4. The URL mapping is stored in DynamoDB.
5. The API returns the generated short URL.
6. When someone accesses the short URL, API Gateway invokes the Redirect Lambda.
7. The Lambda retrieves the original URL, increments the click count, and returns an HTTP 302 redirect.

## API Endpoints

### 1. Create a Short URL

**Endpoint:** `POST /shorten`

**Request:**
```json
{
  "url": "https://www.example.com"
}
```

**Successful response (201):**
```json
{
  "shortCode": "abc1234",
  "shortUrl": "https://your-api-url/abc1234",
  "originalUrl": "https://www.example.com"
}
```

### 2. Redirect to Original URL

**Endpoint:** `GET /{shortCode}`

Example:
```http
GET /abc1234
```

**Response:** HTTP `302 Found`

The response includes a `Location` header containing the original URL.

### Error Handling

| Status code | Description |
|---|---|
| 400 | Invalid URL |
| 404 | Short code not found |
| 410 | Short URL has expired |
| 500 | Internal server error |

## DynamoDB Data Structure

**Table:** `url-shortener`

| Attribute | Type | Description |
|---|---|---|
| shortCode | String (Partition Key) | Unique short identifier |
| originalUrl | String | Original long URL |
| clicks | Number | Number of redirects |
| expiresAt | Number | Unix epoch timestamp (seconds) when the short URL expires |

## Project Structure

```text
url-shortener/
├── src/
│   └── main/
│       └── java/
│           └── com/
│               └── urlshortener/
│                   └── handler/
│                       ├── CreateUrlHandler.java
│                       └── RedirectUrlHandler.java
├── pom.xml
└── target/
    └── url-shortener-1.0-SNAPSHOT.jar
```

## Build Instructions

### Prerequisites
- Java 17
- Apache Maven
- AWS account
- AWS CLI (optional)

### Build the project

Clone the repository:

```bash
git clone https://github.com/JGitSlice/serverless-url-shortener.git
cd serverless-url-shortener
```

Build the application:

```bash
mvn clean package
```

The packaged JAR is generated at:

```text
target/url-shortener-1.0-SNAPSHOT.jar
```

## AWS Deployment Overview

1. Create a DynamoDB table named `url-shortener` with `shortCode` as the String partition key.
2. Create an IAM role with Lambda execution permissions and least-privilege DynamoDB access.
3. Create two Java 17 Lambda functions:
   - `url-shortener-create`
   - `url-shortener-redirect`
4. Upload the packaged JAR to both functions.
5. Configure the respective Java handler classes:
   - `com.urlshortener.handler.CreateUrlHandler`
   - `com.urlshortener.handler.RedirectUrlHandler`
6. Configure the `API_BASE_URL` environment variable in the Create Lambda with the API Gateway invoke URL.
7. Create an API Gateway HTTP API and configure:
   - `POST /shorten` → Create Lambda
   - `GET /{shortCode}` → Redirect Lambda
8. Deploy the API and test both endpoints.

## Testing

The application was tested using:
- AWS Lambda test events.
- PowerShell HTTP requests.
- Browser-based short URL redirects.
- DynamoDB item inspection.
- Invalid URL validation.
- Click-count verification.

## Security Considerations

- IAM permissions are restricted to the required DynamoDB operations.
- AWS credentials and secrets should never be committed to the repository.
- URL inputs are validated before storage.
- Conditional writes help prevent short-code collisions.

## Future Improvements

- Custom aliases for short URLs.
- URL analytics and usage statistics.
- Rate limiting and abuse prevention.
- Automated deployment using CI/CD.

## Author

**Jahid**

LinkedIn: https://www.linkedin.com/in/jahid-khan-p

GitHub: https://github.com/JGitSlice

---

*This project was developed as a hands-on implementation of serverless backend development using Java and AWS.*
